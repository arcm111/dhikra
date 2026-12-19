package io.github.arcm111.dhikra.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/** A row of a list as seen while something is carried over it: its place among the rows that can be dropped between. */
data class DropRow(val index: Int, val top: Float, val bottom: Float)

/**
 * The gap something let go at [y] falls in, among the rows in view [rows] (in order): 0 above the first
 * row, n under the nth; [last] when there is none in view.
 */
fun dropGap(y: Float, rows: List<DropRow>, last: Int): Int {
    val below = rows.firstOrNull { y < (it.top + it.bottom) / 2f } ?: return rows.lastOrNull()?.let { it.index + 1 } ?: last
    return below.index
}

/**
 * Something carried from one place ([carrySource]) into a list ([listState]), held by the finger:
 * [carried] while it is, at [at] in the area both are in ([carryArea]); [gap] is where in the list it
 * would land, null while it is not over it. Held near the list's top or bottom, the list scrolls along.
 */
@Stable
class CarryState<T : Any>(val listState: LazyListState) {
    var carried by mutableStateOf<T?>(null)
        private set
    var at by mutableStateOf(Offset.Zero)
        private set
    var gap by mutableStateOf<Int?>(null)
        private set

    internal var area: LayoutCoordinates? = null
    internal var list: LayoutCoordinates? = null

    /** The rows that can be dropped between, by their key: their place among them, or null for another row. */
    internal var rowIndex: (key: Any) -> Int? = { null }
    internal var rowCount = 0

    internal fun start(item: T, from: LayoutCoordinates, position: Offset) {
        carried = item
        move(from, position)
    }

    internal fun move(from: LayoutCoordinates, position: Offset) {
        val area = area?.takeIf { it.isAttached } ?: return
        if (from.isAttached) at = area.localPositionOf(from, position)
        locate()
    }

    /** The finger's height in the list, null when it is not over it. */
    internal fun heightInList(): Float? {
        val area = area?.takeIf { it.isAttached } ?: return null
        val list = list?.takeIf { it.isAttached } ?: return null
        val y = list.localPositionOf(area, at).y
        return y.takeIf { it >= 0f && it <= list.size.height }
    }

    /** The rows of the list in view, as [DropRow]s in the list's own measure. */
    internal fun rows(): List<DropRow> {
        val layout = listState.layoutInfo
        return layout.visibleItemsInfo.mapNotNull { info ->
            val index = rowIndex(info.key) ?: return@mapNotNull null
            val top = (info.offset - layout.viewportStartOffset).toFloat()
            DropRow(index, top, top + info.size)
        }
    }

    internal fun locate() {
        gap = if (carried == null) null else heightInList()?.let { dropGap(it, rows(), rowCount) }
    }

    /** Lets go: what was carried and where it lands, or null when not over the list. */
    internal fun end(): Pair<T, Int>? {
        val landed = carried?.let { item -> gap?.let { item to it } }
        carried = null
        gap = null
        return landed
    }

    /** The middle of the space of the gap [index] in view, in the list's own measure; null when out of view. */
    fun lineAt(index: Int): Float? {
        val rows = rows()
        val below = rows.firstOrNull { it.index == index }
        val above = rows.firstOrNull { it.index == index - 1 }
        return when {
            below != null && above != null -> (above.bottom + below.top) / 2f
            below != null -> below.top - LINE_ROOM
            above != null -> above.bottom + LINE_ROOM
            else -> null
        }
    }

    private companion object {
        const val LINE_ROOM = 12f
    }
}

/**
 * What is carried into [listState], where the rows that can be dropped between are told by [rowIndex]
 * (their place, or null for another row), [rowCount] of them.
 */
@Composable
fun <T : Any> rememberCarryState(listState: LazyListState, rowCount: Int, rowIndex: (key: Any) -> Int?): CarryState<T> {
    val state = remember(listState) { CarryState<T>(listState) }
    state.rowIndex = rowIndex
    state.rowCount = rowCount
    val carrying = state.carried != null
    val edge = with(LocalDensity.current) { 56.dp.toPx() }
    LaunchedEffect(state, carrying) {
        while (carrying) {
            withFrameNanos { }
            // Let go meanwhile.
            if (state.carried == null) break
            val y = state.heightInList()
            val height = state.list?.takeIf { it.isAttached }?.size?.height ?: 0
            if (y != null && height > 0) {
                val room = edge.coerceAtMost(height / 4f)
                val step = when {
                    y < room -> -(room - y) / 5f
                    y > height - room -> (y - (height - room)) / 5f
                    else -> 0f
                }
                if (step != 0f) listState.scrollBy(step)
            }
            // The list may have moved, or changed its height (the keyboard closing), under a still finger.
            state.locate()
        }
    }
    return state
}

/** The area both the list and what is carried into it are in: [CarryState.at] is measured in it. */
fun Modifier.carryArea(state: CarryState<*>): Modifier = onGloballyPositioned { state.area = it }

/** The list that is dropped into. */
fun Modifier.carryTarget(state: CarryState<*>): Modifier = onGloballyPositioned { state.list = it }

/**
 * Picks up what [itemAt] finds under a finger held a moment, to carry it; [onDrop] is told where it was
 * let go over the list. Put it around a scrolling list, not on its rows: it goes on even when the row
 * picked up scrolls away. Until something is picked up, taps and scrolls are the content's own.
 */
fun <T : Any> Modifier.carrySource(
    state: CarryState<T>,
    itemAt: (Offset) -> T?,
    onPickUp: () -> Unit,
    onDrop: (item: T, gap: Int) -> Unit,
): Modifier = composed {
    val find by rememberUpdatedState(itemAt)
    val pickUp by rememberUpdatedState(onPickUp)
    val drop by rememberUpdatedState(onDrop)
    val here = remember { arrayOfNulls<LayoutCoordinates>(1) }
    Modifier
        .onGloballyPositioned { here[0] = it }
        .pointerInput(state) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val held = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
                val item = find(held.position) ?: return@awaitEachGesture
                val from = here[0] ?: return@awaitEachGesture
                state.start(item, from, held.position)
                pickUp()
                var landed = false
                try {
                    // Seen before the list and its rows see it, so it neither scrolls nor counts as a tap.
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        change.consume()
                        if (!change.pressed) {
                            landed = true
                            break
                        }
                        here[0]?.let { state.move(it, change.position) }
                    }
                } finally {
                    val end = state.end()
                    if (landed && end != null) drop(end.first, end.second)
                }
            }
        }
}

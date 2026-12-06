package io.github.arcm111.dhikra.ui.components

import io.github.arcm111.dhikra.data.Beads

import androidx.compose.foundation.layout.wrapContentSize
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.util.lerp
import androidx.core.view.WindowCompat
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ArabicText
import io.github.arcm111.dhikra.ui.theme.ElementColors
import io.github.arcm111.dhikra.ui.theme.MustardLight
import io.github.arcm111.dhikra.ui.theme.ForestLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import io.github.arcm111.dhikra.ui.uiDigits
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.requiredSize
import io.github.arcm111.dhikra.ui.theme.LocalDhikraPalette

// The pieces of the night-time look shared by the full-screen reader: a misbaha-like counter dial,
// the buttons and the dark palette of the texts.

private const val PEARL_RATIO = 0.58f
/** The pearl's width from which its count and caption are shown at full size. */
private val PEARL_TEXT_WIDTH = 140.dp

internal val NightInk = Color.White.copy(alpha = 0.92f)
internal val GoldInk = Color(0xFF2A2208)

/** What texts are drawn with on the night background. */
internal val NightTextColors = ElementColors(
    container = Color.Transparent,
    border = MustardLight,
    accent = MustardLight,
    onAccent = GoldInk,
    ink = NightInk,
    highlight = MustardLight.copy(alpha = 0.25f),
)

/**
 * The bead ring with the pearl in the middle. Mirrors its direction in right-to-left layouts.
 * The misbaha's string: a gold head bead and the beads after it (up to 33 places, see [Beads]) light
 * up one by one with a soft wave out of the pearl, each round closing the circle on the head bead,
 * and reaching [target] bursts into gold sparkles.
 * [flat] draws it plainly, without glow or depth (over the lock screen). The dial only draws the count: it reports taps through [onCount] when asked to
 * count by accessibility services, the screen around it handles the touch itself.
 *
 * It is as wide as [modifier] lets it be, up to [maxDiameter]; by default no more than 44% of
 * the window's height, so that the text above it keeps its room.
 */
@Composable
internal fun CounterDial(
    done: Int,
    target: Int,
    complete: Boolean,
    pressed: Boolean,
    onCount: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    maxDiameter: Dp = Dp.Unspecified,
    flat: Boolean = false,
) {
    val beads = Beads.of(target)
    val litBeads = Beads.lit(done, beads)
    // The arc runs from the head bead to the last bead lit, a round at a time.
    val progress by animateFloatAsState(
        targetValue = Beads.progress(done, beads),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "dialProgress",
    )
    val lit by animateColorAsState(if (complete) MustardLight else ForestLight, tween(600), label = "dialColor")
    // Under the finger the pearl gives and the dial's glow brightens, so a press is plain to see;
    // let go, it springs back.
    val pearlScale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 700f),
        label = "pearlPress",
    )
    val glow by animateFloatAsState(
        targetValue = if (pressed) 0.42f else 0.22f,
        animationSpec = tween(if (pressed) 90 else 300),
        label = "dialGlow",
    )

    // A wave leaves the pearl on every new count.
    val wave = remember { Animatable(1f) }
    var lastDone by remember { mutableIntStateOf(done) }
    LaunchedEffect(done) {
        val counted = done > lastDone
        lastDone = done
        if (counted) {
            wave.snapTo(0f)
            wave.animateTo(1f, tween(700, easing = LinearOutSlowInEasing))
        }
    }
    // Gold sparkles burst out once when the target is reached.
    val burst = remember { Animatable(if (complete) 1f else 0f) }
    LaunchedEffect(complete) {
        if (complete) burst.animateTo(1f, tween(1400, easing = LinearOutSlowInEasing))
        else burst.snapTo(0f)
    }

    val description = stringResource(
        R.string.counter_description,
        uiDigits(done),
        uiDigits(target),
    )
    val countLabel = stringResource(R.string.reader_waiting)
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }

    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val cap = if (maxDiameter.isSpecified) maxDiameter else minOf(330.dp, windowHeight * 0.44f)
        val diameter = minOf(maxWidth, maxHeight, cap)
        Box(
            modifier = Modifier
                .size(diameter)
                .semantics {
                    contentDescription = description
                    role = Role.Button
                    onClick(label = countLabel) { onCount(); true }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val direction = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
                val outer = size.minDimension / 2f
                val beadMax = 7.dp.toPx()
                val ring = outer - beadMax - 3.dp.toPx()
                val pearl = size.minDimension * PEARL_RATIO / 2f

                if (!flat) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(lit.copy(alpha = glow), Color.Transparent),
                            center = center,
                            radius = outer,
                        ),
                        radius = outer,
                    )
                }
                // The misbaha's string, and the progress travelling along it.
                drawCircle(Color.White.copy(alpha = 0.10f), radius = ring, style = Stroke(1.5.dp.toPx()))
                drawArc(
                    color = lit.copy(alpha = 0.85f),
                    startAngle = -90f,
                    sweepAngle = 360f * progress * direction,
                    useCenter = false,
                    topLeft = Offset(center.x - ring, center.y - ring),
                    size = Size(ring * 2, ring * 2),
                    style = Stroke(3.dp.toPx(), cap = StrokeCap.Round),
                )
                run {
                    // The head bead at the top, where every round begins and ends, then the beads.
                    val positions = beads
                    val spacing = (2 * PI * ring / positions).toFloat()
                    val radius = (spacing * 0.3f).coerceIn(2.2.dp.toPx(), beadMax)
                    for (i in 0 until positions) {
                        val angle = -PI / 2 + direction * 2 * PI * i / positions
                        val point = Offset(
                            center.x + ring * cos(angle).toFloat(),
                            center.y + ring * sin(angle).toFloat(),
                        )
                        if (i == 0) {
                            drawCircle(MustardLight, radius = radius * 1.3f, center = point)
                            continue
                        }
                        val isLit = i <= litBeads
                        drawCircle(
                            color = if (isLit) lit else Color.White.copy(alpha = 0.18f),
                            radius = if (isLit) radius else radius * 0.78f,
                            center = point,
                        )
                        if (isLit && i == litBeads && wave.value < 1f) {
                            drawCircle(
                                color = lit.copy(alpha = 0.45f * (1f - wave.value)),
                                radius = radius * (1.4f + 1.6f * wave.value),
                                center = point,
                            )
                        }
                    }
                }
                if (wave.value < 1f) {
                    drawCircle(
                        color = lit.copy(alpha = 0.5f * (1f - wave.value)),
                        radius = lerp(pearl, ring, wave.value),
                        style = Stroke(2.dp.toPx()),
                    )
                }
                if (burst.value > 0f && burst.value < 1f) {
                    val t = burst.value
                    val sparkles = Path()
                    for (k in 0 until 12) {
                        val angle = k * PI / 6 + PI / 12
                        val distance = lerp(pearl * 0.9f, outer + 18.dp.toPx(), t)
                        sparkles.addSparkle(
                            center = Offset(
                                center.x + distance * cos(angle).toFloat(),
                                center.y + distance * sin(angle).toFloat(),
                            ),
                            radius = (if (k % 2 == 0) 9.dp else 6.dp).toPx() * (1f - 0.5f * t),
                        )
                    }
                    drawPath(sparkles, MustardLight.copy(alpha = 1f - t))
                }
            }
            Pearl(
                done = done,
                target = target,
                complete = complete,
                flat = flat,
                modifier = Modifier
                    .size(diameter * PEARL_RATIO)
                    .graphicsLayer {
                        scaleX = pearlScale
                        scaleY = pearlScale
                    },
            )
        }
    }
}

/** The glowing central bead: green while counting, mustard once the target is reached. */
@Composable
private fun Pearl(done: Int, target: Int, complete: Boolean, modifier: Modifier = Modifier, flat: Boolean = false) {
    val light by animateColorAsState(if (complete) Color(0xFFF0DC9A) else Color(0xFF2F7A57), tween(600), label = "pearlLight")
    val deep by animateColorAsState(if (complete) Color(0xFFA88A2E) else Color(0xFF0F3524), tween(600), label = "pearlDeep")
    val ink by animateColorAsState(if (complete) GoldInk else Color.White, tween(600), label = "pearlInk")
    BoxWithConstraints(
        modifier = modifier
            .then(if (flat) Modifier else Modifier.shadow(elevation = 24.dp, shape = CircleShape, ambientColor = light, spotColor = light))
            .drawWithCache {
                val body = Brush.radialGradient(
                    colors = listOf(light, deep),
                    center = Offset(size.width * 0.36f, size.height * 0.28f),
                    radius = size.width * 0.9f,
                )
                val rim = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.04f))
                )
                val shineCenter = Offset(size.width * 0.36f, size.height * 0.26f)
                val shine = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                    center = shineCenter,
                    radius = size.width * 0.3f,
                )
                val rimStroke = Stroke(1.5.dp.toPx())
                onDrawBehind {
                    if (flat) {
                        // Flat: one even tone and a thin even rim, no light or depth.
                        drawCircle(deep.copy(alpha = 0.55f))
                        drawCircle(Color.White.copy(alpha = 0.35f), radius = size.minDimension / 2f - rimStroke.width / 2f, style = rimStroke)
                        return@onDrawBehind
                    }
                    drawCircle(body)
                    drawCircle(shine, radius = size.width * 0.3f, center = shineCenter)
                    drawCircle(rim, radius = size.minDimension / 2f - rimStroke.width / 2f, style = rimStroke)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        // A small pearl (a counter beside the text on a short screen) has its count and caption
        // smaller too, so «✓ اكتمل العدد» stays inside it.
        val textScale = (maxWidth / PEARL_TEXT_WIDTH).coerceAtMost(1f)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            // Laid out at full size (not cut to the pearl), then drawn smaller.
            modifier = Modifier
                .wrapContentSize(unbounded = true)
                .graphicsLayer {
                    scaleX = textScale
                    scaleY = textScale
                },
        ) {
            AnimatedContent(
                targetState = done,
                transitionSpec = {
                    (slideInVertically { it / 3 } + fadeIn(tween(220))) togetherWith
                        (slideOutVertically { -it / 3 } + fadeOut(tween(120))) using
                        SizeTransform(clip = false)
                },
                label = "pearlCount",
            ) { value ->
                Text(
                    text = uiDigits(value),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = ink,
                    maxLines = 1,
                )
            }
            AnimatedContent(targetState = complete, label = "pearlCaption") { finished ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (finished) {
                        Icon(Icons.Filled.Check, null, tint = ink, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = if (finished) stringResource(R.string.counter_done)
                        else stringResource(R.string.counter_of, uiDigits(target)),
                        style = MaterialTheme.typography.titleSmall,
                        color = ink.copy(alpha = 0.75f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun NightButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        border = BorderStroke(1.dp, Color.White.copy(alpha = if (enabled) 0.28f else 0.12f)),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = NightInk,
            disabledContentColor = Color.White.copy(alpha = 0.35f),
        ),
        modifier = modifier.height(48.dp),
    ) {
        Icon(icon, null, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The reader is always dark: use light navigation bar icons while it is shown. */
@Composable
internal fun LightNavigationBarIcons() {
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        if (window == null) {
            onDispose { }
        } else {
            val controller = WindowCompat.getInsetsController(window, view)
            val previous = controller.isAppearanceLightNavigationBars
            controller.isAppearanceLightNavigationBars = false
            onDispose { controller.isAppearanceLightNavigationBars = previous }
        }
    }
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * A counter's controls on the night background: one rounded bar, undo on one side and reset on the
 * other. A [center] button (the reader's play) sits in its middle, [centerSize] wide; without one,
 * a faint line parts the two halves.
 */
@Composable
internal fun CounterBar(
    undoEnabled: Boolean,
    resetEnabled: Boolean,
    confirmReset: Boolean,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    centerSize: Dp = 48.dp,
    center: (@Composable () -> Unit)? = null,
) {
    Box(modifier.padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(Color.White.copy(alpha = 0.07f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BarButton(UndoIcon, stringResource(R.string.counter_undo), onUndo, enabled = undoEnabled, modifier = Modifier.weight(1f))
            if (center != null) {
                Spacer(Modifier.width(centerSize + 8.dp))
            } else {
                Box(Modifier.width(1.dp).height(20.dp).background(Color.White.copy(alpha = 0.2f)))
            }
            BarButton(
                Icons.Filled.Refresh,
                stringResource(if (confirmReset) R.string.counter_reset_confirm else R.string.counter_reset),
                onReset,
                enabled = resetEnabled,
                modifier = Modifier.weight(1f),
            )
        }
        center?.invoke()
    }
}

/** A half of the counter bar: its icon and label, plain on the bar. */
@Composable
private fun BarButton(icon: ImageVector, label: String, onClick: () -> Unit, enabled: Boolean, modifier: Modifier) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.textButtonColors(
            contentColor = NightInk,
            disabledContentColor = Color.White.copy(alpha = 0.35f),
        ),
        modifier = modifier.fillMaxHeight(),
    ) {
        Icon(icon, null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The size of [PlayToggle] in the middle of a [CounterBar]. */
val PlayButtonSize = 48.dp

/**
 * Reading along — play, or pause while playing — as in the section reader: quiet until used, a
 * gold outline and icon on a faint gold glass, no shadow.
 */
@Composable
fun PlayToggle(playing: Boolean, onToggle: () -> Unit, size: Dp = PlayButtonSize) {
    Surface(
        onClick = onToggle,
        shape = CircleShape,
        color = MustardLight.copy(alpha = if (playing) 0.3f else 0.14f).compositeOver(LocalDhikraPalette.current.nightEnd),
        contentColor = MustardLight,
        border = BorderStroke(1.dp, MustardLight.copy(alpha = 0.55f)),
        modifier = Modifier.requiredSize(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (playing) {
                Icon(painterResource(R.drawable.ic_pause), stringResource(R.string.pause), Modifier.size(22.dp))
            } else {
                Icon(Icons.Filled.PlayArrow, stringResource(R.string.play), Modifier.size(26.dp))
            }
        }
    }
}

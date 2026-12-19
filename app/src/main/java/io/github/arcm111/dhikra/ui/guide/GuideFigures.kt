package io.github.arcm111.dhikra.ui.guide

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import io.github.arcm111.dhikra.ui.theme.MustardLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The guide's drawings of what is done (a prayer's positions, wudu's washings): light outlines on a
 * deep blue, faceless — the head a plain circle, no features drawn. Each is drawn in a 120 × 120
 * box, the ground at 108, as groups drawn one after the other ([FigureGroup]): a group's parts —
 * "bones" ([Bone], a path and its width) and heads ([Head]) — merged into one silhouette, filled and
 * outlined once, so no line crosses inside it (the body one group, the arm or the washing hand
 * another, over it). A group may move ([Motion]: keyed over a loop of [FIGURE_CYCLE_MS]); water
 * may fall ([Water]); gold lines show the way ([FigureLine]). Named by the steps' "figure"
 * (sections' JSON), e.g. "salah.ruku"; drawn and previewed from tools' scene data.
 */
internal class Figure(
    val groups: List<FigureGroup>,
    val accents: List<FigureLine> = emptyList(),
    val ground: Boolean = true,
    val water: Water? = null,
) {
    /** Whether anything in it moves (then it is animated, in the step by step). */
    val moving: Boolean get() = water != null || groups.any { it.motion != null }
}

internal class FigureGroup(val parts: List<FigurePart>, val motion: Motion? = null)

internal sealed interface FigurePart
internal class Bone(val path: String, val width: Float) : FigurePart
internal class Head(val x: Float, val y: Float, val r: Float) : FigurePart

/** A group's movement over the loop: at each [Key]'s time (0..1) moved by (dx, dy) and turned [Key.deg] round the pivot, smoothly between. */
internal class Motion(val pivotX: Float, val pivotY: Float, val keys: List<Key>)
internal class Key(val t: Float, val dx: Float, val dy: Float, val deg: Float)

internal class FigureLine(val path: String, val width: Float)

/** Drops falling from ([x], [y]) to [toY], spread over [spread]; from where the group [follow] has moved to, when given. */
internal class Water(val x: Float, val y: Float, val toY: Float, val spread: Float, val follow: Int?)

/** One loop of a moving drawing (ms). */
internal const val FIGURE_CYCLE_MS = 2600

/** The drawings by name. */
internal val GuideFigures: Map<String, Figure> = mapOf(
    "salah.standing" to Figure(
        groups = listOf(
            FigureGroup(listOf(Bone("M58 62 L59 84", 8f), Bone("M59 84 L58 104", 6.5f), Bone("M56 106 L67 106", 5f), Bone("M58 34 L58 62", 14f), Bone("M58 30 L58 26", 5f), Head(58f, 18f, 8.5f))),
            FigureGroup(listOf(Bone("M58 36 L59 52", 6f), Bone("M59 52 L60 66", 5.5f))),
        ),
        accents = listOf(FigureLine("M74 60 L100 60 M93 54 L100 60 L93 66", 2.4f)),
    ),
    "salah.takbir" to Figure(
        groups = listOf(
            FigureGroup(listOf(Bone("M58 62 L59 84", 8f), Bone("M59 84 L58 104", 6.5f), Bone("M56 106 L67 106", 5f), Bone("M58 34 L58 62", 14f), Bone("M58 30 L58 26", 5f), Head(58f, 18f, 8.5f))),
            FigureGroup(listOf(Bone("M59 36 L68 42", 6f), Bone("M68 42 L66 16", 5.5f))),
        ),
        accents = listOf(FigureLine("M74 18 Q80 24 74 30", 1.8f)),
    ),
    "salah.qiyam" to Figure(
        groups = listOf(
            FigureGroup(listOf(Bone("M58 62 L59 84", 8f), Bone("M59 84 L58 104", 6.5f), Bone("M56 106 L67 106", 5f), Bone("M58 34 L58 62", 14f), Bone("M58 30 L58 26", 5f), Head(58f, 18f, 8.5f))),
            FigureGroup(listOf(Bone("M59 36 L61 52", 6f), Bone("M61 52 L68 44", 5.5f))),
        ),
    ),
    "salah.ruku" to Figure(
        groups = listOf(
            FigureGroup(listOf(Bone("M52 62 L53 84", 8f), Bone("M53 84 L52 104", 6.5f), Bone("M50 106 L61 106", 5f), Bone("M52 60 L82 60", 14f), Bone("M85 60 L89 61", 5f), Head(96f, 63f, 8.5f))),
            FigureGroup(listOf(Bone("M79 63 L68 73", 6f), Bone("M68 73 L57 81", 5.5f))),
        ),
    ),
    "salah.itidal" to Figure(
        groups = listOf(
            FigureGroup(listOf(Bone("M58 62 L59 84", 8f), Bone("M59 84 L58 104", 6.5f), Bone("M56 106 L67 106", 5f), Bone("M58 34 L58 62", 14f), Bone("M58 30 L58 26", 5f), Head(58f, 18f, 8.5f))),
            FigureGroup(listOf(Bone("M58 36 L59 52", 6f), Bone("M59 52 L60 66", 5.5f))),
        ),
    ),
    "salah.sujud" to Figure(
        groups = listOf(
            FigureGroup(listOf(Bone("M24 106 L30 101", 4.5f), Bone("M47 105 L30 104", 6.5f), Bone("M44 80 L47 103", 8.5f), Bone("M46 79 L72 95", 13f), Bone("M75 97 L78 99", 5f), Head(84f, 99.5f, 8.5f))),
            FigureGroup(listOf(Bone("M71 95 L66 101", 6f), Bone("M66 101 L80 106.5", 5f))),
        ),
    ),
    "salah.jalsa" to Figure(
        groups = listOf(
            FigureGroup(listOf(Bone("M46 106 L44 97", 4.5f), Bone("M78 104 L50 105", 6.5f), Bone("M50 90 L78 101", 8.5f), Bone("M51 62 L50 88", 14f), Bone("M52 57 L53 53", 5f), Head(54f, 45f, 8.5f))),
            FigureGroup(listOf(Bone("M53 64 L58 80", 6f), Bone("M58 80 L74 95", 5.5f))),
        ),
    ),
    "salah.tashahhud" to Figure(
        groups = listOf(
            FigureGroup(listOf(Bone("M46 106 L44 97", 4.5f), Bone("M78 104 L50 105", 6.5f), Bone("M50 90 L78 101", 8.5f), Bone("M51 62 L50 88", 14f), Bone("M52 57 L53 53", 5f), Head(54f, 45f, 8.5f))),
            FigureGroup(listOf(Bone("M53 64 L58 80", 6f), Bone("M58 80 L73 94", 5.5f))),
        ),
        accents = listOf(FigureLine("M74 93 L78 84", 2.2f)),
    ),
    "salah.taslim" to Figure(
        groups = listOf(
            FigureGroup(listOf(Bone("M46 106 L44 97", 4.5f), Bone("M78 104 L50 105", 6.5f), Bone("M50 90 L78 101", 8.5f), Bone("M51 62 L50 88", 14f), Bone("M52 57 L53 53", 5f), Head(54f, 45f, 8.5f))),
            FigureGroup(listOf(Bone("M53 64 L58 80", 6f), Bone("M58 80 L74 95", 5.5f))),
        ),
        accents = listOf(FigureLine("M68 36 Q74 45 68 54 M64 52 L68 54 L69 50", 1.8f), FigureLine("M40 36 Q34 45 40 54 M44 52 L40 54 L39 50", 1.8f)),
    ),
    "wudu.hands" to Figure(
        groups = listOf(
            FigureGroup(listOf(Bone("M10 108 L42 80", 15f), Bone("M42 80 L56 62", 17f), Bone("M48 70 L56 56", 6f))),
            FigureGroup(listOf(Bone("M110 108 L78 80", 15f), Bone("M78 80 L64 62", 17f), Bone("M72 70 L64 56", 6f)), Motion(70f, 80f, listOf(Key(0f, 0f, 0f, 0f), Key(0.25f, -2f, -7f, 4f), Key(0.5f, 0f, 0f, 0f), Key(0.75f, 2f, 6f, -4f), Key(1f, 0f, 0f, 0f)))),
        ),
        ground = false,
        water = Water(60f, 14f, 52f, 14f, null),
    ),
    "wudu.mouth" to Figure(
        groups = listOf(
            FigureGroup(listOf(Bone("M48 92 L48 130", 28f), Head(48f, 56f, 32f))),
            FigureGroup(listOf(Bone("M114 124 L92 92", 14f), Bone("M92 92 L82 74", 17f)), Motion(92f, 92f, listOf(Key(0f, 14f, 20f, 8f), Key(0.35f, 0f, 0f, 0f), Key(0.65f, 0f, 0f, 0f), Key(1f, 14f, 20f, 8f)))),
        ),
        ground = false,
        water = Water(86f, 44f, 64f, 8f, 1),
    ),
    "wudu.face" to Figure(
        groups = listOf(
            FigureGroup(listOf(Bone("M60 84 L60 130", 26f), Head(60f, 52f, 32f))),
            FigureGroup(listOf(Bone("M60 28 L60 42", 24f), Bone("M64 46 L96 130", 13f)), Motion(60f, 40f, listOf(Key(0f, 0f, 0f, 0f), Key(0.5f, 0f, 34f, 0f), Key(1f, 0f, 0f, 0f)))),
        ),
        ground = false,
        water = Water(60f, 8f, 30f, 20f, null),
    ),
    "wudu.arms" to Figure(
        groups = listOf(
            FigureGroup(listOf(Bone("M8 66 L28 64", 11f), Bone("M28 64 L90 62", 17f), Bone("M90 62 L118 36", 20f))),
            FigureGroup(listOf(Bone("M10 2 L30 38", 12f), Bone("M30 38 L36 52", 15f)), Motion(36f, 52f, listOf(Key(0f, 0f, 0f, 0f), Key(0.5f, 52f, 0f, 0f), Key(1f, 0f, 0f, 0f)))),
        ),
        accents = listOf(FigureLine("M40 84 L86 84 M80 79 L86 84 L80 89", 1.8f)),
        ground = false,
        water = Water(36f, 70f, 100f, 6f, 1),
    ),
    "wudu.head" to Figure(
        groups = listOf(
            FigureGroup(listOf(Bone("M56 96 L56 130", 26f), Head(56f, 62f, 36f))),
            FigureGroup(listOf(Bone("M42 20 L70 20", 14f), Bone("M70 20 L104 46", 12f)), Motion(56f, 62f, listOf(Key(0f, 0f, 0f, 26f), Key(0.5f, 0f, 0f, -26f), Key(1f, 0f, 0f, 26f)))),
        ),
        accents = listOf(FigureLine("M96 18 Q58 -6 18 18 M24 12 L18 18 L26 22", 2f)),
        ground = false,
    ),
    "wudu.ears" to Figure(
        groups = listOf(
            FigureGroup(listOf(Bone("M60 88 L60 130", 24f), Head(60f, 56f, 32f), Bone("M27 50 L27 64", 9f), Bone("M93 50 L93 64", 9f))),
            FigureGroup(listOf(Bone("M120 124 L104 80", 13f), Bone("M104 80 L96 62", 8f)), Motion(104f, 80f, listOf(Key(0f, 0f, 0f, 0f), Key(0.25f, 0f, -2f, -12f), Key(0.5f, 0f, 0f, 0f), Key(0.75f, 0f, -2f, -12f), Key(1f, 0f, 0f, 0f)))),
        ),
        ground = false,
    ),
    "wudu.feet" to Figure(
        groups = listOf(
            FigureGroup(listOf(Bone("M30 0 L36 76", 20f), Bone("M34 80 L33 96", 22f), Bone("M38 96 L104 100", 17f))),
            FigureGroup(listOf(Bone("M120 50 L100 80", 12f), Bone("M100 80 L92 90", 14f)), Motion(92f, 90f, listOf(Key(0f, 0f, 0f, 0f), Key(0.5f, -50f, -4f, 0f), Key(1f, 0f, 0f, 0f)))),
        ),
        water = Water(92f, 70f, 106f, 6f, 1),
    ),
    "wudu.raised_finger" to Figure(
        groups = listOf(
            FigureGroup(listOf(Bone("M40 130 L54 92", 15f), Bone("M52 86 L68 88", 24f), Bone("M66 76 L67 36", 8f))),
        ),
        accents = listOf(FigureLine("M58 26 Q67 17 76 26", 1.8f), FigureLine("M53 18 Q67 4 81 18", 1.6f)),
        ground = false,
    ),

)

/** The drawings' blues: the deep background, a silhouette's inside, its outline, the ground, the water. */
internal val FigureBlue = Color(0xFF0E2B4D)
private val FigureFill = lerp(FigureBlue, Color.White, 0.07f)
private val FigureLight = lerp(FigureBlue, Color.White, 0.8f)
private val GroundLine = lerp(FigureBlue, Color.White, 0.16f)
private val WaterBlue = Color(0xFF96D2FF)

/** Built at ten times the box: stroked at the box's own size, the round ends came out faceted when drawn large. */
private const val FINE = 10f

/** The outline round each silhouette (in the 120 box). */
private const val OUTLINE = 1.8f

/** Each group's silhouette: its bones stroked into shapes, its heads, merged into one (at [FINE] times the box). */
private fun silhouettes(figure: Figure): List<Path> = figure.groups.map { group ->
    val out = android.graphics.Path()
    val paint = android.graphics.Paint().apply {
        style = android.graphics.Paint.Style.STROKE
        strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND
    }
    val fine = android.graphics.Matrix().apply { setScale(FINE, FINE) }
    group.parts.forEach { part ->
        val piece = android.graphics.Path()
        when (part) {
            is Bone -> {
                val line = PathParser().parsePathString(part.path).toPath().asAndroidPath()
                line.transform(fine)
                paint.strokeWidth = part.width * FINE
                @Suppress("DEPRECATION")
                paint.getFillPath(line, piece)
            }
            is Head -> piece.addCircle(part.x * FINE, part.y * FINE, part.r * FINE, android.graphics.Path.Direction.CW)
        }
        out.op(piece, android.graphics.Path.Op.UNION)
    }
    out.asComposePath()
}

/** Where [motion] has a group at [t] (0..1 of the loop): moved by (dx, dy), turned by degrees — smoothly from key to key. */
private fun motionAt(motion: Motion?, t: Float): Triple<Float, Float, Float> {
    val keys = motion?.keys ?: return Triple(0f, 0f, 0f)
    for (i in 0 until keys.size - 1) {
        val a = keys[i]
        val b = keys[i + 1]
        if (t >= a.t && t <= b.t) {
            val u = if (b.t > a.t) (t - a.t) / (b.t - a.t) else 0f
            val s = u * u * (3 - 2 * u)
            return Triple(a.dx + (b.dx - a.dx) * s, a.dy + (b.dy - a.dy) * s, a.deg + (b.deg - a.deg) * s)
        }
    }
    val last = keys.last()
    return Triple(last.dx, last.dy, last.deg)
}

/** ([x], [y]) moved as [motion] has it at [t]: turned round its pivot, then moved. */
private fun moved(x: Float, y: Float, motion: Motion?, t: Float): Offset {
    motion ?: return Offset(x, y)
    val (dx, dy, deg) = motionAt(motion, t)
    val r = Math.toRadians(deg.toDouble())
    val px = x - motion.pivotX
    val py = y - motion.pivotY
    return Offset(
        motion.pivotX + (px * cos(r) - py * sin(r)).toFloat() + dx,
        motion.pivotY + (px * sin(r) + py * cos(r)).toFloat() + dy,
    )
}

/**
 * The drawing [key], filling [modifier]'s size (square, centred), on its deep blue unless [panel]
 * is false (drawn on the screen's own blue); moving (looping) when [animate] and it has movement.
 * Nothing for a key without a drawing. Decorative: the step's words say what it shows.
 */
@Composable
internal fun GuideFigure(key: String, modifier: Modifier = Modifier, animate: Boolean = false, panel: Boolean = true) {
    val figure = GuideFigures[key] ?: return
    val shapes = remember(key) { silhouettes(figure) }
    val lines = remember(key) {
        figure.accents.map { line -> PathParser().parsePathString(line.path).toPath().also { it.transform(androidx.compose.ui.graphics.Matrix().apply { scale(FINE, FINE) }) } }
    }
    val t = if (animate && figure.moving) {
        val loop = rememberInfiniteTransition(label = "figure")
        val phase by loop.animateFloat(0f, 1f, infiniteRepeatable(tween(FIGURE_CYCLE_MS, easing = LinearEasing), RepeatMode.Restart), label = "phase")
        phase
    } else 0f
    val background = if (panel) Modifier.clip(MaterialTheme.shapes.medium).background(FigureBlue) else Modifier
    Box(modifier.then(background)) {
        Canvas(Modifier.matchParentSize()) {
            val side = minOf(size.width, size.height)
            val k = side / 120f / FINE
            translate((size.width - side) / 2f, (size.height - side) / 2f) {
                scale(k, k, Offset.Zero) { drawFigure(figure, shapes, lines, t) }
            }
        }
    }
}

/** The figure at [t] of its loop, in the box at [FINE] times its size. */
private fun DrawScope.drawFigure(figure: Figure, shapes: List<Path>, lines: List<Path>, t: Float) {
    val round = { w: Float -> Stroke(w * FINE, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    if (figure.ground) drawLine(GroundLine, Offset(8f * FINE, 111.5f * FINE), Offset(112f * FINE, 111.5f * FINE), strokeWidth = 1.2f * FINE)
    figure.groups.forEachIndexed { i, group ->
        val (dx, dy, deg) = motionAt(group.motion, t)
        val pivot = Offset((group.motion?.pivotX ?: 0f) * FINE, (group.motion?.pivotY ?: 0f) * FINE)
        translate(dx * FINE, dy * FINE) {
            rotate(deg, pivot) {
                drawPath(shapes[i], FigureFill)
                drawPath(shapes[i], FigureLight, style = round(OUTLINE))
            }
        }
    }
    val gold = MustardLight.copy(alpha = 0.85f)
    figure.accents.forEachIndexed { i, line -> drawPath(lines[i], gold, style = round(line.width)) }
    figure.water?.let { w ->
        val from = w.follow?.let { g -> moved(w.x, w.y, figure.groups.getOrNull(g)?.motion, t) } ?: Offset(w.x, w.y)
        for (i in 0 until 5) {
            val fall = ((t * 2 + i / 5f) % 1f)
            val x = from.x + w.spread * (((i * 37) % 11) / 10f - 0.5f)
            val y = from.y + (w.toY - from.y) * fall
            val alpha = sin(fall * PI).toFloat()
            val drop = Path().apply {
                moveTo(x * FINE, (y - 3.4f) * FINE)
                quadraticTo((x + 2.6f) * FINE, (y + 0.8f) * FINE, x * FINE, (y + 2.8f) * FINE)
                quadraticTo((x - 2.6f) * FINE, (y + 0.8f) * FINE, x * FINE, (y - 3.4f) * FINE)
                close()
            }
            drawPath(drop, WaterBlue.copy(alpha = alpha * 0.9f))
        }
    }
}

package io.github.arcm111.dhikra.overlay

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import android.text.style.MetricAffectingSpan
import android.text.style.ReplacementSpan
import android.util.TypedValue
import android.view.View
import android.view.animation.PathInterpolator
import androidx.core.content.res.ResourcesCompat
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.ui.uiDigits
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The surah being recited, as one flowing text, each ayah closed by its number in a gold rosette.
 * [LINES] lines show at once: the line being recited in focus (whole and bright), the ones about it
 * fading and a little smaller. As the recitation goes on, the text glides up to the next line and
 * the focus passes to it; the word being said is lit.
 */
internal class AyahView(context: Context) : View(context) {

    /** The surah laid out: its text, where each ayah starts (0: the basmala, when it opens it), and each ayah's words. */
    private class Surah(
        val sura: Int,
        val layout: StaticLayout,
        val starts: Map<Int, Int>,
        val words: Map<Int, List<IntRange>>,
        val texts: Map<Int, String>,
    )

    private val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = ResourcesCompat.getFont(context, R.font.amiri_quran) ?: Typeface.DEFAULT
        color = INK
    }
    private val numberPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = ResourcesCompat.getFont(context, R.font.ibm_plex_sans_arabic_semibold) ?: Typeface.DEFAULT
        color = INK
        textAlign = Paint.Align.CENTER
    }
    private val lit = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = LIT }
    private var textSizeSp = 0f

    /** What it is asked to show: the surah's ayat (and whether the basmala opens it). */
    private var source: Triple<Int, Boolean, List<String>>? = null
    private var surah: Surah? = null
    private var ayah = 0
    private var word = 0

    /** How far the text is scrolled, and the middle of the line in focus (both in the text's px). */
    private var scroll = 0f
    private var focus = 0f
    private var moving: ValueAnimator? = null
    private val path = Path()
    private val box = RectF()

    /** One line's height, the same for all (the text's own spacing). */
    private val lineHeight: Float
        get() {
            val layout = surah?.layout ?: return paint.fontSpacing
            return layout.height.toFloat() / layout.lineCount
        }

    /** Shows the surah [sura] (its ayat, the basmala first when [basmala]); nothing is done when it is shown already. */
    fun surah(sura: Int, basmala: Boolean, ayat: List<String>) {
        if (source?.first == sura) return
        source = Triple(sura, basmala, ayat)
        surah = null
        ayah = 0
        word = 0
        moving?.cancel()
        if (width > 0) lay(width)
        // A new surah fades in.
        alpha = 0f
        animate().alpha(1f).setDuration(FADE_MS).start()
        requestLayout()
        invalidate()
    }

    /** The [ayah] recited (0: the basmala), its [word]th word lit (from 1; 0: none). */
    fun at(ayah: Int, word: Int) {
        if (ayah == this.ayah && word == this.word) return
        this.ayah = ayah
        this.word = word
        contentDescription = surah?.texts?.get(ayah)
        follow(animated = true)
        invalidate()
    }

    fun setTextSize(sp: Float) {
        if (sp == textSizeSp) return
        textSizeSp = sp
        paint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, resources.displayMetrics)
        numberPaint.textSize = paint.textSize * NUMBER_SIZE
        surah = null
        requestLayout()
        invalidate()
    }

    private fun lay(width: Int) {
        val (sura, basmala, ayat) = source ?: return
        val inner = width - paddingLeft - paddingRight
        if (inner <= 0 || textSizeSp == 0f) return
        val written = SpannableStringBuilder()
        val starts = HashMap<Int, Int>()
        val words = HashMap<Int, List<IntRange>>()
        val texts = HashMap<Int, String>()
        fun add(number: Int, text: String) {
            val ayah = AyahText.of(text)
            val from = written.length
            starts[number] = from
            texts[number] = text
            words[number] = ayah.words.map { (it.first + from)..(it.last + from) }
            written.append(ayah.text)
            ayah.signs.forEach { sign ->
                written.setSpan(ForegroundColorSpan(GOLD), sign.first + from, sign.last + from + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                // As in the reader: the font draws the pause signs so high that they would float between the lines.
                if (ayah.text[sign.first].isPauseSign()) {
                    written.setSpan(LoweredSpan(), sign.first + from, sign.last + from + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
        }
        if (basmala) {
            add(0, io.github.arcm111.dhikra.data.Quran.BASMALA)
            written.append('\n')
        }
        ayat.forEachIndexed { i, text ->
            add(i + 1, text)
            // The ayah's number at its end, on the line of its last word.
            written.append(NO_BREAK_SPACE)
            val at = written.length
            written.append(END_OF_AYAH)
            written.setSpan(RosetteSpan(uiDigits(i + 1)), at, at + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (i < ayat.lastIndex) written.append(' ')
        }
        val layout = StaticLayout.Builder.obtain(written, 0, written.length, paint, inner)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(true)
            .build()
        surah = Surah(sura, layout, starts, words, texts)
        contentDescription = texts[ayah]
        follow(animated = false)
    }

    /** The line in focus: the lit word's, or the ayah's first. */
    private fun focusLine(surah: Surah): Int {
        val at = surah.words[ayah]?.getOrNull(word - 1)?.first ?: surah.starts[ayah] ?: 0
        return surah.layout.getLineForOffset(at)
    }

    /** Brings the line in focus to the middle (or as near as the text's ends let it), gliding there when [animated]. */
    private fun follow(animated: Boolean) {
        val surah = surah ?: return
        val layout = surah.layout
        val line = focusLine(surah)
        val toFocus = (layout.getLineTop(line) + layout.getLineBottom(line)) / 2f
        val shown = LINES * lineHeight
        val toScroll = (toFocus - shown / 2f).coerceIn(0f, maxOf(0f, layout.height - shown))
        moving?.cancel()
        if (!animated || !isLaidOut) {
            scroll = toScroll
            focus = toFocus
            return
        }
        if (toScroll == scroll && toFocus == focus) return
        val fromScroll = scroll
        val fromFocus = focus
        // A line on goes gently; a jump far away (another ayah chosen) a little quicker per line.
        val lines = abs(toFocus - fromFocus) / lineHeight
        moving = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = if (lines <= 1.5f) LINE_MS else JUMP_MS
            interpolator = PathInterpolator(0.4f, 0f, 0.2f, 1f)
            addUpdateListener {
                val t = it.animatedValue as Float
                scroll = fromScroll + (toScroll - fromScroll) * t
                focus = fromFocus + (toFocus - fromFocus) * t
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) { if (moving === animation) moving = null }
            })
            start()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        if (surah == null || surah?.layout?.width != width - paddingLeft - paddingRight) lay(width)
        setMeasuredDimension(width, (LINES * lineHeight).roundToInt() + paddingTop + paddingBottom)
    }

    override fun onDraw(canvas: Canvas) {
        val surah = surah ?: return
        val layout = surah.layout
        val inner = (width - paddingLeft - paddingRight).toFloat()
        val shown = height - paddingTop - paddingBottom
        val lineHeight = lineHeight
        val litRange = surah.words[ayah]?.getOrNull(word - 1)
        val litLine = litRange?.let { layout.getLineForOffset(it.first) }
        canvas.save()
        canvas.clipRect(0, paddingTop, width, paddingTop + shown)
        canvas.translate(paddingLeft.toFloat(), paddingTop - scroll)
        val first = layout.getLineForVertical(scroll.toInt())
        val last = layout.getLineForVertical((scroll + shown).toInt())
        for (line in first..last) {
            val top = layout.getLineTop(line).toFloat()
            val bottom = layout.getLineBottom(line).toFloat()
            val middle = (top + bottom) / 2f
            // How far from the line in focus, in lines: 0 there; the lines about it fade and shrink.
            val away = (abs(middle - focus) / lineHeight).coerceAtMost(2f)
            val near = away.coerceAtMost(1f)
            val alpha = (255 * (1f - (1f - FAR_ALPHA) * near - FARTHER_FADE * (away - near))).roundToInt().coerceIn(0, 255)
            val scale = 1f - (1f - FAR_SCALE) * near
            canvas.save()
            canvas.clipRect(-paddingLeft.toFloat(), top, inner + paddingRight, bottom)
            canvas.scale(scale, scale, inner / 2f, middle)
            canvas.saveLayerAlpha(-paddingLeft.toFloat(), top, inner + paddingRight, bottom, alpha)
            if (litRange != null && litLine == line) drawLit(canvas, layout, litRange, line)
            layout.draw(canvas)
            canvas.restore()
            canvas.restore()
        }
        canvas.restore()
    }

    /** The word being said: a soft gold patch behind it, trimmed to its letters. */
    private fun drawLit(canvas: Canvas, layout: StaticLayout, range: IntRange, line: Int) {
        layout.getSelectionPath(range.first, range.last + 1, path)
        path.computeBounds(box, true)
        val tall = layout.getLineBottom(line) - layout.getLineTop(line)
        val more = LIT_MORE_DP * resources.displayMetrics.density
        box.set(box.left - more, box.top + tall * LIT_TRIM_TOP, box.right + more, box.bottom - tall * LIT_TRIM_BOTTOM)
        canvas.drawRoundRect(box, more * 3, more * 3, lit)
    }

    override fun onDetachedFromWindow() {
        moving?.cancel()
        super.onDetachedFromWindow()
    }

    private fun Char.isPauseSign() = Character.getType(this) == Character.NON_SPACING_MARK.toInt()

    /** A pause sign: a little smaller, and lowered onto its word. */
    private class LoweredSpan : MetricAffectingSpan() {
        override fun updateDrawState(paint: TextPaint) {
            paint.baselineShift += (paint.textSize * 0.45f).roundToInt()
            paint.textSize *= 0.85f
        }

        // Not lowered when measured: the lines with a sign would be taller than the others.
        override fun updateMeasureState(paint: TextPaint) {
            paint.textSize *= 0.85f
        }
    }

    /**
     * An ayah's number in its rosette, as the reader closes each ayah: a gold ring with a thinner
     * one inside and eight small beads round it, the number in the middle. The line keeps its height.
     */
    private inner class RosetteSpan(private val label: String) : ReplacementSpan() {
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = GOLD }
        private val bead = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD }

        private fun width(paint: Paint) = paint.textSize * if (label.length > 2) 1.5f else 1.2f

        override fun getSize(paint: Paint, text: CharSequence?, start: Int, end: Int, fm: Paint.FontMetricsInt?): Int {
            fm?.let { paint.getFontMetricsInt(it) }
            return width(paint).roundToInt()
        }

        override fun draw(canvas: Canvas, text: CharSequence?, start: Int, end: Int, x: Float, top: Int, y: Int, bottom: Int, paint: Paint) {
            val size = paint.textSize
            val cx = x + width(paint) / 2f
            // Centred on the letters' middle, a little above the line they sit on.
            val cy = y - size * 0.3f
            val r = size * if (label.length > 2) 0.52f else 0.42f
            ring.strokeWidth = size * 0.05f
            canvas.drawCircle(cx, cy, r, ring)
            ring.strokeWidth = size * 0.02f
            canvas.drawCircle(cx, cy, r * 0.8f, ring)
            for (i in 0 until 8) {
                val angle = Math.PI / 4 * i + Math.PI / 8
                canvas.drawCircle(cx + (r * 1.12f * cos(angle)).toFloat(), cy + (r * 1.12f * sin(angle)).toFloat(), size * 0.035f, bead)
            }
            numberPaint.textSize = size * if (label.length > 2) NUMBER_SIZE * 0.85f else NUMBER_SIZE
            val metrics = numberPaint.fontMetrics
            canvas.drawText(label, cx, cy - (metrics.ascent + metrics.descent) / 2f, numberPaint)
        }
    }

    private companion object {
        /** The lines shown at once: the one recited, and those about it. */
        const val LINES = 3
        const val INK = 0xF2FFFFFF.toInt()
        const val GOLD = 0xFFE6CF86.toInt()
        const val LIT = 0x6BE6CF86
        const val LIT_TRIM_TOP = 0.2f
        const val LIT_TRIM_BOTTOM = 0.04f
        const val LIT_MORE_DP = 2f
        /** A line away from the one in focus: this bright, this big; further, fainter still. */
        const val FAR_ALPHA = 0.38f
        const val FAR_SCALE = 0.93f
        const val FARTHER_FADE = 0.2f
        /** The number's size in its rosette, of the text's. */
        const val NUMBER_SIZE = 0.38f
        const val LINE_MS = 520L
        const val JUMP_MS = 650L
        const val FADE_MS = 220L
        const val NO_BREAK_SPACE = '\u00A0'
        /** The end of an ayah (۝), drawn as its rosette. */
        const val END_OF_AYAH = '\u06DD'
    }
}

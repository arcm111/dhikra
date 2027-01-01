package io.github.arcm111.dhikra.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.text.TextPaint
import android.view.View
import android.widget.RemoteViews
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ProgramDay
import io.github.arcm111.dhikra.data.ProgramRepository
import io.github.arcm111.dhikra.data.ProgramSection
import io.github.arcm111.dhikra.data.appPrayerTimes
import io.github.arcm111.dhikra.data.isCompleteIn
import io.github.arcm111.dhikra.ui.AppLanguage
import io.github.arcm111.dhikra.ui.localized
import io.github.arcm111.dhikra.ui.prayer.label
import io.github.arcm111.dhikra.ui.today.DayTimeline
import io.github.arcm111.dhikra.ui.today.buildDayTimeline
import io.github.arcm111.dhikra.ui.today.minutesLeft
import io.github.arcm111.dhikra.ui.today.prayerInitial
import io.github.arcm111.dhikra.ui.today.sections
import io.github.arcm111.dhikra.ui.today.sectionsLeft
import io.github.arcm111.dhikra.ui.uiDigits
import java.util.Calendar
import java.util.TimeZone

/**
 * «تقدّم اليوم»: the main view's progress card — the share of the day's steps done on a ring, what
 * is left before the next prayer, the steps done, and a column per prayer time with a small box for
 * each of its sections, gold once finished. A tap opens the app.
 */
internal object ProgressWidget {

    /** Redraws the widgets [ids] from what is kept; returns when they next change by themselves (the next prayer time), if known. */
    fun update(context: Context, manager: AppWidgetManager, ids: IntArray, repository: ProgramRepository, zone: TimeZone, now: Long): Long? {
        val today = ProgramDay.today(context)
        val timetable = repository.loadPrayerCity()?.let { appPrayerTimes(context).timetable(it, today) }
        val store = repository.loadWithoutQuranText()
        val sections = store.active.resolvedWith(store.library).withPrayerTimes(timetable).sections
        val progress = repository.loadProgress(today)
        val clock = Calendar.getInstance(zone).apply { timeInMillis = now }
        val nowMinutes = clock.get(Calendar.HOUR_OF_DAY) * 60 + clock.get(Calendar.MINUTE)
        val timeline = buildDayTimeline(sections, timetable, nowMinutes)
        val done = sections.associate { section -> section.id to section.trackableItems.count { it.isCompleteIn(progress) } }
        ids.forEach { id -> manager.updateAppWidget(id, views(context, timeline, sections, done, manager.getAppWidgetOptions(id))) }
        val period = timeline.prayers.getOrNull(timeline.prayerIndex) ?: return null
        return now - clock.get(Calendar.SECOND) * 1000L + minutesLeft(period.end, nowMinutes) * 60_000L
    }

    private fun views(context: Context, timeline: DayTimeline, sections: List<ProgramSection>, done: Map<String, Int>, options: Bundle): RemoteViews {
        val res = context.localized()
        val rtl = AppLanguage.current.isRtl
        val density = context.resources.displayMetrics.density
        val views = RemoteViews(context.packageName, if (rtl) R.layout.widget_progress else R.layout.widget_progress_ltr)
        views.setOnClickPendingIntent(R.id.progress_root, Widgets.openApp(context, 4))
        views.setImageViewBitmap(R.id.progress_bg, Widgets.ground(context, options, DEFAULT_HEIGHT_DP))

        fun total(section: ProgramSection) = section.trackableItems.size
        fun finished(section: ProgramSection) = done.getValue(section.id) >= total(section)
        val steps = sections.sumOf(::total)
        val stepsDone = done.values.sum()
        val fraction = if (steps == 0) 0f else stepsDone.toFloat() / steps
        views.setImageViewBitmap(R.id.progress_ring, ring((RING_DP * density).toInt(), fraction))
        views.setTextViewText(R.id.progress_share, res.getString(R.string.progress_percent, uiDigits(Math.round(fraction * 100))))
        views.setTextViewText(R.id.progress_title, res.getString(R.string.today_progress))
        views.setTextViewText(R.id.progress_steps, res.getString(R.string.progress_steps, uiDigits(stepsDone), uiDigits(steps)))
        // A widget one row high has room for two lines only.
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: DEFAULT_HEIGHT_DP
        views.setViewVisibility(R.id.progress_steps, if (height < STEPS_FROM_DP) View.GONE else View.VISIBLE)
        // What is left, as on the card.
        val (count, before) = timeline.sectionsLeft(sections) { !finished(it) }
        val message = when {
            steps == 0 -> null
            count == 0 -> res.getString(R.string.progress_all_done)
            before != null -> res.resources.getQuantityString(R.plurals.progress_left_before, count, uiDigits(count), res.getString(before.label))
            else -> res.resources.getQuantityString(R.plurals.progress_left_today, count, uiDigits(count))
        }
        views.setTextViewText(R.id.progress_message, message.orEmpty())
        views.setViewVisibility(R.id.progress_message, if (message == null) View.GONE else View.VISIBLE)

        // The sections, when there is room beside the text.
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 } ?: Widgets.DEFAULT_WIDTH_DP
        val columns = timeline.periods.map { period ->
            Column(period.prayer?.let { prayerInitial(res.getString(it.label)) }.orEmpty(), period.current, period.sections.filter { total(it) > 0 }.map(::finished))
        } + listOfNotNull(timeline.untimed.filter { total(it) > 0 }.takeIf { it.isNotEmpty() }?.let { Column("•", false, it.map(::finished)) })
        val table = if (width < TABLE_FROM_DP || steps == 0) null else table(context, columns, density, rtl)
        views.setViewVisibility(R.id.progress_table, if (table == null) View.GONE else View.VISIBLE)
        if (table != null) {
            views.setImageViewBitmap(R.id.progress_table, table)
            val withSteps = sections.filter { total(it) > 0 }
            views.setContentDescription(R.id.progress_table, res.getString(R.string.progress_sections, uiDigits(withSteps.count(::finished)), uiDigits(withSteps.size)))
        }
        return views
    }

    private class Column(val header: String, val current: Boolean, val boxes: List<Boolean>)

    /** The card's ring: filled clockwise from the top as the steps are done. */
    private fun ring(size: Int, fraction: Float): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = size * 3.5f / 56
            strokeCap = Paint.Cap.ROUND
        }
        val inset = paint.strokeWidth / 2
        val oval = RectF(inset, inset, size - inset, size - inset)
        paint.color = 0x24FFFFFF
        canvas.drawOval(oval, paint)
        paint.color = Widgets.ORANGE
        if (fraction > 0f) canvas.drawArc(oval, -90f, 360 * fraction.coerceAtMost(1f), false, paint)
        return bitmap
    }

    /** The card's table: a column per prayer time under its letter, the one going on in gold, a box for each of its sections. */
    private fun table(context: Context, columns: List<Column>, density: Float, rtl: Boolean): Bitmap {
        val slot = 16 * density
        val box = 6 * density
        val step = 10 * density
        val header = 17 * density
        val rows = columns.maxOf { it.boxes.size }
        val bitmap = Bitmap.createBitmap((slot * columns.size).toInt(), (header + rows * step).toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val text = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 11 * density
            textAlign = Paint.Align.CENTER
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        columns.forEachIndexed { index, column ->
            val x = slot * ((if (rtl) columns.lastIndex - index else index) + 0.5f)
            text.typeface = Widgets.font(context, if (column.current) R.font.ibm_plex_sans_arabic_bold else R.font.ibm_plex_sans_arabic_medium)
            text.color = if (column.current) Widgets.MUSTARD else 0x99FFFFFF.toInt()
            canvas.drawText(column.header, x, 11 * density, text)
            column.boxes.forEachIndexed { row, finished ->
                paint.color = if (finished) DONE else 0x38FFFFFF
                val top = header + row * step
                canvas.drawRoundRect(RectF(x - box / 2, top, x + box / 2, top + box), 1.5f * density, 1.5f * density, paint)
            }
        }
        return bitmap
    }

    /** What is finished, in the app's gold. */
    private const val DONE = 0xFFE5B261.toInt()
    private const val RING_DP = 52
    private const val DEFAULT_HEIGHT_DP = 90
    /** The widget's height from which the steps done are shown (dp). */
    private const val STEPS_FROM_DP = 80
    /** The widget's width from which the sections' table is shown (dp). */
    private const val TABLE_FROM_DP = 270
}

/** «تقدّم اليوم»: the day's progress through the program, as on the main view. */
class DayProgressWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) = updateAsync(context)

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) =
        updateAsync(context)
}

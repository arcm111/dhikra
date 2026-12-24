package io.github.arcm111.dhikra.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Bundle
import android.text.TextPaint
import android.widget.RemoteViews
import androidx.core.content.edit
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.Prayer
import io.github.arcm111.dhikra.data.PrayerThird
import io.github.arcm111.dhikra.data.ProgramDay
import io.github.arcm111.dhikra.data.ProgramRepository
import io.github.arcm111.dhikra.data.TimingChart
import io.github.arcm111.dhikra.data.TimingPeriod
import io.github.arcm111.dhikra.data.appPrayerTimes
import io.github.arcm111.dhikra.data.timingChart
import io.github.arcm111.dhikra.ui.AppLanguage
import io.github.arcm111.dhikra.ui.localized
import io.github.arcm111.dhikra.ui.prayer.label
import io.github.arcm111.dhikra.ui.uiDigits
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * «توقيت الصلاة»: how far into their time the prayers were prayed, by when they were checked off
 * (see [PrayerThird]), over the day, the week, the month or the year — picked in its tabs: a line of
 * the period's scores, the thirds of the time behind it, and how many fell in each.
 */
internal object TimingWidget {

    private const val PREFS = "widget_timing"
    internal const val ACTION_PERIOD = "io.github.arcm111.dhikra.widget.TIMING_PERIOD"
    internal const val EXTRA_PERIOD = "period"

    private val tabs = listOf(
        TimingPeriod.DAY to R.id.timing_day,
        TimingPeriod.WEEK to R.id.timing_week,
        TimingPeriod.MONTH to R.id.timing_month,
        TimingPeriod.YEAR to R.id.timing_year,
    )

    fun period(context: Context, id: Int): TimingPeriod =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("period_$id", null)
            ?.let { name -> TimingPeriod.entries.firstOrNull { it.name == name } } ?: TimingPeriod.WEEK

    fun setPeriod(context: Context, id: Int, period: TimingPeriod) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putString("period_$id", period.name) }

    fun forget(context: Context, ids: IntArray) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { ids.forEach { remove("period_$it") } }

    /** Redraws the widgets [ids] from the prayers kept, as of now ([nowMinutes] in [zone]). */
    fun update(context: Context, manager: AppWidgetManager, ids: IntArray, repository: ProgramRepository, zone: TimeZone, nowMinutes: Int) {
        val log = repository.loadPrayerLog()
        val today = ProgramDay.today(context)
        val times = repository.loadPrayerCity()?.let { appPrayerTimes(context).timetable(it, today) }
        ids.forEach { id ->
            val period = period(context, id)
            val chart = log.timingChart(period, today, times, nowMinutes)
            manager.updateAppWidget(id, views(context, id, period, chart, manager.getAppWidgetOptions(id)))
        }
    }

    private fun views(context: Context, id: Int, period: TimingPeriod, chart: TimingChart, options: Bundle): RemoteViews {
        val res = context.localized()
        val rtl = AppLanguage.current.isRtl
        val views = RemoteViews(context.packageName, if (rtl) R.layout.widget_timing else R.layout.widget_timing_ltr)
        views.setImageViewBitmap(R.id.timing_bg, Widgets.ground(context, options, DEFAULT_HEIGHT_DP))
        views.setOnClickPendingIntent(R.id.timing_title, openApp(context))
        views.setTextViewText(R.id.timing_title, res.getString(R.string.widget_timing_name))
        // Nothing kept yet: said so.
        views.setTextViewText(R.id.timing_label, if (chart.isEmpty) res.getString(R.string.timing_none) else "")
        views.setTextColor(R.id.timing_label, Widgets.SOFT)
        views.setViewVisibility(R.id.timing_label, if (chart.isEmpty) android.view.View.VISIBLE else android.view.View.GONE)
        tabs.forEach { (tab, viewId) ->
            val on = tab == period
            views.setTextViewText(viewId, res.getString(tab.label))
            views.setTextColor(viewId, if (on) Widgets.MUSTARD else Widgets.SOFT)
            views.setInt(viewId, "setBackgroundResource", if (on) R.drawable.widget_glass else 0)
            views.setOnClickPendingIntent(viewId, periodIntent(context, id, tab))
        }
        val (width, height, scale) = size(context, options)
        views.setImageViewBitmap(R.id.timing_chart, draw(context, chart, period, width, height, scale))
        views.setContentDescription(
            R.id.timing_chart,
            res.getString(R.string.widget_timing_name) + " · " + res.getString(period.label) + " · " +
                if (chart.isEmpty) res.getString(R.string.timing_none)
                else res.getString(
                    R.string.timing_spoken,
                    chart.thirds.getValue(PrayerThird.FIRST), chart.thirds.getValue(PrayerThird.SECOND), chart.thirds.getValue(PrayerThird.LAST), chart.missedTotal,
                ),
        )
        return views
    }

    /** The chart's size in pixels, under the title and the tabs, and the pixels to a dp. */
    private fun size(context: Context, options: Bundle): Triple<Int, Int, Float> {
        val density = context.resources.displayMetrics.density
        val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH).takeIf { it > 0 } ?: Widgets.DEFAULT_WIDTH_DP
        val heightDp = (options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: DEFAULT_HEIGHT_DP) - TOP_DP
        val scale = min(density, Widgets.MAX_BITMAP_PX / maxOf(widthDp, heightDp).toFloat())
        return Triple((widthDp * scale).toInt().coerceAtLeast(1), (heightDp.coerceAtLeast(40) * scale).toInt(), scale)
    }

    /**
     * The line of how far into their time the period's prayers were checked off, right to left in
     * Arabic, the time's start at the top and its end at the bottom, its thirds behind it; a dot at
     * each point in its third's colour, a red ring under one with a prayer missed, and under it what
     * each point is.
     */
    private fun draw(context: Context, chart: TimingChart, period: TimingPeriod, width: Int, height: Int, unit: Float): Bitmap {
        val rtl = AppLanguage.current.isRtl
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val side = 16 * unit
        val labels = 18 * unit
        val top = 8 * unit
        val bottom = height - labels - 4 * unit
        // How far into the time: its start at the top, its end at the bottom.
        fun y(fraction: Float) = top + (bottom - top) * fraction
        // The bands' names in a margin at the start, if their bands are tall enough to read them.
        val bandText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Widgets.font(context, R.font.ibm_plex_sans_arabic_regular)
            textSize = 9.5f * unit
            textAlign = if (rtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        val res = context.localized()
        // The time's marks: its start, a third, two thirds, its end (named if there is room).
        val marks = listOf(0f to res.getString(R.string.timing_start), 1f / 3 to uiDigits("1/3"), 2f / 3 to uiDigits("2/3"), 1f to res.getString(R.string.timing_end))
        val bandNames = (bottom - top) / 3 >= bandText.textSize * 1.4f
        val gutter = if (bandNames) marks.maxOf { bandText.measureText(it.second) } + 8 * unit else 0f
        val plotLeft = side + if (rtl) 0f else gutter
        val plotRight = width - side - if (rtl) gutter else 0f
        // Its thirds, top to bottom, each faintly in its colour: the less light the later.
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        PrayerThird.entries.forEachIndexed { i, third ->
            fill.color = (third.argb and 0x00FFFFFF) or 0x22000000
            canvas.drawRect(RectF(plotLeft, y(i / 3f), plotRight, y((i + 1) / 3f)), fill)
        }
        val rule = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x33FFFFFF
            strokeWidth = 1 * unit
            pathEffect = DashPathEffect(floatArrayOf(4 * unit, 4 * unit), 0f)
        }
        listOf(1f / 3, 2f / 3).forEach { canvas.drawLine(plotLeft, y(it), plotRight, y(it), rule) }
        if (bandNames) marks.forEach { (at, name) ->
            bandText.color = 0xB3FFFFFF.toInt()
            // The first and last within the plot, the thirds on their lines.
            val baseline = when (at) {
                0f -> y(at) + bandText.textSize * 0.9f
                1f -> y(at) - bandText.textSize * 0.25f
                else -> y(at) + bandText.textSize / 3
            }
            canvas.drawText(name, if (rtl) width - side else side, baseline, bandText)
        }

        val count = chart.points.size
        fun x(index: Int): Float {
            val share = if (count <= 1) 0.5f else index / (count - 1f)
            return if (rtl) plotRight - (plotRight - plotLeft) * share else plotLeft + (plotRight - plotLeft) * share
        }
        // The line, through the points that have a score (across the days without one).
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Widgets.MUSTARD
            strokeWidth = 2.2f * unit
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        val scored = chart.points.withIndex().filter { it.value != null }
        if (scored.size > 1) {
            val path = Path()
            scored.forEachIndexed { i, (index, score) ->
                if (i == 0) path.moveTo(x(index), y(score!!)) else path.lineTo(x(index), y(score!!))
            }
            canvas.drawPath(path, line)
        }
        val dot = Paint(Paint.ANTI_ALIAS_FLAG)
        val radius = (if (count > 12) 2.6f else 4f) * unit
        // A light rim: the darkest green shows on the dark ground too.
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x99FFFFFF.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * unit
        }
        scored.forEach { (index, fraction) ->
            dot.color = PrayerThird.of(fraction!!).argb
            canvas.drawCircle(x(index), y(fraction), radius, dot)
            canvas.drawCircle(x(index), y(fraction), radius, rim)
        }
        // A prayer missed: a red ring past its time's end.
        val missedRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MISSED
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * unit
        }
        chart.missed.forEachIndexed { index, missed ->
            if (missed > 0) canvas.drawCircle(x(index), y(1f) + radius + 2 * unit, radius * 0.8f, missedRing)
        }

        // What each point is, as many as fit.
        val text = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Widgets.font(context, R.font.ibm_plex_sans_arabic_regular)
            textSize = 11 * unit
            color = Widgets.SOFT
            textAlign = Paint.Align.CENTER
        }
        val names = chart.keys.map { key -> label(context, period, key) }
        var lastEdge: Float? = null
        names.indices.forEach { i ->
            val name = names[i]
            val w = text.measureText(name)
            val cx = x(i).coerceIn(w / 2, width - w / 2)
            val from = cx - w / 2 - 4 * unit
            val to = cx + w / 2 + 4 * unit
            val clear = lastEdge?.let { edge -> if (rtl) to <= edge else from >= edge } ?: true
            if (name.isNotEmpty() && clear) {
                canvas.drawText(name, cx, height - 6 * unit, text)
                lastEdge = if (rtl) from else to
            }
        }
        return bitmap
    }

    /** A point's name: the prayer, the weekday's, the day of the month, or the month. */
    private fun label(context: Context, period: TimingPeriod, key: String): String {
        val arabic = AppLanguage.current == AppLanguage.AR
        return when (period) {
            TimingPeriod.DAY -> Prayer.entries.firstOrNull { it.name == key }?.let { context.localized().getString(it.label) }.orEmpty()
            TimingPeriod.WEEK -> format(key, "yyyy-MM-dd", "EEE", arabic)
            TimingPeriod.MONTH -> uiDigits(key.substringAfterLast('-').trimStart('0'))
            TimingPeriod.YEAR -> format(key, "yyyy-MM", "MMM", arabic)
        }
    }

    private fun format(value: String, pattern: String, skeleton: String, arabic: Boolean): String = runCatching {
        val date = SimpleDateFormat(pattern, Locale.US).parse(value) ?: return ""
        android.icu.text.DateFormat.getInstanceForSkeleton(skeleton, android.icu.util.ULocale(if (arabic) "ar" else "en")).format(date)
    }.getOrDefault("")

    private fun periodIntent(context: Context, id: Int, period: TimingPeriod): PendingIntent = PendingIntent.getBroadcast(
        context,
        id * 10 + period.ordinal,
        Intent(context, PrayerTimingWidget::class.java)
            .setAction(ACTION_PERIOD)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            .putExtra(EXTRA_PERIOD, period.name),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        3,
        Intent(context, io.github.arcm111.dhikra.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private val TimingPeriod.label: Int
        get() = when (this) {
            TimingPeriod.DAY -> R.string.period_day
            TimingPeriod.WEEK -> R.string.period_week
            TimingPeriod.MONTH -> R.string.period_month
            TimingPeriod.YEAR -> R.string.period_year
        }

    /** A prayer missed. */
    private const val MISSED = 0xFFFF8A80.toInt()

    /** The title and the tabs, above the chart (dp). */
    private const val TOP_DP = 78
    private const val DEFAULT_HEIGHT_DP = 180
}

/** «توقيت الصلاة»: the prayers' timing over a period, picked in its tabs. */
class PrayerTimingWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) = refreshNow(context)

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) =
        refreshNow(context)

    override fun onDeleted(context: Context, appWidgetIds: IntArray) = TimingWidget.forget(context, appWidgetIds)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == TimingWidget.ACTION_PERIOD) {
            val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            val period = TimingPeriod.entries.firstOrNull { it.name == intent.getStringExtra(TimingWidget.EXTRA_PERIOD) }
            if (id != AppWidgetManager.INVALID_APPWIDGET_ID && period != null) TimingWidget.setPeriod(context, id, period)
            refreshNow(context)
        } else {
            super.onReceive(context, intent)
        }
    }

    private fun refreshNow(context: Context) {
        val pending = goAsync()
        val app = context.applicationContext
        kotlin.concurrent.thread(name = "widgets") {
            try {
                runCatching { Widgets.updateAll(app) }
            } finally {
                pending.finish()
            }
        }
    }
}

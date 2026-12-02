package io.github.arcm111.dhikra.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.ui.AppLanguage
import io.github.arcm111.dhikra.ui.localized
import io.github.arcm111.dhikra.ui.theme.DhikraTheme
import java.util.Date
import java.util.TimeZone

/**
 * The Hijri calendar widget's months, from a tap on its title: the year's twelve months, the
 * widget's in gold. Picking one only closes it for now — the widget does not change month yet.
 */
class MonthPickerActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.localized())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val now = intent.getLongExtra(EXTRA_TIME, System.currentTimeMillis())
        val zone = intent.getStringExtra(EXTRA_ZONE) ?: TimeZone.getDefault().id
        val (year, months, current) = hijriYear(now + io.github.arcm111.dhikra.data.HijriDate.shift(io.github.arcm111.dhikra.data.HijriDate.offsetDays(this)), zone)
        setContent {
            DhikraTheme {
                MonthPicker(
                    year = year,
                    months = months,
                    current = current,
                    // Not yet: the widget keeps showing its month.
                    onPick = { finish() },
                    onDismiss = { finish() },
                )
            }
        }
    }

    /** The Hijri year of [now] (its name), its months' names, and the index of [now]'s month. */
    private fun hijriYear(now: Long, zone: String): Triple<String, List<String>, Int> {
        val arabic = AppLanguage.current == AppLanguage.AR
        val locale = android.icu.util.ULocale(if (arabic) "ar@calendar=islamic-umalqura;numbers=arab" else "en@calendar=islamic-umalqura")
        val icuZone = android.icu.util.TimeZone.getTimeZone(zone)
        val calendar = android.icu.util.IslamicCalendar(icuZone, android.icu.util.ULocale("ar")).apply {
            calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
            timeInMillis = now
        }
        fun format(skeleton: String, millis: Long) =
            android.icu.text.DateFormat.getInstanceForSkeleton(skeleton, locale).apply { timeZone = icuZone }.format(Date(millis))
        val current = calendar.get(android.icu.util.Calendar.MONTH)
        val year = format("y", now)
        val months = (0 until 12).map { month ->
            calendar.set(android.icu.util.Calendar.MONTH, month)
            calendar.set(android.icu.util.Calendar.DAY_OF_MONTH, 1)
            format("MMMM", calendar.timeInMillis)
        }
        return Triple(year, months, current)
    }

    companion object {
        private const val EXTRA_TIME = "time"
        private const val EXTRA_ZONE = "zone"

        /** Opens the months of the Hijri year of [now] (in [zone]), from the widget. */
        fun intent(context: Context, now: Long, zone: TimeZone): PendingIntent = PendingIntent.getActivity(
            context,
            REQUEST,
            Intent(context, MonthPickerActivity::class.java)
                .putExtra(EXTRA_TIME, now)
                .putExtra(EXTRA_ZONE, zone.id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        private const val REQUEST = 0x4D0
    }
}

/** The year's months, three a row; [current] in gold. */
@Composable
private fun MonthPicker(year: String, months: List<String>, current: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.widget_pick_month) + " · " + year) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                months.chunked(3).forEachIndexed { row, names ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        names.forEachIndexed { column, name ->
                            val index = row * 3 + column
                            val chosen = index == current
                            Surface(
                                onClick = { onPick(index) },
                                shape = MaterialTheme.shapes.medium,
                                color = if (chosen) scheme.tertiaryContainer else scheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, if (chosen) scheme.tertiary else scheme.outlineVariant),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

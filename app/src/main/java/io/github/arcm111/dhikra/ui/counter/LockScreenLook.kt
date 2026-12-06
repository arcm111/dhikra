package io.github.arcm111.dhikra.ui.counter

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.arcm111.dhikra.R
import kotlinx.coroutines.delay
import android.content.res.Resources
import androidx.compose.ui.platform.LocalContext
import java.text.SimpleDateFormat
import java.util.Date

/** The lock screen's own dimming over the wallpaper, for the counter shown over it. */
internal val LockScreenScrim = Color.Black.copy(alpha = 0.55f)

private val grayscale = Paint().apply {
    colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
}

/** Draws what follows in black and white (greys and white: the lock screen's, no colour). */
internal fun Modifier.blackAndWhite(): Modifier = drawWithContent {
    drawIntoCanvas { canvas ->
        canvas.saveLayer(Rect(Offset.Zero, size), grayscale)
        drawContent()
        canvas.restore()
    }
}

/**
 * The time and the day, large and thin at the top, as on the lock screen: in the phone's own
 * language and time format (12 or 24 hours), not the app's; kept to the minute.
 */
@Composable
internal fun LockScreenClock(modifier: Modifier = Modifier) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L - System.currentTimeMillis() % 60_000L)
            now = System.currentTimeMillis()
        }
    }
    // Woken after a while: the time at once, not at the next minute.
    LifecycleResumeEffect(Unit) {
        now = System.currentTimeMillis()
        onPauseOrDispose {}
    }
    val context = LocalContext.current
    // The phone's language (the app may be in another), and its 12- or 24-hour setting.
    val locale = Resources.getSystem().configuration.locales[0]
    val hours24 = remember(locale) { phoneUses24Hours(context, locale) }
    val time = remember(now, locale, hours24) {
        val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, if (hours24) "HHmm" else "hmm")
            // The lock screen shows the time alone, without "am"/"pm".
            .replace(Regex("\\s*a\\s*"), "").trim()
        SimpleDateFormat(pattern, locale).format(Date(now))
    }
    val date = remember(now / 60_000L, locale) {
        runCatching {
            android.icu.text.DateFormat.getInstanceForSkeleton("EEEdMMMM", locale).format(Date(now))
        }.getOrDefault("")
    }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(time, color = Color.White, fontSize = 76.sp, fontWeight = FontWeight.Light, lineHeight = 84.sp, style = LocalTextStyle.current.copy(textDirection = TextDirection.Content))
        if (date.isNotEmpty()) {
            Text(date, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** "Swipe up to unlock" at the bottom: a swipe up anywhere, or a tap here, opens the phone's unlock. */
@Composable
internal fun SwipeUpToUnlock(onUnlock: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.lock_swipe_unlock)
    Column(
        modifier
            .clickable(onClickLabel = label, role = Role.Button, onClick = onUnlock)
            .padding(horizontal = 24.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Filled.KeyboardArrowUp, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(22.dp))
        Text(label, color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * The phone's 12- or 24-hour setting; when it is left to the language ("Use locale default"), the
 * phone's language decides — not the app's, which [android.text.format.DateFormat.is24HourFormat]
 * would follow in the app.
 */
private fun phoneUses24Hours(context: android.content.Context, locale: java.util.Locale): Boolean =
    when (android.provider.Settings.System.getString(context.contentResolver, android.provider.Settings.System.TIME_12_24)) {
        "24" -> true
        "12" -> false
        else -> android.text.format.DateFormat.getBestDateTimePattern(locale, "jmm").let { 'H' in it || 'k' in it }
    }

package io.github.arcm111.dhikra.ui.quran

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.arcm111.dhikra.R
import io.github.arcm111.dhikra.data.ProgramRepository
import io.github.arcm111.dhikra.data.Surah
import io.github.arcm111.dhikra.overlay.CounterOverlayService
import io.github.arcm111.dhikra.recitation.HeardApps
import io.github.arcm111.dhikra.recitation.Playback
import io.github.arcm111.dhikra.recitation.PlayerKeys
import io.github.arcm111.dhikra.recitation.Recitation
import io.github.arcm111.dhikra.recitation.RecitationEnd
import io.github.arcm111.dhikra.recitation.RecitationService
import io.github.arcm111.dhikra.recitation.RecitationState
import io.github.arcm111.dhikra.recitation.RecitationStatus
import io.github.arcm111.dhikra.recitation.message
import io.github.arcm111.dhikra.ui.components.ListenIcon
import io.github.arcm111.dhikra.ui.theme.MustardLight
import io.github.arcm111.dhikra.ui.uiDigits

private const val PREFS = "recitation"
private const val KEY_EXPLAINED = "explained_prompt"

/**
 * Listen to a recitation, or stop: gold while listening. First what to listen to is chosen: the
 * microphone (then only its permission is asked), or the apps; for the apps, the first time,
 * Android's prompt is explained, as it speaks of sharing the screen when only that app's sound is
 * taken; then it comes. Nothing below Android 10, where no app can be heard.
 */
@Composable
internal fun ListenButton(on: Boolean, tint: Color) {
    if (!Recitation.supported || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
    val context = LocalContext.current
    var choosing by remember { mutableStateOf(false) }
    var explaining by remember { mutableStateOf(false) }
    var refused by remember { mutableStateOf(false) }
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) RecitationService.start(context, data)
    }
    // The microphone's permission, asked for it rather than for the apps.
    var forMic by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        when {
            !granted -> refused = true
            forMic -> RecitationService.startMic(context)
            else -> consent.launch(consentIntent(context))
        }
    }
    fun ask() {
        forMic = false
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) consent.launch(consentIntent(context)) else permission.launch(Manifest.permission.RECORD_AUDIO)
    }
    fun askMic() {
        forMic = true
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) RecitationService.startMic(context) else permission.launch(Manifest.permission.RECORD_AUDIO)
    }
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    IconButton(onClick = {
        Recitation.clearEnd()
        when {
            on -> RecitationService.stop(context)
            else -> choosing = true
        }
    }) {
        Icon(ListenIcon, stringResource(if (on) R.string.recitation_stop else R.string.recitation_listen), tint = if (on) MustardLight else tint)
    }
    if (choosing) {
        HeardAppSheet(
            chosen = remember { HeardApps.chosen(context) },
            note = stringResource(R.string.recitation_app_start_note),
            onChoose = { app ->
                choosing = false
                HeardApps.choose(context, app)
                if (prefs.getBoolean(KEY_EXPLAINED, false)) ask() else explaining = true
            },
            onDismiss = { choosing = false },
            extra = { AllowFloating() },
            onMic = { choosing = false; askMic() },
        )
    }
    if (explaining) {
        val app = remember { HeardApps.chosen(context) }
        AlertDialog(
            onDismissRequest = { explaining = false },
            icon = { Icon(ListenIcon, null) },
            title = { Text(stringResource(R.string.recitation_explain_title)) },
            text = {
                val heard = if (app == null) stringResource(R.string.recitation_explain_all) else stringResource(R.string.recitation_explain_app, app.name)
                Text(heard + "\n\n" + stringResource(R.string.recitation_explain_text), Modifier.verticalScroll(rememberScrollState()))
            },
            confirmButton = {
                TextButton(onClick = {
                    explaining = false
                    prefs.edit { putBoolean(KEY_EXPLAINED, true) }
                    ask()
                }) { Text(stringResource(R.string.recitation_explain_go)) }
            },
            dismissButton = { TextButton(onClick = { explaining = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (refused) {
        AlertDialog(
            onDismissRequest = { refused = false },
            title = { Text(stringResource(R.string.recitation_refused_title)) },
            text = { Text(stringResource(R.string.recitation_refused_text)) },
            confirmButton = {
                TextButton(onClick = {
                    refused = false
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()))
                    }
                }) { Text(stringResource(R.string.recitation_refused_settings)) }
            },
            dismissButton = { TextButton(onClick = { refused = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** Asks to be let over the other apps, to show the ayah there as it is recited; nothing once allowed (or turned off in the settings). */
@Composable
private fun AllowFloating() {
    val context = LocalContext.current
    var missing by remember { mutableStateOf(false) }
    // Again on coming back from Android's page.
    LifecycleResumeEffect(Unit) {
        missing = !CounterOverlayService.canShow(context) && ProgramRepository(context.applicationContext).loadOverlayAuto()
        onPauseOrDispose {}
    }
    if (!missing) return
    Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.ayah_float_ask),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri()))
            }
        }) { Text(stringResource(R.string.ayah_float_allow)) }
    }
}

/** Android's prompt to hear the other apps: all of them at once; the one chosen ([HeardApps]) is kept to when listening. */
@RequiresApi(Build.VERSION_CODES.Q)
private fun consentIntent(context: Context): Intent {
    val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
    } else {
        manager.createScreenCaptureIntent()
    }
}

/**
 * What listening is at: the surah and ayah recited, or why none is; the app listened to, tapped to
 * choose another; the way back to it ([onReturn])
 * when the reader has gone elsewhere, and stopping. Nothing when not listening, unless it ended by
 * itself: then it says so.
 */
@Composable
internal fun RecitationStrip(
    recitation: RecitationState,
    surahOf: (Int) -> Surah?,
    /** Whether the reader is away from the recitation. */
    away: Boolean,
    onReturn: () -> Unit,
    container: Color,
    modifier: Modifier = Modifier,
) {
    val ended = recitation.ended
    if (!recitation.on && ended == null) return
    val context = LocalContext.current
    var choosing by remember { mutableStateOf(false) }
    if (choosing) {
        HeardAppSheet(
            chosen = recitation.app,
            note = stringResource(R.string.recitation_app_note),
            onChoose = { app ->
                choosing = false
                if (app != recitation.app?.packageName) {
                    HeardApps.choose(context, app)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) RecitationService.turn(context)
                }
            },
            onDismiss = { choosing = false },
        )
    }
    val place = recitation.place?.takeIf { recitation.status == RecitationStatus.FOLLOWING }
    val surah = place?.let { surahOf(it.sura) }
    val text = when {
        ended == RecitationEnd.SYSTEM -> stringResource(R.string.recitation_ended)
        ended == RecitationEnd.IDLE -> stringResource(R.string.recitation_idle)
        ended == RecitationEnd.FAILED -> stringResource(R.string.recitation_failed)
        place != null && surah != null -> {
            val name = stringResource(R.string.quran_reader_surah, surah.name)
            if (place.ayah > 0) name + "  ·  " + stringResource(R.string.quran_ayah, uiDigits(place.ayah)) else name
        }
        else -> stringResource(recitation.message)
    }
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(container).padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(ListenIcon, null, tint = MustardLight, modifier = Modifier.size(20.dp))
        Column(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                // The app listened to can be changed; the microphone is stopped to pick an app.
                .clickable(enabled = recitation.on && !recitation.mic, onClickLabel = stringResource(R.string.recitation_app_title)) { choosing = true }
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (place != null) FontWeight.SemiBold else FontWeight.Normal,
                color = Color.White,
                modifier = Modifier.semantics { if (place == null) liveRegion = LiveRegionMode.Polite },
            )
            // Which app is listened to: tapped, another.
            if (recitation.on) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (recitation.mic) stringResource(R.string.recitation_mic) else recitation.app?.name ?: stringResource(R.string.recitation_app_all),
                        style = MaterialTheme.typography.labelMedium,
                        color = MustardLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!recitation.mic) Icon(Icons.Filled.ArrowDropDown, null, tint = MustardLight, modifier = Modifier.size(18.dp))
                }
            }
        }
        if (place != null && away) {
            TextButton(onClick = onReturn) { Text(stringResource(R.string.recitation_return), color = MustardLight) }
        }
        // No player to play or pause when the microphone is heard.
        if (recitation.on && !recitation.mic) {
            val playing = recitation.playback == Playback.PLAYING
            val enabled = recitation.playback != Playback.OTHER_APP
            IconButton(onClick = { PlayerKeys.toggle(context) }, enabled = enabled) {
                Icon(
                    painterResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play),
                    stringResource(if (playing) R.string.recitation_pause else R.string.recitation_play),
                    Modifier.size(24.dp),
                    tint = if (enabled) MustardLight else MustardLight.copy(alpha = 0.35f),
                )
            }
        }
        IconButton(onClick = {
            if (recitation.on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) RecitationService.stop(context)
            Recitation.clearEnd()
        }) {
            Icon(
                Icons.Filled.Close,
                stringResource(if (recitation.on) R.string.recitation_stop else R.string.close),
                tint = Color.White.copy(alpha = 0.85f),
            )
        }
    }
}

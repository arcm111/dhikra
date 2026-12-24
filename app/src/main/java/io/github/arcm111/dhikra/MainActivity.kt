package io.github.arcm111.dhikra

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.content.IntentCompat
import io.github.arcm111.dhikra.reminder.ReminderScheduler
import io.github.arcm111.dhikra.ui.DhikraApp
import io.github.arcm111.dhikra.ui.MainViewModel
import io.github.arcm111.dhikra.ui.localized
import io.github.arcm111.dhikra.ui.library.LocalQuranLookup
import io.github.arcm111.dhikra.ui.theme.DhikraTheme
import io.github.arcm111.dhikra.widget.Widgets

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    /** The app's own language (Arabic or English), whatever the device's, see [AppLanguage]. */
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.localized())

    /** Any touch or key: the daily counter tells a screen that slept by itself from the power key by it. */
    override fun onUserInteraction() {
        super.onUserInteraction()
        io.github.arcm111.dhikra.ui.counter.LockScreenCounter.touched()
    }

    /** Leaving for another app: a counter open on the whole screen goes on floating. */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        io.github.arcm111.dhikra.overlay.AutoFloat.leaving(this)
    }

    override fun onResume() {
        super.onResume()
        // Reminders tapped or cleared meanwhile: the group's summary only while two or more show.
        runCatching { io.github.arcm111.dhikra.reminder.AppNotifications.refreshSummary(this) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Every screen starts with the dark green header (or the dark counter), so the status
        // bar always uses light icons; the navigation bar follows the system theme.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            DhikraTheme {
                // The editors pick Quran passages from the bundled Quran text.
                CompositionLocalProvider(LocalQuranLookup provides viewModel.quran) {
                    DhikraApp(viewModel)
                }
            }
        }
    }

    /** Back in front: what a home-screen widget counted meanwhile is read again, and the widgets redrawn. */
    override fun onStart() {
        super.onStart()
        io.github.arcm111.dhikra.overlay.AutoFloat.returned(this)
        io.github.arcm111.dhikra.overlay.AppInFront.tell(true)
        viewModel.reloadFromStorage()
        Widgets.refresh(this)
    }

    /** Another app in front: the ayah of a recitation followed floats over it. */
    override fun onStop() {
        if (!isChangingConfigurations) io.github.arcm111.dhikra.overlay.AppInFront.tell(false)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** Handles reminder taps (open a section) and shared/opened program files (import). */
    private fun handleIntent(intent: Intent) {
        intent.getStringExtra(ReminderScheduler.EXTRA_SECTION_ID)?.let(viewModel::openSection)
        intent.getStringExtra(Widgets.EXTRA_COUNTER_ID)?.let(viewModel::openCounter)

        val programUri: Uri? = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data?.takeIf { it.scheme == "content" }
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            else -> null
        }
        programUri?.let(viewModel::loadImport)
    }
}

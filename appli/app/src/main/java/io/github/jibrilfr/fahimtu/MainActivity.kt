package io.github.jibrilfr.fahimtu

import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import io.github.jibrilfr.fahimtu.data.ThemeMode
import io.github.jibrilfr.fahimtu.reminder.Reminder
import io.github.jibrilfr.fahimtu.ui.AppRoot
import io.github.jibrilfr.fahimtu.ui.theme.applySystemBarStyle
import io.github.jibrilfr.fahimtu.ui.theme.applyWindowNightMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // The app's light or dark mode, applied before the first frame: no light flash at startup,
        // and the status bar icons (time, battery) readable from the first frame.
        val themeMode = app.settings.current.themeMode
        applyWindowNightMode(this, themeMode)
        super.onCreate(savedInstanceState)
        val dark = when (themeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.AUTO -> (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        }
        // Before Android 12, the window mode follows the phone: at least fix the background right away.
        window.setBackgroundDrawable(ColorDrawable(if (dark) 0xFF0F1117.toInt() else 0xFFEDE4D2.toInt()))
        applySystemBarStyle(dark)
        // The automatic reminder time follows the sessions: it is recomputed at each opening.
        Reminder.schedule(this)
        // A new version on GitHub? Every 4 hours at most, in the background, showing nothing if it fails.
        if (savedInstanceState == null) app.updater.checkIfDue()
        // Corrected sounds? A card on the Home screen then offers them.
        if (savedInstanceState == null) app.downloads.checkCorrections()
        setContent { AppRoot(app) }
    }

    /**
     * The app goes to the background: the sound of a word or a letter stops right away (it is not media).
     * Only the recitation continues, with its notification. A screen rotation cuts nothing.
     */
    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) app.player?.shortSounds?.stop()
    }
}

package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.data.AppSettings
import io.github.jibrilfr.fahimtu.ui.components.SoundState
import io.github.jibrilfr.fahimtu.ui.components.autoPlays
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Decision of 17/12/2026 in the evening: no sound by itself. */
class AutoPlayTest {
    @Test
    fun `sounds no longer play by themselves by default`() {
        assertFalse(AppSettings().autoPlaySounds)
        assertFalse(autoPlays(requested = true, settingOn = AppSettings().autoPlaySounds, state = SoundState.AVAILABLE))
    }

    @Test
    fun `with the setting on, a sound plays by itself only where it is asked and available`() {
        assertTrue(autoPlays(requested = true, settingOn = true, state = SoundState.AVAILABLE))
        assertFalse(autoPlays(requested = false, settingOn = true, state = SoundState.AVAILABLE))
        assertFalse(autoPlays(requested = true, settingOn = true, state = SoundState.PACK_MISSING))
        assertFalse(autoPlays(requested = true, settingOn = true, state = SoundState.NO_RECORDING))
    }
}

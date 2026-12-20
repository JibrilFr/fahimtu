package io.github.jibrilfr.fahimtu.ui.quran

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.audio.RecitationState
import io.github.jibrilfr.fahimtu.audio.ShortSound
import io.github.jibrilfr.fahimtu.data.QuranWord
import io.github.jibrilfr.fahimtu.ui.AppContext
import io.github.jibrilfr.fahimtu.ui.LocalAppContext

/** Where the playback bar is on screen: the Quran keeps the recited verse above it. */
object PlaybackZone {
    /** Top of the playback bar, in pixels in the window; null if it is not shown. */
    var barTop by mutableStateOf<Float?>(null)

    /** Top of the preview of the word sheet (opened from the Quran), in pixels in the window; null without a preview. */
    var previewTop by mutableStateOf<Float?>(null)

    /**
     * The word of the verse shown at this place of the window (pixels), set by the Quran screen as long as it is
     * shown; null elsewhere. The sheet in preview uses it: tapping another word of the same verse directly opens its sheet.
     */
    var wordUnderPoint: ((Offset) -> QuranWord?)? = null

    /**
     * Where the verse of the open word is (window pixels, without what the header hides), set by the Quran screen: it
     * stays clear under the preview of the sheet, the rest darkens (decision of 20/12/2026).
     */
    var openVerse by mutableStateOf<Rect?>(null)

    /** Scrolls a verse too long to fit above the preview, by a movement of the finger (pixels); returns what was used. */
    var dragOpenVerse: ((Float) -> Float)? = null
}

/**
 * Recitation started from the Quran tab: like [AppContext.recite], and in addition « Reprendre » follows the verse
 * being heard (the most recent one, reading or listening, wins), even when switching tabs or leaving the app.
 */
fun AppContext.playQuran(surah: Int, fromVerse: Int, toVerse: Int) {
    recite(surah, fromVerse, toVerse)
    val position = ReadingPosition.get(app)
    player.onVerseHeard = { s, v -> position.save(s, v) }
}

/**
 * « Reprendre » › « Écouter » (surah list): opens the surah at the saved verse and starts the recitation from it,
 * with the chosen reciter (downloaded files, otherwise online; without a connection, the usual message).
 */
fun AppContext.resumeListening(surah: Int, verse: Int, verseCount: Int) {
    val fromVerse = verse.coerceIn(1, verseCount)
    val state = player.state.value
    openSurah(surah, verse)
    // This recitation is already there, on this verse (paused, for example): we resume it rather than restart it.
    if (state != null && state.surah == surah && state.verse == fromVerse && state.error == null) {
        if (!state.playing) player.resume()
    } else {
        playQuran(surah, fromVerse, verseCount)
    }
}

/** Play / pause / retry after an error: the same action for all the Play buttons of the Quran. */
fun AppContext.togglePlayback(state: RecitationState?, surah: Int, fromVerse: Int, toVerse: Int) {
    when {
        state == null || state.surah != surah -> playQuran(surah, fromVerse, toVerse)
        state.error != null -> player.retry()
        state.playing -> player.pause()
        else -> player.resume()
    }
}

/** The content of the Play button: a clearly visible loading indicator, otherwise Play or Pause. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlaybackIcon(
    state: RecitationState?,
    size: Dp,
    modifier: Modifier = Modifier,
    playLabel: String = stringResource(R.string.cd_quran_play)
) {
    when {
        state?.loading == true -> LoadingIndicator(modifier.size(size), color = LocalContentColor.current)
        state?.error != null -> Icon(Icons.Rounded.Refresh, stringResource(R.string.cd_common_retry), modifier)
        state?.playing == true -> Icon(Icons.Rounded.Pause, stringResource(R.string.cd_quran_pause), modifier)
        else -> Icon(Icons.Rounded.PlayArrow, if (state != null) stringResource(R.string.cd_common_resume) else playLabel, modifier)
    }
}

/** The verse being said word by word, null when there is none. */
@Composable
internal fun rememberWordByWord(): ShortSound.WordByWord? {
    val current by LocalAppContext.current.sounds.current.collectAsStateWithLifecycle()
    return current as? ShortSound.WordByWord
}

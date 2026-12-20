package io.github.jibrilfr.fahimtu.ui.quran

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.HazeState
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.audio.RecitationState
import io.github.jibrilfr.fahimtu.audio.ShortSound
import io.github.jibrilfr.fahimtu.data.QuranWord
import io.github.jibrilfr.fahimtu.ui.AppContext
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.frostedGlass

/** Where the playback bar is on screen: the Quran keeps the recited verse above it. */
object PlaybackZone {
    /** Top of the playback bar, in pixels in the window; null if it is not shown. */
    var barTop by mutableStateOf<Float?>(null)

    /** Top of the preview of the word sheet (opened from the Quran), in pixels in the window; null without a preview. */
    var previewTop by mutableStateOf<Float?>(null)

    /**
     * The word of the verse shown at this place of the window (pixels), set by the Quran screen as long as it is
     * shown; null elsewhere. The sheet in preview uses it: tapping another word directly opens its sheet.
     */
    var wordUnderPoint: ((Offset) -> QuranWord?)? = null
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

/**
 * Small floating playback bar, above the tab bar, as long as a recitation is in progress:
 * surah and verse, pause / resume, stop. Tapping it brings back to the recited verse.
 */
@Composable
fun PlaybackBar(blurState: HazeState?, modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val playback by ctx.player.state.collectAsStateWithLifecycle()
    val state = playback
    DisposableEffect(state != null) { onDispose { PlaybackZone.barTop = null } }
    if (state == null) return
    if (rememberWordByWord() != null) {
        WordByWordPill(blurState, modifier)
        return
    }
    val surah = ctx.database.surahs.getOrNull(state.surah - 1)
    Row(
        modifier.widthIn(max = 420.dp)
            .onGloballyPositioned { PlaybackZone.barTop = it.positionInWindow().y }
            .frostedGlass(blurState, CircleShape)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), CircleShape)
            .clickable(onClickLabel = stringResource(R.string.cd_quran_go_to_recited_verse)) { ctx.openSurah(state.surah, state.verse) }
            .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(surah?.name ?: "", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                state.error ?: stringResource(R.string.quran_playback_verse, state.verse, state.reciter.label),
                style = MaterialTheme.typography.bodySmall,
                color = if (state.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (state.offline) {
            // Without a connection: the solution is one tap away.
            TextButton(onClick = {
                ctx.player.stop()
                ctx.openSoundDownloads()
            }) { Text(stringResource(R.string.common_download)) }
        } else {
            FilledIconButton(
                onClick = { ctx.togglePlayback(state, state.surah, state.verse, surah?.verseCount ?: state.verse) },
                modifier = Modifier.size(44.dp)
            ) { PlaybackIcon(state, 24.dp) }
        }
        IconButton(onClick = { ctx.player.stop() }) { Icon(Icons.Rounded.Close, stringResource(R.string.cd_common_stop_recitation)) }
    }
}

/**
 * Surah open, without recitation: a small « Écouter » pill stays at the bottom center, above the tabs
 * (same glass as the playback bar). It starts the recitation from the first verse shown, then the playback bar
 * takes its place (see the shell, `MainShell.kt`).
 */
@Composable
fun ListeningPill(blurState: HazeState?, modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val c = MaterialTheme.colorScheme
    val p = ctx.quranPosition
    val verseCount = ctx.database.surahs.getOrNull(p.surah - 1)?.verseCount ?: return
    val fromVerse = p.verse.coerceIn(1, verseCount)
    if (rememberWordByWord() != null) {
        WordByWordPill(blurState, modifier)
        return
    }
    Row(
        modifier
            .frostedGlass(blurState, CircleShape)
            .border(0.5.dp, c.outlineVariant.copy(alpha = 0.6f), CircleShape)
            .clickable(onClickLabel = stringResource(R.string.cd_quran_listen_recitation)) { ctx.playQuran(p.surah, fromVerse, verseCount) }
            .animateContentSize()
            .padding(start = 6.dp, end = 20.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(c.primary), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(22.dp), tint = c.onPrimary)
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(stringResource(R.string.quran_listen), style = MaterialTheme.typography.titleSmall, maxLines = 1)
            // Where the recitation will start from: the verse at the top of the screen (it follows the scrolling).
            Text(
                if (p.verse <= 1) {
                    stringResource(R.string.quran_listen_from_start)
                } else {
                    stringResource(R.string.quran_listen_from_verse, fromVerse)
                },
                style = MaterialTheme.typography.bodySmall,
                color = c.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

/** The verse being said word by word, null when there is none. */
@Composable
internal fun rememberWordByWord(): ShortSound.WordByWord? {
    val current by LocalAppContext.current.sounds.current.collectAsStateWithLifecycle()
    return current as? ShortSound.WordByWord
}

/** In place of « Écouter » while a verse is said word by word: which one, and a touch to stop. */
@Composable
private fun WordByWordPill(blurState: HazeState?, modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val c = MaterialTheme.colorScheme
    val verse = rememberWordByWord()?.verse ?: return
    Row(
        modifier
            .frostedGlass(blurState, CircleShape)
            .border(0.5.dp, c.outlineVariant.copy(alpha = 0.6f), CircleShape)
            .clickable(onClickLabel = stringResource(R.string.cd_common_stop_sound)) { ctx.sounds.stop() }
            .padding(start = 6.dp, end = 20.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(c.primary), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Stop, null, Modifier.size(22.dp), tint = c.onPrimary)
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(stringResource(R.string.quran_word_by_word_playing), style = MaterialTheme.typography.titleSmall, maxLines = 1)
            Text(
                stringResource(R.string.quran_word_by_word_verse, verse),
                style = MaterialTheme.typography.bodySmall,
                color = c.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

package io.github.jibrilfr.fahimtu.ui.quran

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.HazeState
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.audio.RecitationState
import io.github.jibrilfr.fahimtu.audio.ShortSound
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.frostedGlass

/** What the pill at the bottom shows. */
enum class PlayerMode {
    /** Surah open, nothing is playing: « Écouter ». */
    LISTEN,

    /** A verse said word by word. */
    WORD_BY_WORD,

    /** Recitation: surah, verse, reciter, pause, stop. Over the whole width. */
    FULL,

    /** Recitation, while the page scrolls down: the verse and pause. */
    SMALL
}

/** An error always shows in full: its text, and what to do about it. */
fun playerMode(recitation: RecitationState?, wordByWord: Boolean, compact: Boolean): PlayerMode = when {
    wordByWord -> PlayerMode.WORD_BY_WORD
    recitation == null -> PlayerMode.LISTEN
    compact && recitation.error == null -> PlayerMode.SMALL
    else -> PlayerMode.FULL
}

/** The last value that was not null: what disappears keeps its content while it fades out. */
@Composable
private fun <T : Any> rememberLast(value: T?): T? {
    var last by remember { mutableStateOf(value) }
    if (value != null) last = value
    return value ?: last
}

/**
 * The player, above the tab bar: a single pill that changes size and content (decision of 20/12/2026). Small to offer the
 * recitation, it widens when it starts, and becomes small again when the page scrolls down ([compact]), like the tab bar.
 * [onFullHeight], [onSmallHeight]: the room to keep for it.
 */
@Composable
fun PlayerPill(
    blurState: HazeState?,
    compact: Boolean,
    onExpand: () -> Unit,
    onFullHeight: (Int) -> Unit,
    onSmallHeight: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalAppContext.current
    val playback by ctx.player.state.collectAsStateWithLifecycle()
    val wordByWord = rememberWordByWord()
    val recitation = rememberLast(playback)
    val spokenVerse = rememberLast(wordByWord)
    val mode = playerMode(playback, wordByWord != null, compact)
    // Only the recitation counts as a playback bar: the word sheet and the reading leave it room.
    DisposableEffect(playback != null) { onDispose { PlaybackZone.barTop = null } }
    AnimatedContent(
        targetState = mode,
        modifier = modifier
            .onGloballyPositioned { if (playback != null) PlaybackZone.barTop = it.positionInWindow().y }
            .frostedGlass(blurState, CircleShape)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center,
        transitionSpec = {
            (fadeIn(tween(220, delayMillis = 30)) togetherWith fadeOut(tween(150)))
                .using(SizeTransform(clip = false) { _, _ -> spring(dampingRatio = 0.82f, stiffness = 380f) })
        },
        label = "player"
    ) { m ->
        when (m) {
            PlayerMode.LISTEN -> ListenContent(Modifier.onSizeChanged { onSmallHeight(it.height) })
            PlayerMode.WORD_BY_WORD -> spokenVerse?.let { WordByWordContent(it) }
            PlayerMode.FULL -> recitation?.let { FullContent(it, Modifier.onSizeChanged { size -> onFullHeight(size.height) }) }
            PlayerMode.SMALL -> recitation?.let { SmallContent(it, onExpand) }
        }
    }
}

/** A round button, a title and a line below: the three small forms of the pill. */
@Composable
private fun SmallPill(
    title: String,
    detail: String,
    actionLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    button: @Composable () -> Unit
) {
    Row(
        modifier.clickable(onClickLabel = actionLabel, onClick = onClick).animateContentSize()
            .padding(start = 6.dp, end = 20.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        button()
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

/** The round icon of a small pill, when the whole pill is the button. */
@Composable
private fun PillIcon(content: @Composable () -> Unit) {
    Box(Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
        content()
    }
}

/** « Écouter »: starts the recitation from the verse at the top of the screen (it follows the scrolling). */
@Composable
private fun ListenContent(modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val p = ctx.quranPosition
    val verseCount = ctx.database.surahs.getOrNull(p.surah - 1)?.verseCount ?: return
    val fromVerse = p.verse.coerceIn(1, verseCount)
    SmallPill(
        stringResource(R.string.quran_listen),
        if (p.verse <= 1) stringResource(R.string.quran_listen_from_start) else stringResource(R.string.quran_listen_from_verse, fromVerse),
        stringResource(R.string.cd_quran_listen_recitation),
        onClick = { ctx.playQuran(p.surah, fromVerse, verseCount) },
        modifier
    ) { PillIcon { Icon(Icons.Rounded.PlayArrow, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onPrimary) } }
}

/** A verse is being said word by word: which one, and a touch to stop. */
@Composable
private fun WordByWordContent(sound: ShortSound.WordByWord, modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    SmallPill(
        stringResource(R.string.quran_word_by_word_playing),
        stringResource(R.string.quran_word_by_word_verse, sound.verse),
        stringResource(R.string.cd_common_stop_sound),
        onClick = { ctx.sounds.stop() },
        modifier
    ) { PillIcon { Icon(Icons.Rounded.Stop, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onPrimary) } }
}

/** The recitation in small: pause stays one touch away; a touch elsewhere opens the full bar again. */
@Composable
private fun SmallContent(state: RecitationState, onExpand: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val surah = ctx.database.surahs.getOrNull(state.surah - 1)
    SmallPill(
        surah?.name ?: "",
        stringResource(R.string.quran_playback_verse_short, state.verse),
        stringResource(R.string.cd_quran_expand_player),
        onClick = onExpand,
        modifier
    ) { PlayPauseButton(state) }
}

/** The recitation in full. Tapping it brings back to the recited verse. */
@Composable
private fun FullContent(state: RecitationState, modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val surah = ctx.database.surahs.getOrNull(state.surah - 1)
    Row(
        modifier.widthIn(max = 420.dp).fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.cd_quran_go_to_recited_verse)) { ctx.returnToVerse(state.surah, state.verse) }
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
            PlayPauseButton(state)
        }
        IconButton(onClick = { ctx.player.stop() }) { Icon(Icons.Rounded.Close, stringResource(R.string.cd_common_stop_recitation)) }
    }
}

@Composable
private fun PlayPauseButton(state: RecitationState) {
    val ctx = LocalAppContext.current
    val verseCount = ctx.database.surahs.getOrNull(state.surah - 1)?.verseCount ?: state.verse
    FilledIconButton(
        onClick = { ctx.togglePlayback(state, state.surah, state.verse, verseCount) },
        modifier = Modifier.size(44.dp)
    ) { PlaybackIcon(state, 24.dp) }
}

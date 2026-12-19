package io.github.jibrilfr.fahimtu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.ui.AppContext
import io.github.jibrilfr.fahimtu.ui.LocalAppContext

/** Can this word be listened to? */
enum class SoundState { AVAILABLE, PACK_MISSING, NO_RECORDING }

/**
 * The small attached words (ـهُ, ـكَ…) have no recording: in recitation, they are never pronounced alone.
 * For them, no sound button at all, rather than a button that does not work.
 */
fun AppContext.soundState(wordId: Int): SoundState = when {
    !isWordAudioAvailable() -> SoundState.PACK_MISSING
    player.wordFile(wordId).exists() -> SoundState.AVAILABLE
    else -> SoundState.NO_RECORDING
}

/**
 * Does a word play by itself when it appears? Only if the screen asks for it ([requested]), the setting « Lire les
 * sons automatiquement » is on (off by default, decision of 17/12/2026 in the evening) and the sound is there.
 */
fun autoPlays(requested: Boolean, settingOn: Boolean, state: SoundState): Boolean = requested && settingOn && state == SoundState.AVAILABLE

/** The normal sound circle, everywhere (cards, lists, choices, corrections, word sheet). */
val SOUND_BUTTON_SIZE = 40.dp

/** The large sound circle: the question of a listening game, where the sound is the whole question. */
val LARGE_SOUND_BUTTON_SIZE = 80.dp

/**
 * The sound circle, the same everywhere in the app: a speaker in a circle on a transparent accent background, never
 * the icon alone. Touch target of at least 48 dp, even when the circle is smaller. Two sizes: [SOUND_BUTTON_SIZE] and
 * [LARGE_SOUND_BUTTON_SIZE]. [SoundButton] uses it for words; the Alphabet syllables use it directly.
 */
@Composable
fun SoundCircle(
    onClick: () -> Unit,
    description: String?,
    modifier: Modifier = Modifier,
    size: Dp = SOUND_BUTTON_SIZE,
    icon: ImageVector = Icons.AutoMirrored.Rounded.VolumeUp
) {
    val c = MaterialTheme.colorScheme
    // Announced as a button by TalkBack.
    Box(
        modifier.minimumInteractiveComponentSize().size(size).clip(CircleShape).background(c.primaryContainer.copy(alpha = 0.7f))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, description, tint = c.onPrimaryContainer, modifier = Modifier.size(size * 0.55f)) }
}

/**
 * The sound button of a word: the [SoundCircle] (or an "Écouter" pill with [withLabel], no longer used in the app).
 * Without the pack, a download icon leads to the offline sounds. [autoPlay]: the word plays by itself when it appears,
 * if the setting « Lire les sons automatiquement » is on (see [autoPlays]).
 */
@Composable
fun SoundButton(
    wordId: Int,
    modifier: Modifier = Modifier,
    withLabel: Boolean = false,
    autoPlay: Boolean = false,
    size: Dp = SOUND_BUTTON_SIZE
) {
    val ctx = LocalAppContext.current
    // Updated when a pack is downloaded or deleted.
    val diskVersion by ctx.downloads.diskVersion.collectAsStateWithLifecycle()
    val state = remember(wordId, diskVersion) { ctx.soundState(wordId) }
    if (state == SoundState.NO_RECORDING) return
    if (autoPlays(autoPlay, ctx.settings.current.autoPlaySounds, state)) LaunchedEffect(wordId) { ctx.playWord(wordId) }
    val c = MaterialTheme.colorScheme
    val action = { if (state == SoundState.AVAILABLE) ctx.playWord(wordId) else ctx.openSoundDownloads("mots") }
    val icon = if (state == SoundState.AVAILABLE) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.CloudDownload
    val description = stringResource(if (state == SoundState.AVAILABLE) R.string.cd_common_listen else R.string.cd_common_download_sounds)
    if (withLabel) {
        Row(
            modifier.clip(CircleShape).background(c.primaryContainer.copy(alpha = 0.7f)).clickable(onClick = action)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = c.onPrimaryContainer, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(if (state == SoundState.AVAILABLE) R.string.common_listen else R.string.common_download_sound),
                color = c.onPrimaryContainer,
                style = MaterialTheme.typography.labelLarge
            )
        }
    } else {
        SoundCircle(action, description, modifier, size, icon)
    }
}

/**
 * The pronunciation of a word (if shown) with its sound button next to it.
 * [withSound] false: the pronunciation alone (the word sheet puts the sound button in its row of actions).
 */
@Composable
fun Pronunciation(word: Word, modifier: Modifier = Modifier, autoPlay: Boolean = false, withSound: Boolean = true) {
    val display = LocalDisplayOptions.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (display.phonetics) {
            Text(
                if (display.academicPhonetics) word.academicPhonetic else word.frenchPhonetic,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (withSound) SoundButton(word.id, autoPlay = autoPlay)
    }
}

/** The pronunciation of a word still to be guessed: only with the setting « Toujours ». */
@Composable
fun QuestionPhonetic(word: Word, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.titleMedium) {
    val display = LocalDisplayOptions.current
    if (!display.phoneticsOnQuestions) return
    Text(
        if (display.academicPhonetics) word.academicPhonetic else word.frenchPhonetic,
        modifier,
        style = style,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

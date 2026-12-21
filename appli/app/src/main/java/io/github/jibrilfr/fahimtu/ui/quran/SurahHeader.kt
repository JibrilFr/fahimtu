package io.github.jibrilfr.fahimtu.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Abc
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.audio.RecitationState
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.pluralText

/**
 * The large header of the open surah, first item of the reading list: actions (back, go to verse, text size, phonetics, translation),
 * name and meaning, share of the words understood, highlighting switch, one-time tip, basmala.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SurahHeader(
    number: Int,
    name: String,
    meaning: String?,
    verseCount: Int,
    understood: Int,
    playback: RecitationState?,
    highlight: Boolean,
    translationsVisible: Boolean,
    phoneticsVisible: Boolean,
    translationName: String,
    showTip: Boolean,
    onTipDismiss: () -> Unit,
    onTextSize: () -> Unit,
    onGoToVerse: (() -> Unit)?
) {
    val ctx = LocalAppContext.current
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        // Action bar: always the same buttons, at the same place. Listening is at the bottom of the screen
        // (« Écouter » pill, then playback bar), always within thumb's reach.
        Row(Modifier.height(52.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { ctx.closeSurah() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_quran_surah_list))
            }
            Spacer(Modifier.weight(1f))
            onGoToVerse?.let {
                IconButton(onClick = it) { Icon(Icons.Rounded.FormatListNumbered, stringResource(R.string.cd_quran_go_to_verse)) }
            }
            IconButton(onClick = onTextSize) { Icon(Icons.Rounded.FormatSize, stringResource(R.string.cd_quran_text_size)) }
            // Two switches side by side: lit when on, like a selected chip.
            HeaderToggle(phoneticsVisible, Icons.Rounded.Abc, stringResource(R.string.cd_quran_phonetics_toggle)) {
                ctx.settings.update { it.copy(quranPhonetics = !it.quranPhonetics) }
            }
            HeaderToggle(translationsVisible, Icons.Rounded.Translate, stringResource(R.string.cd_quran_translation_toggle)) {
                ctx.settings.update { it.copy(translationsVisible = !it.translationsVisible) }
            }
            Spacer(Modifier.width(4.dp))
        }
        // The title fits on one line (it shrinks rather than being cut in the middle of a word), the subtitle below.
        Text(
            name,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = MaterialTheme.typography.headlineMedium.fontSize),
            modifier = Modifier.padding(start = 8.dp, top = 4.dp)
        )
        Text(
            listOfNotNull(
                meaning,
                stringResource(R.string.quran_header_surah_number, number),
                pluralText(R.plurals.quran_verse_count, verseCount, verseCount)
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
            color = c.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp)
        )
        playback?.error?.let { error ->
            Row(Modifier.padding(start = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(error, color = c.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                if (playback.offline) {
                    TextButton(onClick = {
                        ctx.player.stop()
                        ctx.openSoundDownloads()
                    }) { Text(stringResource(R.string.common_download)) }
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(20.dp))
                .background(c.surfaceContainerLow).padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 4.dp)
        ) {
            Text(stringResource(R.string.quran_understood_share, understood), style = MaterialTheme.typography.bodyMedium)
            // The whole row is the switch: easier to touch, and TalkBack reads its name.
            Row(
                Modifier.toggleable(highlight, role = Role.Switch) { v -> ctx.settings.update { it.copy(highlightKnown = v) } },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.quran_highlight_known),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onSurfaceVariant
                    )
                    if (highlight) {
                        Text(
                            stringResource(R.string.quran_highlight_legend),
                            style = MaterialTheme.typography.labelSmall,
                            color = c.onSurfaceVariant
                        )
                    }
                }
                Switch(highlight, onCheckedChange = null, Modifier.padding(vertical = 8.dp))
            }
        }
        if (translationsVisible) {
            Text(
                stringResource(R.string.quran_translation_name, translationName),
                style = MaterialTheme.typography.labelSmall,
                color = c.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, top = 6.dp)
            )
        }
        // Once: nothing shows that the words and the verse numbers can be tapped.
        if (showTip) {
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).background(c.secondaryContainer)
                    .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Lightbulb, null, Modifier.size(20.dp), tint = c.onSecondaryContainer)
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.quran_tip_tap),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSecondaryContainer
                )
                TextButton(onClick = onTipDismiss) { Text(stringResource(R.string.common_ok)) }
            }
        }
        if (number != 1 && number != 9) {
            ArabicText(BASMALA, size = 26f, modifier = Modifier.fillMaxWidth().padding(top = 16.dp))
            if (phoneticsVisible) {
                val academic = LocalDisplayOptions.current.academicPhonetics
                val words = BASMALA.split(' ')
                Text(
                    remember(academic) {
                        words.mapIndexed { i, w -> VersePhonetics.transcribe(w, academic, pause = i == words.lastIndex) }.joinToString(" ")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = c.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** The compact header that stays at the top once the large header has scrolled away: back, surah name, go to verse. */
@Composable
internal fun CompactSurahHeader(number: Int, name: String, onTextSize: () -> Unit, onGoToVerse: (() -> Unit)?) {
    val ctx = LocalAppContext.current
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)
            .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
            .height(COMPACT_HEADER_HEIGHT)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { ctx.closeSurah() }) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_quran_surah_list))
        }
        Text(
            stringResource(R.string.quran_compact_title, number, name),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        onGoToVerse?.let {
            IconButton(onClick = it) { Icon(Icons.Rounded.FormatListNumbered, stringResource(R.string.cd_quran_go_to_verse)) }
        }
        IconButton(onClick = onTextSize) { Icon(Icons.Rounded.FormatSize, stringResource(R.string.cd_quran_text_size)) }
    }
}

/** « Aller au verset »: a number, and the reading moves there. */
@Composable
internal fun GoToVerseDialog(verseCount: Int, onDismiss: () -> Unit, onChoose: (Int) -> Unit) {
    var input by remember { mutableStateOf("") }
    val n = input.toIntOrNull()?.takeIf { it in 1..verseCount }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.quran_go_to_verse_title)) },
        text = {
            OutlinedTextField(
                input,
                { t -> input = t.filter(Char::isDigit).take(3) },
                label = { Text(stringResource(R.string.quran_go_to_verse_field, verseCount)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { n?.let(onChoose) })
            )
        },
        confirmButton = {
            TextButton(onClick = { n?.let(onChoose) }, enabled = n != null) { Text(stringResource(R.string.quran_go_to_verse_confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } }
    )
}

/** A switch of the action bar: the icon alone, on a lit background when it is on. */
@Composable
private fun HeaderToggle(on: Boolean, icon: ImageVector, description: String, onToggle: () -> Unit) {
    val c = MaterialTheme.colorScheme
    IconToggleButton(
        checked = on,
        onCheckedChange = { onToggle() },
        colors = IconButtonDefaults.iconToggleButtonColors(
            checkedContainerColor = c.secondaryContainer,
            checkedContentColor = c.onSecondaryContainer
        )
    ) { Icon(icon, description) }
}

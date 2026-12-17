package io.github.jibrilfr.fahimtu.ui.home

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.audio.DownloadKind
import io.github.jibrilfr.fahimtu.audio.GlobalDownload
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.Tab
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.TileShape
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors

/** One of the next new words: the Arabic, the pronunciation, the meaning, and how many times it comes back in the Quran. */
@Composable
internal fun NextWordTile(word: Word, kept: Boolean) {
    val ctx = LocalAppContext.current
    val display = LocalDisplayOptions.current
    Row(
        Modifier.fillMaxWidth().clip(TileShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClickLabel = stringResource(R.string.cd_common_open_sheet)) { ctx.nav.open(Screen.WordSheet(word.id)) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.widthIn(min = 80.dp), contentAlignment = Alignment.Center) {
            ArabicText(word.arabic, size = 24f, color = LocalAppColors.current.categoryColor(word.category), lineHeightFactor = 1.6f)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            val phonetic = if (!display.phonetics) {
                null
            } else if (display.academicPhonetics) {
                word.academicPhonetic
            } else {
                word.frenchPhonetic
            }
            Text(
                listOfNotNull(phonetic?.takeIf { it.isNotBlank() }, word.meaning.takeIf { it.isNotBlank() }).joinToString(" · "),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                pluralStringResource(R.plurals.home_occurrences, word.occurrences, word.occurrences),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (kept) {
            Icon(
                Icons.Rounded.Bookmark,
                stringResource(R.string.cd_common_kept),
                Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/**
 * The round download button of the Home screen, on the left of the gear (decision of 17/12/2026 in the evening): an
 * arrow pointing down in a circle that fills up. It shows during any download, whether notifications are allowed or
 * not, and redraws at each step without recomputing the whole Home screen. It opens « Sons hors ligne », or shows the
 * update card ([onShowUpdate]) when it is the new version that is downloading.
 */
@Composable
internal fun DownloadButton(onShowUpdate: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val sounds by ctx.downloads.states.collectAsStateWithLifecycle()
    val update by ctx.app.updater.downloadState.collectAsStateWithLifecycle()
    val current = GlobalDownload.of(sounds, update)
    // The last download stays drawn while the button fades out.
    var shown by remember { mutableStateOf(current) }
    if (current != null) shown = current
    AnimatedVisibility(current != null, modifier, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
        val d = shown ?: return@AnimatedVisibility
        val c = MaterialTheme.colorScheme
        val progress by animateFloatAsState(d.progress, label = "download")
        val description = d.description
        Box(
            Modifier.minimumInteractiveComponentSize().size(40.dp).clip(CircleShape)
                .clickable(
                    role = Role.Button,
                    onClickLabel = if (d.kind == DownloadKind.SOUNDS) stringResource(R.string.cd_common_open_offline_sounds) else null
                ) {
                    if (d.kind == DownloadKind.SOUNDS) ctx.openSoundDownloads() else onShowUpdate()
                }
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(34.dp),
                color = if (d.paused) c.outline else c.primary,
                trackColor = c.outlineVariant,
                strokeWidth = 3.dp,
                gapSize = 0.dp
            )
            Icon(Icons.Rounded.ArrowDownward, null, tint = c.onSurface, modifier = Modifier.size(18.dp))
        }
    }
}

/** Preference file of the Home screen and key of the hidden alphabet card (stored values: do not change). */
private const val HOME_PREFS = "accueil"
private const val KEY_ALPHABET_CARD_HIDDEN = "carte_alphabet_masquee"

/**
 * For those who said they cannot read Arabic and do not have the Alphabet tab (decision of 16/12/2026):
 * a small card that adds and opens it. The cross hides it for good.
 */
@Composable
internal fun AlphabetCard() {
    val ctx = LocalAppContext.current
    val prefs = remember { ctx.app.getSharedPreferences(HOME_PREFS, Context.MODE_PRIVATE) }
    var hidden by remember { mutableStateOf(prefs.getBoolean(KEY_ALPHABET_CARD_HIDDEN, false)) }
    if (hidden) return
    Row(
        Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .clickable(onClickLabel = stringResource(R.string.cd_home_alphabet_open), role = Role.Button) {
                ctx.settings.update { it.copy(alphabetTab = true) }
                ctx.nav.closeAll()
                ctx.nav.tab = Tab.ALPHABET
            }
            .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArabicText("أ ب ت", size = 22f, color = MaterialTheme.colorScheme.onSecondaryContainer)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.home_alphabet_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                stringResource(R.string.home_alphabet_text),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
        IconButton(onClick = {
            prefs.edit { putBoolean(KEY_ALPHABET_CARD_HIDDEN, true) }
            hidden = true
        }) {
            Icon(Icons.Rounded.Close, stringResource(R.string.cd_home_alphabet_hide), tint = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

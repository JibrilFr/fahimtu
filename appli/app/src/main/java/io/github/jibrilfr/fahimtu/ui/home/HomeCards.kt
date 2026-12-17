package io.github.jibrilfr.fahimtu.ui.home

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.review.LearningPath
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.ScrollToTopEffect
import io.github.jibrilfr.fahimtu.ui.SessionType
import io.github.jibrilfr.fahimtu.ui.Tab
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.LongPressMenu
import io.github.jibrilfr.fahimtu.ui.components.ScreenTitle
import io.github.jibrilfr.fahimtu.ui.components.TILE_SPACING
import io.github.jibrilfr.fahimtu.ui.components.TileShape
import io.github.jibrilfr.fahimtu.ui.components.UpdateCard
import io.github.jibrilfr.fahimtu.ui.components.WindowBounds
import io.github.jibrilfr.fahimtu.ui.countLabel
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import io.github.jibrilfr.fahimtu.ui.words.ATTACHED_WORDS_LESSON
import io.github.jibrilfr.fahimtu.ui.words.TipBadge
import io.github.jibrilfr.fahimtu.ui.words.TipIcon
import kotlin.math.roundToInt

/** One of the next new words: the Arabic, the pronunciation, the meaning, and how many times it comes back in the Quran. */
@Composable
internal fun NextWordTile(word: Word, kept: Boolean) {
    val ctx = LocalAppContext.current
    val display = LocalDisplayOptions.current
    Row(
        Modifier.fillMaxWidth().clip(TileShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClickLabel = "Ouvrir la fiche") { ctx.nav.open(Screen.WordSheet(word.id)) }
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
                "${word.occurrences} fois dans le Coran",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (kept) Icon(Icons.Rounded.Bookmark, "Dans les mots gardés", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
    }
}

/** The download of the sounds, apart: it redraws at each step without recomputing the whole Home screen. */
@Composable
internal fun DownloadBanner() {
    val ctx = LocalAppContext.current
    val downloads by ctx.downloads.states.collectAsStateWithLifecycle()
    // "mots", "alphabet", "noms": identifiers of the sound packs (stored values).
    val active = downloads.filterKeys { it == "mots" || it == "alphabet" || it == "noms" }.values.filter { it.active }
    if (active.isEmpty()) return
    val progress = active.minOf { it.progress }
    Row(
        Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow).clickable(onClickLabel = "Ouvrir Sons hors ligne") {
                ctx.openSoundDownloads()
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(progress = { progress }, modifier = Modifier.size(20.dp), strokeWidth = 3.dp)
        Spacer(Modifier.width(12.dp))
        val text = when {
            active.all { it.waitingForWifi && it.offline } -> "Sons en pause : pas de connexion"
            active.all { it.waitingForWifi } -> "Sons en attente du Wi-Fi"
            else -> "Téléchargement des sons… ${(progress * 100).roundToInt()} %"
        }
        Text(text, style = MaterialTheme.typography.bodyMedium)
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
            .clickable(onClickLabel = "Ajouter et ouvrir l’onglet Alphabet", role = Role.Button) {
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
                "Apprends à lire l’arabe",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                "Des leçons courtes, lettre par lettre. L’onglet Alphabet s’ajoute en bas.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
        IconButton(onClick = {
            prefs.edit { putBoolean(KEY_ALPHABET_CARD_HIDDEN, true) }
            hidden = true
        }) {
            Icon(Icons.Rounded.Close, "Masquer ce message", tint = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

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

/** Home (specification, §6): progress, session of the day, next new words. */
@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val cards by ctx.progress.cards.collectAsStateWithLifecycle()
    val activeDays by ctx.progress.activeDays.collectAsStateWithLifecycle()
    val settings by ctx.settings.settings.collectAsStateWithLifecycle()
    val today = ctx.today()
    val path = remember(cards, today) { LearningPath(ctx.database.words, ctx.database.totalOccurrences, cards, today) }

    val understood = remember(path) { path.understood() }
    val seen = remember(path) { path.seen() }
    val remaining = remember(path, settings.goal) { path.remainingForGoal(settings.goal) }
    val toReview = remember(path) { path.dueWords().size }
    val learnedToday = path.learnedToday()
    val queue = remember(path) { path.newWordQueue() }
    // No more new words announced than there are left to learn.
    val newToday = (settings.pace - learnedToday).coerceAtLeast(0).coerceAtMost(queue.size)
    val streak = LearningPath.streak(activeDays, today)

    val scroll = rememberScrollState()
    ScrollToTopEffect { scroll.animateScrollTo(0) }

    // The tip « Les petits mots collés »: a card under the session of the day, until it is done.
    // The long press lifts it (the rest of the screen blurred) with « Marquer comme faite », as in the Alphabet.
    val lessons by ctx.progress.lessons.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val blur = rememberHazeState()
    var tipMenu by remember { mutableStateOf<Rect?>(null) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    BackHandler(enabled = tipMenu != null) { tipMenu = null }
    val markTipDone: () -> Unit = {
        tipMenu = null
        ctx.progress.markLessonDone(ATTACHED_WORDS_LESSON)
    }

    Box(modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInWindow() }) {
        // The top margin stays outside the scrolling area: the content no longer goes under the clock.
        Column(
            Modifier.fillMaxSize().hazeSource(blur).statusBarsPadding().verticalScroll(scroll)
                .padding(horizontal = 16.dp).padding(top = 16.dp, bottom = LocalBottomPadding.current)
        ) {
            // ---------------------------------------------------------------- header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(start = 4.dp)) {
                    ScreenTitle("Accueil")
                    if (streak >= 2) {
                        Text(
                            "$streak jours de suite",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = { ctx.nav.open(Screen.Settings) }) { Icon(Icons.Rounded.Settings, "Réglages") }
            }
            Spacer(Modifier.height(16.dp))

            // ---------------------------------------------------------------- progress: what you understand, what you have seen
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(onClickLabel = "Voir ma progression", role = Role.Button) { ctx.nav.open(Screen.MyProgress) }
                    .padding(start = 24.dp, end = 16.dp, top = 18.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Tu comprends",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    // Makes it visible that the card can be touched.
                    Text("Ma progression", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(end = 8.dp)) {
                    Text(
                        "${formatPercent(understood)} %",
                        fontSize = 64.sp,
                        lineHeight = 64.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-2).sp,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "des mots du Coran",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(bottom = 8.dp)
                    )
                }
                Column(Modifier.padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UnderstandingBar(understood, seen, settings.goal)
                    UnderstandingLegend(understood, seen)
                    Text(
                        goalSentence(settings.goal, understood, remaining),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            // ---------------------------------------------------------------- session of the day: the big pill of the mock-up
            val nothingToDo = toReview == 0 && newToday == 0
            Row(
                // Flexible height: with a large font, the pill grows instead of being cut.
                Modifier.fillMaxWidth().heightIn(min = 80.dp).clip(RoundedCornerShape(40.dp)).background(MaterialTheme.colorScheme.primary)
                    .clickable(onClickLabel = "Lancer la séance", role = Role.Button) {
                        ctx.nav.open(Screen.Session(if (nothingToDo) SessionType.LEARN else SessionType.ALL))
                    }
                    .padding(start = 26.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        when {
                            nothingToDo -> "Séance terminée"
                            toReview > 0 && newToday == 0 -> "Révision du jour"
                            else -> "Séance du jour"
                        },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        when {
                            nothingToDo && queue.isEmpty() -> "Tu as vu tous les mots"

                            nothingToDo -> "Encore 5 mots ?"

                            else -> listOfNotNull(
                                toReview.takeIf { it > 0 }?.let { countLabel(it, "mot") + " à revoir" },
                                newToday.takeIf { it > 0 }?.let { countLabel(it, "nouveau mot", "nouveaux mots") },
                                // Non-breaking spaces: « environ 7 min » is not cut before « min ».
                                "environ\u00A0${LearningPath.durationMinutes(toReview, newToday)}\u00A0min"
                            ).joinToString(" · ")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onPrimary),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.PlayArrow, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp)) }
            }
            if (!nothingToDo && toReview > 0 && newToday > 0) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { ctx.nav.open(Screen.Session(SessionType.REVIEW)) }) { Text("Seulement réviser") }
                    Text("·")
                    TextButton(onClick = { ctx.nav.open(Screen.Session(SessionType.LEARN)) }) { Text("Seulement apprendre") }
                }
            } else {
                Spacer(Modifier.height(12.dp))
            }

            // ---------------------------------------------------------------- the tip to see once
            AnimatedVisibility(
                visible = ATTACHED_WORDS_LESSON !in lessons,
                enter = fadeIn(),
                exit = fadeOut() + shrinkVertically()
            ) {
                TipCard(
                    hidden = tipMenu != null,
                    onOpenMenu = { r ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        tipMenu = r
                    },
                    onComplete = markTipDone
                )
            }

            // ---------------------------------------------------------------- summary of the day
            val reviewedToday = cards.values.count { it.lastReviewDay == today && it.seenOn != today }
            if (reviewedToday + learnedToday > 0) {
                Text(
                    "Aujourd’hui : " + listOfNotNull(
                        reviewedToday.takeIf { it > 0 }?.let { countLabel(it, "mot revu", "mots revus") },
                        learnedToday.takeIf { it > 0 }?.let { countLabel(it, "nouveau mot", "nouveaux mots") }
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    textAlign = TextAlign.Center
                )
            }

            // ---------------------------------------------------------------- new version on GitHub
            UpdateCard(settings.checkForUpdates)

            // ---------------------------------------------------------------- learning to read Arabic
            if (!settings.alphabetKnown && !settings.alphabetTab) AlphabetCard()

            // ---------------------------------------------------------------- sounds being downloaded
            DownloadBanner()

            // ---------------------------------------------------------------- next new words, as spaced tiles
            if (queue.isNotEmpty()) {
                // With a large font, the counter goes under the title instead of cutting it into two lines.
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp, start = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.Bottom
                ) {
                    Text("Prochains nouveaux mots", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(end = 12.dp))
                    Text(
                        "$learnedToday / ${settings.pace} aujourd’hui",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)),
                    verticalArrangement = Arrangement.spacedBy(TILE_SPACING)
                ) {
                    queue.take(5).forEach { w -> NextWordTile(w, kept = cards[w.id]?.kept == true) }
                }
            }
        }

        tipMenu?.let { r ->
            LongPressMenu(
                bounds = r,
                origin = origin,
                blurSource = blur,
                shape = TIP_SHAPE,
                label = "Marquer comme faite",
                icon = Icons.Rounded.CheckCircle,
                onDismiss = { tipMenu = null },
                onAction = markTipDone
            ) { TipCardContent() }
        }
    }
}

private val TIP_SHAPE = RoundedCornerShape(24.dp)

/**
 * « Avant de commencer : les petits mots collés » (decision of 17/12/2026): a tip to see only once, not a series of
 * lessons. Touching opens it; the long press offers « Marquer comme faite » (also for TalkBack).
 * [hidden]: the card is lifted by the long-press menu.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TipCard(hidden: Boolean, onOpenMenu: (Rect) -> Unit, onComplete: () -> Unit) {
    val ctx = LocalAppContext.current
    val bounds = remember { WindowBounds() }
    val open = { ctx.nav.open(Screen.AttachedWordsLesson) }
    val longPress = {
        bounds.rect?.let(onOpenMenu)
        Unit
    }
    Box(
        Modifier.fillMaxWidth().padding(bottom = 12.dp)
            .onGloballyPositioned { bounds.rect = it.boundsInWindow() }
            .graphicsLayer { alpha = if (hidden) 0f else 1f }
            .clip(TIP_SHAPE)
            .combinedClickable(onClick = open, onLongClick = longPress, onLongClickLabel = "Marquer comme faite")
            .clearAndSetSemantics {
                contentDescription = "Avant de commencer : les petits mots collés. Astuce à voir une fois, 3 minutes."
                role = Role.Button
                onClick(label = "Ouvrir l’astuce") {
                    open()
                    true
                }
                onLongClick(label = "Marquer comme faite") {
                    longPress()
                    true
                }
                customActions = listOf(
                    CustomAccessibilityAction("Marquer comme faite") {
                        onComplete()
                        true
                    }
                )
            }
    ) { TipCardContent() }
}

@Composable
private fun TipCardContent() {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(TIP_SHAPE).background(c.secondaryContainer)
            .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(c.tertiaryContainer), contentAlignment = Alignment.Center) {
            Icon(TipIcon, null, tint = c.onTertiaryContainer, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "Avant de commencer : les petits mots collés",
                style = MaterialTheme.typography.titleSmall,
                color = c.onSecondaryContainer
            )
            Text(
                "« et », « par », « le »… collés au début ou à la fin des mots : apprends à les reconnaître.",
                style = MaterialTheme.typography.bodySmall,
                color = c.onSecondaryContainer
            )
            TipBadge(Modifier.padding(top = 2.dp))
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.onSecondaryContainer)
    }
}

/** One of the next new words: the Arabic, the pronunciation, the meaning, and how many times it comes back in the Quran. */
@Composable
private fun NextWordTile(word: Word, kept: Boolean) {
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
private fun DownloadBanner() {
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
private fun AlphabetCard() {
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

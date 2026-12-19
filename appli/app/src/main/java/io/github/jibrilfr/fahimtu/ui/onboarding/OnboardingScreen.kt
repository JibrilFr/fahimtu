package io.github.jibrilfr.fahimtu.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jibrilfr.fahimtu.FahimtuApp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.audio.Downloads
import io.github.jibrilfr.fahimtu.data.WordDatabase
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.rememberAppHaptics
import io.github.jibrilfr.fahimtu.ui.pluralText
import io.github.jibrilfr.fahimtu.ui.theme.ArabicFont
import java.util.Locale
import kotlin.math.ceil

/**
 * First launch (specification, §5): welcome, then direct questions, and finally the download of the sounds.
 */
@Composable
fun OnboardingScreen(app: FahimtuApp, database: WordDatabase, modifier: Modifier = Modifier) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var alphabetKnown by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var phonetics by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var goal by rememberSaveable { mutableStateOf<Int?>(null) }
    var pace by rememberSaveable { mutableStateOf<Int?>(null) }
    var plurals by rememberSaveable { mutableStateOf(false) }
    var forms by rememberSaveable { mutableStateOf(false) }

    val tiers = remember(database) {
        listOf(80, 90, 95).associateWith { p -> database.words.count { (it.tier ?: 999) <= p } }
    }
    val lastStep = 6

    fun finish() {
        app.settings.update {
            it.copy(
                onboardingDone = true,
                alphabetKnown = alphabetKnown == true,
                alphabetTab = alphabetKnown != true,
                phonetics = phonetics ?: (alphabetKnown != true),
                goal = goal ?: 80,
                pace = pace ?: 10,
                pluralsModule = plurals,
                formsModule = forms
            )
        }
    }

    BackHandler(enabled = step > 0) { step-- }

    Column(modifier.fillMaxSize().safeDrawingPadding()) {
        // The top bar fades in when leaving the welcome screen.
        AnimatedVisibility(visible = step > 0, enter = fadeIn(), exit = fadeOut()) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (step > 0) step-- }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_common_back))
                }
                Spacer(Modifier.weight(1f))
                StepDots((step - 1).coerceAtLeast(0), lastStep)
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.width(48.dp))
            }
        }
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val direction = if (targetState > initialState) 1 else -1
                slideInHorizontally { it * direction } togetherWith slideOutHorizontally { -it * direction }
            },
            modifier = Modifier.weight(1f),
            label = "step"
        ) { s ->
            when (s) {
                0 -> WelcomeStep(tiers[80] ?: 451) { step = 1 }

                // One answer = one touch, which moves to the next step. Nothing is checked in advance.
                1 -> QuestionStep(
                    s,
                    lastStep,
                    stringResource(R.string.onboarding_alphabet_title),
                    stringResource(R.string.onboarding_alphabet_text),
                    options = listOf(
                        ChoiceOption(stringResource(R.string.onboarding_alphabet_yes), null, alphabetKnown == true) {
                            alphabetKnown = true
                            step = 2
                        },
                        ChoiceOption(stringResource(R.string.onboarding_alphabet_no), null, alphabetKnown == false) {
                            alphabetKnown = false
                            step = 2
                        }
                    )
                )

                2 -> QuestionStep(
                    s,
                    lastStep,
                    stringResource(R.string.onboarding_phonetics_title),
                    stringResource(R.string.onboarding_phonetics_text),
                    options = listOf(
                        ChoiceOption(
                            stringResource(R.string.onboarding_phonetics_yes),
                            stringResource(R.string.onboarding_phonetics_yes_detail),
                            phonetics == true,
                            recommended = alphabetKnown == false
                        ) {
                            phonetics = true
                            step = 3
                        },
                        ChoiceOption(
                            stringResource(R.string.onboarding_phonetics_no),
                            stringResource(R.string.onboarding_phonetics_no_detail),
                            phonetics == false
                        ) {
                            phonetics = false
                            step = 3
                        }
                    )
                )

                3 -> QuestionStep(
                    s,
                    lastStep,
                    stringResource(R.string.onboarding_goal_title),
                    stringResource(R.string.onboarding_goal_text),
                    options = listOf(80, 90, 95).map { p ->
                        val words = tiers[p] ?: 0
                        val referencePace = 10
                        ChoiceOption(
                            stringResource(R.string.onboarding_goal_option, p),
                            stringResource(
                                R.string.onboarding_goal_detail,
                                formatThousands(words),
                                durationLabel(words, referencePace),
                                referencePace
                            ),
                            goal == p,
                            recommended = p == 80
                        ) {
                            goal = p
                            step = 4
                        }
                    }
                )

                4 -> QuestionStep(
                    s,
                    lastStep,
                    stringResource(R.string.onboarding_pace_title),
                    stringResource(R.string.onboarding_pace_text),
                    options = listOf(5, 10, 15).map { r ->
                        ChoiceOption(
                            pluralText(R.plurals.onboarding_pace_option, r, r),
                            stringResource(R.string.onboarding_pace_detail, durationLabel(tiers[goal ?: 80] ?: 0, r)),
                            pace == r,
                            recommended = r == 10
                        ) {
                            pace = r
                            step = 5
                        }
                    }
                )

                5 -> QuestionStep(
                    s,
                    lastStep,
                    stringResource(R.string.onboarding_modules_title),
                    stringResource(R.string.onboarding_modules_text),
                    // The reading direction is forced left to right (« singulier → pluriel », as French is read), and
                    // each Arabic word is isolated (FSI … PDI) so that it is not put back in Arabic order.
                    options = listOf(
                        ChoiceOption(
                            stringResource(R.string.onboarding_plurals_title),
                            stringResource(R.string.onboarding_plurals_detail),
                            plurals,
                            checkbox = true,
                            example = "\u2068قَلْب\u2069 → \u2068قُلُوب\u2069",
                            note = stringResource(R.string.onboarding_plurals_note)
                        ) { plurals = !plurals },
                        ChoiceOption(
                            stringResource(R.string.onboarding_forms_title),
                            stringResource(R.string.onboarding_forms_detail),
                            forms,
                            checkbox = true,
                            example = "\u2068قَالَ\u2069 → \u2068يَقُولُ\u2069, \u2068قُلْ\u2069",
                            note = stringResource(R.string.onboarding_forms_note)
                        ) { forms = !forms }
                    ),
                    buttonLabel = stringResource(R.string.common_continue),
                    onContinue = { step = 6 }
                )

                else -> {
                    // The Alphabet and Letter names packs only for those who learn to read; the size comes from the catalog.
                    // "alphabet", "noms": identifiers of the sound packs (stored values).
                    val packs = remember(alphabetKnown) {
                        app.downloads.catalog.value.filter { (it.id != "alphabet" && it.id != "noms") || alphabetKnown != true }
                    }
                    val size = Downloads.formatSize(packs.sumOf { it.size })
                    val waitForWifi = remember { app.settings.current.wifiOnly && !app.downloads.isOnWifi() }
                    QuestionStep(
                        s,
                        lastStep,
                        stringResource(R.string.onboarding_sounds_title),
                        stringResource(
                            if (packs.any { it.id == "alphabet" }) {
                                R.string.onboarding_sounds_text_with_alphabet
                            } else {
                                R.string.onboarding_sounds_text
                            },
                            size
                        ),
                        options = listOf(
                            ChoiceOption(
                                stringResource(R.string.onboarding_sounds_yes),
                                // « Wi-Fi uniquement » is on by default: without Wi-Fi, we wait instead of using the data plan.
                                stringResource(
                                    if (waitForWifi) R.string.onboarding_sounds_wait_wifi else R.string.onboarding_sounds_background
                                ),
                                false,
                                recommended = true
                            ) {
                                packs.forEach { app.downloads.downloadPack(it) }
                                finish()
                            },
                            ChoiceOption(stringResource(R.string.common_later), null, false) { finish() }
                        )
                    )
                }
            }
        }
    }
}

/** 1074 → « 1 074 » (thousands separated by a space, as in French). */
private fun formatThousands(n: Int): String = String.format(Locale.FRANCE, "%,d", n).replace('\u202F', '\u00A0')

@Composable
private fun durationLabel(words: Int, pace: Int): String {
    val days = ceil(words / pace.toDouble()).toInt()
    return when {
        days < 14 -> pluralText(R.plurals.onboarding_duration_days, days, days)
        days < 60 -> ceil(days / 7.0).toInt().let { pluralText(R.plurals.onboarding_duration_weeks, it, it) }
        else -> ceil(days / 30.0).toInt().let { pluralText(R.plurals.onboarding_duration_months, it, it) }
    }
}

@Composable
private fun WelcomeStep(wordsFor80: Int, onContinue: () -> Unit) {
    // The button stays fixed at the bottom (like « Continuer »): in landscape, the rest scrolls above it.
    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ArabicText("فَهِمْتُ", size = 64f, color = MaterialTheme.colorScheme.primary)
            Text("Fahimtu", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.onboarding_app_meaning), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(40.dp))
            Text(
                pluralText(R.plurals.onboarding_welcome_words, wordsFor80, wordsFor80),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
        }
        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp).heightIn(min = 56.dp)) {
            Text(stringResource(R.string.common_start), style = MaterialTheme.typography.titleMedium)
        }
    }
}

private class ChoiceOption(
    val title: String,
    val detail: String?,
    val selected: Boolean,
    val checkbox: Boolean = false,
    val recommended: Boolean = false,
    /** An example in Arabic, shown large above the detail. */
    val example: String? = null,
    /** A small note under the detail (e.g. « + le jeu Pluriels »). */
    val note: String? = null,
    val action: () -> Unit
)

@Composable
private fun QuestionStep(
    number: Int,
    total: Int,
    title: String,
    subtitle: String,
    options: List<ChoiceOption>,
    buttonLabel: String? = null,
    onContinue: () -> Unit = {}
) {
    // TalkBack announces the step at each screen change: « Étape 3 sur 6 : Ton objectif ».
    val stepTitle = stringResource(R.string.cd_onboarding_step_title, number, total, title)
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp).semantics { paneTitle = stepTitle }) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(24.dp))
            Text(
                title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.height(12.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(32.dp))
            // Single choices form a group (radio buttons); the checkboxes stay independent.
            Column(if (options.none { it.checkbox }) Modifier.selectableGroup() else Modifier) {
                options.forEach { o ->
                    OptionCard(o)
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
        // Only the checkbox question (modules) has a button to confirm.
        if (buttonLabel != null) {
            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp).heightIn(min = 56.dp)
            ) { Text(buttonLabel, style = MaterialTheme.typography.titleMedium) }
        }
    }
}

@Composable
private fun OptionCard(o: ChoiceOption) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    // Role and state for TalkBack: checkbox (checked or not) or radio button (selected or not).
    val haptics = rememberAppHaptics()
    val action = if (o.checkbox) {
        Modifier.toggleable(value = o.selected, role = Role.Checkbox, onValueChange = {
            haptics.toggle(it)
            o.action()
        })
    } else {
        Modifier.selectable(selected = o.selected, role = Role.RadioButton, onClick = {
            haptics.click()
            o.action()
        })
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (o.selected) c.primaryContainer else c.surfaceContainerLow)
            // A border on the cards not chosen: they stand out from the background, even in light mode.
            .border(if (o.selected) 2.dp else 1.dp, if (o.selected) c.primary else c.outlineVariant, shape)
            .then(action)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            if (o.recommended) {
                Text(
                    stringResource(R.string.onboarding_recommended),
                    Modifier.padding(bottom = 4.dp).clip(CircleShape).background(c.primary).padding(horizontal = 8.dp, vertical = 2.dp),
                    color = c.onPrimary,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Text(o.title, style = MaterialTheme.typography.titleMedium, color = if (o.selected) c.onPrimaryContainer else c.onSurface)
            if (o.example != null) {
                Text(
                    o.example,
                    // The Arabic is read by TalkBack through the French detail, more useful to a beginner.
                    Modifier.padding(vertical = 2.dp).clearAndSetSemantics {},
                    color = if (o.selected) c.onPrimaryContainer else c.onSurface,
                    style = TextStyle(fontFamily = ArabicFont, fontSize = 24.sp, lineHeight = 40.sp, textDirection = TextDirection.Ltr)
                )
            }
            if (o.detail != null) {
                Text(
                    o.detail,
                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                    color = if (o.selected) c.onPrimaryContainer else c.onSurfaceVariant
                )
            }
            if (o.note != null) {
                Text(
                    o.note,
                    Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (o.selected) c.onPrimaryContainer else c.primary
                )
            }
        }
        if (o.checkbox) {
            Box(
                Modifier.size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (o.selected) c.primary else c.surfaceContainerLow)
                    // Empty box clearly visible: a border, not only a pale background.
                    .border(2.dp, if (o.selected) c.primary else c.outline, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) { if (o.selected) Icon(Icons.Rounded.Check, null, tint = c.onPrimary, modifier = Modifier.size(18.dp)) }
        }
    }
}

@Composable
private fun StepDots(active: Int, total: Int) {
    val description = stringResource(R.string.cd_onboarding_step, active + 1, total)
    Row(
        Modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(total) { i ->
            Box(
                Modifier.height(6.dp).width(if (i == active) 22.dp else 6.dp).clip(CircleShape)
                    .background(if (i <= active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest)
            )
        }
    }
}

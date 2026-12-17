package io.github.jibrilfr.fahimtu

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.printToLog
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import io.github.jibrilfr.fahimtu.ui.quantityText

// Tools shared by the interface tests: texts of the app, waits, and ways to find what is on screen.

/** Long enough for the first copy of the word database on a slow emulator. */
const val LONG_WAIT_MS = 60_000L

val targetContext: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

val testApp: FahimtuApp get() = targetContext.applicationContext as FahimtuApp

/** A text of the app, as displayed (`strings.xml`). */
fun text(@StringRes id: Int, vararg args: Any): String = targetContext.getString(id, *args)

/** A plural of the app, with the rules of the language of the texts (see `ui/Plurals.kt`). */
fun plural(@PluralsRes id: Int, count: Int): String = targetContext.resources.quantityText(id, count, count)

/**
 * Starts at Home without going through the first launch: the onboarding is marked done with simple answers
 * (alphabet known, so no Alphabet tab) and [pace] new words per day. Sounds never play by themselves.
 */
fun skipOnboarding(pace: Int = 5) = testApp.settings.update {
    it.copy(onboardingDone = true, alphabetKnown = true, alphabetTab = false, pace = pace, autoPlaySounds = false)
}

fun launchApp(): ActivityScenario<MainActivity> = ActivityScenario.launch(MainActivity::class.java)

/** A node whose click action has this label (`onClickLabel`, read by TalkBack: « Ouvrir la fiche »…). */
fun hasClickLabel(label: String) = SemanticsMatcher("click label is \"$label\"") {
    it.config.getOrNull(SemanticsActions.OnClick)?.label == label
}

fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

/** A node that shows some text (any text). */
fun hasAnyText() = SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)

fun hasNoRole() = SemanticsMatcher.keyNotDefined(SemanticsProperties.Role)

/** True if at least one node matches (false while the interface is not there yet). */
fun ComposeTestRule.exists(matcher: SemanticsMatcher): Boolean =
    runCatching { onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)

/** Writes what is on screen in the log (tag « UiTest »), to understand a failure from the logcat of the test. */
fun ComposeTestRule.logScreen() {
    runCatching { onAllNodes(isRoot()).onFirst().printToLog("UiTest") }
}

/** Waits for [condition]; on failure, the screen is written in the log first. */
fun ComposeTestRule.waitOrLog(timeoutMs: Long = LONG_WAIT_MS, condition: () -> Boolean) {
    try {
        waitUntil(timeoutMs, condition)
    } catch (e: ComposeTimeoutException) {
        logScreen()
        throw e
    }
}

/** Waits until a node matches: never a fixed pause. */
fun ComposeTestRule.waitFor(matcher: SemanticsMatcher, timeoutMs: Long = LONG_WAIT_MS) = waitOrLog(timeoutMs) { exists(matcher) }

fun ComposeTestRule.waitForText(text: String, timeoutMs: Long = LONG_WAIT_MS) = waitFor(hasText(text), timeoutMs)

/** Waits until no node matches any more. */
fun ComposeTestRule.waitForGone(matcher: SemanticsMatcher, timeoutMs: Long = LONG_WAIT_MS) = waitOrLog(timeoutMs) { !exists(matcher) }

/** Waits for Home after a launch (the word database may still be prepared). */
fun ComposeTestRule.waitForHome() = waitForText(text(R.string.home_session_today))

/** Touches a tab of the bottom bar (its name is always given to TalkBack, even when it is not written). */
fun ComposeTestRule.openTab(@StringRes name: Int) {
    val tab = hasRole(Role.Tab) and hasContentDescription(text(name))
    waitFor(tab)
    onNode(tab).performClick()
}

package io.github.jibrilfr.fahimtu

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * « Garder » a word: from the Words tab (« Tous »), open the first word, keep it, come back. The Words tab shows a badge,
 * the word is in « Mots gardés », and looking at them removes the badge.
 */
@RunWith(AndroidJUnit4::class)
class KeepWordTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun keepAWordFromItsSheet() {
        skipOnboarding()
        launchApp().use {
            compose.waitForHome()
            compose.openTab(R.string.app_tab_words)
            compose.waitForText(text(R.string.words_empty_my_words))
            compose.onNode(hasText(text(R.string.words_selection_all)) and hasClickAction()).performClick()

            // The first word of the list (the most frequent one). Its line reads « phonetics, meaning, … ».
            val row = hasRole(Role.Button) and hasClickLabel(text(R.string.cd_common_open_sheet))
            compose.waitFor(row)
            val first = compose.onAllNodes(row).onFirst()
            val description = first.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].first()
            val start = description.substringBefore(", ")
            first.performClick()

            compose.waitForText(text(R.string.words_sheet_keep))
            compose.onNodeWithText(text(R.string.words_sheet_keep)).performClick()
            compose.waitForText(text(R.string.words_sheet_kept))
            assertEquals(1, testApp.progress.cards.value.values.count { it.kept })
            // Closed with its handle (« Fermer la fiche », as with TalkBack).
            compose.onNode(hasClickLabel(text(R.string.cd_words_sheet_close))).performSemanticsAction(SemanticsActions.OnClick)
            compose.waitForGone(hasText(text(R.string.words_sheet_kept)))

            // Badge on the Words tab: one new kept word.
            val badge = hasContentDescription(plural(R.plurals.cd_app_new_kept_words, 1))
            compose.waitFor(badge)

            // « Mots gardés (1) »: the word is there, marked as kept; the badge goes away.
            val keptChoice = hasText(text(R.string.words_selection_kept_with_count, 1)) and hasClickAction()
            compose.onNode(keptChoice).performClick()
            compose.waitFor(keptChoice and isSelected())
            val keptRow = row and hasContentDescription(text(R.string.cd_words_row_kept_part), substring = true)
            compose.waitFor(keptRow)
            val keptRows = compose.onAllNodes(keptRow).fetchSemanticsNodes()
            assertEquals(1, keptRows.size)
            assertTrue(keptRows.single().config[SemanticsProperties.ContentDescription].first().startsWith(start))
            compose.waitForGone(badge)
        }
    }
}

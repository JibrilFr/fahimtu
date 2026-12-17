package io.github.jibrilfr.fahimtu

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The Quran: search « baqara » in the list of surahs, open Al-Baqara, touch a word and see its meaning in its sheet. */
@RunWith(AndroidJUnit4::class)
class QuranTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun searchASurahAndOpenAWord() {
        skipOnboarding()
        launchApp().use {
            compose.waitForHome()
            compose.openTab(R.string.app_tab_quran)

            compose.waitFor(hasSetTextAction())
            compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("baqara")
            // The tile reads « Sourate 2, Al-Baqara, … »: the comma avoids « Sourate 20 ».
            val surah2 = hasContentDescription(text(R.string.cd_quran_tile_surah, 2) + ",", substring = true)
            compose.waitFor(surah2)
            compose.waitForGone(hasContentDescription(text(R.string.cd_quran_tile_surah, 1) + ",", substring = true))
            compose.onNode(surah2).performClick()

            // A word of the first verses that has its meaning here (« … »): its description gives it.
            val (open, close) = text(R.string.cd_quran_word_meaning, "|").split("|")
            val word = hasClickLabel(text(R.string.cd_quran_see_word_meaning)) and hasContentDescription(open, substring = true)
            compose.waitFor(word)
            val node = compose.onAllNodes(word).onFirst()
            val description = node.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].first()
            val meaning = description.substringAfter(open).substringBefore(close).trimEnd(',', ';', '.', ' ')
            node.performClick()

            // The sheet: the meaning of the word in this verse, in large (« … »), and « Garder ».
            compose.waitForText(text(R.string.quran_word_meaning_here, meaning))
            compose.waitFor(hasText(text(R.string.words_sheet_keep)))
        }
    }
}

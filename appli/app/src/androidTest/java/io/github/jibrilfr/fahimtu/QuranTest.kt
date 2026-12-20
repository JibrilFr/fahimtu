package io.github.jibrilfr.fahimtu

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.jibrilfr.fahimtu.ui.quran.PlaybackZone
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

            // Two fingers apart: the text grows, and no word opens.
            compose.onRoot().performTouchInput {
                pinch(center - Offset(0f, 60f), center - Offset(0f, 260f), center + Offset(0f, 60f), center + Offset(0f, 260f))
            }
            compose.waitUntil(5_000) { testApp.settings.current.quranTextSize > 1f }
            assertEquals(1f, testApp.settings.current.arabicSize)
            assertFalse(compose.exists(hasText(text(R.string.words_sheet_keep))))
            // The compact header, if it has replaced the large one, comes last.
            val percent = (testApp.settings.current.quranTextSize * 100).roundToInt()
            compose.onAllNodesWithContentDescription(text(R.string.cd_quran_text_size)).onLast().performClick()
            compose.waitForText(text(R.string.quran_text_size_title, percent))
            compose.onNodeWithContentDescription(text(R.string.cd_common_close)).performClick()
            compose.waitForGone(hasText(text(R.string.quran_text_size_title, percent)))
            // A word well inside the screen: the first ones may have gone under the header.
            val visible = compose.onAllNodes(word).fetchSemanticsNodes().indexOfFirst { it.boundsInRoot.top > 700f }
            val node = compose.onAllNodes(word)[visible]
            val description = node.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].first()
            val meaning = description.substringAfter(open).substringBefore(close).trimEnd(',', ';', '.', ' ')

            // A long press on the verse: its menu; a touch elsewhere closes it.
            node.performTouchInput { longClick() }
            compose.waitForText(text(R.string.quran_menu_listen_from_verse))
            compose.onNodeWithContentDescription(text(R.string.cd_common_close_menu)).performClick()
            compose.waitForGone(hasText(text(R.string.quran_menu_listen_from_verse)))
            node.performClick()

            // The sheet: the meaning of the word in this verse, in large (« … »), and « Garder ».
            compose.waitForText(text(R.string.quran_word_meaning_here, meaning))
            compose.waitFor(hasText(text(R.string.words_sheet_keep)))

            // Its verse stays clear, whole, above the sheet.
            compose.waitOrLog {
                val sheet = PlaybackZone.previewTop
                val verse = PlaybackZone.openVerse
                sheet != null && verse != null && verse.height > 0f && verse.bottom <= sheet
            }

            // Its sound: a long press offers the word on its own or in its verse.
            compose.onNodeWithContentDescription(text(R.string.cd_quran_listen_word_in_verse)).performTouchInput { longClick() }
            compose.waitForText(text(R.string.common_listen_single))
            compose.waitForText(text(R.string.common_listen_in_verse))
        }
    }
}

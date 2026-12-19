package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.ui.Navigator
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.SessionType
import io.github.jibrilfr.fahimtu.ui.Tab
import io.github.jibrilfr.fahimtu.ui.games.GameType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The open screens are saved as text when Android closes the app: exactly the same ones must come back. */
class NavigationTest {
    @Test
    fun everyScreenComesBackUnchanged() {
        val screens = listOf(
            Screen.Session(SessionType.REVIEW),
            Screen.WordSheet(12),
            Screen.WordSheet(34, Reference(2, 255)),
            Screen.WordSheet(56, Reference(1, 3, 2)),
            Screen.Verses(78),
            Screen.Game(GameType.QUIZ, "tous|p90", 10),
            Screen.Settings,
            Screen.Downloads,
            Screen.AlphabetLesson("lettres_1"),
            Screen.MyProgress,
            Screen.AttachedWordsLesson,
            Screen.AttachedWordsMiniLesson(2),
            Screen.SessionHistory,
            Screen.HistoryDay(20_000),
            Screen.About
        )
        screens.forEach { assertEquals(it, Navigator.decode(Navigator.encode(it))) }
    }

    /** The saved lines keep their old French values: a state saved by the previous version is still understood. */
    @Test
    fun savedValuesKeepTheirOldNames() {
        val sep = "\u001F"
        assertEquals("seance${sep}REVISER", Navigator.encode(Screen.Session(SessionType.REVIEW)))
        assertEquals("fiche${sep}34${sep}2${sep}255$sep", Navigator.encode(Screen.WordSheet(34, Reference(2, 255))))
        assertEquals("ma_progression", Navigator.encode(Screen.MyProgress))
        assertEquals(Screen.Session(SessionType.ALL), Navigator.decode("seance${sep}TOUT"))
        assertEquals(Screen.Session(SessionType.LEARN), Navigator.decode("seance${sep}APPRENDRE"))
        assertEquals(Screen.AttachedWordsLesson, Navigator.decode("lecon_petits_mots"))
        assertEquals(
            listOf("ACCUEIL", "JEUX", "MOTS", "CORAN", "ALPHABET"),
            Tab.entries.map { it.storedName }
        )
        assertEquals(Tab.QURAN, Tab.fromStoredName("CORAN"))
    }

    @Test
    fun aLineThatIsNotUnderstoodIsIgnored() {
        assertNull(Navigator.decode(""))
        assertNull(Navigator.decode("ecran_inconnu"))
        assertNull(Navigator.decode("seance\u001FTYPE_INCONNU"))
        assertNull(Navigator.decode("fiche"))
    }
}

package io.github.jibrilfr.fahimtu.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import io.github.jibrilfr.fahimtu.AppLog
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.ui.games.GameType

/**
 * The bottom bar tabs, in display order (the tab change animation relies on this order).
 *
 * [storedName]: the name saved in the navigation state when Android closes the app in the background, and the key
 * of each tab's saved state. It keeps the old French value: never change it.
 */
enum class Tab(@StringRes val labelRes: Int, val storedName: String) {
    HOME(R.string.app_tab_home, "ACCUEIL"),
    GAMES(R.string.app_tab_games, "JEUX"),
    WORDS(R.string.app_tab_words, "MOTS"),
    QURAN(R.string.app_tab_quran, "CORAN"),
    ALPHABET(R.string.app_tab_alphabet, "ALPHABET");

    /** The name of the tab, under its icon and for TalkBack. */
    val label: String
        @Composable @ReadOnlyComposable
        get() = stringResource(labelRes)

    companion object {
        fun fromStoredName(name: String?): Tab? = entries.firstOrNull { it.storedName == name }
    }
}

/** What a review session shows. [storedName]: saved in the navigation state (old French value, never change it). */
enum class SessionType(val storedName: String) {
    ALL("TOUT"),
    REVIEW("REVISER"),
    LEARN("APPRENDRE");

    companion object {
        fun fromStoredName(name: String): SessionType = entries.first { it.storedName == name }
    }
}

/** The screens that open on top of the tabs. */
sealed interface Screen {
    data class Session(val type: SessionType) : Screen

    /** [fromVerse]: the word as written in a verse (sheet opened from the Quran, as a preview). */
    data class WordSheet(val wordId: Int, val fromVerse: Reference? = null) : Screen

    data class Verses(val wordId: Int) : Screen

    data class Game(val game: GameType, val source: String, val count: Int) : Screen

    data object Settings : Screen

    data object Downloads : Screen

    data class AlphabetLesson(val key: String) : Screen

    data object MyProgress : Screen

    /** The sessions day by day, and one of these days (a study day). */
    data object SessionHistory : Screen

    data class HistoryDay(val day: Long) : Screen

    /** « Les petits mots collés »: the list of the mini-lessons, and one of them. */
    data object AttachedWordsLesson : Screen

    data class AttachedWordsMiniLesson(val number: Int) : Screen

    data object About : Screen
}

/** A screen of the stack, with a unique number: reopening the same screen gives a brand new screen. */
class StackEntry(val id: Long, val screen: Screen)

/**
 * A full screen that was just closed: it is no longer in the stack but stays drawn during its exit animation
 * ([index]: the place it had in the stack).
 */
class ExitingScreen(val entry: StackEntry, val index: Int)

/** Navigation state: the selected tab and the stack of screens opened on top of it. */
@Stable
class Navigator(initialTab: Tab = Tab.HOME, initialStack: List<Screen> = emptyList()) {
    var tab by mutableStateOf(initialTab)
    private var nextId = 0L
    private val _entries = mutableStateListOf<StackEntry>().apply { initialStack.forEach { add(StackEntry(nextId++, it)) } }

    /** The open screens, from bottom to top. */
    val entries: List<StackEntry> get() = _entries
    val stack: List<Screen> get() = _entries.map { it.screen }

    /** The closed full screens that are finishing their exit animation (see [ExitingScreen]). */
    val exiting = mutableStateListOf<ExitingScreen>()

    fun open(screen: Screen) {
        _entries.add(StackEntry(nextId++, screen))
    }

    /** Is the bottom tab bar visible? Only when no screen is open on top of the tabs. */
    val isTabBarVisible: Boolean get() = _entries.isEmpty()

    /** Is a session or a game in progress (even under a word sheet)? Effects stay discreet there. */
    val isInSessionOrGame: Boolean get() = _entries.any { it.screen is Screen.Session || it.screen is Screen.Game }

    /**
     * Closes the top screen. A full screen slides and fades out (it moves to [exiting]); a word sheet slides down
     * by itself before calling this function.
     */
    fun close() {
        if (_entries.isEmpty()) return
        val index = _entries.lastIndex
        val entry = _entries.removeAt(index)
        if (entry.screen !is Screen.WordSheet) exiting.add(ExitingScreen(entry, index))
    }

    /** The exit animation of [screen] is over: it disappears for good. */
    fun onExitFinished(screen: ExitingScreen) {
        exiting.remove(screen)
    }

    /**
     * Closes everything at once (going elsewhere: another tab, "Open in the Quran"). A screen reopened right away at
     * the same place ("Go back") starts from scratch instead of taking over the old one's state: each opening has its
     * own number.
     */
    fun closeAll() {
        _entries.clear()
        exiting.clear()
    }

    /** Replaces the top screen (next word of the verse in the word sheet): it keeps its place and its panel. */
    fun replaceTop(screen: Screen) {
        if (_entries.isNotEmpty()) _entries[_entries.lastIndex] = StackEntry(_entries.last().id, screen) else open(screen)
    }

    /** Back: closes the open screen, otherwise goes back to Home. False if there is nothing left to do. */
    fun back(): Boolean = when {
        _entries.isNotEmpty() -> {
            close()
            true
        }

        tab != Tab.HOME -> {
            tab = Tab.HOME
            true
        }

        else -> false
    }

    companion object {
        /**
         * Saved when Android closes the app in the background: we come back to the same tab, with the same screens
         * open on top of it (each one starts from its beginning).
         */
        val Saver: Saver<Navigator, Any> = Saver(
            save = { nav -> arrayListOf(nav.tab.storedName).apply { nav.stack.forEach { add(encode(it)) } } },
            restore = { saved ->
                val lines = (saved as List<*>).map { it as String }
                val tab = Tab.fromStoredName(lines.firstOrNull()) ?: Tab.HOME
                // A screen saved by an older version and no longer understood is skipped: the others come back.
                val screens = lines.drop(1).mapNotNull { line ->
                    decode(line).also { if (it == null) AppLog.warn("Saved screen skipped: $line") }
                }
                Navigator(tab, screens)
            }
        )

        private const val SEPARATOR = '\u001F'

        /**
         * A screen as one line of text (to find it again after Android closed the app). These strings are saved by
         * Android: they keep their old French values, never change them.
         */
        fun encode(screen: Screen): String = when (screen) {
            is Screen.Session -> listOf("seance", screen.type.storedName)

            is Screen.WordSheet -> listOf(
                "fiche",
                screen.wordId,
                screen.fromVerse?.surah ?: "",
                screen.fromVerse?.verse ?: "",
                screen.fromVerse?.position ?: ""
            )

            is Screen.Verses -> listOf("versets", screen.wordId)

            is Screen.Game -> listOf("jeu", screen.game.storedName, screen.source, screen.count)

            Screen.Settings -> listOf("reglages")

            Screen.Downloads -> listOf("telechargements")

            is Screen.AlphabetLesson -> listOf("lecon_alphabet", screen.key)

            Screen.MyProgress -> listOf("ma_progression")

            Screen.SessionHistory -> listOf("historique")

            is Screen.HistoryDay -> listOf("historique_jour", screen.day)

            Screen.AttachedWordsLesson -> listOf("lecon_petits_mots")

            is Screen.AttachedWordsMiniLesson -> listOf("mini_lecon_petits_mots", screen.number)

            Screen.About -> listOf("a_propos")
        }.joinToString(SEPARATOR.toString())

        /** The reverse of [encode]; null if the line is not understood (missing part, unknown name, not a number). */
        fun decode(text: String): Screen? = try {
            val p = text.split(SEPARATOR)
            when (p[0]) {
                "seance" -> Screen.Session(SessionType.fromStoredName(p[1]))

                "fiche" -> Screen.WordSheet(
                    p[1].toInt(),
                    if (p[2].isEmpty()) null else Reference(p[2].toInt(), p[3].toInt(), p[4].toIntOrNull())
                )

                "versets" -> Screen.Verses(p[1].toInt())

                "jeu" -> Screen.Game(GameType.fromStoredName(p[1]), p[2], p[3].toInt())

                "reglages" -> Screen.Settings

                "telechargements" -> Screen.Downloads

                "lecon_alphabet" -> Screen.AlphabetLesson(p[1])

                "ma_progression" -> Screen.MyProgress

                "historique" -> Screen.SessionHistory

                "historique_jour" -> Screen.HistoryDay(p[1].toLong())

                "lecon_petits_mots" -> Screen.AttachedWordsLesson

                "mini_lecon_petits_mots" -> Screen.AttachedWordsMiniLesson(p[1].toInt())

                "a_propos" -> Screen.About

                else -> null
            }
        } catch (_: IndexOutOfBoundsException) {
            null
        } catch (_: NumberFormatException) {
            null
        } catch (_: NoSuchElementException) {
            null
        }
    }
}

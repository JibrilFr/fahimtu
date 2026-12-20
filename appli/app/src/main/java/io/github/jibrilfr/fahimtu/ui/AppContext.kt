package io.github.jibrilfr.fahimtu.ui

import android.content.Context
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.core.content.edit
import io.github.jibrilfr.fahimtu.FahimtuApp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.audio.WordPlayback
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.data.WordDatabase
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.review.StudyDay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Scrolls a tab's page back to the top when that tab is touched while already on it (not when arriving on the tab). */
@Composable
fun ScrollToTopEffect(scrollToTop: suspend () -> Unit) {
    val ctx = LocalAppContext.current
    val initial = remember { ctx.scrollToTopRequests }
    val currentScrollToTop by rememberUpdatedState(scrollToTop)
    LaunchedEffect(ctx.scrollToTopRequests) { if (ctx.scrollToTopRequests != initial) currentScrollToTop() }
}

/** A "Keep" being animated: the Arabic word flies from [from] (window coordinates) to the Words tab. */
class FlyingWord(val id: Long, val arabic: String, val from: Offset, val toPill: Boolean)

/** Everything the screens share: data, navigation and actions on a word. */
class AppContext(
    val app: FahimtuApp,
    val database: WordDatabase,
    val nav: Navigator,
    private val snackbar: SnackbarHostState,
    private val scope: CoroutineScope,
    /** A surah was open when Android closed the app in the background: it is opened again. */
    initialSurahOpen: Boolean = false
) {
    val progress get() = app.progress
    val settings get() = app.settings

    // ------------------------------------------------------------------ Keep

    // Preference file and key names are stored on the phone: never change them.
    private val shellPrefs = app.getSharedPreferences("coque", Context.MODE_PRIVATE)

    /**
     * The words kept after this moment have not been looked at yet: their number shows as a badge on the Words tab.
     * On the first launch of this version, it starts from now (no surprise badge).
     */
    var keptSeenUntil by mutableLongStateOf(
        if (shellPrefs.contains("gardes_vus")) {
            shellPrefs.getLong("gardes_vus", 0L)
        } else {
            System.currentTimeMillis().also { shellPrefs.edit { putLong("gardes_vus", it) } }
        }
    )
        private set

    /** Resets the Words tab badge: the kept words have been looked at. */
    fun markKeptWordsSeen() {
        val now = System.currentTimeMillis()
        if (unseenKeptCount(progress.cards.value) == 0 && keptSeenUntil > 0) return
        keptSeenUntil = now
        shellPrefs.edit { putLong("gardes_vus", now) }
    }

    /** Number of kept words not looked at yet (removed ones no longer count, same with « Annuler »). */
    fun unseenKeptCount(cards: Map<Int, ReviewCard>): Int = cards.values.count { (it.keptAt ?: 0L) > keptSeenUntil }

    /** The "Keep" actions being animated (drawn by the shell, above everything). */
    val flyingWords = mutableStateListOf<FlyingWord>()
    private var nextFlyingId = 0L

    /** Incremented when the current tab is touched again: its page scrolls back to the top (see [ScrollToTopEffect]). */
    var scrollToTopRequests by mutableIntStateOf(0)

    /** Incremented when a word lands on the Words tab: the icon makes a small bounce. */
    var wordsTabBounce by mutableIntStateOf(0)

    /** The place of the Words tab in the window, written by the bottom bar. */
    internal var wordsTabBounds: Rect? = null

    /** A light vibration (wired by the shell). */
    internal var vibrate: (kept: Boolean) -> Unit = {}

    /**
     * "Keep": puts the word in the kept words (or removes it), with a message and « Annuler ».
     *
     * [from]: the center of the touched bookmark, in window coordinates (see `PositionMarker` and `KeepIcon`).
     * The Arabic word flies from there to the Words tab; if the bottom bar is hidden, a mini pill appears in its place
     * to receive it. In a session or a game: only the bookmark bounce and the vibration.
     */
    fun keepWord(wordId: Int, from: Offset? = null) {
        val kept = progress.toggleKept(wordId)
        vibrate(kept)
        if (kept && from != null && !nav.isInSessionOrGame && wordsTabBounds != null) {
            val arabic = database.word(wordId)?.arabic
            if (arabic != null) flyingWords += FlyingWord(nextFlyingId++, arabic, from, toPill = !nav.isTabBarVisible)
        }
        showMessage(app.getString(if (kept) R.string.app_word_kept else R.string.app_word_unkept)) { progress.toggleKept(wordId) }
    }

    // ------------------------------------------------------------------ messages

    /** A bottom message, with « Annuler » if [onUndo] is given. */
    fun showMessage(text: String, onUndo: (() -> Unit)? = null) =
        showMessage(text, if (onUndo != null) app.getString(R.string.common_cancel) else null, onUndo)

    fun showMessage(text: String, actionLabel: String?, action: (() -> Unit)?) = showMessage(text, actionLabel, false, action)

    /** [long]: the message stays about ten seconds (time to read it and come back). */
    fun showMessage(text: String, actionLabel: String?, long: Boolean, action: (() -> Unit)?) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(
                text,
                actionLabel = actionLabel,
                duration = if (long) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) action?.invoke()
        }
    }

    // ------------------------------------------------------------------ open screens and sounds

    /**
     * Scroll position of the open screens (word sheets, list of verses), written continuously. « Revenir » after
     * « Ouvrir dans le Coran » uses it to reopen each screen at the exact place where it was left.
     */
    val scrollPositions = mutableMapOf<Screen, Int>()

    /** Positions to restore the next time these screens open (only once). */
    val pendingScrollPositions = mutableMapOf<Screen, Int>()

    /** The pack to make blink when arriving on the offline sounds (« alphabet », « mots »). */
    var highlightedPack by mutableStateOf<String?>(null)

    /** Opens the offline sounds and highlights the right pack. */
    fun openSoundDownloads(pack: String? = null) {
        highlightedPack = pack
        nav.open(Screen.Downloads)
    }

    /** "You don't have this pack": a message with a button that leads straight to it. */
    fun showMissingPack(pack: String, name: String) =
        showMessage(app.getString(R.string.app_missing_pack, name), app.getString(R.string.common_download)) { openSoundDownloads(pack) }

    fun today() = StudyDay.today()

    val player get() = app.player!!

    /** Words and letters (the recitation is in [player]). */
    val sounds get() = player.shortSounds
    val downloads get() = app.downloads

    /** Is the « Mots » sound pack downloaded? */
    fun isWordAudioAvailable(): Boolean = downloads.isInstalled("mots")

    /**
     * Plays the recited word, if the sound pack is there. Otherwise, a message says where to download it.
     * [wordOnly]: without the words of the verse around it.
     */
    fun playWord(wordId: Int, wordOnly: Boolean = false) {
        if (sounds.playWord(wordId, wordOnly)) return
        if (!isWordAudioAvailable()) {
            showMissingPack("mots", app.getString(R.string.audio_pack_words_title))
        } else {
            showMessage(app.getString(R.string.app_no_recording_attached_word))
        }
    }

    /** Says a verse word by word (the menu that asked for it closes: in the scope of the app). */
    fun playWordByWord(surah: Int, verse: Int, wordCount: Int) {
        scope.launch {
            val result = sounds.playWordByWord(surah, verse, wordCount)
            if (result != WordPlayback.STARTED) showMessage(app.getString(R.string.quran_word_by_word_offline))
        }
    }

    // ------------------------------------------------------------------ Quran: where the reader is

    private val quranPrefs = app.getSharedPreferences("coran", Context.MODE_PRIVATE)

    /** Open surah and first visible verse (0 = header): the app reopens where the reader stopped. */
    var quranPosition by mutableStateOf(Reference(quranPrefs.getInt("sourate", 1), quranPrefs.getInt("verset", 0)))
        private set

    fun saveQuranPosition(surah: Int, verse: Int) {
        if (quranPosition.surah != surah) return
        quranPosition = Reference(surah, verse)
        quranPrefs.edit { putInt("sourate", surah).putInt("verset", verse) }
    }

    /** Incremented on each requested surah or verse: the reading view moves to it. */
    var quranRequests by mutableIntStateOf(0)
        private set

    /** The Quran tab shows the list of surahs; a surah opens on top of it, with a back arrow. */
    var surahOpen by mutableStateOf(initialSurahOpen)
        private set

    fun closeSurah() {
        surahOpen = false
    }

    fun openSurah(surah: Int, verse: Int) {
        if (player.state.value?.surah != surah) player.stop()
        surahOpen = true
        quranRequests++
        quranPosition = Reference(surah, verse)
        quranPrefs.edit { putInt("sourate", surah).putInt("verset", verse) }
        nav.closeAll()
        nav.tab = Tab.QURAN
    }

    /** The verse that the open surah must scroll to (a touch on the player); null once done. */
    var verseRequest by mutableStateOf<Int?>(null)

    /** Back to a verse: scrolling if its surah is on screen, otherwise by opening it. */
    fun returnToVerse(surah: Int, verse: Int) {
        if (nav.tab == Tab.QURAN && surahOpen && quranPosition.surah == surah) {
            nav.closeAll()
            verseRequest = verse
        } else {
            openSurah(surah, verse)
        }
    }

    /** Recites from [fromVerse] to [toVerse] with the chosen reciter. */
    fun recite(surah: Int, fromVerse: Int, toVerse: Int) = player.play(surah, fromVerse, toVerse, settings.current.reciter)
}

val LocalAppContext = staticCompositionLocalOf<AppContext> { error("AppContext absent") }

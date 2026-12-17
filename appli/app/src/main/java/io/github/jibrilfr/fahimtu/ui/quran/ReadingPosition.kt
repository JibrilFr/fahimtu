package io.github.jibrilfr.fahimtu.ui.quran

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import io.github.jibrilfr.fahimtu.data.Reference

/**
 * The real reading position in the Quran, the one offered by « Reprendre » (surah list): a single position,
 * reading or listening, the most recent one wins. When reading, a verse counts once it stays on screen for a few
 * seconds (see `QuranScreen`); when listening, it follows the recited verse (see `playQuran`).
 * Opening a surah by mistake therefore does not erase it. Null as long as nothing has been read.
 *
 * Kept apart from the display position (`AppContext.quranPosition`), which follows the open surah.
 */
class ReadingPosition private constructor(context: Context) {
    // Stored values (file name and keys): never change them, users would lose their position.
    private val prefs = context.getSharedPreferences("coran_lecture", Context.MODE_PRIVATE)

    var position by mutableStateOf(read(context))
        private set

    /** The tip « words and verse numbers can be tapped » has been seen (or a word has already been opened). */
    var tipSeen by mutableStateOf(prefs.getBoolean("astuce_vue", false))
        private set

    private fun read(context: Context): Reference? {
        if (prefs.contains("sourate")) return Reference(prefs.getInt("sourate", 1), prefs.getInt("verset", 0))
        // First time: we take over the old position if it shows that the user had really been reading.
        val old = context.getSharedPreferences("coran", Context.MODE_PRIVATE)
        val s = old.getInt("sourate", 1)
        val v = old.getInt("verset", 0)
        return if (old.contains("sourate") && (v > 0 || s != 1)) Reference(s, v) else null
    }

    fun save(surah: Int, verse: Int) {
        val p = Reference(surah, verse)
        if (p == position) return
        position = p
        prefs.edit {
            putInt("sourate", surah)
            putInt("verset", verse)
        }
    }

    fun markTipSeen() {
        if (tipSeen) return
        tipSeen = true
        prefs.edit { putBoolean("astuce_vue", true) }
    }

    companion object {
        @Volatile
        private var instance: ReadingPosition? = null

        fun get(context: Context): ReadingPosition =
            instance ?: synchronized(this) { instance ?: ReadingPosition(context.applicationContext).also { instance = it } }
    }
}

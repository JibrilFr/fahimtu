package io.github.jibrilfr.fahimtu.ui.quran

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.jibrilfr.fahimtu.FahimtuApp
import io.github.jibrilfr.fahimtu.data.QuranWord
import io.github.jibrilfr.fahimtu.data.WordDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What the reading of a surah needs from the word database. The tests replace it with a fake. */
interface QuranData {
    /** The words of each verse of [surah] (index 0 = verse 1). */
    fun surahWords(surah: Int): List<List<QuranWord>>

    /** The translation of each verse of [surah] (verse number → text), from [source]. */
    fun surahTranslation(surah: Int, source: String): Map<Int, String>
}

/** The real data of the app. */
class AppQuranData(private val database: WordDatabase) : QuranData {
    override fun surahWords(surah: Int) = database.surahWords(surah)

    override fun surahTranslation(surah: Int, source: String) = database.surahTranslation(surah, source)
}

/**
 * The surah being read. [verses] and [translations] are null until they are read from the database: each one
 * says which surah (and which translation) it belongs to, so that the screen never shows the verses of the previous
 * surah while the next one loads.
 */
data class QuranUiState(
    val surah: Int = 0,
    val verses: List<List<QuranWord>>? = null,
    val translationSource: String? = null,
    val translations: Map<Int, String>? = null
) {
    /** The verses of [surah], or null while they load. */
    fun versesOf(surah: Int): List<List<QuranWord>>? = verses.takeIf { this.surah == surah }

    /** The translations of [surah] from [source], or none while they load. */
    fun translationsOf(surah: Int, source: String): Map<Int, String> =
        translations.takeIf { this.surah == surah && translationSource == source } ?: emptyMap()
}

/**
 * Reading of a surah in the Quran tab: its verses and their translation, read from the database in the background.
 *
 * One per activity: coming back to the Quran tab finds the surah already loaded. The position in the surah and the
 * recitation stay with the app ([io.github.jibrilfr.fahimtu.ui.AppContext.quranPosition], the player): the surah
 * list, the word sheet or the Home screen also change them. Following the recitation on screen depends on the
 * layout of the verses: it stays in [QuranScreen].
 *
 * [ioDispatcher]: where the database is read (the tests give theirs).
 */
class QuranViewModel(private val data: QuranData, private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO) : ViewModel() {
    private val mutableState = MutableStateFlow(QuranUiState())
    val state: StateFlow<QuranUiState> = mutableState.asStateFlow()

    private var versesJob: Job? = null
    private var translationJob: Job? = null

    /** Shows [surah] with the translation [translationSource]: loads what is missing. */
    fun show(surah: Int, translationSource: String) {
        val current = mutableState.value
        if (current.surah != surah) {
            mutableState.value = QuranUiState(surah)
            versesJob?.cancel()
            translationJob?.cancel()
            versesJob = viewModelScope.launch {
                val verses = withContext(ioDispatcher) { data.surahWords(surah) }
                mutableState.update { if (it.surah == surah) it.copy(verses = verses) else it }
            }
        } else if (current.translationSource == translationSource && (current.translations != null || translationJob?.isActive == true)) {
            return
        }
        translationJob?.cancel()
        mutableState.update { it.copy(translationSource = translationSource, translations = null) }
        translationJob = viewModelScope.launch {
            val translations = withContext(ioDispatcher) { data.surahTranslation(surah, translationSource) }
            mutableState.update {
                if (it.surah == surah && it.translationSource == translationSource) it.copy(translations = translations) else it
            }
        }
    }

    companion object {
        fun factory(app: FahimtuApp): ViewModelProvider.Factory = viewModelFactory {
            initializer { QuranViewModel(AppQuranData(app.readyDatabase)) }
        }
    }
}

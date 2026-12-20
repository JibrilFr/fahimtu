package io.github.jibrilfr.fahimtu.ui.games

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.jibrilfr.fahimtu.FahimtuApp
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.review.ReviewCard
import kotlin.random.Random
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The words and the questions of a game, prepared off the main thread. [random]: the draw of this game (the sprint
 * keeps drawing with it).
 */
class GamePreparation(val gameNumber: Int, val words: List<Word>, val questions: List<GameQuestion>, val random: Random)

/** Where a game is: being prepared ([preparation] null), being played, or finished ([result]). */
data class GameUiState(
    /** Incremented on each « Rejouer »: a brand new game. */
    val gameNumber: Int = 0,
    /** The cards before the game: to know which missed words will really come back sooner in the review. */
    val cardsBefore: Map<Int, ReviewCard> = emptyMap(),
    val preparation: GamePreparation? = null,
    /** At least one answer was given: quitting asks first. */
    val answered: Boolean = false,
    val result: GameResult? = null,
    val newRecord: NewRecord? = null
)

/**
 * A game, from its preparation to the end screen. The moves themselves stay in each game's screen ([CardsGame],
 * [MultipleChoiceGame]…); each answer is saved right away by the screen ([Games.applyResults]).
 *
 * [prepare]: draws the words and the questions of a game (off the main thread, on [computeDispatcher]).
 * [submitRecord]: saves the record of a finished game, if it is one. [newRandom]: the draw of each game (a
 * different seed on each « Rejouer »).
 */
class GameViewModel(
    private val cards: () -> Map<Int, ReviewCard>,
    private val prepare: (cardsBefore: Map<Int, ReviewCard>, random: Random) -> Pair<List<Word>, List<GameQuestion>>,
    private val submitRecord: (GameResult) -> NewRecord?,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val newRandom: () -> Random = { Random(System.nanoTime()) }
) : ViewModel() {
    private val mutableState = MutableStateFlow(GameUiState())
    val state: StateFlow<GameUiState> = mutableState.asStateFlow()
    private var preparationJob: Job? = null

    init {
        start(0)
    }

    private fun start(gameNumber: Int) {
        val cardsBefore = cards()
        val random = newRandom()
        mutableState.value = GameUiState(gameNumber, cardsBefore)
        preparationJob?.cancel()
        preparationJob = viewModelScope.launch {
            val (words, questions) = withContext(computeDispatcher) { prepare(cardsBefore, random) }
            mutableState.update {
                if (it.gameNumber == gameNumber) it.copy(preparation = GamePreparation(gameNumber, words, questions, random)) else it
            }
        }
    }

    /** An answer was given (the screen saves it right away). */
    fun onAnswer() {
        if (!mutableState.value.answered) mutableState.update { it.copy(answered = true) }
    }

    /** End of the game: the record is saved if it is one, then the end screen shows. */
    fun finish(end: GameResult) {
        val record = end.recordValue?.let { submitRecord(end) }
        mutableState.update { it.copy(result = end, newRecord = record) }
    }

    /** « Rejouer »: a new game, with new words. */
    fun replay() = start(mutableState.value.gameNumber + 1)

    companion object {
        fun factory(app: FahimtuApp, game: GameType, source: String, count: Int): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val database = app.readyDatabase
                GameViewModel(
                    cards = { app.progress.cards.value },
                    prepare = { cardsBefore, random ->
                        val words = WordSource.draw(source, WordSource.words(source, database, cardsBefore), random)
                        val questions = when (game) {
                            GameType.QUIZ -> quizQuestions(database, words.take(count), random)

                            GameType.CONTEXT -> contextQuestions(database, words.take(count), random)

                            GameType.ROOTS -> rootQuestions(database, words, count, random)

                            GameType.LISTENING -> {
                                val player = checkNotNull(app.player)
                                listeningQuestions(
                                    database,
                                    words.filter { player.shortSounds.wordFile(it.id).exists() }.take(count),
                                    random
                                )
                            }

                            GameType.PLURALS -> pluralQuestions(database, words, count, random)

                            GameType.VERB_FORMS -> verbFormQuestions(database, words, count, random)

                            GameType.CARDS, GameType.PAIRS, GameType.SPRINT -> emptyList()
                        }
                        words to questions
                    },
                    submitRecord = { end -> Games.submitRecord(app, game, end.recordValue ?: 0, end.recordSize) }
                )
            }
        }
    }
}

package io.github.jibrilfr.fahimtu.ui.games

import android.content.Context
import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.data.WordDatabase
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.AppContext
import io.github.jibrilfr.fahimtu.ui.quantityText
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * The games of the Games tab (specification, §8).
 * [storedName]: saved in the navigation state and used as the key of the records (old French value, never change it).
 */
enum class GameType(@StringRes val titleRes: Int, @StringRes val descriptionRes: Int, val storedName: String) {
    CARDS(R.string.games_cards_title, R.string.games_cards_description, "CARTES"),
    QUIZ(R.string.games_quiz_title, R.string.games_quiz_description, "QUIZ"),
    PAIRS(R.string.games_pairs_title, R.string.games_pairs_description, "PAIRES"),
    SPRINT(R.string.games_sprint_title, R.string.games_sprint_description, "SPRINT"),
    CONTEXT(R.string.games_context_title, R.string.games_context_description, "CONTEXTE"),
    ROOTS(R.string.games_roots_title, R.string.games_roots_description, "RACINES"),
    LISTENING(R.string.games_listening_title, R.string.games_listening_description, "ECOUTE"),
    PLURALS(R.string.games_plurals_title, R.string.games_plurals_description, "PLURIELS"),
    VERB_FORMS(R.string.games_verb_forms_title, R.string.games_verb_forms_description, "FORMES");

    /** The name of the game, as displayed. */
    val title: String
        @Composable @ReadOnlyComposable
        get() = stringResource(titleRes)

    /** What the game is about, in a few words (on its tile). */
    val description: String
        @Composable @ReadOnlyComposable
        get() = stringResource(descriptionRes)

    companion object {
        fun fromStoredName(name: String): GameType = entries.first { it.storedName == name }
    }
}

/** Minimum number of words to start a game (Pairs needs at least 5 words). */
const val MIN_WORDS = 5

/**
 * Which words to play with: first a set (my words, kept words, all words), then an optional filter
 * (tier, category, theme). Encoded as text « set|filter » to survive screen rotations:
 * « mes », « garde|p80 », « tous|t:Animaux », « mes|c:NOM ».
 */
object WordSource {
    /** The three sets: key, name and explanation (string resources). */
    val SETS = listOf(
        Triple("mes", R.string.games_set_mine, R.string.games_set_mine_explanation),
        Triple("garde", R.string.games_set_kept, R.string.games_set_kept_explanation),
        Triple("tous", R.string.games_set_all, R.string.games_set_all_explanation)
    )

    private const val WORDS_PREFIX = "ids:"

    /** A source made of these words only: a session of the history to do again. Saved in the navigation state. */
    fun ofWords(ids: List<Int>): String = WORDS_PREFIX + ids.joinToString(",")

    /** The words of a source made with [ofWords], null for the others. */
    fun wordIds(key: String): Set<Int>? =
        if (key.startsWith(WORDS_PREFIX)) key.removePrefix(WORDS_PREFIX).split(',').mapNotNullTo(HashSet()) { it.toIntOrNull() } else null

    fun wordSet(key: String) = key.substringBefore('|').let { if (it == "liste") "garde" else it }

    fun filter(key: String): String? = key.substringAfter('|', "").ifEmpty { null }

    /** The tier of a filter « p80 »: « 80 » (null for another filter). */
    fun tier(f: String): String? = if (f.startsWith("p")) f.drop(1) else null

    /** The filter in plain words: no jargon (« Palier 80 % » becomes « Les mots qui font 80 % du Coran »). */
    @Composable
    fun filterLabel(f: String): String = when {
        f.startsWith("p") -> stringResource(R.string.games_filter_tier, f.drop(1))
        f.startsWith("t:") -> f.drop(2)
        f.startsWith("c:") -> Category.fromStoredName(f.drop(2)).plural
        else -> f
    }

    /** Short version, for the chips of the sheet. */
    @Composable
    fun shortFilterLabel(f: String): String = tier(f)?.let { stringResource(R.string.games_filter_tier_short, it) } ?: filterLabel(f)

    /** The name of the set of words of this key (« Mes mots » by default). */
    @StringRes
    fun setLabel(key: String): Int = SETS.firstOrNull { it.first == wordSet(key) }?.second ?: R.string.games_set_mine

    /** « Mes mots », or « Tous les mots · Les mots qui font 90 % du Coran » with a filter. */
    @Composable
    fun label(key: String): String {
        val set = stringResource(setLabel(key))
        return filter(key)?.let { stringResource(R.string.games_two_parts, set, filterLabel(it)) } ?: set
    }

    fun words(key: String, database: WordDatabase, cards: Map<Int, ReviewCard>): List<Word> {
        wordIds(key)?.let { ids -> return database.words.filter { it.id in ids } }

        fun card(id: Int) = cards[id] ?: ReviewCard(id)
        val set = when (wordSet(key)) {
            "garde" -> database.words.filter { card(it.id).kept }
            "tous" -> database.words
            else -> database.words.filter { card(it.id).seen }
        }
        val f = filter(key)
        return set.filter { w ->
            w.meaning.isNotBlank() && when {
                f == null -> true
                f.startsWith("p") -> (w.tier ?: 999) <= (f.drop(1).toIntOrNull() ?: 95)
                f.startsWith("t:") -> w.theme == f.drop(2)
                f.startsWith("c:") -> w.category.storedName == f.drop(2)
                else -> true
            }
        }
    }

    /**
     * The order in which the words are played. With « Tous les mots », a draw weighted by frequency (square root of
     * the number of occurrences): common words come up much more often than words that appear only once.
     * Otherwise, a simple shuffle.
     */
    fun draw(key: String, words: List<Word>, random: Random): List<Word> {
        if (wordSet(key) != "tous") return words.shuffled(random)
        // Weighted draw without replacement (Efraimidis and Spirakis): key = ln(u) / weight, keep the largest.
        return words.map { w ->
            val u = random.nextDouble().coerceAtLeast(1e-12)
            w to ln(u) / sqrt(w.occurrences.coerceAtLeast(1).toDouble())
        }.sortedByDescending { it.second }.map { it.first }
    }
}

/** A word played: answered correctly or missed. */
data class WordResult(val wordId: Int, val correct: Boolean)

/**
 * What a game returns at the end: the words played, the displayed score (and a detail below it) and, for Sprint and
 * Pairs, the record value. [recordSize]: for Pairs, the number of pairs (one record per game size).
 */
data class GameResult(
    val results: List<WordResult>,
    val score: String,
    val recordValue: Int? = null,
    val detail: String? = null,
    val recordSize: Int = 0
)

/** A record beaten: the first one for this game, or better than the previous one. */
enum class NewRecord { FIRST, BETTER }

object Games {
    /** Effect of an answer on the review: only the misses count (specification, §8). */
    fun applyResults(ctx: AppContext, results: List<WordResult>) {
        val today = ctx.today()
        results.groupBy { it.wordId }.forEach { (id, r) ->
            val correct = r.all { it.correct }
            val card = ctx.progress.card(id)
            when {
                // A kept word played before being learned: the game counts as its first encounter.
                !card.seen && card.kept -> ctx.progress.save(card.introduced(correct, today))

                // A never-seen word played from a tier: nothing changes, it stays in the queue of new words.
                !card.seen -> Unit

                // A missed word comes back sooner: tomorrow at the latest.
                !correct && !card.alreadyKnown -> {
                    val tomorrow = today + 1
                    if ((card.due ?: Long.MAX_VALUE) > tomorrow) ctx.progress.save(card.copy(due = tomorrow))
                }
            }
            r.forEach { ctx.progress.recordAnswer(id, if (it.correct) 3 else 1, "jeu", today) }
        }
    }

    /** Does a word missed in a game come back sooner in the review? Yes if it is already in review, or kept. */
    fun comesBackSooner(card: ReviewCard?): Boolean = card != null && (card.kept || (card.seen && !card.alreadyKnown))

    /** Three plausible wrong meanings: same category, close frequency, different meaning. */
    fun distractors(database: WordDatabase, word: Word, random: Random, n: Int = 3, exclude: Set<Int> = emptySet()): List<Word> {
        val meaning = word.meaning.lowercase()
        val close = database.words.filter {
            it.id != word.id && it.id !in exclude && it.meaning.isNotBlank() && it.meaning.lowercase() != meaning &&
                abs(it.id - word.id) <= 400
        }
        val sameCategory = close.filter { it.category == word.category }
        return (if (sameCategory.size >= n) sameCategory else close).shuffled(random).distinctBy { it.meaning.lowercase() }.take(n)
    }

    /**
     * Why this game cannot start with these words (null: it can), as a plural resource to use with [MIN_WORDS]
     * (« Il te faut au moins 5 mots »). We stop as soon as enough playable words are found, to stay fast even with
     * « Tous les mots ».
     */
    @PluralsRes
    fun missingReason(game: GameType, words: List<Word>, database: WordDatabase, hasSound: (Int) -> Boolean): Int? {
        if (words.size < MIN_WORDS) return R.plurals.games_missing_words

        fun enough(playable: (Word) -> Boolean) = words.asSequence().filter(playable).take(MIN_WORDS).count() >= MIN_WORDS
        return when (game) {
            GameType.PAIRS -> if (words.asSequence().map { it.meaning.trim().lowercase() }.distinct().take(MIN_WORDS).count() >=
                MIN_WORDS
            ) {
                null
            } else {
                R.plurals.games_missing_distinct_meanings
            }

            GameType.CONTEXT -> if (enough { it.occurrences > 0 }) null else R.plurals.games_missing_in_verse

            GameType.ROOTS -> if (enough { it.rootId != null }) null else R.plurals.games_missing_root

            GameType.LISTENING -> if (enough { hasSound(it.id) }) null else R.plurals.games_missing_sound

            GameType.PLURALS -> if (enough { hasPlural(database, it) }) null else R.plurals.games_missing_plural

            GameType.VERB_FORMS -> if (enough { hasVerbForms(database, it) }) null else R.plurals.games_missing_verb_forms

            else -> null
        }
    }

    /** Pairs: never two tiles with the same meaning (nor the same Arabic word) in a game. */
    fun distinctPairWords(words: List<Word>): List<Word> = words.distinctBy { it.meaning.trim().lowercase() }.distinctBy { it.arabic }

    // ------------------------------------------------------------------ scores

    /**
     * The Sprint score: one point per right answer, one less per mistake, never below 0. Always touching the same button
     * is right half of the time: it brings nothing (decision of 19/12/2026).
     */
    fun sprintScore(results: List<WordResult>): Int = results.sumOf { if (it.correct) 1 else -1 }.coerceAtLeast(0)

    /** The Pairs time, in tenths of a second: the stopwatch, plus 2 seconds per mistake. */
    fun pairsTime(elapsedMs: Long, mistakes: Int): Int = (elapsedMs / 100).toInt() + mistakes * PAIRS_PENALTY_TENTHS

    private const val PAIRS_PENALTY_TENTHS = 20

    // ------------------------------------------------------------------ records (Sprint and Pairs)

    /** Changes with each saved record: the tiles of the Games tab update. */
    var recordsVersion by mutableIntStateOf(0)
        private set

    private fun prefs(context: Context) = context.getSharedPreferences("records", Context.MODE_PRIVATE)

    /**
     * Pairs: one record per number of pairs (10 pairs take longer than 5); Sprint: a single one.
     * Stored keys: old French names, never change them.
     */
    private fun recordKey(game: GameType, size: Int) = if (game == GameType.PAIRS) "PAIRES_$size" else game.storedName

    fun record(context: Context, game: GameType, size: Int = 0): Int? {
        recordsVersion // read so that the display follows new records
        return prefs(context).getInt(recordKey(game, size), -1).takeIf { it >= 0 }
    }

    /** Saves the value if it is a record. Sprint: the higher, the better; Pairs: a time, the lower, the better. */
    fun submitRecord(context: Context, game: GameType, value: Int, size: Int = 0): NewRecord? {
        if (game == GameType.SPRINT && value <= 0) return null // 0 points is not a record
        val previous = record(context, game, size)
        val better = previous == null || if (game == GameType.PAIRS) value < previous else value > previous
        if (!better) return null
        prefs(context).edit { putInt(recordKey(game, size), value) }
        recordsVersion++
        return if (previous == null) NewRecord.FIRST else NewRecord.BETTER
    }

    /** A record as displayed: a time for Pairs (« 12,3 s », [value] in tenths of a second), points for Sprint. */
    fun formatRecord(resources: Resources, game: GameType, value: Int): String = if (game == GameType.PAIRS) {
        resources.getString(R.string.games_time_seconds, value / 10, value % 10)
    } else {
        resources.quantityText(R.plurals.games_points, value, value)
    }
}

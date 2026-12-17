package io.github.jibrilfr.fahimtu.ui.games

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.data.WordDatabase
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.AppContext
import io.github.jibrilfr.fahimtu.ui.countLabel
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * The games of the Games tab (specification, §8).
 * [storedName]: saved in the navigation state and used as the key of the records (old French value, never change it).
 */
enum class GameType(val title: String, val description: String, val storedName: String) {
    CARDS("Cartes", "Recto, verso, dans les deux sens", "CARTES"),
    QUIZ("Quiz", "4 choix : arabe, français, phonétique", "QUIZ"),
    PAIRS("Paires", "Relie 5 mots à leur sens", "PAIRES"),
    SPRINT("Sprint", "60 secondes de vrai ou faux", "SPRINT"),
    CONTEXT("Mot en contexte", "Un vrai verset : que veut dire ce mot ?", "CONTEXTE"),
    ROOTS("Racines", "Retrouve la famille d’un mot", "RACINES"),
    LISTENING("Écoute", "Entends un mot, trouve son sens", "ECOUTE"),
    PLURALS("Pluriels", "Reconnais le singulier d’un pluriel", "PLURIELS"),
    VERB_FORMS("Formes", "Reconnais le verbe sous sa forme", "FORMES");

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
    /** The three sets, with their explanation. */
    val SETS = listOf(
        Triple("mes", "Mes mots", "Les mots déjà vus : appris en séance, ou que tu as marqués « je le connais déjà »"),
        Triple("garde", "Mots gardés", "Les mots que tu as gardés avec le marque-page, même pas encore appris"),
        Triple("tous", "Tous les mots", "Y compris ceux que tu n’as pas encore appris (les plus fréquents d’abord)")
    )

    fun wordSet(key: String) = key.substringBefore('|').let { if (it == "liste") "garde" else it }

    fun filter(key: String): String? = key.substringAfter('|', "").ifEmpty { null }

    /** The filter in plain words: no jargon (« Palier 80 % » becomes « Les mots qui font 80 % du Coran »). */
    fun filterLabel(f: String): String = when {
        f.startsWith("p") -> "Les mots qui font ${f.drop(1)} % du Coran"
        f.startsWith("t:") -> f.drop(2)
        f.startsWith("c:") -> Category.fromStoredName(f.drop(2)).plural
        else -> f
    }

    /** Short version, for the chips of the sheet. */
    fun shortFilterLabel(f: String): String = if (f.startsWith("p")) "${f.drop(1)} % du Coran" else filterLabel(f)

    fun label(key: String): String =
        (SETS.firstOrNull { it.first == wordSet(key) }?.second ?: "Mes mots") + (filter(key)?.let { " · " + filterLabel(it) } ?: "")

    fun words(key: String, database: WordDatabase, cards: Map<Int, ReviewCard>): List<Word> {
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
     * Why this game cannot start with these words (null: it can). We stop as soon as enough playable words are
     * found, to stay fast even with « Tous les mots ».
     */
    fun missingReason(game: GameType, words: List<Word>, database: WordDatabase, hasSound: (Int) -> Boolean): String? {
        if (words.size < MIN_WORDS) return "Il te faut au moins $MIN_WORDS mots"

        fun enough(playable: (Word) -> Boolean) = words.asSequence().filter(playable).take(MIN_WORDS).count() >= MIN_WORDS
        return when (game) {
            GameType.PAIRS -> if (words.asSequence().map { it.meaning.trim().lowercase() }.distinct().take(MIN_WORDS).count() >=
                MIN_WORDS
            ) {
                null
            } else {
                "Il te faut $MIN_WORDS mots de sens différents"
            }

            GameType.CONTEXT -> if (enough { it.occurrences > 0 }) null else "Il te faut $MIN_WORDS mots présents dans un verset"

            GameType.ROOTS -> if (enough { it.rootId != null }) null else "Il te faut $MIN_WORDS mots avec une racine"

            GameType.LISTENING -> if (enough { hasSound(it.id) }) null else "Il te faut $MIN_WORDS mots qui ont un son"

            GameType.PLURALS -> if (enough { hasPlural(database, it) }) null else "Il te faut $MIN_WORDS noms qui ont un pluriel"

            GameType.VERB_FORMS -> if (enough { hasVerbForms(database, it) }) null else "Il te faut $MIN_WORDS verbes avec leurs formes"

            else -> null
        }
    }

    /** Pairs: never two tiles with the same meaning (nor the same Arabic word) in a game. */
    fun distinctPairWords(words: List<Word>): List<Word> = words.distinctBy { it.meaning.trim().lowercase() }.distinctBy { it.arabic }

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
        if (game == GameType.SPRINT && value <= 0) return null // 0 correct answers is not a record
        val previous = record(context, game, size)
        val better = previous == null || if (game == GameType.PAIRS) value < previous else value > previous
        if (!better) return null
        prefs(context).edit { putInt(recordKey(game, size), value) }
        recordsVersion++
        return if (previous == null) NewRecord.FIRST else NewRecord.BETTER
    }

    fun formatRecord(game: GameType, value: Int): String =
        if (game == GameType.PAIRS) "%d,%d s".format(value / 10, value % 10) else countLabel(value, "point")
}

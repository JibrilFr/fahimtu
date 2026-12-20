package io.github.jibrilfr.fahimtu.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.core.content.edit
import java.io.File
import java.io.IOException
import kotlin.concurrent.thread

/**
 * The word database, read-only: built by the pipeline (`pipeline/build_database.py`),
 * shipped in the APK, then copied on first launch.
 *
 * The 4,805 words fit in memory; the rest (verses, translations…) is read on demand.
 * The SQL table and column names are those of the pipeline: they must not change.
 */
class WordDatabase(context: Context) {

    private val db: SQLiteDatabase = open(context)

    val words: List<Word> = loadWords()
    private val byId: Map<Int, Word> = words.associateBy { it.id }

    /** Total number of Quran words counted (sum of the occurrences of the base words). */
    val totalOccurrences: Long = words.sumOf { it.occurrences.toLong() }

    private val lazySearchIndex = lazy { WordSearch.index(words) }

    /**
     * The words prepared for search and sorting (forms without accents or vowels, sort keys).
     * Computed only once, in the background as soon as the database opens: do not read it from the main thread
     * before [searchIndexReady].
     */
    val searchIndex: List<IndexedWord> by lazySearchIndex

    val searchIndexReady: Boolean get() = lazySearchIndex.isInitialized()

    init {
        thread(name = "search-index", isDaemon = true) { searchIndex }
    }

    val surahs: List<Surah> by lazy {
        // nom_arabe only exists in recent databases: read it if it is there.
        val withArabic = db.rawQuery("SELECT * FROM sourate LIMIT 0", null).use { it.getColumnIndex("nom_arabe") >= 0 }
        val columns = "numero, nom, sens, nb_versets" + if (withArabic) ", nom_arabe" else ""
        db.rawQuery("SELECT $columns FROM sourate ORDER BY numero", null).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        Surah(
                            c.getInt(0),
                            c.getString(1),
                            c.getStringOrNull(2),
                            c.getInt(3),
                            if (withArabic) c.getStringOrNull(4) else null
                        )
                    )
                }
            }
        }
    }

    val morphemes: List<Morpheme> by lazy {
        db.rawQuery("SELECT cle, type, arabe, nom, explication FROM morceau", null).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(Morpheme(c.getString(0), c.getString(1), c.getStringOrNull(2)?.let(::attachedForm), c.getString(3), c.getString(4)))
                }
            }
        }
    }

    val licenses: List<Pair<String, String>> by lazy {
        db.rawQuery("SELECT source, texte FROM licence ORDER BY source", null).use { c ->
            buildList { while (c.moveToNext()) add(c.getString(0) to c.getString(1)) }
        }
    }

    val dataVersion: String by lazy { meta("version_donnees") ?: "?" }
    val contact: String by lazy { meta("contact") ?: "fahimtu.rule960@passmail.com" }

    fun word(id: Int): Word? = byId[id]

    fun root(id: Int): Root? = db.rawQuery("SELECT id, racine, lettres, sens FROM racine WHERE id = ?", arrayOf(id.toString())).use { c ->
        if (c.moveToFirst()) Root(c.getInt(0), c.getString(1), c.getString(2), c.getStringOrNull(3)) else null
    }

    fun family(rootId: Int): List<Word> = words.filter { it.rootId == rootId }

    fun contextMeanings(wordId: Int): List<ContextMeaning> = db.rawQuery(
        "SELECT sens, part, exemple FROM sens_contexte WHERE lemme_id = ? ORDER BY ordre",
        arrayOf(wordId.toString())
    ).use { c ->
        buildList { while (c.moveToNext()) add(ContextMeaning(c.getString(0), c.getDouble(1), Reference.parse(c.getStringOrNull(2)))) }
    }

    fun forms(wordId: Int): List<WordForm> = db.rawQuery(
        "SELECT forme, description, occurrences FROM forme WHERE lemme_id = ? ORDER BY occurrences DESC",
        arrayOf(wordId.toString())
    ).use { c ->
        buildList { while (c.moveToNext()) add(WordForm(c.getString(0), c.getString(1), c.getInt(2))) }
    }

    /** All the places of the word in the Quran, in text order. */
    fun occurrences(wordId: Int): List<Reference> = db.rawQuery(
        "SELECT sourate, verset, position FROM occurrence WHERE lemme_id = ? ORDER BY sourate, verset, position",
        arrayOf(wordId.toString())
    ).use { c -> buildList { while (c.moveToNext()) add(Reference(c.getInt(0), c.getInt(1), c.getInt(2))) } }

    /**
     * Another example verse for this word, outside the [excluded] verses (surah, verse): the one whose Hamidullah
     * translation is closest to 90 characters, like the pipeline's choice. Null if the word has no other one.
     */
    fun exampleExcluding(wordId: Int, excluded: Set<Pair<Int, Int>>): String? = db.rawQuery(
        """SELECT o.sourate, o.verset, o.position, length(t.texte) FROM occurrence o
               LEFT JOIN traduction t ON t.source = 'Hamidullah' AND t.sourate = o.sourate AND t.verset = o.verset
               WHERE o.lemme_id = ? ORDER BY o.sourate, o.verset, o.position""",
        arrayOf(wordId.toString())
    ).use { c ->
        var best: String? = null
        var bestGap = Int.MAX_VALUE
        while (c.moveToNext()) {
            val s = c.getInt(0)
            val v = c.getInt(1)
            if ((s to v) in excluded) continue
            val gap = if (c.isNull(3)) 1_000_000 else kotlin.math.abs(c.getInt(3) - 90)
            if (gap < bestGap) {
                bestGap = gap
                best = "$s:$v:${c.getInt(2)}"
            }
        }
        best
    }

    /** A verse: its words (in order, to highlight the one being studied) and its translation. */
    fun verse(ref: Reference, translation: String): Verse {
        val words = db.rawQuery(
            "SELECT forme FROM mot WHERE sourate = ? AND verset = ? ORDER BY position",
            arrayOf(ref.surah.toString(), ref.verse.toString())
        ).use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }
        val text = db.rawQuery(
            "SELECT texte FROM traduction WHERE source = ? AND sourate = ? AND verset = ?",
            arrayOf(translation, ref.surah.toString(), ref.verse.toString())
        ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        // A verse shown alone: a quote opened in the previous verse, or closed in the next one, is closed here.
        return Verse(ref, words, text?.let { balanceQuotes(stripNoteMarkers(it)) })
    }

    private var lastSurah: Pair<Int, List<List<QuranWord>>>? = null

    /** The words of a surah, verse by verse (the last surah read stays in memory). */
    @Synchronized
    fun surahWords(surah: Int): List<List<QuranWord>> {
        lastSurah?.let { (n, words) -> if (n == surah) return words }
        return readSurahWords(surah).also { lastSurah = surah to it }
    }

    private fun readSurahWords(surah: Int): List<List<QuranWord>> {
        val byVerse = sortedMapOf<Int, MutableList<QuranWord>>()
        db.rawQuery(
            "SELECT verset, position, forme, lemme_id, morceaux, sens_fr FROM mot WHERE sourate = ? ORDER BY verset, position",
            arrayOf(surah.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val parts = org.json.JSONArray(c.getString(4)).let { a ->
                    (0 until a.length()).map { i ->
                        val p = a.getJSONArray(i)
                        WordPart(
                            p.getString(0),
                            p.getString(1),
                            if (p.isNull(2)) null else p.getString(2),
                            if (p.isNull(3)) null else p.getInt(3)
                        )
                    }
                }
                val v = c.getInt(0)
                byVerse.getOrPut(v) { mutableListOf() } +=
                    QuranWord(Reference(surah, v, c.getInt(1)), c.getString(2), c.getInt(3), parts, c.getStringOrNull(5)?.trim())
            }
        }
        return byVerse.values.map { it.toList() }
    }

    /** Translation of all the verses of a surah (without note markers). */
    fun surahTranslation(surah: Int, source: String): Map<Int, String> =
        db.rawQuery("SELECT verset, texte FROM traduction WHERE source = ? AND sourate = ?", arrayOf(source, surah.toString())).use { c ->
            buildMap { while (c.moveToNext()) put(c.getInt(0), stripNoteMarkers(c.getString(1))) }
        }

    /** For the "% understood" of each surah: the base word of every word of the text, surah by surah. */
    val lemmasBySurah: Map<Int, IntArray> by lazy {
        val m = HashMap<Int, MutableList<Int>>()
        db.rawQuery("SELECT sourate, lemme_id FROM mot", null).use { c ->
            while (c.moveToNext()) m.getOrPut(c.getInt(0)) { mutableListOf() }.add(c.getInt(1))
        }
        m.mapValues { it.value.toIntArray() }
    }

    val hasTimings: Boolean by lazy {
        db.rawQuery("SELECT name FROM sqlite_master WHERE name = 'minutage_verset'", null).use { it.moveToFirst() }
    }

    /** Timings of the verses of a surah for a reciter, if known. */
    fun timings(reciter: String, surah: Int): Map<Int, VerseTiming> {
        if (!hasTimings) return emptyMap()
        return db.rawQuery(
            "SELECT verset, debut, fin, mots FROM minutage_verset WHERE recitateur = ? AND sourate = ?",
            arrayOf(reciter, surah.toString())
        ).use { c ->
            buildMap {
                while (c.moveToNext()) {
                    val words = c.getString(3).split(';').filter { it.isNotBlank() }.map { t ->
                        val (a, b, d) = t.split(',').map(String::toInt)
                        Triple(a, b, d)
                    }
                    put(c.getInt(0), VerseTiming(c.getInt(1), c.getInt(2), words))
                }
            }
        }
    }

    /** How many words of the Quran come before verse [verse] of the surah [surah]. */
    fun wordCountBefore(surah: Int, verse: Int): Int = db.rawQuery(
        "SELECT COUNT(*) FROM mot WHERE sourate < ? OR (sourate = ? AND verset < ?)",
        arrayOf(surah.toString(), surah.toString(), verse.toString())
    ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

    private fun meta(key: String): String? =
        db.rawQuery("SELECT valeur FROM meta WHERE cle = ?", arrayOf(key)).use { c -> if (c.moveToFirst()) c.getString(0) else null }

    private fun loadWords(): List<Word> = db.rawQuery(
        """SELECT id, arabe, arabe_nu, racine_id, categorie, occurrences, palier, phonetique_fr, phonetique_acad,
                      sens, theme, deja_connu_fr, note, lecon_petits_mots, exemple
               FROM lemme ORDER BY id""",
        null
    ).use { c ->
        buildList(c.count) {
            while (c.moveToNext()) {
                add(
                    Word(
                        id = c.getInt(0),
                        arabic = attachedForm(c.getString(1)),
                        bareArabic = c.getString(2),
                        rootId = c.getIntOrNull(3),
                        category = Category.fromLabel(c.getStringOrNull(4)),
                        occurrences = c.getInt(5),
                        tier = c.getIntOrNull(6),
                        frenchPhonetic = c.getStringOrNull(7) ?: "",
                        academicPhonetic = c.getStringOrNull(8) ?: "",
                        meaning = c.getStringOrNull(9) ?: "",
                        theme = c.getStringOrNull(10),
                        knownInFrench = c.getStringOrNull(11),
                        note = c.getStringOrNull(12),
                        inSmallWordsLesson = c.getInt(13) == 1,
                        example = c.getStringOrNull(14)
                    )
                )
            }
        }
    }

    companion object {
        private const val FILE_NAME = "fahimtu.sqlite"

        /** Preference key (in "interne") of the app version whose database was copied: stored value, must not change. */
        private const val COPIED_VERSION_KEY = "base_mots_version_appli"

        /**
         * Copies the database from the assets to the app's database folder, once per app version
         * (an update can bring corrected meanings).
         */
        private fun open(context: Context): SQLiteDatabase {
            val file: File = context.getDatabasePath(FILE_NAME)
            val prefs = context.getSharedPreferences("interne", Context.MODE_PRIVATE)
            val appVersion = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
            if (!file.exists() || prefs.getLong(COPIED_VERSION_KEY, -1) != appVersion) {
                file.parentFile?.mkdirs()
                val temporary = File(file.path + ".tmp")
                context.assets.open(FILE_NAME).use { input -> temporary.outputStream().use { input.copyTo(it) } }
                // Never mark the copy as done if the file did not take its place: the next launch would keep an old database.
                if (!temporary.renameTo(file)) {
                    temporary.delete()
                    throw IOException("Word database copy could not be renamed")
                }
                prefs.edit { putLong(COPIED_VERSION_KEY, appVersion) }
            }
            return SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
        }

        /** Removes the "[1]" note markers from translations: the notes are not shown here. */
        fun stripNoteMarkers(text: String): String = text.replace(Regex("""\s*\[\d+]"""), "").trim().trim('"').trim()

        /**
         * The quotation marks of a verse shown alone, balanced: a missing « or » is added at the start or at the end
         * (the quote starts or continues in a neighbouring verse).
         */
        fun balanceQuotes(text: String): String {
            var open = 0
            var lonelyClosing = 0
            for (c in text) {
                when (c) {
                    '«' -> open++
                    '»' -> if (open > 0) open-- else lonelyClosing++
                }
            }
            if (open == 0 && lonelyClosing == 0) return text
            return "«\u00A0".repeat(lonelyClosing) + text + "\u00A0»".repeat(open)
        }

        private val EDGE_TATWEEL = Regex("""(^|(?<=[\s/]))\u0640(?=\p{L})|\u0640(?=$|[\s/])""")

        /**
         * A small attached word (« ـهُ », « ـكُمْ / ـتُمْ ») shown alone: the elongation stroke (tatweel) at the edge becomes
         * an invisible joiner (ZWJ). The letter keeps its attached shape, without a long stroke, and its vowels stay on it
         * (with Amiri Quran, the stroke shifted them). Tatweels inside a word, or carrying a hamza (ـَٔ), do not change.
         */
        fun attachedForm(text: String): String = if ('\u0640' in text) text.replace(EDGE_TATWEEL, "\u200D") else text
    }
}

private fun android.database.Cursor.getStringOrNull(i: Int): String? = if (isNull(i)) null else getString(i)

private fun android.database.Cursor.getIntOrNull(i: Int): Int? = if (isNull(i)) null else getInt(i)

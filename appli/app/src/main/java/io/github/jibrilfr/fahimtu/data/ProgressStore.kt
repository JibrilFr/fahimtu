package io.github.jibrilfr.fahimtu.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.database.sqlite.transaction
import io.github.jibrilfr.fahimtu.review.HistoryAnswer
import io.github.jibrilfr.fahimtu.review.ReviewCard
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * The user's progress, stored on the phone only (`progression.db`).
 * Everything is kept in memory and rewritten row by row on each change.
 *
 * The file, table and column names, like the fields of the JSON export, come from the first version:
 * they must never change, otherwise users lose their progress.
 */
class ProgressStore(context: Context) {

    // Version 2: the connu_le column (when the word was marked « Je le connais déjà »).
    private val helper = object : SQLiteOpenHelper(context, "progression.db", null, 2) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """CREATE TABLE carte (mot_id INTEGER PRIMARY KEY, stabilite REAL, difficulte REAL, echeance INTEGER,
                   dernier_jour INTEGER, vu_le INTEGER, repetitions INTEGER, oublis INTEGER, connu INTEGER,
                   garde_le INTEGER, note_perso TEXT, connu_le INTEGER)"""
            )
            // Answer history: used for statistics and export.
            db.execSQL("CREATE TABLE reponse (moment INTEGER, jour INTEGER, mot_id INTEGER, note INTEGER, type TEXT)")
            // Start of each session: used to choose the time of the automatic reminder.
            db.execSQL("CREATE TABLE seance (debut INTEGER, jour INTEGER)")
            // Days that count for the streak.
            db.execSQL("CREATE TABLE jour_actif (jour INTEGER PRIMARY KEY)")
            db.execSQL("CREATE TABLE lecon (cle TEXT PRIMARY KEY, faite_le INTEGER)")
        }

        // Gentle migration: words already marked as known keep an empty date (they come after dated words).
        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            if (oldVersion < 2) db.execSQL("ALTER TABLE carte ADD COLUMN connu_le INTEGER")
        }
    }

    private val db get() = helper.writableDatabase

    private val mutableCards = MutableStateFlow(readCards())
    val cards: StateFlow<Map<Int, ReviewCard>> = mutableCards.asStateFlow()

    private val mutableActiveDays = MutableStateFlow(readActiveDays())
    val activeDays: StateFlow<Set<Long>> = mutableActiveDays.asStateFlow()

    private val mutableLessons = MutableStateFlow(readLessons())
    val lessons: StateFlow<Set<String>> = mutableLessons.asStateFlow()

    /**
     * Time (milliseconds) of the last answer given on each word (card, quiz, game), read from the history.
     * Used by the "recently seen" sort, which thus separates words seen on the same day.
     */
    @Volatile
    var lastAnswerTimes: Map<Int, Long> = readLastAnswerTimes()
        private set

    fun card(wordId: Int): ReviewCard = mutableCards.value[wordId] ?: ReviewCard(wordId)

    /** A word marked as known gets its date here (see [ReviewCard.withKnownDate]). */
    fun save(card: ReviewCard) = synchronized(cardsLock) {
        val c = card.withKnownDate(System.currentTimeMillis())
        db.insertWithOnConflict("carte", null, c.values(), SQLiteDatabase.CONFLICT_REPLACE)
        mutableCards.value = mutableCards.value + (c.wordId to c)
    }

    /**
     * « Garder » (keep): a second tap removes the word from the kept words. Returns true if the word is now kept.
     * The screen changes right away (memory); the database write happens separately, off the UI thread,
     * so that the « Garder » animation does not stutter.
     */
    fun toggleKept(wordId: Int): Boolean {
        val c = card(wordId)
        val kept = !c.kept
        synchronized(cardsLock) {
            mutableCards.value = mutableCards.value + (wordId to c.copy(keptAt = if (kept) System.currentTimeMillis() else null))
        }
        writer.execute {
            // Write the card as it is at the time of writing: if it changed in the meantime (session answer,
            // « Annuler »), the latest version goes to the database, never an older one.
            synchronized(cardsLock) {
                mutableCards.value[wordId]?.let { db.insertWithOnConflict("carte", null, it.values(), SQLiteDatabase.CONFLICT_REPLACE) }
            }
        }
        return kept
    }

    /** Writes done off the UI thread, one at a time, in order. */
    private val writer = java.util.concurrent.Executors.newSingleThreadExecutor()

    /** A card is written to the database and to memory in one go: never an old version over a new one. */
    private val cardsLock = Any()

    fun recordAnswer(wordId: Int, grade: Int, type: String, day: Long) {
        val time = System.currentTimeMillis()
        db.insert(
            "reponse",
            null,
            ContentValues().apply {
                put("moment", time)
                put("jour", day)
                put("mot_id", wordId)
                put("note", grade)
                put("type", type)
            }
        )
        lastAnswerTimes = lastAnswerTimes + (wordId to time)
    }

    /**
     * For « Tes mots les plus difficiles »: how many times each word got « Pas su » in review (cards).
     * Mistakes in the small quiz, on the day the word is discovered, do not count as lapses.
     */
    fun reviewMisses(): Map<Int, Int> =
        db.rawQuery("SELECT mot_id, COUNT(*) FROM reponse WHERE type = 'carte' AND note = 1 GROUP BY mot_id", null).use { c ->
            buildMap { while (c.moveToNext()) put(c.getInt(0), c.getInt(1)) }
        }

    /**
     * The answers given in the sessions (new words and review cards, not the games), in order: the history day by day.
     * "quiz" and "carte" are the stored kinds of answers.
     */
    fun sessionAnswers(): List<HistoryAnswer> =
        db.rawQuery("SELECT jour, mot_id, type, note FROM reponse WHERE type IN ('quiz', 'carte') ORDER BY moment", null).use { c ->
            buildList {
                while (c.moveToNext()) add(HistoryAnswer(c.getLong(0), c.getInt(1), c.getString(2) == "quiz", c.getInt(3) == 1))
            }
        }

    fun recordSession(day: Long) {
        db.insert(
            "seance",
            null,
            ContentValues().apply {
                put("debut", System.currentTimeMillis())
                put("jour", day)
            }
        )
    }

    /** Session starts since [sinceMillis] (for the reminder time). */
    fun sessionStarts(sinceMillis: Long): List<Long> =
        db.rawQuery("SELECT debut FROM seance WHERE debut >= ? ORDER BY debut", arrayOf(sinceMillis.toString())).use { c ->
            buildList { while (c.moveToNext()) add(c.getLong(0)) }
        }

    fun markActiveDay(day: Long) {
        if (day in mutableActiveDays.value) return
        db.insertWithOnConflict("jour_actif", null, ContentValues().apply { put("jour", day) }, SQLiteDatabase.CONFLICT_IGNORE)
        mutableActiveDays.value = mutableActiveDays.value + day
    }

    fun markLessonDone(key: String) {
        db.insertWithOnConflict(
            "lecon",
            null,
            ContentValues().apply {
                put("cle", key)
                put("faite_le", System.currentTimeMillis())
            },
            SQLiteDatabase.CONFLICT_REPLACE
        )
        mutableLessons.value = mutableLessons.value + key
    }

    /** « Marquer à refaire »: the lesson is to do again. */
    fun unmarkLesson(key: String) {
        db.delete("lecon", "cle = ?", arrayOf(key))
        mutableLessons.value = mutableLessons.value - key
    }

    // ------------------------------------------------------------------ export / import

    /** All the progress in a readable JSON file (cards, history, sessions, streaks, lessons). */
    fun exportJson(settings: JSONObject): String {
        val root = JSONObject()
        root.put("format", "fahimtu-progression")
        root.put("version", 1)
        root.put("exporte_le", System.currentTimeMillis())
        root.put("reglages", settings)
        root.put("cartes", JSONArray().apply { mutableCards.value.values.sortedBy { it.wordId }.forEach { put(it.json()) } })
        root.put("reponses", tableToJson("SELECT moment, jour, mot_id, note, type FROM reponse ORDER BY moment"))
        root.put("seances", tableToJson("SELECT debut, jour FROM seance ORDER BY debut"))
        root.put("jours_actifs", JSONArray(mutableActiveDays.value.sorted()))
        root.put("lecons", JSONArray(mutableLessons.value.sorted()))
        return root.toString(1)
    }

    /**
     * Replaces all the progress with the file's. Returns the settings it contained.
     * Throws [ImportFailedException] if the file cannot be read or written: then nothing has changed (one transaction).
     */
    fun importJson(text: String): JSONObject? {
        val root = try {
            JSONObject(text).also { replaceAll(it) }
        } catch (e: JSONException) {
            throw ImportFailedException(e)
        } catch (e: IllegalArgumentException) {
            throw ImportFailedException(e)
        } catch (e: SQLiteException) {
            throw ImportFailedException(e)
        }
        mutableCards.value = readCards()
        mutableActiveDays.value = readActiveDays()
        mutableLessons.value = readLessons()
        lastAnswerTimes = readLastAnswerTimes()
        return root.optJSONObject("reglages")
    }

    private fun replaceAll(root: JSONObject) {
        require(root.optString("format") == "fahimtu-progression") { "Not a Fahimtu progress file" }
        val d = db
        d.transaction {
            listOf("carte", "reponse", "seance", "jour_actif", "lecon").forEach { d.delete(it, null, null) }
            root.optJSONArray("cartes")?.objects()?.forEach { d.insert("carte", null, cardFromJson(it).values()) }
            root.optJSONArray("reponses")?.objects()?.forEach { o ->
                d.insert(
                    "reponse",
                    null,
                    ContentValues().apply {
                        put("moment", o.getLong("moment"))
                        put("jour", o.getLong("jour"))
                        put("mot_id", o.getInt("mot_id"))
                        put("note", o.getInt("note"))
                        put("type", o.optString("type"))
                    }
                )
            }
            root.optJSONArray("seances")?.objects()?.forEach { o ->
                d.insert(
                    "seance",
                    null,
                    ContentValues().apply {
                        put("debut", o.getLong("debut"))
                        put("jour", o.getLong("jour"))
                    }
                )
            }
            root.optJSONArray("jours_actifs")?.let { a ->
                for (i in 0 until a.length()) d.insert("jour_actif", null, ContentValues().apply { put("jour", a.getLong(i)) })
            }
            root.optJSONArray("lecons")?.let { a ->
                for (i in 0 until a.length()) {
                    d.insert(
                        "lecon",
                        null,
                        ContentValues().apply {
                            put("cle", a.getString(i))
                            put("faite_le", 0L)
                        }
                    )
                }
            }
        }
    }

    // ------------------------------------------------------------------ reading

    private fun readCards(): Map<Int, ReviewCard> = db.rawQuery("SELECT * FROM carte", null).use { c ->
        val m = HashMap<Int, ReviewCard>(c.count)
        while (c.moveToNext()) {
            fun d(n: String) = c.getColumnIndexOrThrow(n).let { if (c.isNull(it)) null else c.getDouble(it) }

            fun l(n: String) = c.getColumnIndexOrThrow(n).let { if (c.isNull(it)) null else c.getLong(it) }

            fun s(n: String) = c.getColumnIndexOrThrow(n).let { if (c.isNull(it)) null else c.getString(it) }
            val card = ReviewCard(
                wordId = l("mot_id")!!.toInt(),
                stability = d("stabilite"),
                difficulty = d("difficulte"),
                due = l("echeance"),
                lastReviewDay = l("dernier_jour"),
                seenOn = l("vu_le"),
                repetitions = l("repetitions")?.toInt() ?: 0,
                lapses = l("oublis")?.toInt() ?: 0,
                alreadyKnown = (l("connu") ?: 0L) == 1L,
                keptAt = l("garde_le"),
                personalNote = s("note_perso"),
                alreadyKnownAt = l("connu_le")
            )
            m[card.wordId] = card
        }
        m
    }

    private fun readActiveDays(): Set<Long> =
        db.rawQuery("SELECT jour FROM jour_actif", null).use { c -> buildSet { while (c.moveToNext()) add(c.getLong(0)) } }

    private fun readLastAnswerTimes(): Map<Int, Long> =
        db.rawQuery("SELECT mot_id, MAX(moment) FROM reponse GROUP BY mot_id", null).use { c ->
            HashMap<Int, Long>(c.count).apply { while (c.moveToNext()) put(c.getInt(0), c.getLong(1)) }
        }

    private fun readLessons(): Set<String> =
        db.rawQuery("SELECT cle FROM lecon", null).use { c -> buildSet { while (c.moveToNext()) add(c.getString(0)) } }

    private fun tableToJson(sql: String): JSONArray = db.rawQuery(sql, null).use { c ->
        val a = JSONArray()
        while (c.moveToNext()) {
            val o = JSONObject()
            for (i in 0 until c.columnCount) {
                when (c.getType(i)) {
                    android.database.Cursor.FIELD_TYPE_INTEGER -> o.put(c.getColumnName(i), c.getLong(i))
                    android.database.Cursor.FIELD_TYPE_FLOAT -> o.put(c.getColumnName(i), c.getDouble(i))
                    android.database.Cursor.FIELD_TYPE_STRING -> o.put(c.getColumnName(i), c.getString(i))
                    else -> Unit
                }
            }
            a.put(o)
        }
        a
    }
}

/** The import of a backup failed (unreadable file, or write refused): the progress has not changed. */
class ImportFailedException(cause: Throwable) : Exception(cause)

/** A backup larger than this is not one (years of answers weigh a few megabytes): refused before filling the memory. */
internal const val MAX_BACKUP_BYTES = 64 * 1024 * 1024

/** Reads a backup file as text. Throws an [IOException] if it is larger than [maxBytes]. */
internal fun readBackupText(input: InputStream, maxBytes: Int = MAX_BACKUP_BYTES): String {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(64 * 1024)
    while (true) {
        val n = input.read(buffer)
        if (n < 0) break
        out.write(buffer, 0, n)
        if (out.size() > maxBytes) throw IOException("File too large to be a backup")
    }
    return out.toByteArray().decodeToString()
}

/** The database row of a card (column names of `progression.db`). */
private fun ReviewCard.values() = ContentValues().apply {
    put("mot_id", wordId)
    put("stabilite", stability)
    put("difficulte", difficulty)
    put("echeance", due)
    put("dernier_jour", lastReviewDay)
    put("vu_le", seenOn)
    put("repetitions", repetitions)
    put("oublis", lapses)
    put("connu", if (alreadyKnown) 1 else 0)
    put("garde_le", keptAt)
    put("note_perso", personalNote)
    put("connu_le", alreadyKnownAt)
}

/** A card in the JSON export (same field names as the database columns). */
private fun ReviewCard.json() = JSONObject().apply {
    put("mot_id", wordId)
    putOpt("stabilite", stability)
    putOpt("difficulte", difficulty)
    putOpt("echeance", due)
    putOpt("dernier_jour", lastReviewDay)
    putOpt("vu_le", seenOn)
    put("repetitions", repetitions)
    put("oublis", lapses)
    put("connu", alreadyKnown)
    putOpt("garde_le", keptAt)
    putOpt("note_perso", personalNote)
    putOpt("connu_le", alreadyKnownAt)
}

private fun cardFromJson(o: JSONObject) = ReviewCard(
    wordId = o.getInt("mot_id"),
    stability = o.optDoubleOrNull("stabilite"),
    difficulty = o.optDoubleOrNull("difficulte"),
    due = o.optLongOrNull("echeance"),
    lastReviewDay = o.optLongOrNull("dernier_jour"),
    seenOn = o.optLongOrNull("vu_le"),
    repetitions = o.optInt("repetitions"),
    lapses = o.optInt("oublis"),
    alreadyKnown = o.optBoolean("connu"),
    keptAt = o.optLongOrNull("garde_le"),
    personalNote = if (o.has("note_perso")) o.getString("note_perso") else null,
    alreadyKnownAt = o.optLongOrNull("connu_le")
)

private fun JSONObject.optDoubleOrNull(k: String) = if (has(k) && !isNull(k)) getDouble(k) else null

private fun JSONObject.optLongOrNull(k: String) = if (has(k) && !isNull(k)) getLong(k) else null

private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

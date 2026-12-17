package io.github.jibrilfr.fahimtu.donnees

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import io.github.jibrilfr.fahimtu.revision.Carte
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * La progression de l'utilisateur, stockée sur le téléphone seulement (`progression.db`).
 * Tout est gardé en mémoire et réécrit ligne par ligne à chaque changement.
 */
class Progression(context: Context) {

    // Version 2 : la colonne connu_le (moment où le mot a été marqué « Je le connais déjà »).
    private val helper = object : SQLiteOpenHelper(context, "progression.db", null, 2) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """CREATE TABLE carte (mot_id INTEGER PRIMARY KEY, stabilite REAL, difficulte REAL, echeance INTEGER,
                   dernier_jour INTEGER, vu_le INTEGER, repetitions INTEGER, oublis INTEGER, connu INTEGER,
                   garde_le INTEGER, note_perso TEXT, connu_le INTEGER)"""
            )
            // Historique des réponses : sert aux statistiques et à l'export.
            db.execSQL("CREATE TABLE reponse (moment INTEGER, jour INTEGER, mot_id INTEGER, note INTEGER, type TEXT)")
            // Début de chaque séance : sert à choisir l'heure du rappel automatique.
            db.execSQL("CREATE TABLE seance (debut INTEGER, jour INTEGER)")
            // Jours qui comptent pour la série.
            db.execSQL("CREATE TABLE jour_actif (jour INTEGER PRIMARY KEY)")
            db.execSQL("CREATE TABLE lecon (cle TEXT PRIMARY KEY, faite_le INTEGER)")
        }

        // Migration douce : les mots déjà marqués connus gardent une date vide (ils passent après les mots datés).
        override fun onUpgrade(db: SQLiteDatabase, ancienne: Int, nouvelle: Int) {
            if (ancienne < 2) db.execSQL("ALTER TABLE carte ADD COLUMN connu_le INTEGER")
        }
    }

    private val db get() = helper.writableDatabase

    private val _cartes = MutableStateFlow(lireCartes())
    val cartes: StateFlow<Map<Int, Carte>> = _cartes.asStateFlow()

    private val _joursActifs = MutableStateFlow(lireJoursActifs())
    val joursActifs: StateFlow<Set<Long>> = _joursActifs.asStateFlow()

    private val _lecons = MutableStateFlow(lireLecons())
    val lecons: StateFlow<Set<String>> = _lecons.asStateFlow()

    /**
     * Moment (millisecondes) de la dernière réponse donnée sur chaque mot (carte, quiz, jeu), lu dans l'historique.
     * Sert au tri « vus récemment », qui départage ainsi les mots vus le même jour.
     */
    @Volatile
    var derniersMoments: Map<Int, Long> = lireDerniersMoments()
        private set

    fun carte(motId: Int): Carte = _cartes.value[motId] ?: Carte(motId)

    /** Un mot marqué connu reçoit ici sa date (voir [Carte.avecDateConnu]). */
    fun enregistrer(carte: Carte) = synchronized(verrouCartes) {
        val c = carte.avecDateConnu(System.currentTimeMillis())
        db.insertWithOnConflict("carte", null, c.valeurs(), SQLiteDatabase.CONFLICT_REPLACE)
        _cartes.value = _cartes.value + (c.motId to c)
    }

    /**
     * « Garder » : un second appui retire le mot des Mots gardés. Renvoie vrai si le mot est maintenant gardé.
     * L'écran change tout de suite (mémoire) ; l'écriture dans la base se fait à part, hors du fil de l'écran,
     * pour que l'animation du « Garder » ne saccade pas.
     */
    fun basculerGarde(motId: Int): Boolean {
        val c = carte(motId)
        val garde = !c.garde
        synchronized(verrouCartes) {
            _cartes.value = _cartes.value + (motId to c.copy(gardeLe = if (garde) System.currentTimeMillis() else null))
        }
        ecritures.execute {
            // On écrit la carte telle qu'elle est au moment d'écrire : si elle a changé entre-temps (réponse en
            // séance, « Annuler »), c'est la dernière version qui part dans la base, jamais une plus ancienne.
            synchronized(verrouCartes) {
                _cartes.value[motId]?.let { db.insertWithOnConflict("carte", null, it.valeurs(), SQLiteDatabase.CONFLICT_REPLACE) }
            }
        }
        return garde
    }

    /** Les écritures faites hors du fil de l'écran, une par une, dans l'ordre. */
    private val ecritures = java.util.concurrent.Executors.newSingleThreadExecutor()

    /** Une carte s'écrit dans la base et en mémoire d'un seul tenant : jamais une ancienne version par-dessus une nouvelle. */
    private val verrouCartes = Any()

    fun noterReponse(motId: Int, note: Int, type: String, jour: Long) {
        val moment = System.currentTimeMillis()
        db.insert("reponse", null, ContentValues().apply {
            put("moment", moment); put("jour", jour); put("mot_id", motId); put("note", note); put("type", type)
        })
        derniersMoments = derniersMoments + (motId to moment)
    }

    /**
     * Pour « Tes mots les plus difficiles » : combien de fois chaque mot a reçu « Pas su » en révision (cartes).
     * Les erreurs du petit quiz, le jour où on découvre le mot, ne comptent pas comme des oublis.
     */
    fun pasSusEnRevision(): Map<Int, Int> =
        db.rawQuery("SELECT mot_id, COUNT(*) FROM reponse WHERE type = 'carte' AND note = 1 GROUP BY mot_id", null).use { c ->
            buildMap { while (c.moveToNext()) put(c.getInt(0), c.getInt(1)) }
        }

    fun noterSeance(jour: Long) {
        db.insert("seance", null, ContentValues().apply { put("debut", System.currentTimeMillis()); put("jour", jour) })
    }

    /** Débuts des séances depuis [depuisMillis] (pour l'heure du rappel). */
    fun debutsDeSeance(depuisMillis: Long): List<Long> =
        db.rawQuery("SELECT debut FROM seance WHERE debut >= ? ORDER BY debut", arrayOf(depuisMillis.toString())).use { c ->
            buildList { while (c.moveToNext()) add(c.getLong(0)) }
        }

    fun marquerJourActif(jour: Long) {
        if (jour in _joursActifs.value) return
        db.insertWithOnConflict("jour_actif", null, ContentValues().apply { put("jour", jour) }, SQLiteDatabase.CONFLICT_IGNORE)
        _joursActifs.value = _joursActifs.value + jour
    }

    fun marquerLecon(cle: String) {
        db.insertWithOnConflict("lecon", null, ContentValues().apply { put("cle", cle); put("faite_le", System.currentTimeMillis()) },
            SQLiteDatabase.CONFLICT_REPLACE)
        _lecons.value = _lecons.value + cle
    }

    /** « Marquer à refaire » : la leçon redevient à faire. */
    fun retirerLecon(cle: String) {
        db.delete("lecon", "cle = ?", arrayOf(cle))
        _lecons.value = _lecons.value - cle
    }

    // ------------------------------------------------------------------ export / import

    /** Toute la progression dans un fichier JSON lisible (cartes, historique, séances, séries, leçons). */
    fun exporter(reglages: JSONObject): String {
        val racine = JSONObject()
        racine.put("format", "fahimtu-progression")
        racine.put("version", 1)
        racine.put("exporte_le", System.currentTimeMillis())
        racine.put("reglages", reglages)
        racine.put("cartes", JSONArray().apply { _cartes.value.values.sortedBy { it.motId }.forEach { put(it.json()) } })
        racine.put("reponses", tableEnJson("SELECT moment, jour, mot_id, note, type FROM reponse ORDER BY moment"))
        racine.put("seances", tableEnJson("SELECT debut, jour FROM seance ORDER BY debut"))
        racine.put("jours_actifs", JSONArray(_joursActifs.value.sorted()))
        racine.put("lecons", JSONArray(_lecons.value.sorted()))
        return racine.toString(1)
    }

    /** Remplace toute la progression par celle du fichier. Renvoie les réglages qu'il contenait. */
    fun importer(texte: String): JSONObject? {
        val racine = JSONObject(texte)
        require(racine.optString("format") == "fahimtu-progression") { "Ce fichier n’est pas une progression Fahimtu." }
        val d = db
        d.beginTransaction()
        try {
            listOf("carte", "reponse", "seance", "jour_actif", "lecon").forEach { d.delete(it, null, null) }
            racine.optJSONArray("cartes")?.objets()?.forEach { d.insert("carte", null, carteDepuisJson(it).valeurs()) }
            racine.optJSONArray("reponses")?.objets()?.forEach { o ->
                d.insert("reponse", null, ContentValues().apply {
                    put("moment", o.getLong("moment")); put("jour", o.getLong("jour")); put("mot_id", o.getInt("mot_id"))
                    put("note", o.getInt("note")); put("type", o.optString("type"))
                })
            }
            racine.optJSONArray("seances")?.objets()?.forEach { o ->
                d.insert("seance", null, ContentValues().apply { put("debut", o.getLong("debut")); put("jour", o.getLong("jour")) })
            }
            racine.optJSONArray("jours_actifs")?.let { a ->
                for (i in 0 until a.length()) d.insert("jour_actif", null, ContentValues().apply { put("jour", a.getLong(i)) })
            }
            racine.optJSONArray("lecons")?.let { a ->
                for (i in 0 until a.length()) d.insert("lecon", null, ContentValues().apply { put("cle", a.getString(i)); put("faite_le", 0L) })
            }
            d.setTransactionSuccessful()
        } finally {
            d.endTransaction()
        }
        _cartes.value = lireCartes()
        _joursActifs.value = lireJoursActifs()
        _lecons.value = lireLecons()
        derniersMoments = lireDerniersMoments()
        return racine.optJSONObject("reglages")
    }

    // ------------------------------------------------------------------ lecture

    private fun lireCartes(): Map<Int, Carte> =
        db.rawQuery("SELECT * FROM carte", null).use { c ->
            val m = HashMap<Int, Carte>(c.count)
            while (c.moveToNext()) {
                fun d(n: String) = c.getColumnIndexOrThrow(n).let { if (c.isNull(it)) null else c.getDouble(it) }
                fun l(n: String) = c.getColumnIndexOrThrow(n).let { if (c.isNull(it)) null else c.getLong(it) }
                fun s(n: String) = c.getColumnIndexOrThrow(n).let { if (c.isNull(it)) null else c.getString(it) }
                val carte = Carte(
                    motId = l("mot_id")!!.toInt(), stabilite = d("stabilite"), difficulte = d("difficulte"),
                    echeance = l("echeance"), dernierJour = l("dernier_jour"), vuLe = l("vu_le"),
                    repetitions = l("repetitions")?.toInt() ?: 0, oublis = l("oublis")?.toInt() ?: 0,
                    connu = (l("connu") ?: 0L) == 1L, gardeLe = l("garde_le"), notePerso = s("note_perso"),
                    connuLe = l("connu_le"),
                )
                m[carte.motId] = carte
            }
            m
        }

    private fun lireJoursActifs(): Set<Long> =
        db.rawQuery("SELECT jour FROM jour_actif", null).use { c -> buildSet { while (c.moveToNext()) add(c.getLong(0)) } }

    private fun lireDerniersMoments(): Map<Int, Long> =
        db.rawQuery("SELECT mot_id, MAX(moment) FROM reponse GROUP BY mot_id", null).use { c ->
            HashMap<Int, Long>(c.count).apply { while (c.moveToNext()) put(c.getInt(0), c.getLong(1)) }
        }

    private fun lireLecons(): Set<String> =
        db.rawQuery("SELECT cle FROM lecon", null).use { c -> buildSet { while (c.moveToNext()) add(c.getString(0)) } }

    private fun tableEnJson(sql: String): JSONArray = db.rawQuery(sql, null).use { c ->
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

private fun Carte.valeurs() = ContentValues().apply {
    put("mot_id", motId); put("stabilite", stabilite); put("difficulte", difficulte); put("echeance", echeance)
    put("dernier_jour", dernierJour); put("vu_le", vuLe); put("repetitions", repetitions); put("oublis", oublis)
    put("connu", if (connu) 1 else 0); put("garde_le", gardeLe); put("note_perso", notePerso); put("connu_le", connuLe)
}

private fun Carte.json() = JSONObject().apply {
    put("mot_id", motId); putOpt("stabilite", stabilite); putOpt("difficulte", difficulte); putOpt("echeance", echeance)
    putOpt("dernier_jour", dernierJour); putOpt("vu_le", vuLe); put("repetitions", repetitions); put("oublis", oublis)
    put("connu", connu); putOpt("garde_le", gardeLe); putOpt("note_perso", notePerso); putOpt("connu_le", connuLe)
}

private fun carteDepuisJson(o: JSONObject) = Carte(
    motId = o.getInt("mot_id"),
    stabilite = o.optDoubleOrNull("stabilite"), difficulte = o.optDoubleOrNull("difficulte"),
    echeance = o.optLongOrNull("echeance"), dernierJour = o.optLongOrNull("dernier_jour"), vuLe = o.optLongOrNull("vu_le"),
    repetitions = o.optInt("repetitions"), oublis = o.optInt("oublis"), connu = o.optBoolean("connu"),
    gardeLe = o.optLongOrNull("garde_le"), notePerso = if (o.has("note_perso")) o.getString("note_perso") else null,
    connuLe = o.optLongOrNull("connu_le"),
)

private fun JSONObject.optDoubleOrNull(k: String) = if (has(k) && !isNull(k)) getDouble(k) else null
private fun JSONObject.optLongOrNull(k: String) = if (has(k) && !isNull(k)) getLong(k) else null
private fun JSONArray.objets(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

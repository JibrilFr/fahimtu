package io.github.jibrilfr.fahimtu.donnees

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import kotlin.concurrent.thread

/**
 * La base de mots, en lecture seule : construite par le pipeline (`pipeline/construire.py`),
 * embarquée dans l'APK, puis copiée au premier lancement.
 *
 * Les 4 805 mots tiennent en mémoire ; le reste (versets, traductions…) est lu à la demande.
 */
class BaseMots(context: Context) {

    private val db: SQLiteDatabase = ouvrir(context)

    val mots: List<Mot> = chargerMots()
    private val parId: Map<Int, Mot> = mots.associateBy { it.id }

    /** Nombre total de mots du Coran comptés (somme des occurrences des mots de base). */
    val totalOccurrences: Long = mots.sumOf { it.occurrences.toLong() }

    private val _indexRecherche = lazy { Recherche.indexer(mots) }

    /**
     * Les mots préparés pour la recherche et les tris (formes sans accents ni voyelles, clés de tri).
     * Calculés une seule fois, en arrière-plan dès l'ouverture de la base : ne pas lire depuis le fil principal
     * avant [indexRecherchePret].
     */
    val indexRecherche: List<MotIndexe> by _indexRecherche

    val indexRecherchePret: Boolean get() = _indexRecherche.isInitialized()

    init {
        thread(name = "index-recherche", isDaemon = true) { indexRecherche }
    }

    val sourates: List<Sourate> by lazy {
        // nom_arabe n'existe que dans les bases récentes : on le lit s'il est là.
        val avecArabe = db.rawQuery("SELECT * FROM sourate LIMIT 0", null).use { it.getColumnIndex("nom_arabe") >= 0 }
        db.rawQuery("SELECT numero, nom, sens, nb_versets${if (avecArabe) ", nom_arabe" else ""} FROM sourate ORDER BY numero", null).use { c ->
            buildList { while (c.moveToNext()) add(Sourate(c.getInt(0), c.getString(1), c.getStringOrNull(2), c.getInt(3), if (avecArabe) c.getStringOrNull(4) else null)) }
        }
    }

    val morceaux: List<Morceau> by lazy {
        db.rawQuery("SELECT cle, type, arabe, nom, explication FROM morceau", null).use { c ->
            buildList { while (c.moveToNext()) add(Morceau(c.getString(0), c.getString(1), c.getStringOrNull(2)?.let(::formeCollee), c.getString(3), c.getString(4))) }
        }
    }

    val licences: List<Pair<String, String>> by lazy {
        db.rawQuery("SELECT source, texte FROM licence ORDER BY source", null).use { c ->
            buildList { while (c.moveToNext()) add(c.getString(0) to c.getString(1)) }
        }
    }

    val versionDonnees: String by lazy { meta("version_donnees") ?: "?" }
    val contact: String by lazy { meta("contact") ?: "fahimtu.rule960@passmail.com" }

    fun mot(id: Int): Mot? = parId[id]

    fun racine(id: Int): Racine? =
        db.rawQuery("SELECT id, racine, lettres, sens FROM racine WHERE id = ?", arrayOf(id.toString())).use { c ->
            if (c.moveToFirst()) Racine(c.getInt(0), c.getString(1), c.getString(2), c.getStringOrNull(3)) else null
        }

    fun famille(racineId: Int): List<Mot> = mots.filter { it.racineId == racineId }

    fun sensContexte(motId: Int): List<SensContexte> =
        db.rawQuery("SELECT sens, part, exemple FROM sens_contexte WHERE lemme_id = ? ORDER BY ordre", arrayOf(motId.toString())).use { c ->
            buildList { while (c.moveToNext()) add(SensContexte(c.getString(0), c.getDouble(1), Reference.lire(c.getStringOrNull(2)))) }
        }

    fun formes(motId: Int): List<Forme> =
        db.rawQuery("SELECT forme, description, occurrences FROM forme WHERE lemme_id = ? ORDER BY occurrences DESC", arrayOf(motId.toString())).use { c ->
            buildList { while (c.moveToNext()) add(Forme(c.getString(0), c.getString(1), c.getInt(2))) }
        }

    /** Toutes les places du mot dans le Coran, dans l'ordre du texte. */
    fun occurrences(motId: Int): List<Reference> =
        db.rawQuery(
            "SELECT sourate, verset, position FROM occurrence WHERE lemme_id = ? ORDER BY sourate, verset, position",
            arrayOf(motId.toString()),
        ).use { c -> buildList { while (c.moveToNext()) add(Reference(c.getInt(0), c.getInt(1), c.getInt(2))) } }

    /**
     * Un autre verset d'exemple pour ce mot, hors des versets [exclus] (sourate, verset) : celui dont la traduction de
     * Hamidullah est la plus proche de 90 caractères, comme le choix du pipeline. Null si le mot n'en a pas d'autre.
     */
    fun exempleHors(motId: Int, exclus: Set<Pair<Int, Int>>): String? =
        db.rawQuery(
            """SELECT o.sourate, o.verset, o.position, length(t.texte) FROM occurrence o
               LEFT JOIN traduction t ON t.source = 'Hamidullah' AND t.sourate = o.sourate AND t.verset = o.verset
               WHERE o.lemme_id = ? ORDER BY o.sourate, o.verset, o.position""",
            arrayOf(motId.toString()),
        ).use { c ->
            var meilleur: String? = null
            var ecart = Int.MAX_VALUE
            while (c.moveToNext()) {
                val s = c.getInt(0)
                val v = c.getInt(1)
                if ((s to v) in exclus) continue
                val e = if (c.isNull(3)) 1_000_000 else kotlin.math.abs(c.getInt(3) - 90)
                if (e < ecart) { ecart = e; meilleur = "$s:$v:${c.getInt(2)}" }
            }
            meilleur
        }

    /** Un verset : ses mots (dans l'ordre, pour surligner celui qu'on étudie) et sa traduction. */
    fun verset(ref: Reference, traduction: String): Verset {
        val mots = db.rawQuery(
            "SELECT forme FROM mot WHERE sourate = ? AND verset = ? ORDER BY position",
            arrayOf(ref.sourate.toString(), ref.verset.toString()),
        ).use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }
        val texte = db.rawQuery(
            "SELECT texte FROM traduction WHERE source = ? AND sourate = ? AND verset = ?",
            arrayOf(traduction, ref.sourate.toString(), ref.verset.toString()),
        ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        // Un verset montré seul : une citation commencée au verset d'avant, ou finie au suivant, est refermée ici.
        return Verset(ref, mots, texte?.let { guillemetsApparies(sansAppelsDeNote(it)) })
    }

    private var derniereSourate: Pair<Int, List<List<MotCoran>>>? = null

    /** Les mots d'une sourate, verset par verset (la dernière sourate lue reste en mémoire). */
    @Synchronized
    fun motsDeSourate(sourate: Int): List<List<MotCoran>> {
        derniereSourate?.let { (n, mots) -> if (n == sourate) return mots }
        return lireMotsDeSourate(sourate).also { derniereSourate = sourate to it }
    }

    private fun lireMotsDeSourate(sourate: Int): List<List<MotCoran>> {
        val parVerset = sortedMapOf<Int, MutableList<MotCoran>>()
        db.rawQuery(
            "SELECT verset, position, forme, lemme_id, morceaux, sens_fr FROM mot WHERE sourate = ? ORDER BY verset, position",
            arrayOf(sourate.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                val pieces = org.json.JSONArray(c.getString(4)).let { a ->
                    (0 until a.length()).map { i ->
                        val p = a.getJSONArray(i)
                        Piece(p.getString(0), p.getString(1), if (p.isNull(2)) null else p.getString(2), if (p.isNull(3)) null else p.getInt(3))
                    }
                }
                val v = c.getInt(0)
                parVerset.getOrPut(v) { mutableListOf() } +=
                    MotCoran(Reference(sourate, v, c.getInt(1)), c.getString(2), c.getInt(3), pieces, c.getStringOrNull(5)?.trim())
            }
        }
        return parVerset.values.map { it.toList() }
    }

    /** Un mot précis d'un verset. */
    fun motCoran(ref: Reference): MotCoran? = motsDeSourate(ref.sourate).getOrNull(ref.verset - 1)?.firstOrNull { it.reference.position == ref.position }

    /** Traduction de tous les versets d'une sourate (sans les appels de note). */
    fun traductionSourate(sourate: Int, source: String): Map<Int, String> =
        db.rawQuery("SELECT verset, texte FROM traduction WHERE source = ? AND sourate = ?", arrayOf(source, sourate.toString())).use { c ->
            buildMap { while (c.moveToNext()) put(c.getInt(0), sansAppelsDeNote(c.getString(1))) }
        }

    /** Pour le % compris de chaque sourate : les mots de base de chaque mot du texte, sourate par sourate. */
    val lemmesParSourate: Map<Int, IntArray> by lazy {
        val m = HashMap<Int, MutableList<Int>>()
        db.rawQuery("SELECT sourate, lemme_id FROM mot", null).use { c ->
            while (c.moveToNext()) m.getOrPut(c.getInt(0)) { mutableListOf() }.add(c.getInt(1))
        }
        m.mapValues { it.value.toIntArray() }
    }

    val aMinutage: Boolean by lazy {
        db.rawQuery("SELECT name FROM sqlite_master WHERE name = 'minutage_verset'", null).use { it.moveToFirst() }
    }

    /** Minutage des versets d'une sourate pour un récitateur, s'il est connu. */
    fun minutage(recitateur: String, sourate: Int): Map<Int, MinutageVerset> {
        if (!aMinutage) return emptyMap()
        return db.rawQuery(
            "SELECT verset, debut, fin, mots FROM minutage_verset WHERE recitateur = ? AND sourate = ?",
            arrayOf(recitateur, sourate.toString()),
        ).use { c ->
            buildMap {
                while (c.moveToNext()) {
                    val mots = c.getString(3).split(';').filter { it.isNotBlank() }.map { t ->
                        val (a, b, d) = t.split(',').map(String::toInt); Triple(a, b, d)
                    }
                    put(c.getInt(0), MinutageVerset(c.getInt(1), c.getInt(2), mots))
                }
            }
        }
    }

    private fun meta(cle: String): String? =
        db.rawQuery("SELECT valeur FROM meta WHERE cle = ?", arrayOf(cle)).use { c -> if (c.moveToFirst()) c.getString(0) else null }

    private fun chargerMots(): List<Mot> =
        db.rawQuery(
            """SELECT id, arabe, arabe_nu, racine_id, categorie, occurrences, palier, phonetique_fr, phonetique_acad,
                      sens, theme, deja_connu_fr, note, lecon_petits_mots, exemple
               FROM lemme ORDER BY id""",
            null,
        ).use { c ->
            buildList(c.count) {
                while (c.moveToNext()) add(
                    Mot(
                        id = c.getInt(0),
                        arabe = formeCollee(c.getString(1)),
                        arabeNu = c.getString(2),
                        racineId = c.getIntOrNull(3),
                        categorie = Categorie.depuis(c.getStringOrNull(4)),
                        occurrences = c.getInt(5),
                        palier = c.getIntOrNull(6),
                        phonetiqueFr = c.getStringOrNull(7) ?: "",
                        phonetiqueAcad = c.getStringOrNull(8) ?: "",
                        sens = c.getStringOrNull(9) ?: "",
                        theme = c.getStringOrNull(10),
                        dejaConnuFr = c.getStringOrNull(11),
                        note = c.getStringOrNull(12),
                        leconPetitsMots = c.getInt(13) == 1,
                        exemple = c.getStringOrNull(14),
                    )
                )
            }
        }

    companion object {
        private const val NOM = "fahimtu.sqlite"
        private const val VERSION_COPIEE = "base_mots_version_appli"

        /**
         * Copie la base des assets vers le dossier des bases de l'appli, une fois par version de l'appli
         * (une mise à jour peut apporter des sens corrigés).
         */
        private fun ouvrir(context: Context): SQLiteDatabase {
            val fichier: File = context.getDatabasePath(NOM)
            val prefs = context.getSharedPreferences("interne", Context.MODE_PRIVATE)
            val versionAppli = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
            if (!fichier.exists() || prefs.getLong(VERSION_COPIEE, -1) != versionAppli) {
                fichier.parentFile?.mkdirs()
                val temporaire = File(fichier.path + ".tmp")
                context.assets.open(NOM).use { entree -> temporaire.outputStream().use { entree.copyTo(it) } }
                temporaire.renameTo(fichier)
                prefs.edit().putLong(VERSION_COPIEE, versionAppli).apply()
            }
            return SQLiteDatabase.openDatabase(fichier.path, null, SQLiteDatabase.OPEN_READONLY)
        }

        /** Retire les appels de note « [1] » des traductions : les notes ne sont pas affichées ici. */
        fun sansAppelsDeNote(texte: String): String =
            texte.replace(Regex("""\s*\[\d+]"""), "").trim().trim('"').trim()

        /**
         * Les guillemets d'un verset montré seul, appariés : « » manquant ajouté au début ou à la fin
         * (la citation commence ou continue dans un verset voisin).
         */
        fun guillemetsApparies(texte: String): String {
            var ouverts = 0
            var fermantsSeuls = 0
            for (c in texte) {
                when (c) {
                    '«' -> ouverts++
                    '»' -> if (ouverts > 0) ouverts-- else fermantsSeuls++
                }
            }
            if (ouverts == 0 && fermantsSeuls == 0) return texte
            return "«\u00A0".repeat(fermantsSeuls) + texte + "\u00A0»".repeat(ouverts)
        }

        private val TRAIT_AU_BORD = Regex("""(^|(?<=[\s/]))\u0640(?=\p{L})|\u0640(?=$|[\s/])""")

        /**
         * Un petit mot collé (« ـهُ », « ـكُمْ / ـتُمْ ») montré seul : le trait d'allongement (tatweel) du bord devient
         * un liant invisible (ZWJ). La lettre garde sa forme attachée, sans long trait, et ses voyelles restent posées
         * sur elle (avec Amiri Quran, le trait les décalait). Les tatweels à l'intérieur d'un mot, ou qui portent une hamza
         * (ـَٔ), ne changent pas.
         */
        fun formeCollee(texte: String): String =
            if ('\u0640' in texte) texte.replace(TRAIT_AU_BORD, "\u200D") else texte
    }
}

private fun android.database.Cursor.getStringOrNull(i: Int): String? = if (isNull(i)) null else getString(i)
private fun android.database.Cursor.getIntOrNull(i: Int): Int? = if (isNull(i)) null else getInt(i)

package io.github.jibrilfr.fahimtu.audio

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipInputStream
import kotlin.coroutines.coroutineContext

/** Un pack de sons publié dans les Releases du dépôt audio (cahier des charges, §11 et §14). */
data class Pack(val id: String, val titre: String, val description: String, val version: Int, val url: String, val taille: Long, val sha256: String?)

/** Ce qui se passe pour un téléchargement : avancement de 0 à 1, ou erreur. */
data class EtatTelechargement(val avancement: Float = 0f, val enCours: Boolean = false, val erreur: String? = null)

/**
 * Téléchargements : les packs Alphabet et Mots (dépôt `JibrilFr/fahimtu-audio`), et la récitation complète
 * sourate par sourate, directement depuis EveryAyah. Tout reste sur le téléphone.
 */
class Telechargements(private val context: Context) {
    private val portee = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs = context.getSharedPreferences("packs", Context.MODE_PRIVATE)
    private val taches = HashMap<String, Job>()

    private val _catalogue = MutableStateFlow(CATALOGUE_PAR_DEFAUT)
    val catalogue: StateFlow<List<Pack>> = _catalogue.asStateFlow()

    private val _etats = MutableStateFlow<Map<String, EtatTelechargement>>(emptyMap())
    val etats: StateFlow<Map<String, EtatTelechargement>> = _etats.asStateFlow()

    /** Incrémenté à chaque changement sur le disque, pour rafraîchir l'affichage. */
    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    fun dossierPack(id: String) = File(context.filesDir, "packs/$id")
    fun versionInstallee(id: String): Int? = prefs.getInt(id, -1).takeIf { it > 0 && dossierPack(id).exists() }
    fun installe(id: String) = versionInstallee(id) != null

    /** Lit `packs.json` du dépôt audio pour connaître les dernières versions (sinon, on garde le catalogue intégré). */
    fun actualiserCatalogue() {
        portee.launch {
            runCatching {
                val texte = URL(INDEX).openConnection().apply { connectTimeout = 8000; readTimeout = 8000 }.getInputStream().use { it.readBytes().decodeToString() }
                val a = JSONObject(texte).getJSONArray("packs")
                val packs = (0 until a.length()).map { i ->
                    val o = a.getJSONObject(i)
                    val defaut = CATALOGUE_PAR_DEFAUT.firstOrNull { it.id == o.getString("id") }
                    Pack(
                        o.getString("id"), o.optString("titre", defaut?.titre ?: o.getString("id")),
                        o.optString("description", defaut?.description ?: ""), o.getInt("version"), o.getString("url"),
                        o.optLong("taille", 0), o.optString("sha256").takeIf { it.isNotBlank() },
                    )
                }
                // Les packs de l'index remplacent ceux du catalogue intégré ; les autres restent.
                _catalogue.value = CATALOGUE_PAR_DEFAUT.map { d -> packs.firstOrNull { it.id == d.id } ?: d } +
                    packs.filter { p -> CATALOGUE_PAR_DEFAUT.none { it.id == p.id } }
            }
        }
    }

    fun wifi(): Boolean = runCatching { wifiSansRisque() }.getOrDefault(true)

    private fun wifiSansRisque(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    private fun etat(id: String, e: EtatTelechargement?) {
        _etats.value = if (e == null) _etats.value - id else _etats.value + (id to e)
    }

    // ------------------------------------------------------------------ packs

    fun telechargerPack(pack: Pack) {
        if (taches[pack.id]?.isActive == true) return
        taches[pack.id] = portee.launch {
            etat(pack.id, EtatTelechargement(enCours = true))
            val zip = File(context.cacheDir, "${pack.id}.zip")
            try {
                telecharger(pack.url, zip) { p -> etat(pack.id, EtatTelechargement(p * 0.9f, true)) }
                pack.sha256?.let { attendu -> check(empreinte(zip) == attendu) { "fichier abîmé, réessaie" } }
                val dossier = dossierPack(pack.id)
                val temporaire = File(dossier.path + ".tmp")
                temporaire.deleteRecursively()
                temporaire.mkdirs()
                ZipInputStream(zip.inputStream().buffered()).use { z ->
                    while (true) {
                        coroutineContext.ensureActive()
                        val entree = z.nextEntry ?: break
                        if (entree.isDirectory) continue
                        // Les fichiers sont rangés à plat (nom seul) : on ignore les dossiers du zip.
                        val cible = File(temporaire, entree.name.substringAfterLast('/'))
                        if (!cible.canonicalPath.startsWith(temporaire.canonicalPath)) continue
                        cible.outputStream().use { z.copyTo(it) }
                    }
                }
                coroutineContext.ensureActive()
                dossier.deleteRecursively()
                temporaire.renameTo(dossier)
                prefs.edit().putInt(pack.id, pack.version).apply()
                etat(pack.id, null)
            } catch (e: kotlinx.coroutines.CancellationException) {
                etat(pack.id, null)
                throw e
            } catch (e: Exception) {
                etat(pack.id, EtatTelechargement(erreur = "Échec : ${e.message ?: "connexion interrompue"}"))
            } finally {
                zip.delete()
                _revision.value++
            }
        }
    }

    fun supprimerPack(id: String) {
        taches[id]?.cancel()
        dossierPack(id).deleteRecursively()
        prefs.edit().remove(id).apply()
        etat(id, null)
        _revision.value++
    }

    fun annuler(id: String) {
        taches[id]?.cancel()
        etat(id, null)
    }

    // ------------------------------------------------------------------ récitation, sourate par sourate

    fun cleRecitation(r: Recitateur, sourate: Int) = "rec:${r.name}:$sourate"

    fun dossierRecitation(r: Recitateur) = File(context.filesDir, "recitation/${r.dossier}")

    /** Une sourate est téléchargée quand tous ses versets sont là. */
    fun sourateTelechargee(r: Recitateur, sourate: Int, nbVersets: Int): Boolean =
        (1..nbVersets).all { r.fichier(context, sourate, it).let { f -> f.exists() && f.length() > 0 } }

    fun telechargerSourates(r: Recitateur, sourates: List<Pair<Int, Int>>) {
        val cle = "rec:${r.name}:tout"
        if (taches[cle]?.isActive == true) return
        taches[cle] = portee.launch {
            for ((s, n) in sourates) {
                coroutineContext.ensureActive()
                // Une sourate supprimée pendant « tout télécharger » est sautée.
                if (s in sautees) continue
                telechargerSourateMaintenant(r, s, n)
            }
            sautees.clear()
            etat(cle, null)
        }
    }

    fun telechargerSourate(r: Recitateur, sourate: Int, nbVersets: Int) {
        val cle = cleRecitation(r, sourate)
        if (taches[cle]?.isActive == true) return
        taches[cle] = portee.launch { telechargerSourateMaintenant(r, sourate, nbVersets) }
    }

    private suspend fun telechargerSourateMaintenant(r: Recitateur, sourate: Int, nbVersets: Int) {
        val cle = cleRecitation(r, sourate)
        etat(cle, EtatTelechargement(enCours = true))
        try {
            for (v in 1..nbVersets) {
                coroutineContext.ensureActive()
                if (sourate in sautees) { etat(cle, null); (1..nbVersets).forEach { r.fichier(context, sourate, it).delete() }; return }
                val f = r.fichier(context, sourate, v)
                if (!(f.exists() && f.length() > 0)) {
                    f.parentFile?.mkdirs()
                    val tmp = File(f.path + ".tmp")
                    telecharger(r.url(sourate, v), tmp) {}
                    tmp.renameTo(f)
                }
                etat(cle, EtatTelechargement(v / nbVersets.toFloat(), true))
            }
            etat(cle, null)
        } catch (e: kotlinx.coroutines.CancellationException) {
            etat(cle, null)
            throw e
        } catch (e: Exception) {
            etat(cle, EtatTelechargement(erreur = "Échec : ${e.message ?: "connexion interrompue"}"))
        } finally {
            _revision.value++
        }
    }

    private val sautees = java.util.Collections.synchronizedSet(HashSet<Int>())

    fun supprimerSourate(r: Recitateur, sourate: Int, nbVersets: Int) {
        taches[cleRecitation(r, sourate)]?.cancel()
        if (taches["rec:${r.name}:tout"]?.isActive == true) sautees += sourate
        etat(cleRecitation(r, sourate), null)
        (1..nbVersets).forEach { r.fichier(context, sourate, it).delete() }
        _revision.value++
    }

    fun supprimerRecitation(r: Recitateur) {
        taches.filterKeys { it.startsWith("rec:${r.name}:") }.values.forEach { it.cancel() }
        dossierRecitation(r).deleteRecursively()
        _etats.value = _etats.value.filterKeys { !it.startsWith("rec:${r.name}:") }
        _revision.value++
    }

    // ------------------------------------------------------------------ outils

    /** Espace occupé par un dossier, en octets. */
    fun taille(dossier: File): Long = dossier.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    fun espaceTotal(): Long = taille(File(context.filesDir, "packs")) + taille(File(context.filesDir, "recitation"))

    private suspend fun telecharger(url: String, cible: File, progres: (Float) -> Unit) = withContext(Dispatchers.IO) {
        var adresse = url
        var connexion: HttpURLConnection
        // GitHub redirige les Releases vers un autre domaine : on suit les redirections à la main (https → https).
        var sauts = 0
        while (true) {
            connexion = (URL(adresse).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000; readTimeout = 30000; instanceFollowRedirects = false
                setRequestProperty("User-Agent", "Fahimtu")
            }
            val code = connexion.responseCode
            if (code in 300..399 && sauts < 5) {
                adresse = connexion.getHeaderField("Location") ?: break
                connexion.disconnect(); sauts++
                continue
            }
            check(code == 200) { "erreur $code" }
            break
        }
        val total = connexion.contentLengthLong
        cible.parentFile?.mkdirs()
        connexion.inputStream.use { entree ->
            cible.outputStream().use { sortie ->
                val tampon = ByteArray(64 * 1024)
                var lu = 0L
                var dernier = 0L
                while (true) {
                    coroutineContext.ensureActive()
                    val n = entree.read(tampon)
                    if (n < 0) break
                    sortie.write(tampon, 0, n)
                    lu += n
                    if (total > 0 && lu - dernier > 256 * 1024) { dernier = lu; progres(lu / total.toFloat()) }
                }
            }
        }
        connexion.disconnect()
    }

    private fun empreinte(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { e -> val t = ByteArray(64 * 1024); while (true) { val n = e.read(t); if (n < 0) break; md.update(t, 0, n) } }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val DEPOT = "https://github.com/JibrilFr/fahimtu-audio"
        private const val INDEX = "https://raw.githubusercontent.com/JibrilFr/fahimtu-audio/main/packs.json"

        /** Catalogue intégré, si `packs.json` n'est pas joignable. */
        val CATALOGUE_PAR_DEFAUT = listOf(
            Pack("alphabet", "Alphabet", "Les 28 lettres, avec a, i, ou", 1, "$DEPOT/releases/download/alphabet-v1/pack-alphabet-v1.zip", 1_500_000, null),
            Pack("mots", "Mots", "Un extrait récité par mot (Alafasy)", 1, "$DEPOT/releases/download/mots-v1/pack-mots-v1.zip", 20_000_000, null),
        )

        fun formaterTaille(octets: Long): String = when {
            octets >= 1_000_000_000 -> "%.1f Go".format(octets / 1e9)
            octets >= 1_000_000 -> "%.0f Mo".format(octets / 1e6)
            else -> "%.0f Ko".format(octets / 1e3)
        }
    }
}

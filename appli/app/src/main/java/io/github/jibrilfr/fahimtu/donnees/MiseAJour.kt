package io.github.jibrilfr.fahimtu.donnees

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.net.toUri
import io.github.jibrilfr.fahimtu.BuildConfigLite
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.coroutines.cancellation.CancellationException

/**
 * Une version publiée sur GitHub, plus récente que celle installée.
 * [apk] : l'adresse du fichier `app-release.apk` (null s'il manque) ; [page] : la page de la version, en repli ;
 * [taille] : la taille annoncée de l'APK (0 si inconnue) ; [empreinte] : le champ `digest` de GitHub (« sha256:… »).
 */
data class NouvelleVersion(val version: String, val apk: String?, val page: String, val taille: Long = 0, val empreinte: String? = null)

/** La réponse d'une vérification. */
sealed interface ResultatVerification {
    data object AJour : ResultatVerification
    data class Nouvelle(val nouvelle: NouvelleVersion) : ResultatVerification
    /** Pas de réseau (le téléphone n'arrive pas à joindre GitHub). */
    data object SansConnexion : ResultatVerification
    /** GitHub a répondu, mais pas comme prévu (panne, limite de requêtes…). */
    data object Indisponible : ResultatVerification
}

/** Où en est le téléchargement de l'APK de [version]. */
sealed interface EtatTelechargement {
    val version: String?

    data object Aucun : EtatTelechargement { override val version: String? = null }
    data class EnCours(override val version: String, val avancement: Float) : EtatTelechargement
    /** Le fichier est là et vérifié : le bouton propose « Installer », sans retélécharger. */
    data class Pret(override val version: String) : EtatTelechargement
    data class Echec(override val version: String) : EtatTelechargement
}

/** Les numéros de version : « v0.3.0 », « 0.2.0-dev »… comparés morceau par morceau. */
object Versions {
    /** « v0.3.0 » → « 0.3.0 » ; « 0.2.0-dev » → « 0.2.0 ». */
    fun nettoyer(version: String): String = version.trim().removePrefix("v").removePrefix("V").substringBefore('-').substringBefore('+')

    /** Négatif si [a] est plus ancienne que [b], zéro si égales, positif si plus récente. 0.10.0 > 0.9.0. */
    fun comparer(a: String, b: String): Int {
        val ma = morceaux(a)
        val mb = morceaux(b)
        for (i in 0 until maxOf(ma.size, mb.size)) {
            val c = ma.getOrElse(i) { 0 }.compareTo(mb.getOrElse(i) { 0 })
            if (c != 0) return c
        }
        return 0
    }

    fun plusRecente(publiee: String, installee: String): Boolean = comparer(publiee, installee) > 0

    private fun morceaux(v: String): List<Long> =
        nettoyer(v).split('.').map { m -> m.takeWhile { it.isDigit() }.toLongOrNull() ?: 0L }
}

/** Vérification de l'APK téléchargé : sa taille et son empreinte SHA-256, quand GitHub les donne. */
object Integrite {
    /** « sha256:AB12… » → « ab12… » ; null pour un autre algorithme ou un champ vide (rien à comparer). */
    fun sha256Attendu(digest: String?): String? {
        val d = digest?.trim() ?: return null
        if (!d.startsWith("sha256:", ignoreCase = true)) return null
        return d.substringAfter(':').lowercase().takeIf { it.length == 64 && it.all { c -> c in '0'..'9' || c in 'a'..'f' } }
    }

    fun hexa(octets: ByteArray): String = octets.joinToString("") { "%02x".format(it) }

    /** Vrai si le fichier téléchargé correspond à ce qu'annonce GitHub (une valeur absente ne bloque pas). */
    fun conforme(tailleLue: Long, sha256Lu: String, tailleAnnoncee: Long, digest: String?): Boolean {
        if (tailleAnnoncee > 0 && tailleLue != tailleAnnoncee) return false
        val attendu = sha256Attendu(digest) ?: return true
        return sha256Lu.equals(attendu, ignoreCase = true)
    }
}

/**
 * Vérification des nouvelles versions publiées sur GitHub, téléchargement et installation (décisions du 17/12/2026).
 *
 * Au plus une fois par jour, au lancement, l'appli demande à GitHub la dernière version publiée : une seule requête,
 * sans compte, sans aucune donnée sur l'utilisateur. Le résultat est gardé : la carte de l'Accueil s'affiche
 * aussi aux lancements suivants, jusqu'à la mise à jour ou jusqu'à ce que l'utilisateur la ferme.
 * « Télécharger » récupère l'APK dans le cache de l'appli, vérifie sa taille et son empreinte, puis ouvre
 * l'installeur d'Android. Le fichier reste là tant que la version n'est pas installée : « Installer » le relance.
 * La version de test (« -dev ») ne cherche jamais les mises à jour de l'appli officielle, ni toute seule ni à la
 * demande, et ne télécharge rien : elle n'est jamais publiée et se met à jour à la main.
 */
class MisesAJour(private val context: Context, private val reglages: DepotReglages) {
    private val prefs: SharedPreferences = context.getSharedPreferences("mises_a_jour", Context.MODE_PRIVATE)
    private val portee = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** La version installée, telle qu'affichée (« 0.2.0 » ou « 0.2.0-dev »). */
    val versionInstallee: String by lazy { BuildConfigLite.version(context) }

    /** Vrai pour la version de test installée depuis l'ordinateur. */
    val versionDeTest: Boolean get() = versionInstallee.endsWith("-dev") || context.packageName.endsWith(".dev")

    /** Le dossier des APK téléchargés (dans le cache : pas copié dans les sauvegardes du téléphone). */
    private val dossier: File get() = File(context.cacheDir, DOSSIER)

    private val _disponible = MutableStateFlow(lireDisponible())

    /** La nouvelle version à proposer sur l'Accueil, ou null (à jour, fermée par « Plus tard », version de test…). */
    val disponible: StateFlow<NouvelleVersion?> = _disponible.asStateFlow()

    private val _telechargement = MutableStateFlow<EtatTelechargement>(EtatTelechargement.Aucun)

    /** Le téléchargement de la dernière version publiée. */
    val telechargement: StateFlow<EtatTelechargement> = _telechargement.asStateFlow()

    private var tache: Job? = null

    init {
        // Un APK déjà téléchargé (et vérifié) lors d'un lancement précédent : « Installer » tout de suite.
        lirePubliee()?.let { n -> if (fichier(n.version).exists()) _telechargement.value = EtatTelechargement.Pret(n.version) }
    }

    /** Au lancement : range les vieux APK, puis vérifie en arrière-plan si c'est permis et si la dernière vérification date de plus d'un jour. */
    fun verifierSiBesoin() {
        portee.launch { ranger() }
        if (versionDeTest || !reglages.valeur.verifierMisesAJour) return
        val derniere = prefs.getLong(CLE_DERNIERE, 0L)
        val maintenant = System.currentTimeMillis()
        if (maintenant - derniere in 0 until UN_JOUR) return
        portee.launch {
            delay(3_000) // laisse l'appli s'ouvrir d'abord
            verifier()
        }
    }

    /** Demande à GitHub la dernière version. Ne lève jamais d'erreur : une panne donne [ResultatVerification.SansConnexion] ou [ResultatVerification.Indisponible]. */
    suspend fun verifier(): ResultatVerification = withContext(Dispatchers.IO) {
        // La version de test ne demande rien à GitHub.
        if (versionDeTest) return@withContext ResultatVerification.Indisponible
        val resultat = try {
            val json = lireJson(ADRESSE)
            if (json == null) ResultatVerification.Indisponible else lireRelease(json)
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            ResultatVerification.SansConnexion
        } catch (_: Exception) {
            ResultatVerification.Indisponible
        }
        when (resultat) {
            is ResultatVerification.Nouvelle -> {
                val n = resultat.nouvelle
                prefs.edit {
                    putLong(CLE_DERNIERE, System.currentTimeMillis())
                    putString(CLE_VERSION, n.version)
                    putString(CLE_APK, n.apk)
                    putString(CLE_PAGE, n.page)
                    putLong(CLE_TAILLE, n.taille)
                    putString(CLE_EMPREINTE, n.empreinte)
                }
                // Une version encore plus récente remplace un APK téléchargé avant.
                val etat = _telechargement.value
                if (etat.version != null && etat.version != n.version && etat !is EtatTelechargement.EnCours) {
                    _telechargement.value = EtatTelechargement.Aucun
                }
                if (_telechargement.value == EtatTelechargement.Aucun && fichier(n.version).exists()) {
                    _telechargement.value = EtatTelechargement.Pret(n.version)
                }
            }
            ResultatVerification.AJour -> prefs.edit {
                putLong(CLE_DERNIERE, System.currentTimeMillis())
                listOf(CLE_VERSION, CLE_APK, CLE_PAGE, CLE_TAILLE, CLE_EMPREINTE).forEach { remove(it) }
            }
            // Pas de réponse : on réessaiera au prochain lancement.
            else -> {}
        }
        _disponible.value = lireDisponible()
        ranger()
        resultat
    }

    /** « Plus tard » : la carte disparaît jusqu'à la version suivante. */
    fun ignorer(version: String) {
        prefs.edit { putString(CLE_IGNOREE, version) }
        _disponible.value = lireDisponible()
    }

    /**
     * Télécharge l'APK de [n] (sans rien faire s'il est déjà là ou en cours). Le téléchargement continue même si
     * l'écran change : le travail appartient à l'appli, pas à l'écran.
     */
    fun telecharger(n: NouvelleVersion): Job {
        // La version de test ne télécharge jamais l'appli officielle.
        if (versionDeTest) return Job().apply { complete() }
        val etat = _telechargement.value
        tache?.let { if (it.isActive && etat is EtatTelechargement.EnCours && etat.version == n.version) return it }
        tache?.cancel()
        return portee.launch {
            if (fichier(n.version).exists()) { _telechargement.value = EtatTelechargement.Pret(n.version); return@launch }
            _telechargement.value = EtatTelechargement.EnCours(n.version, 0f)
            val ok = try {
                n.apk != null && telechargerApk(n)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
            _telechargement.value = if (ok) EtatTelechargement.Pret(n.version) else EtatTelechargement.Echec(n.version)
        }.also { tache = it }
    }

    /** Android permet-il à Fahimtu d'installer des applis ? Sinon, il faut ouvrir [ouvrirAutorisation]. */
    fun peutInstaller(): Boolean = context.packageManager.canRequestPackageInstalls()

    /** Ouvre l'écran d'Android « Installer des applis inconnues » pour Fahimtu. */
    fun ouvrirAutorisation(depuis: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri())
        demarrer(depuis, intent)
    }

    /** Ouvre l'installeur d'Android avec l'APK déjà téléchargé de [version]. Faux si le fichier n'est plus là. */
    fun installer(depuis: Context, version: String): Boolean {
        val f = fichier(version)
        if (!f.exists()) {
            _telechargement.value = EtatTelechargement.Aucun
            return false
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.mise-a-jour", f)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return demarrer(depuis, intent)
    }

    private fun demarrer(depuis: Context, intent: Intent): Boolean = try {
        if (depuis !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        depuis.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }

    private fun fichier(version: String) = File(dossier, "fahimtu-$version.apk")

    /**
     * Supprime les APK inutiles : celui d'une version déjà installée (ou plus ancienne), ceux d'une version
     * dépassée par une plus récente, et les morceaux d'un téléchargement interrompu.
     */
    private fun ranger() {
        val garde = lirePubliee()?.version?.takeIf { Versions.plusRecente(it, versionInstallee) }?.let { fichier(it).name }
        val enCours = (_telechargement.value as? EtatTelechargement.EnCours)?.version
        dossier.listFiles()?.forEach { f ->
            val enTelechargement = enCours != null && f.name.startsWith("fahimtu-$enCours.apk")
            if (f.name != garde && !enTelechargement) f.delete()
        }
        val etat = _telechargement.value
        if (etat is EtatTelechargement.Pret && !fichier(etat.version).exists()) _telechargement.value = EtatTelechargement.Aucun
    }

    /** Télécharge dans un fichier temporaire, vérifie la taille et l'empreinte, puis le renomme. */
    private fun telechargerApk(n: NouvelleVersion): Boolean {
        dossier.mkdirs()
        val temporaire = File(dossier, fichier(n.version).name + ".part")
        val connexion = ouvrir(n.apk ?: return false, 15_000, 30_000)
        try {
            if (connexion.responseCode != HttpURLConnection.HTTP_OK) return false
            val total = n.taille.takeIf { it > 0 } ?: connexion.contentLengthLong
            val sha = MessageDigest.getInstance("SHA-256")
            var lus = 0L
            var dernier = -1
            connexion.inputStream.use { entree ->
                temporaire.outputStream().use { sortie ->
                    val tampon = ByteArray(64 * 1024)
                    while (true) {
                        val k = entree.read(tampon)
                        if (k < 0) break
                        sortie.write(tampon, 0, k)
                        sha.update(tampon, 0, k)
                        lus += k
                        if (total > 0) {
                            val pct = (lus * 100 / total).toInt().coerceIn(0, 100)
                            if (pct != dernier) {
                                dernier = pct
                                _telechargement.value = EtatTelechargement.EnCours(n.version, pct / 100f)
                            }
                        }
                    }
                }
            }
            if (!Integrite.conforme(lus, Integrite.hexa(sha.digest()), n.taille, n.empreinte)) {
                temporaire.delete()
                return false
            }
            return temporaire.renameTo(fichier(n.version))
        } finally {
            connexion.disconnect()
            if (temporaire.exists()) temporaire.delete()
        }
    }

    private fun lireDisponible(): NouvelleVersion? {
        if (versionDeTest) return null
        val n = lirePubliee() ?: return null
        // Déjà installée (l'utilisateur a fait la mise à jour) ou fermée par « Plus tard ».
        if (!Versions.plusRecente(n.version, versionInstallee)) return null
        val ignoree = prefs.getString(CLE_IGNOREE, null)
        if (ignoree != null && !Versions.plusRecente(n.version, ignoree)) return null
        return n
    }

    /** La dernière version publiée vue sur GitHub (gardée d'un lancement à l'autre). */
    private fun lirePubliee(): NouvelleVersion? {
        val version = prefs.getString(CLE_VERSION, null) ?: return null
        val page = prefs.getString(CLE_PAGE, null) ?: PAGE_VERSIONS
        return NouvelleVersion(version, prefs.getString(CLE_APK, null), page, prefs.getLong(CLE_TAILLE, 0L), prefs.getString(CLE_EMPREINTE, null))
    }

    private fun ouvrir(adresse: String, connexionMs: Int, lectureMs: Int): HttpURLConnection =
        (URL(adresse).openConnection() as HttpURLConnection).apply {
            connectTimeout = connexionMs
            readTimeout = lectureMs
            useCaches = false
            // GitHub exige un User-Agent : on n'y met que le nom de l'appli, rien d'autre n'est envoyé.
            setRequestProperty("User-Agent", "Fahimtu")
        }

    /** Le JSON de la dernière version publiée, ou null si GitHub répond autre chose que 200. */
    private fun lireJson(adresse: String): JSONObject? {
        val connexion = ouvrir(adresse, 8_000, 8_000)
        try {
            connexion.setRequestProperty("Accept", "application/vnd.github+json")
            if (connexion.responseCode != HttpURLConnection.HTTP_OK) return null
            return JSONObject(connexion.inputStream.use { it.readBytes().decodeToString() })
        } finally {
            connexion.disconnect()
        }
    }

    private fun lireRelease(json: JSONObject): ResultatVerification {
        val tag = json.optString("tag_name").takeIf { it.isNotBlank() } ?: return ResultatVerification.Indisponible
        val version = Versions.nettoyer(tag)
        if (!Versions.plusRecente(version, versionInstallee)) return ResultatVerification.AJour
        val assets = json.optJSONArray("assets")
        val apk = (0 until (assets?.length() ?: 0)).asSequence()
            .mapNotNull { assets?.optJSONObject(it) }
            .firstOrNull { it.optString("name") == NOM_APK }
        val page = json.optString("html_url").takeIf { it.startsWith("https://") } ?: PAGE_VERSIONS
        return ResultatVerification.Nouvelle(
            NouvelleVersion(
                version = version,
                apk = apk?.optString("browser_download_url")?.takeIf { it.startsWith("https://") },
                page = page,
                taille = apk?.optLong("size", 0L) ?: 0L,
                empreinte = apk?.optString("digest")?.takeIf { it.isNotBlank() && it != "null" },
            )
        )
    }

    private companion object {
        const val ADRESSE = "https://api.github.com/repos/JibrilFr/fahimtu/releases/latest"
        const val PAGE_VERSIONS = "https://github.com/JibrilFr/fahimtu/releases"
        const val NOM_APK = "app-release.apk"
        const val DOSSIER = "mise-a-jour"
        const val UN_JOUR = 24L * 60 * 60 * 1000
        const val CLE_DERNIERE = "derniere_verification"
        const val CLE_VERSION = "version_publiee"
        const val CLE_APK = "apk_version_publiee"
        const val CLE_PAGE = "page_version_publiee"
        const val CLE_TAILLE = "taille_apk"
        const val CLE_EMPREINTE = "empreinte_apk"
        const val CLE_IGNOREE = "version_ignoree"
    }
}

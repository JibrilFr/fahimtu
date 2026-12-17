package io.github.jibrilfr.fahimtu.audio

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.StatFs
import io.github.jibrilfr.fahimtu.appli
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.ZipException
import java.util.zip.ZipInputStream

/** Un pack de sons publié dans les Releases du dépôt audio (cahier des charges, §11 et §14). */
data class Pack(val id: String, val titre: String, val description: String, val version: Int, val url: String, val taille: Long, val sha256: String?)

/**
 * Ce qui se passe pour un téléchargement.
 * - [avancement] de 0 à 1 ; [enCours] tant qu'il n'est ni fini, ni arrêté, ni en erreur ;
 * - [erreur] : une phrase courte, en français simple, à afficher sous le nom ;
 * - [attenteWifi] : en pause, il attend un réseau permis (le Wi-Fi avec « Wi-Fi uniquement ») et reprendra tout seul ;
 * - [sansConnexion] : pendant cette pause, il n'y a aucun réseau (mode avion…) : on dit « Pas de connexion »,
 *   et les données mobiles ne sont pas proposées ;
 * - [fait] / [total] : pour « Toute la récitation », le nombre de sourates sur le téléphone.
 */
data class EtatTelechargement(
    val avancement: Float = 0f,
    val enCours: Boolean = false,
    val erreur: String? = null,
    val attenteWifi: Boolean = false,
    val fait: Int = 0,
    val total: Int = 0,
    val sansConnexion: Boolean = false,
)

/**
 * Ce que le dossier d'un récitateur contient (numéro de sourate → octets) : les sourates complètes, et celles
 * commencées puis arrêtées, dont les versets déjà reçus sont gardés pour reprendre.
 */
class RecitationSurLeTelephone(val completes: Map<Int, Long>, val commencees: Map<Int, Long>)

/** Le Wi-Fi a coupé (ou n'est pas là) alors que « Wi-Fi uniquement » est actif : on attend, puis on reprend. */
private class PasDeWifi : Exception()

/** Le fichier reçu est plus court que prévu, ou son empreinte ne correspond pas : il n'est jamais gardé. */
private class FichierAbime : Exception()

/** Le serveur a répondu autre chose que « 200 OK ». */
private class ErreurServeur(val code: Int) : Exception()

/**
 * Téléchargements : les packs Alphabet (avec celui des noms des lettres) et Mots (dépôt `JibrilFr/fahimtu-audio`),
 * et la récitation complète sourate par sourate, directement depuis EveryAyah. Tout reste sur le téléphone.
 *
 * Règles (audit du 16/12/2026) :
 * - chaque fichier arrive d'abord dans un fichier temporaire (`.part`), sa taille est vérifiée (et son empreinte
 *   quand on la connaît), puis il est renommé : un fichier coupé en route n'est jamais compté comme bon ;
 * - « Wi-Fi uniquement » : le réseau est vérifié avant chaque fichier et pendant le téléchargement ; sans réseau
 *   non facturé à l'usage, le téléchargement se met en pause et reprend tout seul au retour du Wi-Fi ;
 * - « Arrêter » arrête seulement : ce qui est déjà téléchargé reste ;
 * - un service de premier plan ([ServiceTelechargement]) garde les téléchargements en vie si on quitte l'appli.
 */
class Telechargements(private val context: Context) {
    private val portee = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs = context.getSharedPreferences("packs", Context.MODE_PRIVATE)
    private val taches = ConcurrentHashMap<String, Job>()

    /** Les téléchargements autorisés en données mobiles pour cette fois (« Télécharger quand même »). */
    private val mobileAutorise: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** Les sourates supprimées pendant « Toute la récitation » : sautées jusqu'à la fin de ce téléchargement-là. */
    private val retirees = ConcurrentHashMap<String, MutableSet<Int>>()

    /** Incrémenté pour réveiller tout de suite les téléchargements en attente du Wi-Fi. */
    private val relance = MutableStateFlow(0)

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

    // ------------------------------------------------------------------ réseau

    /** Vrai sur un réseau non facturé à l'usage (Wi-Fi de la maison, Ethernet). Un partage de connexion ne compte pas. */
    fun wifi(): Boolean = runCatching { reseauNonFacture() }.getOrDefault(true)

    private fun reseauNonFacture(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    /** Vrai s'il y a un réseau, quel qu'il soit. Faux en mode avion ou sans aucune connexion. */
    fun connecte(): Boolean = runCatching {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return@runCatching true
        cm.activeNetwork?.let { cm.getNetworkCapabilities(it) } != null
    }.getOrDefault(true)

    /**
     * Ce téléchargement a-t-il le droit d'utiliser le réseau actuel ? Sans aucun réseau, non : il se met en pause
     * (« Pas de connexion ») et reprend tout seul, au lieu de s'arrêter sur une erreur.
     */
    private fun reseauPermis(cleReseau: String): Boolean =
        connecte() && (!context.appli.reglages.valeur.wifiSeulement || cleReseau in mobileAutorise || wifi())

    /** « Télécharger quand même » : ce téléchargement peut passer par les données mobiles, cette fois seulement. */
    fun autoriserMobile(cle: String) {
        mobileAutorise += cle
        // Les noms des lettres arrivent avec l'Alphabet : ils suivent le même choix.
        if (cle == ALPHABET) mobileAutorise += NOMS
        relance.update { it + 1 }
    }

    /** Réveille les téléchargements en pause (après un changement de réglage, par exemple). */
    fun reveiller() = relance.update { it + 1 }

    /**
     * Attend un réseau permis. [enPause] est rappelé à chaque vérification, avec « aucun réseau » ou non :
     * l'écran passe de « Pas de connexion » à « En attente du Wi-Fi » quand on quitte le mode avion.
     */
    private suspend fun attendreReseau(cleReseau: String, enPause: (sansConnexion: Boolean) -> Unit) {
        while (!reseauPermis(cleReseau)) {
            enPause(!connecte())
            val avant = relance.value
            withTimeoutOrNull(3000) { relance.first { it != avant } }
        }
    }

    /**
     * Fait [bloc] (un fichier) en respectant « Wi-Fi uniquement » : sans réseau permis, appelle [enPause] et attend
     * son retour. Si le réseau coupe pendant le fichier, on attend, puis on recommence ce fichier.
     */
    private suspend fun avecReprise(cleReseau: String, enPause: (sansConnexion: Boolean) -> Unit, bloc: suspend () -> Unit) {
        while (true) {
            if (!reseauPermis(cleReseau)) attendreReseau(cleReseau, enPause)
            try {
                bloc()
                return
            } catch (_: PasDeWifi) {
                // On attend le Wi-Fi au prochain tour.
            } catch (e: IOException) {
                // Une coupure de réseau sans Wi-Fi derrière : c'est une pause, pas une erreur.
                if (e is ZipException || reseauPermis(cleReseau)) throw e
            }
        }
    }

    // ------------------------------------------------------------------ états et tâches

    private fun etat(id: String, e: EtatTelechargement?) {
        _etats.update { if (e == null) it - id else it + (id to e) }
    }

    private fun disqueChange() = _revision.update { it + 1 }

    /** Lance [bloc] sous la clé [cle], sauf si un téléchargement du même nom tourne déjà. */
    private fun lancer(cle: String, bloc: suspend CoroutineScope.() -> Unit) {
        synchronized(taches) {
            if (taches[cle]?.isActive == true) return
            // L'état « en cours » est posé tout de suite : le service et l'écran le voient avant le premier octet.
            etat(cle, EtatTelechargement(enCours = true))
            val job = portee.launch(start = CoroutineStart.LAZY, block = bloc)
            taches[cle] = job
            job.invokeOnCompletion {
                taches.remove(cle, job)
                mobileAutorise -= cle
            }
            job.start()
        }
        ServiceTelechargement.demarrer(context)
    }

    /** Arrête un téléchargement (pack ou sourate). Ce qui est déjà sur le téléphone reste. */
    fun annuler(cle: String) {
        taches[cle]?.cancel()
        etat(cle, null)
    }

    /** Arrête tout (bouton « Arrêter » de la notification). Rien n'est effacé. */
    fun toutArreter() {
        taches.values.forEach { it.cancel() }
        _etats.update { e -> e.filterValues { !it.enCours } }
    }

    /** Message d'erreur court, en français simple, jamais technique. */
    private fun messageErreur(e: Throwable): String {
        val detail = e.message.orEmpty()
        return when {
            e is FichierAbime || e is ZipException -> "Fichier abîmé pendant le téléchargement. Réessaie."
            detail.contains("ENOSPC") || detail.contains("No space", ignoreCase = true) -> "Plus assez de place sur ton téléphone."
            e is ErreurServeur -> "Le serveur ne répond pas. Réessaie plus tard."
            e is IOException -> "Pas de connexion. Réessaie plus tard."
            else -> "Le téléchargement n’a pas marché. Réessaie."
        }
    }

    // ------------------------------------------------------------------ packs

    /** Le pack des noms, s'il manque ou s'il a une mise à jour : il se télécharge avec le pack Alphabet. */
    fun nomsAPrendre(): Pack? = catalogue.value.firstOrNull { it.id == NOMS }
        ?.takeIf { p -> versionInstallee(NOMS)?.let { it < p.version } ?: true }

    fun telechargerPack(pack: Pack) {
        // Le pack Alphabet entraîne le petit pack des noms des lettres (licence à part, d'où deux packs).
        if (pack.id == ALPHABET) nomsAPrendre()?.let { telechargerPack(it) }
        lancer(pack.id) {
            val zip = File(context.cacheDir, "${pack.id}.zip")
            try {
                avecReprise(pack.id, enPause = { sans -> etat(pack.id, EtatTelechargement(enCours = true, attenteWifi = true, sansConnexion = sans)) }) {
                    etat(pack.id, EtatTelechargement(enCours = true))
                    telechargerFichier(pack.url, zip, pack.id) { p -> etat(pack.id, EtatTelechargement(p * 0.9f, true)) }
                }
                pack.sha256?.let { attendu -> if (empreinte(zip) != attendu) throw FichierAbime() }
                val dossier = dossierPack(pack.id)
                val temporaire = File(dossier.path + ".tmp")
                temporaire.deleteRecursively()
                temporaire.mkdirs()
                ZipInputStream(zip.inputStream().buffered()).use { z ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val entree = z.nextEntry ?: break
                        if (entree.isDirectory) continue
                        // Les fichiers sont rangés à plat (nom seul) : on ignore les dossiers du zip.
                        val cible = File(temporaire, entree.name.substringAfterLast('/'))
                        if (!cible.canonicalPath.startsWith(temporaire.canonicalPath)) continue
                        cible.outputStream().use { z.copyTo(it) }
                    }
                }
                currentCoroutineContext().ensureActive()
                dossier.deleteRecursively()
                if (!temporaire.renameTo(dossier)) throw IOException("renommage impossible")
                prefs.edit().putInt(pack.id, pack.version).apply()
                etat(pack.id, null)
            } catch (e: CancellationException) {
                File(dossierPack(pack.id).path + ".tmp").deleteRecursively()
                etat(pack.id, null)
                throw e
            } catch (e: Exception) {
                File(dossierPack(pack.id).path + ".tmp").deleteRecursively()
                etat(pack.id, EtatTelechargement(erreur = messageErreur(e)))
            } finally {
                zip.delete()
                disqueChange()
            }
        }
    }

    fun supprimerPack(id: String) {
        taches[id]?.cancel()
        dossierPack(id).deleteRecursively()
        prefs.edit().remove(id).apply()
        etat(id, null)
        disqueChange()
    }

    // ------------------------------------------------------------------ récitation, sourate par sourate

    fun cleRecitation(r: Recitateur, sourate: Int) = "rec:${r.name}:$sourate"

    fun cleTout(r: Recitateur) = "rec:${r.name}:tout"

    fun dossierRecitation(r: Recitateur) = File(context.filesDir, "recitation/${r.dossier}")

    /** Une sourate est téléchargée quand tous ses versets sont là (un fichier n'apparaît qu'une fois vérifié). */
    fun sourateTelechargee(r: Recitateur, sourate: Int, nbVersets: Int): Boolean =
        (1..nbVersets).all { r.fichier(context, sourate, it).let { f -> f.exists() && f.length() > 0 } }

    /**
     * Les sourates complètes sur le téléphone et la place qu'elle prennent (numéro → octets).
     * Une seule lecture du dossier : bien plus rapide que de tester 6 236 fichiers un par un. À appeler hors du fil principal.
     */
    fun souratesSurLeTelephone(r: Recitateur, sourates: List<Pair<Int, Int>>): Map<Int, Long> =
        recitationSurLeTelephone(r, sourates).completes

    /**
     * Les sourates complètes et les sourates commencées (versets déjà reçus, et morceau d'un verset laissé par
     * un arrêt brutal de l'appli). Une seule lecture du dossier. À appeler hors du fil principal.
     */
    fun recitationSurLeTelephone(r: Recitateur, sourates: List<Pair<Int, Int>>): RecitationSurLeTelephone {
        val fichiers = dossierRecitation(r).listFiles()?.filter { it.isFile }?.associate { it.name to it.length() }
            ?: return RecitationSurLeTelephone(emptyMap(), emptyMap())
        return bilanRecitation(fichiers, sourates)
    }

    /** Télécharge une seule sourate. */
    fun telechargerSourate(r: Recitateur, sourate: Int, nbVersets: Int) {
        val cle = cleRecitation(r, sourate)
        lancer(cle) { telechargerSourateMaintenant(r, sourate, nbVersets, cleReseau = cle) }
    }

    /**
     * « Toute la récitation » : les [sourates] (numéro, nombre de versets) l'une après l'autre ; celles déjà là sont
     * sautées. L'avancement global (N / 114, pourcentage des versets) est dans l'état de [cleTout].
     * À la première erreur, on s'arrête : « Réessayer » reprend là où on en était.
     */
    fun telechargerRecitation(r: Recitateur, sourates: List<Pair<Int, Int>>) {
        val cleTout = cleTout(r)
        lancer(cleTout) {
            val sautees: MutableSet<Int> = ConcurrentHashMap.newKeySet()
            retirees[cleTout] = sautees
            val totalVersets = sourates.sumOf { it.second }.coerceAtLeast(1)
            val presents = souratesSurLeTelephone(r, sourates)
            val faites = AtomicInteger(presents.size)
            // Les versets déjà là (y compris ceux d'une sourate commencée) comptent dans le pourcentage.
            val versets = AtomicInteger(sourates.sumOf { (s, n) -> (1..n).count { v -> r.fichier(context, s, v).let { it.exists() && it.length() > 0 } } })
            var pause = false
            var sansConnexion = false
            fun maj() = etat(
                cleTout,
                EtatTelechargement(
                    versets.get() / totalVersets.toFloat(), true, attenteWifi = pause, fait = faites.get(), total = sourates.size,
                    sansConnexion = pause && sansConnexion,
                ),
            )
            maj()
            var erreur: String? = null
            try {
                for ((s, n) in sourates) {
                    currentCoroutineContext().ensureActive()
                    if (s in presents || s in sautees) continue
                    val cle = cleRecitation(r, s)
                    // La sourate est déjà en route, lancée seule : on attend qu'elle finisse.
                    taches[cle]?.takeIf { it.isActive }?.join()
                    if (!sourateTelechargee(r, s, n)) {
                        val ok = coroutineScope {
                            var resultat = false
                            val enfant = launch {
                                resultat = telechargerSourateMaintenant(
                                    r, s, n, cleReseau = cleTout,
                                    enPause = { sans -> pause = true; sansConnexion = sans; maj() },
                                    surVerset = { versets.incrementAndGet(); pause = false; maj() },
                                )
                            }
                            taches[cle] = enfant
                            enfant.invokeOnCompletion { taches.remove(cle, enfant) }
                            enfant.join()
                            // Arrêtée ou supprimée à la main (la croix de sa ligne) : ce n'est pas une erreur, on passe à la suivante.
                            resultat || enfant.isCancelled
                        }
                        if (!ok) {
                            erreur = etats.value[cle]?.erreur ?: "Le téléchargement n’a pas marché. Réessaie."
                            break
                        }
                    }
                    if (sourateTelechargee(r, s, n)) faites.incrementAndGet()
                    maj()
                }
                etat(cleTout, erreur?.let { EtatTelechargement(erreur = it, fait = faites.get(), total = sourates.size) })
            } catch (e: CancellationException) {
                etat(cleTout, null)
                throw e
            } finally {
                retirees.remove(cleTout)
                mobileAutorise.removeAll { it.startsWith("rec:${r.name}:") }
                disqueChange()
            }
        }
    }

    /** Télécharge les versets manquants d'une sourate. Renvoie vrai si elle est complète. */
    private suspend fun telechargerSourateMaintenant(
        r: Recitateur,
        sourate: Int,
        nbVersets: Int,
        cleReseau: String,
        enPause: (sansConnexion: Boolean) -> Unit = {},
        surVerset: () -> Unit = {},
    ): Boolean {
        val cle = cleRecitation(r, sourate)
        etat(cle, EtatTelechargement(enCours = true))
        try {
            for (v in 1..nbVersets) {
                currentCoroutineContext().ensureActive()
                val f = r.fichier(context, sourate, v)
                if (!(f.exists() && f.length() > 0)) {
                    val avant = (v - 1) / nbVersets.toFloat()
                    avecReprise(cleReseau, enPause = { sans ->
                        etat(cle, EtatTelechargement(avant, true, attenteWifi = true, sansConnexion = sans)); enPause(sans)
                    }) {
                        etat(cle, EtatTelechargement(avant, true))
                        telechargerFichier(r.url(sourate, v), f, cleReseau) {}
                    }
                    surVerset()
                }
                etat(cle, EtatTelechargement(v / nbVersets.toFloat(), true))
            }
            etat(cle, null)
            return true
        } catch (e: CancellationException) {
            etat(cle, null)
            throw e
        } catch (e: Exception) {
            etat(cle, EtatTelechargement(erreur = messageErreur(e)))
            return false
        } finally {
            disqueChange()
        }
    }

    /**
     * Supprime une sourate, entière ou seulement commencée (et l'arrête si elle est en route).
     * Pendant « Toute la récitation », elle est sautée.
     */
    fun supprimerSourate(r: Recitateur, sourate: Int, nbVersets: Int) {
        taches[cleRecitation(r, sourate)]?.cancel()
        retirees[cleTout(r)]?.add(sourate)
        etat(cleRecitation(r, sourate), null)
        (1..nbVersets).forEach {
            val f = r.fichier(context, sourate, it)
            f.delete()
            File(f.path + ".part").delete()
        }
        disqueChange()
    }

    /** Arrête tous les téléchargements de ce récitateur. Les sourates déjà téléchargées restent. */
    fun arreterRecitation(r: Recitateur) {
        taches.filterKeys { it.startsWith("rec:${r.name}:") }.values.forEach { it.cancel() }
        _etats.update { e -> e.filterKeys { !it.startsWith("rec:${r.name}:") } }
    }

    /** Supprime toute la récitation de ce récitateur (après confirmation : voir l'écran Sons hors ligne). */
    fun supprimerRecitation(r: Recitateur) {
        arreterRecitation(r)
        dossierRecitation(r).deleteRecursively()
        disqueChange()
    }

    // ------------------------------------------------------------------ tailles et place

    /** Espace occupé par un dossier, en octets. */
    fun taille(dossier: File): Long = dossier.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    fun espaceTotal(): Long = taille(File(context.filesDir, "packs")) + taille(File(context.filesDir, "recitation"))

    /** Place libre sur le téléphone, là où les sons sont rangés. */
    fun placeLibre(): Long = runCatching { StatFs(context.filesDir.path).availableBytes }.getOrDefault(Long.MAX_VALUE)

    /** Ce qui manque pour ranger [octets] (avec une marge de sécurité), ou 0 s'il y a la place. */
    fun placeManquante(octets: Long): Long = (octets + MARGE - placeLibre()).coerceAtLeast(0)

    /** Place à prévoir pour un pack : le zip, puis ses fichiers décompressés. */
    fun placePack(p: Pack): Long = p.taille * 2

    // ------------------------------------------------------------------ outils

    /** Télécharge dans `cible.part`, vérifie la taille, puis renomme : `cible` n'existe que si le fichier est entier. */
    private suspend fun telechargerFichier(url: String, cible: File, cleReseau: String, progres: (Float) -> Unit) {
        val partiel = File(cible.path + ".part")
        try {
            telecharger(url, partiel, cleReseau, progres)
            cible.delete()
            if (!partiel.renameTo(cible)) throw IOException("renommage impossible")
        } finally {
            partiel.delete()
        }
    }

    private suspend fun telecharger(url: String, cible: File, cleReseau: String, progres: (Float) -> Unit) = withContext(Dispatchers.IO) {
        if (!reseauPermis(cleReseau)) throw PasDeWifi()
        var adresse = url
        var connexion: HttpURLConnection
        // GitHub redirige les Releases vers un autre domaine : on suit les redirections à la main (https → https).
        var sauts = 0
        while (true) {
            connexion = (URL(adresse).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000; readTimeout = 20000; instanceFollowRedirects = false
                setRequestProperty("User-Agent", "Fahimtu")
            }
            val code = connexion.responseCode
            if (code in 300..399 && sauts < 5) {
                val suite = connexion.getHeaderField("Location")
                connexion.disconnect()
                adresse = suite ?: throw ErreurServeur(code)
                sauts++
                continue
            }
            if (code != 200) {
                connexion.disconnect()
                throw ErreurServeur(code)
            }
            break
        }
        try {
            val total = connexion.contentLengthLong
            cible.parentFile?.mkdirs()
            var lu = 0L
            connexion.inputStream.use { entree ->
                cible.outputStream().use { sortie ->
                    val tampon = ByteArray(64 * 1024)
                    var dernier = 0L
                    var dernierControle = 0L
                    while (true) {
                        ensureActive()
                        val n = entree.read(tampon)
                        if (n < 0) break
                        sortie.write(tampon, 0, n)
                        lu += n
                        // Le Wi-Fi a coupé et le téléphone est passé en données mobiles : on s'arrête là.
                        if (lu - dernierControle >= 1_000_000) {
                            dernierControle = lu
                            if (!reseauPermis(cleReseau)) throw PasDeWifi()
                        }
                        if (total > 0 && lu - dernier > 256 * 1024) { dernier = lu; progres(lu / total.toFloat()) }
                    }
                }
            }
            // Connexion fermée trop tôt : le fichier est incomplet.
            if (lu == 0L || (total > 0 && lu != total)) throw FichierAbime()
        } finally {
            connexion.disconnect()
        }
    }

    private fun empreinte(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { e -> val t = ByteArray(64 * 1024); while (true) { val n = e.read(t); if (n < 0) break; md.update(t, 0, n) } }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val DEPOT = "https://github.com/JibrilFr/fahimtu-audio"

        /** Les packs de l'onglet Alphabet : les syllabes (a, i, ou) et les noms des lettres. */
        const val ALPHABET = "alphabet"
        const val NOMS = "noms"
        private const val INDEX = "https://raw.githubusercontent.com/JibrilFr/fahimtu-audio/main/packs.json"

        /** Marge gardée libre sur le téléphone après un téléchargement. */
        private const val MARGE = 100_000_000L

        /** Catalogue intégré, si `packs.json` n'est pas joignable (tailles et empreintes de `packs.json`, version 1). */
        val CATALOGUE_PAR_DEFAUT = listOf(
            Pack("alphabet", "Alphabet", "Les 28 lettres, avec a, i, ou", 1, "$DEPOT/releases/download/alphabet-v1/pack-alphabet-v1.zip", 494_145,
                "dfbd0ad7ab738565bfd3c3d40a13ba325e97b4f21ce84e8eb0accbad136d1826"),
            // Voix d'Ibraheem alex (Wikipédia en arabe, Wikimedia Commons), licence GFDL : voir CREDITS.md.
            Pack("noms", "Noms des lettres", "Le nom de chaque lettre : alif, bâ', tâ'…", 1, "$DEPOT/releases/download/noms-v1/pack-noms-v1.zip",
                240_931, "2969894c1e0f92161d1caa6f33196e5f1ee5ad7f790203dfa641373579ee2041"),
            Pack("mots", "Mots", "Un extrait récité par mot (Alafasy)", 1, "$DEPOT/releases/download/mots-v1/pack-mots-v1.zip", 25_756_852,
                "19080904d1198e21fa076b4a96add52b3f047a6c41a2981649091d7a9e0b5ac4"),
        )

        /**
         * Taille d'un verset sur EveryAyah ≈ a + b × (nombre de lettres du verset), en octets.
         * Mesuré le 16/12/2026 : requêtes HEAD sur 520 versets par récitateur (un verset sur 12, dans tout le Coran),
         * puis régression linéaire (R² de 0,92 à 0,94). Totaux estimés pour les 114 sourates :
         * Alafasy 1,71 Go, Husary 1,24 Go, Minshawi 1,67 Go, Abdul Basit 2,68 Go.
         */
        private fun coefficients(r: Recitateur): Pair<Double, Double> = when (r.name) {
            "ALAFASY" -> 23_622.0 to 4_756.8
            "HUSARY" -> 3_012.0 to 3_713.8
            "MINSHAWI" -> -1_665.0 to 5_119.8
            "ABDUL_BASIT" -> -1_141.0 to 8_188.2
            // Un récitateur ajouté plus tard : on prend la moyenne des quatre, en attendant de le mesurer.
            else -> 6_000.0 to 5_450.0
        }

        /** Nombre de lettres arabes de chaque sourate (texte Tanzil, signes et voyelles non comptés), de 1 à 114. */
        private val LETTRES = intArrayOf(
            139, 25936, 14787, 16106, 12052, 12590, 14265, 5368, 10954, 7540, 7745, 7222, 3519, 3516, 2848, 7742, 6586, 6507, 3888,
            5357, 5000, 5256, 4418, 5683, 3845, 5592, 4766, 5880, 4275, 3453, 2153, 1561, 5696, 3568, 3203, 3039, 3847, 3037, 4806,
            5060, 3355, 3490, 3572, 1474, 2069, 2647, 2408, 2498, 1527, 1507, 1542, 1324, 1441, 1480, 1676, 1738, 2524, 2030, 1950,
            1561, 965, 775, 806, 1091, 1203, 1093, 1349, 1283, 1132, 970, 972, 1115, 869, 1043, 688, 1097, 840, 797, 791, 565, 450,
            348, 763, 459, 482, 271, 315, 399, 594, 357, 269, 333, 185, 121, 176, 304, 131, 416, 175, 183, 177, 142, 90, 153, 115,
            94, 133, 61, 114, 99, 100, 66, 90, 99,
        )

        /** Taille estimée d'une sourate pour ce récitateur, en octets. */
        fun tailleSourate(r: Recitateur, sourate: Int, nbVersets: Int): Long {
            val (a, b) = coefficients(r)
            val lettres = LETTRES.getOrElse(sourate - 1) { 0 }
            return (a * nbVersets + b * lettres).toLong().coerceAtLeast(nbVersets * 20_000L)
        }

        /**
         * Le bilan d'un dossier de récitation ([fichiers] : nom → octets ; [sourates] : numéro, nombre de versets).
         * Une sourate est complète quand tous ses versets (SSSVVV.mp3) sont là ; sinon, si elle a des versets ou un
         * morceau de verset (`.part`), elle est « commencée », avec la place que ces fichiers prennent.
         */
        fun bilanRecitation(fichiers: Map<String, Long>, sourates: List<Pair<Int, Int>>): RecitationSurLeTelephone {
            // Ce que chaque sourate occupe, fichiers entiers et morceaux compris.
            val occupe = HashMap<Int, Long>()
            for ((nom, taille) in fichiers) {
                if (nom.length < 10 || !nom.substring(0, 6).all { it.isDigit() }) continue
                if (!nom.endsWith(".mp3") && !nom.endsWith(".mp3.part")) continue
                val s = nom.substring(0, 3).toInt()
                occupe[s] = (occupe[s] ?: 0L) + taille
            }
            val completes = HashMap<Int, Long>()
            val commencees = HashMap<Int, Long>()
            for ((s, n) in sourates) {
                var total = 0L
                var complete = true
                for (v in 1..n) {
                    val t = fichiers["%03d%03d.mp3".format(s, v)]
                    if (t == null || t <= 0L) { complete = false; break }
                    total += t
                }
                if (complete) completes[s] = total
                else occupe[s]?.takeIf { it > 0 }?.let { commencees[s] = it }
            }
            return RecitationSurLeTelephone(completes, commencees)
        }

        fun formaterTaille(octets: Long): String = when {
            octets >= 1_000_000_000 -> String.format(Locale.FRANCE, "%.1f Go", octets / 1e9)
            octets >= 1_000_000 -> String.format(Locale.FRANCE, "%.0f Mo", octets / 1e6)
            else -> String.format(Locale.FRANCE, "%.0f Ko", (octets / 1e3).coerceAtLeast(1.0))
        }
    }
}

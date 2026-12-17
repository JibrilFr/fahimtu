package io.github.jibrilfr.fahimtu.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes as AttributsAndroid
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.extractor.DefaultExtractorsFactory
import io.github.jibrilfr.fahimtu.donnees.BaseMots
import io.github.jibrilfr.fahimtu.donnees.MinutageVerset
import io.github.jibrilfr.fahimtu.donnees.Reference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Les récitateurs proposés : un fichier MP3 par verset sur EveryAyah (cahier des charges, §14).
 * Chacun a son minutage mot par mot (quran.com, mêmes fichiers) : chaque mot s'allume quand il est prononcé.
 */
enum class Recitateur(val libelle: String, val dossier: String, val minutage: String?) {
    ALAFASY("Mishary Alafasy", "Alafasy_128kbps", "alafasy"),
    // Al-Husary en 64 kb/s : c'est ce fichier-là qui correspond exactement au minutage.
    HUSARY("Mahmoud Khalil Al-Husary", "Husary_64kbps", "husary"),
    MINSHAWI("Mohamed Siddiq Al-Minshawi", "Minshawy_Murattal_128kbps", "minshawi"),
    ABDUL_BASIT("Abdul Basit Abdul Samad", "Abdul_Basit_Murattal_192kbps", "abdul_basit");

    fun url(sourate: Int, verset: Int) = "https://everyayah.com/data/$dossier/%03d%03d.mp3".format(sourate, verset)

    /** Fichier téléchargé (pack de récitation), s'il existe. */
    fun fichier(context: Context, sourate: Int, verset: Int) =
        File(context.filesDir, "recitation/$dossier/%03d%03d.mp3".format(sourate, verset))
}

/** Où en est la récitation : verset et mot en cours. */
data class EtatLecture(
    val sourate: Int,
    val verset: Int,
    val mot: Int? = null,
    val enLecture: Boolean = false,
    val chargement: Boolean = false,
    val erreur: String? = null,
    /** L'erreur vient du réseau : on propose de télécharger la récitation. */
    val horsConnexion: Boolean = false,
    /** Le récitateur qu'on entend (il peut différer du réglage si on l'a changé pendant la lecture). */
    val recitateur: Recitateur = Recitateur.ALAFASY,
)

/** Résultat d'une demande d'écoute d'un mot dans son verset. */
enum class EcouteMot { LANCEE, HORS_CONNEXION, SANS_MINUTAGE }

/**
 * Récitation verset par verset, « comme une appli de musique » (cahier des charges, §16) : un lecteur Media3
 * qui enchaîne les versets sans blanc, garde le focus audio (pause pendant un appel ou quand une autre appli
 * joue du son), se met en pause si on débranche le casque, et continue appli quittée grâce à [ServiceLecture]
 * (notification Pause / Reprendre, verset précédent / suivant, Arrêter, aussi sur l'écran verrouillé).
 *
 * Fichier téléchargé s'il existe, sinon lecture en ligne. Tout se passe sur le fil principal.
 */
@OptIn(UnstableApi::class)
class Lecteur(private val context: Context, private val base: BaseMots) {
    private val portee = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val _etat = MutableStateFlow<EtatLecture?>(null)
    val etat: StateFlow<EtatLecture?> = _etat.asStateFlow()

    private var recitateur = Recitateur.ALAFASY
    private var sourate = 0
    /** Premier verset de la liste de lecture : l'élément i du lecteur est le verset premier + i. */
    private var premier = 1
    private var dernier = 1
    private var minutage: Map<Int, MinutageVerset> = emptyMap()
    private var suivi: Job? = null
    private var demarrage: Job? = null
    /** Pause touchée avant que le lecteur ait reçu ses versets. */
    private var pauseAuDemarrage = false

    /**
     * Appelé à chaque verset qu'on entend vraiment (lecture en cours, pas en chargement ni en erreur), où que l'on
     * soit dans l'appli : « Reprendre » (onglet Coran) suit ainsi l'écoute, même depuis un autre onglet ou appli quittée.
     *
     * Propre à une récitation : [jouer] le remet à null (un verset écouté depuis la fiche d'un mot ne déplace pas
     * « Reprendre »). L'onglet Coran le pose juste après avoir lancé la sienne ; « Réessayer » le garde.
     */
    var surVersetEcoute: ((sourate: Int, verset: Int) -> Unit)? = null

    /** Le dernier verset signalé à [surVersetEcoute] ; remis à zéro à chaque pause (la reprise compte à nouveau). */
    private var versetSignale: Pair<Int, Int>? = null

    private fun signalerVerset() {
        val j = _joueur ?: return
        if (!j.isPlaying || j.mediaItemCount == 0 || _etat.value?.erreur != null) return
        val v = sourate to versetCourant()
        if (v == versetSignale) return
        versetSignale = v
        surVersetEcoute?.invoke(v.first, v.second)
    }

    /** Le lecteur Media3, créé au premier usage sur le fil principal (le seul qui ait le droit d'y toucher). */
    private var _joueur: ExoPlayer? = null
    val joueur: ExoPlayer
        get() = _joueur ?: creerJoueur(focus = true).also { it.addListener(ecouteur); _joueur = it }

    /** Vrai si le lecteur existe déjà (le service ne le crée pas pour rien). */
    val joueurCree: Boolean get() = _joueur != null

    private fun creerJoueur(focus: Boolean): ExoPlayer {
        // Délais courts : sans réseau, on prévient en quelques secondes au lieu de 40 s de silence.
        val http = DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(DELAI_RESEAU_MS).setReadTimeoutMs(DELAI_RESEAU_MS)
            .setUserAgent("Fahimtu")
        val extracteurs = DefaultExtractorsFactory().setConstantBitrateSeekingEnabled(true)
        val sources = DefaultMediaSourceFactory(DefaultDataSource.Factory(context, http), extracteurs)
            .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(1))
        return ExoPlayer.Builder(context)
            .setMediaSourceFactory(sources)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(),
                focus,
            )
            .setHandleAudioBecomingNoisy(focus)
            .setWakeMode(if (focus) C.WAKE_MODE_NETWORK else C.WAKE_MODE_NONE)
            .build()
    }

    private val ecouteur = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (player.playbackState == Player.STATE_ENDED) {
                arreter()
                return
            }
            if (events.contains(Player.EVENT_IS_PLAYING_CHANGED)) {
                if (player.isPlaying) suivre() else { suivi?.cancel(); versetSignale = null }
            }
            majEtat()
            signalerVerset()
        }

        override fun onPlayerError(error: PlaybackException) {
            suivi?.cancel()
            val reseau = error.errorCode in ERREURS_RESEAU
            val e = _etat.value ?: return
            _etat.value = e.copy(
                verset = versetCourant(), mot = null, enLecture = false, chargement = false, horsConnexion = reseau,
                erreur = if (reseau) PAS_DE_CONNEXION else "Récitation impossible : réessaie dans un instant",
            )
        }
    }

    private fun versetCourant(): Int = premier + (_joueur?.currentMediaItemIndex ?: 0)

    private fun majEtat() {
        val j = _joueur ?: return
        val e = _etat.value ?: return
        if (e.erreur != null || j.mediaItemCount == 0) return
        val v = versetCourant()
        _etat.value = e.copy(
            verset = v,
            mot = if (v == e.verset) e.mot else null,
            enLecture = j.playWhenReady,
            chargement = j.playWhenReady && j.playbackState == Player.STATE_BUFFERING,
        )
    }

    /** Récite de [depuis] à [jusqua] (inclus). */
    fun jouer(sourate: Int, depuis: Int, jusqua: Int, recitateur: Recitateur) {
        // On garde le service (et sa notification) : la nouvelle lecture le reprend tout de suite.
        arreter(service = false)
        this.recitateur = recitateur
        this.sourate = sourate
        this.premier = depuis
        this.dernier = jusqua
        pauseAuDemarrage = false
        versetSignale = null
        surVersetEcoute = null
        val locaux = (depuis..jusqua).all { local(it) != null }
        // Sans réseau et sans téléchargement : on le dit tout de suite.
        if (!locaux && !enLigne()) {
            runCatching { context.stopService(Intent(context, ServiceLecture::class.java)) }
            _etat.value = EtatLecture(sourate, depuis, erreur = PAS_DE_CONNEXION, horsConnexion = true, recitateur = recitateur)
            return
        }
        _etat.value = EtatLecture(sourate, depuis, enLecture = true, chargement = true, recitateur = recitateur)
        val nom = base.sourates.getOrNull(sourate - 1)?.nom ?: "Sourate $sourate"
        val elements = (depuis..jusqua).map { v ->
            MediaItem.Builder()
                .setMediaId("$sourate:$v")
                .setUri(local(v)?.let { Uri.fromFile(it) } ?: Uri.parse(recitateur.url(sourate, v)))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle("$nom, verset $v")
                        .setArtist(recitateur.libelle)
                        .setAlbumTitle("Fahimtu")
                        .setDisplayTitle("$nom, verset $v")
                        .build()
                )
                .build()
        }
        demarrage = portee.launch {
            minutage = recitateur.minutage?.let { r -> withContext(Dispatchers.IO) { base.minutage(r, sourate) } } ?: emptyMap()
            val j = joueur
            j.setMediaItems(elements)
            j.prepare()
            j.playWhenReady = !pauseAuDemarrage
            // Le service garde la récitation en vie appli quittée et affiche la notification.
            runCatching { context.startService(Intent(context, ServiceLecture::class.java)) }
        }
    }

    fun pause() {
        // Pause demandée pendant la préparation (minutage en cours de lecture) : le lecteur n'a pas encore ses
        // versets, il démarrera en pause au lieu d'ignorer la demande.
        if (demarrage?.isActive == true) {
            pauseAuDemarrage = true
            _etat.value = _etat.value?.copy(enLecture = false, chargement = false)
            return
        }
        _joueur?.pause()
        majEtat()
    }

    fun reprendre() {
        if (demarrage?.isActive == true) {
            pauseAuDemarrage = false
            _etat.value = _etat.value?.copy(enLecture = true, chargement = true)
            return
        }
        val j = _joueur ?: return
        val e = _etat.value ?: return
        if (e.erreur != null) {
            reessayer()
            return
        }
        if (j.playbackState == Player.STATE_IDLE) j.prepare()
        j.play()
    }

    /** Après une erreur : reprend au verset qui a échoué (pas au début), jusqu'au même dernier verset. */
    fun reessayer() {
        val e = _etat.value ?: return
        val suivi = surVersetEcoute
        jouer(e.sourate, e.verset, maxOf(dernier, e.verset), e.recitateur)
        surVersetEcoute = suivi
    }

    /** Arrête la récitation ; [service] : ferme aussi le service et sa notification. */
    fun arreter(service: Boolean = true) {
        demarrage?.cancel()
        suivi?.cancel()
        _joueur?.let { it.stop(); it.clearMediaItems() }
        _etat.value = null
        if (service) runCatching { context.stopService(Intent(context, ServiceLecture::class.java)) }
    }

    /** Le fichier téléchargé d'un verset, s'il existe. */
    private fun local(v: Int): File? = recitateur.fichier(context, sourate, v).takeIf { it.exists() && it.length() > 0 }

    /** Une connexion à Internet est-elle disponible ? */
    fun enLigne(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return true
        val reseau = cm.activeNetwork ?: return false
        return cm.getNetworkCapabilities(reseau)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }

    /** Suit la position de lecture pour allumer le mot récité. */
    private fun suivre() {
        suivi?.cancel()
        suivi = portee.launch {
            while (isActive) {
                val j = _joueur
                if (j != null && j.isPlaying) {
                    val v = versetCourant()
                    val pos = j.currentPosition
                    val mot = minutage[v]?.mots?.firstOrNull { pos in it.second..it.third }?.first
                    val e = _etat.value
                    if (e != null && e.erreur == null && (e.mot != mot || e.verset != v)) _etat.value = e.copy(verset = v, mot = mot, chargement = false)
                    signalerVerset()
                }
                delay(50)
            }
        }
    }

    // ------------------------------------------------------------------ un mot tel qu'il est récité dans son verset

    private var clip: ExoPlayer? = null

    /**
     * Change à chaque arrêt des sons courts : un mot demandé juste avant qu'on quitte l'appli (minutage encore en
     * cours de lecture) ne démarre pas une fois l'appli en arrière-plan.
     */
    private var generationSons = 0

    /**
     * Coupe tout de suite les sons courts (mot, mot découpé dans le verset, lettre de l'alphabet). Appelé quand on
     * quitte l'appli : ce ne sont pas des médias, ils ne continuent pas en arrière-plan. La récitation, elle, continue
     * (son service et sa notification la gardent en vie).
     */
    fun arreterSonsCourts() {
        generationSons++
        clip?.stop()
        runCatching { motJoue?.release() }
        motJoue = null
    }

    /**
     * Joue un seul mot du verset, découpé dans la récitation grâce au minutage mot par mot :
     * on entend le mot exactement comme dans le verset (et pas sa forme de base).
     */
    suspend fun jouerMotDuVerset(ref: Reference, recitateur: Recitateur): EcouteMot {
        val position = ref.position ?: return EcouteMot.SANS_MINUTAGE
        val cle = recitateur.minutage ?: return EcouteMot.SANS_MINUTAGE
        val generation = generationSons
        val temps = withContext(Dispatchers.IO) { base.minutage(cle, ref.sourate)[ref.verset] }
            ?.mots?.firstOrNull { it.first == position } ?: return EcouteMot.SANS_MINUTAGE
        val f = recitateur.fichier(context, ref.sourate, ref.verset).takeIf { it.exists() && it.length() > 0 }
        if (f == null && !enLigne()) return EcouteMot.HORS_CONNEXION
        // L'appli a été quittée pendant la lecture du minutage : on ne joue plus rien.
        if (generation != generationSons) return EcouteMot.LANCEE
        if (_etat.value?.enLecture == true) pause()
        runCatching { motJoue?.release() }
        val j = clip ?: creerJoueur(focus = false).also { clip = it }
        j.setMediaItem(
            MediaItem.Builder()
                .setUri(f?.let { Uri.fromFile(it) } ?: Uri.parse(recitateur.url(ref.sourate, ref.verset)))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(temps.second.toLong())
                        // Un souffle de marge : la fin du mot n'est pas coupée net.
                        .setEndPositionMs(temps.third.toLong() + 120)
                        .build()
                )
                .build()
        )
        j.prepare()
        j.play()
        return EcouteMot.LANCEE
    }

    // ------------------------------------------------------------------ le son d'un mot (pack « Mots »)

    private var motJoue: MediaPlayer? = null

    fun fichierMot(motId: Int) = File(context.filesDir, "packs/mots/$motId.mp3")

    fun jouerMot(motId: Int): Boolean {
        val f = fichierMot(motId)
        if (!f.exists()) return false
        if (_etat.value?.enLecture == true) pause()
        clip?.stop()
        runCatching { motJoue?.release() }
        motJoue = MediaPlayer().apply {
            setAudioAttributes(AttributsAndroid.Builder().setUsage(AttributsAndroid.USAGE_MEDIA).build())
            setDataSource(f.path)
            setOnCompletionListener { it.release(); if (motJoue == it) motJoue = null }
            setOnPreparedListener { it.start() }
            prepareAsync()
        }
        return true
    }

    /** Joue un fichier son quelconque (sons de l'alphabet). */
    fun jouerFichier(f: File) {
        if (!f.exists()) return
        // Les sons de l'alphabet ne se superposent pas à la récitation.
        if (_etat.value?.enLecture == true) pause()
        runCatching { motJoue?.release() }
        motJoue = MediaPlayer().apply {
            setDataSource(f.path)
            setOnCompletionListener { it.release(); if (motJoue == it) motJoue = null }
            setOnPreparedListener { it.start() }
            prepareAsync()
        }
    }

    companion object {
        const val PAS_DE_CONNEXION = "Pas de connexion : télécharge la récitation dans Sons hors ligne"
        private const val DELAI_RESEAU_MS = 8_000

        private val ERREURS_RESEAU = setOf(
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
            PlaybackException.ERROR_CODE_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
        )
    }
}

package io.github.jibrilfr.fahimtu.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import io.github.jibrilfr.fahimtu.donnees.BaseMots
import io.github.jibrilfr.fahimtu.donnees.MinutageVerset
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
)

/**
 * Récitation verset par verset. Le verset suivant est préparé pendant que l'actuel est récité,
 * pour enchaîner sans blanc. Fichier téléchargé s'il existe, sinon lecture en ligne.
 */
class Lecteur(private val context: Context, private val base: BaseMots) {
    private val portee = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val _etat = MutableStateFlow<EtatLecture?>(null)
    val etat: StateFlow<EtatLecture?> = _etat.asStateFlow()

    private var recitateur = Recitateur.ALAFASY
    private var sourate = 0
    private var verset = 0
    private var dernier = 0
    private var actuel: MediaPlayer? = null
    private var suivant: MediaPlayer? = null
    private var suivantPret = false
    private var attendSuivant = false
    private var minutage: Map<Int, MinutageVerset> = emptyMap()
    private var suivi: Job? = null

    /** Numéro de la lecture en cours : un rappel d'une lecture abandonnée est ignoré. */
    private var generation = 0
    private var demarrage: Job? = null
    private var pret = false

    /** Récite de [depuis] à [jusqua] (inclus). */
    fun jouer(sourate: Int, depuis: Int, jusqua: Int, recitateur: Recitateur) {
        arreter()
        val gen = generation
        this.recitateur = recitateur
        this.sourate = sourate
        this.verset = depuis
        this.dernier = jusqua
        _etat.value = EtatLecture(sourate, depuis, chargement = true)
        demarrage = portee.launch {
            minutage = recitateur.minutage?.let { r -> withContext(Dispatchers.IO) { base.minutage(r, sourate) } } ?: emptyMap()
            if (gen != generation) return@launch
            actuel = creer(depuis, gen, estSuivant = false) { mp ->
                pret = true
                mp.start()
                _etat.value = EtatLecture(sourate, verset, enLecture = true)
                preparerSuivant(gen)
                suivre()
            }
        }
    }

    fun pause() {
        actuel?.takeIf { pret && it.isPlaying }?.pause()
        _etat.value = _etat.value?.copy(enLecture = false)
    }

    fun reprendre() {
        val mp = actuel ?: return
        if (!pret) return // encore en préparation : il démarrera tout seul
        mp.start()
        _etat.value = _etat.value?.copy(enLecture = true)
        suivre()
    }

    fun arreter() {
        generation++
        demarrage?.cancel()
        suivi?.cancel()
        listOf(actuel, suivant).forEach { runCatching { it?.release() } }
        actuel = null; suivant = null; suivantPret = false; attendSuivant = false; suivantEnErreur = false; pret = false
        _etat.value = null
    }

    private fun source(v: Int): String {
        val f = recitateur.fichier(context, sourate, v)
        return if (f.exists() && f.length() > 0) f.path else recitateur.url(sourate, v)
    }

    private var suivantEnErreur = false

    private fun creer(v: Int, gen: Int, estSuivant: Boolean, quandPret: (MediaPlayer) -> Unit): MediaPlayer = MediaPlayer().apply {
        // La récitation continue écran éteint (tant que l'appli n'est pas fermée).
        setWakeMode(context, android.os.PowerManager.PARTIAL_WAKE_LOCK)
        setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
        setOnErrorListener { _, _, _ ->
            if (gen != generation) return@setOnErrorListener true
            if (estSuivant) {
                // Le verset suivant n'a pas pu être préparé : on s'arrêtera à la fin du verset en cours.
                suivantEnErreur = true
                if (attendSuivant) erreurLecture()
            } else {
                erreurLecture()
            }
            true
        }
        setOnCompletionListener { if (gen == generation) versetFini(gen) }
        setOnPreparedListener { if (gen == generation) quandPret(it) else it.release() }
        try {
            setDataSource(source(v))
            prepareAsync()
        } catch (e: Exception) {
            if (estSuivant) suivantEnErreur = true else _etat.value = _etat.value?.copy(chargement = false, erreur = "Récitation impossible : ${e.message}")
        }
    }

    private fun erreurLecture() {
        val e = _etat.value
        suivi?.cancel()
        listOf(actuel, suivant).forEach { runCatching { it?.release() } }
        actuel = null; suivant = null; pret = false
        _etat.value = e?.copy(enLecture = false, chargement = false, mot = null, erreur = "Récitation impossible : vérifie ta connexion")
    }

    private fun preparerSuivant(gen: Int) {
        if (verset >= dernier) return
        suivantPret = false
        suivantEnErreur = false
        suivant = creer(verset + 1, gen, estSuivant = true) {
            suivantPret = true
            if (attendSuivant) { attendSuivant = false; passerAuSuivant(gen) }
        }
    }

    private fun versetFini(gen: Int) {
        if (verset >= dernier) {
            arreter()
            return
        }
        when {
            suivantPret -> passerAuSuivant(gen)
            suivantEnErreur -> erreurLecture()
            else -> { attendSuivant = true; _etat.value = _etat.value?.copy(chargement = true) }
        }
    }

    private fun passerAuSuivant(gen: Int) {
        runCatching { actuel?.release() }
        actuel = suivant
        suivant = null
        pret = true
        verset++
        actuel?.start()
        _etat.value = EtatLecture(sourate, verset, enLecture = true)
        preparerSuivant(gen)
    }

    /** Suit la position de lecture pour allumer le mot récité. */
    private fun suivre() {
        suivi?.cancel()
        suivi = portee.launch {
            while (isActive) {
                val mp = actuel
                if (mp != null && runCatching { mp.isPlaying }.getOrDefault(false)) {
                    val pos = runCatching { mp.currentPosition }.getOrDefault(0)
                    val mot = minutage[verset]?.mots?.firstOrNull { pos in it.second..it.third }?.first
                    val e = _etat.value
                    if (e != null && (e.mot != mot || e.verset != verset)) _etat.value = e.copy(verset = verset, mot = mot, chargement = false)
                }
                delay(50)
            }
        }
    }

    // ------------------------------------------------------------------ le son d'un mot (pack « Mots »)

    private var motJoue: MediaPlayer? = null

    fun fichierMot(motId: Int) = File(context.filesDir, "packs/mots/$motId.mp3")

    fun jouerMot(motId: Int): Boolean {
        val f = fichierMot(motId)
        if (!f.exists()) return false
        if (_etat.value?.enLecture == true) pause()
        runCatching { motJoue?.release() }
        motJoue = MediaPlayer().apply {
            setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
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
        runCatching { motJoue?.release() }
        motJoue = MediaPlayer().apply {
            setDataSource(f.path)
            setOnCompletionListener { it.release(); if (motJoue == it) motJoue = null }
            setOnPreparedListener { it.start() }
            prepareAsync()
        }
    }
}

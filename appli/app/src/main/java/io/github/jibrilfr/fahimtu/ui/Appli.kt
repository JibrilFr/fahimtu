package io.github.jibrilfr.fahimtu.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.github.jibrilfr.fahimtu.FahimtuApp
import io.github.jibrilfr.fahimtu.donnees.BaseMots
import io.github.jibrilfr.fahimtu.donnees.StylePhonetique
import io.github.jibrilfr.fahimtu.revision.Jour
import io.github.jibrilfr.fahimtu.ui.accueil.EcranAccueil
import io.github.jibrilfr.fahimtu.ui.accueil.EcranMaProgression
import io.github.jibrilfr.fahimtu.ui.composants.Affichage
import io.github.jibrilfr.fahimtu.ui.composants.LocalAffichage
import io.github.jibrilfr.fahimtu.ui.coran.EcranCoran
import io.github.jibrilfr.fahimtu.ui.coran.EcranSourates
import io.github.jibrilfr.fahimtu.ui.jeux.EcranJeux
import io.github.jibrilfr.fahimtu.ui.jeux.EcranPartie
import io.github.jibrilfr.fahimtu.ui.mots.EcranLeconPetitsMots
import io.github.jibrilfr.fahimtu.ui.mots.EcranMots
import io.github.jibrilfr.fahimtu.ui.mots.EcranVersets
import io.github.jibrilfr.fahimtu.ui.mots.PanneauFiche
import io.github.jibrilfr.fahimtu.ui.onboarding.EcranOnboarding
import io.github.jibrilfr.fahimtu.ui.reglages.EcranAPropos
import io.github.jibrilfr.fahimtu.ui.reglages.EcranReglages
import io.github.jibrilfr.fahimtu.ui.seance.EcranSeance
import io.github.jibrilfr.fahimtu.ui.theme.FahimtuTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Tout ce que les écrans partagent : données, navigation et actions sur un mot. */
class Contexte(
    val app: FahimtuApp,
    val base: BaseMots,
    val nav: Navigateur,
    private val snackbar: SnackbarHostState,
    private val scope: CoroutineScope,
) {
    val progression get() = app.progression
    val reglages get() = app.reglages

    /** « Garder » : range le mot dans les Mots gardés (ou l'en retire), avec un message et « Annuler ». */
    fun garder(motId: Int) {
        val garde = progression.basculerGarde(motId)
        if (garde) nav.gardesRecents++
        message(if (garde) "Mot gardé" else "Mot retiré des mots gardés") { progression.basculerGarde(motId) }
    }

    /** « Je le connais déjà » : le mot sort du parcours et compte comme su. */
    fun connaitreDeja(motId: Int) {
        val avant = progression.carte(motId)
        if (avant.connu) {
            progression.enregistrer(avant.copy(connu = false))
            message("Remis dans le parcours") { progression.enregistrer(avant) }
        } else {
            progression.enregistrer(avant.copy(connu = true))
            message("Marqué comme su") { progression.enregistrer(avant) }
        }
    }

    fun message(texte: String, annuler: (() -> Unit)? = null) = message(texte, if (annuler != null) "Annuler" else null, annuler)

    fun message(texte: String, libelleAction: String?, action: (() -> Unit)?) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar(texte, actionLabel = libelleAction, duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed) action?.invoke()
        }
    }

    /** Le pack à faire clignoter en arrivant sur Sons hors ligne (« alphabet », « mots »). */
    var packEnAvant by androidx.compose.runtime.mutableStateOf<String?>(null)

    /** Ouvre Sons hors ligne et met le bon pack en évidence. */
    fun ouvrirSons(pack: String? = null) {
        packEnAvant = pack
        nav.ouvrir(Ecran.Telechargements)
    }

    /** « Tu n'as pas ce pack » : un message avec un bouton qui y mène directement. */
    fun packManquant(pack: String, nom: String) =
        message("Le pack son « $nom » n'est pas téléchargé", "Ouvrir") { ouvrirSons(pack) }

    fun aujourdhui() = Jour.aujourdhui()

    val lecteur get() = app.lecteur!!
    val telechargements get() = app.telechargements

    /** Le pack son « Mots » est-il téléchargé ? */
    fun audioMotsDisponible(): Boolean = telechargements.installe("mots")

    /** Joue le mot récité, si le pack son est là. Sinon, un message dit où le télécharger. */
    fun jouerMot(motId: Int) {
        if (lecteur.jouerMot(motId)) return
        if (!audioMotsDisponible()) packManquant("mots", "Mots")
        else message("Pas d'enregistrement pour ce petit mot collé : il n'est jamais prononcé seul")
    }

    // ------------------------------------------------------------------ Coran : où on en est

    private val prefsCoran = app.getSharedPreferences("coran", android.content.Context.MODE_PRIVATE)

    /** Sourate ouverte et premier verset visible (0 = en-tête) : l'appli rouvre là où on s'était arrêté. */
    var positionCoran by androidx.compose.runtime.mutableStateOf(
        io.github.jibrilfr.fahimtu.donnees.Reference(prefsCoran.getInt("sourate", 1), prefsCoran.getInt("verset", 0))
    )
        private set

    fun memoriserPositionCoran(sourate: Int, verset: Int) {
        if (positionCoran.sourate != sourate) return
        positionCoran = io.github.jibrilfr.fahimtu.donnees.Reference(sourate, verset)
        prefsCoran.edit().putInt("sourate", sourate).putInt("verset", verset).apply()
    }

    /** Incrémenté à chaque sourate ou verset demandé : la lecture se replace dessus. */
    var demandesCoran by androidx.compose.runtime.mutableIntStateOf(0)
        private set

    /** L'onglet Coran montre la liste des sourates ; une sourate s'ouvre par-dessus, avec une flèche de retour. */
    var sourateOuverte by androidx.compose.runtime.mutableStateOf(false)
        private set

    fun fermerSourate() { sourateOuverte = false }

    fun ouvrirSourate(sourate: Int, verset: Int) {
        if (lecteur.etat.value?.sourate != sourate) lecteur.arreter()
        sourateOuverte = true
        demandesCoran++
        positionCoran = io.github.jibrilfr.fahimtu.donnees.Reference(sourate, verset)
        prefsCoran.edit().putInt("sourate", sourate).putInt("verset", verset).apply()
        nav.fermerTout()
        nav.onglet = Onglet.CORAN
    }

    /** Récite de [depuis] à [jusqua] avec le récitateur choisi. */
    fun reciter(sourate: Int, depuis: Int, jusqua: Int) = lecteur.jouer(sourate, depuis, jusqua, reglages.valeur.recitateur)
}

val LocalContexte = staticCompositionLocalOf<Contexte> { error("Contexte absent") }

@Composable
fun Appli(app: FahimtuApp) {
    val reglages by app.reglages.reglages.collectAsStateWithLifecycle()
    val base by app.base.collectAsStateWithLifecycle()
    FahimtuTheme(reglages.palette, reglages.mode) {
        val affichage = Affichage(
            tailleArabe = reglages.tailleArabe,
            phonetique = reglages.phonetique,
            phonetiqueAcademique = reglages.stylePhonetique == StylePhonetique.ACADEMIQUE,
            flou = reglages.flou,
        )
        CompositionLocalProvider(LocalAffichage provides affichage) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                val b = base
                when {
                    b == null -> Chargement()
                    !reglages.onboardingFait -> EcranOnboarding(app, b)
                    else -> Principal(app, b)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Chargement() {
    Column(Modifier.fillMaxSize(), verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally) {
        LoadingIndicator()
        Text("Préparation des mots…", Modifier.padding(top = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Principal(app: FahimtuApp, base: BaseMots) {
    val nav = remember { Navigateur() }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val contexte = remember(base) { Contexte(app, base, nav, snackbar, scope) }
    val haze = rememberHazeState()
    val reglages by app.reglages.reglages.collectAsStateWithLifecycle()
    val onglets = Onglet.entries.filter { it != Onglet.ALPHABET || reglages.ongletAlphabet }

    BackHandler(enabled = nav.pile.isNotEmpty() || nav.onglet != Onglet.ACCUEIL) {
        // Dans le Coran, le retour ramène d'abord de la sourate à la liste des sourates.
        if (nav.pile.isEmpty() && nav.onglet == Onglet.CORAN && contexte.sourateOuverte) contexte.fermerSourate() else nav.retour()
    }

    CompositionLocalProvider(LocalContexte provides contexte) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().hazeSource(haze)) {
                AnimatedContent(
                    targetState = nav.onglet,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
                    label = "onglet",
                ) { onglet ->
                    when (onglet) {
                        Onglet.ACCUEIL -> EcranAccueil()
                        Onglet.MOTS -> EcranMots()
                        Onglet.JEUX -> EcranJeux()
                        Onglet.CORAN -> if (contexte.sourateOuverte) EcranCoran() else EcranSourates(enOnglet = true)
                        Onglet.ALPHABET -> io.github.jibrilfr.fahimtu.ui.alphabet.EcranAlphabet()
                    }
                }
            }

            Column(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 12.dp, start = 16.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Récitation en cours : une petite barre de lecture au-dessus des onglets.
                io.github.jibrilfr.fahimtu.ui.coran.BarreLecture(haze, Modifier.padding(bottom = 8.dp))
                BarreFlottante(
                    onglets = onglets,
                    choisi = nav.onglet,
                    surChoix = { nav.fermerTout(); nav.onglet = it },
                    etatFlou = haze,
                    badgeMots = nav.gardesRecents,
                )
            }

            // Écrans ouverts par-dessus : seul le dernier d'une suite de fiches est affiché.
            nav.pile.forEachIndexed { i, ecran ->
                val suivante = nav.pile.getOrNull(i + 1)
                if (ecran is Ecran.Fiche && suivante is Ecran.Fiche) return@forEachIndexed
                // Une fiche garde son panneau quand on passe au mot suivant du verset.
                key(i, if (ecran is Ecran.Fiche) "fiche" else ecran) {
                    when (ecran) {
                        is Ecran.Fiche -> {
                            val surOnglets = nav.pile.take(i).all { it is Ecran.Fiche }
                            PanneauFiche(ecran.motId, ecran.depuis, etatFlou = if (surOnglets) haze else null, surFermer = {
                                // Ferme toute la suite de fiches.
                                while (nav.pile.lastOrNull() is Ecran.Fiche) nav.fermer()
                            })
                        }
                        else -> PleinEcran {
                            when (ecran) {
                                is Ecran.Seance -> EcranSeance(ecran.type)
                                is Ecran.Versets -> EcranVersets(ecran.motId)
                                is Ecran.Jeu -> EcranPartie(ecran.jeu, ecran.source, ecran.nombre)
                                Ecran.Reglages -> EcranReglages()
                                Ecran.Sourates -> EcranSourates()
                                Ecran.Telechargements -> io.github.jibrilfr.fahimtu.ui.reglages.EcranTelechargements()
                                is Ecran.LeconAlphabet -> io.github.jibrilfr.fahimtu.ui.alphabet.EcranLeconAlphabet(ecran.cle)
                                Ecran.MaProgression -> EcranMaProgression()
                                Ecran.LeconPetitsMots -> EcranLeconPetitsMots()
                                Ecran.APropos -> EcranAPropos()
                                is Ecran.Fiche -> Unit
                            }
                        }
                    }
                }
            }

            SnackbarHost(
                snackbar,
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 88.dp),
            )
        }
    }
}

/** Un écran qui recouvre tout, avec une petite entrée animée. */
@Composable
private fun PleinEcran(contenu: @Composable () -> Unit) {
    val apparition = remember { Animatable(0f) }
    LaunchedEffect(Unit) { apparition.animateTo(1f, tween(260)) }
    Surface(
        Modifier.fillMaxSize().graphicsLayer {
            alpha = apparition.value
            translationY = (1f - apparition.value) * 48.dp.toPx()
        },
        color = MaterialTheme.colorScheme.background,
    ) { contenu() }
}

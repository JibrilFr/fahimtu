package io.github.jibrilfr.fahimtu.ui

import androidx.activity.BackEventCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.github.jibrilfr.fahimtu.FahimtuApp
import io.github.jibrilfr.fahimtu.data.PhoneticStyle
import io.github.jibrilfr.fahimtu.data.WordDatabase
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.review.StudyDay
import io.github.jibrilfr.fahimtu.ui.accueil.EcranAccueil
import io.github.jibrilfr.fahimtu.ui.accueil.EcranMaProgression
import io.github.jibrilfr.fahimtu.ui.composants.Affichage
import io.github.jibrilfr.fahimtu.ui.composants.LocalAffichage
import io.github.jibrilfr.fahimtu.ui.composants.LocalMargeBas
import io.github.jibrilfr.fahimtu.ui.composants.verre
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
import io.github.jibrilfr.fahimtu.ui.theme.PoliceArabe
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Remonte la page d'un onglet quand on touche cet onglet alors qu'on y est déjà (pas à l'arrivée sur l'onglet). */
@Composable
fun AuRetourEnHaut(remonter: suspend () -> Unit) {
    val ctx = LocalContexte.current
    val depart = remember { ctx.retourEnHaut }
    LaunchedEffect(ctx.retourEnHaut) { if (ctx.retourEnHaut != depart) remonter() }
}

/** Un « Garder » en train de s'animer : le mot arabe part de [depart] (coordonnées de la fenêtre) vers l'onglet Mots. */
class Envol(val id: Long, val arabe: String, val depart: Offset, val versPilule: Boolean)

/** Tout ce que les écrans partagent : données, navigation et actions sur un mot. */
class Contexte(
    val app: FahimtuApp,
    val base: WordDatabase,
    val nav: Navigateur,
    private val snackbar: SnackbarHostState,
    private val scope: CoroutineScope,
    /** Une sourate était ouverte quand Android a fermé l'appli en arrière-plan : on la rouvre. */
    sourateOuverteDepart: Boolean = false
) {
    val progression get() = app.progress
    val reglages get() = app.settings

    // ------------------------------------------------------------------ Garder

    private val prefsCoque = app.getSharedPreferences("coque", android.content.Context.MODE_PRIVATE)

    /**
     * Les mots gardés après cet instant n'ont pas encore été regardés : leur nombre s'affiche en pastille sur
     * l'onglet Mots. Au premier lancement de cette version, on part de maintenant (pas de pastille surprise).
     */
    var gardesVusJusqua by mutableLongStateOf(
        if (prefsCoque.contains("gardes_vus")) {
            prefsCoque.getLong("gardes_vus", 0L)
        } else {
            System.currentTimeMillis().also { prefsCoque.edit().putLong("gardes_vus", it).apply() }
        }
    )
        private set

    /** Remet la pastille de l'onglet Mots à zéro : les mots gardés ont été regardés. */
    fun motsGardesVus() {
        val maintenant = System.currentTimeMillis()
        if (nbGardesNonVus(progression.cards.value) == 0 && gardesVusJusqua > 0) return
        gardesVusJusqua = maintenant
        prefsCoque.edit().putLong("gardes_vus", maintenant).apply()
    }

    /** Nombre de mots gardés pas encore regardés (ceux qu'on retire ne comptent plus, même chose avec « Annuler »). */
    fun nbGardesNonVus(cartes: Map<Int, ReviewCard>): Int = cartes.values.count { (it.keptAt ?: 0L) > gardesVusJusqua }

    /** Les « Garder » en cours d'animation (dessinés par la coque, par-dessus tout). */
    val envols = mutableStateListOf<Envol>()
    private var prochainEnvol = 0L

    /** Incrémenté quand on touche l'onglet où l'on est déjà : sa page remonte en haut (voir [AuRetourEnHaut]). */
    var retourEnHaut by mutableIntStateOf(0)

    /** Incrémenté quand un mot arrive sur l'onglet Mots : l'icône fait un petit bond. */
    var rebondMots by mutableIntStateOf(0)

    /** La place de l'onglet Mots dans la fenêtre, notée par la barre du bas. */
    internal var rectOngletMots: Rect? = null

    /** Légère vibration (branchée par la coque). */
    internal var vibrer: (garde: Boolean) -> Unit = {}

    /**
     * « Garder » : range le mot dans les Mots gardés (ou l'en retire), avec un message et « Annuler ».
     *
     * [depart] : le centre du marque-page touché, en coordonnées de la fenêtre (voir `Repere` et `IconeGarder`).
     * Le mot arabe s'envole de là vers l'onglet Mots ; si la barre du bas est cachée, une mini-pilule apparaît
     * à sa place pour l'accueillir. En séance et en jeu : seulement le rebond du marque-page et la vibration.
     */
    fun garder(motId: Int, depart: Offset? = null) {
        val garde = progression.toggleKept(motId)
        vibrer(garde)
        if (garde && depart != null && !nav.enSeanceOuJeu && rectOngletMots != null) {
            val arabe = base.word(motId)?.arabic
            if (arabe != null) envols += Envol(prochainEnvol++, arabe, depart, versPilule = !nav.barreVisible)
        }
        message(if (garde) "Mot gardé" else "Mot retiré des mots gardés") { progression.toggleKept(motId) }
    }

    /** « Je le connais déjà » : le mot sort du parcours et compte comme su. */
    fun connaitreDeja(motId: Int) {
        val avant = progression.card(motId)
        if (avant.alreadyKnown) {
            progression.save(avant.copy(alreadyKnown = false))
            // « Annuler » ne remet que le choix « connu » : une réponse donnée entre-temps reste.
            message("Remis dans le parcours") { progression.save(progression.card(motId).copy(alreadyKnown = avant.alreadyKnown)) }
        } else {
            progression.save(avant.copy(alreadyKnown = true))
            message("Marqué comme su") { progression.save(progression.card(motId).copy(alreadyKnown = avant.alreadyKnown)) }
        }
    }

    fun message(texte: String, annuler: (() -> Unit)? = null) = message(texte, if (annuler != null) "Annuler" else null, annuler)

    fun message(texte: String, libelleAction: String?, action: (() -> Unit)?) = message(texte, libelleAction, false, action)

    /** [longue] : le message reste une dizaine de secondes (le temps de lire et de revenir). */
    fun message(texte: String, libelleAction: String?, longue: Boolean, action: (() -> Unit)?) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar(
                texte,
                actionLabel = libelleAction,
                duration = if (longue) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (r == SnackbarResult.ActionPerformed) action?.invoke()
        }
    }

    /**
     * Position de défilement des écrans ouverts (fiches, liste des versets), notée en continu. « Revenir » après
     * « Ouvrir dans le Coran » s'en sert pour rouvrir chaque écran à l'endroit exact où on l'avait laissé.
     */
    val defilements = mutableMapOf<Ecran, Int>()

    /** Positions à rétablir à la prochaine ouverture de ces écrans (une seule fois). */
    val defilementsARetablir = mutableMapOf<Ecran, Int>()

    /** Le pack à faire clignoter en arrivant sur Sons hors ligne (« alphabet », « mots »). */
    var packEnAvant by mutableStateOf<String?>(null)

    /** Ouvre Sons hors ligne et met le bon pack en évidence. */
    fun ouvrirSons(pack: String? = null) {
        packEnAvant = pack
        nav.ouvrir(Ecran.Telechargements)
    }

    /** « Tu n'as pas ce pack » : un message avec un bouton qui y mène directement. */
    fun packManquant(pack: String, nom: String) = message("Le pack son « $nom » n’est pas téléchargé", "Télécharger") { ouvrirSons(pack) }

    fun aujourdhui() = StudyDay.today()

    val lecteur get() = app.player!!
    val telechargements get() = app.downloads

    /** Le pack son « Mots » est-il téléchargé ? */
    fun audioMotsDisponible(): Boolean = telechargements.isInstalled("mots")

    /** Joue le mot récité, si le pack son est là. Sinon, un message dit où le télécharger. */
    fun jouerMot(motId: Int) {
        if (lecteur.playWord(motId)) return
        if (!audioMotsDisponible()) {
            packManquant("mots", "Mots")
        } else {
            message("Pas d’enregistrement pour ce petit mot collé : il n’est jamais prononcé seul")
        }
    }

    // ------------------------------------------------------------------ Coran : où on en est

    private val prefsCoran = app.getSharedPreferences("coran", android.content.Context.MODE_PRIVATE)

    /** Sourate ouverte et premier verset visible (0 = en-tête) : l'appli rouvre là où on s'était arrêté. */
    var positionCoran by mutableStateOf(
        io.github.jibrilfr.fahimtu.data.Reference(prefsCoran.getInt("sourate", 1), prefsCoran.getInt("verset", 0))
    )
        private set

    fun memoriserPositionCoran(sourate: Int, verset: Int) {
        if (positionCoran.surah != sourate) return
        positionCoran = io.github.jibrilfr.fahimtu.data.Reference(sourate, verset)
        prefsCoran.edit().putInt("sourate", sourate).putInt("verset", verset).apply()
    }

    /** Incrémenté à chaque sourate ou verset demandé : la lecture se replace dessus. */
    var demandesCoran by mutableIntStateOf(0)
        private set

    /** L'onglet Coran montre la liste des sourates ; une sourate s'ouvre par-dessus, avec une flèche de retour. */
    var sourateOuverte by mutableStateOf(sourateOuverteDepart)
        private set

    fun fermerSourate() {
        sourateOuverte = false
    }

    fun ouvrirSourate(sourate: Int, verset: Int) {
        if (lecteur.state.value?.surah != sourate) lecteur.stop()
        sourateOuverte = true
        demandesCoran++
        positionCoran = io.github.jibrilfr.fahimtu.data.Reference(sourate, verset)
        prefsCoran.edit().putInt("sourate", sourate).putInt("verset", verset).apply()
        nav.fermerTout()
        nav.onglet = Onglet.CORAN
    }

    /** Récite de [depuis] à [jusqua] avec le récitateur choisi. */
    fun reciter(sourate: Int, depuis: Int, jusqua: Int) = lecteur.play(sourate, depuis, jusqua, reglages.current.reciter)
}

val LocalContexte = staticCompositionLocalOf<Contexte> { error("Contexte absent") }

@Composable
fun Appli(app: FahimtuApp) {
    val reglages by app.settings.settings.collectAsStateWithLifecycle()
    val base by app.database.collectAsStateWithLifecycle()
    val erreurBase by app.databaseError.collectAsStateWithLifecycle()
    FahimtuTheme(reglages.palette, reglages.themeMode) {
        val affichage = Affichage(
            tailleArabe = reglages.arabicSize,
            phonetique = reglages.phonetics,
            phonetiqueAcademique = reglages.phoneticStyle == PhoneticStyle.ACADEMIC,
            flou = reglages.blur
        )
        CompositionLocalProvider(LocalAffichage provides affichage) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                val b = base
                when {
                    b == null && erreurBase -> EchecPreparation { app.prepareDatabase() }
                    b == null -> Chargement()
                    !reglages.onboardingDone -> EcranOnboarding(app, b)
                    else -> Principal(app, b)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Chargement() {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LoadingIndicator()
        Text("Préparation des mots…", Modifier.padding(top = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** La préparation des mots a échoué (le plus souvent : plus assez de place sur le téléphone). */
@Composable
private fun EchecPreparation(reessayer: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Les mots n’ont pas pu être préparés", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            "Il manque sans doute un peu de place sur ton téléphone. Libère quelques dizaines de Mo, puis réessaie.",
            Modifier.padding(top = 12.dp, bottom = 24.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Button(onClick = reessayer) { Text("Réessayer") }
    }
}

@Composable
private fun Principal(app: FahimtuApp, base: WordDatabase) {
    // L'onglet et les écrans ouverts sont retenus : si Android ferme l'appli en arrière-plan, on revient au même endroit.
    val nav = rememberSaveable(saver = Navigateur.Saver) { Navigateur() }
    var sourateSauvee by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val contexte = remember(base) { Contexte(app, base, nav, snackbar, scope, sourateSauvee) }
    LaunchedEffect(contexte) { snapshotFlow { contexte.sourateOuverte }.collect { sourateSauvee = it } }
    val haze = rememberHazeState()
    val reglages by app.settings.settings.collectAsStateWithLifecycle()
    val onglets = Onglet.entries.filter { it != Onglet.ALPHABET || reglages.alphabetTab }
    // Chaque onglet garde ses choix (filtres, tri, position dans la liste…) quand on passe à un autre.
    val etatsOnglets = rememberSaveableStateHolder()

    val haptique = LocalHapticFeedback.current
    SideEffect {
        contexte.vibrer =
            { garde -> haptique.performHapticFeedback(if (garde) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff) }
    }

    // Pastille de l'onglet Mots : les mots gardés pas encore regardés. Ouvrir l'onglet Mots la remet à zéro.
    val cartes by app.progress.cards.collectAsStateWithLifecycle()
    val gardesNonVus = remember(cartes, contexte.gardesVusJusqua) { contexte.nbGardesNonVus(cartes) }
    // Le retour le moins prioritaire : d'un onglet vers l'Accueil (dans le Coran, d'abord de la sourate à la liste).
    // Les écrans ouverts ont chacun leur propre retour, plus prioritaire (voir PleinEcran et la fiche) ; et un écran
    // qui intercepte le retour (« Arrêter la séance ? », menu de l'Alphabet…) passe encore devant.
    BackHandler(enabled = nav.pile.isNotEmpty() || nav.onglet != Onglet.ACCUEIL) {
        if (nav.pile.isEmpty() && nav.onglet == Onglet.CORAN && contexte.sourateOuverte) contexte.fermerSourate() else nav.retour()
    }

    // ------------------------------------------------------------------ barre compacte
    // Faire défiler la page vers le bas compacte la barre des onglets ; vers le haut (même un peu), elle se
    // redéploie. Elle est déployée en arrivant sur un onglet, et quand la page ne défile pas.
    val densite = LocalDensity.current
    // La hauteur réelle de la barre des onglets (elle change quand elle se compacte), et celle de la barre déployée.
    var hauteurBarre by remember { mutableStateOf(64.dp) }
    var hauteurBarreDeployee by remember { mutableStateOf(64.dp) }
    var compacte by remember { mutableStateOf(false) }
    val compaction = remember { Animatable(0f) }
    LaunchedEffect(compacte) {
        compaction.animateTo(if (compacte) 1f else 0f, spring(dampingRatio = 0.82f, stiffness = 380f))
        if (!compacte) hauteurBarreDeployee = hauteurBarre
    }
    LaunchedEffect(nav.onglet, contexte.sourateOuverte) { compacte = false }
    val defilement = remember(densite) {
        val seuilBas = with(densite) { SEUIL_COMPACTER.toPx() }
        val seuilHaut = with(densite) { SEUIL_DEPLOYER.toPx() }
        object : NestedScrollConnection {
            var versLeBas = 0f
            var versLeHaut = 0f

            // Le doigt descend (on remonte la page) : on se redéploie, même si la page est déjà tout en haut.
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f) {
                    versLeBas = 0f
                    versLeHaut += available.y
                    if (versLeHaut > seuilHaut) compacte = false
                }
                return Offset.Zero
            }

            // La page a vraiment défilé vers le bas (une page qui ne défile pas ne compacte rien).
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (consumed.y < 0f) {
                    versLeHaut = 0f
                    versLeBas -= consumed.y
                    if (versLeBas > seuilBas) compacte = true
                }
                return Offset.Zero
            }
        }
    }
    val c = compaction.value

    // ------------------------------------------------------------------ place des barres du bas
    var hauteurLecture by remember { mutableStateOf(56.dp) }
    val lecture by contexte.lecteur.state.collectAsStateWithLifecycle()
    val navBas = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dessus = nav.pile.lastOrNull()
    // La barre de lecture reste visible et utilisable au-dessus d'une fiche ; les écrans plein écran la cachent
    // (et elle attend qu'un écran qu'on ferme ait fini de s'effacer, au lieu d'apparaître net par-dessus).
    val lectureVisible = lecture != null && (dessus == null || dessus is Ecran.Fiche) && nav.sortants.isEmpty()
    // Une sourate ouverte dans l'onglet Coran : sa place en bas est réservée à la pilule « Écouter » (ou à la barre
    // de lecture). La pilule ne se montre que sans récitation et sans rien par-dessus (une fiche la cache).
    val sourateALEcran = nav.onglet == Onglet.CORAN && contexte.sourateOuverte
    val piluleVisible = sourateALEcran && lecture == null && dessus == null && nav.sortants.isEmpty()
    var hauteurPilule by remember { mutableStateOf(48.dp) }
    // Compacte, la barre descend un peu.
    val basBarre = navBas + lerpDp(12.dp, 6.dp, c)
    // La barre de lecture (ou la pilule) garde toujours la même place, juste au-dessus de la barre des onglets
    // (elle suit sa hauteur réelle quand elle se compacte).
    val basLecture = basBarre + hauteurBarre + 8.dp

    fun hautDesBarresAu(basLecture: androidx.compose.ui.unit.Dp) = when {
        lecture != null -> basLecture + hauteurLecture + 8.dp
        sourateALEcran -> basLecture + hauteurPilule + 8.dp
        else -> basLecture
    }
    val hautDesBarres = hautDesBarresAu(basLecture)
    // Zone protégée autour de la barre des onglets : sous la barre jusqu'au bas de l'écran, et une marge d'une
    // demi-barre au-dessus, sur toute la largeur. Un toucher là ne va jamais au contenu de derrière.
    val hautZoneOnglets = basBarre + hauteurBarre * 1.5f
    // Avec la pilule « Écouter », la zone monte jusqu'un peu au-dessus d'elle : viser la pilule n'ouvre pas un mot.
    val hautZoneProtegee = if (piluleVisible) maxOf(hautZoneOnglets, basLecture + hauteurPilule + 8.dp) else hautZoneOnglets
    // Les listes laissent cette place en bas pour ne pas finir sous les barres (ni dans la zone protégée).
    // (Calculée sans la pilule : sa place est déjà dans hautDesBarres, et la marge ne bouge pas quand elle se cache.)
    // Toujours avec la barre déployée : rien ne saute dans les listes quand elle se compacte.
    val basBarreDeployee = navBas + 12.dp
    val margeBas = maxOf(
        hautDesBarresAu(basBarreDeployee + hauteurBarreDeployee + 8.dp) + 16.dp,
        basBarreDeployee + hauteurBarreDeployee * 1.5f + 8.dp
    )
    // Les messages se posent juste au-dessus des barres visibles, jamais dessus.
    val basMessage = when {
        dessus == null -> hautDesBarres
        dessus is Ecran.Fiche -> if (lectureVisible) hautDesBarres else navBas + 16.dp
        else -> navBas + 88.dp
    }
    val basMessageAnime by animateDpAsState(basMessage, label = "message")
    // « Mot gardé » depuis une fiche : la mini-pilule apparaît à la place de l'onglet Mots. Le message se pose
    // alors d'emblée au-dessus d'elle (sans glisser), et y reste jusqu'à ce qu'il disparaisse.
    val pilulePresente = contexte.envols.any { it.versPilule }
    var messageSurPilule by remember { mutableStateOf(false) }
    if (pilulePresente) messageSurPilule = true
    val messageAffiche = snackbar.currentSnackbarData != null
    LaunchedEffect(pilulePresente, messageAffiche) {
        if (!pilulePresente && !messageAffiche) messageSurPilule = false
    }
    val basMessageFinal = if (messageSurPilule) maxOf(basMessage, basLecture) else basMessageAnime
    var origine by remember { mutableStateOf(Offset.Zero) }

    CompositionLocalProvider(LocalContexte provides contexte, LocalMargeBas provides margeBas) {
        Box(Modifier.fillMaxSize().onGloballyPositioned { origine = it.positionInWindow() }) {
            Box(Modifier.fillMaxSize().hazeSource(haze).nestedScroll(defilement)) {
                AnimatedContent(
                    targetState = nav.onglet,
                    transitionSpec = { transitionOnglets(initialState, targetState) },
                    label = "onglet"
                ) { onglet ->
                    etatsOnglets.SaveableStateProvider(onglet.name) {
                        when (onglet) {
                            Onglet.ACCUEIL -> EcranAccueil()
                            Onglet.MOTS -> EcranMots()
                            Onglet.JEUX -> EcranJeux()
                            Onglet.CORAN -> if (contexte.sourateOuverte) EcranCoran() else EcranSourates()
                            Onglet.ALPHABET -> io.github.jibrilfr.fahimtu.ui.alphabet.EcranAlphabet()
                        }
                    }
                }
            }
            VoileHaut()

            if (nav.barreVisible) {
                // Les touchers ici s'arrêtent (la barre, dessinée par-dessus, reçoit toujours les siens) : en visant un
                // onglet, on ne touche pas par erreur un mot de la liste qui passe derrière.
                Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(hautZoneProtegee)
                        .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } }
                )
            }

            BarreFlottante(
                onglets = onglets,
                choisi = nav.onglet,
                surChoix = {
                    // L'onglet où l'on est déjà : on remonte en haut de la page (dans le Coran, à la liste des sourates).
                    if (it == nav.onglet && nav.pile.isEmpty()) {
                        if (it == Onglet.CORAN && contexte.sourateOuverte) contexte.fermerSourate() else contexte.retourEnHaut++
                        compacte = false
                    } else {
                        nav.fermerTout()
                        nav.onglet = it
                    }
                },
                etatFlou = haze,
                badgeMots = gardesNonVus,
                avecNoms = reglages.tabLabels,
                rebondMots = contexte.rebondMots,
                surPositionMots = { contexte.rectOngletMots = it },
                compaction = c,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = basBarre, start = 16.dp, end = 16.dp)
                    .onSizeChanged {
                        val h = with(densite) { it.height.toDp() }
                        hauteurBarre = h
                        if (compaction.value == 0f && !compaction.isRunning) hauteurBarreDeployee = h
                    }
            )

            EcransOuverts(nav, haze)

            // Récitation en cours : la petite barre de lecture, au-dessus des onglets… et au-dessus d'une fiche ouverte.
            // Sourate ouverte sans récitation : la pilule « Écouter » à la même place ; la barre la remplace en douceur.
            val basDeLecture = when {
                lectureVisible -> BasDeLecture.BARRE
                piluleVisible -> BasDeLecture.PILULE
                else -> BasDeLecture.RIEN
            }
            AnimatedContent(
                targetState = basDeLecture,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = basLecture, start = 16.dp, end = 16.dp),
                contentAlignment = Alignment.BottomCenter,
                transitionSpec = {
                    (fadeIn(tween(220, delayMillis = 60)) + scaleIn(tween(220, delayMillis = 60), initialScale = 0.92f))
                        .togetherWith(fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.92f))
                },
                label = "basDeLecture"
            ) { quoi ->
                when (quoi) {
                    BasDeLecture.BARRE -> io.github.jibrilfr.fahimtu.ui.coran.BarreLecture(
                        if (dessus == null) haze else null,
                        Modifier.onSizeChanged { hauteurLecture = with(densite) { it.height.toDp() } }
                    )

                    BasDeLecture.PILULE -> io.github.jibrilfr.fahimtu.ui.coran.PiluleEcoute(
                        haze,
                        Modifier.onSizeChanged { hauteurPilule = with(densite) { it.height.toDp() } }
                    )

                    BasDeLecture.RIEN -> Unit
                }
            }

            // Les messages passent devant tout, fiche comprise.
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = basMessageFinal)) { donnees ->
                Snackbar(donnees, Modifier.padding(horizontal = 16.dp), shape = RoundedCornerShape(20.dp))
            }

            // « Garder » : le mot s'envole vers l'onglet Mots (par-dessus tout, sans bloquer les touchers).
            // La mini-pilule a la forme de l'onglet Mots du moment : sans nom quand la barre est compacte.
            contexte.envols.forEach { e -> key(e.id) { AnimationEnvol(contexte, e, origine, reglages.tabLabels && !compacte) } }
        }
    }
}

/** Ce qui occupe la place au-dessus de la barre des onglets : la barre de lecture, la pilule « Écouter », ou rien. */
private enum class BasDeLecture { RIEN, PILULE, BARRE }

/**
 * Changement d'onglet : vers un onglet à droite, l'écran actuel glisse un peu vers la gauche en s'effaçant, puis le
 * nouveau arrive un peu depuis la droite en apparaissant (l'inverse vers la gauche). Les deux fondus s'enchaînent :
 * le nouvel écran ne commence à apparaître qu'une fois l'ancien effacé, jamais deux textes lisibles l'un sur l'autre.
 */
private fun transitionOnglets(depart: Onglet, arrivee: Onglet): ContentTransform {
    val sens = if (arrivee.ordinal > depart.ordinal) 1 else -1
    val glisse = tween<IntOffset>(DUREE_ONGLET, easing = FastOutSlowInEasing)
    val entree = slideInHorizontally(glisse) { sens * (it * DECALAGE_ONGLET).roundToInt() } +
        fadeIn(tween(DUREE_ONGLET - FONDU_SORTIE_ONGLET, delayMillis = FONDU_SORTIE_ONGLET, easing = LinearOutSlowInEasing))
    val sortie = slideOutHorizontally(glisse) { -sens * (it * DECALAGE_ONGLET).roundToInt() } +
        fadeOut(tween(FONDU_SORTIE_ONGLET, easing = FastOutLinearInEasing))
    return entree togetherWith sortie
}

private const val DUREE_ONGLET = 300
private const val FONDU_SORTIE_ONGLET = 100

/** Le petit décalage du changement d'onglet, en part de la largeur de l'écran. */
private const val DECALAGE_ONGLET = 0.12f

/** Une ligne de la pile à dessiner : un écran ouvert, ou un écran fermé qui finit de s'effacer ([sortant]). */
private class Affiche(val entree: Entree, val index: Int, val sortant: Sortant?)

/**
 * Les écrans ouverts par-dessus les onglets. Une fiche ouverte depuis une autre (famille de la racine) se pose dessus :
 * celle d'en dessous reste en place, avec sa position, et réapparaît quand on ferme celle du dessus.
 *
 * Un écran plein écran qu'on ferme reste dessiné le temps de son animation de sortie (même composition : rien ne
 * redémarre) ; pendant ce temps, ses retours sont coupés et il ne reçoit plus les touchers.
 */
@Composable
private fun EcransOuverts(nav: Navigateur, haze: HazeState) {
    val entrees = nav.entrees
    val affiches = buildList {
        entrees.forEachIndexed { i, e -> add(Affiche(e, i, null)) }
        nav.sortants.forEach { add(Affiche(it.entree, it.index, it)) }
    }.sortedWith(compareBy<Affiche>({ it.index }, { if (it.sortant != null) 0 else 1 }))
    affiches.forEach { a ->
        // Le numéro de l'écran : la fiche garde son panneau quand on passe au mot suivant du verset, et un écran qui
        // passe de la pile à la sortie garde tout son état.
        key(a.entree.id) {
            val sortant = a.sortant != null
            // Chaque écran a ses propres retours (geste ou bouton), coupés d'un bloc pendant qu'il s'efface.
            val retours = rememberNavigationEventDispatcherOwner(enabled = !sortant)
            CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides retours) {
                when (val ecran = a.entree.ecran) {
                    is Ecran.Fiche -> {
                        // Seule la première fiche, posée sur les onglets, floute ce qui est derrière.
                        PanneauFiche(
                            ecran.motId,
                            ecran.depuis,
                            etatFlou = if (a.index == 0) haze else null,
                            recouverte = entrees.getOrNull(a.index + 1) != null,
                            surFermer = { nav.fermer() }
                        )
                    }

                    else -> PleinEcran(
                        auPremierPlan = !sortant && a.index == entrees.lastIndex,
                        sortant = sortant,
                        fermer = { nav.fermer() },
                        finSortie = { a.sortant?.let { nav.sortieTerminee(it) } }
                    ) {
                        when (ecran) {
                            is Ecran.Seance -> EcranSeance(ecran.type)
                            is Ecran.Versets -> EcranVersets(ecran.motId)
                            is Ecran.Jeu -> EcranPartie(ecran.jeu, ecran.source, ecran.nombre)
                            Ecran.Reglages -> EcranReglages()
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
    }
}

/**
 * Un léger fond sous la barre d'état (l'heure, la batterie) : quand le contenu défile dessous, il s'efface
 * en douceur au lieu de passer sous l'heure. Couleur du fond : invisible tant que rien ne défile.
 */
@Composable
private fun VoileHaut() {
    val fond = MaterialTheme.colorScheme.background
    val haut = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    if (haut <= 0.dp) return
    val total = haut + 14.dp
    val limite = haut / total
    Box(
        Modifier.fillMaxWidth().height(total).background(
            Brush.verticalGradient(0f to fond.copy(alpha = 0.94f), limite to fond.copy(alpha = 0.78f), 1f to fond.copy(alpha = 0f))
        )
    )
}

/**
 * Le mot gardé s'envole vers l'onglet Mots, dans une petite étiquette. Si la barre du bas est cachée, une
 * mini-pilule de verre avec l'icône Mots (et son nom, si les noms sont affichés) apparaît à la place exacte de
 * l'onglet : le mot y plonge, elle rebondit puis s'efface (environ une seconde). Rien ici ne capte les touchers.
 */
@Composable
private fun AnimationEnvol(ctx: Contexte, e: Envol, origine: Offset, avecNoms: Boolean) {
    val cible = ctx.rectOngletMots
    if (cible == null) {
        LaunchedEffect(e.id) { ctx.envols.remove(e) }
        return
    }
    val densite = LocalDensity.current
    val vol = remember { Animatable(0f) }
    val pilule = remember { Animatable(0f) }
    val rebond = remember { Animatable(1f) }
    LaunchedEffect(e.id) {
        if (e.versPilule) launch { pilule.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 700f)) }
        vol.animateTo(1f, tween(560, easing = FastOutSlowInEasing))
        if (e.versPilule) {
            rebond.snapTo(1.2f)
            rebond.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 600f))
            pilule.animateTo(0f, tween(220))
        } else {
            ctx.rebondMots++
        }
        ctx.envols.remove(e)
    }

    val a = e.depart - origine
    val b = cible.center - origine
    // Une courbe : le mot monte un peu avant de redescendre vers l'onglet.
    val sommet = minOf(a.y, b.y) - with(densite) { 120.dp.toPx() }
    val c = Offset((a.x + b.x) / 2f, sommet)

    Box(Modifier.fillMaxSize().clearAndSetSemantics { }) {
        if (e.versPilule) {
            Box(
                Modifier
                    .offset { IntOffset((cible.left - origine.x).roundToInt(), (cible.top - origine.y).roundToInt()) }
                    .size(with(densite) { cible.width.toDp() }, with(densite) { cible.height.toDp() })
                    .graphicsLayer {
                        val s = pilule.value * rebond.value
                        scaleX = s
                        scaleY = s
                        alpha = pilule.value.coerceIn(0f, 1f)
                    }
                    .shadow(6.dp, CircleShape)
                    .verre(null, CircleShape)
                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) { ContenuPiluleMots(avecNoms, couleursCapsule().second) }
        }
        Text(
            e.arabe,
            style = TextStyle(fontFamily = PoliceArabe, fontSize = 20.sp, lineHeight = 30.sp, textDirection = TextDirection.Rtl),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            modifier = Modifier
                .graphicsLayer {
                    val t = vol.value
                    val u = 1f - t
                    val x = u * u * a.x + 2 * u * t * c.x + t * t * b.x
                    val y = u * u * a.y + 2 * u * t * c.y + t * t * b.y
                    translationX = x - size.width / 2f
                    translationY = y - size.height / 2f
                    val s = 1f - 0.6f * t
                    scaleX = s
                    scaleY = s
                    alpha = if (t > 0.8f) ((1f - t) / 0.2f).coerceIn(0f, 1f) else 1f
                }
                .shadow(3.dp, CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                .padding(horizontal = 12.dp)
        )
    }
}

/**
 * Un écran qui recouvre tout. Il entre en montant un peu et en apparaissant, et sort de la même façon à l'envers
 * (il redescend un peu en s'effaçant), quelle que soit la façon de le fermer.
 *
 * Retour prédictif (Android 14 et plus) : pendant le geste retour, l'écran recule (il rétrécit un peu, s'arrondit
 * et glisse du côté du geste), ce qui laisse voir ce qu'on va retrouver ; relâcher le ferme, annuler le remet en
 * place. Ce retour est enregistré avant le contenu : un écran qui intercepte lui-même le retour (« Arrêter la
 * séance ? », « Arrêter la partie ? »…) passe devant, sans aperçu trompeur.
 */
@Composable
private fun PleinEcran(
    auPremierPlan: Boolean,
    sortant: Boolean,
    fermer: () -> Unit,
    finSortie: () -> Unit,
    contenu: @Composable () -> Unit
) {
    val apparition = remember { Animatable(0f) }
    // Le geste retour en cours, de 0 à 1, et le bord de l'écran d'où il part.
    val retour = remember { Animatable(0f) }
    var depuisDroite by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val finSortieActuelle by rememberUpdatedState(finSortie)
    LaunchedEffect(sortant) {
        if (sortant) {
            apparition.animateTo(0f, tween(DUREE_SORTIE, easing = FastOutLinearInEasing))
            finSortieActuelle()
        } else {
            apparition.animateTo(1f, tween(260))
        }
    }
    PredictiveBackHandler(enabled = auPremierPlan) { geste ->
        try {
            geste.collect { e ->
                depuisDroite = e.swipeEdge == BackEventCompat.EDGE_RIGHT
                retour.snapTo(e.progress)
            }
            fermer()
        } catch (annule: CancellationException) {
            scope.launch { retour.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow)) }
            throw annule
        }
    }
    // Le fond et le contenu ne s'effacent pas ensemble : à l'ouverture, le fond couvre d'abord l'écran de derrière,
    // puis le contenu apparaît ; à la fermeture, le contenu s'efface d'abord, puis le fond. Jamais deux textes
    // lisibles l'un sur l'autre.
    val fond = MaterialTheme.colorScheme.background
    Surface(
        // En train de s'effacer : les touchers passent à l'écran de dessous (celui qu'on retrouve), tout de suite.
        Modifier.then(PartageTouchersElement(sortant)).fillMaxSize().graphicsLayer {
            val a = apparition.value
            translationY = (1f - a) * 48.dp.toPx()
            val p = retour.value
            if (p > 0f) {
                val echelle = 1f - 0.1f * p
                scaleX = echelle
                scaleY = echelle
                translationX = (if (depuisDroite) -1f else 1f) * p * (size.width / 20f - 8.dp.toPx()).coerceAtLeast(0f)
                shape = RoundedCornerShape((32f * p).dp)
                clip = true
            }
        },
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        // Les écrans plein écran laissent leur propre place en bas (pas de barre des onglets ici).
        CompositionLocalProvider(LocalMargeBas provides WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp) {
            Box(
                Modifier.fillMaxSize()
                    .drawBehind { drawRect(fond, alpha = (apparition.value / FOND_OPAQUE).coerceIn(0f, 1f)) }
                    .graphicsLayer { alpha = ((apparition.value - CONTENU_VISIBLE) / (1f - CONTENU_VISIBLE)).coerceIn(0f, 1f) }
            ) {
                contenu()
                VoileHaut()
                // En train de s'effacer : plus aucun toucher n'atteint son contenu (il ne doit plus rien déclencher).
                // Ce voile ne consomme rien : avec PartageTouchersElement, le toucher continue vers l'écran de dessous.
                if (sortant) {
                    Box(Modifier.fillMaxSize().pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } })
                }
            }
        }
    }
}

/**
 * Quand [partager] est vrai, un toucher qui atteint cet écran est aussi proposé aux écrans dessinés dessous
 * (`sharePointerInputWithSiblings`) : l'écran qui s'efface ne bloque plus ce qu'on retrouve derrière.
 */
private data class PartageTouchersElement(val partager: Boolean) : ModifierNodeElement<PartageTouchersNode>() {
    override fun create() = PartageTouchersNode(partager)

    override fun update(node: PartageTouchersNode) {
        node.partager = partager
    }
}

private class PartageTouchersNode(var partager: Boolean) :
    Modifier.Node(),
    PointerInputModifierNode {
    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) = Unit

    override fun onCancelPointerInput() = Unit

    override fun sharePointerInputWithSiblings() = partager
}

/** Ce qu'il faut faire défiler vers le bas pour compacter la barre, et vers le haut pour la redéployer. */
private val SEUIL_COMPACTER = 24.dp
private val SEUIL_DEPLOYER = 6.dp

private const val DUREE_SORTIE = 220

/** Le fond d'un écran plein écran est opaque dès ce point de l'apparition (de 0 à 1)… */
private const val FOND_OPAQUE = 0.45f

/** … et son contenu ne commence à se montrer qu'à partir de celui-ci (le fond cache alors presque tout derrière). */
private const val CONTENU_VISIBLE = 0.35f

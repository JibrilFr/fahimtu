package io.github.jibrilfr.fahimtu.ui.mots

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.HazeState
import io.github.jibrilfr.fahimtu.data.ContextMeaning
import io.github.jibrilfr.fahimtu.data.QuranWord
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.data.Root
import io.github.jibrilfr.fahimtu.data.Status
import io.github.jibrilfr.fahimtu.data.Verse
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.data.WordForm
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.AppContext
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.KeepIcon
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.MasteryGauge
import io.github.jibrilfr.fahimtu.ui.components.SoundButton
import io.github.jibrilfr.fahimtu.ui.components.StatusChip
import io.github.jibrilfr.fahimtu.ui.components.frostedGlass
import io.github.jibrilfr.fahimtu.ui.components.rememberPositionMarker
import io.github.jibrilfr.fahimtu.ui.coran.BoutonSonDuVerset
import io.github.jibrilfr.fahimtu.ui.coran.ComprendreLeMot
import io.github.jibrilfr.fahimtu.ui.coran.ContenuMotDuVerset
import io.github.jibrilfr.fahimtu.ui.coran.MotDuVersetCharge
import io.github.jibrilfr.fahimtu.ui.coran.TuilesMorceaux
import io.github.jibrilfr.fahimtu.ui.coran.ZoneLecture
import io.github.jibrilfr.fahimtu.ui.coran.chargerMotDuVerset
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Opacité de la fiche : presque opaque (cahier des charges, §16), le texte reste lisible sur n'importe quel fond. */
private const val OPACITE_FICHE = 0.92f

/**
 * Le panneau qui monte du bas de l'écran avec la fiche d'un mot (cahier des charges, §7).
 * On le ferme en tirant la poignée vers le bas, en touchant à côté ou avec le geste retour.
 *
 * [recouverte] : une autre fiche (ou un écran) est ouverte par-dessus. La fiche reste en place, avec sa position
 * de défilement, et réapparaît telle quelle quand on ferme celle du dessus ; TalkBack ne la lit pas en attendant.
 */
@Composable
fun PanneauFiche(motId: Int, depuis: Reference?, etatFlou: HazeState?, recouverte: Boolean = false, surFermer: () -> Unit) {
    val ctx = LocalAppContext.current
    val scope = rememberCoroutineScope()
    val densite = LocalDensity.current
    // Ouverte depuis le Coran : d'abord un aperçu réduit (le verset reste visible), on tire la poignée pour la fiche
    // complète. Retenu même si l'écran tourne : la fiche se replace au bon endroit au lieu de disparaître.
    var complete by rememberSaveable { mutableStateOf(depuis == null) }
    var dejaOuverte by rememberSaveable { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxSize().then(if (recouverte) Modifier.clearAndSetSemantics { } else Modifier)) {
        val hauteur = constraints.maxHeight.toFloat()
        val haut = with(densite) { WindowInsets.statusBars.getTop(this) + 8.dp.toPx() }
        val decalage = remember { Animatable(hauteur) }
        val ressort = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
        // Pendant une récitation, l'aperçu remonte de la place de la barre de lecture : le mot reste visible entre
        // le haut de l'aperçu et la barre du bas de la fiche, posée sur elle (sans descendre sous le tiers de l'écran).
        val hautLecture = ZoneLecture.hautBarre
        val navBas = with(densite) { WindowInsets.navigationBars.getBottom(this).toFloat() }
        val apercu: Float? = if (depuis == null) {
            null
        } else {
            val normal = hauteur * 0.5f
            if (hautLecture == null) {
                normal
            } else {
                maxOf(hauteur * 0.36f, normal - (hauteur - navBas - hautLecture + with(densite) { 8.dp.toPx() }))
            }
        }

        fun cible() = if (complete || apercu == null) haut else apercu
        // L'écran du Coran garde le mot touché au-dessus de l'aperçu.
        if (!recouverte) SideEffect { ZoneLecture.hautApercu = if (complete) null else apercu }
        DisposableEffect(Unit) { onDispose { ZoneLecture.hautApercu = null } }
        // La première fois, le panneau monte ; ensuite (rotation de l'écran…), il se replace sans animation.
        LaunchedEffect(hauteur, haut) {
            if (!dejaOuverte) {
                dejaOuverte = true
                decalage.animateTo(cible(), ressort)
            } else {
                decalage.snapTo(cible())
            }
        }
        // La barre de lecture apparaît ou disparaît : l'aperçu glisse à sa nouvelle place.
        LaunchedEffect(apercu) {
            if (dejaOuverte && !complete && apercu != null && decalage.targetValue != hauteur) decalage.animateTo(apercu, ressort)
        }

        fun fermer() {
            scope.launch {
                decalage.animateTo(hauteur, spring(stiffness = Spring.StiffnessMedium))
                surFermer()
            }
        }

        // Geste retour : la fiche descend en suivant le geste (retour prédictif, Android 14 et plus) ; relâcher la
        // ferme (elle finit de descendre), annuler la remet en place. Avec le bouton retour, elle descend aussitôt.
        androidx.activity.compose.PredictiveBackHandler(enabled = !recouverte) { geste ->
            val depart = decalage.value
            try {
                geste.collect { e -> decalage.snapTo(depart + (hauteur - depart) * 0.5f * e.progress) }
                fermer()
            } catch (annule: kotlin.coroutines.cancellation.CancellationException) {
                scope.launch { decalage.animateTo(cible(), ressort) }
                throw annule
            }
        }

        fun agrandir() {
            complete = true
            scope.launch { decalage.animateTo(haut, ressort) }
        }

        val ouverture = ((hauteur - decalage.value) / (hauteur - haut)).coerceIn(0f, 1f)
        val voile = remember { PlaceVoile() }
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f * ouverture))
                .onPlaced { voile.place = it }
                // Toucher à côté ferme la fiche. Depuis le Coran, en aperçu, toucher un autre mot du verset (visible
                // au-dessus) ouvre directement sa fiche, d'un seul toucher.
                .pointerInput(depuis) {
                    detectTapGestures { point ->
                        val mot = if (depuis != null && !complete && ctx.nav.stack.size == 1) {
                            voile.place?.takeIf { it.isAttached }?.localToWindow(point)?.let { ZoneLecture.motSous?.invoke(it) }
                        } else {
                            null
                        }
                        if (mot != null && mot.reference != depuis) {
                            ctx.nav.replaceTop(Screen.WordSheet(mot.wordId, mot.reference))
                        } else {
                            fermer()
                        }
                    }
                }
                // Le voile n'est pas un élément pour TalkBack : on ferme avec la poignée ou le geste retour.
                .clearAndSetSemantics { }
        )
        val etatGlisse = rememberDraggableState { d -> scope.launch { decalage.snapTo((decalage.value + d).coerceAtLeast(haut)) } }

        // Se ferme seulement si on l'a descendue au-delà de la moitié de l'écran (ou lancée fort et déjà bien descendue) :
        // un petit glissement involontaire la fait simplement remonter.
        fun relacher(vitesse: Float) {
            val pos = decalage.value
            if (apercu == null) {
                val descente = (pos - haut) / (hauteur - haut)
                if (descente > 0.5f || (vitesse > 3000f && descente > 0.2f)) {
                    fermer()
                } else {
                    scope.launch { decalage.animateTo(haut, ressort) }
                }
                return
            }
            val sousApercu = (pos - apercu) / (hauteur - apercu)
            val cible = when {
                sousApercu > 0.5f || (vitesse > 3000f && sousApercu > 0.15f) -> null
                pos >= apercu -> apercu
                vitesse < -800f -> haut
                vitesse > 800f -> apercu
                pos - haut < apercu - pos -> haut
                else -> apercu
            }
            if (cible == null) {
                fermer()
            } else {
                complete = cible == haut
                scope.launch { decalage.animateTo(cible, ressort) }
            }
        }
        // Glisser vers le bas n'importe où sur la fiche : le contenu remonte d'abord, puis le panneau descend.
        val defilementImbrique = remember(hauteur, haut, apercu) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    // Le panneau est descendu et on remonte le doigt : on remonte d'abord le panneau.
                    if (available.y < 0 && decalage.value > haut) {
                        val avant = decalage.value
                        val apres = (avant + available.y).coerceAtLeast(haut)
                        if (apres <= haut) complete = true
                        scope.launch { decalage.snapTo(apres) }
                        return Offset(0f, apres - avant)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    // Le contenu est tout en haut et on tire encore vers le bas : le panneau suit le doigt.
                    if (available.y > 0 && source == NestedScrollSource.UserInput) {
                        scope.launch { decalage.snapTo(decalage.value + available.y) }
                        return Offset(0f, available.y)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (decalage.value > haut + 1f) {
                        relacher(available.y)
                        return available
                    }
                    return Velocity.Zero
                }
            }
        }
        Column(
            Modifier
                .offset { IntOffset(0, decalage.value.roundToInt()) }
                .fillMaxWidth()
                .height(with(densite) { (hauteur - haut).toDp() })
                .frostedGlass(etatFlou, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp), opacity = OPACITE_FICHE)
                // Les touchers sur la fiche ne passent pas au voile (qui fermerait la fiche). Sans « clickable » :
                // TalkBack lit le contenu élément par élément, pas d'un seul bloc.
                .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
                .nestedScroll(defilementImbrique)
        ) {
            // Poignée : on tire vers le bas pour fermer. Pour TalkBack, un bouton « Fermer la fiche ».
            Box(
                Modifier.fillMaxWidth().height(36.dp).draggable(
                    etatGlisse,
                    Orientation.Vertical,
                    onDragStopped = { vitesse -> relacher(vitesse) }
                ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(width = 64.dp, height = 36.dp).semantics {
                        contentDescription = "Poignée de la fiche"
                        role = Role.Button
                        stateDescription = if (complete || apercu == null) "Fiche ouverte en entier" else "Aperçu"
                        onClick(label = "Fermer la fiche") {
                            fermer()
                            true
                        }
                        if (!complete && apercu != null) {
                            customActions = listOf(
                                CustomAccessibilityAction("Agrandir la fiche") {
                                    agrandir()
                                    true
                                }
                            )
                        }
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier.width(40.dp).height(5.dp).clip(CircleShape).background(
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    )
                }
            }
            // La barre du bas (Garder, Mot suivant…) se pose au-dessus de la barre de lecture si elle est là, sinon
            // au-dessus de la barre de navigation du téléphone.
            val margeBasBarre = with(densite) {
                if (hautLecture != null) (hauteur - hautLecture).toDp() + 8.dp else navBas.toDp() + 12.dp
            }
            // En aperçu, le bas du panneau est sous l'écran : la barre remonte d'autant pour rester visible, en bas.
            val remonteeBarre = { (minOf(decalage.value, apercu ?: haut) - haut).coerceAtLeast(0f) }
            // Mot suivant du verset : nouveau contenu, défilement remis en haut.
            androidx.compose.runtime.key(motId, depuis) {
                ContenuFiche(
                    motId,
                    depuis,
                    Modifier.weight(1f),
                    agrandir = ::agrandir,
                    margeBasBarre = margeBasBarre,
                    remonteeBarre = remonteeBarre
                )
            }
        }
    }
}

private class DonneesFiche(
    val sensContexte: List<ContextMeaning>,
    val formes: List<WordForm>,
    val famille: List<Word>,
    val occurrences: List<Reference>,
    /** Les versets montrés dans la fiche, chargés avec le reste : les cartes arrivent entières, rien ne saute. */
    val versets: Map<Pair<Int, Int>, Verse>
)

/**
 * Le contenu de la fiche d'un mot (cahier des charges, §7). En haut, l'essentiel pour comprendre le mot : une petite
 * ligne (d'où vient le mot, Signaler, Écouter), le mot dans une carte grise, ses morceaux, sa forme de base. Puis,
 * après « Détails », de quoi aller plus loin. En bas, une barre fixe : Garder, et Mot suivant (depuis le Coran) ou
 * Je le connais déjà (ailleurs).
 *
 * [margeBasBarre] : la place à laisser sous la barre du bas (barre de lecture, barre de navigation) ;
 * [remonteeBarre] : de combien (px) la remonter pour qu'elle reste au bas de l'écran quand la fiche est en aperçu.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContenuFiche(
    motId: Int,
    depuis: Reference? = null,
    modifier: Modifier = Modifier,
    agrandir: () -> Unit = {},
    margeBasBarre: Dp = 16.dp,
    remonteeBarre: () -> Float = { 0f }
) {
    val ctx = LocalAppContext.current
    val mot = ctx.database.word(motId) ?: return
    val cartes by ctx.progress.cards.collectAsStateWithLifecycle()
    val reglages by ctx.settings.settings.collectAsStateWithLifecycle()
    val carte = cartes[motId] ?: ReviewCard(motId)
    val traduction = reglages.translation.source
    val duVerset = chargerMotDuVerset(depuis)
    // La racine (une seule ligne de la base) arrive tout de suite : elle sert dès la ligne « Nom · racine … » du haut.
    val racine by produceState<Root?>(null, mot.rootId) {
        value = mot.rootId?.let { withContext(Dispatchers.IO) { ctx.database.root(it) } }
    }
    val donnees by produceState<DonneesFiche?>(null, motId, traduction) {
        value = withContext(Dispatchers.IO) {
            val sens = ctx.database.contextMeanings(motId)
            val occurrences = ctx.database.occurrences(motId)
            val aMontrer = (sens.mapNotNull { it.example } + occurrences.distinctBy { it.surah to it.verse }.take(3))
                .distinctBy { it.surah to it.verse }
            DonneesFiche(
                sensContexte = sens,
                formes = ctx.database.forms(motId),
                // Une seule tuile par mot de la famille (le même mot peut être compté deux fois dans le corpus).
                famille = mot.rootId?.let { r ->
                    ctx.database.family(r).filter { it.id != motId }
                        .sortedByDescending { it.occurrences }
                        .distinctBy { it.arabic to it.meaning }
                        .filter { !(it.arabic == mot.arabic && it.meaning == mot.meaning) }
                } ?: emptyList(),
                occurrences = occurrences,
                versets = aMontrer.associate { (it.surah to it.verse) to ctx.database.verse(it, traduction) }
            )
        }
    }
    val context = LocalContext.current
    val densite = LocalDensity.current
    val fondTuile = MaterialTheme.colorScheme.surfaceContainerHigh
    // La position de défilement est notée : « Revenir » (après « Ouvrir dans le Coran ») rouvre la fiche au même endroit.
    val ecran = remember(motId, depuis) { Screen.WordSheet(motId, depuis) }
    val defilement = rememberScrollState()
    val aRetablir = remember(ecran) { ctx.pendingScrollPositions.remove(ecran) }
    LaunchedEffect(ecran) { snapshotFlow { defilement.value }.collect { ctx.scrollPositions[ecran] = it } }
    DisposableEffect(ecran) { onDispose { ctx.scrollPositions.remove(ecran) } }
    LaunchedEffect(donnees != null) {
        // Une fois tout le contenu chargé (sinon la fiche est encore trop courte pour aller aussi bas).
        if (donnees != null && aRetablir != null) {
            withFrameNanos { }
            defilement.scrollTo(aRetablir)
        }
    }
    var hauteurBarre by remember { mutableStateOf(0.dp) }

    Box(modifier) {
        Column(
            Modifier
                .fillMaxSize()
                // Le clavier ne cache pas « Ma note » : la zone qui défile s'arrête au-dessus de lui.
                .imePadding()
                .verticalScroll(defilement)
                .padding(horizontal = 20.dp)
                // Rien ne finit sous la barre du bas (ni sous la barre de lecture, qu'elle laisse libre).
                .padding(bottom = hauteurBarre + 16.dp)
        ) {
            // ============================================================ l'essentiel
            if (depuis != null) {
                val nomSourate = ctx.database.surahs.getOrNull(depuis.surah - 1)?.name ?: "Sourate ${depuis.surah}"
                LigneHaut(
                    "$nomSourate · ${depuis.surah}:${depuis.verse} · mot ${depuis.position}",
                    description = "$nomSourate, verset ${depuis.verse}, mot ${depuis.position}",
                    signaler = { signalerErreur(context, ctx.database.contact, mot, depuis) }
                ) { BoutonSonDuVerset(depuis, motId) }
                CarteGrise {
                    if (duVerset != null) {
                        ContenuMotDuVerset(duVerset, mot)
                    } // Place réservée le temps de lire la sourate (déjà en mémoire : un instant), rien ne saute.
                    else {
                        Spacer(Modifier.fillMaxWidth().height(170.dp))
                    }
                }
                duVerset?.let { TuilesMorceaux(it.mot, Modifier.padding(top = 12.dp)) }
                CarteFormeDeBase(mot, carte, racine)
            } else {
                LigneHaut(
                    "${mot.occurrences} fois dans le Coran · n° ${mot.rank}",
                    description = "${mot.occurrences} fois dans le Coran, numéro ${mot.rank} des mots les plus fréquents",
                    signaler = { signalerErreur(context, ctx.database.contact, mot) }
                ) { SoundButton(motId, size = 40.dp) }
                CarteGrise { ContenuFormeSeule(mot, carte, racine) }
            }
            if (carte.alreadyKnown) {
                TexteAide(
                    "Tu as indiqué connaître ce mot : il est compté comme su et sort de ton parcours.",
                    Modifier.padding(top = 8.dp)
                )
            }
            AidesMemoire(mot)

            val d = donnees ?: return@Column

            // ============================================================ détails
            SeparateurDetails()

            // ------------------------------------------------------------ comprendre le mot (ses petits mots collés)
            duVerset?.let { v ->
                ComprendreLeMot(v.mot) {
                    TitreSection(
                        "Comprendre le mot",
                        "Les petits mots collés à ce mot (et, le, son…) : ce que chacun ajoute au sens."
                    )
                }
            }

            // ------------------------------------------------------------ sens selon le contexte
            if (d.sensContexte.size > 1) {
                TitreSection(
                    "Sens selon le contexte",
                    "Ce mot ne veut pas toujours dire la même chose : voici ses sens, avec la part des passages du Coran où il a chacun."
                )
                d.sensContexte.forEach { s ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(s.meaning.arabeIsole(), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "dans ${(s.share * 100).roundToInt()} % des cas",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    s.example?.let { ex ->
                        val pos = d.occurrences.firstOrNull { it.surah == ex.surah && it.verse == ex.verse }?.position
                        BlocVerset(
                            ex.copy(position = pos),
                            Modifier.padding(top = 6.dp, bottom = 12.dp),
                            tailleArabe = 20f,
                            verset = d.versets[ex.surah to ex.verse]?.copy(reference = ex.copy(position = pos)),
                            fond = fondTuile
                        )
                    }
                }
            }

            // ------------------------------------------------------------ ses formes
            if ((reglages.pluralsModule || reglages.formsModule) && d.formes.size > 1) {
                TitreSection("Ses formes", "Les façons dont ce mot est écrit dans le Coran, et combien de fois.")
                val ici = remember(d.formes, duVerset) { duVerset?.let { formeIci(d.formes, it.mot) } }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    d.formes.forEach { f ->
                        val estIci = f == ici
                        val forme = RoundedCornerShape(16.dp)
                        Column(
                            Modifier.clip(forme).background(fondTuile)
                                .then(if (estIci) Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurfaceVariant, forme) else Modifier)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .semantics(mergeDescendants = true) { },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ArabicText(f.form, size = 22f)
                            Text(
                                "${io.github.jibrilfr.fahimtu.ui.jeux.etiquetteForme(f.description)} · ${f.occurrences}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (estIci) Text("ce mot", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // ------------------------------------------------------------ racine et famille
            racine?.let { r ->
                TitreSection(
                    "La racine",
                    "La racine, ce sont 3 lettres (parfois 4) qui portent une idée de base. La plupart des mots arabes sont " +
                        "formés sur une racine : la connaître aide à deviner le sens des mots de la même famille."
                )
                RacineEnRonds(r)
            }
            if (d.famille.isNotEmpty()) {
                TitreSection(
                    "La famille de la racine",
                    "Les autres mots du Coran formés sur la même racine : ils partagent son idée de base. Touche un mot pour voir sa fiche."
                )
                GrilleFamille(mot, d.famille, fondTuile)
            }

            // ------------------------------------------------------------ dans le Coran
            TitreSection("Dans le Coran")
            val versets = d.occurrences.distinctBy { it.surah to it.verse }
            versets.take(3).forEach { ref ->
                BlocVerset(
                    ref,
                    Modifier.padding(bottom = 10.dp),
                    tailleArabe = 20f,
                    ouvrable = true,
                    motId = motId,
                    verset = d.versets[ref.surah to ref.verse]?.copy(reference = ref),
                    fond = fondTuile
                )
            }
            if (versets.size > 3) {
                TextButton(onClick = { ctx.nav.open(Screen.Verses(motId)) }) {
                    Text("Voir les ${versets.size} versets")
                }
            }

            // ------------------------------------------------------------ note personnelle
            // Tout en bas ; repliée en une ligne « Ajouter une note » tant qu'elle est vide.
            BlocNote(carte, agrandir) { texte ->
                val actuelle = ctx.progress.card(motId)
                val nouvelle = texte.ifBlank { null }
                if (actuelle.personalNote != nouvelle) ctx.progress.save(actuelle.copy(personalNote = nouvelle))
            }
        }

        BarreFiche(
            motId,
            carte,
            depuis,
            duVerset,
            margeBasBarre,
            Modifier.align(Alignment.BottomCenter)
                .offset { IntOffset(0, -remonteeBarre().roundToInt()) }
                .onSizeChanged { hauteurBarre = with(densite) { it.height.toDp() } }
        )
    }
}

/** Où se trouve le voile de la fiche (pour retrouver, en coordonnées de la fenêtre, l'endroit touché). */
private class PlaceVoile {
    var place: LayoutCoordinates? = null
}

// --------------------------------------------------------------------- le haut de la fiche

/**
 * La petite ligne tout en haut : à gauche, en petit et en gris, d'où vient le mot ; à droite, deux boutons ronds :
 * Signaler une erreur (contour seul) et le bouton son [son].
 */
@Composable
private fun LigneHaut(texte: String, description: String, signaler: () -> Unit, son: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            texte,
            Modifier.weight(1f).semantics { contentDescription = description },
            style = MaterialTheme.typography.labelLarge,
            color = c.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            Modifier.minimumInteractiveComponentSize().size(40.dp).clip(CircleShape)
                .border(1.dp, c.outlineVariant, CircleShape)
                .clickable(role = Role.Button, onClick = signaler),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Outlined.Flag, "Signaler une erreur", tint = c.onSurfaceVariant, modifier = Modifier.size(20.dp)) }
        son()
    }
}

/** La carte grise du haut, la seule chose encadrée : le mot étudié. */
@Composable
private fun CarteGrise(contenu: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = contenu
    )
}

/** « Nom · racine ك ت ب » (et « · 260 fois » avec [avecFois]). */
private fun ligneNature(mot: Word, racine: Root?, avecFois: Boolean): String = buildString {
    append(mot.category.label.replaceFirstChar(Char::uppercase))
    racine?.let { append(" · racine ").append(it.letters) }
    if (avecFois) append(" · ").append(mot.occurrences).append(" fois")
}.arabeIsole()

/** La prononciation de la forme de base, si elle est affichée. */
@Composable
private fun PhonetiqueBase(mot: Word) {
    val affichage = LocalDisplayOptions.current
    if (affichage.phonetics) {
        Text(
            if (affichage.academicPhonetics) mot.academicPhonetic else mot.frenchPhonetic,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/** La pastille Nouveau / En cours / Su, et la jauge de maîtrise une fois le mot commencé. */
@Composable
private fun StatutEtMaitrise(carte: ReviewCard) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatusChip(carte.status)
        if (carte.status != Status.NEW) {
            MasteryGauge(
                carte.mastery,
                Modifier.width(48.dp).semantics { contentDescription = "Maîtrise : ${(carte.mastery * 100).roundToInt()} %" }
            )
        }
    }
}

/** Carte grise d'une fiche ouverte hors du Coran : la forme de base directement. */
@Composable
private fun ContenuFormeSeule(mot: Word, carte: ReviewCard, racine: Root?) {
    ArabicText(mot.arabic, size = 52f, color = LocalAppColors.current.categoryColor(mot.category))
    PhonetiqueBase(mot)
    Spacer(Modifier.height(6.dp))
    Text(mot.meaning.arabeIsole(), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
    Text(
        ligneNature(mot, racine, avecFois = false),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 4.dp)
    )
    Spacer(Modifier.height(10.dp))
    StatutEtMaitrise(carte)
}

/**
 * La carte « Forme de base » (depuis le Coran), un bord fin sans fond : à gauche le sens et la nature, à droite
 * l'arabe et son bouton son ; dessous, où on en est avec ce mot et « Je le connais déjà ».
 */
@Composable
private fun CarteFormeDeBase(mot: Word, carte: ReviewCard, racine: Root?) {
    val ctx = LocalAppContext.current
    val c = MaterialTheme.colorScheme
    val forme = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().padding(top = 12.dp).border(1.dp, c.outlineVariant, forme)
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) { }) {
                Etiquette("Forme de base")
                Text(mot.meaning.arabeIsole(), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp))
                Text(ligneNature(mot, racine, avecFois = true), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            ArabicText(mot.arabic, size = 30f, color = LocalAppColors.current.categoryColor(mot.category), lineHeightFactor = 1.6f)
            SoundButton(mot.id, size = 40.dp)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            StatutEtMaitrise(carte)
            Spacer(Modifier.weight(1f))
            BoutonConnuPetit(carte.alreadyKnown) { ctx.basculerConnu(mot.id) }
        }
    }
}

/** « Tu connais sûrement déjà ce mot », et la note de la forme de base : du texte simple, sous les cartes. */
@Composable
private fun AidesMemoire(mot: Word) {
    mot.knownInFrench?.let {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Lightbulb, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Tu connais sûrement déjà ce mot : $it".arabeIsole(), style = MaterialTheme.typography.bodyMedium)
        }
    }
    mot.note?.let { note ->
        Text(
            note.arabeIsole(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp)
        )
    }
}

// --------------------------------------------------------------------- la barre du bas

/**
 * La barre fixe en bas de la fiche : « Garder » (bouton plein), puis, depuis le Coran, le mot précédent (petit
 * bouton) et « Mot suivant » du verset ; ailleurs, « Je le connais déjà ».
 */
@Composable
private fun BarreFiche(
    motId: Int,
    carte: ReviewCard,
    depuis: Reference?,
    duVerset: MotDuVersetCharge?,
    margeBas: Dp,
    modifier: Modifier = Modifier
) {
    val ctx = LocalAppContext.current
    val fond = MaterialTheme.colorScheme.surfaceContainer
    val marges = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    Column(modifier.fillMaxWidth()) {
        // Le contenu qui défile s'efface sous la barre au lieu d'être coupé net.
        Spacer(Modifier.fillMaxWidth().height(20.dp).background(Brush.verticalGradient(listOf(fond.copy(alpha = 0f), fond))))
        Row(
            Modifier.fillMaxWidth().background(fond)
                .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = margeBas)
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val repere = rememberPositionMarker()
            Button(
                onClick = { ctx.keepWord(motId, repere.center) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentPadding = marges
            ) {
                KeepIcon(carte.kept, null, Modifier.size(18.dp), marker = repere)
                Spacer(Modifier.width(6.dp))
                Text(if (carte.kept) "Gardé" else "Garder", textAlign = TextAlign.Center)
            }
            if (depuis != null) {
                val precedent = duVerset?.precedent
                val suivant = duVerset?.suivant
                OutlinedIconButton(
                    onClick = { precedent?.let { ctx.nav.replaceTop(Screen.WordSheet(it.wordId, it.reference)) } },
                    enabled = precedent != null
                ) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Mot précédent") }
                FilledTonalButton(
                    onClick = { suivant?.let { ctx.nav.replaceTop(Screen.WordSheet(it.wordId, it.reference)) } },
                    enabled = suivant != null,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = marges
                ) {
                    Text("Mot suivant", textAlign = TextAlign.Center)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(20.dp))
                }
            } else {
                BoutonConnu(carte.alreadyKnown, Modifier.weight(1.4f).fillMaxHeight(), marges) { ctx.basculerConnu(motId) }
            }
        }
    }
}

/**
 * « Je le connais déjà » (ou « Remettre à apprendre »), avec un message et « Annuler ». « Annuler » ne remet que
 * ce choix : une note écrite entre-temps, ou un « Garder », restent tels quels.
 */
private fun AppContext.basculerConnu(motId: Int) {
    val avant = progress.card(motId).alreadyKnown
    progress.save(progress.card(motId).copy(alreadyKnown = !avant))
    showMessage(if (avant) "Remis dans le parcours" else "Marqué comme su") {
        progress.save(progress.card(motId).copy(alreadyKnown = avant))
    }
}

/**
 * « Je le connais déjà » : un bouton qui bascule. Le libellé dit toujours ce que fait le bouton ; quand le mot est
 * marqué comme connu, le bouton se remplit (coche pleine) et une ligne le rappelle sous les cartes du haut.
 */
@Composable
private fun BoutonConnu(connu: Boolean, modifier: Modifier = Modifier, marges: PaddingValues, basculer: () -> Unit) {
    val etat = Modifier.semantics { stateDescription = if (connu) "Marqué comme connu" else "Pas marqué comme connu" }
    if (connu) {
        val succes = LocalAppColors.current.success
        FilledTonalButton(
            onClick = basculer,
            modifier = modifier.then(etat),
            contentPadding = marges,
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = succes.copy(alpha = 0.18f), contentColor = succes)
        ) {
            Icon(Icons.Rounded.CheckCircle, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Remettre à apprendre", textAlign = TextAlign.Center)
        }
    } else {
        OutlinedButton(onClick = basculer, modifier = modifier.then(etat), contentPadding = marges) {
            Icon(Icons.Rounded.CheckCircleOutline, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Je le connais déjà", textAlign = TextAlign.Center)
        }
    }
}

/** La petite version de « Je le connais déjà », dans la carte « Forme de base ». */
@Composable
private fun BoutonConnuPetit(connu: Boolean, basculer: () -> Unit) {
    val couleur = if (connu) LocalAppColors.current.success else MaterialTheme.colorScheme.primary
    TextButton(
        onClick = basculer,
        modifier = Modifier.semantics { stateDescription = if (connu) "Marqué comme connu" else "Pas marqué comme connu" },
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = couleur)
    ) {
        Icon(if (connu) Icons.Rounded.CheckCircle else Icons.Rounded.CheckCircleOutline, null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(if (connu) "Remettre à apprendre" else "Je le connais déjà")
    }
}

// --------------------------------------------------------------------- les détails

/** Une petite étiquette en majuscules grises (« FORME DE BASE »). TalkBack la lit normalement. */
@Composable
private fun Etiquette(texte: String, modifier: Modifier = Modifier) {
    Text(
        texte.uppercase(Locale.FRENCH),
        modifier.semantics { contentDescription = texte },
        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.2.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** La séparation « DÉTAILS » : une ligne fine avec le mot au milieu. */
@Composable
private fun SeparateurDetails() {
    val ligne = MaterialTheme.colorScheme.outlineVariant
    Row(Modifier.fillMaxWidth().padding(top = 32.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), color = ligne)
        Text(
            "DÉTAILS",
            Modifier.padding(horizontal = 12.dp).semantics {
                heading()
                contentDescription = "Détails"
            },
            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HorizontalDivider(Modifier.weight(1f), color = ligne)
    }
}

/** Un titre de section des détails, en petites majuscules grises, avec une petite aide « ? » s'il y a une [aide]. */
@Composable
private fun TitreSection(titre: String, aide: String? = null) {
    var ouverte by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 4.dp).heightIn(min = 36.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Etiquette(titre, Modifier.weight(1f, fill = false).semantics { heading() })
        if (aide != null) BoutonAide(ouverte, "C'est quoi, « $titre » ?") { ouverte = !ouverte }
    }
    if (aide != null) AnimatedVisibility(ouverte) { TexteAide(aide, Modifier.padding(bottom = 8.dp)) }
}

@Composable
private fun BoutonAide(ouverte: Boolean, description: String, basculer: () -> Unit) {
    IconButton(
        onClick = basculer,
        modifier = Modifier.size(36.dp).semantics {
            stateDescription = if (ouverte) "Explication affichée" else "Explication masquée"
        }
    ) {
        Icon(
            Icons.AutoMirrored.Rounded.HelpOutline,
            description,
            Modifier.size(18.dp),
            tint = if (ouverte) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TexteAide(texte: String, modifier: Modifier = Modifier, centre: Boolean = false) {
    Text(
        texte,
        modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = if (centre) TextAlign.Center else TextAlign.Start
    )
}

/** Les lettres de la racine dans des ronds reliés (la première à droite, comme on lit l'arabe), et son idée. */
@Composable
private fun RacineEnRonds(r: Root) {
    val c = MaterialTheme.colorScheme
    val echelle = LocalDisplayOptions.current.arabicScale
    val lettres = r.letters.split(' ').filter { it.isNotBlank() }
    val diametre = (52 * echelle).dp
    Column(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            lettres.asReversed().forEachIndexed { i, l ->
                if (i > 0) Box(Modifier.width(14.dp).height(1.5.dp).background(c.outlineVariant))
                Box(
                    Modifier.size(diametre).clip(CircleShape).border(1.5.dp, c.outline, CircleShape),
                    contentAlignment = Alignment.Center
                ) { ArabicText(l, size = 26f, lineHeightFactor = 1.3f) }
            }
        }
        r.meaning?.takeIf { it.isNotBlank() }?.let { sens ->
            Text(
                sens.arabeIsole(),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

/** La famille de la racine en grille de 3, « ce mot » à sa place, entouré ; on touche un autre mot pour sa fiche. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GrilleFamille(mot: Word, famille: List<Word>, fondCarte: Color) {
    val ctx = LocalAppContext.current
    val couleurs = LocalAppColors.current
    val max = 24
    val tuiles = (famille.take(max - 1) + mot).sortedByDescending { it.occurrences }
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = 3
    ) {
        tuiles.forEach { m ->
            val c = couleurs.categoryColor(m.category)
            val ceMot = m.id == mot.id
            val forme = RoundedCornerShape(16.dp)
            // En clair, la teinte de la nature (bleu, violet…) posée seule sur le crème donnait un gris froid :
            // on la pose sur le fond des tuiles, comme une légère touche de couleur.
            val fond = if (couleurs.isDark) c.copy(alpha = 0.12f) else c.copy(alpha = 0.10f).compositeOver(fondCarte)
            Column(
                Modifier.weight(1f).fillMaxRowHeight().clip(forme).background(fond)
                    .then(
                        if (ceMot) {
                            Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurfaceVariant, forme)
                        } else {
                            Modifier.clickable(onClickLabel = "Voir la fiche") { ctx.nav.open(Screen.WordSheet(m.id)) }
                        }
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ArabicText(m.arabic, size = 22f, color = c)
                Text(
                    m.meaning.arabeIsole(),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    if (ceMot) "ce mot" else "${m.occurrences} fois",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        // La dernière ligne garde des cases de même largeur.
        repeat((3 - tuiles.size % 3) % 3) { Spacer(Modifier.weight(1f)) }
    }
    if (famille.size > max - 1) {
        Text(
            "… et ${famille.size - (max - 1)} autres",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 6.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private val SIGNES = Regex("[ً-ٰٟۖ-ۭـ]")

private fun sansSignes(s: String) = SIGNES.replace(s, "").replace('ٱ', 'ا')

private fun sansVoyelleFinale(s: String) = s.trimEnd { it in 'ً'..'ْ' }

/**
 * La forme (de « Ses formes ») qu'a le mot dans ce verset : le mot sans ses préfixes (avec ou sans ses pronoms
 * collés), comparé d'abord tel quel, puis sans sa voyelle finale, puis sans aucun signe. Null si rien ne correspond.
 */
private fun formeIci(formes: List<WordForm>, mot: QuranWord): WordForm? {
    val base = mot.parts.filter { it.role == "mot" }.joinToString("") { it.form }
    val avecSuffixes = mot.parts.filter { it.role != "prefixe" }.joinToString("") { it.form }
    val candidats = listOf(avecSuffixes, base).filter { it.isNotEmpty() }.distinct()
    val comparaisons = listOf<(String) -> String>({ it }, ::sansVoyelleFinale, ::sansSignes)
    for (normaliser in comparaisons) {
        for (c in candidats) formes.firstOrNull { normaliser(it.form) == normaliser(c) }?.let { return it }
    }
    return null
}

/**
 * « Ma note » : repliée en une ligne « Ajouter une note » tant qu'elle est vide. La toucher ouvre le champ,
 * prêt à écrire (la fiche s'ouvre alors en entier, voir [NotePerso]).
 */
@Composable
private fun BlocNote(carte: ReviewCard, agrandir: () -> Unit, enregistrer: (String) -> Unit) {
    var ouverte by remember(carte.wordId) { mutableStateOf(!carte.personalNote.isNullOrBlank()) }
    var demandee by remember(carte.wordId) { mutableStateOf(false) }
    if (!ouverte) {
        TextButton(onClick = {
            demandee = true
            ouverte = true
        }, modifier = Modifier.padding(top = 16.dp)) {
            Icon(Icons.Rounded.EditNote, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Ajouter une note")
        }
    } else {
        TitreSection("Ma note")
        NotePerso(carte, surFocus = agrandir, focusAuDepart = demandee, enregistrer = enregistrer)
    }
}

/** Un aide-mémoire mis en avant (carte d'un mot en séance) : une ampoule et une phrase sur fond coloré. */
@Composable
fun AideMemoire(texte: String) {
    Spacer(Modifier.height(12.dp))
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.tertiaryContainer).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Lightbulb, null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(texte.arabeIsole(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
    }
}

/**
 * La note personnelle. Elle s'enregistre une fois la frappe arrêtée (pas à chaque lettre), en quittant le champ et
 * en fermant la fiche. Quand on la touche, la fiche s'ouvre en entier et le champ reste au-dessus du clavier.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NotePerso(carte: ReviewCard, surFocus: () -> Unit, focusAuDepart: Boolean = false, enregistrer: (String) -> Unit) {
    var texte by remember(carte.wordId) { mutableStateOf(carte.personalNote ?: "") }
    var focalise by remember { mutableStateOf(false) }
    val versLaVue = remember { BringIntoViewRequester() }
    val demandeFocus = remember { FocusRequester() }
    // Ouverte par « Ajouter une note » : on peut écrire tout de suite.
    LaunchedEffect(Unit) { if (focusAuDepart) demandeFocus.requestFocus() }
    val enregistrerMaj by rememberUpdatedState(enregistrer)
    val texteMaj by rememberUpdatedState(texte)
    // Pendant que le clavier monte, on garde le champ visible.
    val clavier = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(focalise, clavier) {
        if (focalise) {
            delay(80)
            versLaVue.bringIntoView()
        }
    }
    LaunchedEffect(texte) {
        delay(800)
        enregistrerMaj(texte)
    }
    DisposableEffect(carte.wordId) { onDispose { enregistrerMaj(texteMaj) } }
    OutlinedTextField(
        value = texte,
        onValueChange = { texte = it },
        modifier = Modifier.fillMaxWidth().bringIntoViewRequester(versLaVue).focusRequester(demandeFocus).onFocusChanged {
            if (it.isFocused && !focalise) surFocus()
            if (!it.isFocused && focalise) enregistrerMaj(texte)
            focalise = it.isFocused
        },
        placeholder = { Text("Une astuce pour t'en souvenir…") },
        shape = RoundedCornerShape(16.dp)
    )
}

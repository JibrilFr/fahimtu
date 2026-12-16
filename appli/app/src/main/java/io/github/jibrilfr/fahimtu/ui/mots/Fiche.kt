package io.github.jibrilfr.fahimtu.ui.mots

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.HazeState
import io.github.jibrilfr.fahimtu.donnees.Forme
import io.github.jibrilfr.fahimtu.donnees.Mot
import io.github.jibrilfr.fahimtu.donnees.Racine
import io.github.jibrilfr.fahimtu.donnees.Reference
import io.github.jibrilfr.fahimtu.donnees.SensContexte
import io.github.jibrilfr.fahimtu.donnees.Statut
import io.github.jibrilfr.fahimtu.donnees.Verset
import io.github.jibrilfr.fahimtu.revision.Carte
import io.github.jibrilfr.fahimtu.ui.Contexte
import io.github.jibrilfr.fahimtu.ui.Ecran
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.JaugeMaitrise
import io.github.jibrilfr.fahimtu.ui.composants.LocalMargeBas
import io.github.jibrilfr.fahimtu.ui.composants.PastilleStatut
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.composants.TitreBloc
import io.github.jibrilfr.fahimtu.ui.composants.verre
import io.github.jibrilfr.fahimtu.ui.coran.ZoneLecture
import io.github.jibrilfr.fahimtu.ui.theme.LocalCouleurs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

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
fun PanneauFiche(
    motId: Int,
    depuis: Reference?,
    etatFlou: HazeState?,
    recouverte: Boolean = false,
    surFermer: () -> Unit,
) {
    val ctx = LocalContexte.current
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
        // Pendant une récitation, l'aperçu remonte de la place de la barre de lecture : « Garder » et « Écouter ici »
        // restent au-dessus d'elle au lieu de finir dessous (sans descendre sous le tiers de l'écran).
        val hautLecture = ZoneLecture.hautBarre
        val navBas = with(densite) { WindowInsets.navigationBars.getBottom(this).toFloat() }
        val apercu: Float? = if (depuis == null) null else {
            val normal = hauteur * 0.5f
            if (hautLecture == null) normal
            else maxOf(hauteur * 0.36f, normal - (hauteur - navBas - hautLecture + with(densite) { 8.dp.toPx() }))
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
                        val mot = if (depuis != null && !complete && ctx.nav.pile.size == 1) {
                            voile.place?.takeIf { it.isAttached }?.localToWindow(point)?.let { ZoneLecture.motSous?.invoke(it) }
                        } else null
                        if (mot != null && mot.reference != depuis) ctx.nav.remplacer(Ecran.Fiche(mot.motId, mot.reference))
                        else fermer()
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
                if (descente > 0.5f || (vitesse > 3000f && descente > 0.2f)) fermer()
                else scope.launch { decalage.animateTo(haut, ressort) }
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
            if (cible == null) fermer() else {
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
                .verre(etatFlou, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp), opacite = OPACITE_FICHE)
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
                    onDragStopped = { vitesse -> relacher(vitesse) },
                ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(width = 64.dp, height = 36.dp).semantics {
                        contentDescription = "Poignée de la fiche"
                        role = Role.Button
                        stateDescription = if (complete || apercu == null) "Fiche ouverte en entier" else "Aperçu"
                        onClick(label = "Fermer la fiche") { fermer(); true }
                        if (!complete && apercu != null) {
                            customActions = listOf(CustomAccessibilityAction("Agrandir la fiche") { agrandir(); true })
                        }
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.width(40.dp).height(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)))
                }
            }
            // Mot suivant du verset : nouveau contenu, défilement remis en haut.
            androidx.compose.runtime.key(motId, depuis) { ContenuFiche(motId, depuis, Modifier.weight(1f), agrandir = ::agrandir) }
        }
    }
}

private class DonneesFiche(
    val sensContexte: List<SensContexte>,
    val formes: List<Forme>,
    val racine: Racine?,
    val famille: List<Mot>,
    val occurrences: List<Reference>,
    /** Les versets montrés dans la fiche, chargés avec le reste : les cartes arrivent entières, rien ne saute. */
    val versets: Map<Pair<Int, Int>, Verset>,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContenuFiche(motId: Int, depuis: Reference? = null, modifier: Modifier = Modifier, agrandir: () -> Unit = {}) {
    val ctx = LocalContexte.current
    val mot = ctx.base.mot(motId) ?: return
    val cartes by ctx.progression.cartes.collectAsStateWithLifecycle()
    val reglages by ctx.reglages.reglages.collectAsStateWithLifecycle()
    val carte = cartes[motId] ?: Carte(motId)
    val couleurNature = LocalCouleurs.current.nature(mot.categorie)
    val traduction = reglages.traduction.source
    val donnees by produceState<DonneesFiche?>(null, motId, traduction) {
        value = withContext(Dispatchers.IO) {
            val sens = ctx.base.sensContexte(motId)
            val occurrences = ctx.base.occurrences(motId)
            val aMontrer = (sens.mapNotNull { it.exemple } + occurrences.distinctBy { it.sourate to it.verset }.take(3))
                .distinctBy { it.sourate to it.verset }
            DonneesFiche(
                sensContexte = sens,
                formes = ctx.base.formes(motId),
                racine = mot.racineId?.let { ctx.base.racine(it) },
                // Une seule tuile par mot de la famille (le même mot peut être compté deux fois dans le corpus).
                famille = mot.racineId?.let { r ->
                    ctx.base.famille(r).filter { it.id != motId }
                        .sortedByDescending { it.occurrences }
                        .distinctBy { it.arabe to it.sens }
                        .filter { !(it.arabe == mot.arabe && it.sens == mot.sens) }
                } ?: emptyList(),
                occurrences = occurrences,
                versets = aMontrer.associate { (it.sourate to it.verset) to ctx.base.verset(it, traduction) },
            )
        }
    }
    val context = LocalContext.current
    val fondCarte = MaterialTheme.colorScheme.surfaceContainerHighest
    // La position de défilement est notée : « Revenir » (après « Ouvrir dans le Coran ») rouvre la fiche au même endroit.
    val ecran = remember(motId, depuis) { Ecran.Fiche(motId, depuis) }
    val defilement = rememberScrollState()
    val aRetablir = remember(ecran) { ctx.defilementsARetablir.remove(ecran) }
    LaunchedEffect(ecran) { snapshotFlow { defilement.value }.collect { ctx.defilements[ecran] = it } }
    DisposableEffect(ecran) { onDispose { ctx.defilements.remove(ecran) } }
    LaunchedEffect(donnees != null) {
        // Une fois tout le contenu chargé (sinon la fiche est encore trop courte pour aller aussi bas).
        if (donnees != null && aRetablir != null) {
            withFrameNanos { }
            defilement.scrollTo(aRetablir)
        }
    }

    Column(
        modifier
            // Le clavier ne cache pas « Ma note » : la zone qui défile s'arrête au-dessus de lui.
            .imePadding()
            .verticalScroll(defilement)
            .padding(horizontal = 20.dp)
            // Rien ne finit sous la barre de lecture (la coque la garde au-dessus de la fiche).
            .padding(bottom = LocalMargeBas.current)
    ) {
        // ---------------------------------------------------------------- le mot tel qu'il est écrit dans le verset
        if (depuis != null) {
            io.github.jibrilfr.fahimtu.ui.coran.BlocMotDuVerset(depuis)
            TitreBloc("Forme de base", Modifier.semantics { heading() })
        }
        // ---------------------------------------------------------------- forme de base
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            TexteArabe(mot.arabe, taille = 52f, couleur = couleurNature)
            // La prononciation, et le bouton son à côté (depuis le Coran : le son de la forme de base, différent du mot
            // du verset). Ailleurs, le son est dans la rangée des actions, juste en dessous.
            io.github.jibrilfr.fahimtu.ui.composants.Prononciation(mot, son = depuis != null)
            Spacer(Modifier.height(8.dp))
            Text(
                mot.sens, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            var aideStatut by remember { mutableStateOf(false) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    mot.categorie.libelle,
                    Modifier.clip(CircleShape).background(couleurNature.copy(alpha = 0.16f)).padding(horizontal = 10.dp, vertical = 3.dp),
                    color = couleurNature, style = MaterialTheme.typography.labelMedium,
                )
                PastilleStatut(carte.statut)
                if (carte.statut != Statut.NOUVEAU) {
                    JaugeMaitrise(
                        carte.maitrise,
                        Modifier.width(48.dp).semantics { contentDescription = "Maîtrise : ${(carte.maitrise * 100).roundToInt()} %" },
                    )
                }
                BoutonAide(aideStatut, "Que veulent dire ces pastilles ?") { aideStatut = !aideStatut }
            }
            AnimatedVisibility(aideStatut) {
                TexteAide(
                    "La couleur dit la nature du mot (nom, verbe…). « Nouveau », « En cours » ou « Su » : où tu en es " +
                        "avec ce mot. La jauge montre ta maîtrise : elle se remplit à chaque bonne réponse en révision.",
                    Modifier.padding(top = 6.dp),
                    centre = true,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "${mot.occurrences} fois dans le Coran · n° ${mot.rang} des plus fréquents",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        // ---------------------------------------------------------------- actions
        // Depuis le Coran, la rangée des actions est en haut, sous le mot du verset (même rangée, même ordre).
        if (depuis == null) {
            ActionsFiche(motId, Modifier.padding(top = 16.dp)) {
                io.github.jibrilfr.fahimtu.ui.composants.BoutonSon(motId, taille = 40.dp)
            }
        }

        // ---------------------------------------------------------------- aides-mémoire
        mot.dejaConnuFr?.let { AideMemoire("Tu connais sûrement déjà ce mot : $it") }
        mot.note?.let { note ->
            Spacer(Modifier.height(12.dp))
            Text(note.arabeIsole(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // ---------------------------------------------------------------- note personnelle
        // Juste après le sens et les boutons, avant les versets ; repliée en une ligne tant qu'elle est vide.
        BlocNote(carte, agrandir) { texte ->
            val actuelle = ctx.progression.carte(motId)
            val nouvelle = texte.ifBlank { null }
            if (actuelle.notePerso != nouvelle) ctx.progression.enregistrer(actuelle.copy(notePerso = nouvelle))
        }

        val d = donnees ?: return@Column

        // ---------------------------------------------------------------- sens selon le contexte
        if (d.sensContexte.size > 1) {
            TitreAvecAide(
                "Sens selon le contexte",
                "Ce mot ne veut pas toujours dire la même chose : voici ses sens, avec la part des passages du Coran où il a chacun.",
            )
            d.sensContexte.forEach { s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.sens.arabeIsole(), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Text("dans ${(s.part * 100).roundToInt()} % des cas", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                s.exemple?.let { ex ->
                    val pos = d.occurrences.firstOrNull { it.sourate == ex.sourate && it.verset == ex.verset }?.position
                    BlocVerset(ex.copy(position = pos), Modifier.padding(top = 6.dp, bottom = 12.dp), tailleArabe = 20f,
                        verset = d.versets[ex.sourate to ex.verset]?.copy(reference = ex.copy(position = pos)), fond = fondCarte)
                }
            }
        }

        // ---------------------------------------------------------------- formes rencontrées
        if ((reglages.modulePluriels || reglages.moduleFormes) && d.formes.size > 1) {
            TitreAvecAide("Formes rencontrées", "Les façons dont ce mot est écrit dans le Coran, et combien de fois.")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                d.formes.forEach { f ->
                    Column(
                        Modifier.clip(RoundedCornerShape(16.dp)).background(fondCarte)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .semantics(mergeDescendants = true) { },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        TexteArabe(f.forme, taille = 22f)
                        Text("${io.github.jibrilfr.fahimtu.ui.jeux.etiquetteForme(f.description)} · ${f.occurrences}", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // ---------------------------------------------------------------- racine et famille
        d.racine?.let { r ->
            TitreAvecAide(
                "Racine",
                "La racine, ce sont 3 lettres (parfois 4) qui portent une idée de base. La plupart des mots arabes sont " +
                    "formés sur une racine : la connaître aide à deviner le sens des mots de la même famille.",
            )
            // Les lettres et leur idée, serrées dans une même tuile et centrées l'une sur l'autre : plus de grand vide
            // (ni de texte vide quand la racine n'a pas de sens noté).
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(fondCarte)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .semantics(mergeDescendants = true) { },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TexteArabe(r.lettres, taille = 28f, couleur = MaterialTheme.colorScheme.primary, interligne = 1.3f)
                r.sens?.takeIf { it.isNotBlank() }?.let { sens ->
                    Spacer(Modifier.width(16.dp))
                    Text(sens.arabeIsole(), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                }
            }
            if (d.famille.isNotEmpty()) {
                TitreAvecAide(
                    "Famille de la racine",
                    "Les autres mots du Coran formés sur la même racine : ils partagent son idée de base. Touche un mot pour voir sa fiche.",
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val couleurs = LocalCouleurs.current
                    d.famille.take(24).forEach { m ->
                        val c = couleurs.nature(m.categorie)
                        // En clair, la teinte de la nature (bleu, violet…) posée seule sur le crème donnait un gris froid :
                        // on la pose sur le fond chaud des autres cartes de la fiche, comme une légère touche de couleur.
                        val fondTuile = if (couleurs.sombre) c.copy(alpha = 0.12f) else c.copy(alpha = 0.10f).compositeOver(fondCarte)
                        Column(
                            Modifier.widthIn(max = 168.dp).clip(RoundedCornerShape(16.dp)).background(fondTuile)
                                .clickable(onClickLabel = "Voir la fiche") { ctx.nav.ouvrir(Ecran.Fiche(m.id)) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            TexteArabe(m.arabe, taille = 22f, couleur = c)
                            Text(m.sens, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center)
                            Text("${m.occurrences} fois", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (d.famille.size > 24) Text("… et ${d.famille.size - 24} autres", style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // ---------------------------------------------------------------- dans le Coran
        TitreBloc("Dans le Coran", Modifier.semantics { heading() })
        val versets = d.occurrences.distinctBy { it.sourate to it.verset }
        versets.take(3).forEach { ref ->
            BlocVerset(ref, Modifier.padding(bottom = 10.dp), tailleArabe = 20f, ouvrable = true, motId = motId,
                verset = d.versets[ref.sourate to ref.verset]?.copy(reference = ref), fond = fondCarte)
        }
        if (versets.size > 3) {
            TextButton(onClick = { ctx.nav.ouvrir(Ecran.Versets(motId)) }) {
                Text("Voir les ${versets.size} versets")
            }
        }

        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { signalerErreur(context, ctx.base.contact, mot, depuis) }) {
            Icon(Icons.Rounded.Flag, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Signaler une erreur")
        }
    }
}

/** Où se trouve le voile de la fiche (pour retrouver, en coordonnées de la fenêtre, l'endroit touché). */
private class PlaceVoile {
    var place: LayoutCoordinates? = null
}

/**
 * Les actions sur le mot, dans la même rangée et le même ordre qu'on vienne du Coran ou de la liste des mots :
 * Garder, Je le connais déjà, puis le bouton son [ecouter] (le mot tel qu'il est dans le verset depuis le Coran,
 * sa forme de base ailleurs). Les boutons gardent la même hauteur, même quand un libellé passe sur deux lignes.
 */
@Composable
fun ActionsFiche(motId: Int, modifier: Modifier = Modifier, ecouter: @Composable () -> Unit) {
    val ctx = LocalContexte.current
    val cartes by ctx.progression.cartes.collectAsStateWithLifecycle()
    val carte = cartes[motId] ?: Carte(motId)
    val marges = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val repere = io.github.jibrilfr.fahimtu.ui.composants.rememberRepere()
            FilledTonalButton(
                onClick = { ctx.garder(motId, repere.centre) }, modifier = Modifier.weight(1f).fillMaxHeight(), contentPadding = marges,
            ) {
                io.github.jibrilfr.fahimtu.ui.composants.IconeGarder(carte.garde, null, Modifier.size(18.dp), repere = repere)
                Spacer(Modifier.width(6.dp))
                Text(if (carte.garde) "Gardé" else "Garder", textAlign = TextAlign.Center)
            }
            BoutonConnu(carte.connu, Modifier.weight(1.5f).fillMaxHeight(), marges) { ctx.basculerConnu(motId) }
            ecouter()
        }
        if (carte.connu) {
            TexteAide("Tu as indiqué connaître ce mot : il est compté comme su et sort de ton parcours.", Modifier.padding(top = 6.dp))
        }
    }
}

/**
 * « Je le connais déjà » (ou « Remettre à apprendre »), avec un message et « Annuler ». « Annuler » ne remet que
 * ce choix : une note écrite entre-temps, ou un « Garder », restent tels quels.
 */
private fun Contexte.basculerConnu(motId: Int) {
    val avant = progression.carte(motId).connu
    progression.enregistrer(progression.carte(motId).copy(connu = !avant))
    message(if (avant) "Remis dans le parcours" else "Marqué comme su") {
        progression.enregistrer(progression.carte(motId).copy(connu = avant))
    }
}

/**
 * « Ma note » : repliée en une ligne « Ajouter une note » tant qu'elle est vide. La toucher ouvre le champ,
 * prêt à écrire (la fiche s'ouvre alors en entier, voir [NotePerso]).
 */
@Composable
private fun BlocNote(carte: Carte, agrandir: () -> Unit, enregistrer: (String) -> Unit) {
    var ouverte by remember(carte.motId) { mutableStateOf(!carte.notePerso.isNullOrBlank()) }
    var demandee by remember(carte.motId) { mutableStateOf(false) }
    if (!ouverte) {
        TextButton(onClick = { demandee = true; ouverte = true }, modifier = Modifier.padding(top = 8.dp)) {
            Icon(Icons.Rounded.EditNote, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Ajouter une note")
        }
    } else {
        TitreBloc("Ma note", Modifier.semantics { heading() })
        NotePerso(carte, surFocus = agrandir, focusAuDepart = demandee, enregistrer = enregistrer)
    }
}

/**
 * « Je le connais déjà » : un bouton qui bascule. Le libellé dit toujours ce que fait le bouton ; quand le mot est
 * marqué comme connu, le bouton se remplit (coche pleine) et une ligne en dessous le rappelle.
 */
@Composable
private fun BoutonConnu(connu: Boolean, modifier: Modifier, marges: PaddingValues, basculer: () -> Unit) {
    val etat = Modifier.semantics { stateDescription = if (connu) "Marqué comme connu" else "Pas marqué comme connu" }
    if (connu) {
        val succes = LocalCouleurs.current.succes
        FilledTonalButton(
            onClick = basculer, modifier = modifier.then(etat), contentPadding = marges,
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = succes.copy(alpha = 0.18f), contentColor = succes),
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

/** Un titre de bloc avec une petite aide « ? » qui déplie une phrase d'explication. */
@Composable
private fun TitreAvecAide(titre: String, aide: String) {
    var ouverte by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        TitreBloc(titre, Modifier.weight(1f, fill = false).semantics { heading() })
        Box(Modifier.padding(top = 12.dp)) { BoutonAide(ouverte, "C'est quoi, « $titre » ?") { ouverte = !ouverte } }
    }
    AnimatedVisibility(ouverte) { TexteAide(aide, Modifier.padding(bottom = 8.dp)) }
}

@Composable
private fun BoutonAide(ouverte: Boolean, description: String, basculer: () -> Unit) {
    IconButton(onClick = basculer, modifier = Modifier.size(36.dp).semantics {
        stateDescription = if (ouverte) "Explication affichée" else "Explication masquée"
    }) {
        Icon(
            Icons.AutoMirrored.Rounded.HelpOutline, description, Modifier.size(18.dp),
            tint = if (ouverte) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TexteAide(texte: String, modifier: Modifier = Modifier, centre: Boolean = false) {
    Text(
        texte, modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = if (centre) TextAlign.Center else TextAlign.Start,
    )
}

@Composable
fun AideMemoire(texte: String) {
    Spacer(Modifier.height(12.dp))
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.tertiaryContainer).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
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
private fun NotePerso(carte: Carte, surFocus: () -> Unit, focusAuDepart: Boolean = false, enregistrer: (String) -> Unit) {
    var texte by remember(carte.motId) { mutableStateOf(carte.notePerso ?: "") }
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
    DisposableEffect(carte.motId) { onDispose { enregistrerMaj(texteMaj) } }
    OutlinedTextField(
        value = texte,
        onValueChange = { texte = it },
        modifier = Modifier.fillMaxWidth().bringIntoViewRequester(versLaVue).focusRequester(demandeFocus).onFocusChanged {
            if (it.isFocused && !focalise) surFocus()
            if (!it.isFocused && focalise) enregistrerMaj(texte)
            focalise = it.isFocused
        },
        placeholder = { Text("Une astuce pour t'en souvenir…") },
        shape = RoundedCornerShape(16.dp),
    )
}

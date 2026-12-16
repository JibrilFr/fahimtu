package io.github.jibrilfr.fahimtu.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import io.github.jibrilfr.fahimtu.ui.composants.verre
import kotlinx.coroutines.delay

/**
 * Barre du bas flottante, en pilule de verre dépoli, avec une capsule sous l'onglet actif (cahier des charges, §12).
 * Seul l'onglet actif affiche son nom.
 *
 * - La taille de chaque onglet est calculée d'avance (icône, plus le nom pour l'onglet actif) : la capsule va
 *   directement à sa position et à sa taille finales, en même temps que les onglets, sans rebond.
 * - Comme la barre « Liquid Glass » d'iOS, on peut poser le doigt n'importe où sur la barre et glisser :
 *   la capsule se soulève, suit le doigt, et se pose sur l'onglet lâché, qui s'ouvre.
 */
@Composable
fun BarreFlottante(
    onglets: List<Onglet>,
    choisi: Onglet,
    surChoix: (Onglet) -> Unit,
    etatFlou: HazeState,
    badgeMots: Int,
    modifier: Modifier = Modifier,
) {
    val densite = LocalDensity.current
    val retour = LocalHapticFeedback.current
    val mesureur = rememberTextMeasurer()
    val styleNom = MaterialTheme.typography.labelLarge
    val largeursNoms = remember(onglets, styleNom, densite) {
        onglets.associateWith { with(densite) { mesureur.measure(it.libelle, styleNom).size.width.toDp() } }
    }
    // Avec 5 onglets, la barre doit tenir dans l'écran même avec le nom le plus long (« Alphabet ») :
    // les marges des onglets se resserrent si besoin.
    val ecran = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp
    val dispo = ecran - 32.dp - 12.dp - 2.dp
    val nomLePlusLong = largeursNoms.values.maxOrNull() ?: 0.dp
    val marge = ((dispo - ICONE * onglets.size - ECART - nomLePlusLong - ESPACE * (onglets.size - 1)) / (2 * onglets.size))
        .coerceIn(6.dp, MARGE)
    fun largeur(o: Onglet, actif: Boolean): Dp = marge * 2 + ICONE + if (actif) ECART + (largeursNoms[o] ?: 0.dp) else 0.dp
    fun debut(o: Onglet, actifEnCours: Onglet): Dp =
        onglets.takeWhile { it != o }.fold(0.dp) { acc, it -> acc + largeur(it, it == actifEnCours) + ESPACE }

    // Doigt posé sur la barre : position horizontale du doigt (null quand on ne glisse pas).
    var doigt by remember { mutableStateOf<Dp?>(null) }
    var survole by remember { mutableStateOf<Onglet?>(null) }
    fun ongletSous(x: Dp): Onglet =
        onglets.firstOrNull { x < debut(it, choisi) + largeur(it, it == choisi) + ESPACE / 2 } ?: onglets.last()

    val largeurTotale = onglets.fold(0.dp) { acc, o -> acc + largeur(o, o == choisi) } + ESPACE * (onglets.size - 1)
    val d = doigt
    val cibleX = if (d != null) (d - LOUPE / 2).coerceIn(0.dp, largeurTotale - LOUPE) else debut(choisi, choisi)
    val cibleLargeur = if (d != null) LOUPE else largeur(choisi, true)
    // Sans rebond : amortissement critique. Pendant le glissement, la capsule colle au doigt.
    val doux = spring<Dp>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    val colle = spring<Dp>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
    // La capsule « pressée » : le bord qui part devant va plus vite que celui de derrière, elle s'étire un peu
    // pendant le trajet puis reprend sa forme en arrivant.
    var precedent by remember { mutableStateOf(cibleX) }
    val versDroite = cibleX >= precedent
    androidx.compose.runtime.SideEffect { precedent = cibleX }
    val rapide = spring<Dp>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 700f)
    val lent = spring<Dp>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 260f)
    val gauche by animateDpAsState(cibleX, if (d != null) colle else if (versDroite) lent else rapide, label = "gauche")
    val droite by animateDpAsState(cibleX + cibleLargeur, if (d != null) colle else if (versDroite) rapide else lent, label = "droite")
    val x = gauche
    val largeurCapsule = (droite - gauche).coerceAtLeast(0.dp)
    val soulevee by animateFloatAsState(if (d != null) 1f else 0f, spring(stiffness = Spring.StiffnessMedium), label = "soulevee")
    val forme = CircleShape

    Box(
        modifier
            .verre(etatFlou, forme)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), forme)
            .padding(6.dp)
            .pointerInput(onglets, choisi) {
                detectHorizontalDragGestures(
                    onDragStart = { o -> doigt = o.x.toDp(); survole = ongletSous(o.x.toDp()) },
                    onHorizontalDrag = { change, delta ->
                        change.consume()
                        val nx = (doigt ?: 0.dp) + delta.toDp()
                        doigt = nx
                        val sous = ongletSous(nx)
                        if (sous != survole) {
                            survole = sous
                            retour.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                        }
                    },
                    onDragEnd = {
                        val fin = doigt?.let { ongletSous(it) }
                        doigt = null; survole = null
                        if (fin != null && fin != choisi) surChoix(fin)
                    },
                    onDragCancel = { doigt = null; survole = null },
                )
            }
    ) {
        Box(
            Modifier
                .offset(x = x)
                .width(largeurCapsule)
                .height(HAUTEUR)
                .graphicsLayer {
                    // La capsule se « soulève » un peu sous le doigt, comme une goutte de verre.
                    val e = 1f + 0.12f * soulevee
                    scaleX = e; scaleY = e
                }
                .background(
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 1f - 0.35f * soulevee),
                    CircleShape,
                )
        )
        Row(horizontalArrangement = Arrangement.spacedBy(ESPACE), verticalAlignment = Alignment.CenterVertically) {
            onglets.forEach { onglet ->
                val actif = onglet == choisi
                val enAvant = if (d != null) onglet == survole else actif
                val largeurOnglet by animateDpAsState(largeur(onglet, actif), doux, label = "onglet")
                val opaciteNom by animateFloatAsState(if (actif) 1f else 0f, label = "nom")
                Box(
                    Modifier
                        .width(largeurOnglet)
                        .height(HAUTEUR)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                        ) { surChoix(onglet) }
                        .semantics { contentDescription = onglet.libelle },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Row(
                        Modifier.padding(start = marge).wrapContentWidth(Alignment.Start, unbounded = true),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box {
                            IconeOnglet(
                                onglet,
                                if (enAvant) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                ICONE,
                            )
                            if (onglet == Onglet.MOTS) BadgePlusUn(badgeMots, Modifier.align(Alignment.TopEnd).offset(x = 12.dp, y = (-10).dp))
                        }
                        if (opaciteNom > 0.01f) {
                            Spacer(Modifier.width(ECART))
                            Text(
                                onglet.libelle,
                                style = styleNom,
                                maxLines = 1,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.graphicsLayer { alpha = opaciteNom },
                            )
                        }
                    }
                }
            }
        }
    }
}

private val MARGE = 16.dp
private val ICONE = 24.dp
private val ECART = 8.dp
private val ESPACE = 2.dp
private val HAUTEUR = 52.dp
private val LOUPE = 64.dp

/** « +1 » sur l'icône Mots pendant un instant après « Garder ». */
@Composable
private fun BadgePlusUn(compteur: Int, modifier: Modifier) {
    var visible by remember { mutableStateOf(false) }
    var dernier by remember { mutableStateOf(compteur) }
    LaunchedEffect(compteur) {
        if (compteur != dernier) {
            dernier = compteur
            visible = true
            delay(1600)
            visible = false
        }
    }
    AnimatedVisibility(visible, modifier, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
        Text(
            "+1",
            modifier = Modifier.background(MaterialTheme.colorScheme.primary, CircleShape).padding(horizontal = 5.dp, vertical = 1.dp),
            color = MaterialTheme.colorScheme.onPrimary,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

/** Écran provisoire des onglets qui arrivent aux prochaines étapes. */
@Composable
fun EcranBientot(onglet: Onglet, texte: String) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(88.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(onglet.icone, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer) }
        Spacer(Modifier.height(24.dp))
        Text(onglet.libelle, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text("Bientôt disponible", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(12.dp))
        Text(texte, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

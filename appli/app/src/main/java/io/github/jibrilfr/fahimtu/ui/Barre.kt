package io.github.jibrilfr.fahimtu.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Badge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.lerp as lerpDp
import dev.chrisbanes.haze.HazeState
import io.github.jibrilfr.fahimtu.ui.composants.verre
import io.github.jibrilfr.fahimtu.ui.theme.LocalCouleurs
import kotlin.math.roundToInt

/**
 * Barre du bas flottante, en pilule de verre dépoli, avec une capsule derrière l'onglet actif (cahier des charges, §12).
 *
 * - Chaque onglet a une place fixe, de même largeur : rien ne bouge quand on change d'onglet, seule la capsule
 *   glisse derrière l'onglet choisi (icône et nom).
 * - Le nom est écrit sous chaque icône, tout le temps (réglage « Noms sous les icônes », activé par défaut) ;
 *   sans les noms, la barre n'a que les icônes.
 * - Comme la barre « Liquid Glass » d'iOS, on peut poser le doigt n'importe où sur la barre et glisser :
 *   la capsule se soulève, suit le doigt, et se pose sur l'onglet lâché, qui s'ouvre.
 * - L'onglet Mots porte une pastille : le nombre de mots gardés pas encore regardés.
 * - Quand on fait défiler la page vers le bas, la barre se compacte : une pilule plus petite, plus étroite et
 *   moins haute, avec les icônes seules ([compaction], de 0 = déployée à 1 = compacte, animée par la coque).
 *   Les noms des onglets restent lus par TalkBack.
 */
@Composable
fun BarreFlottante(
    onglets: List<Onglet>,
    choisi: Onglet,
    surChoix: (Onglet) -> Unit,
    etatFlou: HazeState,
    badgeMots: Int,
    modifier: Modifier = Modifier,
    avecNoms: Boolean = true,
    /** Incrémenté quand un mot gardé arrive sur l'onglet Mots : l'icône fait un petit bond. */
    rebondMots: Int = 0,
    /** La place de l'onglet Mots dans la fenêtre : c'est là que les mots gardés s'envolent. */
    surPositionMots: (Rect) -> Unit = {},
    /** 0 = barre déployée, 1 = barre compacte (pendant qu'on fait défiler vers le bas). */
    compaction: Float = 0f,
) {
    val densite = LocalDensity.current
    val retour = LocalHapticFeedback.current
    val n = onglets.size.coerceAtLeast(1)
    var taille by remember { mutableStateOf(IntSize.Zero) }
    val largeurOnglet: Dp = with(densite) { (taille.width / n).toDp() }
    // Le glisser lit la largeur du moment : elle change pendant que la barre se compacte, sans couper le geste.
    val largeurActuelle by rememberUpdatedState(largeurOnglet)
    val indexChoisi = onglets.indexOf(choisi).coerceAtLeast(0)
    val c = compaction
    // Les noms se replient et s'effacent avec la compaction : jamais de noms dans la barre compacte.
    val repliNoms = c.coerceIn(0f, 1f)
    val avecNomsVisibles = avecNoms && repliNoms < 0.999f

    // Doigt posé sur la barre : position horizontale du doigt (null quand on ne glisse pas).
    var doigt by remember { mutableStateOf<Dp?>(null) }
    var survole by remember { mutableStateOf<Onglet?>(null) }
    fun ongletSous(x: Dp): Onglet =
        if (largeurActuelle <= 0.dp) choisi else onglets[(x / largeurActuelle).toInt().coerceIn(0, onglets.lastIndex)]

    // Position de la capsule, en nombre d'onglets depuis la gauche (0 = premier onglet).
    val d = doigt
    val cible = if (d != null && largeurOnglet > 0.dp) (d / largeurOnglet - 0.5f).coerceIn(0f, (n - 1).toFloat())
    else indexChoisi.toFloat()
    // Pendant le glissement, la capsule colle au doigt.
    val colle = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh, visibilityThreshold = 0.001f)
    // La capsule « pressée » : le bord qui part devant va plus vite que celui de derrière, elle s'étire un peu
    // pendant le trajet puis reprend sa forme en arrivant.
    var precedent by remember { mutableStateOf(cible) }
    val versDroite = cible >= precedent
    SideEffect { precedent = cible }
    val rapide = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 700f, visibilityThreshold = 0.001f)
    val lent = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 260f, visibilityThreshold = 0.001f)
    val gauche by animateFloatAsState(cible, if (d != null) colle else if (versDroite) lent else rapide, label = "gauche")
    val droite by animateFloatAsState(cible + 1f, if (d != null) colle else if (versDroite) rapide else lent, label = "droite")
    val soulevee by animateFloatAsState(if (d != null) 1f else 0f, spring(stiffness = Spring.StiffnessMedium), label = "soulevee")
    val forme = CircleShape
    val (fondCapsule, couleurChoisi) = couleursCapsule()

    Box(
        modifier
            .widthIn(max = LARGEUR_MAX_ONGLET * n + 12.dp)
            // Déployée : toute la largeur permise ; compacte : juste la place des icônes (la coque la centre).
            .layout { mesurable, contraintes ->
                val compacte = (LARGEUR_COMPACTE * n + MARGE_COMPACTE * 2).roundToPx().coerceAtMost(contraintes.maxWidth)
                val largeur = (contraintes.maxWidth + (compacte - contraintes.maxWidth) * c).roundToInt()
                    .coerceIn(contraintes.minWidth, contraintes.maxWidth)
                val p = mesurable.measure(contraintes.copy(minWidth = largeur, maxWidth = largeur))
                layout(p.width, p.height) { p.place(0, 0) }
            }
            // Une teinte plus couvrante que le verre ordinaire : une zone colorée qui passe dessous (bouton, carte)
            // ne rend plus les icônes non choisies illisibles.
            .verre(etatFlou, forme, opacite = OPACITE_BARRE)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), forme)
            .padding(lerpDp(6.dp, MARGE_COMPACTE, c))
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
        Row(
            Modifier.fillMaxWidth().onSizeChanged { taille = it }
                // La capsule, dessinée à la largeur réelle des onglets : elle suit la barre qui se compacte.
                .drawBehind {
                    val l = size.width / n
                    val x = l * gauche
                    val w = l * (droite - gauche).coerceAtLeast(0f)
                    // La capsule se « soulève » un peu sous le doigt, comme une goutte de verre.
                    val e = 1f + 0.08f * soulevee
                    scale(e, pivot = Offset(x + w / 2f, size.height / 2f)) {
                        drawRoundRect(
                            fondCapsule.copy(alpha = 1f - 0.35f * soulevee),
                            topLeft = Offset(x, 0f),
                            size = Size(w, size.height),
                            cornerRadius = CornerRadius(minOf(w, size.height) / 2f),
                        )
                    }
                }
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            onglets.forEach { onglet ->
                val actif = onglet == choisi
                val enAvant = if (d != null) onglet == survole else actif
                val couleur = if (enAvant) couleurChoisi else MaterialTheme.colorScheme.onSurfaceVariant
                // Retour visuel à l'appui : l'onglet s'enfonce un peu (pas d'onde rectangulaire dans la pilule).
                val interactions = remember { MutableInteractionSource() }
                val appuye by interactions.collectIsPressedAsState()
                val enfonce by animateFloatAsState(if (appuye) 0.9f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "appui")
                Column(
                    Modifier
                        .weight(1f)
                        .heightIn(min = lerpDp(if (avecNoms) HAUTEUR_AVEC_NOMS else HAUTEUR_SANS_NOMS, HAUTEUR_COMPACTE, c))
                        .then(
                            if (onglet == Onglet.MOTS) Modifier.onGloballyPositioned { surPositionMots(it.boundsInWindow()) }
                            else Modifier
                        )
                        // Rôle d'onglet et état « sélectionné » pour TalkBack ; le nom n'est lu qu'une fois.
                        .selectable(selected = actif, interactionSource = interactions, indication = null, role = Role.Tab) {
                            surChoix(onglet)
                        }
                        // Le nom est toujours lu, même quand il n'est pas écrit (barre compacte ou sans noms).
                        .semantics { contentDescription = onglet.libelle }
                        .graphicsLayer { scaleX = enfonce; scaleY = enfonce }
                        .padding(horizontal = 2.dp, vertical = lerpDp(6.dp, 4.dp, c)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box {
                        val rebond = remember { Animatable(1f) }
                        if (onglet == Onglet.MOTS) LaunchedEffect(rebondMots) {
                            if (rebondMots > 0) {
                                rebond.snapTo(1.3f)
                                rebond.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 500f))
                            }
                        }
                        IconeOnglet(onglet, couleur, lerpDp(ICONE, ICONE_COMPACTE, c), Modifier.graphicsLayer { scaleX = rebond.value; scaleY = rebond.value })
                        if (onglet == Onglet.MOTS && badgeMots > 0) {
                            PastilleChiffre(badgeMots, Modifier.align(Alignment.TopEnd).offset(x = 10.dp, y = (-6).dp))
                        }
                    }
                    if (avecNomsVisibles) NomOnglet(onglet, couleur, enAvant, Modifier.repli(repliNoms))
                }
            }
        }
    }
}

/** Le nom sous l'icône d'un onglet (TalkBack lit le nom de l'onglet lui-même, pas ce texte). */
@Composable
private fun NomOnglet(onglet: Onglet, couleur: Color, enAvant: Boolean, modifier: Modifier = Modifier) {
    Column(modifier.clearAndSetSemantics { }, horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(2.dp))
        val style = MaterialTheme.typography.labelMedium
        BasicText(
            onglet.libelle,
            style = style.copy(
                color = couleur,
                fontWeight = if (enAvant) FontWeight.SemiBold else FontWeight.Medium,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
            softWrap = false,
            // Avec une grande police, le nom rapetisse un peu plutôt que de déborder (5 onglets sur 360 dp).
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
        )
    }
}

/** Replie verticalement (de 0 = entier à 1 = plus de hauteur) en effaçant : les noms quand la barre se compacte. */
private fun Modifier.repli(f: Float): Modifier = this
    .clipToBounds()
    .layout { mesurable, contraintes ->
        val p = mesurable.measure(contraintes.copy(minHeight = 0))
        layout(p.width, (p.height * (1f - f)).roundToInt()) { p.place(0, 0) }
    }
    .graphicsLayer { alpha = (1f - 2f * f).coerceIn(0f, 1f) }

/**
 * Le contenu de la mini-pilule de « Garder » (barre du bas cachée) : l'icône Mots, et son nom dessous si les noms
 * sont affichés, à la même taille et à la même place que dans l'onglet (la pilule a la taille exacte de l'onglet).
 */
@Composable
internal fun ContenuPiluleMots(avecNoms: Boolean, couleur: Color) {
    Column(
        Modifier.padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        IconeOnglet(Onglet.MOTS, couleur, ICONE)
        if (avecNoms) NomOnglet(Onglet.MOTS, couleur, enAvant = true)
    }
}

/**
 * La capsule de l'onglet choisi et la couleur de son icône. En sombre, le conteneur de l'accent. En clair, le
 * conteneur seul était trop pâle sur le verre (surtout en Or) : la capsule prend un peu de la couleur principale,
 * et l'icône est dans la couleur principale, à peine assombrie pour rester lisible sur la capsule (contraste ≥ 4,5:1).
 */
@Composable
internal fun couleursCapsule(): Pair<Color, Color> {
    val c = MaterialTheme.colorScheme
    return if (LocalCouleurs.current.sombre) c.primaryContainer to c.onPrimaryContainer
    else lerp(c.primaryContainer, c.primary, 0.16f) to lerp(c.primary, c.onPrimaryContainer, 0.35f)
}

/** Opacité de la teinte du verre de la barre (0,48 pour le verre ordinaire). */
private const val OPACITE_BARRE = 0.72f

private val ICONE = 24.dp
private val HAUTEUR_AVEC_NOMS = 56.dp
private val HAUTEUR_SANS_NOMS = 48.dp
/** La barre compacte : des onglets plus petits, plus serrés, avec des icônes un peu plus petites. */
private val HAUTEUR_COMPACTE = 40.dp
private val LARGEUR_COMPACTE = 50.dp
private val MARGE_COMPACTE = 4.dp
private val ICONE_COMPACTE = 22.dp
/** Largeur maximale d'un onglet : sur un grand écran, la barre ne s'étire pas d'un bord à l'autre. */
private val LARGEUR_MAX_ONGLET = 80.dp

/** La pastille à chiffre de l'onglet Mots : les mots gardés pas encore regardés. */
@Composable
private fun PastilleChiffre(n: Int, modifier: Modifier) {
    val texte = if (n > 99) "99+" else "$n"
    Badge(
        modifier.clearAndSetSemantics { contentDescription = nombre(n, "nouveau mot gardé", "nouveaux mots gardés") },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) { Text(texte) }
}

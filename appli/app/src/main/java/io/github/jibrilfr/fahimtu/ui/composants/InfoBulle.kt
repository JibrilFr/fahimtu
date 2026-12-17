package io.github.jibrilfr.fahimtu.ui.composants

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

/** Hauteur de la petite flèche qui relie la bulle au choix touché. */
private val HAUTEUR_FLECHE = 7.dp

/**
 * Petite bulle d'explication, juste sous l'élément du [BoxScope] où on la place, sur toute sa largeur.
 * Elle se superpose à l'écran (fenêtre à part) : rien ne bouge en dessous.
 *
 * [texte] à `null` la cache. [pointe] place la flèche, de 0 (bord de début) à 1 (bord de fin) : par exemple
 * le milieu du choix touché dans un sélecteur. Elle reste affichée jusqu'au prochain toucher, n'importe où
 * (sur la bulle comme à côté), ou jusqu'au retour : ce toucher ne fait que la fermer, il ne déclenche rien
 * d'autre. [surFermer] remet alors [texte] à `null`. TalkBack lit la phrase quand la bulle apparaît.
 */
@Composable
fun BoxScope.InfoBulle(texte: String?, pointe: Float, surFermer: () -> Unit) {
    val visible = remember { MutableTransitionState(false) }
    visible.targetState = texte != null
    // Le dernier texte reste affiché pendant que la bulle s'efface.
    var dernierTexte by remember { mutableStateOf("") }
    var dernierePointe by remember { mutableFloatStateOf(0.5f) }
    if (texte != null) {
        dernierTexte = texte
        dernierePointe = pointe
    }
    var largeur by remember { mutableIntStateOf(0) }
    val ecart = with(LocalDensity.current) { 2.dp.roundToPx() }

    Box(Modifier.matchParentSize().onSizeChanged { largeur = it.width }) {
        if (largeur > 0 && (visible.currentState || visible.targetState)) {
            Popup(
                popupPositionProvider = remember(ecart) { SousLAncre(ecart) },
                onDismissRequest = surFermer,
                // Fenêtre « focusable » : un toucher à côté ou le retour ferment la bulle sans rien déclencher d'autre.
                properties = PopupProperties(focusable = true),
            ) {
                AnimatedVisibility(
                    visibleState = visible,
                    enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { -it / 5 },
                    exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 8 },
                ) {
                    Bulle(dernierTexte, dernierePointe, with(LocalDensity.current) { largeur.toDp() }, surFermer)
                }
            }
        }
    }
}

@Composable
private fun Bulle(texte: String, pointe: Float, largeur: Dp, surFermer: () -> Unit) {
    val fond = MaterialTheme.colorScheme.inverseSurface
    val forme = RoundedCornerShape(14.dp)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Column(
        Modifier.width(largeur)
            // Toucher la bulle la ferme aussi.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = surFermer)
    ) {
        Canvas(Modifier.fillMaxWidth().height(HAUTEUR_FLECHE)) {
            val demi = HAUTEUR_FLECHE.toPx()
            val f = if (rtl) 1f - pointe else pointe
            // La flèche ne déborde pas des coins arrondis.
            val x = (size.width * f).coerceIn(14.dp.toPx() + demi, size.width - 14.dp.toPx() - demi)
            val p = Path().apply {
                moveTo(x - demi, size.height + 0.5f)
                lineTo(x, 0f)
                lineTo(x + demi, size.height + 0.5f)
                close()
            }
            drawPath(p, fond)
        }
        Text(
            texte,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.inverseOnSurface,
            modifier = Modifier.fillMaxWidth().background(fond, forme).padding(horizontal = 14.dp, vertical = 10.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

/** Place la bulle juste sous l'ancre, alignée sur son bord gauche, sans sortir de l'écran. */
private class SousLAncre(private val ecart: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize,
    ): IntOffset {
        val x = anchorBounds.left.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        val y = (anchorBounds.bottom + ecart).coerceAtMost((windowSize.height - popupContentSize.height).coerceAtLeast(0))
        return IntOffset(x, y)
    }
}

package io.github.jibrilfr.fahimtu.ui.composants

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import kotlin.math.roundToInt

/** Retient où se trouve un élément dans la fenêtre, sans recomposer (pour soulever une carte à l'appui long). */
class CadreFenetre {
    var rect: Rect? = null
}

/**
 * L'appui long sur une carte, comme sur les leçons de l'Alphabet (et les icônes de l'écran d'accueil d'Android) :
 * tout le reste de l'écran devient flou ([flou] : la source Haze de l'écran), la carte reste nette et se soulève
 * un peu, et un petit menu d'une action s'ouvre juste en dessous (au-dessus s'il n'y a pas la place). Toucher
 * ailleurs le referme ; le retour aussi (à brancher par l'écran avec un `BackHandler`).
 *
 * [cadre] : la place de la carte dans la fenêtre ; [origine] : celle de la boîte qui contient ce menu.
 * [contenu] dessine la carte, à l'identique de la vraie.
 */
@Composable
fun MenuAppuiLong(
    cadre: Rect,
    origine: Offset,
    flou: HazeState,
    forme: Shape,
    libelle: String,
    icone: ImageVector,
    fermer: () -> Unit,
    agir: () -> Unit,
    contenu: @Composable () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val apparition = remember { Animatable(0f) }
    LaunchedEffect(Unit) { apparition.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) }
    val avecFlou = flouActif()
    val fond = c.background
    val style = remember(fond) {
        HazeBlurStyle {
            blurRadius(18.dp)
            backgroundColor(fond)
            colorEffects(listOf(HazeColorEffect.tint(fond.copy(alpha = 0.25f))))
        }
    }
    // Le voile : flou (ou simplement assombri si le flou est coupé). Le toucher referme le menu.
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer { alpha = apparition.value.coerceIn(0f, 1f) }
            .then(if (avecFlou) Modifier.hazeBlur(input = HazeInput.Sources(flou), style = style) else Modifier.background(c.scrim.copy(alpha = 0.32f)))
            .pointerInput(Unit) { detectTapGestures { fermer() } }
            .clearAndSetSemantics {
                contentDescription = "Fermer le menu"
                onClick { fermer(); true }
            },
    )
    val place = cadre.translate(-origine)
    val margeBas = LocalMargeBas.current
    val haut = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var dessous by remember { mutableStateOf(true) }
    Layout(
        content = {
            // La carte, nette, soulevée : un peu plus grande, avec une ombre.
            Box(
                Modifier
                    .graphicsLayer {
                        val a = apparition.value
                        val echelle = 1f + 0.04f * a
                        scaleX = echelle; scaleY = echelle
                        shadowElevation = 14.dp.toPx() * a.coerceIn(0f, 1f)
                        shape = forme
                        clip = true
                    }
                    // Fond opaque sous la carte : sinon l'ombre se voit au travers d'un fond translucide.
                    .background(c.background)
                    .pointerInput(Unit) { detectTapGestures { fermer() } },
            ) { contenu() }
            Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                color = c.surfaceContainerHigh,
                shadowElevation = 6.dp,
                modifier = Modifier.graphicsLayer {
                    val a = apparition.value.coerceIn(0f, 1f)
                    alpha = a
                    scaleX = 0.85f + 0.15f * a; scaleY = 0.85f + 0.15f * a
                    transformOrigin = TransformOrigin(0.1f, if (dessous) 0f else 1f)
                },
            ) {
                Row(
                    Modifier.clickable(onClick = agir).padding(start = 16.dp, end = 20.dp, top = 14.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icone, null, tint = c.primary)
                    Spacer(Modifier.width(12.dp))
                    Text(libelle, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                }
            }
        },
        modifier = Modifier.fillMaxSize(),
    ) { mesures, contraintes ->
        val largeur = contraintes.maxWidth
        val hauteur = contraintes.maxHeight
        val carte = mesures[0].measure(Constraints.fixed(place.width.roundToInt().coerceAtLeast(0), place.height.roundToInt().coerceAtLeast(0)))
        val marge = 16.dp.roundToPx()
        val ecart = 10.dp.roundToPx()
        val menu = mesures[1].measure(Constraints(maxWidth = (largeur - 2 * marge).coerceAtLeast(0)))
        layout(largeur, hauteur) {
            carte.place(place.left.roundToInt(), place.top.roundToInt())
            // Juste en dessous de la carte ; au-dessus si le menu passerait sous les barres du bas.
            val yDessous = place.bottom.roundToInt() + ecart
            val enDessous = yDessous + menu.height <= hauteur - margeBas.roundToPx()
            val y = if (enDessous) yDessous else (place.top.roundToInt() - ecart - menu.height).coerceAtLeast(haut.roundToPx())
            val x = place.left.roundToInt().coerceIn(marge, (largeur - marge - menu.width).coerceAtLeast(marge))
            dessous = enDessous
            menu.place(x, y)
        }
    }
}

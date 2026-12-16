package io.github.jibrilfr.fahimtu.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import io.github.jibrilfr.fahimtu.ui.composants.verre
import kotlinx.coroutines.delay

/**
 * Barre du bas flottante, en pilule de verre dépoli, avec une pastille qui glisse sous l'onglet actif.
 * Seul l'onglet actif affiche son nom (cahier des charges, §12).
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
    // Position et largeur de chaque onglet, mesurées après placement, pour faire glisser la pastille.
    val positions = remember { mutableStateMapOf<Onglet, Pair<Dp, Dp>>() }
    val cible = positions[choisi]
    val ressort = spring<Dp>(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
    val x by animateDpAsState(cible?.first ?: 0.dp, ressort, label = "x")
    val largeur by animateDpAsState(cible?.second ?: 0.dp, ressort, label = "largeur")
    val forme = CircleShape

    Box(
        modifier
            .verre(etatFlou, forme)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), forme)
            .padding(6.dp)
    ) {
        if (cible != null) {
            Box(
                Modifier
                    .offset(x = x)
                    .width(largeur)
                    .height(52.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            onglets.forEach { onglet ->
                val actif = onglet == choisi
                Row(
                    Modifier
                        .height(52.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                        ) { surChoix(onglet) }
                        .onPlaced { c ->
                            with(densite) { positions[onglet] = c.positionInParent().x.toDp() to c.size.width.toDp() }
                        }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box {
                        Icon(
                            onglet.icone,
                            contentDescription = onglet.libelle,
                            tint = if (actif) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (onglet == Onglet.MOTS) BadgePlusUn(badgeMots, Modifier.align(Alignment.TopEnd).offset(x = 12.dp, y = (-10).dp))
                    }
                    AnimatedVisibility(
                        visible = actif,
                        enter = fadeIn() + expandHorizontally(),
                        exit = fadeOut() + shrinkHorizontally(),
                    ) {
                        Row {
                            Spacer(Modifier.width(8.dp))
                            Text(onglet.libelle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }
        }
    }
}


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

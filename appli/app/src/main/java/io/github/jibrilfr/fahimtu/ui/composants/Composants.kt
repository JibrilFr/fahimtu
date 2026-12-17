package io.github.jibrilfr.fahimtu.ui.composants

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import io.github.jibrilfr.fahimtu.data.Status
import io.github.jibrilfr.fahimtu.ui.theme.LocalCouleurs
import io.github.jibrilfr.fahimtu.ui.theme.PoliceArabe

// --------------------------------------------------------------------- réglages d'affichage partagés

/** Ce dont tous les écrans ont besoin pour afficher un mot : taille de l'arabe, phonétique. */
data class Affichage(
    val tailleArabe: Float = 1f,
    val phonetique: Boolean = true,
    val phonetiqueAcademique: Boolean = false,
    val flou: Boolean = true
)

val LocalAffichage = compositionLocalOf { Affichage() }

/**
 * La place à laisser en bas d'une liste pour qu'elle ne finisse pas sous les barres du bas (barre des onglets,
 * barre de lecture, barre de navigation du téléphone). Calculée par la coque d'après la vraie hauteur des barres :
 * à utiliser à la place d'une marge fixe (`contentPadding = PaddingValues(bottom = LocalMargeBas.current)`).
 */
val LocalMargeBas = compositionLocalOf { 128.dp }

// --------------------------------------------------------------------- arabe

/** Texte arabe vocalisé, en Kitab, à la taille réglée par l'utilisateur. */
@Composable
fun TexteArabe(
    texte: String,
    modifier: Modifier = Modifier,
    taille: Float = 32f,
    couleur: Color = Color.Unspecified,
    alignement: TextAlign = TextAlign.Center,
    /** Hauteur de ligne, en multiple de la taille : 1.9 laisse la place aux voyelles ; moins pour un mot seul dans une case. */
    interligne: Float = 1.9f
) {
    val echelle = LocalAffichage.current.tailleArabe
    Text(
        texte,
        modifier = modifier,
        color = couleur,
        textAlign = alignement,
        style = TextStyle(
            fontFamily = PoliceArabe,
            fontSize = (taille * echelle).sp,
            lineHeight = (taille * echelle * interligne).sp,
            textDirection = TextDirection.Rtl
        )
    )
}

// --------------------------------------------------------------------- verre dépoli

/** Le flou est-il possible et voulu ? Coupé en économie d'énergie et avant Android 12. */
@Composable
fun flouActif(): Boolean {
    val voulu = LocalAffichage.current.flou
    val economie = economieEnergie()
    return voulu && !economie && Build.VERSION.SDK_INT >= 31
}

@Composable
private fun economieEnergie(): Boolean {
    val context = LocalContext.current
    val pm = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    var actif by remember { mutableStateOf(pm.isPowerSaveMode) }
    DisposableEffect(context) {
        val recepteur = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                actif = pm.isPowerSaveMode
            }
        }
        ContextCompat.registerReceiver(
            context,
            recepteur,
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose { context.unregisterReceiver(recepteur) }
    }
    return actif
}

/**
 * Verre dépoli : floute ce qui passe derrière l'élément (source [etat]) et le teinte avec la surface.
 * Sans flou (réglage, économie d'énergie, Android 11 et moins), un aplat opaque : plus simple et plus lisible
 * qu'un fond transparent qui laisserait voir l'écran de derrière, net.
 */
@Composable
fun Modifier.verre(etat: HazeState?, forme: Shape, opacite: Float = 0.48f): Modifier {
    val surface = MaterialTheme.colorScheme.surfaceContainer
    val flou = flouActif() && etat != null
    val style = remember(surface, opacite) {
        HazeBlurStyle {
            blurRadius(28.dp)
            noiseFactor(0.08f)
            backgroundColor(surface)
            colorEffects(listOf(HazeColorEffect.tint(surface.copy(alpha = opacite))))
        }
    }
    val base = this.clip(forme)
    return if (flou) {
        base.hazeBlur(input = HazeInput.Sources(etat), style = style)
    } else {
        base.background(surface)
    }
}

// --------------------------------------------------------------------- « Garder »

/** Retient où un élément se trouve à l'écran (centre, en coordonnées de la fenêtre), sans recomposer. */
class Repere {
    var centre: Offset? = null
}

@Composable
fun rememberRepere(): Repere = remember { Repere() }

/** Note dans [repere] le centre de l'élément, en coordonnées de la fenêtre. */
fun Modifier.repere(repere: Repere): Modifier = onGloballyPositioned { repere.centre = it.boundsInWindow().center }

/**
 * Le marque-page de « Garder » : plein quand le mot est gardé. Il se remplit avec un petit rebond.
 * Passe un [repere] et donne `repere.centre` à `garder` : le mot s'envole de là vers l'onglet Mots.
 */
@Composable
fun IconeGarder(
    garde: Boolean,
    description: String?,
    modifier: Modifier = Modifier,
    teinte: Color = LocalContentColor.current,
    repere: Repere? = null
) {
    val echelle = remember { Animatable(1f) }
    var avant by remember { mutableStateOf(garde) }
    LaunchedEffect(garde) {
        if (garde && !avant) {
            echelle.snapTo(0.6f)
            echelle.animateTo(1f, spring(dampingRatio = 0.3f, stiffness = 520f))
        }
        avant = garde
    }
    Icon(
        if (garde) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
        description,
        modifier
            .then(if (repere != null) Modifier.repere(repere) else Modifier)
            .graphicsLayer {
                scaleX = echelle.value
                scaleY = echelle.value
            },
        tint = teinte
    )
}

// --------------------------------------------------------------------- statut et maîtrise

@Composable
fun PastilleStatut(statut: Status, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val (fond, texte) = when (statut) {
        Status.NEW -> c.surfaceContainerHighest to c.onSurfaceVariant
        Status.LEARNING -> c.primaryContainer to c.onPrimaryContainer
        Status.LEARNED -> LocalCouleurs.current.succes.copy(alpha = 0.18f) to LocalCouleurs.current.succes
    }
    Text(
        statut.label,
        modifier = modifier.clip(CircleShape).background(fond).padding(horizontal = 10.dp, vertical = 3.dp),
        color = texte,
        style = MaterialTheme.typography.labelMedium
    )
}

@Composable
fun JaugeMaitrise(maitrise: Float, modifier: Modifier = Modifier.width(40.dp)) {
    LinearProgressIndicator(
        progress = { maitrise },
        modifier = modifier.height(5.dp),
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {}
    )
}

// --------------------------------------------------------------------- groupes arrondis (comme Essentials)

/**
 * Un groupe de lignes, comme les réglages du Pixel : chaque ligne est une tuile, séparée de la suivante par
 * un fin espace ; le groupe a de grands coins arrondis, les tuiles du milieu de petits coins.
 */
@Composable
fun Groupe(modifier: Modifier = Modifier, titre: String? = null, contenu: @Composable GroupeScope.() -> Unit) {
    Column(modifier) {
        if (titre != null) {
            Text(
                titre,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 20.dp, bottom = 8.dp, top = 8.dp)
            )
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)),
            verticalArrangement = Arrangement.spacedBy(ESPACE_TUILES)
        ) {
            GroupeScope.contenu()
        }
    }
}

val ESPACE_TUILES = 3.dp

/** La forme d'une tuile au milieu d'un groupe (le groupe arrondit lui-même ses coins extérieurs). */
val FormeTuile = RoundedCornerShape(6.dp)

object GroupeScope {
    /** Une tuile libre, pour un contenu qui n'est pas une ligne (graphique, texte…). */
    @Composable
    fun Tuile(modifier: Modifier = Modifier, contenu: @Composable ColumnScope.() -> Unit) {
        Column(modifier.fillMaxWidth().clip(FormeTuile).background(MaterialTheme.colorScheme.surfaceContainerLow), content = contenu)
    }

    /** Une ligne : icône, titre, sous-titre, contrôle à droite, et [dessous] un contrôle dans la même tuile. */
    @Composable
    fun Ligne(
        titre: String,
        sousTitre: String? = null,
        icone: ImageVector? = null,
        couleurIcone: Color = MaterialTheme.colorScheme.primary,
        onClick: (() -> Unit)? = null,
        enAvant: Boolean = false,
        /**
         * Une ligne à interrupteur : sa valeur. Toute la ligne se touche (comme sur les Pixel) et TalkBack la lit
         * comme un seul interrupteur, avec son titre et son état.
         */
        interrupteur: Boolean? = null,
        surInterrupteur: ((Boolean) -> Unit)? = null,
        interrupteurActif: Boolean = true,
        dessous: (@Composable ColumnScope.() -> Unit)? = null,
        fin: @Composable RowScope.() -> Unit = {}
    ) {
        val fond by androidx.compose.animation.animateColorAsState(
            if (enAvant) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
            label = "tuile"
        )
        val action = when {
            interrupteur != null && surInterrupteur != null -> Modifier.toggleable(
                value = interrupteur,
                enabled = interrupteurActif,
                role = Role.Switch,
                onValueChange = surInterrupteur
            )

            onClick != null -> Modifier.clickable(onClick = onClick)

            else -> Modifier
        }
        Column(Modifier.fillMaxWidth().clip(FormeTuile).background(fond)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .then(action)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icone != null) {
                    Box(
                        Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(couleurIcone.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) { Icon(icone, null, tint = couleurIcone, modifier = Modifier.size(20.dp)) }
                    Spacer(Modifier.width(16.dp))
                } else {
                    Spacer(Modifier.width(4.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(titre, style = MaterialTheme.typography.bodyLarge)
                    if (sousTitre != null) {
                        Text(
                            sousTitre,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                // Un écart fixe : avec une grande police, le texte ne touche plus l'interrupteur.
                Spacer(Modifier.width(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), content = fin)
                // L'interrupteur ne réagit pas seul : c'est la ligne entière qui bascule (un seul élément pour TalkBack).
                if (interrupteur != null) Switch(checked = interrupteur, onCheckedChange = null, enabled = interrupteurActif)
            }
            if (dessous != null) dessous()
        }
    }
}

/**
 * Un choix parmi plusieurs, en tuiles espacées : la tuile choisie a une coche à gauche et la couleur d'accent,
 * les autres rien. Remplace les boutons radio.
 */
@Composable
fun ListeChoix(
    options: List<Pair<String, String?>>,
    choisi: Int,
    modifier: Modifier = Modifier,
    pastilles: List<Color?>? = null,
    choisir: (Int) -> Unit
) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)), verticalArrangement = Arrangement.spacedBy(ESPACE_TUILES)) {
        options.forEachIndexed { i, (titre, detail) ->
            val actif = i == choisi
            val c = MaterialTheme.colorScheme
            Row(
                Modifier.fillMaxWidth().clip(FormeTuile).background(if (actif) c.primaryContainer else c.surfaceContainerHigh)
                    .clickable { choisir(i) }.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                    if (actif) Icon(androidx.compose.material.icons.Icons.Rounded.Done, "Choisi", tint = c.onPrimaryContainer)
                }
                Spacer(Modifier.width(12.dp))
                pastilles?.getOrNull(i)?.let { p ->
                    Box(Modifier.size(18.dp).clip(androidx.compose.foundation.shape.CircleShape).background(p))
                    Spacer(Modifier.width(10.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        titre,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (actif) c.onPrimaryContainer else c.onSurface,
                        fontWeight = if (actif) FontWeight.SemiBold else FontWeight.Normal
                    )
                    if (detail != null) {
                        Text(
                            detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (actif) c.onPrimaryContainer else c.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/** Un choix ouvert en panneau depuis le bas de l'écran, avec la liste à coche. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun PanneauChoix(
    titre: String,
    options: List<Pair<String, String?>>,
    choisi: Int,
    fermer: () -> Unit,
    pastilles: List<Color?>? = null,
    choisir: (Int) -> Unit
) {
    // Fond du panneau = fond de l'écran : les tuiles de choix, plus claires, s'en détachent comme ailleurs.
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = fermer, containerColor = MaterialTheme.colorScheme.background) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
            Text(titre, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 4.dp, bottom = 16.dp))
            ListeChoix(options, choisi, pastilles = pastilles) {
                choisir(it)
                fermer()
            }
        }
    }
}

// --------------------------------------------------------------------- titres

@Composable
fun TitreEcran(texte: String, modifier: Modifier = Modifier) {
    Text(texte, modifier = modifier, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
}

@Composable
fun TitreBloc(texte: String, modifier: Modifier = Modifier) {
    Text(
        texte,
        modifier = modifier.padding(top = 20.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
fun Espace(hauteur: Dp) = Spacer(Modifier.height(hauteur))

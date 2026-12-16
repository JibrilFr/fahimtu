package io.github.jibrilfr.fahimtu.ui.composants

import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import io.github.jibrilfr.fahimtu.donnees.Statut
import io.github.jibrilfr.fahimtu.ui.theme.LocalCouleurs
import io.github.jibrilfr.fahimtu.ui.theme.PoliceArabe

// --------------------------------------------------------------------- réglages d'affichage partagés

/** Ce dont tous les écrans ont besoin pour afficher un mot : taille de l'arabe, phonétique. */
data class Affichage(
    val tailleArabe: Float = 1f,
    val phonetique: Boolean = true,
    val phonetiqueAcademique: Boolean = false,
    val flou: Boolean = true,
)

val LocalAffichage = compositionLocalOf { Affichage() }

// --------------------------------------------------------------------- arabe

/** Texte arabe vocalisé, en Amiri Quran, à la taille réglée par l'utilisateur. */
@Composable
fun TexteArabe(
    texte: String,
    modifier: Modifier = Modifier,
    taille: Float = 32f,
    couleur: Color = Color.Unspecified,
    alignement: TextAlign = TextAlign.Center,
    /** Hauteur de ligne, en multiple de la taille : 1.9 laisse la place aux voyelles ; moins pour un mot seul dans une case. */
    interligne: Float = 1.9f,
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
            textDirection = TextDirection.Rtl,
        ),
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
            override fun onReceive(c: Context, i: Intent) { actif = pm.isPowerSaveMode }
        }
        ContextCompat.registerReceiver(
            context, recepteur, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose { context.unregisterReceiver(recepteur) }
    }
    return actif
}

/**
 * Verre dépoli : floute ce qui passe derrière l'élément (source [etat]) et le teinte avec la surface.
 * Sans flou (réglage, économie d'énergie, Android 11 et moins), un aplat translucide.
 */
@Composable
fun Modifier.verre(etat: HazeState?, forme: Shape, opacite: Float = 0.72f): Modifier {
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
    return if (flou) base.hazeBlur(input = HazeInput.Sources(etat), style = style)
    else base.background(surface.copy(alpha = 0.97f))
}

// --------------------------------------------------------------------- statut et maîtrise

@Composable
fun PastilleStatut(statut: Statut, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val (fond, texte) = when (statut) {
        Statut.NOUVEAU -> c.surfaceContainerHighest to c.onSurfaceVariant
        Statut.EN_COURS -> c.primaryContainer to c.onPrimaryContainer
        Statut.SU -> LocalCouleurs.current.succes.copy(alpha = 0.18f) to LocalCouleurs.current.succes
    }
    Text(
        statut.libelle,
        modifier = modifier.clip(CircleShape).background(fond).padding(horizontal = 10.dp, vertical = 3.dp),
        color = texte,
        style = MaterialTheme.typography.labelMedium,
    )
}

@Composable
fun JaugeMaitrise(maitrise: Float, modifier: Modifier = Modifier.width(40.dp)) {
    LinearProgressIndicator(
        progress = { maitrise },
        modifier = modifier.height(5.dp),
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

// --------------------------------------------------------------------- groupes arrondis (comme Essentials)

/** Un groupe de lignes aux coins arrondis, séparées par un trait fin. */
@Composable
fun Groupe(modifier: Modifier = Modifier, titre: String? = null, contenu: @Composable GroupeScope.() -> Unit) {
    Column(modifier) {
        if (titre != null) {
            Text(
                titre,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 20.dp, bottom = 8.dp, top = 8.dp),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            GroupeScope().contenu()
        }
    }
}

class GroupeScope {
    private var premier = true

    @Composable
    fun Ligne(
        titre: String,
        sousTitre: String? = null,
        icone: ImageVector? = null,
        couleurIcone: Color = MaterialTheme.colorScheme.primary,
        onClick: (() -> Unit)? = null,
        fin: @Composable RowScope.() -> Unit = {},
    ) {
        if (!premier) HorizontalDivider(Modifier.padding(start = if (icone != null) 68.dp else 20.dp), thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant)
        premier = false
        Row(
            Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icone != null) {
                Box(
                    Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(couleurIcone.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) { Icon(icone, null, tint = couleurIcone, modifier = Modifier.size(20.dp)) }
                Spacer(Modifier.width(16.dp))
            } else {
                Spacer(Modifier.width(4.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(titre, style = MaterialTheme.typography.bodyLarge)
                if (sousTitre != null) Text(sousTitre, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), content = fin)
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
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
fun Espace(hauteur: Dp) = Spacer(Modifier.height(hauteur))

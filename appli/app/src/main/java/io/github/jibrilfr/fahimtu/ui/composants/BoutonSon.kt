package io.github.jibrilfr.fahimtu.ui.composants

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.donnees.Mot
import io.github.jibrilfr.fahimtu.ui.Contexte
import io.github.jibrilfr.fahimtu.ui.Ecran
import io.github.jibrilfr.fahimtu.ui.LocalContexte

/** Peut-on écouter ce mot ? */
enum class EtatSon { DISPONIBLE, PACK_MANQUANT, SANS_ENREGISTREMENT }

/**
 * Les petits mots collés (ـهُ, ـكَ…) n'ont pas d'enregistrement : en récitation, ils ne sont jamais prononcés seuls.
 * Pour eux, pas de bouton son du tout, plutôt qu'un bouton qui ne marche pas.
 */
fun Contexte.etatSon(motId: Int): EtatSon = when {
    !audioMotsDisponible() -> EtatSon.PACK_MANQUANT
    lecteur.fichierMot(motId).exists() -> EtatSon.DISPONIBLE
    else -> EtatSon.SANS_ENREGISTREMENT
}

/**
 * Le bouton son, le même partout : un rond sur fond d'accent transparent (ou une pastille « Écouter » avec [texte]).
 * Sans pack, une icône de téléchargement mène aux Sons hors ligne. [auto] : le mot se joue tout seul à l'apparition.
 */
@Composable
fun BoutonSon(motId: Int, modifier: Modifier = Modifier, texte: Boolean = false, auto: Boolean = false, taille: Dp = 40.dp) {
    val ctx = LocalContexte.current
    // Se met à jour quand un pack est téléchargé ou supprimé.
    val revision by ctx.telechargements.revision.collectAsStateWithLifecycle()
    val etat = remember(motId, revision) { ctx.etatSon(motId) }
    if (etat == EtatSon.SANS_ENREGISTREMENT) return
    if (auto && etat == EtatSon.DISPONIBLE) LaunchedEffect(motId) { ctx.jouerMot(motId) }
    val c = MaterialTheme.colorScheme
    val action = { if (etat == EtatSon.DISPONIBLE) ctx.jouerMot(motId) else ctx.ouvrirSons("mots") }
    val icone = if (etat == EtatSon.DISPONIBLE) Icons.Rounded.VolumeUp else Icons.Rounded.CloudDownload
    val description = if (etat == EtatSon.DISPONIBLE) "Écouter" else "Télécharger les sons"
    if (texte) {
        Row(
            modifier.clip(CircleShape).background(c.primaryContainer.copy(alpha = 0.7f)).clickable(onClick = action)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icone, null, tint = c.onPrimaryContainer, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (etat == EtatSon.DISPONIBLE) "Écouter" else "Télécharger le son", color = c.onPrimaryContainer,
                style = MaterialTheme.typography.labelLarge)
        }
    } else {
        // Zone tactile d'au moins 48 dp, même quand le cercle est plus petit ; annoncé comme un bouton par TalkBack.
        Box(
            modifier.minimumInteractiveComponentSize().size(taille).clip(CircleShape).background(c.primaryContainer.copy(alpha = 0.7f))
                .clickable(role = Role.Button, onClick = action),
            contentAlignment = Alignment.Center,
        ) { Icon(icone, description, tint = c.onPrimaryContainer, modifier = Modifier.size(taille * 0.55f)) }
    }
}

/**
 * La prononciation d'un mot (si elle est affichée) avec son bouton son à côté.
 * [son] faux : la prononciation seule (la fiche d'un mot met le bouton son dans sa rangée d'actions).
 */
@Composable
fun Prononciation(mot: Mot, modifier: Modifier = Modifier, auto: Boolean = false, son: Boolean = true) {
    val affichage = LocalAffichage.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (affichage.phonetique) {
            Text(
                if (affichage.phonetiqueAcademique) mot.phonetiqueAcad else mot.phonetiqueFr,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (son) BoutonSon(mot.id, auto = auto, taille = 36.dp)
    }
}

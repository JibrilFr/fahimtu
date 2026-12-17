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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.data.Word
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
    lecteur.wordFile(motId).exists() -> EtatSon.DISPONIBLE
    else -> EtatSon.SANS_ENREGISTREMENT
}

/** Le rond son normal, partout (cartes, listes, choix, corrections, fiche). */
val TAILLE_SON = 40.dp

/** Le grand rond son : la question d'un jeu d'écoute, où le son est toute la question. */
val TAILLE_SON_GRANDE = 80.dp

/**
 * Le rond son, le même partout dans l'appli : un haut-parleur dans un rond sur fond d'accent transparent, jamais
 * l'icône seule. Zone tactile d'au moins 48 dp, même quand le rond est plus petit. Deux tailles : [TAILLE_SON] et
 * [TAILLE_SON_GRANDE]. [BoutonSon] l'utilise pour les mots ; les syllabes de l'Alphabet l'utilisent directement.
 */
@Composable
fun RondSon(
    onClick: () -> Unit,
    description: String?,
    modifier: Modifier = Modifier,
    taille: Dp = TAILLE_SON,
    icone: ImageVector = Icons.AutoMirrored.Rounded.VolumeUp
) {
    val c = MaterialTheme.colorScheme
    // Annoncé comme un bouton par TalkBack.
    Box(
        modifier.minimumInteractiveComponentSize().size(taille).clip(CircleShape).background(c.primaryContainer.copy(alpha = 0.7f))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icone, description, tint = c.onPrimaryContainer, modifier = Modifier.size(taille * 0.55f)) }
}

/**
 * Le bouton son d'un mot : le [RondSon] (ou une pastille « Écouter » avec [texte], plus utilisée dans l'appli).
 * Sans pack, une icône de téléchargement mène aux Sons hors ligne. [auto] : le mot se joue tout seul à l'apparition.
 */
@Composable
fun BoutonSon(motId: Int, modifier: Modifier = Modifier, texte: Boolean = false, auto: Boolean = false, taille: Dp = TAILLE_SON) {
    val ctx = LocalContexte.current
    // Se met à jour quand un pack est téléchargé ou supprimé.
    val revision by ctx.telechargements.diskVersion.collectAsStateWithLifecycle()
    val etat = remember(motId, revision) { ctx.etatSon(motId) }
    if (etat == EtatSon.SANS_ENREGISTREMENT) return
    if (auto && etat == EtatSon.DISPONIBLE) LaunchedEffect(motId) { ctx.jouerMot(motId) }
    val c = MaterialTheme.colorScheme
    val action = { if (etat == EtatSon.DISPONIBLE) ctx.jouerMot(motId) else ctx.ouvrirSons("mots") }
    val icone = if (etat == EtatSon.DISPONIBLE) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.CloudDownload
    val description = if (etat == EtatSon.DISPONIBLE) "Écouter" else "Télécharger les sons"
    if (texte) {
        Row(
            modifier.clip(CircleShape).background(c.primaryContainer.copy(alpha = 0.7f)).clickable(onClick = action)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icone, null, tint = c.onPrimaryContainer, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (etat == EtatSon.DISPONIBLE) "Écouter" else "Télécharger le son",
                color = c.onPrimaryContainer,
                style = MaterialTheme.typography.labelLarge
            )
        }
    } else {
        RondSon(action, description, modifier, taille, icone)
    }
}

/**
 * La prononciation d'un mot (si elle est affichée) avec son bouton son à côté.
 * [son] faux : la prononciation seule (la fiche d'un mot met le bouton son dans sa rangée d'actions).
 */
@Composable
fun Prononciation(mot: Word, modifier: Modifier = Modifier, auto: Boolean = false, son: Boolean = true) {
    val affichage = LocalAffichage.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (affichage.phonetique) {
            Text(
                if (affichage.phonetiqueAcademique) mot.academicPhonetic else mot.frenchPhonetic,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (son) BoutonSon(mot.id, auto = auto)
    }
}

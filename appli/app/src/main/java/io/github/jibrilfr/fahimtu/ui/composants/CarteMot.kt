package io.github.jibrilfr.fahimtu.ui.composants

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.ui.Ecran
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.mots.AideMemoire
import io.github.jibrilfr.fahimtu.ui.mots.BlocVerset
import io.github.jibrilfr.fahimtu.ui.theme.LocalCouleurs

/** La forme des cartes de mots (révision, présentation, jeu Cartes). */
val FormeCarte = RoundedCornerShape(36.dp)

/** Le haut d'une carte : une pastille (statut, « Nouveau mot 1 / 5 ») et le marque-page « Garder ». */
@Composable
fun EnTeteCarte(motId: Int, pastille: String?) {
    val ctx = LocalContexte.current
    val garde = ctx.progression.cards.collectAsStateWithLifecycle().value[motId]?.kept == true
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (pastille != null) {
            Text(
                pastille,
                Modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(Modifier.weight(1f))
        val repere = rememberRepere()
        IconButton(onClick = { ctx.garder(motId, repere.centre) }) {
            IconeGarder(
                garde,
                if (garde) "Retirer des mots gardés" else "Garder ce mot",
                teinte = if (garde) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                repere = repere
            )
        }
    }
}

/**
 * Le contenu d'une carte de mot, comme dans la maquette : le mot en grand, son sens, la prononciation avec le son,
 * le verset d'exemple, et « Je le connais déjà ». Ni racine ni nombre d'occurrences : ils sont sur la fiche du mot.
 */
@Composable
fun ContenuCarteMot(
    mot: Word,
    pastille: String?,
    autoSon: Boolean = true,
    connuDeja: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    /** Couleur du mot arabe. Null : la couleur de sa nature. La séance la laisse neutre (décision du 16/12/2026). */
    couleurArabe: Color? = null
) {
    val ctx = LocalContexte.current
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        EnTeteCarte(mot.id, pastille)
        TexteArabe(mot.arabic, taille = 64f, couleur = couleurArabe ?: LocalCouleurs.current.nature(mot.category), interligne = 1.4f)
        Text(mot.meaning, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Prononciation(mot, auto = autoSon)
        mot.knownInFrench?.let { AideMemoire("Tu connais sûrement déjà ce mot : $it") }
        io.github.jibrilfr.fahimtu.ui.seance.FormesDesModules(mot)
        Reference.parse(mot.example)?.let { ref ->
            BlocVerset(ref, tailleArabe = 20f)
            TextButton(onClick = { ctx.nav.ouvrir(Ecran.Fiche(mot.id, ref)) }) { Text("Voir le mot dans son verset") }
        }
        if (connuDeja != null) {
            TextButton(onClick = connuDeja) {
                Text(
                    "Je le connais déjà",
                    style = MaterialTheme.typography.titleSmall,
                    textDecoration = TextDecoration.Underline,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        // De la marge sous « Je le connais déjà » : avec une grande police, il reste visible en faisant défiler, même
        // quand un message du bas (« Marqué comme su · Annuler », 4 secondes) se pose sur le bas de la carte.
        Spacer(Modifier.height(64.dp))
    }
}

/** Le recto d'une carte : le mot seul, en grand. La phonétique n'apparaît jamais du côté question. */
@Composable
fun RectoCarte(texte: @Composable () -> Unit, consigne: String, motId: Int, pastille: String?) {
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        EnTeteCarte(motId, pastille)
        Spacer(Modifier.weight(1f))
        texte()
        Spacer(Modifier.weight(1f))
        Text(
            consigne,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
    }
}

/**
 * Les deux gros boutons Pas su / Su de la maquette, collés l'un à l'autre. [detailPasSu] et [detailSu] :
 * quand le mot reviendra (seulement en révision : dans les jeux, seuls les ratés comptent).
 */
@Composable
fun BoutonsSuPasSu(detailPasSu: String?, detailSu: String?, pasSu: () -> Unit, su: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(80.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        BoutonReponse(
            "Pas su",
            detailPasSu,
            Icons.Rounded.Close,
            RoundedCornerShape(28.dp, 10.dp, 10.dp, 28.dp),
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurface,
            pasSu
        )
        BoutonReponse(
            "Su",
            detailSu,
            Icons.Rounded.Done,
            RoundedCornerShape(10.dp, 28.dp, 28.dp, 10.dp),
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.onPrimary,
            su
        )
    }
}

@Composable
private fun RowScope.BoutonReponse(
    titre: String,
    detail: String?,
    icone: androidx.compose.ui.graphics.vector.ImageVector,
    forme: RoundedCornerShape,
    fond: Color,
    texte: Color,
    onClick: () -> Unit
) {
    Column(
        Modifier.weight(1f).fillMaxWidth().clip(forme).background(fond).clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icone, null, tint = texte, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(titre, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = texte)
        }
        if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = texte.copy(alpha = 0.8f))
    }
}

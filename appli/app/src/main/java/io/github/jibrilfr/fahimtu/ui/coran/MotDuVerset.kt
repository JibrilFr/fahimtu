package io.github.jibrilfr.fahimtu.ui.coran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import io.github.jibrilfr.fahimtu.ui.composants.LocalAffichage
import io.github.jibrilfr.fahimtu.ui.theme.PoliceArabe
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.donnees.MotCoran
import io.github.jibrilfr.fahimtu.donnees.Piece
import io.github.jibrilfr.fahimtu.donnees.Reference
import io.github.jibrilfr.fahimtu.ui.Ecran
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.theme.LocalCouleurs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Haut de la fiche ouverte depuis le Coran (cahier des charges, §7) : le mot tel qu'il est écrit dans le verset,
 * son sens ici, son découpage en morceaux colorés, et les boutons mot précédent / suivant.
 */
@Composable
fun BlocMotDuVerset(ref: Reference) {
    val ctx = LocalContexte.current
    val cartes by ctx.progression.cartes.collectAsStateWithLifecycle()
    val donnees by produceState<Pair<MotCoran, List<MotCoran>>?>(null, ref) {
        value = withContext(Dispatchers.IO) {
            val versets = ctx.base.motsDeSourate(ref.sourate)
            val tous = versets.flatten()
            tous.firstOrNull { it.reference.verset == ref.verset && it.reference.position == ref.position }?.let { it to tous }
        }
    }
    val (mot, tous) = donnees ?: return
    val base = ctx.base.mot(mot.motId)
    val couleurs = LocalCouleurs.current
    val c = MaterialTheme.colorScheme
    val parCle = remember(ctx.base) { ctx.base.morceaux.associateBy { it.cle } }
    val garde = cartes[mot.motId]?.garde == true
    val index = tous.indexOf(mot)

    fun couleurPiece(p: Piece): Color = when (p.role) {
        "prefixe" -> c.tertiary
        "suffixe" -> c.secondary
        else -> base?.let { couleurs.nature(it.categorie) } ?: c.primary
    }

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // Le mot découpé en morceaux colorés, d'un seul tenant pour garder les liaisons entre les lettres.
        val echelle = LocalAffichage.current.tailleArabe
        Text(
            buildAnnotatedString { mot.pieces.forEach { p -> withStyle(SpanStyle(color = couleurPiece(p))) { append(p.forme) } } },
            style = TextStyle(fontFamily = PoliceArabe, fontSize = (46 * echelle).sp, lineHeight = (46 * echelle * 1.9f).sp,
                textDirection = TextDirection.Rtl),
        )
        mot.sensIci?.trimEnd(',', ';', '.', ' ')?.let {
            Text("« $it »", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text("dans ce verset", style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
        }
        Text(
            "Sourate ${ref.sourate}, verset ${ref.verset} · mot ${ref.position}",
            style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val repere = io.github.jibrilfr.fahimtu.ui.composants.rememberRepere()
            FilledTonalButton(onClick = { ctx.garder(mot.motId, repere.centre) }) {
                io.github.jibrilfr.fahimtu.ui.composants.IconeGarder(garde, null, Modifier.size(18.dp), repere = repere)
                Spacer(Modifier.width(6.dp)); Text(if (garde) "Gardé" else "Garder")
            }
            io.github.jibrilfr.fahimtu.ui.composants.BoutonSon(mot.motId, texte = true)
        }
    }

    // Une phrase par morceau.
    if (mot.pieces.size > 1 || mot.pieces.any { it.cle != null }) {
        Spacer(Modifier.height(16.dp))
        Text("Le mot dans ce verset", style = MaterialTheme.typography.titleMedium, color = c.primary)
        Spacer(Modifier.height(6.dp))
        mot.pieces.forEach { p ->
            val explication: String = when (p.role) {
                "mot" -> buildString {
                    append("Le mot de base : ")
                    append(base?.let { "${it.arabe}, « ${it.sens} »" } ?: "")
                    p.cle?.let { k -> parCle[k]?.let { append(". ").append(it.nom.replaceFirstChar(Char::uppercase)).append(" : ").append(it.explication) } }
                }
                else -> p.cle?.let { k -> parCle[k]?.let { "${it.nom} : ${it.explication}" } }
                    ?: p.motId?.let { id -> ctx.base.mot(id)?.let { "${it.arabe} : ${it.sens}" } } ?: ""
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.widthIn(min = 64.dp).clip(RoundedCornerShape(12.dp)).background(couleurPiece(p).copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) { TexteArabe(p.forme, taille = 24f, couleur = couleurPiece(p)) }
                Spacer(Modifier.width(12.dp))
                Text(explication, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
        TextButton(onClick = { ctx.nav.ouvrir(Ecran.LeconPetitsMots) }) { Text("Revoir la leçon « Les petits mots collés »") }
    }

    // Lire le verset mot par mot sans fermer la fiche, dans le sens de lecture arabe : le mot suivant est à gauche.
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        val precedent = tous.getOrNull(index - 1)
        val suivant = tous.getOrNull(index + 1)
        TextButton(onClick = { suivant?.let { ctx.nav.remplacer(Ecran.Fiche(it.motId, it.reference)) } }, enabled = suivant != null) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Mot suivant")
        }
        TextButton(onClick = { precedent?.let { ctx.nav.remplacer(Ecran.Fiche(it.motId, it.reference)) } }, enabled = precedent != null) {
            Text("Mot précédent"); Spacer(Modifier.width(4.dp)); Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(18.dp))
        }
    }
}

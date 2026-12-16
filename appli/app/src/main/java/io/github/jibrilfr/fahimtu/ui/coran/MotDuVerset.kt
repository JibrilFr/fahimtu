package io.github.jibrilfr.fahimtu.ui.coran

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.audio.EcouteMot
import io.github.jibrilfr.fahimtu.audio.Lecteur
import io.github.jibrilfr.fahimtu.donnees.MotCoran
import io.github.jibrilfr.fahimtu.donnees.Piece
import io.github.jibrilfr.fahimtu.donnees.Reference
import io.github.jibrilfr.fahimtu.ui.Ecran
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.LocalAffichage
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.mots.arabeIsole
import io.github.jibrilfr.fahimtu.ui.theme.LocalCouleurs
import io.github.jibrilfr.fahimtu.ui.theme.PoliceArabe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Le mot du verset, avec ses voisins (pour avancer mot par mot) et sa place dans le verset. */
private class MotEtVoisins(val mot: MotCoran, val tous: List<MotCoran>, val dernierDuVerset: Boolean)

/**
 * Haut de la fiche ouverte depuis le Coran (cahier des charges, §7) : le mot tel qu'il est écrit dans le verset,
 * sa prononciation ici, son sens ici, son découpage en morceaux colorés, et les boutons mot précédent / suivant.
 */
@Composable
fun BlocMotDuVerset(ref: Reference) {
    val ctx = LocalContexte.current
    val cartes by ctx.progression.cartes.collectAsStateWithLifecycle()
    val donnees by produceState<MotEtVoisins?>(null, ref) {
        value = withContext(Dispatchers.IO) {
            val versets = ctx.base.motsDeSourate(ref.sourate)
            val tous = versets.flatten()
            tous.firstOrNull { it.reference.verset == ref.verset && it.reference.position == ref.position }?.let { m ->
                MotEtVoisins(m, tous, versets.getOrNull(ref.verset - 1)?.lastOrNull() == m)
            }
        }
    }
    val d = donnees ?: return
    val mot = d.mot
    val tous = d.tous
    val base = ctx.base.mot(mot.motId)
    val couleurs = LocalCouleurs.current
    val affichage = LocalAffichage.current
    val c = MaterialTheme.colorScheme
    val parCle = remember(ctx.base) { ctx.base.morceaux.associateBy { it.cle } }
    val garde = cartes[mot.motId]?.garde == true
    val index = tous.indexOf(mot)
    val portee = rememberCoroutineScope()

    fun couleurPiece(p: Piece): Color = when (p.role) {
        "prefixe" -> c.tertiary
        "suffixe" -> c.secondary
        else -> base?.let { couleurs.nature(it.categorie) } ?: c.primary
    }

    // Lire le verset mot par mot sans fermer la fiche. En haut, à une place fixe, dans le sens de lecture de
    // l'arabe : le mot suivant est à gauche, le précédent à droite.
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        val precedent = tous.getOrNull(index - 1)
        val suivant = tous.getOrNull(index + 1)
        TextButton(onClick = { suivant?.let { ctx.nav.remplacer(Ecran.Fiche(it.motId, it.reference)) } }, enabled = suivant != null) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Mot suivant")
        }
        TextButton(onClick = { precedent?.let { ctx.nav.remplacer(Ecran.Fiche(it.motId, it.reference)) } }, enabled = precedent != null) {
            Text("Mot précédent"); Spacer(Modifier.width(4.dp)); Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(18.dp))
        }
    }

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // Le mot découpé en morceaux colorés, d'un seul tenant pour garder les liaisons entre les lettres.
        val echelle = affichage.tailleArabe
        Text(
            buildAnnotatedString { mot.pieces.forEach { p -> withStyle(SpanStyle(color = couleurPiece(p))) { append(p.forme) } } },
            style = TextStyle(fontFamily = PoliceArabe, fontSize = (46 * echelle).sp, lineHeight = (46 * echelle * 1.9f).sp,
                textDirection = TextDirection.Rtl),
        )
        // La prononciation du mot tel qu'il est dans le verset (pas celle de la forme de base, plus bas).
        if (affichage.phonetique) {
            val r = mot.reference
            val prononciation = remember(mot, affichage.phonetiqueAcademique) {
                PhonetiqueVerset.transcrire(
                    mot.forme, affichage.phonetiqueAcademique, pause = d.dernierDuVerset,
                    lettresIsolees = r.position == 1 && (r.verset == 1 || (r.sourate == 42 && r.verset == 2)),
                )
            }
            Text(prononciation, style = MaterialTheme.typography.titleMedium, color = c.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        mot.sensIci?.trimEnd(',', ';', '.', ' ')?.let {
            Text("« $it »", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            // Le mot à mot peut différer de la traduction du verset (« Tous les compliments » contre « Louange ») : on le dit.
            Text("mot à mot, dans ce verset", style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
        }
        Text(
            "Sourate ${ref.sourate}, verset ${ref.verset} · mot ${ref.position}",
            style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            val repere = io.github.jibrilfr.fahimtu.ui.composants.rememberRepere()
            FilledTonalButton(onClick = { ctx.garder(mot.motId, repere.centre) }) {
                io.github.jibrilfr.fahimtu.ui.composants.IconeGarder(garde, null, Modifier.size(18.dp), repere = repere)
                Spacer(Modifier.width(6.dp)); Text(if (garde) "Gardé" else "Garder")
            }
            // On entend le mot exactement comme dans le verset, découpé dans la récitation.
            // Le son de la forme de base reste plus bas, à côté de sa prononciation.
            Row(
                Modifier.clip(CircleShape).background(c.primaryContainer.copy(alpha = 0.7f))
                    .clickable(onClickLabel = "Écouter ce mot dans le verset") {
                        portee.launch {
                            when (ctx.lecteur.jouerMotDuVerset(mot.reference, ctx.reglages.valeur.recitateur)) {
                                EcouteMot.LANCEE -> Unit
                                EcouteMot.HORS_CONNEXION -> ctx.message(Lecteur.PAS_DE_CONNEXION, "Ouvrir") { ctx.ouvrirSons() }
                                EcouteMot.SANS_MINUTAGE -> {
                                    ctx.jouerMot(mot.motId)
                                    ctx.message("Ce mot n'a pas de minutage : tu entends sa forme de base")
                                }
                            }
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = c.onPrimaryContainer, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Écouter ici", color = c.onPrimaryContainer, style = MaterialTheme.typography.labelLarge)
            }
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
                Text(explication.arabeIsole(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
        TextButton(onClick = { ctx.nav.ouvrir(Ecran.LeconPetitsMots) }) { Text("Revoir la leçon « Les petits mots collés »") }
    }
}

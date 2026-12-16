package io.github.jibrilfr.fahimtu.ui.alphabet

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.ui.Contexte
import io.github.jibrilfr.fahimtu.ui.Ecran
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.composants.TitreEcran
import kotlinx.coroutines.delay
import java.io.File

const val LECON_VOYELLES = "alphabet:voyelles"
const val LECON_MOTS = "alphabet:mots"
fun cleFamille(f: Famille) = "alphabet:${f.cle}"

/** Le son d'une syllabe (pack Alphabet), ou null s'il n'est pas téléchargé. */
fun Contexte.sonSyllabe(l: Lettre, v: Voyelle): File? =
    File(app.filesDir, "packs/alphabet/%02d_%s.mp3".format(l.numero, v.code)).takeIf { it.exists() }

/** Joue la syllabe ; sans pack, propose de le télécharger. */
fun Contexte.jouerSyllabe(l: Lettre, v: Voyelle) {
    val f = sonSyllabe(l, v)
    if (f != null) lecteur.jouerFichier(f) else message("Télécharge le pack son « Alphabet » dans Réglages → Sons hors ligne")
}

/** Onglet Alphabet (cahier des charges, §10) : « Leçons » · « Toutes les lettres ». */
@Composable
fun EcranAlphabet() {
    val ctx = LocalContexte.current
    var vue by rememberSaveable { mutableStateOf(0) }
    val lecons by ctx.progression.lecons.collectAsStateWithLifecycle()
    val revision by ctx.telechargements.revision.collectAsStateWithLifecycle()
    val sons = remember(revision) { ctx.telechargements.installe("alphabet") }

    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 16.dp, bottom = 128.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(span = { GridItemSpan(4) }) {
            Column {
                TitreEcran("Alphabet", Modifier.padding(start = 4.dp, bottom = 12.dp))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("Leçons", "Toutes les lettres").forEachIndexed { i, t ->
                        SegmentedButton(vue == i, { vue = i }, SegmentedButtonDefaults.itemShape(i, 2)) { Text(t) }
                    }
                }
                if (!sons) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .clickable { ctx.nav.ouvrir(Ecran.Telechargements) }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.CloudDownload, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        Spacer(Modifier.width(12.dp))
                        Text("Télécharge le pack son « Alphabet » (moins de 1 Mo) pour entendre les lettres.",
                            color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        if (vue == 0) {
            val faites = FAMILLES.filter { cleFamille(it) in lecons }
            val lettresSues = faites.sumOf { it.lettres.size }
            val tout = faites.size == FAMILLES.size && LECON_VOYELLES in lecons && LECON_MOTS in lecons
            item(span = { GridItemSpan(4) }) {
                Column {
                    if (tout) FinAlphabet()
                    TitreEtape("1. Les 28 lettres", "$lettresSues / 28 lettres")
                }
            }
            items(FAMILLES, span = { GridItemSpan(2) }) { f ->
                val faite = cleFamille(f) in lecons
                val premiereAFaire = FAMILLES.firstOrNull { cleFamille(it) !in lecons } == f
                TuileLecon(f.titre, if (faite) "Faite" else if (premiereAFaire) "À faire maintenant" else "À venir", faite, arabe = true) {
                    ctx.nav.ouvrir(Ecran.LeconAlphabet(f.cle))
                }
            }
            item(span = { GridItemSpan(4) }) { TitreEtape("2. Voyelles et signes", null) }
            item(span = { GridItemSpan(4) }) {
                TuileLecon("Voyelles courtes et longues, soukoun, shadda, tanwin", if (LECON_VOYELLES in lecons) "Faite" else "بَ بِ بُ · بَا · بْ · بّ · بٌ",
                    LECON_VOYELLES in lecons, icone = Icons.Outlined.Spellcheck) { ctx.nav.ouvrir(Ecran.LeconAlphabet("voyelles")) }
            }
            item(span = { GridItemSpan(4) }) { TitreEtape("3. Lire de vrais mots du Coran", null) }
            item(span = { GridItemSpan(4) }) {
                TuileLecon("Lis des mots de ta liste de vocabulaire", if (LECON_MOTS in lecons) "Faite" else "رَبّ · يَوْم · كِتَاب…",
                    LECON_MOTS in lecons, icone = Icons.Outlined.MenuBook) { ctx.nav.ouvrir(Ecran.LeconAlphabet("mots")) }
            }
        } else {
            item(span = { GridItemSpan(4) }) { ChoixVoyelle() }
            // Tableau de référence : ordre alphabétique traditionnel, de droite à gauche.
            items(LETTRES.chunked(4).flatMap { it.reversed() }, key = { it.numero }) { l -> CaseLettre(l) }
        }
    }
}

/** La voyelle choisie au-dessus de la grille (a · i · ou). */
private var voyelleGrille by mutableStateOf(Voyelle.A)

@Composable
private fun ChoixVoyelle() {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        Voyelle.entries.forEachIndexed { i, v ->
            SegmentedButton(voyelleGrille == v, { voyelleGrille = v }, SegmentedButtonDefaults.itemShape(i, 3)) { Text(v.son) }
        }
    }
}

@Composable
private fun CaseLettre(l: Lettre) {
    val ctx = LocalContexte.current
    var allumee by remember { mutableStateOf(false) }
    LaunchedEffect(allumee) { if (allumee) { delay(900); allumee = false } }
    val fond by animateColorAsState(
        if (allumee) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow, label = "case",
    )
    run {
        Column(
            Modifier.aspectRatio(0.8f).clip(RoundedCornerShape(20.dp)).background(fond)
                .clickable { allumee = true; ctx.jouerSyllabe(l, voyelleGrille) }.padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            TexteArabe(if (voyelleGrille == Voyelle.A && !allumee) l.arabe else l.syllabe(voyelleGrille), taille = 30f, interligne = 1.45f)
            Text(l.nom, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun TitreEtape(titre: String, detail: String?) {
    Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 2.dp, start = 4.dp), verticalAlignment = Alignment.Bottom) {
        Text(titre, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TuileLecon(
    titre: String,
    etat: String,
    faite: Boolean,
    arabe: Boolean = false,
    icone: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(if (faite) c.primaryContainer.copy(alpha = 0.6f) else c.surfaceContainerLow)
            .clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icone != null) { Icon(icone, null, tint = c.primary); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f)) {
            if (arabe) TexteArabe(titre, taille = 28f) else Text(titre, style = MaterialTheme.typography.titleSmall)
            Text(etat, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
        }
        Icon(if (faite) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked, null,
            tint = if (faite) c.primary else c.outline, modifier = Modifier.size(20.dp))
    }
}

/** « Bravo, tu sais lire ! » avec le bouton « Masquer l'onglet » : l'onglet ne disparaît pas tout seul. */
@Composable
private fun FinAlphabet() {
    val ctx = LocalContexte.current
    Column(
        Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.tertiaryContainer).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Bravo, tu sais lire !", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onTertiaryContainer)
        Text("Tu peux masquer cet onglet. Il se remet dans les Réglages si tu veux réviser.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            ctx.reglages.modifier { it.copy(ongletAlphabet = false) }
            ctx.nav.onglet = io.github.jibrilfr.fahimtu.ui.Onglet.ACCUEIL
        }) { Text("Masquer l'onglet") }

    }
}

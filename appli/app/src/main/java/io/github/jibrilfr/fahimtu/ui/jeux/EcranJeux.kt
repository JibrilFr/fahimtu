package io.github.jibrilfr.fahimtu.ui.jeux

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.donnees.Categorie
import io.github.jibrilfr.fahimtu.ui.Ecran
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.TitreEcran

fun TypeJeu.icone(): ImageVector = when (this) {
    TypeJeu.CARTES -> Icons.Rounded.Style
    TypeJeu.QUIZ -> Icons.Rounded.Quiz
    TypeJeu.PAIRES -> Icons.Rounded.SwapHoriz
    TypeJeu.SPRINT -> Icons.Rounded.Bolt
    TypeJeu.CONTEXTE -> Icons.Rounded.AutoStories
    TypeJeu.RACINES -> Icons.Rounded.AccountTree
    TypeJeu.ECOUTE -> Icons.Rounded.Headphones
    TypeJeu.PLURIELS -> Icons.Rounded.Layers
    TypeJeu.FORMES -> Icons.Rounded.Extension
}

/** Nombre minimum de mots pour lancer une partie (il faut au moins 5 mots pour Paires). */
const val MOTS_MINIMUM = 5

/** Onglet Jeux (cahier des charges, §8) : « Avec : Mes mots ▾ », le nombre de questions, puis une tuile par jeu. */
@Composable
fun EcranJeux() {
    val ctx = LocalContexte.current
    val context = LocalContext.current
    val cartes by ctx.progression.cartes.collectAsStateWithLifecycle()
    val reglages by ctx.reglages.reglages.collectAsStateWithLifecycle()
    var source by rememberSaveable { mutableStateOf("mes") }
    var nombre by rememberSaveable { mutableStateOf(10) }
    val mots = remember(source, cartes) { SourceMots.mots(source, ctx.base, cartes) }
    val themes = remember(ctx.base) { ctx.base.mots.mapNotNull { it.theme }.distinct().sorted() }
    val audio = remember(reglages) { ctx.audioMotsDisponible() }

    fun raison(jeu: TypeJeu): String? = when {
        jeu == TypeJeu.ECOUTE && !audio -> "Touche ici pour télécharger le pack son « Mots »"
        jeu == TypeJeu.PLURIELS && !reglages.modulePluriels -> "Active le module Pluriels dans les Réglages"
        jeu == TypeJeu.FORMES && !reglages.moduleFormes -> "Active le module Formes des verbes dans les Réglages"
        mots.size < MOTS_MINIMUM -> null // message global plus bas
        else -> null
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 16.dp, bottom = 128.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(2) }) { TitreEcran("Jeux", Modifier.padding(start = 4.dp, bottom = 4.dp)) }
        item(span = { GridItemSpan(2) }) {
            Column {
                // 1. Quels mots : trois choix expliqués, en tuiles à coche.
                val bases = SourceMots.BASES
                io.github.jibrilfr.fahimtu.ui.composants.ListeChoix(
                    bases.map { it.second to it.third }, bases.indexOfFirst { it.first == SourceMots.base(source) }.coerceAtLeast(0),
                ) { i -> source = bases[i].first + (SourceMots.filtre(source)?.let { "|$it" } ?: "") }
                Spacer(Modifier.height(10.dp))
                // 2. Un filtre en option, et le nombre de questions.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ChoixFiltre(SourceMots.filtre(source), themes) { f ->
                        source = SourceMots.base(source) + (f?.let { "|$it" } ?: "")
                    }
                    Spacer(Modifier.weight(1f))
                    SingleChoiceSegmentedButtonRow {
                        listOf(10, 20).forEachIndexed { i, n ->
                            SegmentedButton(nombre == n, { nombre = n }, SegmentedButtonDefaults.itemShape(i, 2)) { Text("$n") }
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("questions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (mots.size < MOTS_MINIMUM) PasAssezDeMots(source, mots.size) { source = it }
            }
        }
        // Les jeux indisponibles (module désactivé, pack son absent) passent en bas.
        val jeux = TypeJeu.entries.sortedBy { raison(it) != null }
        items(jeux) { jeu ->
            val r = raison(jeu)
            val possible = r == null && mots.size >= MOTS_MINIMUM
            val record = if (jeu == TypeJeu.SPRINT || jeu == TypeJeu.PAIRES) Jeux.record(context, jeu) else null
            // Écoute sans pack son : la tuile mène directement au bon pack.
            val sansSon = jeu == TypeJeu.ECOUTE && !audio
            Tuile(jeu, r, record, possible || sansSon) {
                if (sansSon) ctx.ouvrirSons("mots") else ctx.nav.ouvrir(Ecran.Jeu(jeu, source, nombre))
            }
        }
    }
}

/** Durée indicative d'une partie de 10 questions. */
private fun TypeJeu.duree(): String = when (this) {
    TypeJeu.SPRINT -> "1 min"
    TypeJeu.PAIRES -> "~1 min"
    TypeJeu.CARTES, TypeJeu.CONTEXTE -> "~3 min"
    else -> "~2 min"
}

/** Le filtre en option : palier, nature ou thème, dans un panneau en sections. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ChoixFiltre(filtre: String?, themes: List<String>, choisir: (String?) -> Unit) {
    var ouvert by remember { mutableStateOf(false) }
    androidx.compose.material3.FilterChip(
        selected = filtre != null,
        onClick = { ouvert = true },
        label = { Text(filtre?.let { SourceMots.libelleFiltre(it) } ?: "Filtrer") },
        trailingIcon = { Icon(Icons.Rounded.ArrowDropDown, null) },
    )
    if (ouvert) {
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { ouvert = false }) {
            androidx.compose.foundation.lazy.LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
                fun section(titre: String, cles: List<String?>) {
                    item { Text(titre, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp, start = 4.dp)) }
                    item {
                        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            cles.forEach { k ->
                                androidx.compose.material3.FilterChip(
                                    selected = k == filtre, onClick = { choisir(k); ouvert = false },
                                    label = { Text(k?.let { SourceMots.libelleFiltre(it) } ?: "Aucun filtre") },
                                )
                            }
                        }
                    }
                }
                section("Tous", listOf(null))
                section("Par palier", listOf("p80", "p90", "p95"))
                section("Par nature", Categorie.entries.map { "c:${it.name}" })
                section("Par thème", themes.map { "t:$it" })
            }
        }
    }
}

/** Pas assez de mots : on dit pourquoi, et on propose quoi faire. */
@Composable
private fun PasAssezDeMots(source: String, n: Int, changer: (String) -> Unit) {
    val ctx = LocalContexte.current
    Column(
        Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer).padding(18.dp),
    ) {
        Text(
            when {
                SourceMots.base(source) == "mes" && SourceMots.filtre(source) == null ->
                    "Tu n'as pas encore vu assez de mots pour jouer (il en faut $MOTS_MINIMUM)."
                SourceMots.base(source) == "garde" && SourceMots.filtre(source) == null ->
                    "Tu as gardé $n mot${if (n > 1) "s" else ""} : il en faut au moins $MOTS_MINIMUM pour jouer."
                else -> "Seulement $n mot${if (n > 1) "s" else ""} avec ce choix : il en faut au moins $MOTS_MINIMUM."
            },
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (SourceMots.base(source) == "mes") {
                androidx.compose.material3.Button(onClick = { ctx.nav.ouvrir(Ecran.Seance(io.github.jibrilfr.fahimtu.ui.TypeSeance.TOUT)) }) {
                    Text("Faire une séance")
                }
            }
            androidx.compose.material3.OutlinedButton(onClick = { changer("tous" + (SourceMots.filtre(source)?.let { "|$it" } ?: "")) }) {
                Text("Jouer avec tous les mots")
            }
        }
    }
}

@Composable
private fun Tuile(jeu: TypeJeu, raison: String?, record: Int?, possible: Boolean, lancer: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().heightIn(min = 150.dp).clip(RoundedCornerShape(28.dp))
            .background(if (possible) c.surfaceContainerLow else c.surfaceContainerLow.copy(alpha = 0.6f))
            .clickable(enabled = possible, onClick = lancer)
            .padding(16.dp)
            .alpha(if (possible) 1f else 0.55f),
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(c.primaryContainer),
            contentAlignment = Alignment.Center,
        ) { Icon(jeu.icone(), null, tint = c.onPrimaryContainer) }
        Spacer(Modifier.height(12.dp))
        Text(jeu.titre, style = MaterialTheme.typography.titleMedium)
        Text(raison ?: jeu.description, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
        if (raison == null) Text(jeu.duree(), style = MaterialTheme.typography.labelSmall, color = c.primary, modifier = Modifier.padding(top = 4.dp))
        if (record != null) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.EmojiEvents, null, Modifier.size(16.dp), tint = c.primary)
                Spacer(Modifier.width(4.dp))
                Text(Jeux.formaterRecord(jeu, record), style = MaterialTheme.typography.labelMedium, color = c.primary)
            }
        }
    }
}

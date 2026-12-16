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
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.EmojiEvents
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
    TypeJeu.CARTES -> Icons.Outlined.Style
    TypeJeu.QUIZ -> Icons.Outlined.Quiz
    TypeJeu.PAIRES -> Icons.Outlined.SwapHoriz
    TypeJeu.SPRINT -> Icons.Outlined.Bolt
    TypeJeu.CONTEXTE -> Icons.Outlined.AutoStories
    TypeJeu.RACINES -> Icons.Outlined.AccountTree
    TypeJeu.ECOUTE -> Icons.Outlined.Headphones
    TypeJeu.PLURIELS -> Icons.Outlined.Layers
    TypeJeu.FORMES -> Icons.Outlined.Extension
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
        jeu == TypeJeu.ECOUTE && !audio -> "Télécharge le pack son « Mots » dans les Réglages"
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
                ChoixSource(source, themes) { source = it }
                Spacer(Modifier.height(10.dp))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf(10, 20).forEachIndexed { i, n ->
                        SegmentedButton(nombre == n, { nombre = n }, SegmentedButtonDefaults.itemShape(i, 2)) { Text("$n questions") }
                    }
                }
                if (mots.size < MOTS_MINIMUM) {
                    Text(
                        if (source == "mes") "Il te faut au moins $MOTS_MINIMUM mots vus pour jouer. Fais ta première séance depuis l'Accueil, " +
                            "ou choisis « Les mots du palier 80 % »."
                        else "Pas assez de mots ici (${mots.size}). Choisis une autre liste.",
                        Modifier.padding(top = 12.dp, start = 4.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        // Les jeux indisponibles (module désactivé, pack son absent) passent en bas.
        val jeux = TypeJeu.entries.sortedBy { raison(it) != null }
        items(jeux) { jeu ->
            val r = raison(jeu)
            val possible = r == null && mots.size >= MOTS_MINIMUM
            val record = if (jeu == TypeJeu.SPRINT || jeu == TypeJeu.PAIRES) Jeux.record(context, jeu) else null
            Tuile(jeu, r, record, possible) { ctx.nav.ouvrir(Ecran.Jeu(jeu, source, nombre)) }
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

/** « Avec : … » : un panneau en sections (mes mots, paliers, natures, thèmes) plutôt qu'une longue liste. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ChoixSource(source: String, themes: List<String>, choisir: (String) -> Unit) {
    var ouvert by remember { mutableStateOf(false) }
    Row(
        Modifier.clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable { ouvert = true }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Avec : ", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(SourceMots.libelle(source), style = MaterialTheme.typography.titleSmall)
        Icon(Icons.Outlined.ArrowDropDown, null)
    }
    if (ouvert) {
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { ouvert = false }) {
            androidx.compose.foundation.lazy.LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
                fun section(titre: String, cles: List<String>) {
                    item { Text(titre, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp, start = 4.dp)) }
                    item {
                        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            cles.forEach { k ->
                                androidx.compose.material3.FilterChip(
                                    selected = k == source, onClick = { choisir(k); ouvert = false },
                                    label = { Text(SourceMots.libelle(k)) },
                                )
                            }
                        }
                    }
                }
                section("Mes mots", listOf("mes", "liste"))
                section("Par palier", listOf("p80", "p90", "p95"))
                section("Par nature", Categorie.entries.map { "c:${it.name}" })
                section("Par thème", themes.map { "t:$it" })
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
                Icon(Icons.Outlined.EmojiEvents, null, Modifier.size(16.dp), tint = c.primary)
                Spacer(Modifier.width(4.dp))
                Text(Jeux.formaterRecord(jeu, record), style = MaterialTheme.typography.labelMedium, color = c.primary)
            }
        }
    }
}

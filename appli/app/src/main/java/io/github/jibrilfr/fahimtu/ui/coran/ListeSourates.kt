package io.github.jibrilfr.fahimtu.ui.coran

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.DownloadDone
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.donnees.Recherche
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.mots.BarreTitre

/** Les 114 sourates : recherche, % compris pour chacune, dernière lue. */
@Composable
fun EcranSourates() {
    val ctx = LocalContexte.current
    val cartes by ctx.progression.cartes.collectAsStateWithLifecycle()
    var requete by rememberSaveable { mutableStateOf("") }
    val actuelle = ctx.positionCoran.sourate
    val sourates = remember(requete) {
        val q = Recherche.normaliserLatin(requete)
        ctx.base.sourates.filter {
            q.isEmpty() || it.numero.toString() == q || Recherche.normaliserLatin(it.nom).contains(q) ||
                Recherche.normaliserLatin(it.sens ?: "").contains(q)
        }
    }
    val etat = rememberLazyListState((actuelle - 3).coerceAtLeast(0))
    // Les sourates déjà téléchargées pour le récitateur choisi (récitation hors ligne).
    val revision by ctx.telechargements.revision.collectAsStateWithLifecycle()
    val recitateur = ctx.reglages.valeur.recitateur
    val telechargees by androidx.compose.runtime.produceState(emptySet<Int>(), revision, recitateur) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            ctx.base.sourates.filter { ctx.telechargements.sourateTelechargee(recitateur, it.numero, it.nbVersets) }.map { it.numero }.toSet()
        }
    }
    Column(Modifier.fillMaxSize()) {
        BarreTitre("Sourates") { ctx.nav.fermer() }
        TextField(
            requete, { requete = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            placeholder = { Text("Nom, sens ou numéro") }, leadingIcon = { Icon(Icons.Filled.Search, null) }, singleLine = true,
            shape = CircleShape,
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        )
        LazyColumn(state = etat, contentPadding = PaddingValues(16.dp)) {
            items(sourates, key = { it.numero }) { s ->
                val pct = pourcentageCompris(ctx.base.lemmesParSourate[s.numero], cartes)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                        .background(if (s.numero == actuelle) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent)
                        .clickable { ctx.ouvrirSourate(s.numero, 0); ctx.nav.fermer() }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                        Text("${s.numero}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(s.nom, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f, fill = false))
                            if (s.numero in telechargees) Icon(Icons.Outlined.DownloadDone, "Téléchargée", Modifier.padding(start = 6.dp).size(16.dp),
                                tint = MaterialTheme.colorScheme.primary)
                        }
                        Text(
                            "${s.sens ?: ""} · ${s.nbVersets} versets" + if (s.numero == actuelle) " · dernière lue" else "",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    s.nomArabe?.let { TexteArabe(it, taille = 20f, interligne = 1.4f, modifier = Modifier.padding(horizontal = 10.dp)) }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("$pct %", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        LinearProgressIndicator(
                            progress = { pct / 100f }, modifier = Modifier.width(48.dp).padding(top = 4.dp),
                            strokeCap = StrokeCap.Round, gapSize = 0.dp, drawStopIndicator = {},
                        )
                    }
                }
            }
        }
    }
}

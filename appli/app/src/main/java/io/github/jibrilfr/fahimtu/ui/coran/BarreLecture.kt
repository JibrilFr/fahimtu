package io.github.jibrilfr.fahimtu.ui.coran

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.HazeState
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.verre

/**
 * Petite barre de lecture flottante, au-dessus de la barre des onglets, tant qu'une récitation est en cours :
 * sourate et verset, pause / reprise, arrêt. La toucher ramène au verset récité.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BarreLecture(etatFlou: HazeState?, modifier: Modifier = Modifier) {
    val ctx = LocalContexte.current
    val lecture by ctx.lecteur.etat.collectAsStateWithLifecycle()
    val l = lecture ?: return
    val sourate = ctx.base.sourates.getOrNull(l.sourate - 1)
    Row(
        modifier.widthIn(max = 420.dp)
            .verre(etatFlou, CircleShape)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), CircleShape)
            .clickable { ctx.ouvrirSourate(l.sourate, l.verset) }
            .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(sourate?.nom ?: "", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                l.erreur ?: "Verset ${l.verset} · ${ctx.reglages.valeur.recitateur.libelle}",
                style = MaterialTheme.typography.bodySmall,
                color = if (l.erreur != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        FilledIconButton(
            onClick = { if (l.erreur != null) ctx.reciter(l.sourate, l.verset, sourate?.nbVersets ?: l.verset) else if (l.enLecture) ctx.lecteur.pause() else ctx.lecteur.reprendre() },
            modifier = Modifier.size(44.dp),
        ) {
            if (l.chargement) LoadingIndicator(Modifier.size(24.dp))
            else Icon(if (l.enLecture) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (l.enLecture) "Pause" else "Reprendre")
        }
        IconButton(onClick = { ctx.lecteur.arreter() }) { Icon(Icons.Rounded.Close, "Arrêter la récitation") }
    }
}

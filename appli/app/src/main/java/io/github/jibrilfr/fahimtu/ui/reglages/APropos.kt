package io.github.jibrilfr.fahimtu.ui.reglages

import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import io.github.jibrilfr.fahimtu.BuildConfigLite
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.TitreBloc
import io.github.jibrilfr.fahimtu.ui.mots.BarreTitre

private const val DEPOT = "https://github.com/JibrilFr/fahimtu"

/** Crédits et licences : chaque source de données est citée, comme ses licences le demandent. */
@Composable
fun EcranAPropos() {
    val ctx = LocalContexte.current
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        BarreTitre("Crédits et licences") { ctx.nav.fermer() }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 48.dp)) {
            Text("Fahimtu ${BuildConfigLite.version(context)} · données ${ctx.base.versionDonnees}", style = MaterialTheme.typography.titleMedium)
            Text(
                "Appli gratuite et open source, sous licence GPL-3.0. Tout fonctionne sur ton téléphone, sans compte ni publicité.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
            TextButton(onClick = {
                try { context.startActivity(Intent(Intent.ACTION_VIEW, DEPOT.toUri())) } catch (_: Exception) {}
            }) { Text("Code source sur GitHub") }

            TitreBloc("Sources des données")
            ctx.base.licences.forEach { (source, texte) ->
                Text(source, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 10.dp))
                Text(texte, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            TitreBloc("Police et bibliothèques")
            Credit("Amiri Quran", "Police de Khaled Hosny, licence SIL Open Font License 1.1.")
            Credit("Haze", "Effet de verre dépoli, par Chris Banes, licence Apache 2.0.")
            Credit("Jetpack Compose et Material 3", "Google, licence Apache 2.0.")
            Credit("FSRS", "Algorithme de révision espacée de l'Open Spaced Repetition, licence MIT.")
            Spacer(Modifier.height(16.dp))
            Text(
                "Les sens français ont été vérifiés en croisant plusieurs traductions et dictionnaires. " +
                    "Une erreur ? Écris à ${ctx.base.contact}.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Credit(titre: String, texte: String) {
    Text(titre, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 10.dp))
    Text(texte, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

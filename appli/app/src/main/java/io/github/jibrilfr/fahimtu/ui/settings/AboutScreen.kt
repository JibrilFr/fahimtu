package io.github.jibrilfr.fahimtu.ui.settings

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import io.github.jibrilfr.fahimtu.BuildConfigLite
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.components.TileGroup
import io.github.jibrilfr.fahimtu.ui.components.TitleBar

private const val REPOSITORY_URL = "https://github.com/JibrilFr/fahimtu"
private const val AUDIO_REPOSITORY_URL = "https://github.com/JibrilFr/fahimtu-audio"
private const val LETTER_NAMES_COMMONS_URL = "https://commons.wikimedia.org/wiki/File:" +
    "%D8%AD%D8%B1%D9%88%D9%81_%D8%A7%D9%84%D8%A3%D8%A8%D8%AC%D8%AF%D9%8A%D8%A9_%D8%A7%D9%84%D8%B9%D8%B1%D8%A8%D9%8A%D8%A9_" +
    "Arabic_alphabet.ogg"

/**
 * French summary of the licenses whose raw text is long or in English. The full text can still be
 * read in place (« Lire la licence complète »), as the Tanzil license requires.
 */
private val LICENSE_SUMMARIES = mapOf(
    "Tanzil" to (
        "Texte arabe du Coran : Tanzil (tanzil.net), version Uthmani 1.1, sous licence Creative Commons " +
            "Attribution 3.0. Reproduit sans aucune modification." to "https://tanzil.net/docs/text_license"
        ),
    "QUL" to ("Mot à mot français et anglais : Quranic Universal Library (qul.tarteel.ai)." to "https://qul.tarteel.ai")
)

private fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: Exception) {}
}

/** Credits and licenses: each source of texts and sounds is credited, as its licenses require. */
@Composable
fun AboutScreen(modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val context = LocalContext.current
    Column(modifier.fillMaxSize()) {
        TitleBar("Crédits et licences", onBack = { ctx.nav.close() })
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = LocalBottomPadding.current + 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TileGroup(title = "Fahimtu") {
                Tile {
                    Credit(
                        "Fahimtu ${BuildConfigLite.version(context)} · données ${ctx.database.dataVersion}",
                        "Appli gratuite et open source, sous licence GPL-3.0. Tout fonctionne sur ton téléphone, sans compte ni publicité."
                    )
                    TextButton(onClick = { openUrl(context, REPOSITORY_URL) }, modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)) {
                        Text("Code source sur GitHub")
                    }
                }
            }

            TileGroup(title = "Textes et traductions") {
                ctx.database.licenses.forEach { (source, text) ->
                    val summary = LICENSE_SUMMARIES[source]
                    Tile {
                        if (summary == null) {
                            Credit(source, text)
                        } else {
                            var fullText by rememberSaveable(source) { mutableStateOf(false) }
                            Credit(source, summary.first)
                            if (fullText) {
                                Text(
                                    text.trim(),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp)
                                )
                            }
                            Column(Modifier.padding(start = 8.dp, bottom = 4.dp)) {
                                // Only the raw license text is in English: it is offered, not imposed.
                                if (text.trimStart().startsWith("#")) {
                                    TextButton(onClick = { fullText = !fullText }) {
                                        Text(if (fullText) "Masquer la licence complète" else "Lire la licence complète (en anglais)")
                                    }
                                }
                                TextButton(onClick = { openUrl(context, summary.second) }) { Text("Site de la source") }
                            }
                        }
                    }
                }
            }

            // The sounds (specification, §14).
            TileGroup(title = "Sons") {
                Tile {
                    Credit(
                        "Récitation du Coran : EveryAyah",
                        "Un fichier par verset, téléchargé depuis everyayah.com. Récitateurs : Mishary Alafasy, " +
                            "Mahmoud Khalil Al-Husary, Mohamed Siddiq Al-Minshawi et Abdul Basit Abdul Samad."
                    )
                }
                Tile {
                    Credit(
                        "Minutage mot par mot : quran.com",
                        "Le moment où chaque mot est prononcé, pour l’allumer pendant la récitation (API publique de quran.com)."
                    )
                }
                Tile {
                    Credit(
                        "Prononciation des mots",
                        "Un extrait par mot, découpé dans la récitation de Mishary Alafasy (EveryAyah) grâce au minutage de quran.com."
                    )
                }
                Tile {
                    Credit(
                        "Sons de l’alphabet",
                        "Jeu de données « Pelafalan Huruf Hijaiyah » (Hugging Face), enregistré par des élèves de l’école " +
                            "Pondok Tahfidz Yanbu’ul Qur’an (Indonésie), licence AFL-3.0."
                    )
                }
                Tile {
                    Credit(
                        "Noms des lettres",
                        "Voix d’Ibraheem alex (Wikipédia en arabe), enregistrement « Arabic alphabet » de Wikimedia Commons, " +
                            "licence GNU Free Documentation License (GFDL) 1.2 ou ultérieure. Découpé en un fichier par lettre " +
                            "et mis au même volume ; le texte de la licence est dans le pack."
                    )
                    Column(Modifier.padding(start = 8.dp, bottom = 4.dp)) {
                        TextButton(onClick = { openUrl(context, LETTER_NAMES_COMMONS_URL) }) {
                            Text("L’enregistrement sur Wikimedia Commons")
                        }
                        TextButton(onClick = { openUrl(context, AUDIO_REPOSITORY_URL) }) { Text("Les packs de sons sur GitHub") }
                    }
                }
            }

            TileGroup(title = "Police et bibliothèques") {
                Tile {
                    Credit(
                        "Kitab",
                        "Police du texte arabe, par Quran Academy et Khaled Hosny, d'après Scheherazade (SIL), " +
                            "licence SIL Open Font License 1.1."
                    )
                }
                Tile { Credit("Amiri", "Police de Khaled Hosny pour l'icône, licence SIL Open Font License 1.1.") }
                Tile { Credit("Haze", "Effet de verre dépoli, par Chris Banes, licence Apache 2.0.") }
                Tile { Credit("Jetpack Compose et Material 3", "Google, licence Apache 2.0.") }
                Tile { Credit("FSRS", "Algorithme de révision espacée de l’Open Spaced Repetition, licence MIT.") }
            }

            Text(
                "Les sens français ont été vérifiés en croisant plusieurs traductions et dictionnaires. " +
                    "Une erreur ? Écris à ${ctx.database.contact}.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
    }
}

@Composable
private fun Credit(title: String, text: String) {
    Column {
        Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 14.dp)
        )
    }
}

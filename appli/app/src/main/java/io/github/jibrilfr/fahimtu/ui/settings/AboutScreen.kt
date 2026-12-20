package io.github.jibrilfr.fahimtu.ui.settings

import android.content.Context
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.BuildConfigLite
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.components.TileGroup
import io.github.jibrilfr.fahimtu.ui.components.TitleBar
import io.github.jibrilfr.fahimtu.ui.components.openLink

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
    "Tanzil" to (R.string.settings_credits_tanzil to "https://tanzil.net/docs/text_license"),
    "QUL" to (R.string.settings_credits_qul to "https://qul.tarteel.ai")
)

// The same as everywhere else in the app: a missing browser is logged, not hidden.
private fun openUrl(context: Context, url: String) = openLink(context, url)

/** Credits and licenses: each source of texts and sounds is credited, as its licenses require. */
@Composable
fun AboutScreen(modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val context = LocalContext.current
    Column(modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.settings_about_title), onBack = { ctx.nav.close() })
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = LocalBottomPadding.current + 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TileGroup(title = "Fahimtu") {
                Tile {
                    Credit(
                        stringResource(R.string.settings_credits_app_version, BuildConfigLite.version(context), ctx.database.dataVersion),
                        stringResource(R.string.settings_credits_app_text)
                    )
                    TextButton(onClick = { openUrl(context, REPOSITORY_URL) }, modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)) {
                        Text(stringResource(R.string.settings_credits_source_code))
                    }
                }
            }

            TileGroup(title = stringResource(R.string.settings_credits_texts)) {
                ctx.database.licenses.forEach { (source, text) ->
                    val summary = LICENSE_SUMMARIES[source]
                    Tile {
                        if (summary == null) {
                            Credit(source, text)
                        } else {
                            var fullText by rememberSaveable(source) { mutableStateOf(false) }
                            Credit(source, stringResource(summary.first))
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
                                        Text(
                                            stringResource(
                                                if (fullText) {
                                                    R.string.settings_credits_hide_license
                                                } else {
                                                    R.string.settings_credits_read_license
                                                }
                                            )
                                        )
                                    }
                                }
                                TextButton(onClick = { openUrl(context, summary.second) }) {
                                    Text(stringResource(R.string.settings_credits_source_site))
                                }
                            }
                        }
                    }
                }
            }

            // The sounds (specification, §14).
            TileGroup(title = stringResource(R.string.settings_credits_sounds)) {
                Tile {
                    Credit(
                        stringResource(R.string.settings_credits_recitation_title),
                        stringResource(R.string.settings_credits_recitation_text)
                    )
                }
                Tile {
                    Credit(
                        stringResource(R.string.settings_credits_timings_title),
                        stringResource(R.string.settings_credits_timings_text)
                    )
                }
                Tile {
                    Credit(
                        stringResource(R.string.settings_credits_words_title),
                        stringResource(R.string.settings_credits_words_text)
                    )
                }
                Tile {
                    Credit(
                        stringResource(R.string.settings_credits_single_words_title),
                        stringResource(R.string.settings_credits_single_words_text)
                    )
                }
                Tile {
                    Credit(
                        stringResource(R.string.settings_credits_alphabet_title),
                        stringResource(R.string.settings_credits_alphabet_text)
                    )
                }
                Tile {
                    Credit(
                        stringResource(R.string.settings_credits_letter_names_title),
                        stringResource(R.string.settings_credits_letter_names_text)
                    )
                    Column(Modifier.padding(start = 8.dp, bottom = 4.dp)) {
                        TextButton(onClick = { openUrl(context, LETTER_NAMES_COMMONS_URL) }) {
                            Text(stringResource(R.string.settings_credits_letter_names_recording))
                        }
                        TextButton(onClick = { openUrl(context, AUDIO_REPOSITORY_URL) }) {
                            Text(stringResource(R.string.settings_credits_sound_packs))
                        }
                    }
                }
            }

            TileGroup(title = stringResource(R.string.settings_credits_fonts)) {
                Tile {
                    Credit(
                        "Kitab",
                        stringResource(R.string.settings_credits_kitab)
                    )
                }
                Tile { Credit("Amiri", stringResource(R.string.settings_credits_amiri)) }
                Tile { Credit("Haze", stringResource(R.string.settings_credits_haze)) }
                Tile {
                    Credit(stringResource(R.string.settings_credits_compose_title), stringResource(R.string.settings_credits_compose))
                }
                Tile { Credit("FSRS", stringResource(R.string.settings_credits_fsrs)) }
            }

            Text(
                stringResource(R.string.settings_credits_report, ctx.database.contact),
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

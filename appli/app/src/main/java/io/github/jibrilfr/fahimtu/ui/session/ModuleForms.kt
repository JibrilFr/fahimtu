package io.github.jibrilfr.fahimtu.ui.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.data.WordForm
import io.github.jibrilfr.fahimtu.data.WordSearch
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.SmallPhonetic
import io.github.jibrilfr.fahimtu.ui.components.rememberFormPhonetic
import io.github.jibrilfr.fahimtu.ui.games.formLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Plurals and Verb forms modules (specification, §8): with the word, its most frequent forms actually present
 * in the Quran, to recognize them when reading.
 */
@Composable
fun ColumnScope.ModuleForms(word: Word, modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val settings = ctx.settings.current
    // The database is read off the main thread.
    val forms by produceState(emptyList<WordForm>(), word.id, settings.pluralsModule, settings.formsModule) {
        if (!settings.pluralsModule && !settings.formsModule) return@produceState
        value = withContext(Dispatchers.IO) {
            val all = ctx.database.forms(word.id).filter {
                WordSearch.normalizeArabic(it.form) != WordSearch.normalizeArabic(word.arabic)
            }
            when {
                // "pluriel": description stored in the word database (do not change).
                settings.pluralsModule && word.category == Category.NOUN -> all.filter { it.description == "pluriel" }.take(2)

                settings.formsModule && word.category == Category.VERB -> all.distinctBy { it.description }.take(3)

                else -> emptyList()
            }
        }
    }
    if (forms.isEmpty()) return
    Spacer(Modifier.height(12.dp))
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        forms.forEach { f ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ArabicText(f.form, size = 24f)
                    SmallPhonetic(rememberFormPhonetic(f.form, pause = true))
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    stringResource(R.string.session_form_occurrences, formLabel(f.description), f.occurrences),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

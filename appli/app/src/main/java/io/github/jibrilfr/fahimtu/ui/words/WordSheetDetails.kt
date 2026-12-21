package io.github.jibrilfr.fahimtu.ui.words

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.QuranWord
import io.github.jibrilfr.fahimtu.data.Root
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.data.WordForm
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.SmallPhonetic
import io.github.jibrilfr.fahimtu.ui.components.basePhonetic
import io.github.jibrilfr.fahimtu.ui.isolateArabic
import io.github.jibrilfr.fahimtu.ui.pluralText
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import java.util.Locale

/** A small label in grey capitals (« FORME DE BASE »). TalkBack reads it normally. */
@Composable
internal fun SmallCapsLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(Locale.FRENCH),
        modifier.semantics { contentDescription = text },
        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.2.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** The « DÉTAILS » separator: a thin line with the word in the middle. */
@Composable
internal fun DetailsDivider() {
    val line = MaterialTheme.colorScheme.outlineVariant
    val details = stringResource(R.string.words_sheet_details)
    Row(Modifier.fillMaxWidth().padding(top = 32.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), color = line)
        Text(
            details.uppercase(Locale.FRENCH),
            Modifier.padding(horizontal = 12.dp).semantics {
                heading()
                contentDescription = details
            },
            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HorizontalDivider(Modifier.weight(1f), color = line)
    }
}

/** A section title of the details, in small grey capitals, with a small « ? » help if there is a [help] text. */
@Composable
internal fun DetailsSectionTitle(title: String, help: String? = null) {
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 4.dp).heightIn(min = 36.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SmallCapsLabel(title, Modifier.weight(1f, fill = false).semantics { heading() })
        if (help != null) HelpButton(open, stringResource(R.string.cd_words_sheet_help, title)) { open = !open }
    }
    if (help != null) AnimatedVisibility(open) { HelpText(help, Modifier.padding(bottom = 8.dp)) }
}

@Composable
private fun HelpButton(open: Boolean, description: String, onToggle: () -> Unit) {
    val state = stringResource(if (open) R.string.cd_words_sheet_help_shown else R.string.cd_words_sheet_help_hidden)
    IconButton(
        onClick = onToggle,
        modifier = Modifier.size(36.dp).semantics { stateDescription = state }
    ) {
        Icon(
            Icons.AutoMirrored.Rounded.HelpOutline,
            description,
            Modifier.size(18.dp),
            tint = if (open) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun HelpText(text: String, modifier: Modifier = Modifier, centered: Boolean = false) {
    Text(
        text,
        modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start
    )
}

/** The letters of the root in linked circles (the first one on the right, as Arabic is read), and its idea. */
@Composable
internal fun RootLetters(root: Root) {
    val c = MaterialTheme.colorScheme
    val scale = LocalDisplayOptions.current.arabicScale
    val letters = root.letters.split(' ').filter { it.isNotBlank() }
    val diameter = (52 * scale).dp
    Column(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            letters.asReversed().forEachIndexed { i, l ->
                if (i > 0) Box(Modifier.width(14.dp).height(1.5.dp).background(c.outlineVariant))
                Box(
                    Modifier.size(diameter).clip(CircleShape).border(1.5.dp, c.outline, CircleShape),
                    contentAlignment = Alignment.Center
                ) { ArabicText(l, size = 26f, lineHeightFactor = 1.3f) }
            }
        }
        root.meaning?.takeIf { it.isNotBlank() }?.let { meaning ->
            Text(
                meaning.isolateArabic(),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

/** The family of the root as a grid of 3, « ce mot » in its place, outlined; another word is touched for its sheet. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColumnScope.FamilyGrid(word: Word, family: List<Word>, cardBackground: Color) {
    val ctx = LocalAppContext.current
    val colors = LocalAppColors.current
    val max = 24
    val tiles = (family.take(max - 1) + word).sortedByDescending { it.occurrences }
    val openLabel = stringResource(R.string.cd_words_sheet_open_sheet)
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = 3
    ) {
        tiles.forEach { w ->
            val c = colors.categoryColor(w.category)
            val thisWord = w.id == word.id
            val shape = RoundedCornerShape(16.dp)
            // In light mode, the tint of the category (blue, purple…) laid alone on the cream gave a cold grey:
            // it is laid on the tile background, as a light touch of color.
            val background = if (colors.isDark) c.copy(alpha = 0.12f) else c.copy(alpha = 0.10f).compositeOver(cardBackground)
            Column(
                Modifier.weight(1f).fillMaxRowHeight().clip(shape).background(background)
                    .then(
                        if (thisWord) {
                            Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurfaceVariant, shape)
                        } else {
                            Modifier.clickable(onClickLabel = openLabel) { ctx.nav.open(Screen.WordSheet(w.id)) }
                        }
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ArabicText(w.arabic, size = 22f, color = c)
                SmallPhonetic(basePhonetic(w))
                Text(
                    w.meaning.isolateArabic(),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    if (thisWord) {
                        stringResource(R.string.words_sheet_this_word)
                    } else {
                        pluralText(R.plurals.words_sheet_family_occurrences, w.occurrences, w.occurrences)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        // The last row keeps cells of the same width.
        repeat((3 - tiles.size % 3) % 3) { Spacer(Modifier.weight(1f)) }
    }
    if (family.size > max - 1) {
        Text(
            pluralText(R.plurals.words_sheet_family_more, family.size - (max - 1), family.size - (max - 1)),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 6.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Arabic signs: short vowels and other diacritics, Quranic annotation signs and the tatweel. */
private val SIGNS = Regex("[\u064B-\u065F\u0670\u06D6-\u06ED\u0640]")

private fun withoutSigns(s: String) = SIGNS.replace(s, "").replace('\u0671', '\u0627')

private fun withoutFinalVowel(s: String) = s.trimEnd { it in '\u064B'..'\u0652' }

/**
 * The form (among « Ses formes ») the word has in this verse: the word without its prefixes (with or without its
 * attached pronouns), compared first as is, then without its final vowel, then without any sign. Null if nothing matches.
 */
internal fun formInVerse(forms: List<WordForm>, word: QuranWord): WordForm? {
    val base = word.parts.filter { it.role == "mot" }.joinToString("") { it.form }
    val withSuffixes = word.parts.filter { it.role != "prefixe" }.joinToString("") { it.form }
    val candidates = listOf(withSuffixes, base).filter { it.isNotEmpty() }.distinct()
    val comparisons = listOf<(String) -> String>({ it }, ::withoutFinalVowel, ::withoutSigns)
    for (normalize in comparisons) {
        for (c in candidates) forms.firstOrNull { normalize(it.form) == normalize(c) }?.let { return it }
    }
    return null
}

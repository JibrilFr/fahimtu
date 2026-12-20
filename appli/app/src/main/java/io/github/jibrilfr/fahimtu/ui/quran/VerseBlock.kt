package io.github.jibrilfr.fahimtu.ui.quran

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.audio.RecitationState
import io.github.jibrilfr.fahimtu.data.QuranWord
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.theme.ArabicFont
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors

/**
 * Mastery gauge from which a word is « kept » and highlighted in dark: it has held for about ten
 * days (half of the « Su » threshold). A word seen once, or missed, stays highlighted in light.
 */
private const val KEPT_MASTERY_THRESHOLD = 0.5f

/**
 * A verse of the open surah: its words to tap (highlighted when known, the recited word and the open word stand out),
 * its number (menu: listen, copy) and, if shown, its translation.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VerseBlock(
    number: Int,
    words: List<QuranWord>,
    translation: String?,
    /** Size of the translation (1 = normal); that of the Arabic comes from [LocalDisplayOptions]. */
    translationScale: Float,
    cards: Map<Int, ReviewCard>,
    highlight: Boolean,
    recited: RecitationState?,
    /** Position of the word open in the sheet (or whose sheet has just closed), if it is in this verse. */
    openPosition: Int?,
    /** Opacity of its frame: read only when drawing (the fade does not recompose the verse). */
    frameAlpha: () -> Float,
    bounds: ReadingBounds
) {
    val ctx = LocalAppContext.current
    val context = LocalContext.current
    val resources = LocalResources.current
    val display = LocalDisplayOptions.current
    val scale = display.arabicScale
    val appColors = LocalAppColors.current
    val c = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    val verseBackground by animateColorAsState(
        if (recited != null) c.primaryContainer.copy(alpha = 0.35f) else Color.Transparent,
        label = "verset"
    )
    val style = TextStyle(
        fontFamily = ArabicFont,
        fontSize = (27 * scale).sp,
        lineHeight = (27 * scale * 1.9f).sp,
        textDirection = TextDirection.Rtl,
        color = c.onSurface
    )
    val shape = RoundedCornerShape(12.dp)
    val surah = words.firstOrNull()?.reference?.surah ?: 0
    // The verse leaves the screen: its words can no longer be tapped.
    DisposableEffect(number, words) {
        onDispose { words.forEach { bounds.wordPlaces.remove(number to (it.reference.position ?: 0)) } }
    }

    @Composable
    fun VerseWordText(w: QuranWord) {
        val pos = w.reference.position ?: 0
        val card = cards[w.wordId]
        val isRecited = recited?.word == pos
        val isOpen = openPosition == pos
        // Two-level highlighting, like the double bar of the Home screen: word seen in light, word kept in darker.
        val background = when {
            isRecited -> c.tertiary.copy(alpha = 0.35f)
            !highlight || card == null || !card.seen -> Color.Transparent
            card.mastery >= KEPT_MASTERY_THRESHOLD -> c.primary.copy(alpha = if (appColors.isDark) 0.45f else 0.38f)
            else -> c.primary.copy(alpha = if (appColors.isDark) 0.22f else 0.14f)
        }
        val meaningDescription = w.meaningHere?.let { stringResource(R.string.cd_quran_word_meaning, it) }
        Text(
            w.form,
            style = style,
            modifier = Modifier
                // We only track the place of the words that matter: the recited word and the open word.
                .then(
                    if (isRecited || isOpen) {
                        Modifier.onGloballyPositioned { bounds.words[number to pos] = Rect(it.positionInWindow(), it.size.toSize()) }
                    } else {
                        Modifier
                    }
                )
                // For all the words, only once: the place stays up to date by itself (the word tapped under the sheet).
                .onPlaced { bounds.wordPlaces[number to pos] = it to w }
                .clip(shape).background(background)
                .then(
                    if (isOpen) {
                        Modifier.drawWithContent {
                            drawContent()
                            val stroke = 2.dp.toPx()
                            drawRoundRect(
                                c.primary.copy(alpha = frameAlpha()),
                                topLeft = Offset(stroke / 2f, stroke / 2f),
                                size = Size(size.width - stroke, size.height - stroke),
                                cornerRadius = CornerRadius(12.dp.toPx() - stroke / 2f),
                                style = Stroke(stroke)
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .semantics {
                    val pronunciation = VersePhonetics.transcribe(w.form, display.academicPhonetics)
                    contentDescription = listOfNotNull(pronunciation, meaningDescription).joinToString(", ")
                }
                .clickable(onClickLabel = stringResource(R.string.cd_quran_see_word_meaning)) {
                    ctx.nav.open(Screen.WordSheet(w.wordId, w.reference))
                }
                .padding(horizontal = 5.dp)
        )
    }

    Column(
        Modifier.fillMaxWidth()
            .onGloballyPositioned { bounds.verses[number] = Rect(it.positionInWindow(), it.size.toSize()) }
            .padding(vertical = 4.dp).clip(RoundedCornerShape(24.dp)).background(verseBackground)
            .padding(vertical = 10.dp, horizontal = 4.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.Center) {
                words.dropLast(1).forEach { VerseWordText(it) }
                // The verse number always follows the last word: never alone on a line.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    words.lastOrNull()?.let { VerseWordText(it) }
                    Box {
                        Box(
                            Modifier.padding(horizontal = 4.dp).size(32.dp).clip(CircleShape)
                                .background(c.secondaryContainer)
                                .clickable(onClickLabel = stringResource(R.string.cd_quran_verse_menu)) { menu = true },
                            contentAlignment = Alignment.Center
                        ) {
                            val verseDescription = stringResource(R.string.cd_quran_verse_number, number)
                            Text(
                                "$number",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.onSecondaryContainer,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.semantics { contentDescription = verseDescription }
                            )
                        }
                        // The menu reads from left to right, like the rest of the app.
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem({ Text(stringResource(R.string.quran_menu_listen_verse)) }, {
                                    menu = false
                                    ctx.playQuran(surah, number, number)
                                })
                                DropdownMenuItem({ Text(stringResource(R.string.quran_menu_listen_from_verse)) }, {
                                    menu = false
                                    ctx.playQuran(surah, number, ctx.database.surahs[surah - 1].verseCount)
                                })
                                DropdownMenuItem({ Text(stringResource(R.string.quran_menu_copy_verse)) }, {
                                    menu = false
                                    val text =
                                        words.joinToString(" ") { it.form } + (translation?.let { "\n$it" } ?: "") + "\n($surah:$number)"
                                    val label = resources.getString(R.string.quran_clip_label, surah, number)
                                    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                                        .setPrimaryClip(ClipData.newPlainText(label, text))
                                    ctx.showMessage(resources.getString(R.string.quran_verse_copied))
                                })
                            }
                        }
                    }
                }
            }
        }
        if (translation != null) {
            Text(
                translation,
                style = MaterialTheme.typography.bodyMedium.let {
                    it.copy(fontSize = it.fontSize * translationScale, lineHeight = it.lineHeight * translationScale)
                },
                color = c.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp)
            )
        }
        Spacer(Modifier.height(2.dp))
    }
}

package io.github.jibrilfr.fahimtu.ui.quran

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.QuranWord
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.LongPressAction

/** What can be done with a verse: the same menu on a long press and on its number. */
@Composable
internal fun verseActions(number: Int, words: List<QuranWord>, translation: String?): List<LongPressAction> {
    val ctx = LocalAppContext.current
    val context = LocalContext.current
    val resources = LocalResources.current
    val surah = words.firstOrNull()?.reference?.surah ?: return emptyList()
    return listOf(
        LongPressAction(stringResource(R.string.quran_menu_listen_from_verse), Icons.Rounded.PlayArrow) {
            ctx.playQuran(surah, number, ctx.database.surahs[surah - 1].verseCount)
        },
        LongPressAction(stringResource(R.string.quran_menu_listen_verse), Icons.Rounded.RepeatOne) { ctx.playQuran(surah, number, number) },
        LongPressAction(stringResource(R.string.quran_menu_word_by_word), Icons.Rounded.GraphicEq) {
            ctx.playWordByWord(surah, number, words.size)
        },
        LongPressAction(stringResource(R.string.quran_menu_copy_verse), Icons.Rounded.ContentCopy) {
            val text = words.joinToString(" ") { it.form } + (translation?.let { "\n$it" } ?: "") + "\n($surah:$number)"
            val label = resources.getString(R.string.quran_clip_label, surah, number)
            (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText(label, text))
            ctx.showMessage(resources.getString(R.string.quran_verse_copied))
        }
    )
}

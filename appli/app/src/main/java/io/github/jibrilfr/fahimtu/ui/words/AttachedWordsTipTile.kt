package io.github.jibrilfr.fahimtu.ui.words

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.jibrilfr.fahimtu.ui.components.TileGroup

/**
 * « Jamais » chosen for the tip « Les petits mots collés »: stored like a done lesson (table `lecon` of the progress,
 * `ProgressStore.markLessonDone`), so it is kept in the export and followed live by the screens.
 * Stored value: never change it.
 */
const val ATTACHED_WORDS_DECLINED = "petits_mots_refusee"

/** The tip tile of the Words tab shows as long as the tip is neither done nor declined (« Jamais »). */
internal fun isTipTileShown(lessons: Set<String>): Boolean = ATTACHED_WORDS_LESSON !in lessons && ATTACHED_WORDS_DECLINED !in lessons

/**
 * The tip « Les petits mots collés » in the Words tab (decision of 17/12/2026): a plain tile like the other rows of the
 * app, neutral background and small grey light bulb, without yellow nor badge.
 */
@Composable
internal fun AttachedWordsTipTile(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val grey = MaterialTheme.colorScheme.onSurfaceVariant
    TileGroup(modifier) {
        TileRow(
            title = TIP_NAME,
            subtitle = "Leçon unique · 3 minutes",
            icon = TipIcon,
            iconColor = grey,
            onClick = onOpen
        ) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = grey) }
    }
}

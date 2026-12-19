package io.github.jibrilfr.fahimtu.ui.words

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.components.TileGroup

/**
 * « Les petits mots collés » in the Words tab: a plain tile, always there (decision of 19/12/2026), which tells how many
 * mini-lessons are done and lets the user see them again.
 */
@Composable
internal fun AttachedWordsTipTile(lessons: Set<String>, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val grey = MaterialTheme.colorScheme.onSurfaceVariant
    val total = AttachedWordsPath.lessons.size
    TileGroup(modifier) {
        TileRow(
            title = stringResource(R.string.words_attached_tip_name),
            subtitle = when (val done = AttachedWordsPath.doneCount(lessons)) {
                0 -> stringResource(R.string.words_mini_tile_start, total)
                total -> stringResource(R.string.words_mini_tile_done)
                else -> stringResource(R.string.words_mini_tile_progress, done, total)
            },
            icon = TipIcon,
            iconColor = grey,
            onClick = onOpen
        ) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = grey) }
    }
}

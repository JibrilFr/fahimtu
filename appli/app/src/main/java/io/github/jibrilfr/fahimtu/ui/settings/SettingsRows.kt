package io.github.jibrilfr.fahimtu.ui.settings

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * A row another screen can show (see [openSetting]): when it blinks, the page scrolls
 * to it. [content] receives "highlighted or not", to pass on to the row.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HighlightableSetting(setting: SettingItem, blinking: SettingItem?, content: @Composable (Boolean) -> Unit) {
    val requester = remember { BringIntoViewRequester() }
    val highlighted = blinking == setting
    LaunchedEffect(highlighted) { if (highlighted) requester.bringIntoView() }
    Box(Modifier.bringIntoViewRequester(requester)) { content(highlighted) }
}

/**
 * A choice among a few options, as joined buttons. With a large font, the options are stacked
 * (one radio button per line) instead of being cut off (« Automatiq »).
 */
@Composable
internal fun ChoiceRow(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val largeFont = LocalDensity.current.fontScale >= 1.3f
    if (largeFont && options.any { it.length > 5 }) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 8.dp).selectableGroup()) {
            options.forEachIndexed { i, option ->
                Row(
                    Modifier.fillMaxWidth()
                        .selectable(selected = selected == i, role = Role.RadioButton, onClick = { onSelect(i) })
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = selected == i, onClick = null)
                    Spacer(Modifier.size(12.dp))
                    Text(option, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        return
    }
    // All as tall as the tallest: a label on two lines does not stick out.
    SingleChoiceSegmentedButtonRow(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 12.dp).height(IntrinsicSize.Min)
    ) {
        options.forEachIndexed { i, option ->
            SegmentedButton(
                selected == i,
                { onSelect(i) },
                SegmentedButtonDefaults.itemShape(i, options.size),
                Modifier.fillMaxHeight()
            ) {
                Text(option, maxLines = 2, textAlign = TextAlign.Center)
            }
        }
    }
}

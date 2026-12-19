package io.github.jibrilfr.fahimtu.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R

/**
 * A group of rows, like the Pixel settings: each row is a tile, separated from the next one by a thin gap; the group
 * has large rounded corners, the tiles in the middle small ones.
 */
@Composable
fun TileGroup(modifier: Modifier = Modifier, title: String? = null, content: @Composable TileGroupScope.() -> Unit) {
    Column(modifier) {
        if (title != null) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 20.dp, bottom = 8.dp, top = 8.dp)
            )
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)),
            verticalArrangement = Arrangement.spacedBy(TILE_SPACING)
        ) {
            TileGroupScope.content()
        }
    }
}

val TILE_SPACING = 3.dp

/** The shape of a tile in the middle of a group (the group rounds its outer corners itself). */
val TileShape = RoundedCornerShape(6.dp)

object TileGroupScope {
    /** A free tile, for content that is not a row (chart, text…). */
    @Composable
    fun Tile(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
        Column(modifier.fillMaxWidth().clip(TileShape).background(MaterialTheme.colorScheme.surfaceContainerLow), content = content)
    }

    /** A row: icon, title, subtitle, control on the right, and [below] a control in the same tile. */
    @Composable
    fun TileRow(
        title: String,
        modifier: Modifier = Modifier,
        subtitle: String? = null,
        icon: ImageVector? = null,
        iconColor: Color = MaterialTheme.colorScheme.primary,
        onClick: (() -> Unit)? = null,
        highlighted: Boolean = false,
        /**
         * A row with a switch: its value. The whole row is touchable (like on Pixel phones) and TalkBack reads it as a
         * single switch, with its title and its state.
         */
        checked: Boolean? = null,
        onCheckedChange: ((Boolean) -> Unit)? = null,
        switchEnabled: Boolean = true,
        below: (@Composable ColumnScope.() -> Unit)? = null,
        trailing: @Composable RowScope.() -> Unit = {}
    ) {
        val background by animateColorAsState(
            if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
            label = "tile"
        )
        val haptics = rememberAppHaptics()
        val action = when {
            checked != null && onCheckedChange != null -> Modifier.toggleable(
                value = checked,
                enabled = switchEnabled,
                role = Role.Switch,
                onValueChange = {
                    haptics.toggle(it)
                    onCheckedChange(it)
                }
            )

            onClick != null -> Modifier.clickable(onClick = onClick)

            else -> Modifier
        }
        Column(modifier.fillMaxWidth().clip(TileShape).background(background)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .then(action)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    Box(
                        Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(iconColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) { Icon(icon, null, tint = iconColor, modifier = Modifier.size(20.dp)) }
                    Spacer(Modifier.width(16.dp))
                } else {
                    Spacer(Modifier.width(4.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.bodyLarge)
                    if (subtitle != null) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                // A fixed gap: with a large font, the text no longer touches the switch.
                Spacer(Modifier.width(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), content = trailing)
                // The switch does not react on its own: the whole row toggles (a single element for TalkBack).
                if (checked != null) Switch(checked = checked, onCheckedChange = null, enabled = switchEnabled)
            }
            if (below != null) below()
        }
    }
}

/**
 * One choice among several, as spaced tiles: the selected tile has a check mark on the left and the accent color,
 * the others nothing. Replaces radio buttons.
 */
@Composable
fun ChoiceList(
    options: List<Pair<String, String?>>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    dots: List<Color?>? = null
) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)), verticalArrangement = Arrangement.spacedBy(TILE_SPACING)) {
        options.forEachIndexed { i, (title, detail) ->
            val active = i == selected
            val c = MaterialTheme.colorScheme
            Row(
                Modifier.fillMaxWidth().clip(TileShape).background(if (active) c.primaryContainer else c.surfaceContainerHigh)
                    .clickable { onSelect(i) }.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                    if (active) Icon(Icons.Rounded.Done, stringResource(R.string.cd_common_selected), tint = c.onPrimaryContainer)
                }
                Spacer(Modifier.width(12.dp))
                dots?.getOrNull(i)?.let { dot ->
                    Box(Modifier.size(18.dp).clip(CircleShape).background(dot))
                    Spacer(Modifier.width(10.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (active) c.onPrimaryContainer else c.onSurface,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                    )
                    if (detail != null) {
                        Text(
                            detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (active) c.onPrimaryContainer else c.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/** A choice opened as a bottom sheet, with the check list. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChoiceSheet(
    title: String,
    options: List<Pair<String, String?>>,
    selected: Int,
    onDismiss: () -> Unit,
    dots: List<Color?>? = null,
    onSelect: (Int) -> Unit
) {
    // Sheet background = screen background: the lighter choice tiles stand out from it, as elsewhere.
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 4.dp, bottom = 16.dp))
            ChoiceList(options, selected, onSelect = {
                onSelect(it)
                onDismiss()
            }, dots = dots)
        }
    }
}

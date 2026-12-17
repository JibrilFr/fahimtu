package io.github.jibrilfr.fahimtu.ui.words

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The search field of the Words tab. */
@Composable
internal fun SearchField(query: String, onQueryChange: (String) -> Unit, onSearch: () -> Unit, modifier: Modifier = Modifier) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text("Français, phonétique ou arabe", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Rounded.Search, null) },
        trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Rounded.Close, "Effacer") } },
        singleLine = true,
        shape = CircleShape,
        // « Magnifier » key, no autocorrect and no automatic capital letter.
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Search
        ),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    )
}

/**
 * A row of chips that scrolls sideways when it overflows. It goes from one edge of the screen to the other (over the
 * [margin] of the list) and fades out on the edge where chips remain to be seen.
 */
@Composable
internal fun ScrollingChipRow(modifier: Modifier = Modifier, margin: Dp = 16.dp, content: @Composable RowScope.() -> Unit) {
    val scroll = rememberScrollState()
    Row(
        modifier
            .layout { measurable, constraints ->
                if (!constraints.hasBoundedWidth) {
                    val p = measurable.measure(constraints)
                    return@layout layout(p.width, p.height) { p.place(0, 0) }
                }
                val extra = (margin * 2).roundToPx()
                val p =
                    measurable.measure(constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra))
                layout(constraints.maxWidth, p.height) { p.place(-extra / 2, 0) }
            }
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val fade = 28.dp.toPx()
                if (scroll.canScrollBackward) {
                    drawRect(
                        Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = fade),
                        size = Size(fade, size.height),
                        blendMode = BlendMode.DstIn
                    )
                }
                if (scroll.canScrollForward) {
                    drawRect(
                        Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - fade, endX = size.width),
                        topLeft = Offset(size.width - fade, 0f),
                        size = Size(fade, size.height),
                        blendMode = BlendMode.DstIn
                    )
                }
            }
            .horizontalScroll(scroll)
            .padding(horizontal = margin),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/** Small colored circle (category of a word). */
@Composable
private fun ColorDot(color: Color) {
    Box(Modifier.size(12.dp).clip(CircleShape).background(color))
}

/**
 * A chip that opens a menu. With [allLabel], it is a filter: the chosen chip shows the choice (« Nature : Verbes »)
 * and a cross to remove it, and the menu offers [allLabel] first. Without [allLabel] (the sort), there is always a
 * choice, and the chip shows [label].
 */
@Composable
internal fun MenuChip(
    title: String,
    options: List<String>,
    selected: Int?,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    label: String = title,
    allLabel: String? = null,
    dots: List<Color>? = null,
    header: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val activeFilter = allLabel != null && selected != null
    Box(modifier) {
        FilterChip(
            selected = activeFilter,
            onClick = { expanded = true },
            label = { Text(if (activeFilter) "$title : ${options[selected!!]}" else label, maxLines = 1) },
            leadingIcon = if (activeFilter && dots != null) {
                { ColorDot(dots[selected!!]) }
            } else {
                null
            },
            trailingIcon = {
                if (activeFilter) {
                    Icon(
                        Icons.Rounded.Close,
                        "Retirer le filtre $title",
                        Modifier.size(18.dp).clip(CircleShape).clickable { onSelect(null) }
                    )
                } else {
                    Icon(Icons.Rounded.ArrowDropDown, null)
                }
            }
        )
        DropdownMenu(expanded, { expanded = false }) {
            if (header != null) {
                Text(
                    header,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.widthIn(max = 260.dp).padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            val check: @Composable (Boolean) -> Unit = { yes -> if (yes) Icon(Icons.Rounded.Check, "Choisi", Modifier.size(20.dp)) }
            if (allLabel != null) {
                DropdownMenuItem(
                    text = { Text(allLabel) },
                    onClick = {
                        onSelect(null)
                        expanded = false
                    },
                    trailingIcon = { check(selected == null) }
                )
            }
            options.forEachIndexed { i, o ->
                DropdownMenuItem(
                    text = { Text(o) },
                    onClick = {
                        onSelect(i)
                        expanded = false
                    },
                    leadingIcon = dots?.let { d -> { ColorDot(d[i]) } },
                    trailingIcon = { check(selected == i) }
                )
            }
        }
    }
}

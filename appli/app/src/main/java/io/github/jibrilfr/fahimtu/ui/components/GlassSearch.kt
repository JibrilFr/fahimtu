package io.github.jibrilfr.fahimtu.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import dev.chrisbanes.haze.HazeState
import io.github.jibrilfr.fahimtu.R
import kotlin.math.roundToInt

/*
 * The search of the lists (Quran and Words tabs, decision of 17/12/2026):
 * - the search field is an ordinary item of the list: it scrolls with it, at its normal size;
 * - as soon as it has left the screen (list scrolled below it), a round frosted glass button with a magnifier appears
 *   at the top right, like the bottom bar;
 * - touching it unfolds the search over the whole width, from the button, with the field ready to type;
 * - it folds back when closed, when the list comes back to the top, or when the list is scrolled with an empty field.
 */

/** Where the search field of the list is, compared to the top of the list. */
internal enum class FieldPlace {
    /** Entirely visible (or below the top of the list, not laid out yet). */
    IN_VIEW,

    /** Cut by the top of the list. */
    PARTLY_HIDDEN,

    /** Gone above the top of the list: the round button shows. */
    SCROLLED_AWAY
}

/** The rules of the floating search, without Compose: tested in `FloatingSearchTest`. */
internal object FloatingSearchRules {
    /**
     * Where the field is. [fieldTop] and [fieldBottom]: its edges in pixels from the top of the list, null when the
     * field is not laid out (out of the screen).
     */
    fun place(fieldIndex: Int, firstVisibleIndex: Int, fieldTop: Int?, fieldBottom: Int?): FieldPlace = when {
        fieldTop == null || fieldBottom == null ->
            if (firstVisibleIndex > fieldIndex) FieldPlace.SCROLLED_AWAY else FieldPlace.IN_VIEW

        fieldBottom <= 0 -> FieldPlace.SCROLLED_AWAY

        fieldTop < 0 -> FieldPlace.PARTLY_HIDDEN

        else -> FieldPlace.IN_VIEW
    }

    /** The glass element (button or unfolded search) is shown. */
    fun isGlassShown(place: FieldPlace, expanded: Boolean): Boolean = expanded || place == FieldPlace.SCROLLED_AWAY

    /** The unfolded search folds back when the field of the list is entirely visible again (back to the top). */
    fun foldsBackAt(place: FieldPlace): Boolean = place == FieldPlace.IN_VIEW

    /** Scrolling the list folds the unfolded search back only if nothing is typed. */
    fun foldsBackOnScroll(query: String): Boolean = query.isBlank()

    /**
     * Where a new search brings the list back: to the top, or, when the unfolded search is used, to the first item
     * after the field (the field of the list stays out of the screen, no double field).
     */
    fun scrollTarget(expanded: Boolean, fieldIndex: Int): Int = if (expanded) fieldIndex + 1 else 0
}

/** The state of the floating search of a list: unfolded or not, and the focus of its two fields. */
@Stable
class FloatingSearchState {
    var expanded by mutableStateOf(false)
        private set

    internal val inlineFocus = FocusRequester()
    internal val floatingFocus = FocusRequester()
    internal var floatingFocused by mutableStateOf(false)

    fun open() {
        expanded = true
    }

    fun close() {
        expanded = false
    }

    /** Where a new search brings the list back (see [FloatingSearchRules.scrollTarget]). */
    fun scrollTarget(fieldIndex: Int): Int = FloatingSearchRules.scrollTarget(expanded, fieldIndex)
}

@Composable
fun rememberFloatingSearchState(): FloatingSearchState = remember { FloatingSearchState() }

/** The search field of the list, as a pill, at its normal size. It scrolls with the list. */
@Composable
fun InlineSearchField(
    state: FloatingSearchState,
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().height(FIELD_HEIGHT).clip(CircleShape).background(c.surfaceContainerHigh)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Search, null, tint = c.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        SearchTextField(query, onQueryChange, placeholder, Modifier.focusRequester(state.inlineFocus))
        ClearButton(query, onQueryChange)
    }
}

/**
 * The floating search: the round glass button at the top right when the field of the list is out of the screen, which
 * unfolds over the whole width. To place at the top of the screen, above the list ([hazeState]: the source of the
 * blur, set on the list). [fieldKey] and [fieldIndex]: the item of the list that holds [InlineSearchField].
 */
@Composable
fun FloatingSearch(
    state: FloatingSearchState,
    listState: LazyListState,
    fieldKey: Any,
    fieldIndex: Int,
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    hazeState: HazeState,
    modifier: Modifier = Modifier
) {
    val focus = LocalFocusManager.current
    val currentQuery by rememberUpdatedState(query)
    val place by remember(listState, fieldKey, fieldIndex) {
        derivedStateOf {
            val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == fieldKey }
            FloatingSearchRules.place(fieldIndex, listState.firstVisibleItemIndex, item?.offset, item?.let { it.offset + it.size })
        }
    }
    // Back at the top: the field of the list takes over (with the keyboard, if the floating field had it).
    LaunchedEffect(state) {
        snapshotFlow { place }.collect { p ->
            if (state.expanded && FloatingSearchRules.foldsBackAt(p)) {
                if (state.floatingFocused) state.inlineFocus.requestFocus()
                state.close()
            }
        }
    }
    // Scrolling the list hides the keyboard, and folds the search back if nothing is typed.
    LaunchedEffect(state, listState) {
        listState.interactionSource.interactions.collect {
            if (it is DragInteraction.Start) {
                focus.clearFocus()
                if (state.expanded && FloatingSearchRules.foldsBackOnScroll(currentQuery)) state.close()
            }
        }
    }
    BackHandler(enabled = state.expanded) {
        focus.clearFocus()
        state.close()
    }
    AnimatedVisibility(
        visible = FloatingSearchRules.isGlassShown(place, state.expanded),
        modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = GLASS_TOP),
        enter = fadeIn(tween(180)) + scaleIn(tween(220), initialScale = 0.8f),
        exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.8f)
    ) {
        GlassSearchBar(state, query, onQueryChange, placeholder, hazeState)
    }
}

/** The glass pill: a round button (folded) that stretches from the right to the whole width (unfolded). */
@Composable
private fun GlassSearchBar(
    state: FloatingSearchState,
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    hazeState: HazeState,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.colorScheme
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val expanded = state.expanded
    val searchLabel = stringResource(R.string.cd_common_search)
    val progress by animateFloatAsState(
        if (expanded) 1f else 0f,
        spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
        label = "unfold"
    )
    // Unfolded: the field is ready to type, with what was already typed.
    LaunchedEffect(expanded) {
        if (expanded) {
            state.floatingFocus.requestFocus()
            keyboard?.show()
        }
    }
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopEnd) {
        Box(
            Modifier
                // From the size of the button to the whole width, anchored on the right (where the button is).
                .layout { measurable, constraints ->
                    val button = BUTTON_SIZE.roundToPx()
                    val width = (button + (constraints.maxWidth - button) * progress).roundToInt()
                        .coerceIn(button.coerceAtMost(constraints.maxWidth), constraints.maxWidth)
                    val height = lerp(BUTTON_SIZE, FIELD_HEIGHT, progress).roundToPx()
                    val p = measurable.measure(constraints.copy(minWidth = width, maxWidth = width, minHeight = height, maxHeight = height))
                    layout(p.width, p.height) { p.place(0, 0) }
                }
                // Same glass as the bottom bar (same blur, same more opaque tint, same thin edge).
                .frostedGlass(hazeState, CircleShape, opacity = GLASS_OPACITY)
                .border(0.5.dp, c.outlineVariant.copy(alpha = 0.6f), CircleShape)
        ) {
            if (!expanded || progress < 0.99f) {
                Box(
                    Modifier.fillMaxSize()
                        .graphicsLayer { alpha = (1f - progress * 2f).coerceIn(0f, 1f) }
                        .then(
                            if (expanded) {
                                Modifier
                            } else {
                                Modifier
                                    .clickable(role = Role.Button) { state.open() }
                                    .semantics { contentDescription = searchLabel }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Search, null, tint = c.onSurfaceVariant) }
            }
            if (expanded || progress > 0.01f) {
                Row(
                    Modifier.fillMaxSize().graphicsLayer { alpha = ((progress - 0.4f) / 0.6f).coerceIn(0f, 1f) }
                        .padding(start = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        focus.clearFocus()
                        state.close()
                    }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            stringResource(R.string.cd_common_close_search),
                            tint = c.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    SearchTextField(
                        query,
                        onQueryChange,
                        placeholder,
                        Modifier.focusRequester(state.floatingFocus).onFocusChanged { state.floatingFocused = it.isFocused }
                    )
                    ClearButton(query, onQueryChange)
                }
            }
        }
    }
}

/**
 * The text field shared by the two searches: no automatic capital letter nor autocorrect, « magnifier » key that
 * hides the keyboard. The cursor goes to the end of what is already typed.
 */
@Composable
private fun RowScope.SearchTextField(query: String, onQueryChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val focus = LocalFocusManager.current
    val style = MaterialTheme.typography.bodyLarge.copy(color = c.onSurface)
    val text = rememberTextFieldState(query, TextRange(query.length))
    val currentQuery by rememberUpdatedState(query)
    val currentOnQueryChange by rememberUpdatedState(onQueryChange)
    // Typed in the other field, or cleared: we take the new text, cursor at the end.
    LaunchedEffect(query) { if (text.text.toString() != query) text.setTextAndPlaceCursorAtEnd(query) }
    LaunchedEffect(text) {
        snapshotFlow { text.text.toString() }.collect { if (it != currentQuery) currentOnQueryChange(it) }
    }
    BasicTextField(
        text,
        modifier.weight(1f),
        textStyle = style,
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(c.primary),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Search
        ),
        onKeyboardAction = { focus.clearFocus() },
        decorator = { field ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        placeholder,
                        style = style,
                        color = c.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                field()
            }
        }
    )
}

/** The cross that clears the search (only when something is typed). */
@Composable
private fun ClearButton(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    if (query.isEmpty()) return
    IconButton(onClick = { onQueryChange("") }, modifier) {
        Icon(Icons.Rounded.Close, stringResource(R.string.cd_common_clear_search), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The height of the search field (in the list and unfolded), and the size of the round button. */
private val FIELD_HEIGHT = 56.dp
private val BUTTON_SIZE = 48.dp

/** Space between the status bar and the glass button: it stays clear of the status bar's fade. */
private val GLASS_TOP = 16.dp

/** Opacity of the glass tint: the same as the bottom bar. */
private const val GLASS_OPACITY = 0.72f

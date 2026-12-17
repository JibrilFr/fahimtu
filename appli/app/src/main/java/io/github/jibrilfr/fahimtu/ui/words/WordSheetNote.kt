package io.github.jibrilfr.fahimtu.ui.words

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.review.ReviewCard
import kotlinx.coroutines.delay

/**
 * « Ma note »: folded into a single « Ajouter une note » line while it is empty. Touching it opens the field, ready
 * to write (the sheet then opens fully, see [PersonalNoteField]).
 */
@Composable
internal fun NoteSection(card: ReviewCard, onExpand: () -> Unit, onSave: (String) -> Unit) {
    var open by remember(card.wordId) { mutableStateOf(!card.personalNote.isNullOrBlank()) }
    var requested by remember(card.wordId) { mutableStateOf(false) }
    if (!open) {
        TextButton(onClick = {
            requested = true
            open = true
        }, modifier = Modifier.padding(top = 16.dp)) {
            Icon(Icons.Rounded.EditNote, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.words_sheet_add_note))
        }
    } else {
        DetailsSectionTitle(stringResource(R.string.words_sheet_my_note))
        PersonalNoteField(card, onFocus = onExpand, focusAtStart = requested, onSave = onSave)
    }
}

/**
 * The personal note. It is saved once typing stops (not at each letter), when leaving the field and when closing the
 * sheet. When it is touched, the sheet opens fully and the field stays above the keyboard.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PersonalNoteField(card: ReviewCard, onFocus: () -> Unit, focusAtStart: Boolean = false, onSave: (String) -> Unit) {
    var text by remember(card.wordId) { mutableStateOf(card.personalNote ?: "") }
    var focused by remember { mutableStateOf(false) }
    val bringIntoView = remember { BringIntoViewRequester() }
    val focusRequester = remember { FocusRequester() }
    // Opened by « Ajouter une note »: writing can start right away.
    LaunchedEffect(Unit) { if (focusAtStart) focusRequester.requestFocus() }
    val latestOnSave by rememberUpdatedState(onSave)
    val latestText by rememberUpdatedState(text)
    // While the keyboard rises, the field is kept visible.
    val keyboard = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(focused, keyboard) {
        if (focused) {
            delay(80)
            bringIntoView.bringIntoView()
        }
    }
    LaunchedEffect(text) {
        delay(800)
        latestOnSave(text)
    }
    DisposableEffect(card.wordId) { onDispose { latestOnSave(latestText) } }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        modifier = Modifier.fillMaxWidth().bringIntoViewRequester(bringIntoView).focusRequester(focusRequester).onFocusChanged {
            if (it.isFocused && !focused) onFocus()
            if (!it.isFocused && focused) latestOnSave(text)
            focused = it.isFocused
        },
        placeholder = { Text(stringResource(R.string.words_sheet_note_placeholder)) },
        shape = RoundedCornerShape(16.dp)
    )
}

package io.github.jibrilfr.fahimtu.ui.components

import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import io.github.jibrilfr.fahimtu.R
import kotlin.math.roundToInt

/** A slider for a text size, in steps of 5 %, with a light vibration at each step. */
@Composable
fun TextSizeSlider(size: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberAppHaptics()
    val percent = stringResource(R.string.common_percent, (size * 100).roundToInt())
    Slider(
        size,
        { v ->
            val rounded = (v * 20).roundToInt() / 20f
            if (rounded != size) {
                haptics.tick()
                onChange(rounded)
            }
        },
        valueRange = range,
        steps = ((range.endInclusive - range.start) * 20).roundToInt() - 1,
        // TalkBack would read the position on the bar (« 25 % »): it is given the real size instead.
        modifier = modifier.semantics { stateDescription = percent }
    )
}

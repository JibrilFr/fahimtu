package io.github.jibrilfr.fahimtu.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * The vibrations of the app, named by what they mean (decision of 19/12/2026): few of them, short and clear, always the
 * same for the same action. The more often an action comes back, the lighter it is; ordinary buttons, scrolling and
 * opening a screen do not vibrate.
 *
 * Only Android's predefined effects are used: each phone plays them with its own motor, and the touch vibration setting
 * of the phone is respected (nothing vibrates if the user turned it off).
 */
class AppHaptics(private val feedback: HapticFeedback) {
    /** The bottom bar is held, or a slider moves by one step: a light tick. */
    fun tick() = feedback.performHapticFeedback(HapticFeedbackType.SegmentTick)

    /** Something lands or is chosen (tab touched or released, onboarding answer, « Su » / « Pas su »): a clear click. */
    fun click() = feedback.performHapticFeedback(HapticFeedbackType.VirtualKey)

    /** An answer, right or wrong: the two can be told apart without looking. */
    fun answer(correct: Boolean) = if (correct) success() else feedback.performHapticFeedback(HapticFeedbackType.Reject)

    /** Something is achieved: right answer, end of a session, record, end of the onboarding. */
    fun success() = feedback.performHapticFeedback(HapticFeedbackType.Confirm)

    /** A switch, a checkbox or the bookmark. */
    fun toggle(on: Boolean) = feedback.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)

    /** A long press that opens a menu. */
    fun longPress() = feedback.performHapticFeedback(HapticFeedbackType.LongPress)
}

@Composable
fun rememberAppHaptics(): AppHaptics {
    val feedback = LocalHapticFeedback.current
    return remember(feedback) { AppHaptics(feedback) }
}

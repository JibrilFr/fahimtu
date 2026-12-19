package io.github.jibrilfr.fahimtu

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import io.github.jibrilfr.fahimtu.ui.components.AppHaptics
import org.junit.Assert.assertEquals
import org.junit.Test

/** The vibrations: one effect per meaning (decision of 19/12/2026). */
class AppHapticsTest {
    private val played = mutableListOf<HapticFeedbackType>()
    private val haptics = AppHaptics(
        object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                played += hapticFeedbackType
            }
        }
    )

    @Test
    fun `landing on a tab is clearer than sliding over it`() {
        haptics.tick()
        haptics.click()
        assertEquals(listOf(HapticFeedbackType.SegmentTick, HapticFeedbackType.VirtualKey), played)
    }

    @Test
    fun `right and wrong do not feel the same`() {
        haptics.answer(correct = true)
        haptics.answer(correct = false)
        assertEquals(listOf(HapticFeedbackType.Confirm, HapticFeedbackType.Reject), played)
    }
}

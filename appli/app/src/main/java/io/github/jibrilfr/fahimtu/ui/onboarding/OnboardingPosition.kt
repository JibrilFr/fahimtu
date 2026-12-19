package io.github.jibrilfr.fahimtu.ui.onboarding

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver

/**
 * Where the user is in the questions. [step]: the one on screen. [reached]: the furthest one, the first without an
 * answer: the user may look back at the previous ones and come down again, never further.
 */
data class OnboardingPosition(val step: Int = 0, val reached: Int = 0) {
    val canGoBack: Boolean get() = step > 0
    val canGoForward: Boolean get() = step < reached

    /** The question on screen is answered (again): the next one comes. */
    fun answered() = OnboardingPosition(step + 1, maxOf(reached, step + 1))

    fun back() = if (canGoBack) copy(step = step - 1) else this

    fun forward() = if (canGoForward) copy(step = step + 1) else this

    companion object {
        val Saver: Saver<OnboardingPosition, Any> = listSaver(
            save = { listOf(it.step, it.reached) },
            restore = { OnboardingPosition(it[0], it[1]) }
        )
    }
}

/** The pace at which a question appears: its words one after the other, then its answers one by one. */
object QuestionReveal {
    private const val MAX_TITLE_MS = 1_000L
    private const val MAX_WORD_MS = 110L

    /** Between the end of the question and the first answer, then between two answers. */
    const val ANSWER_DELAY_MS = 170L

    /** The time of each word: a long question does not take longer than a second in all. */
    fun wordDelay(wordCount: Int): Long = if (wordCount <= 0) 0 else minOf(MAX_WORD_MS, MAX_TITLE_MS / wordCount)
}

package io.github.jibrilfr.fahimtu.review

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * FSRS-6 (Free Spaced Repetition Scheduler), Anki's algorithm, reduced to our two buttons:
 * « Pas su » is grade 1 (Again), « Su » grade 3 (Good).
 *
 * Formulas and default parameters: https://github.com/open-spaced-repetition/fsrs4anki/wiki/The-Algorithm
 * Intervals are counted in whole days (the day ends at 4 am, see [StudyDay]).
 */
object Fsrs {
    /** Default parameters of FSRS-6. */
    val W = doubleArrayOf(
        0.212, 1.2931, 2.3065, 8.2956, 6.4133, 0.8334, 3.0194, 0.001, 1.8722, 0.1666, 0.796,
        1.4835, 0.0614, 0.2629, 1.6483, 0.6014, 1.8729, 0.5425, 0.0912, 0.0658, 0.1542
    )

    /** Target probability of remembering the word on the day it comes back. */
    const val RETENTION = 0.9

    const val AGAIN = 1
    const val GOOD = 3

    private const val MAX_INTERVAL = 36_500

    private val decay = -W[20]
    private val factor = 0.9.pow(1 / decay) - 1

    /** Probability of remembering the word after [days] days, for a stability [stability]. */
    fun retrievability(days: Double, stability: Double): Double = (1 + factor * days / stability).pow(decay)

    /** Number of days before the next review. */
    fun interval(stability: Double): Int = (stability / factor * (RETENTION.pow(1 / decay) - 1)).roundToInt().coerceIn(1, MAX_INTERVAL)

    fun initialStability(grade: Int): Double = W[grade - 1]

    fun initialDifficulty(grade: Int): Double = (W[4] - exp(W[5] * (grade - 1)) + 1).coerceIn(1.0, 10.0)

    fun nextDifficulty(difficulty: Double, grade: Int): Double {
        val delta = -W[6] * (grade - 3)
        val damped = difficulty + delta * (10 - difficulty) / 9
        // Back towards the initial difficulty of "Easy", unbounded (like the reference implementations).
        val target = W[4] - exp(W[5] * 3) + 1
        return (W[7] * target + (1 - W[7]) * damped).coerceIn(1.0, 10.0)
    }

    fun stabilityAfterSuccess(difficulty: Double, stability: Double, r: Double): Double =
        stability * (exp(W[8]) * (11 - difficulty) * stability.pow(-W[9]) * (exp(W[10] * (1 - r)) - 1) + 1)

    fun stabilityAfterLapse(difficulty: Double, stability: Double, r: Double): Double {
        val after = W[11] * difficulty.pow(-W[12]) * ((stability + 1).pow(W[13]) - 1) * exp(W[14] * (1 - r))
        return min(after, stability / exp(W[17] * W[18]))
    }

    /** Review on the same day (after a « Pas su » in the session, for example). */
    fun shortTermStability(stability: Double, grade: Int): Double {
        var gain = exp(W[17] * (grade - 3 + W[18])) * stability.pow(-W[19])
        if (grade >= 3) gain = max(gain, 1.0)
        return stability * gain
    }

    data class Memory(val stability: Double, val difficulty: Double)

    /** First encounter with the word. */
    fun first(grade: Int) = Memory(initialStability(grade), initialDifficulty(grade))

    /** New memory after an answer, [days] days after the previous review. */
    fun after(memory: Memory, grade: Int, days: Long): Memory {
        val d = nextDifficulty(memory.difficulty, grade)
        val s = when {
            days <= 0 -> shortTermStability(memory.stability, grade)
            grade == AGAIN -> stabilityAfterLapse(memory.difficulty, memory.stability, retrievability(days.toDouble(), memory.stability))
            else -> stabilityAfterSuccess(memory.difficulty, memory.stability, retrievability(days.toDouble(), memory.stability))
        }
        return Memory(s.coerceAtLeast(0.01), d)
    }
}

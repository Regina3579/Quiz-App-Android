package com.regina.quizisland.game

import com.regina.quizisland.data.Question

/**
 * One question the player got wrong, for the "Learn From Mistakes" review on
 * the result screens.
 *
 * [picked] is the answer they chose, or null when there was none: the clock
 * ran out ([timedOut]), or a level was resumed from a save made before picks
 * were kept.
 */
data class Mistake(
    /** 1-based position in the round ("Question 4"). */
    val number: Int,
    val question: Question,
    val picked: Int?,
    val timedOut: Boolean,
)

object Mistakes {
    /**
     * The wrong answers of a round, in the order they were played.
     * [picks] lines up with [results]; a null pick counts as a timeout only
     * when [nullPickIsTimeout] (timed challenges).
     */
    fun of(
        questions: List<Question>,
        results: List<Boolean>,
        picks: List<Int?>,
        nullPickIsTimeout: Boolean,
    ): List<Mistake> = results.indices.filter { !results[it] }.mapNotNull { i ->
        val question = questions.getOrNull(i) ?: return@mapNotNull null
        val pick = picks.getOrNull(i)?.takeIf { it in question.options.indices && it != question.correctIndex }
        Mistake(i + 1, question, pick, timedOut = pick == null && nullPickIsTimeout)
    }
}

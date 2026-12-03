package com.regina.quizisland.data

import kotlin.math.roundToInt

/** Gems, stars and hint prices — the same numbers as the iOS GemRules. */
object GemRules {
    const val PER_CORRECT = 5
    val HINT_COSTS = listOf(10, 20)
    const val FIFTY_FIFTY_COST = 25
    const val STREAK_OF_THREE = 5
    const val STREAK_OF_FIVE = 10
    const val PERFECT_ROUND = 20

    /** Price of the next hint once [used] hints were bought on this question. */
    fun hintCost(used: Int): Int = HINT_COSTS[used.coerceIn(0, HINT_COSTS.size - 1)]

    fun longestStreak(results: List<Boolean>): Int {
        var best = 0
        var run = 0
        for (correct in results) {
            run = if (correct) run + 1 else 0
            best = maxOf(best, run)
        }
        return best
    }

    fun reward(
        results: List<Boolean>,
        correct: Int,
        total: Int,
        streakMultiplier: Int = 1,
        awardsStreakBonuses: Boolean = true,
        perfectBonus: Int? = null,
        completionBonus: Int = 0,
    ): GemReward {
        val streak = longestStreak(results)
        val perfect = total > 0 && correct == total
        return GemReward(
            correctCount = correct,
            perCorrect = correct * PER_CORRECT,
            streakThreeBonus = if (awardsStreakBonuses && streak >= 3) STREAK_OF_THREE * streakMultiplier else 0,
            streakFiveBonus = if (awardsStreakBonuses && streak >= 5) STREAK_OF_FIVE * streakMultiplier else 0,
            perfectBonus = if (perfect) perfectBonus ?: PERFECT_ROUND else 0,
            completionBonus = completionBonus,
            longestStreak = streak,
        )
    }

    fun bestPossible(
        questionCount: Int,
        streakMultiplier: Int = 1,
        awardsStreakBonuses: Boolean = true,
        perfectBonus: Int? = null,
        completionBonus: Int = 0,
    ): Int = reward(List(questionCount) { true }, questionCount, questionCount,
        streakMultiplier, awardsStreakBonuses, perfectBonus, completionBonus).total

    /** Percentage rounded half away from zero, like Swift's `.rounded()`. */
    fun percent(score: Int, total: Int): Int =
        if (total <= 0) 0 else (score.toDouble() / total * 100).roundToInt()

    /** ≥ 90 % → 3, ≥ 70 % → 2, ≥ 50 % → 1. */
    fun stars(score: Int, total: Int): Int {
        val p = percent(score, total)
        return when {
            p >= 90 -> 3
            p >= 70 -> 2
            p >= 50 -> 1
            else -> 0
        }
    }
}

data class GemReward(
    val correctCount: Int,
    val perCorrect: Int,
    val streakThreeBonus: Int,
    val streakFiveBonus: Int,
    val perfectBonus: Int,
    val completionBonus: Int,
    val longestStreak: Int,
) {
    val total: Int get() = perCorrect + streakThreeBonus + streakFiveBonus + perfectBonus + completionBonus
    val isPerfect: Boolean get() = perfectBonus > 0
}

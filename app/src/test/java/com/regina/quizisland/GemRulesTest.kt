package com.regina.quizisland

import com.regina.quizisland.data.GemRules
import com.regina.quizisland.data.ProMode
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

/** The gem and star numbers, checked against game_rules.json (the iOS source of truth). */
class GemRulesTest {
    private val gems = TestData.rules["gems"]!!.jsonObject
    private val hints = TestData.rules["hints"]!!.jsonObject

    @Test fun constantsMatchTheRulesFile() {
        assertEquals(gems["perCorrect"]!!.jsonPrimitive.int, GemRules.PER_CORRECT)
        assertEquals(gems["streakOfThree"]!!.jsonPrimitive.int, GemRules.STREAK_OF_THREE)
        assertEquals(gems["streakOfFive"]!!.jsonPrimitive.int, GemRules.STREAK_OF_FIVE)
        assertEquals(gems["perfectRound"]!!.jsonPrimitive.int, GemRules.PERFECT_ROUND)
        assertEquals(hints["costs"]!!.jsonArray.map { it.jsonPrimitive.int }, GemRules.HINT_COSTS)
        assertEquals(hints["fiftyFiftyCost"]!!.jsonPrimitive.int, GemRules.FIFTY_FIFTY_COST)
    }

    @Test fun aPerfectMapLevelPaysTheDocumentedBest() {
        val best = GemRules.reward(List(10) { true }, 10, 10).total
        assertEquals(gems["mapLevelBest"]!!.jsonPrimitive.int, best)
    }

    @Test fun starsFollowThePercentThresholds() {
        assertEquals(3, GemRules.stars(9, 10))
        assertEquals(3, GemRules.stars(10, 10))
        assertEquals(2, GemRules.stars(7, 10))
        assertEquals(2, GemRules.stars(8, 10))
        assertEquals(1, GemRules.stars(5, 10))
        assertEquals(1, GemRules.stars(6, 10))
        assertEquals(0, GemRules.stars(4, 10))
        assertEquals(0, GemRules.stars(0, 10))
        assertEquals(0, GemRules.stars(0, 0))
    }

    @Test fun percentRoundsHalfAwayFromZeroLikeSwift() {
        assertEquals(67, GemRules.percent(2, 3))
        assertEquals(50, GemRules.percent(1, 2))
        assertEquals(13, GemRules.percent(2, 15)) // 13.33
        assertEquals(87, GemRules.percent(13, 15)) // 86.67
    }

    @Test fun streakBonusesUseTheLongestStreakOnce() {
        // ✓✓✓✗✓✓✓✓✓✗ → longest 5: both bonuses, once each.
        val results = listOf(true, true, true, false, true, true, true, true, true, false)
        val r = GemRules.reward(results, 8, 10)
        assertEquals(5, r.longestStreak)
        assertEquals(40, r.perCorrect)
        assertEquals(5, r.streakThreeBonus)
        assertEquals(10, r.streakFiveBonus)
        assertEquals(0, r.perfectBonus)
        assertEquals(55, r.total)
    }

    @Test fun hintPricesClampToTheLastPrice() {
        assertEquals(10, GemRules.hintCost(0))
        assertEquals(20, GemRules.hintCost(1))
        assertEquals(20, GemRules.hintCost(5))
    }

    @Test fun everyModeMatchesItsRulesEntry() {
        val modes = TestData.rules["modes"]!!.jsonArray.map { it.jsonObject }
        assertEquals(ProMode.entries.size, modes.size)
        modes.forEach { m ->
            val mode = ProMode.fromKey(m["id"]!!.jsonPrimitive.content)!!
            assertEquals(mode.key, m["questions"]!!.jsonPrimitive.int, mode.questionCount)
            assertEquals(mode.key, m["completionBonus"]!!.jsonPrimitive.int, mode.completionBonus)
            assertEquals(mode.key, m["perfectBonus"]!!.jsonPrimitive.int, mode.perfectBonus)
            assertEquals(mode.key, m["streakMultiplier"]!!.jsonPrimitive.int, mode.streakMultiplier)
            assertEquals(mode.key, m["tagline"]!!.jsonPrimitive.content, mode.tagline)
            assertEquals(mode.key, m["title"]!!.jsonPrimitive.content, mode.title)
            assertEquals(mode.key, m["bestPossibleGems"]!!.jsonPrimitive.int, mode.bestPossibleGems)
            val seconds = m["secondsPerQuestion"]!!.jsonPrimitive.content.toIntOrNull()
            assertEquals(mode.key, seconds, mode.secondsPerQuestion)
        }
    }
}

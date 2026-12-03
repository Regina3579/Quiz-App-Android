package com.regina.quizisland.data

import androidx.compose.ui.graphics.Color

/**
 * The six challenge modes. [key] is what is saved on the device (best scores,
 * rounds played) and must never change — Gems Rush is saved as "jewelRush".
 */
enum class ProMode(
    val key: String,
    val title: String,
    val emoji: String,
    val tagline: String,
    val questionCount: Int,
    val secondsPerQuestion: Int?,
    val completionBonus: Int,
    val start: Color,
    val end: Color,
) {
    DailyChallenge("dailyChallenge", "Daily Challenge", "📅",
        "5 questions from today's adventure · once a day", 5, null, 20,
        Color(0xFF6BCCF5), Color(0xFF3373DB)),
    TimedChallenge("timedChallenge", "Timed Challenge", "⏱️",
        "10 questions · 15 seconds each", 10, 15, 10,
        Color(0xFFFC7359), Color(0xFFED3873)),
    LightningRound("lightningRound", "Lightning Round", "⚡️",
        "10 easy questions · 8 seconds each", 10, 8, 10,
        Color(0xFFFFC73D), Color(0xFFFA7D24)),
    PerfectRun("perfectRun", "Perfect Run", "🎯",
        "One wrong answer ends the round", 10, null, 20,
        Color(0xFF59D1A1), Color(0xFF1A948C)),
    GemsRush("jewelRush", "Gems Rush", "💎",
        "Build a streak, earn more gems", 10, null, 10,
        Color(0xFFFF75C7), Color(0xFFB83DDB)),
    CategoryMaster("categoryMaster", "Category Master", "🏅",
        "15 questions from one category", 15, null, 20,
        Color(0xFF73A1FF), Color(0xFF5452D9));

    val isPro: Boolean get() = this != DailyChallenge
    val isTimed: Boolean get() = secondsPerQuestion != null
    val endsOnWrongAnswer: Boolean get() = this == PerfectRun
    val isOncePerDay: Boolean get() = this == DailyChallenge
    val needsCategory: Boolean get() = this == CategoryMaster
    val streakMultiplier: Int get() = if (this == GemsRush) 2 else 1
    val awardsStreakBonuses: Boolean get() = this != DailyChallenge
    val perfectBonus: Int get() = if (this == DailyChallenge) 5 else GemRules.PERFECT_ROUND

    val bestPossibleGems: Int
        get() = GemRules.bestPossible(questionCount, streakMultiplier, awardsStreakBonuses,
            perfectBonus, completionBonus)

    companion object {
        /** The four cards painted in the Pro hub, in reading order. */
        val hubModes = listOf(LightningRound, PerfectRun, GemsRush, CategoryMaster)
        val proModes = entries.filter { it.isPro }
        fun fromKey(key: String): ProMode? = entries.firstOrNull { it.key == key }
    }
}

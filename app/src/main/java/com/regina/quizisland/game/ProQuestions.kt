package com.regina.quizisland.game

import com.regina.quizisland.data.Content
import com.regina.quizisland.data.DailyChallenge
import com.regina.quizisland.data.ProMode
import com.regina.quizisland.data.Question
import kotlin.random.Random

/** Draws a fresh set of questions for each challenge round (iOS ProQuestions.draw). */
object ProQuestions {
    fun draw(mode: ProMode, content: Content, daily: DailyChallenge, islandId: Int?, random: Random = Random.Default): List<Question> =
        when (mode) {
            ProMode.DailyChallenge -> daily.todaysQuestions()
            ProMode.LightningRound -> content.proEasy.shuffled(random).take(mode.questionCount)
            ProMode.TimedChallenge -> content.proMedium.shuffled(random).take(mode.questionCount)
            ProMode.GemsRush -> content.proEasy.shuffled(random).take(3) +
                content.proMedium.shuffled(random).take(mode.questionCount - 3)
            ProMode.PerfectRun -> content.proEasy.shuffled(random).take(3) +
                content.proMedium.shuffled(random).take(4) +
                content.proHard.shuffled(random).take(3)
            ProMode.CategoryMaster -> categoryQuestions(content, islandId, mode.questionCount, random)
        }

    /**
     * An even share from every level, the remainder going to the hardest
     * levels: 15 from 10 levels = 1 each from 1–5, 2 each from 6–10.
     */
    fun categoryQuestions(content: Content, islandId: Int?, count: Int, random: Random = Random.Default): List<Question> {
        val island = islandId?.let { content.island(it) } ?: return emptyList()
        val levels = island.levels.sortedBy { it.number }
        if (levels.isEmpty()) return emptyList()
        val perLevel = IntArray(levels.size) { count / levels.size }
        var leftover = count % levels.size
        var i = levels.size - 1
        while (leftover > 0 && i >= 0) {
            perLevel[i] += 1
            leftover -= 1
            i -= 1
        }
        return levels.flatMapIndexed { index, level -> level.questions.shuffled(random).take(perLevel[index]) }
            .take(count)
    }
}

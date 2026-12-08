package com.regina.quizisland

import com.regina.quizisland.data.MemoryStore
import com.regina.quizisland.data.ProMode
import com.regina.quizisland.data.QuizResume
import com.regina.quizisland.game.ProSession
import com.regina.quizisland.game.QuizSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** "Learn From Mistakes": the result screens list exactly the questions answered wrong. */
class MistakesTest {
    private val content = TestData.content
    private val island = content.islands[0]

    private fun level(store: MemoryStore = MemoryStore()) =
        QuizSession(island, island.level(1)!!, content, QuizResume(store), Random(7))

    private fun wrongPick(correct: Int) = (correct + 1) % 4

    @Test fun aLevelListsOnlyTheWrongAnswersWithWhatWasPicked() {
        val s = level()
        val wrongAt = setOf(1, 4, 9)
        repeat(10) { i ->
            val q = s.currentQuestion
            s.select(if (i in wrongAt) wrongPick(q.correctIndex) else q.correctIndex)
            s.next()
        }
        val m = s.mistakes
        assertEquals(listOf(2, 5, 10), m.map { it.number })
        m.forEach {
            assertEquals(wrongPick(it.question.correctIndex), it.picked)
            assertFalse(it.timedOut)
            assertEquals(s.questions[it.number - 1], it.question)
        }
    }

    @Test fun aPerfectLevelHasNoMistakesAndPlayAgainClearsThem() {
        val s = level()
        repeat(10) { s.select(s.currentQuestion.correctIndex); s.next() }
        assertTrue(s.mistakes.isEmpty())
        s.restart()
        s.select(wrongPick(s.currentQuestion.correctIndex))
        assertEquals(1, s.mistakes.size)
        s.restart()
        assertTrue(s.mistakes.isEmpty())
    }

    @Test fun aResumedLevelKeepsItsPicks() {
        val store = MemoryStore()
        val first = level(store)
        first.select(wrongPick(first.currentQuestion.correctIndex)); first.next()
        first.select(first.currentQuestion.correctIndex); first.next()
        val again = level(store)
        assertEquals(2, again.currentIndex)
        assertEquals(wrongPick(again.questions[0].correctIndex), again.mistakes.single().picked)
    }

    @Test fun aSaveFromBeforePicksWereKeptStillListsTheMistake() {
        val store = MemoryStore()
        val first = level(store)
        first.select(wrongPick(first.currentQuestion.correctIndex)); first.next()
        // Remove the picks, as in a save written by version 1.0.1.
        val key = "quizspark.quiz.inProgress.v1"
        val old = store.getString(key)!!
        store.putString(key, old.replace(Regex(""""picks":\[[^\]]*\],?"""), ""))
        assertFalse(store.getString(key)!!.contains("picks"))
        val again = level(store)
        assertEquals(1, again.currentIndex)
        val m = again.mistakes.single()
        assertEquals(1, m.number)
        assertNull(m.picked)
        assertFalse(m.timedOut)
    }

    @Test fun aTimedChallengeMarksARunOutClock() {
        val s = ProSession(ProMode.TimedChallenge, null) { content.islands[0].level(2)!!.questions }
        s.startClock()
        repeat(ProMode.TimedChallenge.secondsPerQuestion!!) { s.tick() }
        assertTrue(s.timedOut)
        s.next()
        s.select(wrongPick(s.currentQuestion.correctIndex))
        val m = s.mistakes
        assertEquals(listOf(1, 2), m.map { it.number })
        assertTrue(m[0].timedOut); assertNull(m[0].picked)
        assertFalse(m[1].timedOut); assertEquals(wrongPick(m[1].question.correctIndex), m[1].picked)
    }

    @Test fun aPerfectRunListsTheAnswerThatEndedIt() {
        val s = ProSession(ProMode.PerfectRun, null) { content.islands[0].level(3)!!.questions }
        s.select(s.currentQuestion.correctIndex); s.next()
        s.select(wrongPick(s.currentQuestion.correctIndex)); s.next()
        assertTrue(s.isFinished)
        assertEquals(listOf(2), s.mistakes.map { it.number })
    }
}

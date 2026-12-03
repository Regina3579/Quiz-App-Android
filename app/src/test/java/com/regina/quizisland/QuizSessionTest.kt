package com.regina.quizisland

import com.regina.quizisland.data.Content
import com.regina.quizisland.data.MemoryStore
import com.regina.quizisland.data.QuizResume
import com.regina.quizisland.game.QuizSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuizSessionTest {
    private val content = TestData.content
    private val island = content.islands[0]

    /** The same data with no written clues (today every question has one, so build that case). */
    private val noClues = Content.parse({ name -> if (name == "hints.json") """{"clues":{}}""" else TestData.read(name) }) { it.hashCode() }

    private fun session(level: Int = 1, store: MemoryStore = MemoryStore(), data: Content = content) =
        QuizSession(island, island.level(level)!!, data, QuizResume(store), Random(7))

    @Test fun everyQuestionHasAWrittenClue() {
        assertTrue(session().hasClue)
    }

    @Test fun aQuestionWithAClueSellsTheClueThenOneCrossOut() {
        val s = session()
        assertEquals(2, s.hintsForSale)
        assertEquals(10, s.nextHintCost)
        s.revealHint()
        assertNotNull(s.clue)
        assertTrue(s.eliminated.isEmpty())
        assertEquals(20, s.nextHintCost)
        s.revealHint()
        assertEquals(1, s.eliminated.size)
        assertFalse(s.canBuyHint)
        assertTrue(s.currentQuestion.correctIndex !in s.eliminated)
    }

    @Test fun aQuestionWithoutAClueCrossesOutTwo() {
        val s = session(data = noClues)
        assertFalse(s.hasClue)
        assertEquals(2, s.hintsForSale)
        s.revealHint(); s.revealHint()
        assertEquals(2, s.eliminated.size)
        assertFalse(s.canBuyHint)
        assertTrue(s.currentQuestion.correctIndex !in s.eliminated)
    }

    @Test fun fiftyFiftyOnlyOnAnUntouchedQuestion() {
        val s = session()
        assertTrue(s.canBuyFiftyFifty)
        s.revealFiftyFifty()
        assertEquals(2, s.eliminated.size)
        assertTrue(s.currentQuestion.correctIndex !in s.eliminated)
        assertFalse(s.canBuyFiftyFifty)
    }

    @Test fun noHintsAfterAnswering() {
        val s = session()
        s.select(s.currentQuestion.correctIndex)
        assertFalse(s.canBuyHint)
        assertFalse(s.canBuyFiftyFifty)
    }

    @Test fun aWholeLevelScoresAndFinishes() {
        val s = session()
        repeat(10) { i ->
            val right = i % 3 != 0 // 4 wrong (0, 3, 6, 9), 6 right
            val pick = if (right) s.currentQuestion.correctIndex else (s.currentQuestion.correctIndex + 1) % 4
            assertEquals(right, s.select(pick))
            assertNull("second tap is ignored", s.select(pick))
            s.next()
        }
        assertTrue(s.isFinished)
        assertEquals(6, s.score)
        assertEquals(1, s.starsEarned)
    }

    @Test fun aHalfPlayedLevelResumesWhereItStopped() {
        val store = MemoryStore()
        val first = session(store = store)
        first.select(first.currentQuestion.correctIndex); first.next()
        first.select(first.currentQuestion.correctIndex); first.next()
        first.revealHint()
        val again = session(store = store)
        assertEquals(2, again.currentIndex)
        assertEquals(2, again.score)
        assertEquals(first.eliminated, again.eliminated)
        assertEquals(first.clue, again.clue)
    }

    @Test fun finishingClearsTheSavedPlace() {
        val store = MemoryStore()
        val s = session(store = store)
        repeat(10) { s.select(s.currentQuestion.correctIndex); s.next() }
        assertNull(QuizResume(store).load(island.id, 1))
        assertEquals(0, session(store = store).currentIndex)
    }
}

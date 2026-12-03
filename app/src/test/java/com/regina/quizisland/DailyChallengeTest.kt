package com.regina.quizisland

import com.regina.quizisland.data.DailyChallenge
import com.regina.quizisland.data.MemoryStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class DailyChallengeTest {
    private val islands = TestData.content.islands
    private val zone = ZoneId.of("Asia/Kolkata")

    private fun daily(store: MemoryStore, date: LocalDate) = DailyChallenge(store, islands, { zone }, { date })

    @Test fun weekdaysFollowTheSchedule() {
        val d = daily(MemoryStore(), LocalDate.of(2026, 12, 7))
        assertEquals(0, d.island(LocalDate.of(2026, 12, 7))!!.id)  // Monday → Jungle
        assertEquals(1, d.island(LocalDate.of(2026, 12, 8))!!.id)  // Tuesday → Galaxy
        assertEquals(3, d.island(LocalDate.of(2026, 12, 9))!!.id)  // Wednesday → Ocean
        assertEquals(2, d.island(LocalDate.of(2026, 12, 10))!!.id) // Thursday → Dino
        assertEquals(6, d.island(LocalDate.of(2026, 12, 11))!!.id) // Friday → Science
        val weekend = listOf(4, 5, 7, 8, 9)
        assertTrue(d.island(LocalDate.of(2026, 12, 12))!!.id in weekend)
        assertTrue(d.island(LocalDate.of(2026, 12, 13))!!.id in weekend)
    }

    @Test fun fiveDistinctQuestionsFromTodaysIsland() {
        val date = LocalDate.of(2026, 12, 3)
        val d = daily(MemoryStore(), date)
        val set = d.todaysQuestions(date)
        assertEquals(5, set.size)
        assertEquals(5, set.map { it.prompt }.toSet().size)
        val island = d.island(date)!!
        val prompts = island.levels.flatMap { l -> l.questions.map { it.prompt } }.toSet()
        set.forEach { assertTrue(it.prompt, it.prompt in prompts) }
    }

    @Test fun theSetStaysTheSameAllDay() {
        val date = LocalDate.of(2026, 12, 3)
        val store = MemoryStore()
        val first = daily(store, date).todaysQuestions(date).map { it.prompt }
        // A fresh object on the same store (the app restarted) gives the same five.
        val again = daily(store, date).todaysQuestions(date).map { it.prompt }
        assertEquals(first, again)
    }

    @Test fun thePickIsDeterministicForADay() {
        val date = LocalDate.of(2026, 12, 3)
        val a = daily(MemoryStore(), date)
        val b = daily(MemoryStore(), date)
        assertEquals(a.pickKeys(a.dayNumber(date), date), b.pickKeys(b.dayNumber(date), date))
    }

    @Test fun aNewDayBringsANewSet() {
        val store = MemoryStore()
        val today = LocalDate.of(2026, 12, 3)
        val tomorrow = today.plusDays(7) // same weekday, same island
        val first = daily(store, today).todaysQuestions(today).map { it.prompt }
        val next = daily(store, tomorrow).todaysQuestions(tomorrow).map { it.prompt }
        assertNotEquals(first, next)
    }

    @Test fun dayNumberCountsLocalMidnights() {
        val d = daily(MemoryStore(), LocalDate.of(2026, 12, 3))
        assertEquals(1, d.dayNumber(LocalDate.of(2026, 12, 4)) - d.dayNumber(LocalDate.of(2026, 12, 3)))
    }
}

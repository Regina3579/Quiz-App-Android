package com.regina.quizisland

import com.regina.quizisland.data.GrownUpCheck
import com.regina.quizisland.data.MemoryStore
import com.regina.quizisland.data.Onboarding
import com.regina.quizisland.ui.StoreLinks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class OnboardingTest {
    @Test fun tourShowsOnceThenStaysClosed() {
        val store = MemoryStore()
        val first = Onboarding(store)
        assertTrue(first.tourShowing)
        first.finishTour()
        assertFalse(first.tourShowing)
        // Next launch reads the saved flag.
        assertFalse(Onboarding(store).tourShowing)
    }

    @Test fun replayShowsTheTourWithoutForgettingItWasSeen() {
        val store = MemoryStore()
        val o = Onboarding(store)
        o.finishTour()
        o.replayTour()
        assertTrue(o.tourShowing)
        o.finishTour()
        assertFalse(Onboarding(store).tourShowing)
    }

    @Test fun replayAlsoBringsBackTheQuizTip() {
        val o = Onboarding(MemoryStore())
        o.finishQuizTip()
        o.replayTour()
        assertTrue(o.quizTipPending)
    }

    @Test fun quizTipShowsOnce() {
        val store = MemoryStore()
        val o = Onboarding(store)
        assertTrue(o.quizTipPending)
        o.finishQuizTip()
        assertFalse(Onboarding(store).quizTipPending)
    }

    @Test fun grownUpCheckWantsTheProduct() {
        val c = GrownUpCheck(7, 8)
        assertTrue(c.isCorrect("56"))
        assertTrue(c.isCorrect(" 56 "))
        assertFalse(c.isCorrect("54"))
        assertFalse(c.isCorrect(""))
        assertFalse(c.isCorrect("abc"))
    }

    @Test fun grownUpSumsStayInTheTimesTable() {
        val r = Random(42)
        repeat(500) {
            val c = GrownUpCheck.random(r)
            assertTrue(c.a in 3..9)
            assertTrue(c.b in 6..9)
        }
    }

    @Test fun shareMessageCarriesThePlayLink() {
        val msg = StoreLinks.shareMessage("com.regina.quizisland")
        assertTrue(msg.endsWith("https://play.google.com/store/apps/details?id=com.regina.quizisland"))
        assertEquals("https://play.google.com/store/apps/details?id=x", StoreLinks.webUrl("x"))
    }
}

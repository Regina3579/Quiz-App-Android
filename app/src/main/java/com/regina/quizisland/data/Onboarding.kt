package com.regina.quizisland.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.random.Random

/**
 * First-use help: the map's welcome tour and the first-question tip card.
 * Each shows once by itself; Settings can play the tour again.
 */
class Onboarding(private val store: KeyValueStore) {
    /** True while the welcome tour should be on screen. */
    var tourShowing by mutableStateOf(!store.getBoolean(TOUR_SEEN_KEY, false)); private set

    /** True until the player has closed the "How to answer" card once. */
    var quizTipPending by mutableStateOf(!store.getBoolean(QUIZ_TIP_SEEN_KEY, false)); private set

    /** The tour was finished or skipped: do not show it by itself again. */
    fun finishTour() {
        tourShowing = false
        store.putBoolean(TOUR_SEEN_KEY, true)
    }

    /** "Replay the Tour" in Settings: the tour now, and the "How to Play" card on the next question. */
    fun replayTour() {
        tourShowing = true
        quizTipPending = true
    }

    fun finishQuizTip() {
        quizTipPending = false
        store.putBoolean(QUIZ_TIP_SEEN_KEY, true)
    }

    companion object {
        const val TOUR_SEEN_KEY = "quizspark.tour.seen"
        const val QUIZ_TIP_SEEN_KEY = "quizspark.quizTip.seen"
    }
}

/**
 * The "ask a grown-up" check shown before anything that leaves the app
 * (rating on Google Play, the share sheet). A times-table sum with a typed
 * answer: easy for an adult, hard for a young child to guess.
 */
class GrownUpCheck(val a: Int, val b: Int) {
    val question: String get() = "$a × $b"

    fun isCorrect(typed: String): Boolean = typed.trim().toIntOrNull() == a * b

    companion object {
        fun random(random: Random = Random.Default) = GrownUpCheck(random.nextInt(3, 10), random.nextInt(6, 10))
    }
}

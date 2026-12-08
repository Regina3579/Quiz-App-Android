package com.regina.quizisland.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.regina.quizisland.data.GemReward
import com.regina.quizisland.data.GemRules
import com.regina.quizisland.data.Island
import com.regina.quizisland.data.ProMode
import com.regina.quizisland.data.Question

/**
 * One challenge round (Daily or Pro). A port of the iOS ProQuizViewModel.
 * The clock is driven by the screen calling [tick] once a second, so it stops
 * on its own when the screen is gone. Rounds are never resumed.
 */
class ProSession(
    val mode: ProMode,
    val island: Island?,
    private val drawQuestions: () -> List<Question>,
) {
    var questions by mutableStateOf(drawQuestions()); private set
    var currentIndex by mutableIntStateOf(0); private set
    var score by mutableIntStateOf(0); private set
    var selectedOption by mutableStateOf<Int?>(null); private set
    var hasAnswered by mutableStateOf(false); private set
    var isFinished by mutableStateOf(false); private set
    var results by mutableStateOf<List<Boolean>>(emptyList()); private set
    /** The answer picked for each answered question (null = the clock ran out), in step with [results]. */
    var picks by mutableStateOf<List<Int?>>(emptyList()); private set
    var streak by mutableIntStateOf(0); private set
    var bestStreak by mutableIntStateOf(0); private set
    var timeRemaining by mutableIntStateOf(mode.secondsPerQuestion ?: 0); private set
    var endedEarly by mutableStateOf(false); private set
    var timedOut by mutableStateOf(false); private set
    /** False while the Leave dialog is open. */
    var clockRunning by mutableStateOf(false); private set

    val currentQuestion: Question
        get() = questions.getOrNull(currentIndex) ?: Question("—", listOf("—", "—", "—", "—"), 0, null)
    val totalQuestions: Int get() = questions.size
    val isLastQuestion: Boolean get() = currentIndex >= totalQuestions - 1
    val isTimed: Boolean get() = mode.secondsPerQuestion != null
    val isPerfect: Boolean get() = totalQuestions > 0 && score == totalQuestions
    private val allAnswered: Boolean get() = results.size >= totalQuestions

    /** The questions answered wrong (or timed out), for "Learn From Mistakes". */
    val mistakes: List<Mistake> get() = Mistakes.of(questions, results, picks, nullPickIsTimeout = true)

    val reward: GemReward
        get() = GemRules.reward(
            results = results,
            correct = score,
            total = totalQuestions,
            streakMultiplier = mode.streakMultiplier,
            awardsStreakBonuses = mode.awardsStreakBonuses,
            perfectBonus = mode.perfectBonus,
            completionBonus = if (allAnswered) mode.completionBonus else 0,
        )

    /** Returns whether the pick was right, or null if ignored. */
    fun select(index: Int): Boolean? {
        if (hasAnswered || isFinished) return null
        stopClock()
        selectedOption = index
        hasAnswered = true
        val correct = currentQuestion.isCorrect(index)
        record(correct, index)
        if (!correct && mode.endsOnWrongAnswer) endedEarly = true
        return correct
    }

    /** One second passed. Returns true when this tick ran the clock out. */
    fun tick(): Boolean {
        if (!clockRunning || hasAnswered || isFinished) return false
        if (timeRemaining > 0) timeRemaining -= 1
        if (timeRemaining == 0) {
            stopClock()
            timedOut = true
            selectedOption = null
            hasAnswered = true
            record(false, null)
            if (mode.endsOnWrongAnswer) endedEarly = true
            return true
        }
        return false
    }

    private fun record(correct: Boolean, pick: Int?) {
        results = results + correct
        picks = picks + pick
        if (correct) {
            score += 1
            streak += 1
            bestStreak = maxOf(bestStreak, streak)
        } else {
            streak = 0
        }
    }

    fun next() {
        if (!hasAnswered) return
        if (endedEarly || isLastQuestion) {
            stopClock()
            isFinished = true
            return
        }
        currentIndex += 1
        selectedOption = null
        hasAnswered = false
        timedOut = false
        timeRemaining = mode.secondsPerQuestion ?: 0
        startClock()
    }

    fun restart() {
        stopClock()
        questions = drawQuestions()
        currentIndex = 0
        score = 0
        selectedOption = null
        hasAnswered = false
        isFinished = false
        results = emptyList()
        picks = emptyList()
        streak = 0
        bestStreak = 0
        endedEarly = false
        timedOut = false
        timeRemaining = mode.secondsPerQuestion ?: 0
        startClock()
    }

    /** Starts (or resumes) the clock for the question on screen. */
    fun startClock() {
        if (!isTimed || isFinished || hasAnswered) return
        clockRunning = true
    }

    fun stopClock() {
        clockRunning = false
    }

    /** Keep Playing: iOS restarts the question's full time. */
    fun restartClockForQuestion() {
        if (!isTimed || isFinished || hasAnswered) return
        timeRemaining = mode.secondsPerQuestion ?: 0
        clockRunning = true
    }
}

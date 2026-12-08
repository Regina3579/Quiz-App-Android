package com.regina.quizisland.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.regina.quizisland.data.Content
import com.regina.quizisland.data.GemRules
import com.regina.quizisland.data.Island
import com.regina.quizisland.data.Level
import com.regina.quizisland.data.Question
import com.regina.quizisland.data.QuizResume

/**
 * One play of a map level: ten questions, hints, and the resume save.
 * A port of the iOS QuizViewModel. Sounds are played by the screen.
 */
class QuizSession(
    val island: Island,
    val level: Level,
    private val content: Content,
    private val resume: QuizResume,
    private val random: kotlin.random.Random = kotlin.random.Random.Default,
) {
    var currentIndex by mutableIntStateOf(0); private set
    var score by mutableIntStateOf(0); private set
    var selectedOption by mutableStateOf<Int?>(null); private set
    var hasAnswered by mutableStateOf(false); private set
    var isFinished by mutableStateOf(false); private set
    var eliminated by mutableStateOf<Set<Int>>(emptySet()); private set
    var results by mutableStateOf<List<Boolean>>(emptyList()); private set
    /** The answer picked for each answered question, in step with [results]. */
    var picks by mutableStateOf<List<Int?>>(emptyList()); private set
    var clue by mutableStateOf<String?>(null); private set

    init {
        resume.load(island.id, level.number)?.let(::restore)
    }

    val questions: List<Question> get() = level.questions
    val currentQuestion: Question get() = questions[currentIndex]
    val totalQuestions: Int get() = questions.size
    val isLastQuestion: Boolean get() = currentIndex == totalQuestions - 1
    val starsEarned: Int get() = GemRules.stars(score, totalQuestions)

    /** The questions answered wrong, for "Learn From Mistakes". */
    val mistakes: List<Mistake> get() = Mistakes.of(questions, results, picks, nullPickIsTimeout = false)

    /** Returns true when the pick was right. */
    fun select(index: Int): Boolean? {
        if (hasAnswered) return null
        selectedOption = index
        hasAnswered = true
        val correct = currentQuestion.isCorrect(index)
        if (correct) score += 1
        results = results + correct
        picks = picks + index
        persist()
        return correct
    }

    // ---------------------------------------------------------------- hints

    val hintsPossible: Int get() = maxOf(0, currentQuestion.options.size - 2)
    val hasClue: Boolean get() = content.hasClue(currentQuestion.prompt)
    val hintsTaken: Int get() = eliminated.size + (if (clue == null) 0 else 1)
    val hintsForSale: Int get() = minOf(GemRules.HINT_COSTS.size, hintsPossible + (if (hasClue) 1 else 0))
    val canBuyHint: Boolean get() = !hasAnswered && hintsTaken < hintsForSale
    val canBuyFiftyFifty: Boolean get() = !hasAnswered && hintsTaken == 0 && hintsPossible >= 2
    val nextHintCost: Int get() = GemRules.hintCost(hintsTaken)

    /** Hint 1 is the written clue (when there is one); after that, cross out one wrong answer. */
    fun revealHint() {
        if (!canBuyHint) return
        if (hasClue && clue == null) {
            clue = content.clues[currentQuestion.prompt]
        } else {
            val wrong = currentQuestion.options.indices
                .filter { it != currentQuestion.correctIndex && it !in eliminated }
            if (wrong.isNotEmpty()) eliminated = eliminated + wrong.random(random)
        }
        persist()
    }

    fun revealFiftyFifty() {
        if (!canBuyFiftyFifty) return
        val wrong = currentQuestion.options.indices.filter { it != currentQuestion.correctIndex }
        eliminated = wrong.shuffled(random).take(hintsPossible).toSet()
        persist()
    }

    // ---------------------------------------------------------------- flow

    fun next() {
        if (!hasAnswered) return
        if (isLastQuestion) {
            isFinished = true
            resume.finished(island.id, level.number)
            return
        }
        currentIndex += 1
        selectedOption = null
        hasAnswered = false
        eliminated = emptySet()
        clue = null
        persist()
    }

    fun restart() {
        currentIndex = 0
        score = 0
        selectedOption = null
        hasAnswered = false
        isFinished = false
        results = emptyList()
        picks = emptyList()
        eliminated = emptySet()
        clue = null
        resume.discard(island.id, level.number)
    }

    private fun persist() {
        if (isFinished) return
        resume.save(
            QuizResume.Snapshot(
                islandID = island.id,
                level = level.number,
                currentIndex = currentIndex,
                score = score,
                results = results,
                picks = picks,
                selectedOption = selectedOption,
                hasAnswered = hasAnswered,
                eliminated = eliminated.sorted(),
                clue = clue,
                prompt = currentQuestion.prompt,
            )
        )
    }

    private fun restore(saved: QuizResume.Snapshot) {
        if (!QuizResume.fits(saved, questions)) {
            resume.discard(island.id, level.number)
            return
        }
        currentIndex = saved.currentIndex
        score = saved.score
        results = saved.results
        // Saves made before picks were kept have none: those mistakes show without "Your answer".
        picks = saved.picks?.takeIf { it.size == saved.results.size } ?: List(saved.results.size) { null }
        selectedOption = if (saved.hasAnswered) saved.selectedOption else null
        hasAnswered = saved.hasAnswered
        eliminated = saved.eliminated.toSet()
        clue = saved.clue
    }
}

package com.regina.quizisland.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Saves a half-played map level after every answer, Next and hint, so a level
 * survives Android closing the app. Field names match the iOS snapshot.
 */
class QuizResume(private val store: KeyValueStore) {

    @Serializable
    data class Snapshot(
        val islandID: Int,
        val level: Int,
        val currentIndex: Int,
        val score: Int,
        val results: List<Boolean>,
        /** The answer picked for each entry of [results]. Android only; older saves have none. */
        val picks: List<Int?>? = null,
        val selectedOption: Int? = null,
        val hasAnswered: Boolean,
        val eliminated: List<Int>,
        val clue: String? = null,
        val prompt: String,
    )

    data class LevelRoute(val islandId: Int, val level: Int)

    private val json = Json { ignoreUnknownKeys = true }

    private fun key(islandId: Int, level: Int) = "$islandId-$level"

    private fun all(): Map<String, Snapshot> = store.getString(SAVES_KEY)?.let {
        runCatching { json.decodeFromString<Map<String, Snapshot>>(it) }.getOrNull()
    }.orEmpty()

    private fun write(saves: Map<String, Snapshot>) =
        store.putString(SAVES_KEY, json.encodeToString(saves))

    fun load(islandId: Int, level: Int): Snapshot? = all()[key(islandId, level)]

    fun save(snapshot: Snapshot) {
        val k = key(snapshot.islandID, snapshot.level)
        write(all() + (k to snapshot))
        store.putString(OPEN_KEY, k)
    }

    fun discard(islandId: Int, level: Int) = write(all() - key(islandId, level))

    /** The level was finished: drop its save and the reopen marker. */
    fun finished(islandId: Int, level: Int) {
        discard(islandId, level)
        if (store.getString(OPEN_KEY) == key(islandId, level)) store.remove(OPEN_KEY)
    }

    /** ✕ / back: keep the save, but do not reopen it at the next launch. */
    fun leftOnPurpose() = store.remove(OPEN_KEY)

    fun levelToReopen(): LevelRoute? {
        val k = store.getString(OPEN_KEY) ?: return null
        if (all()[k] == null) return null
        val parts = k.split("-").mapNotNull { it.toIntOrNull() }
        return if (parts.size == 2) LevelRoute(parts[0], parts[1]) else null
    }

    fun discardAll() {
        store.remove(SAVES_KEY)
        store.remove(OPEN_KEY)
    }

    companion object {
        private const val SAVES_KEY = "quizspark.quiz.inProgress.v1"
        private const val OPEN_KEY = "quizspark.quiz.openWhenLeft.v1"

        /** The iOS checks: throw a save away if it no longer adds up. */
        fun fits(saved: Snapshot, questions: List<Question>): Boolean {
            val question = questions.getOrNull(saved.currentIndex) ?: return false
            if (question.prompt != saved.prompt) return false
            if (saved.results.size != saved.currentIndex + (if (saved.hasAnswered) 1 else 0)) return false
            if (saved.score != saved.results.count { it }) return false
            if (saved.hasAnswered) {
                val pick = saved.selectedOption ?: return false
                if (pick !in question.options.indices) return false
                if (question.isCorrect(pick) != saved.results.last()) return false
            }
            return saved.eliminated.all { it in question.options.indices && it != question.correctIndex }
        }
    }
}

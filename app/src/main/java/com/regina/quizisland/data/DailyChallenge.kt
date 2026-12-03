package com.regina.quizisland.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

/**
 * The free Daily Challenge: five questions from today's island, the same five
 * all day, a new set at local midnight. A line-by-line port of the iOS
 * `DailyChallenge` (same weekday schedule, same SplitMix64 seed, same picking
 * passes), so both phones show the same set on the same day.
 */
class DailyChallenge(
    private val store: KeyValueStore,
    private val islands: List<Island>,
    private val zone: () -> ZoneId = { ZoneId.systemDefault() },
    private val today: () -> LocalDate = { LocalDate.now(zone()) },
) {
    @Serializable private data class SavedSet(val day: Long, val keys: List<String>)

    private val json = Json { ignoreUnknownKeys = true }

    fun dayNumber(date: LocalDate = today()): Long =
        Math.floorDiv(date.atStartOfDay(zone()).toEpochSecond(), 86_400L)

    fun island(date: LocalDate = today()): Island? {
        if (islands.isEmpty()) return null
        WEEKDAY_ISLAND[date.dayOfWeek]?.let { id -> islands.firstOrNull { it.id == id }?.let { return it } }
        val index = Math.floorMod(dayNumber(date), WEEKEND_POOL.size.toLong()).toInt()
        return islands.firstOrNull { it.id == WEEKEND_POOL[index] } ?: islands[0]
    }

    private fun question(key: String): Question? {
        val parts = key.split(".").mapNotNull { it.toIntOrNull() }
        if (parts.size != 3) return null
        val level = islands.firstOrNull { it.id == parts[0] }?.level(parts[1]) ?: return null
        return level.questions.getOrNull(parts[2])
    }

    private fun recent(): Map<String, Long> {
        val raw = store.getString(RECENT_KEY)?.let {
            runCatching { json.decodeFromString<Map<String, Long>>(it) }.getOrNull()
        }.orEmpty()
        val cutoff = dayNumber() - RECENT_WINDOW_DAYS
        return raw.filterValues { it >= cutoff }
    }

    fun noteSeen(keys: List<String>, date: LocalDate = today()) {
        val map = recent().toMutableMap()
        val day = dayNumber(date)
        keys.forEach { map[it] = day }
        store.putString(RECENT_KEY, json.encodeToString(map))
    }

    /** Every finished island level counts its questions as seen today. */
    fun noteLevelPlayed(islandId: Int, level: Int, questionCount: Int) =
        noteSeen((0 until questionCount).map { key(islandId, level, it) })

    fun todaysQuestions(date: LocalDate = today()): List<Question> {
        val day = dayNumber(date)
        store.getString(SET_KEY)?.let { raw ->
            val saved = runCatching { json.decodeFromString<SavedSet>(raw) }.getOrNull()
            if (saved != null && saved.day == day) {
                val restored = saved.keys.mapNotNull(::question)
                if (restored.size == saved.keys.size && restored.isNotEmpty()) return restored
            }
        }
        val keys = pickKeys(day, date)
        store.putString(SET_KEY, json.encodeToString(SavedSet(day, keys)))
        noteSeen(keys, date)
        return keys.mapNotNull(::question)
    }

    internal fun pickKeys(day: Long, date: LocalDate): List<String> {
        val island = island(date) ?: return emptyList()
        val rng = SwiftRandom(day * 2_654_435_761L)
        val seen = recent().keys
        val bands = listOf(1..2 to 2, 3..5 to 2, 6..10 to 1)
        val chosen = mutableListOf<String>()
        val usedLevels = mutableSetOf<Int>()
        for ((range, take) in bands) {
            val levels = rng.shuffled(island.levels.filter { it.number in range })
            if (levels.isEmpty()) continue
            var taken = 0
            for (preferFreshLevel in listOf(true, false)) {
                for (level in levels) {
                    if (taken >= take) continue
                    if (preferFreshLevel && level.number in usedLevels) continue
                    val candidates = level.questions.indices
                        .map { key(island.id, level.number, it) }
                        .filter { it !in chosen }
                    if (candidates.isEmpty()) continue
                    val fresh = candidates.filter { it !in seen }
                    val pool = fresh.ifEmpty { candidates }
                    rng.shuffled(pool).firstOrNull()?.let {
                        chosen += it
                        usedLevels += level.number
                        taken += 1
                    }
                }
                if (taken >= take) break
            }
        }
        if (chosen.size < QUESTION_COUNT) {
            val everything = island.levels.flatMap { level ->
                level.questions.indices.map { key(island.id, level.number, it) }
            }
            val spare = everything.filter { it !in chosen }.sortedBy { if (it in seen) 1 else 0 }
            for (candidate in rng.shuffled(spare)) {
                if (chosen.size < QUESTION_COUNT) chosen += candidate
            }
        }
        return chosen.take(QUESTION_COUNT)
    }

    companion object {
        const val QUESTION_COUNT = 5
        private const val RECENT_WINDOW_DAYS = 21
        private const val RECENT_KEY = "quizspark.daily.recent.v1"
        private const val SET_KEY = "quizspark.daily.set.v1"

        private val WEEKDAY_ISLAND = mapOf(
            DayOfWeek.MONDAY to 0,    // Jungle Kingdom
            DayOfWeek.TUESDAY to 1,   // Galaxy Quest
            DayOfWeek.WEDNESDAY to 3, // Ocean Paradise
            DayOfWeek.THURSDAY to 2,  // Dino Valley
            DayOfWeek.FRIDAY to 6,    // Science Lab
        )
        private val WEEKEND_POOL = listOf(4, 5, 7, 8, 9)

        fun key(islandId: Int, level: Int, index: Int) = "$islandId.$level.$index"
    }
}

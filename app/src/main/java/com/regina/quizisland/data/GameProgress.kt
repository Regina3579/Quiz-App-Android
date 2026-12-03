package com.regina.quizisland.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.UUID

@Serializable
data class LifetimeTally(
    val questionsAnswered: Int = 0,
    val correctAnswers: Int = 0,
    /** Never goes down: spending gems does not lower it. */
    val gemsEarned: Int = 0,
    val bestStreak: Int = 0,
    val perfectLevels: Int = 0,
    val perfectRunWins: Int = 0,
    /** Rounds finished, keyed by [ProMode.key]. */
    val proRounds: Map<String, Int> = emptyMap(),
)

@Serializable
data class PlacedSticker(
    val id: String = UUID.randomUUID().toString(),
    val stickerID: String,
    val page: Int,
    /** Position as a fraction of the page (0..1). */
    val x: Double,
    val y: Double,
    val scale: Double = 1.0,
    val rotation: Double = 0.0,
)

@Serializable
data class PlacedNote(
    val id: String = UUID.randomUUID().toString(),
    val page: Int,
    val x: Double,
    val y: Double,
    val text: String = "",
)

/** What banking a map level returned, for the result screen. */
data class LevelOutcome(
    val stars: Int,
    val reward: GemReward,
    val newAwards: List<Achievement>,
)

data class ProOutcome(
    val reward: GemReward,
    val newAwards: List<Achievement>,
    val isNewBest: Boolean,
)

/**
 * Everything the player has earned, saved on the device under the iOS keys
 * (port guide §9). A port of the iOS `GameProgress`; Compose observes the
 * state fields directly.
 */
class GameProgress(
    private val store: KeyValueStore,
    val content: Content,
    val daily: DailyChallenge,
    val resume: QuizResume,
    private val today: () -> LocalDate = { LocalDate.now() },
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    var stars by mutableStateOf<Map<String, Int>>(emptyMap()); private set
    var bestCorrect by mutableStateOf<Map<String, Int>>(emptyMap()); private set
    var gems by mutableIntStateOf(0); private set
    var ownedStickers by mutableStateOf<Set<String>>(emptySet()); private set
    var placedStickers by mutableStateOf<List<PlacedSticker>>(emptyList()); private set
    var placedNotes by mutableStateOf<List<PlacedNote>>(emptyList()); private set
    var proBestScores by mutableStateOf<Map<String, Int>>(emptyMap()); private set
    var dailyPlayedOn by mutableStateOf<LocalDate?>(null); private set
    var tally by mutableStateOf(LifetimeTally()); private set
    var unlockedAchievements by mutableStateOf<Set<String>>(emptySet()); private set
    var playerName by mutableStateOf(""); private set

    /** Set only from Google Play Billing (see ProStore). */
    var proActive by mutableStateOf(store.getBoolean(PRO_CACHE_KEY, false)); private set

    init { load() }

    private fun key(islandId: Int, level: Int) = "$islandId-$level"

    // ------------------------------------------------------------ player

    fun setName(name: String) {
        playerName = name.trim().take(NAME_MAX)
        store.putString(NAME_KEY, playerName)
    }

    val hasName: Boolean get() = playerName.isNotEmpty()

    fun setPro(active: Boolean) {
        proActive = active
        store.putBoolean(PRO_CACHE_KEY, active)
    }

    // ------------------------------------------------------------ stars and unlocks

    fun stars(islandId: Int, level: Int): Int = stars[key(islandId, level)] ?: 0
    fun totalStars(island: Island): Int = island.levels.sumOf { stars(island.id, it.number) }
    fun maxStars(island: Island): Int = island.authoredLevels * 3
    fun isCleared(islandId: Int, level: Int) = stars(islandId, level) >= 1

    fun isLevelUnlocked(island: Island, level: Int): Boolean {
        if (level > island.authoredLevels) return false
        if (level <= 1) return true
        return isCleared(island.id, level - 1)
    }

    fun isIslandComplete(island: Island): Boolean =
        island.authoredLevels > 0 && island.levels.all { isCleared(island.id, it.number) }

    /** Islands 1–9 are always open; the last (Champion's Summit) needs all the others. */
    fun isIslandUnlocked(island: Island): Boolean {
        val all = content.islands
        val index = all.indexOfFirst { it.id == island.id }
        if (index != all.size - 1) return true
        return all.dropLast(1).all { isIslandComplete(it) }
    }

    fun islandsDoneBeforeSummit(): Int = content.islands.dropLast(1).count { isIslandComplete(it) }

    /** The lowest open level with no stars yet. */
    fun nextLevel(island: Island): Int? = island.levels.firstOrNull {
        isLevelUnlocked(island, it.number) && stars(island.id, it.number) == 0
    }?.number

    // ------------------------------------------------------------ banking a map level (§7.1)

    fun completeLevel(islandId: Int, level: Int, correct: Int, total: Int, results: List<Boolean>): LevelOutcome {
        val earnedStars = GemRules.stars(correct, total)
        val k = key(islandId, level)
        val best = maxOf(stars[k] ?: 0, earnedStars)
        if (best != stars[k]) {
            stars = stars + (k to best)
            store.putString(STARS_KEY, json.encodeToString(stars))
        }
        daily.noteLevelPlayed(islandId, level, total)
        val reward = GemRules.reward(results, correct, total)
        gems += reward.total
        if (correct > (bestCorrect[k] ?: 0)) {
            bestCorrect = bestCorrect + (k to correct)
            store.putString(BEST_CORRECT_KEY, json.encodeToString(bestCorrect))
        }
        bank(results, correct, total, reward.total)
        if (total > 0 && correct == total) tally = tally.copy(perfectLevels = tally.perfectLevels + 1)
        val fresh = awardEarnedAchievements()
        saveAll()
        resume.finished(islandId, level)
        return LevelOutcome(earnedStars, reward, fresh)
    }

    // ------------------------------------------------------------ banking a Pro round (§7.2)

    fun finishProRound(mode: ProMode, score: Int, results: List<Boolean>, reward: GemReward, endedEarly: Boolean): ProOutcome {
        if (reward.total > 0) gems += reward.total
        if (mode.isOncePerDay) markDailyPlayed()
        bank(results, score, results.size, reward.total)
        val rounds = tally.proRounds.toMutableMap()
        rounds[mode.key] = (rounds[mode.key] ?: 0) + 1
        tally = tally.copy(proRounds = rounds)
        if (mode == ProMode.PerfectRun && !endedEarly && results.isNotEmpty() && results.all { it }) {
            tally = tally.copy(perfectRunWins = tally.perfectRunWins + 1)
        }
        val fresh = awardEarnedAchievements()
        val isBest = score > proBest(mode)
        if (isBest) {
            proBestScores = proBestScores + (mode.key to score)
            store.putString(PRO_BEST_KEY, json.encodeToString(proBestScores))
        }
        saveAll()
        return ProOutcome(reward, fresh, isBest)
    }

    fun proBest(mode: ProMode): Int = proBestScores[mode.key] ?: 0

    fun isDailyPlayedToday(): Boolean = dailyPlayedOn == today()

    private fun markDailyPlayed() {
        dailyPlayedOn = today()
        store.putString(DAILY_PLAYED_KEY, dailyPlayedOn.toString())
    }

    private fun bank(results: List<Boolean>, correct: Int, total: Int, earned: Int) {
        tally = tally.copy(
            questionsAnswered = tally.questionsAnswered + total,
            correctAnswers = tally.correctAnswers + correct,
            gemsEarned = tally.gemsEarned + earned,
            bestStreak = maxOf(tally.bestStreak, GemRules.longestStreak(results)),
        )
    }

    // ------------------------------------------------------------ awards

    fun standing(award: Achievement): Int = when (val m = award.measure) {
        Measure.CorrectAnswers -> tally.correctAnswers
        Measure.QuestionsAnswered -> tally.questionsAnswered
        Measure.GemsEarned -> tally.gemsEarned
        Measure.BestStreak -> tally.bestStreak
        Measure.PerfectLevels -> tally.perfectLevels
        Measure.PerfectRunWins -> tally.perfectRunWins
        is Measure.ProRounds -> tally.proRounds[m.mode.key] ?: 0
        Measure.IslandsComplete -> content.islands.count { isIslandComplete(it) }
        is Measure.IslandCorrect -> bestCorrectInIsland(m.islandId)
        is Measure.IslandLevelsCleared -> levelsClearedInIsland(m.islandId)
    }

    fun bestCorrectInIsland(id: Int): Int {
        val island = content.island(id) ?: return 0
        return island.levels.sumOf { bestCorrect[key(id, it.number)] ?: 0 }
    }

    fun levelsClearedInIsland(id: Int): Int {
        val island = content.island(id) ?: return 0
        return island.levels.count { isCleared(id, it.number) }
    }

    fun hasWon(award: Achievement) = award.id in unlockedAchievements
    val trophyCount: Int get() = content.allAchievements.count { hasWon(it) }

    /**
     * Wins every award whose standing reached its target. Award gems count as
     * earned, so they can win further awards: repeat until nothing changes.
     */
    private fun awardEarnedAchievements(): List<Achievement> {
        val fresh = mutableListOf<Achievement>()
        var found = true
        while (found) {
            found = false
            for (award in content.allAchievements) {
                if (award.id in unlockedAchievements) continue
                if (standing(award) < award.target) continue
                unlockedAchievements = unlockedAchievements + award.id
                if (award.gemReward > 0) {
                    gems += award.gemReward
                    tally = tally.copy(gemsEarned = tally.gemsEarned + award.gemReward)
                }
                award.stickerReward?.let { ownedStickers = ownedStickers + it }
                fresh += award
                found = true
            }
        }
        return fresh
    }

    // ------------------------------------------------------------ gems and stickers

    fun owns(sticker: Sticker) = sticker.id in ownedStickers

    fun needsPro(sticker: Sticker): Boolean = !proActive && sticker.id !in content.freeSampleIds

    fun canBuy(sticker: Sticker) = !owns(sticker) && !needsPro(sticker) && gems >= sticker.cost

    /** Hint money: comes off the balance, never off "gems earned". */
    fun spendOnHint(cost: Int): Boolean {
        if (gems < cost) return false
        gems -= cost
        store.putInt(GEMS_KEY, gems)
        return true
    }

    fun buySticker(sticker: Sticker): Boolean {
        if (owns(sticker)) return true
        if (needsPro(sticker) || gems < sticker.cost) return false
        gems -= sticker.cost
        ownedStickers = ownedStickers + sticker.id
        store.putInt(GEMS_KEY, gems)
        saveStickers()
        return true
    }

    fun placeSticker(stickerId: String, page: Int, x: Double = 0.5, y: Double = 0.5): String {
        val placed = PlacedSticker(stickerID = stickerId, page = page, x = x, y = y)
        placedStickers = placedStickers + placed
        saveStickers()
        return placed.id
    }

    fun updatePlaced(id: String, x: Double, y: Double, scale: Double) {
        placedStickers = placedStickers.map { if (it.id == id) it.copy(x = x, y = y, scale = scale) else it }
        saveStickers()
    }

    fun removePlaced(id: String) {
        placedStickers = placedStickers.filterNot { it.id == id }
        saveStickers()
    }

    fun addNote(page: Int, x: Double = 0.5, y: Double = 0.42): String {
        val note = PlacedNote(page = page, x = x, y = y)
        placedNotes = placedNotes + note
        saveNotes()
        return note.id
    }

    fun moveNote(id: String, x: Double, y: Double) {
        placedNotes = placedNotes.map { if (it.id == id) it.copy(x = x, y = y) else it }
        saveNotes()
    }

    fun setNoteText(id: String, text: String) {
        placedNotes = placedNotes.map { if (it.id == id) it.copy(text = text) else it }
        saveNotes()
    }

    fun removeNote(id: String) {
        placedNotes = placedNotes.filterNot { it.id == id }
        saveNotes()
    }

    // ------------------------------------------------------------ load and save

    private inline fun <reified T> read(key: String): T? = store.getString(key)?.let {
        runCatching { json.decodeFromString<T>(it) }.getOrNull()
    }

    private fun load() {
        stars = read(STARS_KEY) ?: emptyMap()
        gems = store.getInt(GEMS_KEY, 0)
        ownedStickers = read<List<String>>(OWNED_KEY)?.toSet() ?: emptySet()
        placedStickers = read(PLACED_KEY) ?: emptyList()
        placedNotes = read(NOTES_KEY) ?: emptyList()
        proBestScores = read(PRO_BEST_KEY) ?: emptyMap()
        dailyPlayedOn = store.getString(DAILY_PLAYED_KEY)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        bestCorrect = read(BEST_CORRECT_KEY) ?: emptyMap()
        tally = read(TALLY_KEY) ?: LifetimeTally()
        unlockedAchievements = read<List<String>>(AWARDS_KEY)?.toSet() ?: emptySet()
        playerName = store.getString(NAME_KEY).orEmpty()
    }

    private fun saveStickers() {
        store.putString(OWNED_KEY, json.encodeToString(ownedStickers.sorted()))
        store.putString(PLACED_KEY, json.encodeToString(placedStickers))
    }

    private fun saveNotes() = store.putString(NOTES_KEY, json.encodeToString(placedNotes))

    private fun saveAll() {
        store.putInt(GEMS_KEY, gems)
        store.putString(TALLY_KEY, json.encodeToString(tally))
        store.putString(AWARDS_KEY, json.encodeToString(unlockedAchievements.sorted()))
        saveStickers()
    }

    companion object {
        const val NAME_MAX = 14
        private const val STARS_KEY = "quizspark.progress.v1"
        private const val GEMS_KEY = "quizspark.jewels.v1"
        private const val OWNED_KEY = "quizspark.stickers.owned.v1"
        private const val PLACED_KEY = "quizspark.stickers.placed.v1"
        private const val NOTES_KEY = "quizspark.notes.placed.v1"
        private const val PRO_BEST_KEY = "quizspark.pro.best.v1"
        private const val DAILY_PLAYED_KEY = "quizspark.pro.daily.v1"
        private const val BEST_CORRECT_KEY = "quizspark.bestCorrect.v1"
        private const val TALLY_KEY = "quizspark.tally.v1"
        private const val AWARDS_KEY = "quizspark.achievements.v1"
        private const val NAME_KEY = "quizspark.playerName"
        private const val PRO_CACHE_KEY = "quizspark.pro.active"
    }
}

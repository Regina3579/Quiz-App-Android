package com.regina.quizisland.data

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/*
 * Everything the game is made of, read once from the JSON files in assets/data.
 * The files are the iOS app's own content exported verbatim (see the Android
 * port guide), so the question text, the hint clues and the sticker and award
 * ids match the iOS app exactly. Nothing here is retyped by hand.
 */

// ---------------------------------------------------------------- models

data class Question(
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String?,
) {
    fun isCorrect(index: Int) = index == correctIndex
}

data class Level(val number: Int, val questions: List<Question>)

data class Island(
    /** Stable 0-based index used for progress keys (map order). */
    val id: Int,
    val name: String,
    val emoji: String,
    val accentEmoji: String,
    val badgeRes: Int,
    val backgroundRes: Int,
    val blurb: String,
    val start: Color,
    val end: Color,
    val levels: List<Level>,
) {
    /** How many level stops the trail shows. */
    val totalLevels = 10
    val authoredLevels: Int get() = levels.size
    fun level(number: Int): Level? = levels.firstOrNull { it.number == number }
}

data class Sticker(
    /** Saved on the device (owned + placed). Never rename. */
    val id: String,
    val imageRes: Int,
    val cost: Int,
    val emoji: String,
    val description: String,
)

data class StickerCategory(
    val id: String,
    val name: String,
    val emoji: String,
    val cute: List<Sticker>,
    val epic: List<Sticker>,
) {
    val count: Int get() = cute.size + epic.size
}

/** What an award is counted against. */
sealed interface Measure {
    data object CorrectAnswers : Measure
    data object QuestionsAnswered : Measure
    /** Lifetime gems earned; spending never lowers it. */
    data object GemsEarned : Measure
    data object BestStreak : Measure
    data object PerfectLevels : Measure
    data class ProRounds(val mode: ProMode) : Measure
    data object PerfectRunWins : Measure
    data object IslandsComplete : Measure
    /** Sum of the best correct answers of each level of one island (out of 100). */
    data class IslandCorrect(val islandId: Int) : Measure
    data class IslandLevelsCleared(val islandId: Int) : Measure
}

enum class AchievementKind { Adventure, GrandCup, Badge, Ultimate }

data class Achievement(
    /** Saved on the device. Never rename. */
    val id: String,
    val emoji: String,
    val title: String,
    val detail: String,
    val kind: AchievementKind,
    val measure: Measure,
    val target: Int,
    val gemReward: Int,
    val stickerReward: String?,
    val islandId: Int? = null,
) {
    /** True when this is worth opening a treasure chest for. */
    val opensChest: Boolean get() = gemReward > 0 || stickerReward != null
}

// ---------------------------------------------------------------- JSON shapes

@Serializable
private data class QuestionDto(
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String? = null,
)

@Serializable private data class PaletteDto(val start: String, val end: String)

@Serializable private data class LevelDto(val number: Int, val questions: List<QuestionDto>)

@Serializable
private data class IslandDto(
    val id: Int,
    val name: String,
    val emoji: String,
    val accentEmoji: String,
    val badgeImage: String,
    val backgroundImage: String,
    val blurb: String,
    val palette: PaletteDto,
    val levels: List<LevelDto>,
)

@Serializable private data class QuestionsFile(val islands: List<IslandDto>)

@Serializable private data class ProTiers(
    val easy: List<QuestionDto>,
    val medium: List<QuestionDto>,
    val hard: List<QuestionDto>,
)

@Serializable private data class ProQuestionsFile(val tiers: ProTiers)

@Serializable private data class HintsFile(val clues: Map<String, String>)

@Serializable
private data class StickerDto(
    val id: String,
    val image: String,
    val cost: Int,
    val fallbackEmoji: String = "⭐️",
    val description: String = "",
)

@Serializable
private data class CategoryDto(
    val id: String,
    val name: String,
    val emoji: String,
    val cute: List<StickerDto>,
    val epic: List<StickerDto>,
)

@Serializable private data class StickersFile(val categories: List<CategoryDto>)

@Serializable
private data class AwardDto(
    val id: String,
    val emoji: String,
    val title: String,
    val detail: String,
    val measure: String,
    val target: Int,
    val gems: Int = 0,
    val stickerReward: String? = null,
)

@Serializable private data class LadderDto(val islandId: Int, val rungs: List<AwardDto>)

@Serializable
private data class AchievementsFile(
    val adventureLadders: List<LadderDto>,
    val grandCups: List<AwardDto>,
    val badges: List<AwardDto>,
    val ultimate: AwardDto,
)

// ---------------------------------------------------------------- the catalogue

class Content private constructor(
    val islands: List<Island>,
    val proEasy: List<Question>,
    val proMedium: List<Question>,
    val proHard: List<Question>,
    /** Hint 1's written clue, keyed by the exact question text. */
    val clues: Map<String, String>,
    val stickerCategories: List<StickerCategory>,
    val ladders: Map<Int, List<Achievement>>,
    val grandCups: List<Achievement>,
    val badges: List<Achievement>,
    val ultimate: Achievement,
) {
    fun island(id: Int): Island? = islands.firstOrNull { it.id == id }

    val allStickers: List<Sticker> = stickerCategories.flatMap { it.cute + it.epic }
    val stickersById: Map<String, Sticker> = allStickers.associateBy { it.id }

    /** The first cute sticker of each collection can be bought without Pro. */
    val freeSampleIds: Set<String> = stickerCategories.mapNotNull { it.cute.firstOrNull()?.id }.toSet()

    fun ladder(islandId: Int): List<Achievement> = ladders[islandId].orEmpty()

    /** Every award, in the order the iOS app checks and shows them. */
    val allAchievements: List<Achievement> =
        islands.flatMap { ladder(it.id) } + grandCups + badges + listOf(ultimate)

    fun hasClue(prompt: String) = clues.containsKey(prompt)

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun load(context: Context): Content = parse(
            read = { name ->
                context.assets.open("data/$name").bufferedReader(Charsets.UTF_8).use { it.readText() }
            },
            drawable = { iosName -> drawableId(context, iosName) },
        )

        /**
         * Builds the catalogue from the JSON text. [drawable] turns an iOS image
         * name into an Android resource id (tests pass a stub).
         */
        fun parse(read: (String) -> String, drawable: (String) -> Int): Content {
            val questions = json.decodeFromString<QuestionsFile>(read("questions.json"))
            val pro = json.decodeFromString<ProQuestionsFile>(read("pro_questions.json"))
            val hints = json.decodeFromString<HintsFile>(read("hints.json"))
            val stickers = json.decodeFromString<StickersFile>(read("stickers.json"))
            val awards = json.decodeFromString<AchievementsFile>(read("achievements.json"))

            val islands = questions.islands.sortedBy { it.id }.map { dto ->
                Island(
                    id = dto.id,
                    name = dto.name,
                    emoji = dto.emoji,
                    accentEmoji = dto.accentEmoji,
                    badgeRes = drawable(dto.badgeImage),
                    backgroundRes = drawable(dto.backgroundImage),
                    blurb = dto.blurb,
                    start = hexColor(dto.palette.start),
                    end = hexColor(dto.palette.end),
                    levels = dto.levels.sortedBy { it.number }
                        .map { Level(it.number, it.questions.map(::toQuestion)) },
                )
            }

            val categories = stickers.categories.map { c ->
                fun s(d: StickerDto) = Sticker(d.id, drawable(d.image), d.cost, d.fallbackEmoji, d.description)
                StickerCategory(c.id, c.name, c.emoji, c.cute.map(::s), c.epic.map(::s))
            }

            val ladders = awards.adventureLadders.associate { ladder ->
                ladder.islandId to ladder.rungs.map { r ->
                    val measure = if (r.id.endsWith(".cup")) Measure.IslandLevelsCleared(ladder.islandId)
                    else Measure.IslandCorrect(ladder.islandId)
                    r.toAchievement(AchievementKind.Adventure, measure, ladder.islandId)
                }
            }

            return Content(
                islands = islands,
                proEasy = pro.tiers.easy.map(::toQuestion),
                proMedium = pro.tiers.medium.map(::toQuestion),
                proHard = pro.tiers.hard.map(::toQuestion),
                clues = hints.clues,
                stickerCategories = categories,
                ladders = ladders,
                grandCups = awards.grandCups.map { it.toAchievement(AchievementKind.GrandCup, parseMeasure(it.measure)) },
                badges = awards.badges.map { it.toAchievement(AchievementKind.Badge, parseMeasure(it.measure)) },
                ultimate = awards.ultimate.toAchievement(AchievementKind.Ultimate, parseMeasure(awards.ultimate.measure)),
            )
        }

        private fun toQuestion(d: QuestionDto) = Question(d.prompt, d.options, d.correctIndex, d.explanation)

        private fun AwardDto.toAchievement(kind: AchievementKind, measure: Measure, islandId: Int? = null) =
            Achievement(id, emoji, title, detail, kind, measure, target, gems, stickerReward, islandId)

        private fun parseMeasure(raw: String): Measure = when {
            raw == "correctAnswers" -> Measure.CorrectAnswers
            raw == "questionsAnswered" -> Measure.QuestionsAnswered
            raw == "gemsEarned" -> Measure.GemsEarned
            raw == "bestStreak" -> Measure.BestStreak
            raw == "perfectLevels" -> Measure.PerfectLevels
            raw == "perfectRunWins" -> Measure.PerfectRunWins
            raw == "islandsComplete" -> Measure.IslandsComplete
            raw.startsWith("proRounds(") -> {
                val key = raw.removePrefix("proRounds(").removeSuffix(")")
                Measure.ProRounds(ProMode.fromKey(key) ?: error("Unknown mode in achievements.json: $key"))
            }
            else -> error("Unknown measure in achievements.json: $raw")
        }

        /** iOS asset name -> Android resource name, e.g. StickerXE01 -> sticker_xe01. */
        fun androidName(iosName: String): String =
            iosName.replace(Regex("(?<=[a-z0-9])(?=[A-Z])"), "_").lowercase()

        // Names come from the JSON data, so they can only be resolved at run time.
        // res/raw/keep.xml stops the resource shrinker from removing these drawables.
        @SuppressLint("DiscouragedApi")
        private fun drawableId(context: Context, iosName: String): Int {
            val id = context.resources.getIdentifier(androidName(iosName), "drawable", context.packageName)
            check(id != 0) { "Missing drawable for $iosName (${androidName(iosName)})" }
            return id
        }

        fun hexColor(hex: String): Color {
            val v = hex.removePrefix("#").toLong(16)
            return Color(0xFF000000 or v)
        }
    }
}

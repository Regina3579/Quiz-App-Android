package com.regina.quizisland

import com.regina.quizisland.data.Content
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The exported iOS content parses whole and is internally consistent. */
class ContentTest {
    private val content = TestData.content

    @Test fun tenIslandsOfTenLevelsOfTenQuestions() {
        assertEquals(10, content.islands.size)
        assertEquals((0..9).toList(), content.islands.map { it.id })
        content.islands.forEach { island ->
            assertEquals(island.name, (1..10).toList(), island.levels.map { it.number })
            island.levels.forEach { level ->
                assertEquals("${island.name} L${level.number}", 10, level.questions.size)
                level.questions.forEach { q ->
                    assertEquals(q.prompt, 4, q.options.size)
                    assertTrue(q.prompt, q.correctIndex in q.options.indices)
                    assertEquals("duplicate options: ${q.prompt}", 4, q.options.toSet().size)
                }
            }
        }
    }

    @Test fun proQuestionTiersAreWellFormed() {
        listOf(content.proEasy, content.proMedium, content.proHard).forEach { tier ->
            assertTrue(tier.isNotEmpty())
            tier.forEach { assertTrue(it.prompt, it.correctIndex in it.options.indices) }
        }
        // Category Master draws 15 from one island.
        content.islands.forEach { assertTrue(it.levels.sumOf { l -> l.questions.size } >= 15) }
    }

    @Test fun stickersAndTheFreeSamples() {
        assertEquals(10, content.stickerCategories.size)
        assertEquals(content.allStickers.size, content.stickersById.size) // ids are unique
        assertEquals(10, content.freeSampleIds.size)
        content.allStickers.forEach { assertTrue(it.id, it.cost == 50 || it.cost == 100) }
        content.stickerCategories.forEach { c ->
            c.cute.forEach { assertEquals(it.id, 50, it.cost) }
            c.epic.forEach { assertEquals(it.id, 100, it.cost) }
        }
    }

    @Test fun awardsAreUniqueAndTheirPrizesExist() {
        val all = content.allAchievements
        assertEquals("the Trophy Room counts 64 awards", 64, all.size)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        all.mapNotNull { it.stickerReward }.forEach { assertTrue(it, it in content.stickersById) }
        content.islands.forEach { assertEquals(5, content.ladder(it.id).size) }
        assertEquals(4, content.grandCups.size)
    }

    @Test fun cluesPointAtRealQuestions() {
        val prompts = content.islands.flatMap { i -> i.levels.flatMap { l -> l.questions.map { it.prompt } } }.toSet()
        val orphans = content.clues.keys.filter { it !in prompts }
        assertTrue("clues for unknown questions: ${orphans.take(3)}", orphans.isEmpty())
    }

    @Test fun iosAssetNamesBecomeAndroidNames() {
        assertEquals("sticker_xe01", Content.androidName("StickerXE01"))
        assertEquals("bg_jungle", Content.androidName("BgJungle"))
        assertEquals("island_champion", Content.androidName("IslandChampion"))
    }
}

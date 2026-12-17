package com.regina.quizisland.ui

import android.graphics.Bitmap
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.core.content.edit
import com.regina.quizisland.QuizIslandApp
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/**
 * Real captures of the game at phone resolution (1179 × 2556) for the Play
 * Store screenshots; tools/store_screenshots.py adds the captions. Run with:
 *
 *     ./gradlew :app:testDebugUnitTest -Pscreenshots --tests '*StoreScreenshotTest*'
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-port-xxhdpi")
class StoreScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val out = File("build/store-captures").apply { mkdirs() }
    private lateinit var app: QuizIslandApp
    private var route by mutableStateOf<Route>(Route.Map)

    @Before fun setUp() {
        assumeTrue(System.getProperty("screenshots") == "true")
        app = rule.activity.application as QuizIslandApp
        app.progress.setName("Mia")
        app.onboarding.finishTour()
        app.onboarding.finishQuizTip()
        app.getSharedPreferences("quizspark", android.content.Context.MODE_PRIVATE)
            .edit { putBoolean("quizspark.book.tipsSeen", true) }
        // A player a few days in: stars on the first islands, gems in the bank.
        val islands = app.content.islands
        for (n in 1..6) app.progress.completeLevel(islands[0].id, n, 10, 10, List(10) { true })
        for (n in 1..3) app.progress.completeLevel(islands[1].id, n, 9, 10, List(10) { it != 6 })
        for (n in 1..2) app.progress.completeLevel(islands[2].id, n, 8, 10, List(10) { it != 2 && it != 7 })
        // A decorated first page in the sticker book.
        val free = app.content.stickerCategories.mapNotNull { it.cute.firstOrNull() }
        val spots = listOf(0.28 to 0.25, 0.72 to 0.3, 0.3 to 0.62, 0.7 to 0.68, 0.5 to 0.45)
        free.take(spots.size).forEachIndexed { i, s ->
            app.progress.buySticker(s)
            val id = app.progress.placeSticker(s.id, 0, spots[i].first, spots[i].second)
            app.progress.updatePlaced(id, spots[i].first, spots[i].second, 1.25)
        }
        val note = app.progress.addNote(0, 0.5, 0.86)
        app.progress.setNoteText(note, "My animal friends!")
    }

    private fun shoot(name: String, settleMs: Long = 1600) {
        Snapshot.sendApplyNotifications()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(settleMs)
        rule.waitForIdle()
        shadowOf(Looper.getMainLooper()).idle()
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        File(out, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun show(r: Route, name: String, settleMs: Long = 1600) {
        route = r
        shoot(name, settleMs)
    }

    private fun tap(text: String) {
        rule.onAllNodes(hasClickAction() and hasAnyDescendant(hasText(text)), useUnmergedTree = true)
            .onLast().performSemanticsAction(SemanticsActions.OnClick)
    }

    @Test fun storeCaptures() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1f), LocalApp provides app) {
                key(route) {
                    val nav = Navigator(listOf(Route.Map, route))
                    CompositionLocalProvider(LocalNav provides nav) {
                        Box(Modifier.fillMaxSize()) { ScreenForTest(nav.top.route) }
                    }
                }
            }
        }
        shoot("map")
        val galaxy = app.content.islands[1]
        val quiz = Route.Quiz(app.newQuizSession(galaxy, galaxy.level(4)!!))
        show(quiz, "quiz")
        quiz.session.select(quiz.session.currentQuestion.correctIndex)
        shoot("quiz_answered")
        val missed = setOf(2, 6)
        repeat(10) { i ->
            if (i > 0) {
                val q = quiz.session.currentQuestion
                quiz.session.select(if (i in missed) (q.correctIndex + 1) % 4 else q.correctIndex)
            }
            quiz.session.next()
        }
        shoot("result", 4000)
        tap("Learn My 2 Mistakes")
        shoot("mistakes")
        show(Route.StickerBook, "sticker_book", 2500)
        show(Route.TrophyRoom, "trophy_room")
        show(Route.Trail(galaxy.id), "trail")
        app.onboarding.replayTour()
        show(Route.Map, "tour", 2000)
        tap("Next")
        shoot("tour_islands", 1200)
    }
}

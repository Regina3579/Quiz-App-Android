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
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import com.regina.quizisland.QuizIslandApp
import com.regina.quizisland.data.ProMode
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
 * Renders every screen to app/build/screenshots so the layout can be checked
 * without a device. Off by default; run with:
 *
 *     ./gradlew :app:testDebugUnitTest -Pscreenshots --tests '*ScreenshotTest*'
 *
 * (Robolectric draws with the real Android graphics stack, but has no colour
 * emoji font, so emoji show as empty boxes in these pictures only.)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-port-xhdpi")
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val out = File("build/screenshots").apply { mkdirs() }
    private lateinit var app: QuizIslandApp

    @Before fun setUp() {
        assumeTrue(System.getProperty("screenshots") == "true")
        app = rule.activity.application as QuizIslandApp
        app.progress.setName("Mia")
        val jungle = app.content.islands[0]
        // A little history: three levels played, so stars, gems and awards show.
        for (n in 1..3) {
            app.progress.completeLevel(jungle.id, n, 9, 10, List(10) { it != 4 })
        }
    }

    private var route by mutableStateOf<Route>(Route.Map)

    private fun shoot(name: String, settleMs: Long = 1600) {
        // Push any state change into composition before the clock moves, so the
        // picture shows the new screen and not the one before it.
        Snapshot.sendApplyNotifications()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(settleMs)
        rule.waitForIdle()
        shadowOf(Looper.getMainLooper()).idle()
        // Draw the window straight into a bitmap (Robolectric's native Skia does the drawing).
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        File(out, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun show(r: Route, name: String, settleMs: Long = 1600) {
        route = r
        shoot(name, settleMs)
    }

    @Test fun everyScreen() {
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
        shoot("01_map")
        show(Route.Trail(0), "02_trail")
        val jungle = app.content.islands[0]
        val quiz = Route.Quiz(app.newQuizSession(jungle, jungle.level(4)!!))
        show(quiz, "03_quiz")
        quiz.session.revealHint()
        shoot("04_quiz_clue")
        quiz.session.select(quiz.session.currentQuestion.correctIndex)
        shoot("05_quiz_answered")
        repeat(10) {
            if (!quiz.session.hasAnswered) quiz.session.select(quiz.session.currentQuestion.correctIndex)
            quiz.session.next()
        }
        shoot("06_level_result", 3000)
        show(Route.ProHub, "07_pro_hub")
        ProMode.entries.filter { it.isPro }.forEach { show(Route.Briefing(it), "08_brief_${it.key}") }
        val timed = Route.ProRound(app.newProSession(ProMode.TimedChallenge))
        show(timed, "09_pro_timed")
        val perfect = Route.ProRound(app.newProSession(ProMode.PerfectRun))
        show(perfect, "10_pro_perfect")
        perfect.session.select((perfect.session.currentQuestion.correctIndex + 1) % 4)
        shoot("11_pro_perfect_wrong")
        perfect.session.next()
        shoot("12_pro_result", 3000)
        val daily = Route.ProRound(app.newProSession(ProMode.DailyChallenge))
        repeat(5) { daily.session.select(daily.session.currentQuestion.correctIndex); daily.session.next() }
        show(daily, "13_daily_result", 3000)
        show(Route.ProUnlock, "14_pro_unlock")
        show(Route.Plans, "15_plans")
        show(Route.StickerBook, "16_sticker_book", 2500)
        show(Route.TrophyRoom, "17_trophy_room")
        show(Route.NameEntry(editing = true), "18_name")
    }
}

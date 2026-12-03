package com.regina.quizisland.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.regina.quizisland.QuizIslandApp
import com.regina.quizisland.ui.screens.BriefingScreen
import com.regina.quizisland.ui.screens.MapScreen
import com.regina.quizisland.ui.screens.NameEntryScreen
import com.regina.quizisland.ui.screens.PlansScreen
import com.regina.quizisland.ui.screens.ProHubScreen
import com.regina.quizisland.ui.screens.ProRoundScreen
import com.regina.quizisland.ui.screens.ProUnlockScreen
import com.regina.quizisland.ui.screens.QuizScreen
import com.regina.quizisland.ui.screens.StickerBookScreen
import com.regina.quizisland.ui.screens.TrailScreen
import com.regina.quizisland.ui.screens.TrophyRoomScreen
import com.regina.quizisland.ui.theme.Palette

@Composable
fun QuizIslandRoot(app: QuizIslandApp) {
    val nav = remember {
        val start = mutableListOf<Route>(Route.Map)
        // A level that was on screen when Android closed the app reopens: Map → trail → level.
        app.progress.resume.levelToReopen()?.let { r ->
            val island = app.content.island(r.islandId)
            val level = island?.level(r.level)
            if (island != null && level != null && app.progress.isIslandUnlocked(island) &&
                app.progress.isLevelUnlocked(island, r.level)
            ) {
                start += Route.Trail(island.id)
                start += Route.Quiz(app.newQuizSession(island, level))
            }
        }
        if (!app.progress.hasName) start += Route.NameEntry(editing = false)
        Navigator(start)
    }

    // Text never follows the system font size: it sits on painted art (guide §4.2).
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, fontScale = 1f),
        LocalApp provides app,
        LocalNav provides nav,
    ) {
        // Tablets and wide windows: letterbox to a phone shape.
        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            val phoneWidth = if (maxWidth > maxHeight * 0.62f) maxHeight * 0.5f else maxWidth
            Box(Modifier.width(phoneWidth).fillMaxHeight().background(Palette.mapLetterbox)) {
                BackHandler(enabled = nav.stack.size > 1) { nav.pop() }
                val saved = rememberSaveableStateHolder()
                nav.onDiscard = { saved.removeState(it) }
                AnimatedContent(
                    targetState = nav.top,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    contentKey = { it.key },
                    label = "screens",
                ) { entry -> saved.SaveableStateProvider(entry.key) { Screen(entry.route) } }
            }
        }
    }
}

/** For the screenshot tests: one screen, without the start-up stack. */
@Composable
internal fun ScreenForTest(route: Route) = Screen(route)

@Composable
private fun Screen(route: Route) {
    when (route) {
        is Route.NameEntry -> NameEntryScreen(route.editing)
        Route.Map -> MapScreen()
        is Route.Trail -> TrailScreen(route.islandId)
        is Route.Quiz -> QuizScreen(route)
        Route.ProHub -> ProHubScreen()
        is Route.Briefing -> BriefingScreen(route.mode)
        is Route.ProRound -> ProRoundScreen(route)
        Route.ProUnlock -> ProUnlockScreen()
        Route.Plans -> PlansScreen()
        Route.StickerBook -> StickerBookScreen()
        Route.TrophyRoom -> TrophyRoomScreen()
    }
}

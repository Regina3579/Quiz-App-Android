package com.regina.quizisland.ui

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.staticCompositionLocalOf
import com.regina.quizisland.QuizIslandApp
import com.regina.quizisland.data.ProMode
import com.regina.quizisland.game.ProSession
import com.regina.quizisland.game.QuizSession

/** Every full screen in the app (port guide §3). Popups and sheets live inside screens. */
sealed interface Route {
    data class NameEntry(val editing: Boolean) : Route
    data object Map : Route
    data class Trail(val islandId: Int) : Route
    /** A map level; its result is shown in place when the session finishes. */
    class Quiz(val session: QuizSession) : Route
    data object ProHub : Route
    data class Briefing(val mode: ProMode) : Route
    /** A Daily or Pro round; its result is shown in place. */
    class ProRound(val session: ProSession) : Route
    data object ProUnlock : Route
    data object Plans : Route
    data object StickerBook : Route
    data object TrophyRoom : Route
}

/** One screen on the back stack. [key] names its saved UI state (scroll, page, choices). */
class Entry(val key: String, val route: Route)

/** A plain back stack: the top entry is on screen. */
class Navigator(start: List<Route>) {
    private var nextId = 0
    val stack = mutableStateListOf<Entry>().apply { start.forEach { add(entry(it)) } }
    val top: Entry get() = stack.last()

    /** Called with the key of every entry that leaves the stack, so its saved state can go too. */
    var onDiscard: (String) -> Unit = {}

    private fun entry(route: Route) = Entry("screen-${nextId++}", route)

    fun push(route: Route) { stack.add(entry(route)) }

    fun pop() {
        if (stack.size > 1) onDiscard(stack.removeAt(stack.lastIndex).key)
    }

    /** Replaces the top screen (a briefing becomes its round). */
    fun replaceTop(route: Route) {
        onDiscard(stack.last().key)
        stack[stack.lastIndex] = entry(route)
    }
}

val LocalApp = staticCompositionLocalOf<QuizIslandApp> { error("No app") }
val LocalNav = staticCompositionLocalOf<Navigator> { error("No navigator") }

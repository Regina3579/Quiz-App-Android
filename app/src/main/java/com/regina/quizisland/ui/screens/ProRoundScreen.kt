package com.regina.quizisland.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.regina.quizisland.R
import com.regina.quizisland.audio.Haptics
import com.regina.quizisland.audio.Music
import com.regina.quizisland.data.GemRules
import com.regina.quizisland.data.ProOutcome
import com.regina.quizisland.game.ProSession
import com.regina.quizisland.ui.LocalApp
import com.regina.quizisland.ui.LocalNav
import com.regina.quizisland.ui.Route
import com.regina.quizisland.ui.components.Confetti
import com.regina.quizisland.ui.components.GemPanel
import com.regina.quizisland.ui.components.GlossyPill
import com.regina.quizisland.ui.components.ProgressBar
import com.regina.quizisland.ui.components.ResultBanner
import com.regina.quizisland.ui.components.ResultLine
import com.regina.quizisland.ui.components.ResultMarkRow
import com.regina.quizisland.ui.components.ResultMascot
import com.regina.quizisland.ui.components.RewardChest
import com.regina.quizisland.ui.components.RewardRow
import com.regina.quizisland.ui.components.StarBurst
import com.regina.quizisland.ui.components.TimerRing
import com.regina.quizisland.ui.components.Txt
import com.regina.quizisland.ui.components.rememberCountUp
import com.regina.quizisland.ui.theme.Nunito
import com.regina.quizisland.ui.theme.Palette
import com.regina.quizisland.ui.theme.Type
import kotlinx.coroutines.delay

/** A Daily Challenge or Pro round (guide §5.7–5.8). The result replaces the round in place. */
@Composable
fun ProRoundScreen(route: Route.ProRound) {
    val app = LocalApp.current
    val s = route.session
    LaunchedEffect(Unit) { app.music.play(Music.modeTrack(s.mode)) }
    Box(Modifier.fillMaxSize()) {
        ProBackground()
        AnimatedContent(
            targetState = s.isFinished,
            transitionSpec = { (slideInHorizontally { it } + fadeIn()) togetherWith fadeOut() },
            label = "finished",
        ) { finished -> if (finished) ProResult(s) else ProRound(s) }
    }
}

@Composable
private fun ProRound(s: ProSession) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val view = LocalView.current
    val mode = s.mode
    var expanded by remember { mutableStateOf(false) }
    var quitting by remember { mutableStateOf(false) }
    var correctCentre by remember { mutableStateOf(Offset.Zero) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var burstAt by remember { mutableStateOf<Offset?>(null) }
    var burstKey by remember { mutableIntStateOf(0) }

    // The clock: one tick a second while it runs. Leaving the screen ends it.
    LaunchedEffect(Unit) { s.startClock() }
    LaunchedEffect(s.clockRunning, s.currentIndex) {
        while (s.clockRunning) {
            delay(1000)
            if (s.tick()) app.sound.wrong()
        }
    }

    fun askToLeave() {
        Haptics.tap(view)
        s.stopClock()
        quitting = true
    }
    BackHandler(enabled = !quitting) { askToLeave() }

    val topBarHeight = if (mode.endsOnWrongAnswer) 86.dp else 52.dp
    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInWindow() }) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Box(Modifier.fillMaxWidth().height(44.dp).padding(start = 16.dp), contentAlignment = Alignment.CenterStart) {
                CloseCircle { askToLeave() }
            }
            QuizPlayfield(
                topBarHeight = topBarHeight,
                index = s.currentIndex,
                question = s.currentQuestion,
                hasAnswered = s.hasAnswered,
                selected = s.selectedOption,
                eliminated = emptySet(),
                onSelect = { i ->
                    when (s.select(i)) {
                        true -> {
                            app.sound.correct(); Haptics.success(view)
                            burstAt = correctCentre - origin; burstKey++
                        }
                        false -> { app.sound.wrong(); Haptics.error(view) }
                        null -> Unit
                    }
                },
                onCorrectCentre = { correctCentre = it },
                topBar = { ProTopBar(s) },
                strip = {
                    val explanation = s.currentQuestion.explanation
                    if (s.hasAnswered && explanation != null) {
                        ExplanationCard(
                            explanation,
                            accent = if (s.timedOut) Palette.incorrect else mode.end,
                            icon = if (s.timedOut) "⏰" else "💡",
                            title = if (s.timedOut) "Time's up!" else "Did you know?",
                        ) { expanded = true }
                    }
                },
                nextLabel = when {
                    s.endedEarly -> "See How You Did"
                    s.isLastQuestion -> "See My Gems!"
                    else -> "Next"
                },
                onNext = { expanded = false; s.next() },
            )
        }
        burstAt?.let { StarBurst(it, burstKey) }
    }

    if (expanded) s.currentQuestion.explanation?.let { ExplanationSheet(it, mode.end) { expanded = false } }
    if (quitting) {
        BackHandler { quitting = false; s.restartClockForQuestion() }
        LeaveChallengeDialog(
            onKeepPlaying = { quitting = false; s.restartClockForQuestion() },
            onLeave = { quitting = false; nav.pop() },
        )
    }
}

@Composable
private fun ProTopBar(s: ProSession) {
    val mode = s.mode
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Txt(mode.emoji, TextStyle(fontSize = 15.sp))
                Txt(mode.title, Type.bold(15f, Color.White), maxLines = 1)
            }
            if (mode.streakMultiplier > 1) StreakBadge(s.streak, mode.streakMultiplier)
            Txt("${minOf(s.currentIndex + 1, s.totalQuestions)}/${s.totalQuestions}", Type.bold(15f, Color.White))
            mode.secondsPerQuestion?.let { TimerRing(s.timeRemaining, it) }
        }
        val answered = s.currentIndex + if (s.hasAnswered) 1 else 0
        ProgressBar(answered / maxOf(1, s.totalQuestions).toFloat())
        if (mode.endsOnWrongAnswer) {
            Row(
                Modifier.background(Palette.incorrect.copy(alpha = 0.85f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Txt("♥", Type.bold(11f, Color.White))
                Txt("One life — a wrong answer ends the run", Type.bold(12f, Color.White), maxLines = 1)
            }
        }
    }
}

@Composable
private fun StreakBadge(streak: Int, multiplier: Int) {
    Row(
        Modifier.height(28.dp).background(Color.Black.copy(alpha = 0.28f), RoundedCornerShape(50))
            .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(50)).padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Txt("🔥", TextStyle(fontSize = 13.sp))
        AnimatedContent(streak, label = "streak") { Txt("$it", Type.bold(14f, Color.White)) }
        if (multiplier > 1) Txt("×$multiplier", Type.bold(13f, Palette.star))
    }
}

// ------------------------------------------------------------------ result (guide §5.8)

@Composable
private fun ProResult(s: ProSession) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val view = LocalView.current
    val mode = s.mode
    val progress = app.progress
    // Banked once per finished round; Play Again starts a new round and a new result.
    val outcome: ProOutcome = remember(s.results, s.questions) {
        progress.finishProRound(mode, s.score, s.results, s.reward, s.endedEarly)
    }
    var shown by remember { mutableStateOf(false) }
    var celebrate by remember { mutableStateOf(false) }
    var reviewing by remember { mutableStateOf(false) }
    val mistakes = remember(s.results, s.questions) { s.mistakes }
    LaunchedEffect(outcome) {
        shown = true
        delay(500)
        celebrate = true
        if (s.isPerfect) Haptics.success(view)
    }
    BackHandler { nav.pop() }

    val name = progress.playerName
    val (lead, gold) = when {
        s.isPerfect -> if (name.isEmpty()) "Flawless!" to "" else "Flawless, " to "$name!"
        s.endedEarly -> "So Close!" to ""
        s.score >= s.totalQuestions / 2 -> if (name.isEmpty()) "Well Played!" to "" else "Well played, " to "$name!"
        else -> "Good Try!" to ""
    }
    val reward = outcome.reward
    val gemsShown = rememberCountUp(reward.total, 500, outcome)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = maxWidth
        Image(painterResource(R.drawable.pro_result_bg), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Palette.night.copy(alpha = 0.42f), 0.28f to Palette.night.copy(alpha = 0.10f),
            0.62f to Palette.night.copy(alpha = 0.10f), 1f to Palette.night.copy(alpha = 0.45f))))
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = w * 0.045f).padding(top = w * 0.02f + 24.dp, bottom = w * 0.07f)
                .alpha(if (shown) 1f else 0f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(w * 0.028f),
        ) {
            ResultMascot(w, shown, 0.42f)
            ResultBanner(lead, gold, w)
            ResultLine(
                if (s.endedEarly) listOf("You got " to false, "${s.score}" to true, " right before the run ended." to false)
                else listOf("You got " to false, "${s.score}" to true, " out of " to false, "${s.totalQuestions}" to true, "!" to false),
                (w * 0.052f).value,
            )
            if (outcome.isNewBest) NewBestBadge(w)
            ResultMarkRow(s.results, w)
            GemPanel(gemsShown, w) {
                Column(verticalArrangement = Arrangement.spacedBy(w * 0.028f)) {
                    val doubled = if (mode.streakMultiplier > 1) " (double)" else ""
                    RewardRow("✅", "${reward.correctCount} correct × ${GemRules.PER_CORRECT}", reward.perCorrect, w)
                    if (reward.streakThreeBonus > 0) RewardRow("🔥", "3 in a row$doubled", reward.streakThreeBonus, w)
                    if (reward.streakFiveBonus > 0) RewardRow("🔥", "5 in a row$doubled", reward.streakFiveBonus, w)
                    if (reward.isPerfect) RewardRow("🎁",
                        if (mode.isOncePerDay) "Perfect Daily bonus" else "Perfect round bonus", reward.perfectBonus, w)
                    if (reward.completionBonus > 0) RewardRow("🏁", "${mode.title} completed", reward.completionBonus, w)
                }
            }
            if (outcome.newAwards.isNotEmpty()) RewardChest(outcome.newAwards)
            Column(Modifier.padding(top = w * 0.02f), verticalArrangement = Arrangement.spacedBy(w * 0.028f)) {
                if (mistakes.isNotEmpty()) LearnMistakesPill(mistakes.size, w) { reviewing = true }
                if (mode.isOncePerDay) {
                    GlossyPill("Come back tomorrow for a new set", "📅", Palette.pillCalm, w)
                } else {
                    GlossyPill("Play Again", "↻", Palette.pillPink, w, big = true) { s.restart() }
                }
                if (mode.isPro) GlossyPill("Back to Pro", "▦", Palette.pillBlue, w) { nav.pop() }
                else GlossyPill("Back to Map", "🗺️", Palette.pillBlue, w) { nav.pop() }
            }
        }
        if ((s.isPerfect || s.score >= s.totalQuestions - 1) && celebrate) Confetti(key = outcome)
        if (reviewing) {
            MistakeReview(mistakes, mode.end, background = { ProBackground() }) {
                reviewing = false
            }
        }
    }
}

@Composable
private fun NewBestBadge(w: androidx.compose.ui.unit.Dp) {
    Row(
        Modifier.shadow(w * 0.03f, RoundedCornerShape(50), ambientColor = Palette.gold, spotColor = Palette.gold)
            .background(Brush.verticalGradient(listOf(Palette.goldPale, Palette.gold)), RoundedCornerShape(50))
            .border(1.5.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(50))
            .padding(horizontal = w * 0.04f, vertical = w * 0.022f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(w * 0.018f),
    ) {
        val style = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = (w * 0.040f).value.sp,
            color = Palette.plumDeep)
        Txt("🏅", style)
        Txt("New personal best!", style)
    }
}

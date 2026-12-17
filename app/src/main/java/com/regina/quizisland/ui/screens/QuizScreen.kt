package com.regina.quizisland.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.regina.quizisland.audio.Haptics
import com.regina.quizisland.audio.Music
import com.regina.quizisland.data.GemRules
import com.regina.quizisland.data.LevelOutcome
import com.regina.quizisland.ui.LocalApp
import com.regina.quizisland.ui.LocalNav
import com.regina.quizisland.ui.Route
import com.regina.quizisland.ui.components.Celebration
import com.regina.quizisland.ui.components.CelebrationPopup
import com.regina.quizisland.ui.components.Confetti
import com.regina.quizisland.ui.components.FitText
import com.regina.quizisland.ui.components.GemIcon
import com.regina.quizisland.ui.components.GemPanel
import com.regina.quizisland.ui.components.GlossyPill
import com.regina.quizisland.ui.components.IslandBackground
import com.regina.quizisland.ui.components.LevelRewardRows
import com.regina.quizisland.ui.components.ProgressBar
import com.regina.quizisland.ui.components.ResultBanner
import com.regina.quizisland.ui.components.ResultLine
import com.regina.quizisland.ui.components.ResultMarkRow
import com.regina.quizisland.ui.components.ResultMascot
import com.regina.quizisland.ui.components.RewardChest
import com.regina.quizisland.ui.components.Scrim
import com.regina.quizisland.ui.components.StarBurst
import com.regina.quizisland.ui.components.StarRating
import com.regina.quizisland.ui.components.Txt
import com.regina.quizisland.ui.components.pressable
import com.regina.quizisland.ui.components.rememberCountUp
import com.regina.quizisland.ui.theme.Palette
import com.regina.quizisland.ui.theme.Type
import kotlinx.coroutines.delay

private val TOP_BAR = 46.dp

/** A map level (guide §5.4–5.6). The result replaces the round in place. */
@Composable
fun QuizScreen(route: Route.Quiz) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val s = route.session
    LaunchedEffect(Unit) { app.music.play(Music.islandTrack(s.island.id)) }

    // Back = ✕: leave, keeping the saved place (no confirmation on map levels).
    BackHandler(enabled = !s.isFinished) {
        app.progress.resume.leftOnPurpose()
        nav.pop()
    }

    Box(Modifier.fillMaxSize()) {
        IslandBackground(s.island, Scrim.Quiz)
        AnimatedContent(
            targetState = s.isFinished,
            transitionSpec = { (slideInHorizontally { it } + fadeIn()) togetherWith fadeOut() },
            label = "finished",
        ) { finished ->
            if (finished) LevelResult(route) else LevelRound(route)
        }
    }
}

@Composable
private fun LevelRound(route: Route.Quiz) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val view = LocalView.current
    val s = route.session
    val progress = app.progress
    var expanded by remember { mutableStateOf(false) }
    var hintPrompt by remember { mutableStateOf(false) }
    var fiftyPrompt by remember { mutableStateOf(false) }
    var shortfall by remember { mutableIntStateOf(0) }
    var correctCentre by remember { mutableStateOf(Offset.Zero) }
    var burstAt by remember { mutableStateOf<Offset?>(null) }
    var burstKey by remember { mutableIntStateOf(0) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val accent = s.island.end

    fun pay(cost: Int, reveal: () -> Unit) {
        if (!progress.spendOnHint(cost)) {
            Haptics.error(view)
            shortfall = cost
            return
        }
        Haptics.success(view)
        app.sound.pop()
        reveal()
    }

    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInWindow() }) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Box(Modifier.fillMaxWidth().height(44.dp).padding(start = 16.dp), contentAlignment = Alignment.CenterStart) {
                CloseCircle {
                    progress.resume.leftOnPurpose()
                    nav.pop()
                }
            }
            QuizPlayfield(
                topBarHeight = TOP_BAR,
                index = s.currentIndex,
                question = s.currentQuestion,
                hasAnswered = s.hasAnswered,
                selected = s.selectedOption,
                eliminated = s.eliminated,
                onSelect = { i ->
                    when (s.select(i)) {
                        true -> {
                            app.sound.correct(); Haptics.success(view)
                            burstAt = correctCentre - origin; burstKey++
                        }
                        false -> { app.sound.wrong(); Haptics.tap(view) }
                        null -> Unit
                    }
                },
                onCorrectCentre = { correctCentre = it },
                topBar = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Txt(s.island.emoji, TextStyle(fontSize = 17.sp))
                            Txt("  Level ${s.level.number}", Type.bold(16f, Color.White), Modifier.weight(1f))
                            Txt("${s.currentIndex + 1}/${s.totalQuestions}", Type.bold(15f, Color.White))
                        }
                        ProgressBar(s.currentIndex / s.totalQuestions.toFloat())
                    }
                },
                strip = {
                    val explanation = s.currentQuestion.explanation
                    when {
                        s.hasAnswered && explanation != null ->
                            ExplanationCard(explanation, accent) { expanded = true }
                        !s.hasAnswered -> HintRow(
                            clue = s.clue, canBuyHint = s.canBuyHint, canBuyFifty = s.canBuyFiftyFifty,
                            hintsTaken = s.hintsTaken, nextCost = s.nextHintCost,
                            onHint = { hintPrompt = true }, onFifty = { fiftyPrompt = true },
                        )
                    }
                },
                nextLabel = if (s.isLastQuestion) "See My Stars!" else "Next",
                onNext = { expanded = false; s.next() },
            )
        }
        burstAt?.let { StarBurst(it, burstKey) }
    }

    if (hintPrompt) {
        val cost = s.nextHintCost
        HintCardDialog(
            title = if (s.hintsTaken > 0) "Need More Help?" else "Need a Hint?",
            price = "$cost Gems", tail = " to get a clue!",
            detail = when {
                s.hasClue && s.clue == null -> "We will give you a little clue."
                s.hintsTaken > 0 -> "We will remove another wrong answer."
                else -> "We will remove 1 wrong answer for you."
            },
            confirm = "Use $cost Gems",
            onConfirm = { hintPrompt = false; pay(cost) { s.revealHint() } },
            onCancel = { hintPrompt = false },
        )
    }
    if (fiftyPrompt) {
        val cost = GemRules.FIFTY_FIFTY_COST
        HintCardDialog(
            title = "50-50 Magic", price = "$cost Gems", tail = " for magic!",
            detail = "We will remove 2 wrong answers.", confirm = "Use $cost Gems",
            onConfirm = { fiftyPrompt = false; pay(cost) { s.revealFiftyFifty() } },
            onCancel = { fiftyPrompt = false },
        )
    }
    if (expanded) s.currentQuestion.explanation?.let { ExplanationSheet(it, accent) { expanded = false } }
    if (shortfall > 0) NotEnoughGemsAlert(shortfall, progress.gems) { shortfall = 0 }
    // First question ever: a short "How to Play" card.
    if (app.onboarding.quizTipPending && !s.hasAnswered) QuizTipCard(onClose = { app.onboarding.finishQuizTip() })
}

@Composable
private fun HintRow(
    clue: String?, canBuyHint: Boolean, canBuyFifty: Boolean, hintsTaken: Int, nextCost: Int,
    onHint: () -> Unit, onFifty: () -> Unit,
) {
    val cream = Palette.didYouKnow
    when {
        clue != null -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(
                Modifier.weight(1f).fillMaxHeight().background(cream, RoundedCornerShape(16.dp))
                    .border(2.dp, Palette.star.copy(alpha = 0.75f), RoundedCornerShape(16.dp)).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Txt("💡", TextStyle(fontSize = 17.sp))
                FitText(clue, Type.medium(12.5f), Modifier.weight(1f), maxLines = 2, minScale = 0.7f,
                    align = androidx.compose.ui.text.style.TextAlign.Start)
            }
            if (canBuyHint) {
                Column(
                    Modifier.fillMaxHeight().pressable(onClick = onHint).background(cream, RoundedCornerShape(16.dp))
                        .border(2.dp, Palette.star, RoundedCornerShape(16.dp)).padding(horizontal = 11.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                ) {
                    Txt("✨", TextStyle(fontSize = 13.sp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        GemIcon(12.dp)
                        Txt("$nextCost", Type.bold(13f))
                    }
                }
            }
        }
        canBuyHint -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically) {
            val second = hintsTaken > 0
            PowerUp(if (second) "✨" else "💡", if (second) "Need more help? Hint 2" else "Get Hint", nextCost, onHint,
                Modifier.weight(1f, fill = false))
            if (canBuyFifty) PowerUp("🪄", "50-50 Magic", GemRules.FIFTY_FIFTY_COST, onFifty, Modifier.weight(1f, fill = false))
        }
        hintsTaken > 0 -> Row(
            Modifier.fillMaxSize().background(cream, RoundedCornerShape(16.dp))
                .border(2.dp, Palette.star.copy(alpha = 0.7f), RoundedCornerShape(16.dp)).padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Txt("🌟", TextStyle(fontSize = 16.sp))
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Txt("Hint Unlocked!", Type.bold(14f))
                FitText("It is down to two answers now — you can do this!", Type.medium(12f, Palette.inkSoft),
                    minScale = 0.75f, align = androidx.compose.ui.text.style.TextAlign.Start)
            }
        }
    }
}

@Composable
private fun PowerUp(icon: String, title: String, cost: Int, onClick: () -> Unit, modifier: Modifier) {
    Row(
        modifier.height(40.dp).pressable(onClick = onClick)
            .background(Palette.didYouKnow, RoundedCornerShape(50)).border(2.dp, Palette.star, RoundedCornerShape(50))
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Txt(icon, TextStyle(fontSize = 15.sp))
        FitText(title, Type.bold(14f), Modifier.weight(1f, fill = false), minScale = 0.65f)
        GemIcon(14.dp)
        Txt("$cost", Type.bold(14f))
    }
}

// ------------------------------------------------------------------ result (guide §5.6)

@Composable
private fun LevelResult(route: Route.Quiz) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val view = LocalView.current
    val s = route.session
    val progress = app.progress
    // Banked once, when the result first appears (§7.1). Keyed to the play's results.
    val outcome: LevelOutcome = remember(s.results) {
        progress.completeLevel(s.island.id, s.level.number, s.score, s.totalQuestions, s.results)
    }
    val earned = outcome.stars
    var shown by remember { mutableStateOf(false) }
    var starsShown by remember { mutableIntStateOf(0) }
    var celebrate by remember { mutableStateOf(false) }
    var celebration by remember { mutableStateOf<Celebration?>(null) }
    var reviewing by remember { mutableStateOf(false) }
    val mistakes = remember(s.results) { s.mistakes }

    LaunchedEffect(outcome) {
        shown = true
        val cupId = "adv.${s.island.id}.cup"
        val party = outcome.newAwards.firstOrNull { it.id == cupId }?.let { cup ->
            Celebration(true, "Adventure Complete!", s.island.name, "All 10 levels cleared. The ${cup.title} is yours.",
                s.island.badgeRes, s.island.start)
        } ?: if (s.totalQuestions > 0 && s.score == s.totalQuestions) Celebration(false, "Perfect Level!",
            "Level ${s.level.number}", "${s.score} out of ${s.totalQuestions} — not one mistake!", s.island.badgeRes,
            Palette.gold) else null
        delay(350)
        celebration = party
        delay(50)
        starsShown = earned
        delay(200)
        celebrate = true
        if (earned >= 2) Haptics.success(view)
    }

    BackHandler { nav.pop() }
    val name = progress.playerName
    val (lead, gold) = when (earned) {
        3 -> if (name.isEmpty()) "Perfect!" to "" else "Perfect, " to "$name!"
        2 -> if (name.isEmpty()) "Great Job!" to "" else "Great job, " to "$name!"
        1 -> "Level Cleared!" to ""
        else -> if (name.isEmpty()) "Almost There!" to "" else "Almost there, " to "$name!"
    }
    val gemsShown = rememberCountUp(outcome.reward.total, 600, outcome)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = maxWidth
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(colorStops = Scrim.Result.stops)))
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = w * 0.045f).padding(top = w * 0.02f + 24.dp, bottom = w * 0.07f)
                .alpha(if (shown) 1f else 0f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(w * 0.028f),
        ) {
            ResultMascot(w, shown, 0.42f)
            ResultBanner(lead, gold, w)
            Box(Modifier.padding(vertical = w * 0.01f)) { StarRating(starsShown, w) }
            ResultLine(
                if (earned == 0) listOf("Get at least half right to earn a star!" to false)
                else listOf("You got " to false, "${s.score}" to true, " out of " to false, "${s.totalQuestions}" to true, "!" to false),
                (w * 0.052f).value,
            )
            ResultMarkRow(s.results, w)
            if (outcome.reward.total > 0) GemPanel(gemsShown, w) { LevelRewardRows(outcome.reward, w) }
            if (outcome.newAwards.isNotEmpty()) RewardChest(outcome.newAwards)
            Column(Modifier.padding(top = w * 0.02f), verticalArrangement = Arrangement.spacedBy(w * 0.028f)) {
                if (mistakes.isNotEmpty()) LearnMistakesPill(mistakes.size, w) { reviewing = true }
                GlossyPill("Play Again", "↻", Palette.pillPink, w, big = true) { s.restart() }
                GlossyPill("Back to Trail", "🗺️", Palette.pillBlue, w) { nav.pop() }
            }
        }
        if (earned >= 2 && celebrate) Confetti(key = outcome)
        celebration?.let { CelebrationPopup(it) { celebration = null } }
        if (reviewing) {
            MistakeReview(mistakes, s.island.end, background = { IslandBackground(s.island, Scrim.Quiz) }) {
                reviewing = false
            }
        }
    }
}

/** The result-screen button that opens "Learn From Mistakes". */
@Composable
fun LearnMistakesPill(count: Int, width: Dp, onClick: () -> Unit) {
    GlossyPill(if (count == 1) "Learn My 1 Mistake" else "Learn My $count Mistakes", "📖", Palette.pillOrange, width,
        onClick = onClick)
}


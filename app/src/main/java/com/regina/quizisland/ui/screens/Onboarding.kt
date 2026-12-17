package com.regina.quizisland.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.regina.quizisland.audio.Haptics
import com.regina.quizisland.data.GemRules
import com.regina.quizisland.data.GrownUpCheck
import com.regina.quizisland.ui.LocalApp
import com.regina.quizisland.ui.components.BottomSheet
import com.regina.quizisland.ui.components.FracRect
import com.regina.quizisland.ui.components.Txt
import com.regina.quizisland.ui.components.consumeTaps
import com.regina.quizisland.ui.components.pressable
import com.regina.quizisland.ui.components.tapArea
import com.regina.quizisland.ui.theme.Palette
import com.regina.quizisland.ui.theme.Type

// ------------------------------------------------------------------ welcome tour

/** One stop on the welcome tour. [spot] is the part of the map to light up, or null for a centred card. */
data class TourStep(val emoji: String, val title: String, val body: String, val spot: FracRect? = null)

/**
 * A skippable spotlight tour over the map. The screen dims, the part being
 * explained is cut out of the dim with a glowing ring, and a card says what
 * it does. [frame] is where the painted map sits on screen (the spots are
 * fractions of it).
 */
@Composable
fun WelcomeTour(steps: List<TourStep>, frameOrigin: DpOffset, frameW: Dp, frameH: Dp, onDone: () -> Unit) {
    val app = LocalApp.current
    val view = LocalView.current
    var index by rememberSaveable { mutableIntStateOf(0) }
    val step = steps[index]
    val last = index == steps.lastIndex
    val density = LocalDensity.current
    val fade = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fade.animateTo(1f, tween(350)) }
    BackHandler(onBack = onDone)

    BoxWithConstraints(Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }.consumeTaps()) {
        val screen = with(density) { Size(maxWidth.toPx(), maxHeight.toPx()) }
        val target = step.spot?.let { s ->
            with(density) {
                val pad = 8.dp.toPx()
                Rect(
                    Offset((frameOrigin.x + frameW * s.x).toPx(), (frameOrigin.y + frameH * s.y).toPx()),
                    Size((frameW * s.w).toPx(), (frameH * s.h).toPx()),
                ).inflate(pad)
            }
        } ?: Rect(Offset(screen.width / 2, screen.height / 2), Size.Zero)
        val hole by animateRectAsState(target, spring(dampingRatio = 0.85f, stiffness = 260f), label = "hole")
        val pulse by rememberInfiniteTransition(label = "ring").animateFloat(
            0.45f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse")

        // The dim with the spotlight cut out of it.
        Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
            drawRect(Color(0xFF120A2E).copy(alpha = 0.72f))
            if (hole.width > 2f) {
                val r = CornerRadius(18.dp.toPx())
                drawRoundRect(Color.Black, hole.topLeft, hole.size, r, blendMode = BlendMode.Clear)
                drawRoundRect(Color.White.copy(alpha = pulse), hole.topLeft, hole.size, r, style = Stroke(3.dp.toPx()))
            }
        }

        // Card: under a spot near the top, over a spot near the bottom, inside a very tall spot.
        val holeTop = with(density) { target.top.toDp() }
        val holeBottom = with(density) { target.bottom.toDp() }
        val cardModifier = when {
            step.spot == null -> Modifier.align(Alignment.Center)
            target.height > screen.height * 0.4f ->
                Modifier.align(Alignment.BottomCenter).padding(bottom = maxHeight - holeBottom + 18.dp)
            target.center.y < screen.height / 2 -> Modifier.align(Alignment.TopCenter).padding(top = holeBottom + 16.dp)
            else -> Modifier.align(Alignment.BottomCenter).padding(bottom = maxHeight - holeTop + 16.dp)
        }
        val shape = RoundedCornerShape(26.dp)
        Column(
            cardModifier.padding(horizontal = 22.dp).widthIn(max = 360.dp).fillMaxWidth()
                .shadow(18.dp, shape)
                .background(Brush.verticalGradient(listOf(Color(0xFFFFFCF2), Color(0xFFFFEFF5))), shape)
                .border(3.dp, Color.White, shape)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnimatedContent(step, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) }, label = "step") { s ->
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Txt(s.emoji, TextStyle(fontSize = 36.sp))
                    Txt(s.title, Type.display(21f), align = TextAlign.Center)
                    Txt(s.body, Type.medium(14.5f, Palette.inkSoft), align = TextAlign.Center)
                }
            }
            // Progress dots.
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                steps.indices.forEach { i ->
                    Box(Modifier.size(if (i == index) 9.dp else 7.dp)
                        .background(if (i == index) Palette.gemPink else Palette.inkSoft.copy(alpha = 0.3f), CircleShape))
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!last) {
                    Txt("Skip tour", Type.bold(15f, Palette.inkSoft), Modifier.tapArea(onClick = onDone).padding(8.dp))
                } else {
                    Spacer(Modifier.size(1.dp))
                }
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier.pressable {
                        app.sound.pop()
                        Haptics.tap(view)
                        if (last) onDone() else index++
                    }
                        .shadow(5.dp, RoundedCornerShape(50))
                        .background(Palette.nextButton, RoundedCornerShape(50))
                        .padding(horizontal = 22.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Txt(if (last) "Let's Play!" else "Next", Type.bold(17f, Color.White))
                    Txt("➜", Type.bold(17f, Color.White))
                }
            }
        }
    }
}

/** The tour's words. Every number comes from the game's own rules. */
fun tourSteps(
    name: String,
    islands: FracRect, gems: FracRect, daily: FracRect, book: FracRect, trophies: FracRect, settings: FracRect,
): List<TourStep> = listOf(
    TourStep("🏝️", if (name.isEmpty()) "Welcome, explorer!" else "Welcome, $name!",
        "Let's take a quick tour of Quiz Island. You can skip it at any time."),
    TourStep("🗺️", "Pick an island",
        "Tap an island to open its trail. Each level has 10 questions. Get 5 or more right to open the next level.",
        islands),
    TourStep("👆", "Tap your answer",
        "Choose the answer you think is right. A \"Did you know?\" fact follows every answer, and at the end you can practise the ones you missed."),
    TourStep("💡", "Stuck? Get a hint",
        "Get Hint costs ${GemRules.HINT_COSTS.first()} gems and gives a clue or takes away a wrong answer. " +
            "50-50 Magic costs ${GemRules.FIFTY_FIFTY_COST} gems and takes away two."),
    TourStep("💎", "Collect gems",
        "Earn ${GemRules.PER_CORRECT} gems for every right answer, plus bonus gems for answer streaks and perfect rounds.",
        gems),
    TourStep("📅", "Daily Challenge", "Come back every day for new questions and bonus gems.", daily),
    TourStep("📖", "Sticker Book", "Spend your gems on stickers, then place and resize them on your pages.", book),
    TourStep("🏆", "Trophy Room", "Every trophy and badge you win is kept here.", trophies),
    TourStep("⚙️", "Settings", "Turn the music and sounds on or off, and watch this tour again any time.", settings),
)

// ------------------------------------------------------------------ first question tip

private val QUIZ_TIPS = listOf(
    Triple("👆", "Tap an answer", "Pick the one you think is right."),
    Triple("💡", "Get Hint", "${GemRules.HINT_COSTS.first()} gems: a clue, or one wrong answer goes away."),
    Triple("🪄", "50-50 Magic", "${GemRules.FIFTY_FIFTY_COST} gems: two wrong answers go away."),
    Triple("📘", "Did you know?", "Read a fun fact after every answer."),
    Triple("🔁", "Learn My Mistakes", "At the end, see the right answers and try again."),
)

/** Shown once, on the player's first question. */
@Composable
fun QuizTipCard(onClose: () -> Unit) {
    BottomSheet(onClose, Brush.verticalGradient(listOf(Color(1.00f, 0.98f, 0.94f), Color(0.94f, 0.96f, 1.00f)))) { close ->
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 14.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Txt("🎯", TextStyle(fontSize = 26.sp))
                Txt("How to Play", Type.display(22f))
            }
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                QUIZ_TIPS.forEach { (icon, title, detail) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(40.dp).background(Color.White, CircleShape)
                            .border(1.dp, Palette.inkSoft.copy(alpha = 0.18f), CircleShape), contentAlignment = Alignment.Center) {
                            Txt(icon, TextStyle(fontSize = 20.sp))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Txt(title, Type.bold(14f))
                            Txt(detail, Type.medium(12f, Palette.inkSoft))
                        }
                    }
                }
            }
            Box(
                Modifier.padding(horizontal = 20.dp).padding(top = 18.dp, bottom = 22.dp).fillMaxWidth().pressable(onClick = close)
                    .shadow(5.dp, RoundedCornerShape(20.dp)).background(Palette.nextButton, RoundedCornerShape(20.dp))
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) { Txt("Got it!", Type.bold(17f, Color.White)) }
        }
    }
}

// ------------------------------------------------------------------ grown-up check

/**
 * "Ask a grown-up" before leaving the app (rate, share). A typed answer to a
 * times-table sum; a wrong answer swaps in a new sum.
 */
@Composable
fun GrownUpGate(reason: String, onPass: () -> Unit, onClose: () -> Unit) {
    val view = LocalView.current
    var check by remember { mutableStateOf(GrownUpCheck.random()) }
    var typed by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    BackHandler(onBack = onClose)

    fun submit() {
        if (check.isCorrect(typed)) {
            Haptics.success(view)
            onPass()
        } else {
            Haptics.error(view)
            wrong = true
            typed = ""
            check = GrownUpCheck.random()
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).tapArea(onClick = onClose)
        .statusBarsPadding().navigationBarsPadding().imePadding(),
        contentAlignment = Alignment.Center) {
        val shape = RoundedCornerShape(26.dp)
        Column(
            Modifier.padding(horizontal = 28.dp).widthIn(max = 340.dp).fillMaxWidth().consumeTaps()
                .shadow(18.dp, shape)
                .background(Brush.verticalGradient(listOf(Color(0xFFFFFCF2), Color(0xFFF0F4FF))), shape)
                .border(3.dp, Color.White, shape)
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Txt("🔒", TextStyle(fontSize = 38.sp))
            Txt("Ask a Grown-Up", Type.display(21f), align = TextAlign.Center)
            Txt(reason, Type.medium(13.5f, Palette.inkSoft), align = TextAlign.Center)
            Txt("What is ${check.question}?", Type.bold(22f), Modifier.padding(top = 4.dp), align = TextAlign.Center)
            BasicTextField(
                value = typed,
                onValueChange = { v -> typed = v.filter(Char::isDigit).take(3); wrong = false },
                singleLine = true,
                textStyle = Type.bold(24f).copy(textAlign = TextAlign.Center),
                cursorBrush = SolidColor(Palette.ink),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.widthIn(max = 160.dp).fillMaxWidth().focusRequester(focus),
                decorationBox = { inner ->
                    Box(
                        Modifier.background(Color.White, RoundedCornerShape(16.dp))
                            .border(2.dp, if (wrong) Color(0xFFE5484D) else Palette.gemPink.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .padding(vertical = 12.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (typed.isEmpty()) Txt("Answer", Type.bold(20f, Palette.inkSoft.copy(alpha = 0.5f)))
                        inner()
                    }
                },
            )
            if (wrong) Txt("Not quite. Here is a new one.", Type.bold(13f, Color(0xFFE5484D)))
            Box(
                Modifier.padding(top = 4.dp).fillMaxWidth().pressable(enabled = typed.isNotEmpty()) { submit() }
                    .shadow(if (typed.isNotEmpty()) 5.dp else 0.dp, RoundedCornerShape(50))
                    .background(if (typed.isNotEmpty()) Palette.nextButton else SolidColor(Color.Gray.copy(alpha = 0.4f)),
                        RoundedCornerShape(50))
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) { Txt("Continue", Type.bold(17f, Color.White)) }
            Txt("Cancel", Type.bold(14f, Palette.inkSoft), Modifier.tapArea(onClick = onClose).padding(4.dp))
        }
    }
}

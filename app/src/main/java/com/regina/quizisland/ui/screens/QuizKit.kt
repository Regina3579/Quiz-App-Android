package com.regina.quizisland.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.regina.quizisland.R
import com.regina.quizisland.data.Question
import com.regina.quizisland.ui.components.FitText
import com.regina.quizisland.ui.components.FracRect
import com.regina.quizisland.ui.components.LivingSprites
import com.regina.quizisland.ui.components.Motion
import com.regina.quizisland.ui.components.OutlinedAnnotated
import com.regina.quizisland.ui.components.PictureBox
import com.regina.quizisland.ui.components.Sprite
import com.regina.quizisland.ui.components.SpriteKind
import com.regina.quizisland.ui.components.Txt
import com.regina.quizisland.ui.components.bubble
import com.regina.quizisland.ui.components.consumeTaps
import com.regina.quizisland.ui.components.placed
import com.regina.quizisland.ui.components.pressable
import com.regina.quizisland.ui.components.tapArea
import com.regina.quizisland.ui.theme.Nunito
import com.regina.quizisland.ui.theme.Palette
import com.regina.quizisland.ui.theme.Type

// ------------------------------------------------------------------ layout (iOS QuizScreenLayout)

/** Fits question, answers, fact strip and Next on one screen with no scrolling (guide §5.4). */
data class QuizLayout(
    val panelWidth: Dp, val panelHeight: Dp, val optionsWidth: Dp, val optionsSpacing: Dp,
    val explanationHeight: Dp, val nextHeight: Dp, val gap: Dp,
) {
    companion object {
        private const val PILL_ASPECT = 732f / 183f
        private const val PANEL_ASPECT = 733f / 478f

        fun of(width: Dp, height: Dp, topBar: Dp): QuizLayout {
            val maxWidth = maxOf(120.dp, width - 40.dp)
            val next = 50.dp
            val explanation = 56.dp
            val spacing = 8.dp
            val rest = maxOf(160.dp, height - topBar - next - explanation - 48.dp)
            val pill = minOf((rest * 0.62f - spacing * 3) / 4, maxWidth / PILL_ASPECT)
            val options = pill * 4 + spacing * 3
            val panel = minOf(rest - options, maxWidth / PANEL_ASPECT)
            val used = topBar + panel + options + explanation + next
            val gap = ((height - used) / 4).coerceIn(6.dp, 18.dp)
            return QuizLayout(panel * PANEL_ASPECT, panel, pill * PILL_ASPECT, spacing, explanation, next, gap)
        }
    }
}

/** The whole play area: top bar, question, four answers, fact/hint strip, Next. */
@Composable
fun QuizPlayfield(
    topBarHeight: Dp,
    index: Int,
    question: Question,
    hasAnswered: Boolean,
    selected: Int?,
    eliminated: Set<Int>,
    onSelect: (Int) -> Unit,
    onCorrectCentre: (Offset) -> Unit,
    topBar: @Composable () -> Unit,
    strip: @Composable () -> Unit,
    nextLabel: String,
    onNext: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val layout = QuizLayout.of(maxWidth, maxHeight, topBarHeight)
        Column(
            Modifier.fillMaxSize().padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(layout.gap, Alignment.CenterVertically),
        ) {
            Box(Modifier.fillMaxWidth().height(topBarHeight)) { topBar() }
            AnimatedContent(
                targetState = index to question.prompt,
                transitionSpec = {
                    (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it } + fadeOut())
                },
                label = "question",
                modifier = Modifier.size(layout.panelWidth, layout.panelHeight),
            ) { (_, prompt) -> QuestionPanel(prompt, layout.panelWidth) }
            Column(Modifier.width(layout.optionsWidth), verticalArrangement = Arrangement.spacedBy(layout.optionsSpacing)) {
                question.options.forEachIndexed { i, text ->
                    AnswerPill(
                        text = text, index = i, width = layout.optionsWidth,
                        hasAnswered = hasAnswered, selected = selected, correct = question.correctIndex,
                        eliminated = i in eliminated,
                        onCentre = if (i == question.correctIndex) onCorrectCentre else null,
                        onClick = { onSelect(i) },
                    )
                }
            }
            Box(Modifier.fillMaxWidth().height(layout.explanationHeight)) { strip() }
            NextButton(nextLabel, hasAnswered, Modifier.fillMaxWidth().height(layout.nextHeight), onNext)
        }
    }
}

// ------------------------------------------------------------------ pieces

private val PANEL_TEXT = FracRect(0.12f, 0.60f - 0.28f, 0.76f, 0.56f)

@Composable
fun QuestionPanel(prompt: String, width: Dp) {
    PictureBox(R.drawable.quiz_panel, 733f / 478f, width) { w, h ->
        FitText(prompt, Type.bold(minOf(23f, (h * 0.115f).value)), Modifier.placed(PANEL_TEXT, w, h),
            maxLines = 5, minScale = 0.6f)
    }
}

private val PILLS = listOf(R.drawable.quiz_pill_teal, R.drawable.quiz_pill_red, R.drawable.quiz_pill_gold,
    R.drawable.quiz_pill_purple)

private fun saturation(s: Float) = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(s) })

private fun desaturate(c: Color, s: Float): Color {
    val grey = c.luminance().let { Color(it, it, it, c.alpha) }
    return lerp(grey, c, s)
}

@Composable
fun AnswerPill(
    text: String, index: Int, width: Dp, hasAnswered: Boolean, selected: Int?, correct: Int,
    eliminated: Boolean, onCentre: ((Offset) -> Unit)?, onClick: () -> Unit,
) {
    val h = width / (732f / 183f)
    val isCorrect = index == correct
    val isChosen = selected == index
    val dimmed = hasAnswered && !isCorrect && !isChosen
    val struck = eliminated && !hasAnswered
    val sat by animateFloatAsState(if (struck) 0f else if (dimmed) 0.35f else 1f, tween(300), label = "sat")
    val alpha by animateFloatAsState(if (struck) 0.4f else if (dimmed) 0.6f else 1f, tween(300), label = "alpha")
    val marked = hasAnswered && (isCorrect || isChosen)
    val ring = if (isCorrect) Palette.correct else Palette.incorrect
    Box(
        Modifier.size(width, h)
            .then(if (onCentre != null) Modifier.onGloballyPositioned {
                val p = it.positionInWindow()
                onCentre(Offset(p.x + it.size.width / 2f, p.y + it.size.height / 2f))
            } else Modifier)
            .pressable(enabled = !hasAnswered && !eliminated, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.fillMaxSize().alpha(alpha), contentAlignment = Alignment.Center) {
            Image(painterResource(PILLS[index % 4]), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit,
                colorFilter = if (sat < 1f) saturation(sat) else null)
            FitText(text, Type.bold(minOf(20f, (h * 0.30f).value), desaturate(Palette.ink, sat)),
                Modifier.fillMaxSize().padding(start = width * 0.20f, end = width * 0.09f), maxLines = 2, minScale = 0.6f)
            if (struck) {
                Box(Modifier.offset(x = width * 0.055f).size(width * 0.66f, maxOf(2.dp, h * 0.045f))
                    .background(Palette.ink.copy(alpha = 0.55f), RoundedCornerShape(50)))
            }
        }
        if (marked) {
            Box(
                Modifier.align(Alignment.CenterEnd).padding(end = width * 0.035f).size(h * 0.46f)
                    .shadow(3.dp, CircleShape).background(ring, CircleShape).border(2.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Txt(if (isCorrect) "✓" else "✕", TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Black,
                fontSize = (h * 0.30f).value.sp, color = Color.White)) }
            Canvas(Modifier.size(width - 4.dp, h - 4.dp)) {
                val r = size.height / 2
                drawRoundRect(ring.copy(alpha = 0.35f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(r),
                    style = Stroke(10.dp.toPx()))
                drawRoundRect(ring, cornerRadius = androidx.compose.ui.geometry.CornerRadius(r), style = Stroke(4.dp.toPx()))
            }
        }
    }
}

@Composable
fun NextButton(label: String, visible: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val a by animateFloatAsState(if (visible) 1f else 0f, tween(250), label = "next")
    Row(
        modifier.alpha(a).then(if (visible) Modifier.shadow(8.dp, RoundedCornerShape(20.dp)) else Modifier)
            .background(Palette.nextButton, RoundedCornerShape(20.dp))
            .pressable(enabled = visible, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Txt(label, Type.bold(18f, Color.White))
        ArrowCircle(22.dp)
    }
}

@Composable
fun ArrowCircle(size: Dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        drawCircle(color)
        val ink = Palette.nextStart
        val y = s / 2
        drawLine(ink, Offset(s * 0.27f, y), Offset(s * 0.72f, y), s * 0.11f, StrokeCap.Round)
        drawLine(ink, Offset(s * 0.52f, s * 0.30f), Offset(s * 0.73f, y), s * 0.11f, StrokeCap.Round)
        drawLine(ink, Offset(s * 0.52f, s * 0.70f), Offset(s * 0.73f, y), s * 0.11f, StrokeCap.Round)
    }
}

/** The "Did you know?" strip: heading, "Read it ›" and one line of the fact. */
@Composable
fun ExplanationCard(text: String, accent: Color, icon: String = "💡", title: String = "Did you know?", onExpand: () -> Unit) {
    Column(
        Modifier.fillMaxSize().pressable(onClick = onExpand).bubble(Palette.didYouKnow, 16.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Txt(icon, TextStyle(fontSize = 14.sp))
            Txt(title, Type.bold(14f, accent), Modifier.weight(1f), maxLines = 1)
            Txt("Read it ›", Type.bold(11f, accent.copy(alpha = 0.85f)))
        }
        Txt(text, Type.medium(12.5f), maxLines = 1)
    }
}

/** The full fact over the round (dim 45 %). */
@Composable
fun ExplanationSheet(text: String, accent: Color, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).tapArea(onClick = onClose),
        contentAlignment = Alignment.Center) {
        Column(
            Modifier.padding(horizontal = 24.dp).consumeTaps().bubble(Palette.didYouKnow, 24.dp).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Txt("💡", TextStyle(fontSize = 24.sp))
                Txt("Did you know?", Type.bold(20f, accent), Modifier.weight(1f))
                Box(Modifier.size(32.dp).background(Color.Black.copy(alpha = 0.08f), CircleShape).tapArea(onClick = onClose),
                    contentAlignment = Alignment.Center) { Txt("✕", Type.bold(14f)) }
            }
            Txt(text, Type.medium(17f).copy(lineHeight = 24.sp))
        }
    }
}

/** ✕ on a white 25 % circle (top-left of quiz screens). */
@Composable
fun CloseCircle(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.size(34.dp).background(Color.White.copy(alpha = 0.25f), CircleShape).tapArea(onClick = onClick),
        contentAlignment = Alignment.Center) { Txt("✕", Type.bold(16f, Color.White)) }
}

// ------------------------------------------------------------------ hint card (guide §5.5)

private val HINT_TITLE = FracRect(0.3454f, 0.0439f, 0.5132f, 0.1956f)
private val HINT_BODY = FracRect(0.3596f, 0.2903f, 0.5559f, 0.3353f)
private val HINT_LEFT = FracRect(0.1349f, 0.6707f, 0.3509f, 0.2275f)
private val HINT_RIGHT = FracRect(0.4912f, 0.6627f, 0.4200f, 0.2415f)
private val HINT_LEFT_LABEL = FracRect(0.1656f, 0.7345f, 0.2961f, 0.1198f)
private val HINT_RIGHT_LABEL = FracRect(0.6000f, 0.7345f, 0.3120f, 0.1198f)
private val HintGold = Color(0xFFFFD673)
private val HintGoldD = Color(0xFFF5A629)
private val HintPurpleD = Color(0xFF591A85)
private val HintMagenta = Color(0xFFDB29AD)
private val HintNavy = Color(0xFF211F5C)

private fun rounded(size: Float, weight: FontWeight) = TextStyle(fontFamily = Nunito, fontWeight = weight, fontSize = size.sp)

@Composable
fun HintCardDialog(title: String, price: String, tail: String, detail: String, confirm: String,
                   onConfirm: () -> Unit, onCancel: () -> Unit) {
    BackHandler(onBack = onCancel)
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 280f)) }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).tapArea(onClick = onCancel),
        contentAlignment = Alignment.Center) {
        val w = minOf(maxWidth - 16.dp, 560.dp)
        PictureBox(R.drawable.hint_card, 1.8204f, w,
            Modifier.scale(0.86f + 0.14f * appear.value).alpha(appear.value.coerceIn(0f, 1f)).consumeTaps()) { pw, ph ->
            Box(Modifier.placed(HINT_LEFT, pw, ph).pressable(onClick = onCancel))
            Box(Modifier.placed(HINT_RIGHT, pw, ph).pressable(onClick = onConfirm))
            FitText(title, rounded((w * 0.076f).value, FontWeight.Black).copy(
                brush = Brush.verticalGradient(listOf(Color.White, HintGold, HintGoldD))),
                Modifier.placed(HINT_TITLE, pw, ph), outline = HintPurpleD, outlineWidth = maxOf(1.5.dp, w * 0.007f))
            Column(Modifier.placed(HINT_BODY, pw, ph), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(ph * 0.03f, Alignment.CenterVertically)) {
                val line = buildAnnotatedString {
                    withStyle(SpanStyle(color = HintNavy)) { append("Use ") }
                    withStyle(SpanStyle(color = HintMagenta)) { append(price) }
                    withStyle(SpanStyle(color = HintNavy)) { append(tail) }
                }
                androidx.compose.foundation.text.BasicText(line, style = rounded((w * 0.040f).value, FontWeight.Bold)
                    .copy(textAlign = TextAlign.Center), maxLines = 1,
                    autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(
                        ((w * 0.040f).value * 0.5f).sp, (w * 0.040f).value.sp, 0.5.sp))
                FitText(detail, rounded((w * 0.032f).value, FontWeight.SemiBold).copy(color = HintNavy.copy(alpha = 0.78f)),
                    maxLines = 2)
            }
            FitText("Not Now", rounded((w * 0.044f).value, FontWeight.ExtraBold).copy(color = HintNavy),
                Modifier.placed(HINT_LEFT_LABEL, pw, ph), minScale = 0.6f)
            FitText(confirm, rounded((w * 0.044f).value, FontWeight.ExtraBold).copy(color = Color.White),
                Modifier.placed(HINT_RIGHT_LABEL, pw, ph), outline = HintPurpleD.copy(alpha = 0.75f),
                outlineWidth = maxOf(1.dp, w * 0.004f))
        }
    }
}

/** "Not enough Gems yet" (iOS alert). */
@Composable
fun NotEnoughGemsAlert(cost: Int, gems: Int, onClose: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { androidx.compose.material3.TextButton(onClick = onClose) { Txt("OK", Type.bold(16f, Palette.nextStart)) } },
        title = { Txt("Not enough Gems yet", Type.bold(18f)) },
        text = { Txt("This costs $cost Gems, and you have $gems. Keep playing — every right answer earns more!", Type.medium(15f)) },
        containerColor = Color.White,
    )
}

// ------------------------------------------------------------------ leave dialog (guide §5.14)

private val KEEP = FracRect(0.134f, 0.665f, 0.430f, 0.198f)
private val LEAVE = FracRect(0.575f, 0.673f, 0.306f, 0.183f)

@Composable
fun LeaveChallengeDialog(onKeepPlaying: () -> Unit, onLeave: () -> Unit) {
    BackHandler(onBack = onKeepPlaying)
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 280f)) }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.22f)).tapArea(onClick = onKeepPlaying),
        contentAlignment = Alignment.Center) {
        val w = minOf(maxWidth - 20.dp, 620.dp)
        PictureBox(R.drawable.leave_dialog, 1.7262f, w,
            Modifier.scale(0.86f + 0.14f * appear.value).alpha(appear.value.coerceIn(0f, 1f)).consumeTaps()) { pw, ph ->
            Box(Modifier.placed(KEEP, pw, ph).pressable(onClick = onKeepPlaying))
            Box(Modifier.placed(LEAVE, pw, ph).pressable(onClick = onLeave))
        }
    }
}

// ------------------------------------------------------------------ Pro background

private val proSprites: List<Sprite> by lazy {
    buildList {
        for (i in 0 until 26) add(Sprite(SpriteKind.Dot(Color.White), 2f + (i % 3) * 1.5f, 0.85,
            ((i * 61) % 100) / 100.0, ((i * 37) % 100) / 100.0, 0.7 + (i % 4) * 0.35, i.toDouble(), motion = Motion.Twinkle))
        for (i in 0 until 5) add(Sprite(SpriteKind.Sparkle(Color(0xFFFFE699)), 12f + (i % 3) * 4, 0.8,
            0.12 + i * 0.19, 0.18 + (i % 3) * 0.22, 0.8 + i * 0.25, i.toDouble(), 20.0, motion = Motion.Bob))
    }
}

/** Night-sky gradient with twinkling dots and bobbing sparkles (challenge rounds). */
@Composable
fun ProBackground() {
    Box(Modifier.fillMaxSize().drawBehind {
        drawRect(Brush.verticalGradient(0f to Color(0xFF191467), 0.30f to Color(0xFF2E1A79), 0.72f to Color(0xFF2E1A79),
            1f to Color(0xFF02212A)))
    }) { LivingSprites(proSprites) }
}

/** Gold-outlined "N" text used by briefings: "Up to {N} gems!" with N in gold. */
@Composable
fun GoldNumberLine(lead: String, number: String, tail: String, size: Float, modifier: Modifier) {
    val annotated = buildAnnotatedString {
        withStyle(SpanStyle(color = Color.White)) { append(lead) }
        withStyle(SpanStyle(color = Palette.gold)) { append(number) }
        withStyle(SpanStyle(color = Color.White)) { append(tail) }
    }
    OutlinedAnnotated(annotated, lead + number + tail, rounded(size, FontWeight.Black), Palette.plumDeep,
        maxOf(1.5.dp, (size * 0.08f).dp), modifier)
}


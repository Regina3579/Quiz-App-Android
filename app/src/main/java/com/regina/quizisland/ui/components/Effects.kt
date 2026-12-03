package com.regina.quizisland.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.regina.quizisland.ui.theme.Palette
import com.regina.quizisland.ui.theme.Type
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// ------------------------------------------------------------------ confetti

private data class Piece(val emoji: String, val size: Float, val x: Float, val delay: Float,
                         val duration: Float, val spin: Float, val drift: Float)

/**
 * 40 emoji pieces fall from above the top to below the bottom over 2–3.5 s,
 * staggered 0–0.6 s, spinning ±360° and fading out. [key] restarts it.
 */
@Composable
fun Confetti(modifier: Modifier = Modifier, key: Any = Unit) {
    val pieces = remember(key) {
        val set = listOf("🎉", "🌟", "⭐️", "🎊", "✨", "🏆", "💫")
        List(40) {
            Piece(set.random(), Random.nextInt(18, 35).toFloat(), Random.nextFloat(),
                Random.nextFloat() * 0.6f, 2f + Random.nextFloat() * 1.5f,
                (Random.nextFloat() * 2 - 1) * 360f, (Random.nextFloat() * 2 - 1) * 40f)
        }
    }
    val clock = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { clock.animateTo(4.2f, tween(4200, easing = LinearEasing)) }
    val measurer = rememberTextMeasurer(cacheSize = 16)
    Canvas(modifier.fillMaxSize()) {
        val t = clock.value
        if (t >= 4.2f) return@Canvas
        pieces.forEach { p ->
            val local = ((t - p.delay) / p.duration).coerceIn(0f, 1f)
            if (t < p.delay) return@forEach
            val y = -60.dp.toPx() + local * (size.height + 120.dp.toPx())
            val x = p.x * size.width + p.drift.dp.toPx() * local
            val alpha = if (local < 0.7f) 1f else (1f - (local - 0.7f) / 0.3f)
            val layout = measurer.measure(p.emoji, TextStyle(fontSize = p.size.sp))
            rotate(p.spin * local, Offset(x, y)) {
                drawText(layout, topLeft = Offset(x - layout.size.width / 2f, y - layout.size.height / 2f),
                    alpha = alpha.coerceIn(0f, 1f))
            }
        }
    }
}

// ------------------------------------------------------------------ star burst

/** 10 stars (⭐️ 🌟, 30 dp) fly out 130 dp from [center] while fading over 1.8 s. */
@Composable
fun StarBurst(center: Offset, key: Any, modifier: Modifier = Modifier) {
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { progress.animateTo(1f, tween(1800)) }
    val measurer = rememberTextMeasurer(cacheSize = 4)
    Canvas(modifier.fillMaxSize()) {
        val p = progress.value
        if (p >= 1f) return@Canvas
        val dist = 130.dp.toPx() * (1 - (1 - p) * (1 - p))
        for (i in 0 until 10) {
            val a = i / 10.0 * 2 * PI
            val layout = measurer.measure(if (i % 2 == 0) "⭐️" else "🌟", TextStyle(fontSize = 30.sp))
            val x = center.x + (cos(a) * dist).toFloat()
            val y = center.y + (sin(a) * dist).toFloat()
            drawText(layout, topLeft = Offset(x - layout.size.width / 2f, y - layout.size.height / 2f),
                alpha = (1 - p).coerceIn(0f, 1f))
        }
    }
}

// ------------------------------------------------------------------ timer ring

/** 50 dp: white 20 % disc, 5 dp white 30 % ring, coloured arc from the top. */
@Composable
fun TimerRing(remaining: Int, total: Int, modifier: Modifier = Modifier) {
    val fraction = if (total > 0) remaining / total.toFloat() else 0f
    val color = when {
        fraction >= 0.5f -> Color.White
        fraction >= 0.25f -> Palette.sunshine
        else -> Palette.incorrect
    }
    Box(modifier.size(50.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 5.dp.toPx()
            drawCircle(Color.White.copy(alpha = 0.2f))
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(Color.White.copy(alpha = 0.3f), 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            drawArc(color, -90f, 360f * fraction, false, Offset(inset, inset), arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Txt("$remaining", Type.display(18f, Color.White))
    }
}

/** A round badge with a ✓ or ✕ on the result tick / cross gradient. */
@Composable
fun MarkBadge(correct: Boolean, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size)
            .background(Brush.verticalGradient(if (correct) Palette.tick else Palette.cross), CircleShape)
            .border(maxOf(1.dp, size * 0.06f), Color.White.copy(alpha = 0.85f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Txt(if (correct) "✓" else "✕", Type.display((size.value * 0.55f), Color.White))
    }
}

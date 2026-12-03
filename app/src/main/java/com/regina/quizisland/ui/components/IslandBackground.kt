package com.regina.quizisland.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.regina.quizisland.data.Island
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/** Black scrims laid over the island picture, top → bottom (port guide §4.5). */
enum class Scrim(val stops: Array<Pair<Float, Color>>) {
    Trail(arrayOf(0f to black(0.38f), 0.33f to black(0.10f), 0.66f to black(0.12f), 1f to black(0.42f))),
    Quiz(arrayOf(0f to black(0.52f), 0.33f to black(0.30f), 0.66f to black(0.34f), 1f to black(0.58f))),
    Result(arrayOf(0f to black(0.55f), 0.22f to black(0.74f), 0.72f to black(0.76f), 1f to black(0.58f))),
}

private fun black(a: Float) = Color.Black.copy(alpha = a)

/** Island picture + scrim + the drifting "living" decorations. */
@Composable
fun IslandBackground(island: Island, scrim: Scrim, modifier: Modifier = Modifier, sprites: Boolean = true) {
    Box(modifier.fillMaxSize().background(Brush.linearGradient(listOf(island.start, island.end)))) {
        Image(painterResource(island.backgroundRes), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(colorStops = scrim.stops)))
        if (sprites) LivingSprites(Sprite.set(island.id))
    }
}

/** Seconds since the screen appeared, ticking every frame while it is drawn. */
@Composable
fun rememberSeconds(): Float {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { t = (it - start) / 1e9f }
    }
    return t
}

@Composable
fun LivingSprites(sprites: List<Sprite>, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val t = rememberSeconds() + 1000f // start mid-flight, not all at the edge
    Canvas(modifier.fillMaxSize()) {
        sprites.forEach { s -> drawSprite(s, t.toDouble(), measurer) }
    }
}

enum class Motion { DriftX, Fall, Rise, Bob, Twinkle }

sealed interface SpriteKind {
    data class Emoji(val text: String) : SpriteKind
    data class Dot(val color: Color) : SpriteKind
    data class Star(val color: Color) : SpriteKind      // SF "star.fill"
    data class Sparkle(val color: Color) : SpriteKind   // SF "sparkle"
    data class Sparkles(val color: Color) : SpriteKind  // SF "sparkles"
}

data class Sprite(
    val kind: SpriteKind,
    val size: Float,
    val opacity: Double = 0.9,
    val x: Double = 0.5,
    val y: Double = 0.5,
    val speed: Double = 1.0,
    val phase: Double = 0.0,
    val amp: Double = 16.0,
    val spin: Double = 0.0,
    val motion: Motion,
) {
    companion object {
        fun set(id: Int): List<Sprite> = when (id) {
            0 -> jungle; 1 -> galaxy; 2 -> dino; 3 -> ocean; 4 -> explorer
            5 -> blossom; 6 -> science; 7 -> brain; 8 -> ancient; 9 -> champion
            else -> galaxy
        }

        private fun rgb(r: Double, g: Double, b: Double) = Color(r.toFloat(), g.toFloat(), b.toFloat())
        private val firefly = rgb(1.0, 0.95, 0.5)
        private val gold = rgb(1.0, 0.85, 0.30)
        private val white = Color.White

        // SwiftUI system colours
        private val sysRed = rgb(1.0, 0.231, 0.188)
        private val sysOrange = rgb(1.0, 0.584, 0.0)
        private val sysYellow = rgb(1.0, 0.8, 0.0)
        private val sysGreen = rgb(0.204, 0.78, 0.349)
        private val sysBlue = rgb(0.0, 0.478, 1.0)
        private val sysPurple = rgb(0.686, 0.322, 0.871)
        private val sysPink = rgb(1.0, 0.176, 0.333)
        private val sysCyan = rgb(0.196, 0.678, 0.902)

        val jungle: List<Sprite> by lazy {
            buildList {
                add(Sprite(SpriteKind.Emoji("🦜"), 34f, 0.95, 0.0, 0.28, 1.1, amp = 24.0, motion = Motion.DriftX))
                val leaves = listOf("🍃", "🍂", "🍃")
                for (i in 0 until 11) add(Sprite(SpriteKind.Emoji(leaves[i % 3]), 18f + (i % 4) * 7, 0.9,
                    ((i * 37) % 100) / 100.0, i * 0.12, 0.6 + (i % 4) * 0.25, i.toDouble(),
                    30.0 + (i % 3) * 12, 30.0 + (i % 4) * 20, Motion.Fall))
                for (i in 0 until 3) add(Sprite(SpriteKind.Emoji("🍃"), 22f + i * 5, 0.85, i * 0.3, 0.25 + i * 0.25,
                    1.1 + i * 0.4, i * 2.0, 22.0, 50.0, Motion.DriftX))
                for (i in 0 until 6) add(Sprite(SpriteKind.Dot(firefly), 5f + (i % 3) * 2, 0.9, 0.1 + i * 0.15,
                    0.25 + (i % 4) * 0.18, 0.8 + i * 0.2, i * 1.3, motion = Motion.Twinkle))
            }
        }

        val galaxy: List<Sprite> by lazy {
            buildList {
                add(Sprite(SpriteKind.Emoji("🛸"), 36f, 0.95, 0.0, 0.34, 1.4, amp = 20.0, motion = Motion.DriftX))
                val paleGold = rgb(1.0, 0.92, 0.55)
                for (i in 0 until 38) add(Sprite(SpriteKind.Dot(if (i % 3 == 0) paleGold else gold), 2f + (i % 4) * 2,
                    0.95, ((i * 61) % 100) / 100.0, ((i * 37) % 100) / 100.0, 0.7 + (i % 4) * 0.4, i.toDouble(),
                    motion = Motion.Twinkle))
                for (i in 0 until 6) add(Sprite(SpriteKind.Star(gold), 13f + (i % 3) * 5, 0.9, 0.12 + i * 0.15,
                    0.25 + (i % 3) * 0.2, 0.7 + i * 0.2, i.toDouble(), 28.0, motion = Motion.Bob))
                add(Sprite(SpriteKind.Emoji("☄️"), 28f, 0.9, 0.0, 0.18, 3.0, 0.0, 50.0, motion = Motion.DriftX))
                add(Sprite(SpriteKind.Emoji("☄️"), 22f, 0.85, 0.0, 0.55, 2.4, 3.0, 40.0, motion = Motion.DriftX))
            }
        }

        val dino: List<Sprite> by lazy {
            buildList {
                for (i in 0 until 7) add(Sprite(SpriteKind.Emoji(listOf("🍃", "🍂")[i % 2]), 18f + (i % 3) * 6, 0.85,
                    ((i * 37) % 100) / 100.0, i * 0.13, 0.6 + (i % 3) * 0.25, i.toDouble(), 28.0, 40.0, Motion.Fall))
                for (i in 0 until 7) add(Sprite(SpriteKind.Dot(rgb(1.0, 0.72, 0.32)), 4f + (i % 3) * 2, 0.7,
                    ((i * 53) % 100) / 100.0, i * 0.12, 0.6 + (i % 3) * 0.3, i.toDouble(), 14.0, motion = Motion.Rise))
                for (i in 0 until 3) add(Sprite(SpriteKind.Sparkle(white), 13f, 0.7, 0.25 + i * 0.28, 0.2 + i * 0.2,
                    1.0 + i * 0.3, i.toDouble(), motion = Motion.Twinkle))
            }
        }

        val ocean: List<Sprite> by lazy {
            buildList {
                add(Sprite(SpriteKind.Emoji("🐠"), 34f, 0.95, 0.0, 0.42, 1.0, amp = 20.0, motion = Motion.DriftX))
                for (i in 0 until 22) add(Sprite(SpriteKind.Dot(white.copy(alpha = 0.7f)), 5f + (i % 5) * 4, 0.6,
                    ((i * 53) % 100) / 100.0, i * 0.06, 0.6 + (i % 4) * 0.3, i.toDouble(), 18.0, motion = Motion.Rise))
                for (i in 0 until 7) add(Sprite(SpriteKind.Emoji("🫧"), 22f + (i % 3) * 10, 0.85,
                    ((i * 37) % 100) / 100.0, i * 0.14, 0.5 + (i % 3) * 0.3, i.toDouble(), 22.0, motion = Motion.Rise))
                for (i in 0 until 5) add(Sprite(SpriteKind.Sparkle(white), 12f + (i % 3) * 5, 0.7, 0.15 + i * 0.18,
                    0.18 + (i % 3) * 0.2, 0.9 + i * 0.3, i.toDouble(), motion = Motion.Twinkle))
            }
        }

        val explorer: List<Sprite> by lazy {
            buildList {
                add(Sprite(SpriteKind.Emoji("✈️"), 32f, 0.95, 0.0, 0.18, 1.5, amp = 12.0, motion = Motion.DriftX))
                for (i in 0 until 5) add(Sprite(SpriteKind.Sparkle(white), 13f + (i % 3) * 5, 0.8, i * 0.22,
                    0.15 + (i % 3) * 0.18, 0.9 + i * 0.3, i * 2.0, 20.0, motion = Motion.DriftX))
                for (i in 0 until 6) add(Sprite(SpriteKind.Dot(rgb(1.0, 0.98, 0.8)), 4f + (i % 3) * 2, 0.6,
                    ((i * 61) % 100) / 100.0, ((i * 37) % 100) / 100.0, 0.8 + (i % 3) * 0.3, i.toDouble(),
                    motion = Motion.Twinkle))
            }
        }

        val blossom: List<Sprite> by lazy {
            buildList {
                add(Sprite(SpriteKind.Emoji("🦋"), 34f, 0.95, 0.0, 0.32, 1.1, amp = 30.0, motion = Motion.DriftX))
                val petals = listOf("🌸", "🌺", "🌼", "🌷", "🍃")
                for (i in 0 until 9) add(Sprite(SpriteKind.Emoji(petals[i % 5]), 18f + (i % 3) * 7, 0.9,
                    ((i * 37) % 100) / 100.0, i * 0.11, 0.6 + (i % 3) * 0.25, i.toDouble(), 30.0, 50.0, Motion.Fall))
                for (i in 0 until 4) add(Sprite(SpriteKind.Sparkle(white), 12f, 0.75, 0.2 + i * 0.2, 0.2 + i * 0.18,
                    1.0 + i * 0.3, i.toDouble(), motion = Motion.Twinkle))
            }
        }

        val science: List<Sprite> by lazy {
            buildList {
                add(Sprite(SpriteKind.Emoji("🤖"), 32f, 0.9, 0.0, 0.3, 1.0, amp = 22.0, motion = Motion.DriftX))
                for (i in 0 until 8) add(Sprite(SpriteKind.Dot(sysCyan.copy(alpha = 0.65f)), 4f + (i % 3) * 3, 0.6,
                    ((i * 47) % 100) / 100.0, i * 0.11, 0.8 + (i % 3) * 0.3, i.toDouble(), 12.0, motion = Motion.Rise))
                for (i in 0 until 8) {
                    val c = when (i % 3) { 0 -> rgb(0.6, 1.0, 0.9); 1 -> rgb(0.8, 0.7, 1.0); else -> white }
                    add(Sprite(SpriteKind.Dot(c), 3f + (i % 3) * 2, 0.85, ((i * 61) % 100) / 100.0,
                        ((i * 29) % 100) / 100.0, 0.9 + (i % 3) * 0.4, i.toDouble(), motion = Motion.Twinkle))
                }
                for (i in 0 until 3) add(Sprite(SpriteKind.Sparkles(white), 16f, 0.75, 0.25 + i * 0.25,
                    0.3 + (i % 2) * 0.2, 1.0 + i * 0.3, i.toDouble(), 22.0, motion = Motion.Bob))
            }
        }

        val brain: List<Sprite> by lazy {
            buildList {
                add(Sprite(SpriteKind.Emoji("🦉"), 32f, 0.9, 0.0, 0.24, 1.1, amp = 18.0, motion = Motion.DriftX))
                for (i in 0 until 10) {
                    val c = when (i % 3) { 0 -> rgb(1.0, 0.8, 0.95); 1 -> rgb(0.75, 0.8, 1.0); else -> white }
                    add(Sprite(SpriteKind.Dot(c), 3f + (i % 3) * 2, 0.9, ((i * 61) % 100) / 100.0,
                        ((i * 37) % 100) / 100.0, 0.8 + (i % 4) * 0.35, i.toDouble(), motion = Motion.Twinkle))
                }
                for (i in 0 until 4) add(Sprite(SpriteKind.Sparkles(rgb(1.0, 0.95, 0.7)), 15f + (i % 2) * 7, 0.8,
                    0.2 + i * 0.2, 0.25 + (i % 3) * 0.2, 0.8 + i * 0.3, i.toDouble(), 26.0, motion = Motion.Bob))
            }
        }

        val ancient: List<Sprite> by lazy {
            buildList {
                add(Sprite(SpriteKind.Emoji("🦅"), 30f, 0.9, 0.0, 0.2, 1.2, amp = 18.0, motion = Motion.DriftX))
                for (i in 0 until 10) add(Sprite(SpriteKind.Dot(rgb(0.95, 0.85, 0.6)), 3f + (i % 3) * 2, 0.5,
                    i / 10.0, i * 0.1, 0.6 + (i % 3) * 0.25, i.toDouble(), 24.0, motion = Motion.Fall))
                val g = rgb(1.0, 0.85, 0.4)
                for (i in 0 until 6) add(Sprite(if (i % 2 == 0) SpriteKind.Sparkle(g) else SpriteKind.Sparkles(g),
                    13f + (i % 3) * 4, 0.85, ((i * 53) % 100) / 100.0, ((i * 29) % 100) / 100.0,
                    0.9 + (i % 3) * 0.3, i.toDouble(), motion = Motion.Twinkle))
            }
        }

        val champion: List<Sprite> by lazy {
            buildList {
                add(Sprite(SpriteKind.Emoji("🎈"), 34f, 0.95, 0.0, 0.28, 0.9, amp = 22.0, motion = Motion.DriftX))
                val colors = listOf(sysRed, sysOrange, sysYellow, sysGreen, sysBlue, sysPurple, sysPink)
                for (i in 0 until 16) add(Sprite(SpriteKind.Dot(colors[i % 7]), 6f + (i % 3) * 3, 0.9,
                    ((i * 43) % 100) / 100.0, i * 0.07, 0.9 + (i % 4) * 0.25, i.toDouble(), 24.0, 90.0, Motion.Fall))
                for (i in 0 until 7) add(Sprite(SpriteKind.Star(gold), 12f + (i % 3) * 4, 0.9,
                    ((i * 67) % 100) / 100.0, ((i * 29) % 100) / 100.0, 0.8 + (i % 3) * 0.3, i.toDouble(),
                    motion = Motion.Twinkle))
                for (i in 0 until 3) add(Sprite(SpriteKind.Sparkles(white), 16f, 0.8, 0.25 + i * 0.25,
                    0.2 + (i % 2) * 0.2, 1.0 + i * 0.3, i.toDouble(), 22.0, motion = Motion.Bob))
            }
        }
    }
}

private fun frac(v: Double) = v - floor(v)

private fun DrawScope.drawSprite(s: Sprite, t: Double, measurer: androidx.compose.ui.text.TextMeasurer) {
    val w = size.width.toDouble()
    val h = size.height.toDouble()
    val d = density.toDouble()
    val amp = s.amp * d
    var px = s.x * w
    var py = s.y * h
    var o = s.opacity
    when (s.motion) {
        Motion.DriftX -> {
            px = frac(s.x + t * 0.02 * s.speed) * (w * 1.2) - w * 0.1
            py = s.y * h + sin(t * s.speed * 0.6 + s.phase) * amp
        }
        Motion.Fall -> {
            py = frac(s.y + t * 0.02 * s.speed) * (h * 1.2) - h * 0.1
            px = s.x * w + sin(t * 0.5 * s.speed + s.phase) * amp
        }
        Motion.Rise -> {
            py = h * 1.1 - frac(s.y + t * 0.025 * s.speed) * (h * 1.2)
            px = s.x * w + sin(t * 0.7 * s.speed + s.phase) * amp
        }
        Motion.Bob -> {
            px = s.x * w + sin(t * 0.4 * s.speed + s.phase) * amp
            py = s.y * h + cos(t * 0.5 * s.speed + s.phase) * amp
        }
        Motion.Twinkle -> o = s.opacity * (0.35 + 0.65 * (0.5 + 0.5 * sin(t * s.speed * 2 + s.phase)))
    }
    val angle = if (s.spin != 0.0) ((t * s.spin) % 360).toFloat() else 0f
    val alpha = o.toFloat().coerceIn(0f, 1f)
    val px0 = px.toFloat()
    val py0 = py.toFloat()
    val sz = s.size * density
    translate(px0, py0) {
        rotate(angle, pivot = Offset.Zero) {
            when (val k = s.kind) {
                is SpriteKind.Emoji -> {
                    val layout = measurer.measure(k.text, TextStyle(fontSize = s.size.sp))
                    drawText(layout, topLeft = Offset(-layout.size.width / 2f, -layout.size.height / 2f), alpha = alpha)
                }
                is SpriteKind.Dot -> {
                    val r = sz / 2
                    val glow = r + sz * 0.4f
                    drawCircle(Brush.radialGradient(listOf(k.color.copy(alpha = 0.8f * k.color.alpha), Color.Transparent),
                        center = Offset.Zero, radius = glow), glow, Offset.Zero, alpha = alpha * 0.6f)
                    drawCircle(k.color, r, Offset.Zero, alpha = alpha)
                }
                is SpriteKind.Star -> drawPath(starPath(sz * 0.5f), k.color, alpha = alpha)
                is SpriteKind.Sparkle -> drawPath(sparklePath(sz * 0.5f, Offset.Zero), k.color, alpha = alpha)
                is SpriteKind.Sparkles -> {
                    drawPath(sparklePath(sz * 0.36f, Offset(-sz * 0.12f, sz * 0.1f)), k.color, alpha = alpha)
                    drawPath(sparklePath(sz * 0.18f, Offset(sz * 0.3f, -sz * 0.28f)), k.color, alpha = alpha)
                    drawPath(sparklePath(sz * 0.12f, Offset(sz * 0.32f, sz * 0.34f)), k.color, alpha = alpha)
                }
            }
        }
    }
}

/** A five-point star of outer radius [r], centred on the origin. */
fun starPath(r: Float): Path = Path().apply {
    val inner = r * 0.45f
    for (i in 0 until 10) {
        val rad = if (i % 2 == 0) r else inner
        val a = -PI / 2 + i * PI / 5
        val x = (cos(a) * rad).toFloat()
        val y = (sin(a) * rad).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** A four-point "sparkle" with curved sides. */
fun sparklePath(r: Float, c: Offset): Path = Path().apply {
    val k = r * 0.18f
    moveTo(c.x, c.y - r)
    quadraticTo(c.x + k, c.y - k, c.x + r, c.y)
    quadraticTo(c.x + k, c.y + k, c.x, c.y + r)
    quadraticTo(c.x - k, c.y + k, c.x - r, c.y)
    quadraticTo(c.x - k, c.y - k, c.x, c.y - r)
    close()
}

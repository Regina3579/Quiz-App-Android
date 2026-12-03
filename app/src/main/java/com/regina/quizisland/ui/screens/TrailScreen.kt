package com.regina.quizisland.ui.screens

import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.regina.quizisland.audio.Music
import com.regina.quizisland.ui.LocalApp
import com.regina.quizisland.ui.LocalNav
import com.regina.quizisland.ui.Route
import com.regina.quizisland.ui.components.FitText
import com.regina.quizisland.ui.components.IslandBackground
import com.regina.quizisland.ui.components.Scrim
import com.regina.quizisland.ui.components.Txt
import com.regina.quizisland.ui.components.pressable
import com.regina.quizisland.ui.components.tapArea
import com.regina.quizisland.ui.theme.Palette
import com.regina.quizisland.ui.theme.Type

private val ROW = 128.dp

/** Island Trail (guide §5.3): ten level stops in a zig-zag. */
@Composable
fun TrailScreen(islandId: Int) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val progress = app.progress
    val island = app.content.island(islandId) ?: return
    var lockedLevel by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(islandId) { app.music.play(Music.islandTrack(islandId)) }
    val next = progress.nextLevel(island)

    Box(Modifier.fillMaxSize()) {
        IslandBackground(island, Scrim.Trail)
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val width = maxWidth
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding()) {
                Column(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 52.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Txt(island.name, Type.display(28f, Color.White).copy(
                        shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.4f),
                            androidx.compose.ui.geometry.Offset(0f, 4f), 8f)), align = TextAlign.Center)
                    Txt(island.blurb, Type.medium(15f, Color.White.copy(alpha = 0.95f)), align = TextAlign.Center)
                    Row(
                        Modifier.padding(top = 2.dp).background(Color.White, RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        StarIcon(14.dp, Palette.star)
                        Txt("${progress.totalStars(island)} / ${progress.maxStars(island)} stars", Type.bold(14f, Palette.star))
                    }
                }
                val count = island.totalLevels
                Box(Modifier.width(width).height(ROW * count + 40.dp)) {
                    Canvas(Modifier.fillMaxSize()) {
                        val p = Path()
                        for (i in 1..count) {
                            val x = if (i % 2 == 1) size.width * 0.32f else size.width * 0.68f
                            val y = (i - 1) * ROW.toPx() + ROW.toPx() / 2
                            if (i == 1) p.moveTo(x, y) else p.lineTo(x, y)
                        }
                        drawPath(p, Color.White.copy(alpha = 0.7f), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 14.dp.toPx()))))
                    }
                    for (n in 1..count) {
                        val x = if (n % 2 == 1) width * 0.32f else width * 0.68f
                        val y = ROW * (n - 1) + ROW / 2
                        val authored = n <= island.authoredLevels
                        val unlocked = progress.isLevelUnlocked(island, n)
                        Box(Modifier.offset(x - 55.dp, y - 39.dp)) {
                            LevelBadge(
                                number = n, playable = authored && unlocked, stars = progress.stars(island.id, n),
                                tint = island.end, isNext = n == next,
                                onClick = {
                                    if (authored && unlocked) {
                                        val level = island.level(n) ?: return@LevelBadge
                                        nav.push(Route.Quiz(app.newQuizSession(island, level)))
                                    } else lockedLevel = n
                                },
                            )
                        }
                    }
                }
            }
        }
        // Back chevron
        Box(
            Modifier.statusBarsPadding().padding(start = 16.dp, top = 8.dp).size(36.dp)
                .background(Color.White.copy(alpha = 0.25f), CircleShape).tapArea { nav.pop() },
            contentAlignment = Alignment.Center,
        ) { Txt("‹", Type.bold(26f, Color.White)) }
    }

    lockedLevel?.let { n ->
        LockedCard(
            emoji = null, start = island.start, end = island.end, number = n,
            title = "",
            headline = "Finish Level ${n - 1} first!",
            detail = "Level $n opens as soon as you win Level ${n - 1}. You can do it!",
            button = "Okay!",
            onClose = { lockedLevel = null },
        )
    }
}

@Composable
private fun LevelBadge(number: Int, playable: Boolean, stars: Int, tint: Color, isNext: Boolean, onClick: () -> Unit) {
    val pulse = rememberInfiniteTransition(label = "pulse")
    val t by pulse.animateFloat(0f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "t")
    Column(
        Modifier.width(110.dp).then(if (playable) Modifier.pressable(onClick = onClick) else Modifier.tapArea(onClick = onClick)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(78.dp)) {
            Box(
                Modifier.fillMaxSize().shadow(6.dp, CircleShape).background(Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                FitText("$number", Type.display(30f, if (playable) tint else Color.Gray.copy(alpha = 0.55f)), minScale = 0.6f)
            }
            if (isNext) {
                Box(
                    Modifier.fillMaxSize().scale(1f + 0.06f * t)
                        .drawBehind {
                            val glow = (3 + 7 * t).dp.toPx()
                            drawCircle(tint.copy(alpha = 0.35f), radius = size.minDimension / 2 + glow / 2,
                                style = Stroke(glow))
                        }
                        .border(4.dp, tint, CircleShape),
                )
            }
            when {
                playable && isNext -> CornerMark(tint, Modifier.align(Alignment.BottomEnd)) { PlayIcon(12.dp, Color.White) }
                !playable -> CornerMark(Color.White, Modifier.align(Alignment.BottomEnd)) { PadlockIcon(12.dp, Color.Gray) }
            }
        }
        if (playable && stars > 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(3) { i ->
                    if (i < stars) StarIcon(12.dp, Palette.star) else StarOutline(12.dp, Color.White.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@Composable
private fun CornerMark(fill: Color, modifier: Modifier, content: @Composable () -> Unit) {
    Box(
        modifier.offset(3.dp, 3.dp).size(26.dp).shadow(3.dp, CircleShape).background(fill, CircleShape)
            .border(2.dp, Color.White.copy(alpha = 0.9f), CircleShape),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
fun PlayIcon(size: Dp, color: Color) {
    Canvas(Modifier.size(size)) {
        val p = Path().apply {
            moveTo(this@Canvas.size.width * 0.2f, 0f)
            lineTo(this@Canvas.size.width, this@Canvas.size.height / 2)
            lineTo(this@Canvas.size.width * 0.2f, this@Canvas.size.height)
            close()
        }
        drawPath(p, color)
    }
}

@Composable
fun StarOutline(size: Dp, color: Color) {
    Canvas(Modifier.size(size)) {
        translate(this.size.width / 2, this.size.height / 2) {
            drawPath(com.regina.quizisland.ui.components.starPath(this.size.minDimension / 2 * 0.92f), color,
                style = Stroke(this.size.minDimension * 0.09f))
        }
    }
}

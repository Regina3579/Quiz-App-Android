package com.regina.quizisland.ui.screens

import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.regina.quizisland.R
import com.regina.quizisland.audio.Music
import com.regina.quizisland.data.Island
import com.regina.quizisland.data.ProMode
import com.regina.quizisland.ui.LocalApp
import com.regina.quizisland.ui.LocalNav
import com.regina.quizisland.ui.Route
import com.regina.quizisland.ui.components.FitText
import com.regina.quizisland.ui.components.FracRect
import com.regina.quizisland.ui.components.Txt
import com.regina.quizisland.ui.components.consumeTaps
import com.regina.quizisland.ui.components.placed
import com.regina.quizisland.ui.components.pressable
import com.regina.quizisland.ui.components.tapArea
import com.regina.quizisland.ui.theme.Palette
import com.regina.quizisland.ui.theme.Type
import kotlinx.coroutines.launch

private const val FRAME_ASPECT = 851f / 1847f
private val WINDOW = FracRect.corners(0.115f, 0.215f, 0.745f, 0.828f)
private val GEM_NUMBER = FracRect.centred(0.193f, 0.084f, 0.150f, 0.027f)
private val NAME_TEXT = FracRect.centred(0.491f, 0.193f, 0.182f, 0.024f)
private val DAILY = FracRect.corners(0.029f, 0.106f, 0.294f, 0.209f)
private val PRO = FracRect.corners(0.752f, 0.092f, 0.958f, 0.166f)
private val BOOK = FracRect.corners(0.764f, 0.184f, 0.969f, 0.255f)
private const val COLUMN_X = 0.869f
private const val COLUMN_W = 0.175f
private const val TRAIL_PAD = 14f
private const val ROW_FACTOR = 0.397f
private const val ISLAND_FACTOR = 0.291f

/** The Adventure Map (port guide §5.2): one painted frame, shown whole. */
@Composable
fun MapScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val progress = app.progress
    val islands = app.content.islands
    var showSettings by remember { mutableStateOf(false) }
    var lockedIsland by remember { mutableStateOf<Island?>(null) }

    LaunchedEffect(Unit) { app.music.play(Music.MAP_TRACK) }

    BoxWithConstraints(Modifier.fillMaxSize().background(Palette.mapLetterbox), contentAlignment = Alignment.Center) {
        val w = minOf(maxWidth, maxHeight * FRAME_ASPECT)
        val h = w / FRAME_ASPECT
        Box(Modifier.size(w, h)) {
            Image(painterResource(R.drawable.bg_map_frame), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)

            IslandWindow(islands, w, h, onIsland = { island ->
                if (progress.isIslandUnlocked(island)) nav.push(Route.Trail(island.id)) else lockedIsland = island
            })

            // Gem number on a blurred dark capsule.
            Box(Modifier.placed(GEM_NUMBER, w, h), contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxSize().blur(2.dp).background(Palette.mapGemCapsule, RoundedCornerShape(50)))
                AnimatedContent(progress.gems, transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut())
                }, label = "gems") { gems ->
                    FitText("$gems", Type.display(minOf(27f, (h * GEM_NUMBER.h).value * 0.82f), Color.White))
                }
            }

            // Greeting: tap to change the name.
            val nameBox = NAME_TEXT
            Box(
                Modifier.placed(FracRect.centred(0.491f, 0.193f, nameBox.w * 1.35f, nameBox.h * 1.6f), w, h)
                    .tapArea { nav.push(Route.NameEntry(editing = progress.hasName)) },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(w * nameBox.w, h * nameBox.h)) {
                    Box(Modifier.fillMaxSize().blur(1.5.dp).background(Palette.mapNameChip))
                    FitText(
                        if (progress.playerName.isEmpty()) "Hi there!" else "Hi, ${progress.playerName}!",
                        Type.display(minOf(23f, (h * nameBox.h).value * 0.86f), Palette.mapInk),
                        Modifier.fillMaxSize(),
                    )
                }
            }

            // Daily Challenge card.
            val doneToday = progress.isDailyPlayedToday()
            Box(Modifier.placed(DAILY, w, h).tapArea(enabled = !doneToday) {
                nav.push(Route.ProRound(app.newProSession(ProMode.DailyChallenge)))
            }) {
                if (doneToday) {
                    Box(
                        Modifier.fillMaxSize().padding(8.dp).background(Color.Black.copy(alpha = 0.42f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center,
                    ) { CheckCircle(minOf(34.dp, h * 0.038f)) }
                }
            }

            // PRO crown and sticker book (painted; tap areas only).
            Box(Modifier.placed(PRO, w, h).tapArea {
                nav.push(if (progress.proActive) Route.ProHub else Route.ProUnlock)
            })
            Box(Modifier.placed(BOOK, w, h).tapArea { nav.push(Route.StickerBook) })

            // Timed Challenge icon.
            val iconW = w * COLUMN_W
            Image(
                painterResource(R.drawable.timed_challenge_icon), "Timed Challenge",
                Modifier.placed(FracRect.centred(COLUMN_X, 0.329f, COLUMN_W, COLUMN_W * FRAME_ASPECT), w, h)
                    .tapArea { nav.push(if (progress.proActive) Route.Briefing(ProMode.TimedChallenge) else Route.ProUnlock) },
            )

            // Trophy Room icon with its count badge.
            val trophyH = iconW / (583f / 600f)
            Box(
                Modifier.offset(w * COLUMN_X - iconW / 2, h * 0.426f - trophyH / 2).size(iconW, trophyH)
                    .tapArea { nav.push(Route.TrophyRoom) },
            ) {
                Image(painterResource(R.drawable.trophy_room_icon), "Trophy Room", Modifier.fillMaxSize())
                val won = progress.trophyCount
                if (won > 0) {
                    Box(
                        Modifier.align(Alignment.TopEnd).offset(trophyH * 0.02f, trophyH * 0.06f)
                            .shadow(2.dp, RoundedCornerShape(50))
                            .background(Palette.trophyBadge, RoundedCornerShape(50))
                            .border(1.5.dp, Color.White, RoundedCornerShape(50))
                            .padding(horizontal = trophyH * 0.085f, vertical = trophyH * 0.03f),
                    ) { Txt("$won", Type.bold((trophyH * 0.135f).value, Color.White)) }
                }
            }

            // Settings button.
            val side = minOf(46.dp, w * 0.105f)
            Box(
                Modifier.offset(w * 0.085f - side / 2, h * 0.930f - side / 2).size(side)
                    .shadow(4.dp, CircleShape)
                    .background(Palette.mapSettingsFill, CircleShape)
                    .border(2.dp, Palette.mapSettingsRing, CircleShape)
                    .tapArea { showSettings = true }
                    .semantics { contentDescription = "Settings" },
                contentAlignment = Alignment.Center,
            ) { SlidersIcon(side * 0.44f, Palette.mapInk) }
        }

        // First visit (and "Replay the Tour" in Settings): the welcome tour.
        if (app.onboarding.tourShowing && !showSettings) {
            WelcomeTour(
                steps = tourSteps(
                    name = progress.playerName,
                    islands = WINDOW,
                    gems = FracRect.centred(0.165f, 0.084f, 0.25f, 0.05f),
                    daily = DAILY,
                    book = BOOK,
                    trophies = FracRect.centred(COLUMN_X, 0.426f, COLUMN_W, COLUMN_W * FRAME_ASPECT / (583f / 600f)),
                    settings = FracRect.centred(0.085f, 0.930f, 0.13f, 0.13f * FRAME_ASPECT),
                ),
                frameOrigin = DpOffset((maxWidth - w) / 2, (maxHeight - h) / 2),
                frameW = w, frameH = h,
                onDone = { app.onboarding.finishTour() },
            )
        }
    }

    lockedIsland?.let { island ->
        LockedCard(
            emoji = island.emoji, start = island.start, end = island.end,
            title = island.name,
            headline = "Finish all ${islands.size - 1} adventures first!",
            detail = "${progress.islandsDoneBeforeSummit()} of ${islands.size - 1} done — play every level of each one, then the Summit opens.",
            button = "Keep playing!",
            onClose = { lockedIsland = null },
        )
    }
    if (showSettings) SettingsSheet(
        onClose = { showSettings = false },
        onReplayTour = { showSettings = false; app.onboarding.replayTour() },
    )
}

/** The scrolling trail of islands inside the parchment window. */
@Composable
private fun IslandWindow(islands: List<Island>, w: Dp, h: Dp, onIsland: (Island) -> Unit) {
    val app = LocalApp.current
    val progress = app.progress
    val density = LocalDensity.current
    val ww = w * WINDOW.w
    val wh = h * WINDOW.h
    val row = ww * ROW_FACTOR
    val diameter = ww * ISLAND_FACTOR
    val contentH = row * islands.size + 30.dp + (TRAIL_PAD * 2).dp
    val limitPx = with(density) { (contentH - wh).coerceAtLeast(0.dp).toPx() }
    val scroll = remember { Animatable(0f) }
    LaunchedEffect(limitPx) { scroll.updateBounds(-limitPx, 0f) }
    val scope = rememberCoroutineScope()
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }

    Box(
        Modifier.placed(WINDOW, w, h)
            .graphicsLayer { clip = true; compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    Brush.verticalGradient(0f to Color.Transparent, 0.025f to Color.Black, 0.975f to Color.Black,
                        1f to Color.Transparent),
                    blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                )
            }
            // Drag to scroll with a flick; a move of 8 dp or more is a drag, not a tap.
            .pointerInput(limitPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val tracker = VelocityTracker()
                    tracker.addPosition(down.uptimeMillis, down.position)
                    var moved = 0f
                    var dragging = false
                    scope.launch { scroll.stop() }
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val dy = change.positionChange().y
                        moved += kotlin.math.abs(dy)
                        tracker.addPosition(change.uptimeMillis, change.position)
                        if (!dragging && moved >= 8.dp.toPx()) dragging = true
                        if (dragging) {
                            change.consume()
                            scope.launch { scroll.snapTo(scroll.value + dy) }
                        }
                    }
                    if (dragging) {
                        val v = tracker.calculateVelocity().y
                        scope.launch { scroll.animateDecay(v, exponentialDecay()) }
                    }
                }
            },
    ) {
        Box(Modifier.requiredWidth(ww).offset { androidx.compose.ui.unit.IntOffset(0, scroll.value.toInt()) }
            .padding(top = TRAIL_PAD.dp)) {
            val pathColor = Palette.mapInk.copy(alpha = 0.45f)
            Canvas(Modifier.size(ww, row * islands.size + 30.dp)) {
                val p = Path()
                islands.indices.forEach { i ->
                    val x = if (i % 2 == 0) size.width * 0.30f else size.width * 0.70f
                    val y = i * row.toPx() + row.toPx() / 2
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                drawPath(p, pathColor, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 15.dp.toPx()))))
            }
            islands.forEachIndexed { i, island ->
                val unlocked = progress.isIslandUnlocked(island)
                val cx = if (i % 2 == 0) ww * 0.30f else ww * 0.70f
                val cy = row * i + row / 2
                val anim = remember { Animatable(0f) }
                LaunchedEffect(appeared) {
                    if (appeared) {
                        kotlinx.coroutines.delay(i * 50L)
                        anim.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 170f))
                    }
                }
                Box(
                    Modifier.offset(cx - diameter * 0.81f, cy - diameter / 2)
                        .graphicsLayer {
                            alpha = anim.value.coerceIn(0f, 1f)
                            val s = 0.75f + 0.25f * anim.value
                            scaleX = s; scaleY = s
                        }
                        .tapArea { onIsland(island) },
                ) {
                    IslandBadge(island, i + 1, unlocked, unlocked && progress.isIslandComplete(island),
                        if (unlocked) progress.totalStars(island) else 0, progress.maxStars(island), diameter)
                }
            }
        }
    }
}

private val greyscale = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

@Composable
private fun IslandBadge(island: Island, number: Int, unlocked: Boolean, complete: Boolean,
                        earned: Int, maxStars: Int, d: Dp) {
    Column(Modifier.requiredWidth(d * 1.62f), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(d * 0.06f)) {
        Box(Modifier.size(d), contentAlignment = Alignment.Center) {
            Image(
                painterResource(island.badgeRes), island.name,
                Modifier.size(d).shadow(7.dp, CircleShape).clip(CircleShape)
                    .border(d * 0.055f, Color.White, CircleShape)
                    .alpha(if (unlocked) 1f else 0.55f),
                contentScale = ContentScale.Crop,
                colorFilter = if (unlocked) null else greyscale,
            )
            if (!unlocked) PadlockIcon(d * 0.34f, Color.White)
            Box(
                Modifier.offset(-d * 0.40f, -d * 0.36f).size(d * 0.30f).background(Color.White, CircleShape)
                    .border(1.dp, island.end.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Txt("$number", Type.bold((d * 0.17f).value, island.end)) }
            if (unlocked) {
                Row(
                    Modifier.offset(d * 0.31f, d * 0.35f).shadow(2.dp, RoundedCornerShape(50))
                        .background(Color.White, RoundedCornerShape(50))
                        .border(1.dp, Palette.mapSettingsRing, RoundedCornerShape(50))
                        .padding(horizontal = d * 0.10f, vertical = d * 0.04f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d * 0.04f),
                ) {
                    StarIcon(d * 0.135f, Palette.star)
                    Txt("$earned/$maxStars", Type.bold((d * 0.145f).value, Palette.ink), maxLines = 1)
                }
            }
            if (complete) Txt("👑", TextStyle(fontSize = (d * 0.26f).value.sp), Modifier.offset(y = -d * 0.54f))
        }
        Box(
            Modifier.shadow(3.dp, RoundedCornerShape(7.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFFFCF0CC), Color(0xFFF0D9A6))), RoundedCornerShape(7.dp))
                .border(1.5.dp, Palette.mapSettingsRing, RoundedCornerShape(7.dp))
                .padding(horizontal = d * 0.10f, vertical = d * 0.04f),
        ) {
            FitText(island.name, Type.bold((d * 0.19f).value, Palette.mapLabel), minScale = 0.6f)
        }
    }
}

/** The cream "locked" card used for the Summit and for locked levels. */
@Composable
fun LockedCard(
    emoji: String?, start: Color, end: Color, title: String, headline: String, detail: String,
    button: String, number: Int? = null, onClose: () -> Unit,
) {
    androidx.activity.compose.BackHandler(onBack = onClose)
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)).tapArea(onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(horizontal = 28.dp).widthIn(max = 320.dp).consumeTaps()
                .shadow(18.dp, RoundedCornerShape(26.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFFFFFCF2), Color(0xFFFFF0F5))), RoundedCornerShape(26.dp))
                .border(3.dp, Color.White, RoundedCornerShape(26.dp))
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.padding(top = 6.dp, bottom = 2.dp).size(74.dp)) {
                Box(
                    Modifier.fillMaxSize().background(Brush.linearGradient(listOf(start, end)), CircleShape)
                        .border(3.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (number != null) Txt("$number", Type.display(32f, Color.White))
                    else Txt(emoji.orEmpty(), TextStyle(fontSize = 34.sp))
                }
                Box(
                    Modifier.align(Alignment.Center).offset(26.dp, 24.dp).size(30.dp)
                        .background(Brush.verticalGradient(Palette.crownGold), CircleShape)
                        .border(2.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { PadlockIcon(15.dp, Color.White) }
            }
            // The Summit card names the island; the level card leads with its headline.
            if (title.isNotEmpty()) FitText(title, Type.display(20f), minScale = 0.6f)
            Txt(headline, if (title.isNotEmpty()) Type.bold(16f) else Type.display(21f),
                align = androidx.compose.ui.text.style.TextAlign.Center)
            Txt(detail, Type.medium(if (title.isNotEmpty()) 13f else 14f, Palette.inkSoft), Modifier.padding(horizontal = 4.dp),
                align = androidx.compose.ui.text.style.TextAlign.Center)
            Box(
                Modifier.padding(top = 6.dp).fillMaxWidth().shadow(6.dp, RoundedCornerShape(20.dp))
                    .background(Palette.nextButton, RoundedCornerShape(20.dp))
                    .pressable(onClick = onClose).padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) { Txt(button, Type.bold(17f, Color.White)) }
        }
    }
}

// ------------------------------------------------------------------ small drawn icons (SF Symbols stand-ins)

@Composable
fun StarIcon(size: Dp, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        translate(this.size.width / 2, this.size.height / 2) {
            drawPath(com.regina.quizisland.ui.components.starPath(this.size.minDimension / 2), color)
        }
    }
}


@Composable
fun PadlockIcon(size: Dp, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension
        val bodyTop = s * 0.44f
        drawRoundRect(color, Offset(s * 0.14f, bodyTop), androidx.compose.ui.geometry.Size(s * 0.72f, s * 0.52f),
            androidx.compose.ui.geometry.CornerRadius(s * 0.1f))
        drawArc(color, 180f, 180f, false, Offset(s * 0.27f, s * 0.08f), androidx.compose.ui.geometry.Size(s * 0.46f, s * 0.6f),
            style = Stroke(s * 0.12f))
        drawLine(color, Offset(s * 0.27f, s * 0.38f), Offset(s * 0.27f, bodyTop), s * 0.12f)
        drawLine(color, Offset(s * 0.73f, s * 0.38f), Offset(s * 0.73f, bodyTop), s * 0.12f)
    }
}

@Composable
fun CheckCircle(size: Dp, modifier: Modifier = Modifier, color: Color = Color.White) {
    Box(modifier.size(size).shadow(3.dp, CircleShape).background(color, CircleShape), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size * 0.5f)) {
            val p = Path().apply {
                moveTo(this@Canvas.size.width * 0.05f, this@Canvas.size.height * 0.52f)
                lineTo(this@Canvas.size.width * 0.38f, this@Canvas.size.height * 0.85f)
                lineTo(this@Canvas.size.width * 0.95f, this@Canvas.size.height * 0.15f)
            }
            drawPath(p, Color(0xFF2B2B2B), style = Stroke(this.size.minDimension * 0.18f, cap = StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
    }
}

@Composable
fun SlidersIcon(size: Dp, color: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val stroke = s * 0.13f
        listOf(0.18f to 0.66f, 0.5f to 0.3f, 0.82f to 0.58f).forEach { (y, knob) ->
            drawLine(color, Offset(0f, s * y), Offset(s, s * y), stroke, cap = StrokeCap.Round)
            drawCircle(color, s * 0.13f, Offset(s * knob, s * y))
        }
    }
}

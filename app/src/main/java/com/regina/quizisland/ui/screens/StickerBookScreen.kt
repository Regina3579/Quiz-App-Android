package com.regina.quizisland.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseIn
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.regina.quizisland.audio.Haptics
import com.regina.quizisland.audio.Music
import com.regina.quizisland.data.PlacedNote
import com.regina.quizisland.data.PlacedSticker
import com.regina.quizisland.data.Sticker
import com.regina.quizisland.data.StickerCategory
import com.regina.quizisland.ui.LocalApp
import com.regina.quizisland.ui.LocalNav
import com.regina.quizisland.ui.Route
import com.regina.quizisland.ui.components.BottomSheet
import com.regina.quizisland.ui.components.FitText
import com.regina.quizisland.ui.components.GemIcon
import com.regina.quizisland.ui.components.StickerGlyph
import com.regina.quizisland.ui.components.Txt
import com.regina.quizisland.ui.components.consumeTaps
import com.regina.quizisland.ui.components.pressable
import com.regina.quizisland.ui.components.tapArea
import com.regina.quizisland.ui.theme.Palette
import com.regina.quizisland.ui.theme.Type
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt

/*
 * The sticker book (guide §5.16–5.17), a port of StickerBook.swift: one page
 * at a time inside a pink cover, a two-stage page turn, stickers that drag,
 * pinch and long-press away, text boxes, the shop, the tips card and the gate
 * that keeps pages 6–25 for Pro.
 */

private const val TIPS_SEEN = "quizspark.book.tipsSeen"
private const val LEAF_EDGE = 88f
private const val NOTE_LIMIT = 120
private const val STICKER_DP = 74

private val pinkButton = Brush.verticalGradient(listOf(Color(1.00f, 0.46f, 0.72f), Color(1.00f, 0.30f, 0.58f)))
private val goldFace = listOf(Color(1.00f, 0.85f, 0.30f), Color(0.97f, 0.62f, 0.09f))
private val noteAccent = Color(0.545f, 0.361f, 0.965f)
private val proOrange = Color(0.93f, 0.55f, 0.16f)
private val pageTints = listOf(
    Color(1.00f, 0.98f, 0.92f), Color(0.94f, 0.99f, 0.95f), Color(0.95f, 0.96f, 1.00f),
    Color(1.00f, 0.95f, 0.97f), Color(0.98f, 0.97f, 1.00f),
)

private enum class Side { Left, Right }

private fun halfShape(side: Side) = GenericShape { size, _ ->
    val half = size.width / 2
    val left = if (side == Side.Left) 0f else half
    moveTo(left, 0f); lineTo(left + half, 0f); lineTo(left + half, size.height); lineTo(left, size.height); close()
}

private class Flip(val forward: Boolean, val from: Int, val to: Int) {
    var landing by mutableStateOf(false)
}

@Composable
fun StickerBookScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val view = LocalView.current
    val progress = app.progress
    val scope = rememberCoroutineScope()
    val prefs = remember { app.getSharedPreferences("quizspark", android.content.Context.MODE_PRIVATE) }

    var currentPage by rememberSaveable { mutableIntStateOf(0) }
    var showShop by rememberSaveable { mutableStateOf(false) }
    var showGate by remember { mutableStateOf(false) }
    var showTips by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<String?>(null) }
    var flip by remember { mutableStateOf<Flip?>(null) }
    val angle = remember { Animatable(0f) }
    // Read on every recomposition, so buying Pro from inside the book unlocks it at once.
    fun locked(page: Int) = !progress.proActive && page >= BookPages.FREE
    val pageLocked = locked(currentPage)

    LaunchedEffect(Unit) {
        app.music.play(Music.BOOK_TRACK)
        if (!prefs.getBoolean(TIPS_SEEN, false)) {
            delay(600)
            showTips = true
        }
    }
    LaunchedEffect(currentPage) { editingNote = null }

    fun raiseGate() {
        Haptics.tap(view)
        showGate = true
    }

    fun turn(forward: Boolean) {
        if (flip != null) return
        val target = currentPage + if (forward) 1 else -1
        if (target !in 0 until BookPages.TOTAL) return
        Haptics.tap(view)
        app.sound.pageFlip()
        val f = Flip(forward, currentPage, target)
        flip = f
        scope.launch {
            val lifted = if (forward) -LEAF_EDGE else LEAF_EDGE
            angle.snapTo(0f)
            angle.animateTo(lifted, tween(260, easing = EaseIn))
            f.landing = true
            angle.snapTo(-lifted)
            angle.animateTo(0f, tween(260, easing = EaseOut))
            currentPage = target
            flip = null
            angle.snapTo(0f)
        }
    }

    @Composable
    fun Page(number: Int, interactive: Boolean) {
        StickerPage(number, locked(number), interactive, editingNote, { editingNote = it }, ::raiseGate)
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(
        listOf(Color(0xFF9EC7FF), Color(0xFFDBCCFF), Color(0xFFFFD9F2))))) {
        val screenH = maxHeight
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        ) {
            // ---- the book
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(screenH * 0.58f)
                    .pointerInput(Unit) {
                        var travel = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { travel = 0f },
                            onDragEnd = {
                                val edge = 40.dp.toPx()
                                if (travel < -edge) turn(true) else if (travel > edge) turn(false)
                            },
                        ) { _, amount -> travel += amount }
                    },
            ) {
                // Cover.
                Box(
                    Modifier.fillMaxSize().padding(horizontal = 10.dp)
                        .shadow(16.dp, RoundedCornerShape(30.dp), ambientColor = Color.Black.copy(alpha = 0.3f),
                            spotColor = Color.Black.copy(alpha = 0.3f))
                        .background(Brush.linearGradient(listOf(Color(1.00f, 0.44f, 0.72f), Color(0.62f, 0.36f, 0.96f))),
                            RoundedCornerShape(30.dp))
                        .border(2.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(30.dp)),
                )
                // Pages.
                Box(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
                    val f = flip
                    if (f == null) {
                        Page(currentPage, interactive = true)
                    } else {
                        val leftPage = if (f.forward) f.from else f.to
                        val rightPage = if (f.forward) f.to else f.from
                        Box(Modifier.fillMaxSize().clip(halfShape(Side.Left))) { Page(leftPage, false) }
                        Box(Modifier.fillMaxSize().clip(halfShape(Side.Right))) { Page(rightPage, false) }
                        val (side, page) = when {
                            f.forward && !f.landing -> Side.Right to f.from
                            f.forward -> Side.Left to f.to
                            !f.landing -> Side.Left to f.from
                            else -> Side.Right to f.to
                        }
                        val shade = minOf(0.45f, abs(angle.value) / LEAF_EDGE * 0.45f)
                        val density = LocalDensity.current.density
                        Box(
                            Modifier.fillMaxSize()
                                .graphicsLayer {
                                    rotationY = angle.value
                                    cameraDistance = 6f * density * 72f
                                }
                                .clip(halfShape(side)),
                        ) {
                            Page(page, false)
                            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = shade)))
                        }
                    }
                }
                // ✕ at the top right, arrows at the sides.
                RoundButton("✕", true, Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 2.dp)) { nav.pop() }
                RoundButton("‹", currentPage > 0, Modifier.align(Alignment.CenterStart)) { turn(false) }
                RoundButton("›", currentPage < BookPages.TOTAL - 1, Modifier.align(Alignment.CenterEnd)) { turn(true) }
            }

            // ---- the control bar
            Column(Modifier.padding(horizontal = 30.dp).padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BarButton(if (pageLocked) "👑" else "⊕", "Add Stickers", Palette.nextButton, Modifier.weight(1f)) {
                        if (pageLocked) raiseGate() else showShop = true
                    }
                    BarButton(if (pageLocked) "👑" else "Aa", "Text", pinkButton, Modifier) {
                        if (pageLocked) { raiseGate(); return@BarButton }
                        app.sound.pop()
                        editingNote = progress.addNote(currentPage, 0.5, 0.42)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Txt("Page ${currentPage + 1} of ${BookPages.TOTAL}", Type.medium(11f, Palette.inkSoft))
                    if (pageLocked) {
                        Chip("👑", "Pro page", Color(0.62f, 0.38f, 0.02f), Color(1.00f, 0.88f, 0.52f), Color.White.copy(alpha = 0.9f)) {
                            showGate = true
                        }
                    }
                    Chip("💡", "Tips", Palette.inkSoft, Color.White.copy(alpha = 0.75f), Palette.inkSoft.copy(alpha = 0.3f)) {
                        showTips = true
                    }
                }
            }
        }

        AnimatedVisibility(showGate, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
            BookPageGate(
                onSeePro = { showGate = false; nav.push(Route.ProUnlock) },
                onClose = { showGate = false },
            )
        }
        if (showShop) {
            StickerShop(
                onClose = { showShop = false },
                onPlace = { sticker ->
                    if (locked(currentPage)) { raiseGate(); return@StickerShop }
                    progress.placeSticker(sticker.id, currentPage, 0.5, 0.5)
                    Haptics.tap(view)
                    app.sound.pop()
                },
            )
        }
        if (showTips) {
            TipsCard(onClose = {
                showTips = false
                prefs.edit { putBoolean(TIPS_SEEN, true) }
            })
        }
    }
}

@Composable
private fun RoundButton(symbol: String, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.size(46.dp).pressable(enabled = enabled, onClick = onClick)
            .shadow(4.dp, CircleShape)
            .background(if (enabled) pinkButton else SolidColor(Color.Gray.copy(alpha = 0.4f)), CircleShape)
            .border(2.dp, Color.White.copy(alpha = 0.75f), CircleShape),
        contentAlignment = Alignment.Center,
    ) { Txt(symbol, Type.bold(if (symbol == "✕") 18f else 26f, Color.White)) }
}

@Composable
private fun BarButton(icon: String, label: String, fill: Brush, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier.pressable(onClick = onClick)
            .shadow(6.dp, shape, ambientColor = Color.Black.copy(alpha = 0.2f), spotColor = Color.Black.copy(alpha = 0.2f))
            .background(fill, shape).padding(vertical = 13.dp, horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        Txt(icon, Type.bold(17f, Color.White))
        Txt(label, Type.bold(17f, Color.White), maxLines = 1)
    }
}

@Composable
private fun Chip(icon: String, label: String, ink: Color, fill: Color, ring: Color, onClick: () -> Unit) {
    Row(
        Modifier.pressable(onClick = onClick).background(fill, RoundedCornerShape(50)).border(1.dp, ring, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Txt(icon, TextStyle(fontSize = 9.sp))
        Txt(label, Type.bold(11f, ink))
    }
}

// ------------------------------------------------------------------ one page

@Composable
private fun StickerPage(
    page: Int,
    locked: Boolean,
    interactive: Boolean,
    editing: String?,
    onEditing: (String?) -> Unit,
    onLockedTap: () -> Unit,
) {
    val app = LocalApp.current
    val progress = app.progress
    val shape = RoundedCornerShape(24.dp)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val pageW = maxWidth
        val pageH = maxHeight
        Box(Modifier.fillMaxSize().shadow(14.dp, shape, ambientColor = Color.Black.copy(alpha = 0.25f),
            spotColor = Color.Black.copy(alpha = 0.25f)).background(pageTints[page % pageTints.size], shape)) {
            // The spine: a soft shadow down the middle and a crease line.
            Box(Modifier.align(Alignment.Center).width(40.dp).fillMaxHeight().blur(4.dp).background(
                Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.2f),
                    Color.Black.copy(alpha = 0.2f), Color.Transparent))))
            Box(Modifier.align(Alignment.Center).width(1.5.dp).fillMaxHeight().background(Color.Black.copy(alpha = 0.10f)))
        }
        Box(Modifier.fillMaxSize().border(3.dp, Color.White, shape))
        Txt("${page + 1}", Type.bold(14f, Palette.inkSoft.copy(alpha = 0.30f)),
            Modifier.align(Alignment.BottomEnd).padding(end = 22.dp, bottom = 14.dp))

        val active = interactive && !locked
        progress.placedStickers.filter { it.page == page }.forEach { placed ->
            app.content.stickersById[placed.stickerID]?.let { sticker ->
                androidx.compose.runtime.key(placed.id) { PlacedStickerView(placed, sticker, pageW, pageH, active) }
            }
        }
        progress.placedNotes.filter { it.page == page }.forEach { note ->
            androidx.compose.runtime.key(note.id) { PlacedNoteView(note, pageW, pageH, active, editing, onEditing) }
        }
        if (locked) LockedVeil(page, Modifier.fillMaxSize().then(if (interactive) Modifier.tapArea(onClick = onLockedTap) else Modifier))
    }
}

@Composable
private fun LockedVeil(page: Int, modifier: Modifier) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier.background(Color.White.copy(alpha = 0.62f), shape)
            .border(3.dp, Brush.linearGradient(listOf(Color(1.00f, 0.88f, 0.45f), Color(0.97f, 0.66f, 0.12f))), shape),
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CrownLock(74.dp)
            Txt("Pro Page", Type.display(17f, Color(0.55f, 0.33f, 0.02f)))
            Txt("Pages ${BookPages.LOCKED_RANGE} unlock with Pro", Type.medium(11f, Palette.inkSoft), align = TextAlign.Center)
            Row(
                Modifier.padding(top = 2.dp).shadow(4.dp, RoundedCornerShape(50))
                    .background(Brush.verticalGradient(goldFace), RoundedCornerShape(50))
                    .border(1.5.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Txt("👑", TextStyle(fontSize = 10.sp))
                Txt("Unlock", Type.bold(12f, Color.White))
            }
        }
    }
}

/** White disc with a gold ring, a gold padlock and a tilted gold crown on top (SF Symbols stand-in). */
@Composable
private fun CrownLock(size: Dp) {
    Box(Modifier.size(size, size * 1.3f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val s = this.size.minDimension
            val gold = Brush.verticalGradient(listOf(Color(1.00f, 0.90f, 0.45f), Color(0.97f, 0.62f, 0.09f)))
            drawCircle(Color.White.copy(alpha = 0.95f))
            drawCircle(gold, radius = s / 2 - s * 0.025f, style = Stroke(s * 0.05f))
            // Padlock, about 46 % of the disc, nudged down.
            val lw = s * 0.34f
            val lx = (s - lw) / 2
            val bodyTop = s * 0.47f
            drawRoundRect(gold, Offset(lx, bodyTop), Size(lw, s * 0.27f), CornerRadius(s * 0.05f))
            drawArc(gold, 180f, 180f, false, Offset(lx + lw * 0.18f, s * 0.27f), Size(lw * 0.64f, s * 0.36f),
                style = Stroke(s * 0.07f))
            drawRect(gold, Offset(lx + lw * 0.18f - s * 0.035f, s * 0.45f - s * 0.001f), Size(s * 0.07f, s * 0.04f))
            drawRect(gold, Offset(lx + lw * 0.82f - s * 0.035f, s * 0.45f - s * 0.001f), Size(s * 0.07f, s * 0.04f))
        }
        Crown(size * 0.34f, Modifier.offset(y = -size * 0.46f).rotate(-10f))
        Txt("✨", TextStyle(fontSize = (size.value * 0.20f).sp), Modifier.offset(x = size * 0.42f, y = -size * 0.22f))
        Txt("✨", TextStyle(fontSize = (size.value * 0.14f).sp), Modifier.offset(x = -size * 0.44f, y = size * 0.26f))
    }
}

@Composable
private fun Crown(size: Dp, modifier: Modifier) {
    Canvas(modifier.size(size, size * 0.8f)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.08f, h * 0.88f)
            lineTo(0f, h * 0.22f)
            lineTo(w * 0.30f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.05f)
            lineTo(w * 0.70f, h * 0.50f)
            lineTo(w, h * 0.22f)
            lineTo(w * 0.92f, h * 0.88f)
            close()
        }
        drawPath(p, Color.White, style = Stroke(w * 0.10f))
        drawPath(p, Brush.verticalGradient(listOf(Color(1.00f, 0.90f, 0.45f), Color(0.97f, 0.62f, 0.09f))))
    }
}

// ------------------------------------------------------------------ placed things

/** Waits [ms] for the finger to lift; if it stays down and still, it is a long press. */
private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.detectLongPress(ms: Long, onLongPress: () -> Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var lifted = false
        val timedOut = withTimeoutOrNull(ms) {
            waitForUpOrCancellation()
            lifted = true
        } == null
        if (timedOut && !lifted) onLongPress()
    }
}

@Composable
private fun PlacedStickerView(placed: PlacedSticker, sticker: Sticker, pageW: Dp, pageH: Dp, active: Boolean) {
    val app = LocalApp.current
    val view = LocalView.current
    val progress = app.progress
    val density = LocalDensity.current
    var drag by remember { mutableStateOf(Offset.Zero) }
    var live by remember { mutableFloatStateOf(1f) }
    val wPx = with(density) { pageW.toPx() }
    val hPx = with(density) { pageH.toPx() }
    val half = with(density) { (STICKER_DP / 2).dp.toPx() }
    val scale = placed.scale.toFloat() * live
    fun clamp(v: Float) = v.coerceIn(0.05f, 0.95f).toDouble()

    Box(
        Modifier
            .offset { IntOffset((placed.x * wPx + drag.x - half).roundToInt(), (placed.y * hPx + drag.y - half).roundToInt()) }
            .size(STICKER_DP.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale; rotationZ = placed.rotation.toFloat() }
            .then(if (!active) Modifier else Modifier
                .pointerInput(placed.id, wPx, hPx) {
                    // Drag and pinch together; saved when the last finger lifts.
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        var moving = false
                        var zoomSoFar = 1f
                        var panSoFar = Offset.Zero
                        do {
                            val event = awaitPointerEvent()
                            if (event.changes.any { it.isConsumed }) break
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            if (!moving) {
                                zoomSoFar *= zoom
                                panSoFar += pan
                                val zoomMotion = abs(1 - zoomSoFar) * event.calculateCentroidSize(useCurrent = false)
                                if (zoomMotion > viewConfiguration.touchSlop || panSoFar.getDistance() > viewConfiguration.touchSlop) moving = true
                            }
                            if (moving) {
                                // The pointer is measured inside the scaled sticker, so undo the scale.
                                drag += pan * (placed.scale.toFloat() * live)
                                live *= zoom
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                        if (moving) {
                            val newScale = (placed.scale * live).coerceIn(0.5, 2.6)
                            progress.updatePlaced(placed.id, clamp((placed.x * wPx + drag.x).toFloat() / wPx),
                                clamp((placed.y * hPx + drag.y).toFloat() / hPx), newScale)
                        }
                        drag = Offset.Zero
                        live = 1f
                    }
                }
                .pointerInput(placed.id) {
                    detectLongPress(600) {
                        Haptics.success(view)
                        progress.removePlaced(placed.id)
                    }
                }),
    ) { StickerGlyph(sticker, STICKER_DP.dp) }
}

@Composable
private fun PlacedNoteView(
    note: PlacedNote, pageW: Dp, pageH: Dp, active: Boolean, editing: String?, onEditing: (String?) -> Unit,
) {
    val app = LocalApp.current
    val view = LocalView.current
    val progress = app.progress
    val density = LocalDensity.current
    val isEditing = active && editing == note.id
    var drag by remember { mutableStateOf(Offset.Zero) }
    var boxH by remember { mutableIntStateOf(0) }
    var draft by remember { mutableStateOf(note.text) }
    val focus = remember { FocusRequester() }
    val boxW = maxOf(120.dp, pageW * 0.30f)
    val wPx = with(density) { pageW.toPx() }
    val hPx = with(density) { pageH.toPx() }
    val bwPx = with(density) { boxW.toPx() }
    fun clamp(v: Float) = v.coerceIn(0.08f, 0.92f).toDouble()

    LaunchedEffect(isEditing) {
        if (isEditing) {
            draft = note.text
            runCatching { focus.requestFocus() }
        }
    }

    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier
            .offset { IntOffset((note.x * wPx + drag.x - bwPx / 2).roundToInt(), (note.y * hPx + drag.y - boxH / 2f).roundToInt()) }
            .width(boxW)
            .onSizeChanged { boxH = it.height }
            .shadow(5.dp, shape, ambientColor = Color.Black.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.18f))
            .background(Palette.didYouKnow, shape)
            .border(if (isEditing) 2.dp else 1.5.dp, if (isEditing) noteAccent else Palette.inkSoft.copy(alpha = 0.35f), shape)
            .then(if (!active || isEditing) Modifier else Modifier
                .pointerInput(note.id, wPx, hPx) {
                    detectDragGestures(
                        onDragEnd = {
                            progress.moveNote(note.id, clamp((note.x * wPx + drag.x).toFloat() / wPx),
                                clamp((note.y * hPx + drag.y).toFloat() / hPx))
                            drag = Offset.Zero
                        },
                        onDragCancel = { drag = Offset.Zero },
                    ) { change, amount -> change.consume(); drag += amount }
                }
                .pointerInput(note.id) {
                    detectTapGestures(onTap = { Haptics.tap(view); onEditing(note.id) })
                }
                .pointerInput("long-${note.id}") {
                    detectLongPress(600) {
                        Haptics.success(view)
                        progress.removeNote(note.id)
                    }
                })
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (isEditing) {
            Box {
                if (draft.isEmpty()) Txt("Write here…", Type.medium(13f, Palette.inkSoft))
                BasicTextField(
                    value = draft,
                    onValueChange = {
                        draft = it.take(NOTE_LIMIT)
                        progress.setNoteText(note.id, draft)
                    },
                    textStyle = Type.medium(13f, Palette.ink),
                    cursorBrush = SolidColor(noteAccent),
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
            }
            Txt("Done", Type.bold(12f, noteAccent), Modifier.pressable {
                progress.setNoteText(note.id, draft)
                onEditing(null)
            })
        } else {
            Txt(note.text.ifEmpty { "Tap to write…" }, Type.medium(13f, if (note.text.isEmpty()) Palette.inkSoft else Palette.ink),
                Modifier.fillMaxWidth(), maxLines = 4)
        }
    }
}

// ------------------------------------------------------------------ page gate, tips

@Composable
private fun BookPageGate(onSeePro: () -> Unit, onClose: () -> Unit) {
    androidx.activity.compose.BackHandler(onBack = onClose)
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)).tapArea(onClick = onClose),
        contentAlignment = Alignment.Center) {
        val shape = RoundedCornerShape(26.dp)
        Column(
            Modifier.padding(horizontal = 28.dp).widthIn(max = 320.dp).consumeTaps()
                .shadow(18.dp, shape)
                .background(Brush.verticalGradient(listOf(Color(1.00f, 0.99f, 0.95f), Color(1.00f, 0.94f, 0.96f))), shape)
                .border(3.dp, Color.White, shape)
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.padding(top = 4.dp)) { CrownLock(72.dp) }
            Txt("Unlock full sticker book with Pro.", Type.display(19f), align = TextAlign.Center)
            Txt("Pages 1–${BookPages.FREE} are yours to fill. Pro unlocks pages ${BookPages.LOCKED_RANGE}, and every sticker in the shop.",
                Type.medium(13f, Palette.inkSoft), Modifier.padding(horizontal = 6.dp), align = TextAlign.Center)
            Row(
                Modifier.padding(top = 6.dp).fillMaxWidth().pressable(onClick = onSeePro)
                    .shadow(6.dp, RoundedCornerShape(50))
                    .background(Brush.verticalGradient(goldFace), RoundedCornerShape(50))
                    .border(2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(50))
                    .padding(vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                Txt("👑", TextStyle(fontSize = 15.sp))
                Txt("See Pro", Type.bold(17f, Color.White))
            }
            Txt("Keep looking", Type.bold(14f, Palette.inkSoft), Modifier.pressable(onClick = onClose).padding(vertical = 4.dp))
        }
    }
}

private val TIPS = listOf(
    Triple("✋", "Move it", "Drag a sticker or a text box anywhere you like"),
    Triple("✏️", "Write", "Tap a text box to write in it, then tap Done"),
    Triple("🤏", "Resize", "Pinch a sticker to make it bigger or smaller"),
    Triple("🗑", "Take it off", "Press and hold a sticker or a text box to remove it"),
    Triple("📖", "Turn over", "Swipe the page, or tap the arrows at the sides"),
)

@Composable
private fun TipsCard(onClose: () -> Unit) {
    BottomSheet(onClose, Brush.verticalGradient(listOf(Color(1.00f, 0.98f, 0.94f), Color(1.00f, 0.93f, 0.95f)))) { close ->
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 14.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Txt("✨", TextStyle(fontSize = 26.sp))
                Txt("Your Sticker Book", Type.display(22f))
            }
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TIPS.forEach { (icon, title, detail) ->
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

// ------------------------------------------------------------------ the shop (guide §5.17)

@Composable
private fun StickerShop(onClose: () -> Unit, onPlace: (Sticker) -> Unit) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val progress = app.progress
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = app.content.stickerCategories.firstOrNull { it.id == selectedId }

    BottomSheet(onClose, Palette.homeBackground, fullHeight = true) { close ->
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (selected != null) {
                    Box(Modifier.size(34.dp).pressable { selectedId = null }.background(Color.Black.copy(alpha = 0.06f), CircleShape),
                        contentAlignment = Alignment.Center) { Txt("‹", Type.bold(22f)) }
                }
                FitText(selected?.name ?: "Sticker Shop", Type.display(22f), Modifier.weight(1f), minScale = 0.6f,
                    align = TextAlign.Start)
                Row(Modifier.height(36.dp).background(Color.Black.copy(alpha = 0.06f), RoundedCornerShape(50)).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    GemIcon(18.dp)
                    Txt("${progress.gems}", Type.bold(15f, Palette.gemPink))
                }
            }
            if (selected == null) {
                Txt("Pick a collection to explore!", Type.medium(13f, Palette.inkSoft), Modifier.align(Alignment.CenterHorizontally))
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    app.content.stickerCategories.forEach { c -> CategoryCard(c) { selectedId = c.id } }
                }
            } else {
                Txt("Buy stickers with your gems, then tap one to stick it in your book!", Type.medium(13f, Palette.inkSoft),
                    Modifier.padding(horizontal = 20.dp).align(Alignment.CenterHorizontally), align = TextAlign.Center)
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    if (selected.cute.isNotEmpty()) ShopSection("🌸 Cute Collection", "50 gems each", selected.cute,
                        onPlace = { onPlace(it); close() }, onPro = { nav.push(Route.ProUnlock) })
                    if (selected.epic.isNotEmpty()) ShopSection("✨ Epic Collection", "100 gems each", selected.epic,
                        onPlace = { onPlace(it); close() }, onPro = { nav.push(Route.ProUnlock) }, Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(c: StickerCategory, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier.fillMaxWidth().pressable(onClick = onClick)
            .shadow(6.dp, shape, ambientColor = Color.Black.copy(alpha = 0.1f), spotColor = Color.Black.copy(alpha = 0.1f))
            .background(Color.White.copy(alpha = 0.8f), shape).border(2.dp, Color.White, shape).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Txt(c.emoji, TextStyle(fontSize = 44.sp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Txt(c.name, Type.display(20f))
            Txt("${c.count} stickers", Type.medium(13f, Palette.inkSoft))
        }
        Txt("›", Type.bold(22f, Palette.inkSoft))
    }
}

@Composable
private fun ShopSection(title: String, subtitle: String, stickers: List<Sticker>, onPlace: (Sticker) -> Unit,
                        onPro: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Txt(title, Type.display(18f))
            Txt(subtitle, Type.bold(12f, Color.White), Modifier.background(Palette.inkSoft.copy(alpha = 0.8f), RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 3.dp))
        }
        // An adaptive grid: as many 96 dp (minimum) columns as fit, 14 dp apart.
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 18.dp)) {
            val columns = maxOf(1, ((maxWidth + 14.dp) / (96.dp + 14.dp)).toInt())
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                stickers.chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        row.forEach { ShopCell(it, Modifier.weight(1f), onPlace, onPro) }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopCell(sticker: Sticker, modifier: Modifier, onPlace: (Sticker) -> Unit, onPro: () -> Unit) {
    val app = LocalApp.current
    val view = LocalView.current
    val progress = app.progress
    val owned = progress.owns(sticker)
    val locked = progress.needsPro(sticker)
    val affordable = progress.gems >= sticker.cost
    val bright = owned || (affordable && !locked)
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .background(Color.White.copy(alpha = 0.7f), shape)
            .border(2.dp, when {
                owned -> Palette.correct.copy(alpha = 0.6f)
                locked -> proOrange.copy(alpha = 0.5f)
                else -> Color.White
            }, shape)
            .pressable(haptic = false) {
                when {
                    owned -> onPlace(sticker)
                    locked -> { Haptics.tap(view); onPro() }
                    affordable -> { Haptics.success(view); progress.buySticker(sticker) }
                    else -> Haptics.error(view)
                }
            }
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (bright) StickerGlyph(sticker, 58.dp)
        else Box(Modifier.alpha(0.5f)) { StickerGlyphMuted(sticker) }
        when {
            owned -> Tag("✋", "Place", Color.White, Palette.correct)
            locked -> Tag("🔒", "PRO", Color.White, proOrange)
            else -> Row(Modifier.background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                GemIcon(15.dp)
                Txt("${sticker.cost}", Type.bold(13f, if (affordable) Palette.gemPink else Palette.inkSoft))
            }
        }
    }
}

/** The sticker 60 % greyed, as SwiftUI's `.grayscale(0.6)`. */
@Composable
private fun StickerGlyphMuted(sticker: Sticker) {
    val matrix = remember { ColorMatrix().apply { setToSaturation(0.4f) } }
    androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(sticker.imageRes), sticker.description,
        Modifier.size(58.dp), colorFilter = ColorFilter.colorMatrix(matrix))
}

@Composable
private fun Tag(icon: String, label: String, ink: Color, fill: Color) {
    Row(Modifier.background(fill, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Txt(icon, TextStyle(fontSize = 11.sp))
        Txt(label, Type.bold(12f, ink))
    }
}

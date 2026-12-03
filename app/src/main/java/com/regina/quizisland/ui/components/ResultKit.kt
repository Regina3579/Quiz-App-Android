package com.regina.quizisland.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.regina.quizisland.R
import com.regina.quizisland.audio.Haptics
import com.regina.quizisland.data.Achievement
import com.regina.quizisland.data.GemReward
import com.regina.quizisland.data.GemRules
import com.regina.quizisland.ui.LocalApp
import com.regina.quizisland.ui.theme.Nunito
import com.regina.quizisland.ui.theme.Palette
import com.regina.quizisland.ui.theme.Type
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.clip

private const val CREST_ASPECT = 2.4148f
private const val BANNER_ASPECT = 842f / 172f
private val BANNER_TITLE = FracRect(0.10f, 0.235f, 0.80f, 0.52f)
private val CREST_TEXT = FracRect(0.150f, 0.576f, 0.700f, 0.283f)

private fun black(size: Float) = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = size.sp)
private fun heavy(size: Float) = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = size.sp)

/** Text whose pieces are white, with the flagged ones in gold, all outlined in plum. */
@Composable
fun ResultLine(pieces: List<Pair<String, Boolean>>, size: Float, modifier: Modifier = Modifier,
               outlineWidth: Dp = 1.5.dp, weight: FontWeight = FontWeight.ExtraBold) {
    val annotated = buildAnnotatedString {
        pieces.forEach { (text, gold) -> withStyle(SpanStyle(color = if (gold) Palette.gold else Color.White)) { append(text) } }
    }
    OutlinedAnnotated(annotated, pieces.joinToString("") { it.first }, heavy(size).copy(fontWeight = weight), Palette.plumDeep, outlineWidth, modifier,
        maxLines = 2)
}

/** The cheering star picture, springing in. */
@Composable
fun ResultMascot(width: Dp, appeared: Boolean, scale: Float) {
    val s by animateFloatAsState(if (appeared) 1f else 0.35f, spring(dampingRatio = 0.55f, stiffness = 130f), label = "mascot")
    Image(painterResource(R.drawable.pro_result_star), null,
        Modifier.width(width * scale).height(width * scale * 225f / 434f).scale(s), contentScale = ContentScale.Fit)
}

/** The ribbon with the headline: "lead" in white, "name" in gold. */
@Composable
fun ResultBanner(lead: String, name: String, width: Dp, tuckUnder: Float = 0.050f) {
    val bannerW = width * 0.91f
    PictureBox(R.drawable.pro_result_banner, BANNER_ASPECT, bannerW, Modifier.offset(y = -width * tuckUnder)) { w, h ->
        val annotated = buildAnnotatedString {
            withStyle(SpanStyle(color = Color.White)) { append(lead) }
            withStyle(SpanStyle(color = Palette.gold)) { append(name) }
        }
        OutlinedAnnotated(annotated, lead + name, black((width * 0.076f).value), Palette.plumDeep,
            maxOf(1.5.dp, width * 0.006f), Modifier.placed(BANNER_TITLE, w, h))
    }
}

/** Outlined text with mixed colours, shrinking to fit. */
@Composable
fun OutlinedAnnotated(
    text: androidx.compose.ui.text.AnnotatedString,
    plain: String,
    style: TextStyle,
    outline: Color,
    outlineWidth: Dp,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    val max = style.fontSize
    val auto = androidx.compose.foundation.text.TextAutoSize.StepBased((max.value * 0.5f).sp, max, 0.5.sp)
    val strokePx = with(androidx.compose.ui.platform.LocalDensity.current) { outlineWidth.toPx() }
    Box(modifier, contentAlignment = Alignment.Center) {
        androidx.compose.foundation.text.BasicText(
            plain, style = style.copy(color = outline, textAlign = TextAlign.Center,
                drawStyle = Stroke(strokePx * 2, join = androidx.compose.ui.graphics.StrokeJoin.Round)),
            maxLines = maxLines, autoSize = auto,
        )
        androidx.compose.foundation.text.BasicText(text, style = style.copy(textAlign = TextAlign.Center),
            maxLines = maxLines, autoSize = auto)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultMarkRow(results: List<Boolean>, width: Dp) {
    val d = width * 0.074f
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = width * 0.01f),
        horizontalArrangement = Arrangement.spacedBy(width * 0.011f, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(width * 0.011f),
    ) {
        results.forEach { MarkBadge(it, d, Modifier.shadow(d * 0.1f, CircleShape)) }
    }
}

/** Three big stars that pop in one by one, 0.2 s apart. */
@Composable
fun StarRating(shown: Int, width: Dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(width * 0.035f)) {
        repeat(3) { i ->
            val lit = i < shown
            var litNow by remember { mutableStateOf(false) }
            LaunchedEffect(lit) {
                if (lit) { delay(i * 200L); litNow = true } else litNow = false
            }
            val s by animateFloatAsState(if (litNow) 1f else 0.78f, spring(dampingRatio = 0.5f, stiffness = 250f), label = "star")
            val size = width * 0.105f
            Canvas(Modifier.size(size * 1.15f).scale(s)) {
                val r = this.size.minDimension / 2
                translate(this.size.width / 2, this.size.height / 2) {
                    val path = starPath(r * 0.95f)
                    if (litNow) {
                        drawCircle(Brush.radialGradient(listOf(Palette.gold.copy(alpha = 0.6f), Color.Transparent),
                            Offset.Zero, r * 1.5f), r * 1.5f, Offset.Zero)
                        drawPath(path, Brush.verticalGradient(listOf(Palette.goldPale, Palette.gold, Palette.goldDeep),
                            -r, r))
                        drawPath(path, Palette.goldDeep, style = Stroke(r * 0.05f))
                    } else {
                        drawPath(path, Color.White.copy(alpha = 0.22f))
                        drawPath(path, Color.White.copy(alpha = 0.35f), style = Stroke(r * 0.05f))
                    }
                }
            }
        }
    }
}

@Composable
fun RewardRow(icon: String, label: String, amount: Int?, width: Dp) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(width * 0.028f)) {
        Txt(icon, TextStyle(fontSize = (width * 0.050f).value.sp))
        FitText(label, Type.medium((width * 0.044f).value, Color.White), Modifier.weight(1f), minScale = 0.6f,
            align = TextAlign.Start)
        if (amount != null) {
            Txt("+$amount", black((width * 0.052f).value).copy(color = Palette.gold,
                shadow = Shadow(Palette.goldDeep.copy(alpha = 0.8f), Offset(0f, 3f), 0f)))
        }
    }
}

/** Plum plate with a gold border, the crest on top showing "+N Gems". */
@Composable
fun GemPanel(total: Int, width: Dp, rows: @Composable () -> Unit) {
    val crestW = width * 0.76f
    val crestH = crestW / CREST_ASPECT
    val overhang = crestH * 0.62f
    val r = width * 0.085f
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.padding(top = overhang).fillMaxWidth()
                .shadow(width * 0.03f, RoundedCornerShape(r), spotColor = Palette.gold.copy(alpha = 0.35f))
                .background(Brush.verticalGradient(listOf(Palette.plum.copy(alpha = 0.94f), Palette.plumDeep.copy(alpha = 0.96f))),
                    RoundedCornerShape(r))
                .border(width * 0.022f, Brush.linearGradient(listOf(Palette.goldPale, Palette.gold, Palette.goldDeep, Palette.gold)),
                    RoundedCornerShape(r))
                .padding(top = crestH - overhang + width * 0.03f, start = width * 0.055f, end = width * 0.055f,
                    bottom = width * 0.05f),
            verticalArrangement = Arrangement.spacedBy(width * 0.028f),
        ) { rows() }
        PictureBox(R.drawable.pro_result_crest, CREST_ASPECT, crestW) { w, h ->
            val annotated = buildAnnotatedString {
                withStyle(SpanStyle(color = Palette.gemPink)) { append("+$total") }
                withStyle(SpanStyle(color = Palette.plum)) { append(" Gems") }
            }
            OutlinedAnnotated(annotated, "+$total Gems", black((width * 0.072f).value), Palette.goldDeep,
                maxOf(1.dp, width * 0.004f), Modifier.placed(CREST_TEXT, w, h))
        }
    }
}

/** Counts a gem total up from 0 in ~22 steps, 45 ms apart. */
@Composable
fun rememberCountUp(total: Int, startAfterMs: Long, key: Any): Int {
    var shown by remember(key) { mutableIntStateOf(0) }
    val view = LocalView.current
    LaunchedEffect(key, total) {
        if (total <= 0) return@LaunchedEffect
        delay(startAfterMs)
        val step = maxOf(1, total / 22)
        while (shown < total) {
            delay(45)
            shown = minOf(total, shown + step)
        }
        Haptics.tap(view)
    }
    return shown
}

/** The glossy result-screen button (pink / blue / calm). */
@Composable
fun GlossyPill(
    text: String,
    icon: String,
    colors: List<Color>,
    width: Dp,
    modifier: Modifier = Modifier,
    big: Boolean = false,
    /** Null for a pill that only tells (the Daily's "come back tomorrow"). */
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier)
            .shadow(width * 0.045f, shape, ambientColor = colors.last(), spotColor = colors.last())
            .background(Brush.verticalGradient(colors), shape)
            .drawBehind {
                val inset = width.toPx() * 0.020f
                val top = width.toPx() * 0.014f
                val bottom = width.toPx() * 0.070f
                val hh = (size.height - top - bottom).coerceAtLeast(0f)
                drawRoundRect(
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.02f)),
                        startY = top, endY = top + hh),
                    topLeft = Offset(inset, top), size = Size(size.width - inset * 2, hh),
                    cornerRadius = CornerRadius(hh / 2),
                )
            }
            .border(width * 0.011f, Brush.linearGradient(listOf(Palette.goldPale, Palette.gold, Palette.goldPale)), shape)
            .padding(vertical = width * (if (big) 0.045f else 0.038f), horizontal = width * 0.05f),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(width * 0.028f)) {
            val shadow = Shadow(Color.Black.copy(alpha = 0.35f), Offset(0f, 3f), 2f)
            Txt(icon, black((width * (if (big) 0.054f else 0.046f)).value).copy(color = Color.White, shadow = shadow))
            FitText(text, black((width * (if (big) 0.060f else 0.052f)).value).copy(color = Color.White, shadow = shadow))
        }
    }
}

/** The gem breakdown rows for a map level. */
@Composable
fun LevelRewardRows(reward: GemReward, width: Dp) {
    RewardRow("⭐️", "${reward.correctCount} correct × ${GemRules.PER_CORRECT}", reward.perCorrect, width)
    if (reward.streakThreeBonus > 0) RewardRow("🔥", "3 in a row", reward.streakThreeBonus, width)
    if (reward.streakFiveBonus > 0) RewardRow("🔥", "5 in a row", reward.streakFiveBonus, width)
    if (reward.isPerfect) RewardRow("🎁", "Perfect round bonus", reward.perfectBonus, width)
}

// ------------------------------------------------------------------ reward chest (§5.8)

@Composable
fun RewardChest(awards: List<Achievement>) {
    val app = LocalApp.current
    val view = LocalView.current
    val prized = awards.filter { it.opensChest }
    val plain = awards.filterNot { it.opensChest }
    val gems = prized.sumOf { it.gemReward }
    val stickers = prized.count { it.stickerReward != null }
    var opened by remember { mutableStateOf(false) }
    var shown by remember { mutableIntStateOf(0) }
    LaunchedEffect(opened) {
        if (!opened) return@LaunchedEffect
        for (step in 1..(prized.size + 2)) { delay(180); shown = step }
    }
    val rock = rememberInfiniteTransition(label = "rock")
    val angle by rock.animateFloat(-5f, 5f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "angle")
    Column(
        Modifier.fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.52f), RoundedCornerShape(20.dp))
            .border(2.dp, Palette.star.copy(alpha = if (opened || prized.isEmpty()) 0.55f else 0.85f), RoundedCornerShape(20.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when {
            prized.isEmpty() -> {
                Txt(if (awards.size == 1) "New award!" else "${awards.size} new awards!", Type.display(17f, Palette.star))
                awards.forEach { AwardLine(it, showDetail = true) }
                Txt("Kept in your Trophy Room", Type.medium(11f, Color.White.copy(alpha = 0.55f)))
            }
            !opened -> Column(
                Modifier.fillMaxWidth().tapArea {
                    Haptics.success(view)
                    app.sound.correct()
                    opened = true
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Txt("🎁 Achievement Chest Unlocked!", Type.display(17f, Palette.star), align = TextAlign.Center)
                Image(painterResource(R.drawable.trophy_chest), "Treasure chest",
                    Modifier.height(104.dp).width(104.dp * 420f / 417f).rotate(angle)
                        .drawBehind {
                            drawCircle(Brush.radialGradient(listOf(Palette.star.copy(alpha = 0.55f), Color.Transparent)),
                                size.maxDimension * 0.7f)
                        })
                Txt("Tap to open!", Type.bold(14f, Color.White.copy(alpha = 0.85f)))
            }
            else -> {
                Txt("🎉", TextStyle(fontSize = 44.sp))
                if (gems > 0) PrizeLine(shown >= 1) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        GemIcon(22.dp)
                        Txt("+$gems", Type.display(24f, Palette.gemPink))
                    }
                }
                if (stickers > 0) PrizeLine(shown >= 2) {
                    Txt(if (stickers == 1) "+1 rare sticker" else "+$stickers rare stickers", Type.bold(16f, Color.White))
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    prized.forEachIndexed { i, a ->
                        PrizeLine(shown >= i + 3) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Txt(a.emoji, TextStyle(fontSize = 24.sp))
                                Txt(a.title, Type.bold(15f, Color.White))
                            }
                        }
                    }
                }
                if (plain.isNotEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 2.dp).height(1.dp).background(Color.White.copy(alpha = 0.25f)))
                    plain.forEach { AwardLine(it, showDetail = false) }
                }
                Txt("Kept in your Trophy Room", Type.medium(11f, Color.White.copy(alpha = 0.6f)),
                    Modifier.padding(top = 2.dp))
            }
        }
    }
}

@Composable
private fun PrizeLine(visible: Boolean, content: @Composable () -> Unit) {
    val a by animateFloatAsState(if (visible) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 300f), label = "prize")
    Box(Modifier.fillMaxWidth().alpha(a).scale(0.7f + 0.3f * a), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun AwardLine(a: Achievement, showDetail: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (showDetail) 10.dp else 8.dp)) {
        Txt(a.emoji, TextStyle(fontSize = if (showDetail) 24.sp else 20.sp))
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Txt(a.title, Type.bold(if (showDetail) 15f else 14f, Color.White.copy(alpha = if (showDetail) 1f else 0.9f)))
            if (showDetail) Txt(a.detail, Type.medium(12f, Color.White.copy(alpha = 0.7f)), maxLines = 1)
        }
    }
}

// ------------------------------------------------------------------ celebration popup (§5.7)

data class Celebration(
    val adventure: Boolean,
    val headline: String,
    val subject: String,
    val blurb: String,
    val badgeRes: Int,
    val glow: Color,
)

@Composable
fun CelebrationPopup(c: Celebration, onClose: () -> Unit) {
    val app = LocalApp.current
    val view = LocalView.current
    androidx.activity.compose.BackHandler(onBack = onClose)
    val rise = remember { Animatable(0f) }
    var burst by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        Haptics.success(view)
        app.sound.correct()
        launch { rise.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 110f)) }
        delay(180)
        burst = true
    }
    val inf = rememberInfiniteTransition(label = "celebrate")
    val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(26_000, easing = LinearEasing)), label = "spin")
    val float by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "float")
    val r = rise.value

    BoxWithConstraints(Modifier.fillMaxSize().tapArea(onClick = onClose)) {
        val w = maxWidth
        val h = maxHeight
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Color.Black.copy(alpha = 0.80f))
            drawRect(Brush.radialGradient(listOf(c.glow.copy(alpha = 0.55f), c.glow.copy(alpha = 0.16f), Color.Transparent),
                center, 320.dp.toPx()))
            val side = maxOf(size.width, size.height) * 1.5f
            val centre = Offset(size.width / 2, size.height * 0.42f)
            rotate(spin, centre) {
                for (i in 0 until 18) {
                    rotate(i / 18f * 360f, centre) {
                        val rw = side * 0.045f
                        drawRoundRect(
                            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.13f * r.coerceIn(0f, 1f)), Color.Transparent),
                                centre.y - side * 0.5f, centre.y),
                            topLeft = Offset(centre.x - rw / 2, centre.y - side * 0.5f),
                            size = Size(rw, side * 0.5f), cornerRadius = CornerRadius(rw / 2),
                        )
                    }
                }
            }
        }
        Column(
            Modifier.fillMaxSize().padding(horizontal = w * 0.07f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(w * 0.030f),
        ) {
            Spacer(Modifier.weight(1f))
            FitText(
                c.headline,
                black((w * 0.088f).value).copy(brush = Brush.verticalGradient(listOf(Palette.goldPale, Palette.gold, Palette.goldDeep))),
                Modifier.scale(0.6f + 0.4f * r).alpha(r.coerceIn(0f, 1f)),
                outline = Palette.plumDeep, outlineWidth = w * 0.005f,
            )
            Box(
                Modifier.padding(vertical = w * 0.01f).offset { IntOffset(0, (w * 0.012f * float).roundToPx()) }
                    .scale(0.25f + 0.75f * r).rotate(-18f * (1 - r)),
            ) {
                Image(painterResource(if (c.adventure) R.drawable.cup_gold else R.drawable.cup_silver), null,
                    Modifier.width(w * 0.62f).height(w * 0.62f * 360f / 371f)
                        .drawBehind {
                            drawCircle(Brush.radialGradient(listOf(Palette.gold.copy(alpha = 0.6f), Color.Transparent)),
                                size.minDimension * 0.6f)
                        })
                if (c.adventure) {
                    Image(painterResource(c.badgeRes), null,
                        Modifier.align(Alignment.BottomEnd).offset(w * 0.05f, w * 0.02f).size(w * 0.17f)
                            .shadow(w * 0.012f, CircleShape).clip(CircleShape)
                            .border(w * 0.010f, Palette.gold, CircleShape),
                        contentScale = ContentScale.Crop)
                }
            }
            FitText(c.subject, heavy((w * 0.072f).value).copy(color = Color.White), Modifier.alpha(r.coerceIn(0f, 1f)),
                outline = Palette.plumDeep, outlineWidth = w * 0.004f)
            Txt(c.blurb, Type.bold((w * 0.042f).value, Color.White.copy(alpha = 0.92f)).copy(
                shadow = Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 2f), 6f)),
                Modifier.padding(horizontal = w * 0.04f).alpha(r.coerceIn(0f, 1f)), align = TextAlign.Center)
            Spacer(Modifier.weight(1f))
            GlossyPill("Awesome!", "👏", Palette.pillPink, w, Modifier.padding(horizontal = w * 0.12f)
                .alpha(r.coerceIn(0f, 1f)), big = true, onClick = onClose)
            Spacer(Modifier.height(w * 0.06f + 24.dp))
        }
        if (burst) Confetti(key = c)
        Spacer(Modifier.size(w, h))
    }
}

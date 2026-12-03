package com.regina.quizisland.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.regina.quizisland.R
import com.regina.quizisland.audio.Haptics
import com.regina.quizisland.audio.Music
import com.regina.quizisland.data.GemRules
import com.regina.quizisland.data.ProMode
import com.regina.quizisland.ui.LocalApp
import com.regina.quizisland.ui.LocalNav
import com.regina.quizisland.ui.Route
import com.regina.quizisland.ui.components.FitText
import com.regina.quizisland.ui.components.FracRect
import com.regina.quizisland.ui.components.OutlinedAnnotated
import com.regina.quizisland.ui.components.PictureBox
import com.regina.quizisland.ui.components.ResultLine
import com.regina.quizisland.ui.components.placed
import com.regina.quizisland.ui.components.tapArea
import com.regina.quizisland.ui.theme.Nunito
import com.regina.quizisland.ui.theme.Palette

private fun rounded(size: Float, weight: FontWeight, color: Color = Color.White) =
    TextStyle(fontFamily = Nunito, fontWeight = weight, fontSize = size.sp, color = color)

private val softShadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 2f), 3f)

/** A scene shown whole at the screen's width, scrolling when taller than the screen. */
@Composable
private fun ScrollingScene(res: Int, aspect: Float, surround: Color, content: @Composable (w: Dp, h: Dp) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(surround)) {
        val width = maxWidth
        Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())) {
            PictureBox(res, aspect, width) { w, h -> content(w, h) }
        }
    }
}

// ------------------------------------------------------------------ Pro hub (guide §5.12)

private class HubSlot(val mode: ProMode, val card: FracRect, val tagline: FracRect, val payout: FracRect,
                      val title: FracRect? = null)

private val HUB_SLOTS = listOf(
    HubSlot(ProMode.LightningRound, FracRect(0.027f, 0.264f, 0.470f, 0.258f),
        FracRect(0.054f, 0.417f, 0.193f, 0.047f), FracRect(0.128f, 0.477f, 0.198f, 0.034f)),
    HubSlot(ProMode.PerfectRun, FracRect(0.503f, 0.264f, 0.470f, 0.258f),
        FracRect(0.550f, 0.417f, 0.190f, 0.047f), FracRect(0.628f, 0.474f, 0.202f, 0.037f)),
    HubSlot(ProMode.GemsRush, FracRect(0.027f, 0.545f, 0.470f, 0.258f),
        FracRect(0.054f, 0.711f, 0.202f, 0.049f), FracRect(0.128f, 0.767f, 0.198f, 0.039f),
        title = FracRect(0.082f, 0.548f, 0.256f, 0.104f)),
    HubSlot(ProMode.CategoryMaster, FracRect(0.503f, 0.545f, 0.470f, 0.258f),
        FracRect(0.539f, 0.717f, 0.218f, 0.044f), FracRect(0.628f, 0.770f, 0.202f, 0.039f)),
).filter { it.mode in ProMode.hubModes }

private val HUB_BACK = FracRect(0.022f, 0.010f, 0.100f, 0.050f)
private val HUB_GEMS = FracRect(0.800f, 0.011f, 0.098f, 0.033f)

@Composable
fun ProHubScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    LaunchedEffect(Unit) { app.music.play(Music.PRO_TRACK) }
    ScrollingScene(R.drawable.pro_hub_scene, 941f / 1672f, Palette.hubLetterbox) { w, h ->
        GemCount(app.progress.gems, w, Modifier.placed(HUB_GEMS, w, h))
        HUB_SLOTS.forEach { slot ->
            val mode = slot.mode
            slot.title?.let { LiveTitle(mode.title, w, Modifier.placed(it, w, h)) }
            FitText(mode.tagline.replace(" · ", "\n"), rounded((w * 0.0215f).value, FontWeight.Bold, Color(0xFF29235A)),
                Modifier.placed(slot.tagline, w, h), maxLines = 2, minScale = 0.7f)
            FitText("up to ${mode.bestPossibleGems} gems",
                rounded((w * 0.027f).value, FontWeight.ExtraBold).copy(shadow = softShadow),
                Modifier.placed(slot.payout, w, h), minScale = 0.45f)
            Box(Modifier.placed(slot.card, w, h).tapArea { nav.push(Route.Briefing(mode)) })
        }
        Box(Modifier.placed(HUB_BACK, w, h).tapArea { nav.pop() })
    }
}

@Composable
private fun GemCount(gems: Int, w: Dp, modifier: Modifier) {
    FitText("$gems", rounded((w * 0.044f).value, FontWeight.ExtraBold).copy(shadow = softShadow), modifier, minScale = 0.4f)
}

/** "Gems Rush" drawn live over the painted "Jewel Rush" title. */
@Composable
private fun LiveTitle(title: String, w: Dp, modifier: Modifier) {
    val words = title.split(" ")
    val ink = Color(0xFF5C1787)
    val size = (w * 0.073f).value
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().blur(w * 0.022f)
            .background(Color(0xFF6B299E).copy(alpha = 0.34f), RoundedCornerShape(w * 0.05f)))
        Column(horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(-w * 0.004f)) {
            OutlinedWord(words.first(), size, ink, listOf(Color(0xFFFFEBFA), Color(0xFFFF9EDB)))
            val rest = words.drop(1).joinToString(" ")
            if (rest.isNotEmpty()) OutlinedWord(rest, size, ink, listOf(Color(0xFFFFED99), Color(0xFFFCB021)))
        }
    }
}

@Composable
private fun OutlinedWord(text: String, size: Float, ink: Color, face: List<Color>) {
    OutlinedAnnotated(AnnotatedString(text), text,
        rounded(size, FontWeight.Black).copy(brush = Brush.verticalGradient(face)), ink, maxOf(1.5f, size * 0.085f).dp)
}

// ------------------------------------------------------------------ briefings (guide §5.13)

private class Briefing(
    val art: Int, val aspect: Float, val close: FracRect, val start: FracRect,
    val head: FracRect, val sub1: FracRect, val sub2: FracRect, val backdrop: Color,
    val purse: FracRect? = null, val picksCategory: Boolean = false,
    /** Where the painting has a number of its own that the live count must hide. */
    val purseCover: FracRect? = null,
)

private const val TALL = 941f / 1671f
private const val TALL_CAT = 852f / 1846f

private fun briefing(mode: ProMode): Briefing? = when (mode) {
    ProMode.TimedChallenge -> Briefing(R.drawable.pro_brief_timed, TALL,
        FracRect(0.862f, 0.008f, 0.126f, 0.080f), FracRect(0.034f, 0.758f, 0.932f, 0.114f),
        FracRect(0.245f, 0.620f, 0.550f, 0.056f), FracRect(0.245f, 0.679f, 0.550f, 0.029f),
        FracRect(0.245f, 0.708f, 0.550f, 0.030f), Color(0.294f, 0.510f, 0.706f))
    ProMode.LightningRound -> Briefing(R.drawable.pro_brief_lightning, TALL,
        FracRect(0.862f, 0.008f, 0.126f, 0.080f), FracRect(0.060f, 0.752f, 0.880f, 0.100f),
        FracRect(0.245f, 0.623f, 0.550f, 0.056f), FracRect(0.245f, 0.681f, 0.550f, 0.029f),
        FracRect(0.245f, 0.710f, 0.550f, 0.030f), Color(0.180f, 0.475f, 0.788f))
    ProMode.PerfectRun -> Briefing(R.drawable.pro_brief_perfect, TALL,
        FracRect(0.862f, 0.008f, 0.126f, 0.082f), FracRect(0.150f, 0.728f, 0.710f, 0.117f),
        FracRect(0.245f, 0.606f, 0.545f, 0.054f), FracRect(0.245f, 0.663f, 0.545f, 0.028f),
        FracRect(0.245f, 0.691f, 0.545f, 0.029f), Color(0.310f, 0.596f, 0.831f))
    ProMode.GemsRush -> Briefing(R.drawable.pro_brief_gems_rush, TALL_CAT,
        FracRect(0.026f, 0.013f, 0.092f, 0.042f), FracRect(0.130f, 0.690f, 0.740f, 0.060f),
        FracRect(0.250f, 0.588f, 0.510f, 0.037f), FracRect(0.250f, 0.626f, 0.510f, 0.021f),
        FracRect(0.250f, 0.647f, 0.510f, 0.021f), Color(0.157f, 0.110f, 0.290f),
        // The painted purse says "1". The guide (and the iOS app) leave it as
        // it is; here it is covered with the pill's own navy and the real
        // count is drawn on top, measured from the 852 × 1846 art.
        purse = FracRect(0.777f, 0.016f, 0.106f, 0.027f),
        purseCover = FracRect(0.769f, 0.0163f, 0.121f, 0.026f))
    ProMode.CategoryMaster -> Briefing(R.drawable.pro_brief_category, TALL_CAT,
        FracRect(0.026f, 0.013f, 0.092f, 0.042f), FracRect(0.245f, 0.848f, 0.510f, 0.060f),
        FracRect(0.245f, 0.291f, 0.515f, 0.036f), FracRect(0.245f, 0.328f, 0.515f, 0.020f),
        FracRect(0.245f, 0.348f, 0.515f, 0.020f), Color(0.180f, 0.475f, 0.788f),
        purse = FracRect(0.800f, 0.011f, 0.100f, 0.032f), picksCategory = true)
    ProMode.DailyChallenge -> null
}

/** The ten painted island tiles of the Category Master page, in island order. */
private val CATEGORY_TILES: List<FracRect> = buildList {
    for ((y0, y1) in listOf(0.375f to 0.478f, 0.487f to 0.590f, 0.598f to 0.701f))
        for ((x0, x1) in listOf(0.030f to 0.325f, 0.345f to 0.655f, 0.675f to 0.970f))
            add(FracRect.corners(x0, y0, x1, y1))
    add(FracRect(0.290f, 0.710f, 0.420f, 0.103f))
}

@Composable
fun BriefingScreen(mode: ProMode) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val view = LocalView.current
    val spot = briefing(mode) ?: return
    var chosen by rememberSaveable { mutableStateOf<Int?>(null) }
    val islands = app.content.islands
    val bonus = mode.bestPossibleGems - mode.questionCount * GemRules.PER_CORRECT
    val ready = !mode.needsCategory || chosen != null

    ScrollingScene(spot.art, spot.aspect, spot.backdrop) { w, h ->
        ResultLine(listOf("Up to " to false, "${mode.bestPossibleGems}" to true, " gems!" to false),
            (w * 0.058f).value, Modifier.placed(spot.head, w, h), outlineWidth = maxOf(2.dp, w * 0.006f))
        ResultLine(listOf("${GemRules.PER_CORRECT} gems" to true, " per correct answer" to false),
            (w * 0.030f).value, Modifier.placed(spot.sub1, w, h), outlineWidth = maxOf(1.dp, w * 0.003f),
            weight = FontWeight.Bold)
        ResultLine(listOf("+ $bonus bonus gems" to true, " for a perfect run!" to false),
            (w * 0.030f).value, Modifier.placed(spot.sub2, w, h), outlineWidth = maxOf(1.dp, w * 0.003f),
            weight = FontWeight.Bold)
        spot.purseCover?.let {
            Box(Modifier.placed(it, w, h).background(
                Brush.verticalGradient(listOf(Color(0xFF0A1748), Color(0xFF05204E))), RoundedCornerShape(50)))
        }
        spot.purse?.let { GemCount(app.progress.gems, w, Modifier.placed(it, w, h)) }
        if (spot.picksCategory) {
            islands.take(CATEGORY_TILES.size).forEachIndexed { i, island ->
                val picked = chosen == island.id
                val shape = RoundedCornerShape(w * 0.032f)
                Box(
                    Modifier.placed(CATEGORY_TILES[i], w, h)
                        .then(if (picked) Modifier
                            .shadow(w * 0.02f, shape, ambientColor = Color(0xFFFFCC33), spotColor = Color(0xFFFFCC33))
                            .border(maxOf(3.dp, w * 0.010f),
                                Brush.verticalGradient(listOf(Color(0xFFFFED8C), Color(0xFFFAAD1A))), shape)
                        else Modifier)
                        .tapArea { chosen = island.id },
                )
            }
        }
        Box(Modifier.placed(spot.start, w, h).tapArea {
            if (!ready) { Haptics.error(view); return@tapArea }
            nav.replaceTop(Route.ProRound(app.newProSession(mode, chosen)))
        }) {
            if (!ready) {
                FitText("Pick a category first",
                    rounded((w * 0.030f).value, FontWeight.ExtraBold).copy(
                        shadow = Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 2f), 6f)),
                    Modifier.align(Alignment.BottomCenter).offset(y = h * 0.052f))
            }
        }
        Box(Modifier.placed(spot.close, w, h).tapArea { nav.pop() })
    }
}

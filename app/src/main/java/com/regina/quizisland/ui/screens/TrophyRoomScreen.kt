package com.regina.quizisland.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.regina.quizisland.R
import com.regina.quizisland.data.Achievement
import com.regina.quizisland.data.Island
import com.regina.quizisland.ui.LocalApp
import com.regina.quizisland.ui.LocalNav
import com.regina.quizisland.ui.components.BottomSheet
import com.regina.quizisland.ui.components.FitText
import com.regina.quizisland.ui.components.FracRect
import com.regina.quizisland.ui.components.IslandBackground
import com.regina.quizisland.ui.components.OutlinedAnnotated
import com.regina.quizisland.ui.components.PictureBox
import com.regina.quizisland.ui.components.Scrim
import com.regina.quizisland.ui.components.Txt
import com.regina.quizisland.ui.components.placed
import com.regina.quizisland.ui.components.pressable
import com.regina.quizisland.ui.components.tapArea
import com.regina.quizisland.ui.theme.Nunito
import com.regina.quizisland.ui.theme.Palette

/* The Trophy Room (guide §5.18), a port of TrophyRoomView.swift. */

private fun rounded(size: Dp, weight: FontWeight, color: Color = Color.White) =
    TextStyle(fontFamily = Nunito, fontWeight = weight, fontSize = size.value.sp, color = color)

private val ROOM_BACK = FracRect(0.028f, 0.013f, 0.094f, 0.051f)
private val ROOM_NAME = FracRect(0.283f, 0.044f, 0.362f, 0.054f)
private val ROOM_WON = FracRect(0.375f, 0.193f, 0.250f, 0.032f)
private val CUP_SLOTS = listOf(
    FracRect(0.240f, 0.374f, 0.180f, 0.021f) to FracRect(0.224f, 0.396f, 0.213f, 0.013f),
    FracRect(0.567f, 0.374f, 0.180f, 0.021f) to FracRect(0.553f, 0.396f, 0.208f, 0.013f),
    FracRect(0.240f, 0.574f, 0.180f, 0.021f) to FracRect(0.224f, 0.596f, 0.213f, 0.013f),
    FracRect(0.567f, 0.574f, 0.180f, 0.021f) to FracRect(0.553f, 0.596f, 0.208f, 0.013f),
)
private val CUP_FILL = listOf(
    listOf(Color(0.62f, 0.93f, 0.29f), Color(0.36f, 0.78f, 0.10f)),
    listOf(Color(0.42f, 0.84f, 1.00f), Color(0.13f, 0.62f, 0.95f)),
    listOf(Color(1.00f, 0.82f, 0.33f), Color(0.95f, 0.60f, 0.09f)),
    listOf(Color(1.00f, 0.55f, 0.90f), Color(0.87f, 0.26f, 0.75f)),
)
private val ISLAND_TILES: List<FracRect> = buildList {
    for ((y0, y1) in listOf(0.672f to 0.795f, 0.808f to 0.930f))
        for ((x0, x1) in listOf(0.030f to 0.215f, 0.222f to 0.407f, 0.414f to 0.599f, 0.606f to 0.791f, 0.798f to 0.983f))
            add(FracRect.corners(x0, y0, x1, y1))
}
private val ROW_FACE = listOf(
    listOf(Color(1.00f, 0.95f, 0.62f), Color(0.97f, 0.85f, 0.36f)),
    listOf(Color(0.36f, 0.82f, 0.99f), Color(0.13f, 0.62f, 0.93f)),
    listOf(Color(0.99f, 0.65f, 0.56f), Color(0.94f, 0.38f, 0.33f)),
    listOf(Color(0.82f, 0.55f, 0.98f), Color(0.62f, 0.34f, 0.92f)),
    listOf(Color(0.42f, 0.85f, 0.48f), Color(0.13f, 0.66f, 0.27f)),
    listOf(Color(0.93f, 0.24f, 0.47f), Color(0.78f, 0.07f, 0.31f)),
    listOf(Color(0.20f, 0.55f, 0.90f), Color(0.02f, 0.38f, 0.76f)),
    listOf(Color(0.98f, 0.62f, 0.10f), Color(0.88f, 0.42f, 0.01f)),
    listOf(Color(0.72f, 0.52f, 0.99f), Color(0.52f, 0.28f, 0.90f)),
)
private val RUNG_FACE = listOf(
    listOf(Color(0.72f, 0.48f, 0.25f), Color(0.49f, 0.22f, 0.06f)),
    listOf(Color(0.40f, 0.70f, 0.95f), Color(0.01f, 0.38f, 0.76f)),
    listOf(Color(0.98f, 0.80f, 0.30f), Color(0.76f, 0.46f, 0.04f)),
    listOf(Color(0.66f, 0.42f, 0.95f), Color(0.39f, 0.09f, 0.80f)),
    listOf(Color(0.40f, 0.82f, 0.45f), Color(0.02f, 0.54f, 0.19f)),
)
private val nameGold = Brush.verticalGradient(listOf(Color(1.00f, 0.95f, 0.62f), Color(1.00f, 0.78f, 0.20f), Color(0.93f, 0.55f, 0.06f)))

/** "Done!" when finished, else "{n}/{target} — only {left} more!". */
fun remainingLine(standing: Int, target: Int): String {
    val left = maxOf(0, target - standing)
    return if (left == 0) "Done!" else "$standing/$target — only $left more!"
}

@Composable
fun TrophyRoomScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val progress = app.progress
    val content = app.content
    var openIsland by rememberSaveable { mutableStateOf<Int?>(null) }

    BoxWithConstraints(Modifier.fillMaxSize().background(Palette.trophyWall)) {
        val w = maxWidth
        Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())) {
            PictureBox(R.drawable.trophy_room_scene, 941f / 1672f, w) { pw, ph ->
                val name = progress.playerName
                if (name.isNotEmpty()) {
                    val text = "$name's"
                    OutlinedAnnotated(AnnotatedString(text), text, rounded(w * 0.078f, FontWeight.Black).copy(brush = nameGold),
                        Color(0.36f, 0.16f, 0.05f), maxOf(2.dp, w * 0.007f), Modifier.placed(ROOM_NAME, pw, ph))
                }
                FitText("${progress.trophyCount} of ${content.allAchievements.size} won",
                    rounded(w * 0.034f, FontWeight.ExtraBold, Color(1.00f, 0.93f, 0.78f)), Modifier.placed(ROOM_WON, pw, ph))
                content.grandCups.forEachIndexed { i, cup ->
                    val (num, bar) = CUP_SLOTS[minOf(i, CUP_SLOTS.lastIndex)]
                    val standing = minOf(progress.standing(cup), cup.target)
                    val share = if (cup.target > 0) standing.toFloat() / cup.target else 0f
                    FitText("$standing / ${cup.target}", rounded(w * 0.040f, FontWeight.ExtraBold).copy(
                        shadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 2f), 3f)), Modifier.placed(num, pw, ph))
                    Box(Modifier.placed(bar, pw, ph)) {
                        if (share > 0f) {
                            val barW = maxOf(ph * bar.h, pw * bar.w * share)
                            Box(Modifier.width(barW).fillMaxHeight()
                                .background(Brush.verticalGradient(CUP_FILL[i % CUP_FILL.size]), RoundedCornerShape(50)))
                        }
                    }
                }
                content.islands.take(ISLAND_TILES.size).forEachIndexed { i, island ->
                    Box(Modifier.placed(ISLAND_TILES[i], pw, ph).tapArea { openIsland = island.id })
                }
                Box(Modifier.placed(ROOM_BACK, pw, ph).tapArea { nav.pop() })
            }
            Image(painterResource(R.drawable.trophy_achieve_head), "Achievements", Modifier.width(w),
                contentScale = ContentScale.FillWidth)
            Column(Modifier.width(w).background(Palette.trophyWall).padding(horizontal = w * 0.014f, vertical = w * 0.021f),
                verticalArrangement = Arrangement.spacedBy(w * 0.021f)) {
                content.badges.forEachIndexed { i, award ->
                    AwardCard(award, ROW_FACE[i % ROW_FACE.size], w, progress.hasWon(award), progress.standing(award))
                }
            }
            Image(painterResource(R.drawable.trophy_achieve_foot), null, Modifier.width(w), contentScale = ContentScale.FillWidth)
        }
        // The round brown ✕ with a gold ring, top right.
        Box(
            Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(end = w * 0.028f, top = w * 0.023f)
                .size(w * 0.094f).pressable { nav.pop() }
                .shadow(w * 0.010f, CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0.37f, 0.22f, 0.13f), Color(0.22f, 0.12f, 0.07f))), CircleShape)
                .border(maxOf(2.dp, w * 0.005f), Color(0.85f, 0.65f, 0.30f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Txt("✕", rounded(w * 0.042f, FontWeight.Black)) }

        openIsland?.let { id -> content.island(id)?.let { LadderSheet(it) { openIsland = null } } }
    }
}

@Composable
private fun AwardCard(award: Achievement, face: List<Color>, w: Dp, won: Boolean, standing: Int) {
    val shape = RoundedCornerShape(w * 0.042f)
    val ink = Color(0.13f, 0.09f, 0.25f)
    val share = if (award.target > 0) minOf(1f, standing.toFloat() / award.target) else 0f
    Row(
        Modifier.fillMaxWidth()
            .shadow(w * 0.014f, shape, ambientColor = Color.Black.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = 0.35f))
            .background(Brush.linearGradient(face), shape)
            .border(maxOf(2.dp, w * 0.005f), Color.White.copy(alpha = 0.85f), shape)
            .padding(horizontal = w * 0.022f, vertical = w * 0.016f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(w * 0.018f),
    ) {
        Medal(award.emoji, w)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(w * 0.007f)) {
            FitText(award.title, rounded(w * 0.046f, FontWeight.Black, ink), align = TextAlign.Start)
            FitText(award.detail, rounded(w * 0.030f, FontWeight.SemiBold, Color(0.18f, 0.14f, 0.30f)), align = TextAlign.Start)
            TrackBar(if (won) 1f else share, w)
            FitText(if (won) "Completed!" else remainingLine(standing, award.target),
                rounded(w * 0.032f, FontWeight.ExtraBold, ink), align = TextAlign.Start)
        }
        when {
            won -> Row(
                Modifier.shadow(w * 0.008f, RoundedCornerShape(50))
                    .background(Brush.verticalGradient(listOf(Color(0.40f, 0.86f, 0.40f), Color(0.10f, 0.66f, 0.26f))),
                        RoundedCornerShape(50))
                    .border(maxOf(1.5.dp, w * 0.004f), Color.White, RoundedCornerShape(50))
                    .padding(horizontal = w * 0.024f, vertical = w * 0.014f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(w * 0.010f),
            ) {
                Txt("✓", rounded(w * 0.036f, FontWeight.Black))
                Txt("Done!", rounded(w * 0.034f, FontWeight.ExtraBold))
            }
            award.opensChest -> Image(painterResource(R.drawable.trophy_chest), "Reward chest", Modifier.width(w * 0.115f),
                contentScale = ContentScale.FillWidth)
            else -> Txt("›", rounded(w * 0.070f, FontWeight.Black, Color.White.copy(alpha = 0.9f)).copy(
                shadow = Shadow(Color.Black.copy(alpha = 0.35f), Offset(0f, 2f), 4f)), Modifier.width(w * 0.070f),
                align = TextAlign.Center)
        }
    }
}

@Composable
private fun Medal(emoji: String, w: Dp) {
    Box(
        Modifier.size(w * 0.115f).shadow(w * 0.008f, CircleShape)
            .background(Brush.verticalGradient(listOf(Color(1.00f, 0.91f, 0.48f), Color(0.93f, 0.62f, 0.09f))), CircleShape)
            .background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.75f), Color.Transparent), Offset.Zero, radius = with(androidx.compose.ui.platform.LocalDensity.current) { (w * 0.09f).toPx() }), CircleShape)
            .border(maxOf(2.dp, w * 0.005f), Color.White.copy(alpha = 0.9f), CircleShape),
        contentAlignment = Alignment.Center,
    ) { Txt(emoji, TextStyle(fontSize = (w * 0.055f).value.sp)) }
}

@Composable
private fun TrackBar(share: Float, w: Dp) {
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(w * 0.028f).clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.32f), RoundedCornerShape(50)),
    ) {
        if (share > 0f) {
            Box(Modifier.width(maxOf(maxHeight, maxWidth * share)).fillMaxHeight()
                .background(Brush.verticalGradient(listOf(Color(0.70f, 0.98f, 0.42f), Color(0.32f, 0.80f, 0.16f))),
                    RoundedCornerShape(50)))
        }
        Box(Modifier.fillMaxSize().border(1.5.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(50)))
    }
}

// ------------------------------------------------------------------ an island's ladder

@Composable
private fun LadderSheet(island: Island, onClose: () -> Unit) {
    val app = LocalApp.current
    val progress = app.progress
    BottomSheet(onClose, Brush.verticalGradient(listOf(Color.Black, Color.Black)), fullHeight = true, handle = false) { close ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val w = maxWidth
            IslandBackground(island, Scrim.Trail)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.18f)))
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Column(Modifier.fillMaxWidth().padding(top = w * 0.130f, bottom = w * 0.020f),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(w * 0.020f)) {
                    Image(painterResource(island.badgeRes), island.name,
                        Modifier.size(w * 0.260f).shadow(w * 0.016f, CircleShape).clip(CircleShape)
                            .border(maxOf(3.dp, w * 0.010f),
                                Brush.verticalGradient(listOf(Color(1.00f, 0.91f, 0.48f), Color(0.93f, 0.62f, 0.09f))), CircleShape),
                        contentScale = ContentScale.Crop)
                    OutlinedAnnotated(AnnotatedString(island.name), island.name, rounded(w * 0.084f, FontWeight.Black).copy(brush = nameGold),
                        Color(0.24f, 0.12f, 0.03f), maxOf(2.dp, w * 0.006f), Modifier.padding(horizontal = w * 0.04f))
                    Plank(w, Modifier.padding(horizontal = w * 0.06f)) {
                        FitText("${progress.bestCorrectInIsland(island.id)} of 100 questions right",
                            rounded(w * 0.040f, FontWeight.ExtraBold, Color(0.28f, 0.16f, 0.05f)),
                            Modifier.padding(horizontal = w * 0.055f, vertical = w * 0.020f))
                    }
                    Plank(w) {
                        Txt("EXPLORE  ·  LEARN  ·  GROW", rounded(w * 0.034f, FontWeight.ExtraBold, Color(0.30f, 0.18f, 0.06f)),
                            Modifier.padding(horizontal = w * 0.055f, vertical = w * 0.014f))
                    }
                }
                Column(Modifier.padding(horizontal = w * 0.016f, vertical = w * 0.022f),
                    verticalArrangement = Arrangement.spacedBy(w * 0.022f)) {
                    app.content.ladder(island.id).forEachIndexed { i, award ->
                        AwardCard(award, RUNG_FACE[i % RUNG_FACE.size], w, progress.hasWon(award), progress.standing(award))
                    }
                }
                Plank(w, Modifier.padding(vertical = w * 0.050f)) {
                    Txt("Every Question\nMakes You Stronger!", rounded(w * 0.048f, FontWeight.Black, Color(0.30f, 0.18f, 0.06f)),
                        Modifier.padding(horizontal = w * 0.060f, vertical = w * 0.028f), align = TextAlign.Center)
                }
            }
            Box(
                Modifier.padding(start = w * 0.030f, top = w * 0.020f).size(w * 0.100f).pressable(onClick = close)
                    .shadow(w * 0.010f, CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0.36f, 0.70f, 0.98f), Color(0.13f, 0.46f, 0.88f))), CircleShape)
                    .border(maxOf(2.dp, w * 0.006f), Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Txt("‹", rounded(w * 0.070f, FontWeight.Black)) }
        }
    }
}

@Composable
private fun Plank(w: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(w * 0.030f)
    Box(
        modifier.shadow(w * 0.012f, shape)
            .background(Brush.verticalGradient(listOf(Color(0.99f, 0.95f, 0.84f), Color(0.92f, 0.85f, 0.68f))), shape)
            .border(maxOf(2.dp, w * 0.005f), Color(0.55f, 0.38f, 0.16f), shape),
        contentAlignment = Alignment.Center,
    ) { content() }
}

package com.regina.quizisland.ui.screens

import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.regina.quizisland.R
import com.regina.quizisland.billing.ProStore
import com.regina.quizisland.data.ProMode
import com.regina.quizisland.ui.LocalApp
import com.regina.quizisland.ui.LocalNav
import com.regina.quizisland.ui.Route
import com.regina.quizisland.ui.components.FitText
import com.regina.quizisland.ui.components.OutlinedAnnotated
import com.regina.quizisland.ui.components.StickerGlyph
import com.regina.quizisland.ui.components.Txt
import com.regina.quizisland.ui.components.pressable
import com.regina.quizisland.ui.theme.Nunito

private fun rounded(size: Dp, weight: FontWeight, color: Color = Color.White) =
    TextStyle(fontFamily = Nunito, fontWeight = weight, fontSize = size.value.sp, color = color)

/** Sticker book: pages 1–5 are free, 6–25 open with Pro. */
object BookPages {
    const val TOTAL = 25
    const val FREE = 5
    const val LOCKED_RANGE = "${FREE + 1}–$TOTAL"
}

/** A full-bleed painted backdrop with a scrolling column on top, sized by the screen width. */
@Composable
private fun PaintedPage(background: Int, content: @Composable androidx.compose.foundation.layout.BoxScope.(w: Dp) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Image(painterResource(background), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        content(maxWidth)
    }
}

/** The glossy highlight band across the top of a capsule button. */
private fun Modifier.gloss(w: Dp, top: Float, bottom: Float, inset: Float, strength: Float): Modifier = drawBehind {
    val t = w.toPx() * top
    val b = w.toPx() * bottom
    val i = w.toPx() * inset
    val hh = (size.height - t - b).coerceAtLeast(0f)
    drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = strength), Color.White.copy(alpha = 0.02f)),
        startY = t, endY = t + hh), Offset(i, t), Size(size.width - i * 2, hh), CornerRadius(hh / 2))
}

// ------------------------------------------------------------------ Pro Unlock (guide §5.10)

private object Unlock {
    val ink = Color(0.09f, 0.11f, 0.42f)
    val card = Color(1.00f, 0.99f, 0.96f)
    val gold = Color(1.00f, 0.82f, 0.28f)
    val goldPale = Color(1.00f, 0.95f, 0.70f)
    val goldDeep = Color(0.85f, 0.56f, 0.10f)
    val blueInk = Color(0.10f, 0.38f, 0.92f)
    val purpleInk = Color(0.52f, 0.22f, 0.94f)

    fun icon(mode: ProMode): Int? = when (mode) {
        ProMode.TimedChallenge -> R.drawable.pro_mode_timed
        ProMode.LightningRound -> R.drawable.pro_mode_lightning
        ProMode.PerfectRun -> R.drawable.pro_mode_perfect
        ProMode.GemsRush -> R.drawable.pro_mode_gem
        ProMode.CategoryMaster -> R.drawable.pro_mode_category
        ProMode.DailyChallenge -> null
    }

    fun face(mode: ProMode): List<Color> = when (mode) {
        ProMode.TimedChallenge -> listOf(Color(0.24f, 0.68f, 1.00f), Color(0.03f, 0.45f, 0.95f))
        ProMode.LightningRound -> listOf(Color(1.00f, 0.85f, 0.29f), Color(0.97f, 0.68f, 0.08f))
        ProMode.PerfectRun -> listOf(Color(0.36f, 0.86f, 0.42f), Color(0.08f, 0.70f, 0.29f))
        ProMode.GemsRush -> listOf(Color(0.98f, 0.38f, 0.78f), Color(0.88f, 0.12f, 0.63f))
        ProMode.CategoryMaster -> listOf(Color(0.70f, 0.42f, 1.00f), Color(0.52f, 0.22f, 0.94f))
        ProMode.DailyChallenge -> listOf(Color(0.60f, 0.60f, 0.70f), Color(0.40f, 0.40f, 0.52f))
    }
}

@Composable
fun ProUnlockScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    // Bought on the Plans page: this page has done its job.
    LaunchedEffect(app.progress.proActive) { if (app.progress.proActive) nav.pop() }
    val categories = app.content.stickerCategories
    val cuteSample = categories.mapNotNull { it.cute.firstOrNull() }.take(4)
    val epicSample = categories.mapNotNull { it.epic.firstOrNull() }.takeLast(3)

    PaintedPage(R.drawable.pro_info_bg) { w ->
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = w * 0.025f).padding(bottom = w * 0.03f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(w * 0.014f),
        ) {
            Image(painterResource(R.drawable.pro_info_header), "Pro Challenges",
                Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
            Box(Modifier.fillMaxWidth()) {
                // The "Pro includes" tab sits astride the top edge of the challenge card.
                Column(Modifier.padding(top = w * 0.66f * 84f / 614f - w * 0.030f)) {
                    ChallengeCard(w)
                }
                Image(painterResource(R.drawable.pro_info_tab), "Pro includes",
                    Modifier.width(w * 0.66f).align(Alignment.TopCenter), contentScale = ContentScale.FillWidth)
            }
            StickerCard(w, categories.size, cuteSample, epicSample)
            Row(Modifier.padding(top = w * 0.006f), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(w * 0.020f)) {
                Txt("⭐️", TextStyle(fontSize = (w * 0.042f).value.sp))
                val line = "Play more. Collect more. Unlock more fun!"
                OutlinedAnnotated(AnnotatedString(line), line, rounded(w * 0.040f, FontWeight.Black),
                    Color(0.10f, 0.20f, 0.45f), maxOf(1.dp, w * 0.004f), Modifier.weight(1f, fill = false))
                Txt("⭐️", TextStyle(fontSize = (w * 0.042f).value.sp))
            }
            UnlockButton(w) { nav.push(Route.Plans) }
            Txt("Not now", rounded(w * 0.042f, FontWeight.Bold, Color.White.copy(alpha = 0.92f)).copy(
                textDecoration = TextDecoration.Underline, shadow = Shadow(Color.Black.copy(alpha = 0.5f), Offset(0f, 2f), 6f)),
                Modifier.pressable { nav.pop() }.padding(vertical = w * 0.014f))
        }
    }
}

@Composable
private fun UnlockPanel(w: Dp, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(w * 0.055f)
    Column(
        Modifier.fillMaxWidth()
            .shadow(w * 0.022f, shape, ambientColor = Color.Black.copy(alpha = 0.26f), spotColor = Color.Black.copy(alpha = 0.26f))
            .background(Unlock.card, shape)
            .border(w * 0.011f, Brush.linearGradient(listOf(Unlock.goldPale, Unlock.gold, Unlock.goldDeep)), shape)
            .padding(w * 0.024f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(w * 0.012f),
    ) { content() }
}

@Composable
private fun GoldTitle(w: Dp, text: String, size: Float, modifier: Modifier = Modifier) {
    OutlinedAnnotated(AnnotatedString(text), text,
        rounded(w * size, FontWeight.Black).copy(brush = Brush.verticalGradient(listOf(Color.White, Unlock.goldPale, Unlock.gold))),
        Unlock.ink, maxOf(1.5.dp, w * 0.005f), modifier)
}

@Composable
private fun ChallengeCard(w: Dp) {
    val modes = ProMode.proModes
    UnlockPanel(w) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(w * 0.022f)) {
            Image(painterResource(R.drawable.pro_info_bolt), null, Modifier.width(w * 0.125f), contentScale = ContentScale.FillWidth)
            GoldTitle(w, "All ${modes.size} Pro Challenges", 0.068f, Modifier.weight(1f, fill = false))
        }
        Column(Modifier.padding(top = w * 0.010f), verticalArrangement = Arrangement.spacedBy(w * 0.020f)) {
            modes.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(w * 0.018f)) {
                    row.forEach { ModePill(w, it, Modifier.weight(1f).fillMaxHeight()) }
                    // Keep pills the same width on a short last row, as the iOS rows of three do not.
                }
            }
        }
    }
}

@Composable
private fun ModePill(w: Dp, mode: ProMode, modifier: Modifier) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .shadow(w * 0.012f, shape, ambientColor = Color.Black.copy(alpha = 0.22f), spotColor = Color.Black.copy(alpha = 0.22f))
            .background(Brush.verticalGradient(Unlock.face(mode)), shape)
            .gloss(w, 0.008f, 0.038f, 0.012f, 0.40f)
            .border(2.dp, Color.White.copy(alpha = 0.85f), shape)
            .padding(horizontal = w * 0.018f, vertical = w * 0.012f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(w * 0.014f, Alignment.CenterHorizontally),
    ) {
        Unlock.icon(mode)?.let { Image(painterResource(it), null, Modifier.size(w * 0.060f), contentScale = ContentScale.Fit) }
        FitText(mode.title, rounded(w * 0.038f, FontWeight.Black).copy(
            shadow = Shadow(Color.Black.copy(alpha = 0.35f), Offset(0f, 2f), 2f)), maxLines = 2, minScale = 0.6f,
            modifier = Modifier.weight(1f, fill = false))
    }
}

@Composable
private fun StickerCard(w: Dp, collections: Int, cute: List<com.regina.quizisland.data.Sticker>,
                        epic: List<com.regina.quizisland.data.Sticker>) {
    UnlockPanel(w) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(w * 0.022f)) {
            Image(painterResource(R.drawable.pro_info_palette), null, Modifier.width(w * 0.135f), contentScale = ContentScale.FillWidth)
            GoldTitle(w, "Every Sticker Unlocked", 0.064f, Modifier.weight(1f, fill = false))
        }
        val title = buildAnnotatedString {
            withStyle(SpanStyle(color = Unlock.blueInk)) { append("Cute Collection") }
            withStyle(SpanStyle(color = Unlock.ink)) { append(" + ") }
            withStyle(SpanStyle(color = Unlock.purpleInk)) { append("Epic Collection") }
        }
        FitAnnotated(title, rounded(w * 0.046f, FontWeight.Black))
        FitText("All $collections collections available with gems you earn",
            rounded(w * 0.036f, FontWeight.SemiBold, Unlock.ink.copy(alpha = 0.85f)), minScale = 0.6f)
        Row(
            Modifier.padding(top = w * 0.004f).background(Unlock.blueInk.copy(alpha = 0.10f), RoundedCornerShape(50))
                .padding(horizontal = w * 0.026f, vertical = w * 0.012f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(w * 0.014f),
        ) {
            Txt("📘", TextStyle(fontSize = (w * 0.036f).value.sp))
            FitText("Sticker book pages ${BookPages.LOCKED_RANGE} unlock — all ${BookPages.TOTAL} yours to fill",
                rounded(w * 0.034f, FontWeight.Bold, Unlock.blueInk), minScale = 0.55f)
        }
        Row(Modifier.fillMaxWidth().padding(top = w * 0.010f), horizontalArrangement = Arrangement.spacedBy(w * 0.008f),
            verticalAlignment = Alignment.CenterVertically) {
            cute.forEach { StickerGlyph(it, w * 0.100f) }
            Spacer(Modifier.weight(1f).widthIn(min = w * 0.010f))
            epic.forEach { StickerGlyph(it, w * 0.100f) }
        }
        Row(Modifier.fillMaxWidth().padding(top = w * 0.004f), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.pro_info_cute_label), "Cute collection", Modifier.width(w * 0.33f),
                contentScale = ContentScale.FillWidth)
            Spacer(Modifier.weight(1f))
            Image(painterResource(R.drawable.pro_info_epic_label), "Epic collection", Modifier.width(w * 0.33f),
                contentScale = ContentScale.FillWidth)
        }
    }
}

@Composable
private fun FitAnnotated(text: AnnotatedString, style: TextStyle) {
    val max = style.fontSize
    androidx.compose.foundation.text.BasicText(text, style = style.copy(textAlign = TextAlign.Center), maxLines = 1,
        autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased((max.value * 0.6f).sp, max, 0.5.sp))
}

@Composable
private fun UnlockButton(w: Dp, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier.fillMaxWidth().padding(top = w * 0.010f).pressable(onClick = onClick)
            .shadow(w * 0.045f, shape, ambientColor = Unlock.gold, spotColor = Unlock.gold)
            .background(Brush.verticalGradient(listOf(Color(1.00f, 0.85f, 0.30f), Color(0.97f, 0.62f, 0.09f))), shape)
            .gloss(w, 0.012f, 0.062f, 0.018f, 0.55f)
            .border(w * 0.010f, Unlock.goldPale, shape)
            .padding(vertical = w * 0.036f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(w * 0.025f, Alignment.CenterHorizontally),
    ) {
        val shadow = Shadow(Unlock.goldDeep.copy(alpha = 0.9f), Offset(0f, 4f), 2f)
        Txt("👑", TextStyle(fontSize = (w * 0.054f).value.sp))
        FitText("Unlock Pro", rounded(w * 0.070f, FontWeight.Black).copy(shadow = shadow), minScale = 0.6f)
    }
}

// ------------------------------------------------------------------ Plans (guide §5.11)

private object Plans {
    val ink = Color(0.13f, 0.10f, 0.40f)
    val inkSoft = Color(0.33f, 0.33f, 0.55f)
    val cardBlue = Color(0.90f, 0.96f, 1.00f)
    val pickPurple = Color(0.42f, 0.35f, 0.93f)
    val gold = Color(1.00f, 0.82f, 0.30f)
    val cream = Color(1.00f, 0.96f, 0.82f)
    val magenta = Color(0.92f, 0.15f, 0.62f)

    /** Google Play's own terms stand in for Apple's standard EULA. */
    const val TERMS = "https://play.google.com/about/play-terms/"
    const val PRIVACY = "https://regina3579.github.io/quizisland-support/privacy.html"
}

private data class Perk(val icon: Int, val title: String, val detail: String)

@Composable
fun PlansScreen() {
    val app = LocalApp.current
    val nav = LocalNav.current
    val activity = LocalActivity.current
    val context = LocalContext.current
    val store = app.proStore
    LaunchedEffect(Unit) { store.refresh() }
    LaunchedEffect(app.progress.proActive) { if (app.progress.proActive) nav.pop() }
    val perks = listOf(
        Perk(R.drawable.pro_plan_trophy, "All ${ProMode.proModes.size}\nPro Challenges",
            "Timed, Lightning, Perfect Run, Gems Rush & more!"),
        Perk(R.drawable.pro_plan_stickers, "All ${app.content.allStickers.size}\nStickers",
            "Plus all ${BookPages.TOTAL} sticker book pages to fill!"),
        Perk(R.drawable.pro_plan_chest, "Extra\nRewards", "More gems from every Pro round you play!"),
        Perk(R.drawable.pro_plan_globe, "New Content\nFirst", "Be the first to play new adventures and updates!"),
    )
    fun open(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
    }

    PaintedPage(R.drawable.pro_plans_bg) { w ->
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = w * 0.028f).padding(bottom = w * 0.06f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(w * 0.024f),
        ) {
            Image(painterResource(R.drawable.pro_plans_header), "Unlock Pro", Modifier.fillMaxWidth(),
                contentScale = ContentScale.FillWidth)
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(w * 0.016f)) {
                perks.forEach { PerkCard(w, it, Modifier.weight(1f).fillMaxHeight()) }
            }
            ProStore.Plan.entries.forEach { PlanRow(w, store, it) }
            BuyButton(w, store) { activity?.let { store.buy(it) } }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(w * 0.02f)) {
                Trust(w, "🛡️", "Safe & Secure\nPayment", Modifier.weight(1f))
                Trust(w, "💗", "Cancel\nAnytime", Modifier.weight(1f))
                Trust(w, "👨‍👩‍👧", "Loved by\nParents & Kids", Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(w * 0.022f)) {
                LinkText(w, "Terms of Use") { open(Plans.TERMS) }
                Txt("|", rounded(w * 0.034f, FontWeight.SemiBold, Color.White.copy(alpha = 0.5f)))
                LinkText(w, "Privacy Policy") { open(Plans.PRIVACY) }
                Txt("|", rounded(w * 0.034f, FontWeight.SemiBold, Color.White.copy(alpha = 0.5f)))
                LinkText(w, "Restore Purchases") { store.restore() }
            }
            Txt("Same curious mind. A brighter tomorrow! 💗",
                rounded(w * 0.034f, FontWeight.SemiBold, Color.White.copy(alpha = 0.85f)), align = TextAlign.Center)
        }
        Box(
            Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(end = w * 0.035f, top = w * 0.02f)
                .size(w * 0.105f).pressable { nav.pop() }
                .background(Color.Black.copy(alpha = 0.35f), CircleShape)
                .border(2.dp, Color.White.copy(alpha = 0.75f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Txt("✕", rounded(w * 0.045f, FontWeight.Black)) }
    }

    store.notice?.let { message ->
        AlertDialog(
            onDismissRequest = { store.notice = null },
            confirmButton = { TextButton(onClick = { store.notice = null }) { Text("OK") } },
            title = { Text("Quiz Island Pro") },
            text = { Text(message) },
        )
    }
}

@Composable
private fun PerkCard(w: Dp, p: Perk, modifier: Modifier) {
    val shape = RoundedCornerShape(w * 0.045f)
    Column(
        modifier.shadow(w * 0.02f, shape, ambientColor = Color.Black.copy(alpha = 0.28f), spotColor = Color.Black.copy(alpha = 0.28f))
            .background(Plans.cardBlue, shape).border(2.dp, Color.White.copy(alpha = 0.85f), shape)
            .padding(vertical = w * 0.020f, horizontal = w * 0.010f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(w * 0.012f),
    ) {
        Image(painterResource(p.icon), null, Modifier.height(w * 0.095f), contentScale = ContentScale.FillHeight)
        FitText(p.title, rounded(w * 0.034f, FontWeight.Black, Plans.ink), maxLines = 2, minScale = 0.6f)
        Txt(p.detail, rounded(w * 0.026f, FontWeight.SemiBold, Color(0.16f, 0.30f, 0.62f)), align = TextAlign.Center,
            maxLines = 4)
    }
}

@Composable
private fun PlanRow(w: Dp, store: ProStore, plan: ProStore.Plan) {
    val picked = store.selected == plan
    val best = plan == ProStore.Plan.Yearly
    val shape = RoundedCornerShape(w * 0.055f)
    Box(Modifier.fillMaxWidth().padding(top = if (best) w * 0.022f else 0.dp)) {
        Row(
            Modifier.fillMaxWidth().pressable { store.selected = plan }
                .shadow(w * 0.022f, shape, ambientColor = Color.Black.copy(alpha = 0.3f), spotColor = Color.Black.copy(alpha = 0.3f))
                .background(if (best) Plans.cream else Color.White.copy(alpha = 0.97f), shape)
                .border(if (best) w * 0.010f else 2.dp, if (best) Plans.gold else Color.White.copy(alpha = 0.9f), shape)
                .padding(horizontal = w * 0.032f, vertical = w * 0.028f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(w * 0.030f),
        ) {
            PickTick(w, picked)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(w * 0.004f)) {
                Txt(plan.title, rounded(w * 0.058f, FontWeight.Black, Plans.ink))
                val price = buildAnnotatedString {
                    withStyle(SpanStyle(fontSize = (w * 0.058f).value.sp, fontWeight = FontWeight.Black)) { append(store.price(plan)) }
                    withStyle(SpanStyle(fontSize = (w * 0.046f).value.sp, fontWeight = FontWeight.Bold)) { append(" " + plan.period) }
                }
                androidx.compose.foundation.text.BasicText(price, style = rounded(w * 0.058f, FontWeight.Black, Plans.ink), maxLines = 1,
                    autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased((w * 0.035f).value.sp, (w * 0.058f).value.sp, 0.5.sp))
                Txt("Cancel anytime", rounded(w * 0.032f, FontWeight.SemiBold, Plans.inkSoft))
            }
            SideChip(w, store, plan)
        }
        if (best) {
            Image(painterResource(R.drawable.pro_plan_best_value), "Best value",
                Modifier.width(w * 0.28f).align(Alignment.TopCenter).offset(y = -w * 0.030f), contentScale = ContentScale.FillWidth)
        }
    }
}

@Composable
private fun PickTick(w: Dp, on: Boolean) {
    Box(
        Modifier.size(w * 0.078f)
            .background(if (on) Brush.verticalGradient(listOf(Plans.pickPurple, Color(0.30f, 0.22f, 0.85f)))
            else Brush.verticalGradient(listOf(Color.White, Color.White)), CircleShape)
            .then(if (on) Modifier else Modifier.border(2.5.dp, Color(0.80f, 0.80f, 0.88f), CircleShape)),
        contentAlignment = Alignment.Center,
    ) { if (on) Txt("✓", rounded(w * 0.045f, FontWeight.Black)) }
}

@Composable
private fun SideChip(w: Dp, store: ProStore, plan: ProStore.Plan) {
    val monthly = plan == ProStore.Plan.Monthly
    Row(
        Modifier.widthIn(max = w * 0.40f)
            .background(if (monthly) Color(0.93f, 0.92f, 1.00f) else Color(1.00f, 0.98f, 0.90f), RoundedCornerShape(w * 0.035f))
            .padding(horizontal = w * 0.022f, vertical = w * 0.018f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(w * 0.016f),
    ) {
        val note = rounded(w * 0.032f, FontWeight.SemiBold, Plans.ink)
        Column(Modifier.weight(1f, fill = false)) {
            if (monthly) {
                FitText("Great\nfor a short\nadventure!", note, maxLines = 3, minScale = 0.65f, align = TextAlign.Start)
            } else {
                val (perMonth, saved) = store.yearlyBreakdown
                FitText("That's only\n$perMonth / month!", note, maxLines = 3, minScale = 0.65f, align = TextAlign.Start)
                if (saved > 0) FitText("Save $saved%", rounded(w * 0.036f, FontWeight.Black, Plans.magenta),
                    minScale = 0.65f, align = TextAlign.Start)
            }
        }
        Image(painterResource(if (monthly) R.drawable.pro_plan_pad else R.drawable.pro_plan_coins), null,
            Modifier.width(w * 0.078f), contentScale = ContentScale.FillWidth)
    }
}

@Composable
private fun BuyButton(w: Dp, store: ProStore, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    val ready = store.canPurchase
    val enabled = !store.working && !store.loading
    Row(
        Modifier.fillMaxWidth().padding(top = w * 0.012f).alpha(if (store.working) 0.6f else 1f)
            .pressable(enabled = enabled, onClick = onClick)
            .shadow(w * 0.04f, shape, ambientColor = (if (ready) Color.Green else Color.Black).copy(alpha = 0.5f),
                spotColor = (if (ready) Color.Green else Color.Black).copy(alpha = 0.5f))
            .background(Brush.verticalGradient(
                if (ready) listOf(Color(0.54f, 0.86f, 0.20f), Color(0.24f, 0.66f, 0.13f))
                else listOf(Color(0.55f, 0.55f, 0.62f), Color(0.36f, 0.36f, 0.44f))), shape)
            .gloss(w, 0.012f, 0.062f, 0.018f, 0.40f)
            .border(w * 0.009f, Plans.gold, shape)
            .padding(vertical = w * 0.038f, horizontal = w * 0.04f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(w * 0.025f, Alignment.CenterHorizontally),
    ) {
        val shadow = Shadow(Color.Black.copy(alpha = 0.35f), Offset(0f, 3f), 2f)
        FitText(if (ready) "Start Your Pro Adventure" else "Subscriptions not set up yet",
            rounded(w * 0.058f, FontWeight.Black).copy(shadow = shadow), Modifier.weight(1f, fill = false), minScale = 0.5f)
        Txt("→", rounded(w * 0.058f, FontWeight.Black).copy(shadow = shadow))
    }
}

@Composable
private fun Trust(w: Dp, icon: String, text: String, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(w * 0.014f)) {
        Txt(icon, TextStyle(fontSize = (w * 0.050f).value.sp))
        FitText(text, rounded(w * 0.030f, FontWeight.SemiBold), maxLines = 2, minScale = 0.7f, align = TextAlign.Start)
    }
}

@Composable
private fun LinkText(w: Dp, text: String, onClick: () -> Unit) {
    FitText(text, rounded(w * 0.031f, FontWeight.SemiBold, Color.White.copy(alpha = 0.92f))
        .copy(textDecoration = TextDecoration.Underline), Modifier.pressable(onClick = onClick), minScale = 0.6f)
}

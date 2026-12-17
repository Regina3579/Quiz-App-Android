package com.regina.quizisland.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.regina.quizisland.audio.Haptics
import com.regina.quizisland.data.GameProgress
import com.regina.quizisland.ui.LocalApp
import com.regina.quizisland.ui.LocalNav
import com.regina.quizisland.ui.StoreLinks
import com.regina.quizisland.ui.components.Txt
import com.regina.quizisland.ui.components.consumeTaps
import com.regina.quizisland.ui.components.pressable
import com.regina.quizisland.ui.components.tapArea
import com.regina.quizisland.ui.theme.Palette
import com.regina.quizisland.ui.theme.Type
import kotlinx.coroutines.delay

/** Name Entry (guide §5.1): first launch, and from the map's greeting. */
@Composable
fun NameEntryScreen(editing: Boolean) {
    val app = LocalApp.current
    val nav = LocalNav.current
    val view = LocalView.current
    var typed by remember { mutableStateOf(app.progress.playerName) }
    val trimmed = typed.trim()
    val canContinue = trimmed.isNotEmpty()
    val focus = remember { FocusRequester() }
    val wave = remember { Animatable(0.5f) }
    val fade = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        fade.animateTo(1f, tween(400))
    }
    LaunchedEffect(Unit) { wave.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 160f)) }
    LaunchedEffect(Unit) {
        delay(450)
        runCatching { focus.requestFocus() }
    }

    fun save() {
        if (!canContinue) return
        Haptics.success(view)
        app.progress.setName(trimmed)
        nav.pop()
    }

    Box(Modifier.fillMaxSize().background(Palette.homeBackground).consumeTaps()) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(vertical = 30.dp).alpha(fade.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterVertically),
        ) {
            Spacer(Modifier.padding(top = 40.dp))
            Txt("👋", TextStyle(fontSize = 72.sp), Modifier.scale(wave.value))
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Txt(if (editing) "Change your name" else "Welcome, explorer!", Type.display(28f), align = TextAlign.Center)
                Txt("What should we call you?", Type.medium(16f, Palette.inkSoft))
            }
            BasicTextField(
                value = typed,
                onValueChange = { typed = it.take(GameProgress.NAME_MAX) },
                singleLine = true,
                textStyle = Type.bold(22f).copy(textAlign = TextAlign.Center),
                cursorBrush = SolidColor(Palette.ink),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, autoCorrectEnabled = false,
                    imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { save() }),
                modifier = Modifier.padding(horizontal = 30.dp).fillMaxWidth().focusRequester(focus),
                decorationBox = { inner ->
                    Box(
                        Modifier.shadow(6.dp, RoundedCornerShape(20.dp)).background(Color.White, RoundedCornerShape(20.dp))
                            .border(2.dp, Palette.gemPink.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                            .padding(vertical = 16.dp, horizontal = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (typed.isEmpty()) Txt("Your name", Type.bold(22f, Palette.inkSoft.copy(alpha = 0.6f)))
                        inner()
                    }
                },
            )
            Row(
                Modifier.padding(horizontal = 30.dp).fillMaxWidth()
                    .shadow(if (canContinue) 8.dp else 0.dp, RoundedCornerShape(22.dp))
                    .background(if (canContinue) Palette.nextButton else SolidColor(Color.Gray.copy(alpha = 0.4f)),
                        RoundedCornerShape(22.dp))
                    .pressable(enabled = canContinue) { save() }
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Txt(if (editing) "Save" else "Let's Go!", Type.bold(19f, Color.White))
                Txt("➜", Type.bold(20f, Color.White))
            }
            if (editing) Txt("Cancel", Type.bold(15f, Palette.inkSoft), Modifier.tapArea { nav.pop() })
            Spacer(Modifier.padding(bottom = 40.dp))
        }
    }
}

private val SheetInk = Color(0xFF4C2B0D)

/** Settings sheet (guide §5.19): sound, plus help and sharing. Changes apply at once. */
@Composable
fun SettingsSheet(onClose: () -> Unit, onReplayTour: () -> Unit) {
    val app = LocalApp.current
    val context = LocalContext.current
    val settings = app.audioSettings
    /** Rate or Share, waiting for the grown-up check. */
    var gated by remember { mutableStateOf<GatedAction?>(null) }
    BackHandler(enabled = gated == null, onBack = onClose)
    val slide = remember { Animatable(1f) }
    LaunchedEffect(Unit) { slide.animateTo(0f, spring(dampingRatio = 0.9f, stiffness = 400f)) }

    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f * (1 - slide.value))).tapArea(onClick = onClose),
        contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth()
                .graphicsSlide(slide.value)
                .consumeTaps()
                .background(Brush.verticalGradient(listOf(Color(0xFFFCF0CC), Color(0xFFF2DBA8))),
                    RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Txt("⚙️", TextStyle(fontSize = 42.sp))
                Txt("Settings", Type.display(28f, SheetInk))
            }
            SectionLabel("Sound")
            ToggleRow("🎵", "Music", "A gentle tune while you play", settings.musicOn) {
                settings.updateMusicOn(it); app.music.applySettings()
            }
            ToggleRow("🔔", "Sound Effects", "Chimes, page turns and taps", settings.effectsOn) {
                settings.updateEffectsOn(it)
            }
            if (settings.musicOn) {
                Column(Modifier.sheetCard().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Txt("🔉", TextStyle(fontSize = 19.sp))
                        Txt("How loud", Type.bold(16f, SheetInk), Modifier.weight(1f))
                        Txt("${(settings.musicVolume * 100).toInt()}%", Type.bold(15f, SheetInk))
                    }
                    Slider(
                        value = settings.musicVolume,
                        onValueChange = { settings.updateMusicVolume(it); app.music.applySettings() },
                        valueRange = 0.1f..1f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFFD98C33),
                            inactiveTrackColor = Color(0xFFD98C33).copy(alpha = 0.25f)),
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.45f), RoundedCornerShape(16.dp)).padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Txt("💡", TextStyle(fontSize = 15.sp))
                Txt("The music always sits well under the questions, and drops back on its own whenever anything is being read aloud.",
                    Type.medium(13f, SheetInk.copy(alpha = 0.8f)))
            }
            SectionLabel("Help & Share")
            ActionRow("🗺️", "Replay the Tour", "See how everything works again", onReplayTour)
            ActionRow("⭐", "Rate Quiz Island", "Tell us what you think on Google Play") { gated = GatedAction.Rate }
            ActionRow("💌", "Share Quiz Island", "Send the game to family and friends") { gated = GatedAction.Share }
            Box(
                Modifier.padding(top = 4.dp).fillMaxWidth().shadow(6.dp, RoundedCornerShape(20.dp))
                    .background(Color(0xFF997038), RoundedCornerShape(20.dp))
                    .pressable(onClick = onClose).padding(vertical = 15.dp),
                contentAlignment = Alignment.Center,
            ) { Txt("Done", Type.bold(18f, Color.White)) }
        }
        gated?.let { action ->
            GrownUpGate(
                reason = when (action) {
                    GatedAction.Rate -> "This opens Google Play so a grown-up can rate the game. Please answer to continue."
                    GatedAction.Share -> "This opens the share menu so a grown-up can send the game. Please answer to continue."
                },
                onPass = {
                    gated = null
                    when (action) {
                        GatedAction.Rate -> StoreLinks.openStorePage(context)
                        GatedAction.Share -> StoreLinks.shareApp(context)
                    }
                },
                onClose = { gated = null },
            )
        }
    }
}

private enum class GatedAction { Rate, Share }

@Composable
private fun SectionLabel(text: String) {
    Txt(text.uppercase(), Type.bold(13f, SheetInk.copy(alpha = 0.6f)), Modifier.padding(start = 6.dp, top = 2.dp))
}

@Composable
private fun ActionRow(icon: String, title: String, detail: String, onClick: () -> Unit) {
    Row(Modifier.pressable(onClick = onClick).sheetCard().padding(15.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)) {
        Txt(icon, TextStyle(fontSize = 27.sp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Txt(title, Type.bold(18f, SheetInk))
            Txt(detail, Type.medium(13f, SheetInk.copy(alpha = 0.7f)))
        }
        Txt("›", Type.bold(26f, SheetInk.copy(alpha = 0.5f)))
    }
}

private fun Modifier.sheetCard(): Modifier = fillMaxWidth()
        .background(Color.White.copy(alpha = 0.75f), RoundedCornerShape(18.dp))
        .border(1.5.dp, Color(0xFFB88C47), RoundedCornerShape(18.dp))

@Composable
private fun ToggleRow(icon: String, title: String, detail: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.sheetCard().padding(15.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)) {
        Txt(icon, TextStyle(fontSize = 27.sp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Txt(title, Type.bold(18f, SheetInk))
            Txt(detail, Type.medium(13f, SheetInk.copy(alpha = 0.7f)))
        }
        Switch(on, onChange, colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF5CB366),
            checkedThumbColor = Color.White, uncheckedThumbColor = Color.White,
            uncheckedTrackColor = Color.Gray.copy(alpha = 0.35f), uncheckedBorderColor = Color.Transparent))
    }
}

/** Slides a sheet up from the bottom: 1 = hidden, 0 = in place. */
fun Modifier.graphicsSlide(fraction: Float): Modifier =
    this.graphicsLayer { translationY = size.height * fraction }

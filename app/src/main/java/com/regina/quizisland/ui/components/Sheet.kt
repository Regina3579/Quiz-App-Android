package com.regina.quizisland.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * A card that slides up from the bottom over a dim, like an iOS `.sheet`.
 * Tapping the dim or Back closes it. [fullHeight] makes it a large sheet that
 * stops just below the status bar; otherwise it is as tall as its content.
 */
@Composable
fun BottomSheet(
    onClose: () -> Unit,
    background: Brush,
    fullHeight: Boolean = false,
    limit: Dp = Dp.Unspecified,
    handle: Boolean = true,
    /** Receives a `close` that slides the sheet away before [onClose] runs. */
    content: @Composable (close: () -> Unit) -> Unit,
) {
    val slide = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    fun close() {
        scope.launch {
            slide.animateTo(1f, spring(dampingRatio = 1f, stiffness = 900f))
            onClose()
        }
    }
    BackHandler { close() }
    LaunchedEffect(Unit) { slide.animateTo(0f, spring(dampingRatio = 0.9f, stiffness = 420f)) }
    val shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f * (1 - slide.value))).tapArea { close() },
        contentAlignment = Alignment.BottomCenter,
    ) {
        val cap = if (fullHeight) maxHeight * 0.94f else maxHeight * 0.9f
        Column(
            Modifier.fillMaxWidth()
                .heightIn(max = if (limit != Dp.Unspecified) minOf(limit, cap) else cap)
                .then(if (fullHeight) Modifier.fillMaxSize() else Modifier)
                .graphicsLayer { translationY = size.height * slide.value }
                .consumeTaps()
                .clip(shape)
                .background(background, shape)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Grab handle.
            if (handle) Box(Modifier.padding(top = 8.dp).size(36.dp, 5.dp).background(Color.Black.copy(alpha = 0.18f), RoundedCornerShape(50)))
            content { close() }
        }
    }
}

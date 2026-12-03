package com.regina.quizisland.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.regina.quizisland.R
import com.regina.quizisland.audio.Haptics
import com.regina.quizisland.ui.theme.Palette

// ------------------------------------------------------------------ placing on art

/** (x, y, width, height) as fractions of a picture (0..1). */
data class FracRect(val x: Float, val y: Float, val w: Float, val h: Float) {
    companion object {
        /** From two corners: (x1, y1) – (x2, y2). */
        fun corners(x1: Float, y1: Float, x2: Float, y2: Float) = FracRect(x1, y1, x2 - x1, y2 - y1)
        /** A box of size (w, h) centred on (cx, cy). */
        fun centred(cx: Float, cy: Float, w: Float, h: Float) = FracRect(cx - w / 2, cy - h / 2, w, h)
    }
}

/** Places a live element at a fraction of the picture (port guide §4.1). */
fun Modifier.placed(rect: FracRect, picW: Dp, picH: Dp): Modifier =
    this.offset(x = picW * rect.x, y = picH * rect.y).size(width = picW * rect.w, height = picH * rect.h)

/**
 * A painted picture shown whole at [width], with live pieces placed on it.
 * The lambda receives the picture's size in dp.
 */
@Composable
fun PictureBox(
    res: Int,
    aspect: Float,
    width: Dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(picW: Dp, picH: Dp) -> Unit = { _, _ -> },
) {
    val h = width / aspect
    Box(modifier.size(width, h)) {
        Image(painterResource(res), null, Modifier.size(width, h), contentScale = ContentScale.Fit)
        content(width, h)
    }
}

// ------------------------------------------------------------------ press effect

/** Every button: scales to 0.96 while pressed, springs back, light haptic on tap. */
fun Modifier.pressable(enabled: Boolean = true, haptic: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) 0.96f else 1f,
        spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow), label = "press")
    val view = LocalView.current
    this
        .scale(scale)
        .clickable(source, indication = null, enabled = enabled) {
            if (haptic) Haptics.tap(view)
            onClick()
        }
}

/** A plain tap area with no visual change (used over painted buttons). */
fun Modifier.tapArea(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val view = LocalView.current
    clickable(remember { MutableInteractionSource() }, indication = null, enabled = enabled) {
        Haptics.tap(view)
        onClick()
    }
}

/** Swallows taps so a card does not close when its own body is tapped. */
fun Modifier.consumeTaps(): Modifier = composed {
    clickable(remember { MutableInteractionSource() }, indication = null) {}
}

// ------------------------------------------------------------------ text

/**
 * Text that shrinks to fit its box (iOS minimumScaleFactor), optionally with
 * an outline drawn underneath (iOS draws the string 8 times; a stroke is the
 * Compose equivalent).
 */
@Composable
fun FitText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    minScale: Float = 0.5f,
    align: TextAlign = TextAlign.Center,
    outline: Color? = null,
    outlineWidth: Dp = 2.dp,
) {
    val max = style.fontSize
    val min = (max.value * minScale).sp
    val auto = TextAutoSize.StepBased(minFontSize = min, maxFontSize = max, stepSize = 0.5.sp)
    val base = style.copy(textAlign = align)
    Box(modifier, contentAlignment = Alignment.Center) {
        if (outline != null) {
            val strokePx = with(androidx.compose.ui.platform.LocalDensity.current) { outlineWidth.toPx() }
            BasicText(
                text, style = base.copy(color = outline, drawStyle = Stroke(width = strokePx * 2,
                    join = androidx.compose.ui.graphics.StrokeJoin.Round)),
                maxLines = maxLines, overflow = TextOverflow.Ellipsis, autoSize = auto,
            )
        }
        BasicText(text, style = base, maxLines = maxLines, overflow = TextOverflow.Ellipsis, autoSize = auto)
    }
}

/** Plain text with a fixed size (no auto-shrink). */
@Composable
fun Txt(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    BasicText(text, modifier, style = style.copy(textAlign = align), maxLines = maxLines,
        overflow = TextOverflow.Ellipsis)
}

// ------------------------------------------------------------------ small pieces

@Composable
fun GemIcon(size: Dp, modifier: Modifier = Modifier) {
    Image(painterResource(R.drawable.jewel_gem), null, modifier.size(size), contentScale = ContentScale.Fit)
}

/** 12 dp capsule: white 30 % track, star-gold fill, minimum fill 12 dp. */
@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier, height: Dp = 12.dp, fill: Color = Palette.star,
                track: Color = Color.White.copy(alpha = 0.3f)) {
    val animated by animateFloatAsState(fraction.coerceIn(0f, 1f), label = "progress")
    BoxWithConstraints(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50)).background(track)) {
        val w = maxOf(height, maxWidth * animated)
        Box(Modifier.width(if (animated <= 0f) 0.dp else w).fillMaxHeight()
            .clip(RoundedCornerShape(50)).background(fill))
    }
}

/** Rounded card with the iOS "bubble" shadow (black 12 %, radius 12, y 8). */
fun Modifier.bubble(color: Color, corner: Dp = 26.dp, shape: Shape = RoundedCornerShape(corner)): Modifier =
    this.shadow(12.dp, shape, ambientColor = Color.Black.copy(alpha = 0.12f), spotColor = Color.Black.copy(alpha = 0.12f))
        .clip(shape)
        .background(color)

val TextUnit.half: TextUnit get() = (value / 2).sp

/**
 * A sticker's artwork at a square [size], with the iOS soft drop shadow
 * (black 18 %, radius 3, y 2) drawn as a blurred, tinted copy of the cut-out.
 */
@Composable
fun StickerGlyph(sticker: com.regina.quizisland.data.Sticker, size: Dp, modifier: Modifier = Modifier) {
    val painter = androidx.compose.ui.res.painterResource(sticker.imageRes)
    Box(modifier.size(size)) {
        androidx.compose.foundation.Image(
            painter, null,
            Modifier.matchParentSize().offset(y = 2.dp).blur(3.dp, androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded),
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.Black.copy(alpha = 0.18f)),
        )
        androidx.compose.foundation.Image(
            painter, sticker.description, Modifier.matchParentSize(),
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
        )
    }
}

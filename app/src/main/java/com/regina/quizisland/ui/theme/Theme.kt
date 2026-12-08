package com.regina.quizisland.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.regina.quizisland.R

/** Colour tokens from the port guide §4.3 (read from the iOS Theme). */
object Palette {
    val ink = Color(0xFF342E6C)
    val inkSoft = Color(0xFF7A74A6)
    val correct = Color(0xFF4CD964)
    val incorrect = Color(0xFFFF6B6B)
    val star = Color(0xFFFFD84D)
    val sunshine = Color(0xFFFFC74C)
    val didYouKnow = Color(0xFFFFF8D6)
    val gemPink = Color(0xFFFF459E)
    val nextStart = Color(0xFF8B5CF6)
    val nextEnd = Color(0xFFA855F7)
    val homeTop = Color(0xFFB8DBFF)
    val homeMid = Color(0xFFE0D4FF)
    val homeBottom = Color(0xFFFFDBEB)

    val gold = Color(0xFFFFD14C)
    val goldDeep = Color(0xFFDE8F17)
    val goldPale = Color(0xFFFFF2B8)
    val plum = Color(0xFF471F75)
    val plumDeep = Color(0xFF29124F)
    val night = Color(0xFF121745)

    val pillPink = listOf(Color(0xFFFF6BD9), Color(0xFFEB269E))
    val pillBlue = listOf(Color(0xFF3D70F5), Color(0xFF1F33B8))
    val pillCalm = listOf(Color(0xFF735CB8), Color(0xFF422E85))
    val pillOrange = listOf(Color(0xFFFFB13D), Color(0xFFEF6A17))
    val tick = listOf(Color(0xFF75E86B), Color(0xFF21AD3D))
    val cross = listOf(Color(0xFFFF7A82), Color(0xFFDB2945))

    val mapLetterbox = Color(0xFF032A25)
    val mapInk = Color(0xFF4C2B0D)
    val mapLabel = Color(0xFF47260A)
    val mapGemCapsule = Color(0xFF4A1A06)
    val mapNameChip = Color(0xFFFDFAF4)
    val mapSettingsFill = Color(0xFFFCF0CC)
    val mapSettingsRing = Color(0xFF997038)
    val trophyBadge = Color(0xFFD93D6B)
    val hubLetterbox = Color(0xFF092625)
    val trophyWall = Color(0xFF5D3E31)
    val crownGold = listOf(Color(0xFFFFD94C), Color(0xFFF79E17))
    val shopPro = Color(0xFFED8C29)

    val nextButton: Brush get() = Brush.horizontalGradient(listOf(nextStart, nextEnd))
    val homeBackground: Brush get() = Brush.verticalGradient(listOf(homeTop, homeMid, homeBottom))
    val goldBorder: Brush get() = Brush.horizontalGradient(listOf(goldPale, gold, goldPale))
}

val Nunito = FontFamily(
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
    Font(R.font.nunito_black, FontWeight.Black),
)

/**
 * Text styles. Sizes are iOS points used as sp; the app pins fontScale to 1
 * (see QuizIslandRoot) so text over painted art never outgrows its spot.
 */
object Type {
    fun display(size: TextUnit, color: Color = Palette.ink) =
        TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = size, color = color)

    fun bold(size: TextUnit, color: Color = Palette.ink) =
        TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = size, color = color)

    fun medium(size: TextUnit, color: Color = Palette.ink) =
        TextStyle(fontFamily = Nunito, fontWeight = FontWeight.SemiBold, fontSize = size, color = color)

    fun display(size: Float, color: Color = Palette.ink) = display(size.sp, color)
    fun bold(size: Float, color: Color = Palette.ink) = bold(size.sp, color)
    fun medium(size: Float, color: Color = Palette.ink) = medium(size.sp, color)
}

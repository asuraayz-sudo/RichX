package com.richx.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.richx.app.R

object RichXColors {
    private data class Palette(
        val black: Color,
        val bg: Color,
        val surface: Color,
        val surfaceElevated: Color,
        val surfaceSoft: Color,
        val card: Color,
        val stroke: Color,
        val strokeStrong: Color,
        val textPrimary: Color,
        val textSecondary: Color,
        val textTertiary: Color,
        val green: Color = Color(0xFF30D158),
        val red: Color = Color(0xFFFF453A),
        val orange: Color = Color(0xFFFF9F0A),
        val blurple: Color = Color(0xFF5865F2),
        val blue: Color = Color(0xFF0A84FF),
        val purple: Color = Color(0xFF7D5CFF)
    )

    private val dark = Palette(
        black = Color(0xFF000000),
        bg = Color(0xFF000000),
        surface = Color(0xFF1C1C1E),
        surfaceElevated = Color(0xFF232325),
        surfaceSoft = Color(0xFF2C2C2E),
        card = Color(0xFF1D1D1F),
        stroke = Color(0x0DFFFFFF),
        strokeStrong = Color(0x1AFFFFFF),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFF9B9BA1),
        textTertiary = Color(0xFF6C6C72)
    )

    private val light = Palette(
        black = Color(0xFF000000),
        bg = Color(0xFFF2F2F7),
        surface = Color(0xFFFFFFFF),
        surfaceElevated = Color(0xFFFFFFFF),
        surfaceSoft = Color(0xFFE7E7EC),
        card = Color(0xFFFFFFFF),
        stroke = Color(0x14000000),
        strokeStrong = Color(0x26000000),
        textPrimary = Color(0xFF111114),
        textSecondary = Color(0xFF5A5A63),
        textTertiary = Color(0xFF8E8E96),
        green = Color(0xFF248A3D),
        red = Color(0xFFD70015),
        orange = Color(0xFFC93400),
        blurple = Color(0xFF4752C4),
        blue = Color(0xFF007AFF),
        purple = Color(0xFF6A4CE0)
    )

    var isLight = false
        private set

    var Black = dark.black; private set
    var Bg = dark.bg; private set
    var Surface = dark.surface; private set
    var SurfaceElevated = dark.surfaceElevated; private set
    var SurfaceSoft = dark.surfaceSoft; private set
    var Card = dark.card; private set
    var Stroke = dark.stroke; private set
    var StrokeStrong = dark.strokeStrong; private set
    var TextPrimary = dark.textPrimary; private set
    var TextSecondary = dark.textSecondary; private set
    var TextTertiary = dark.textTertiary; private set
    var Green = dark.green; private set
    var Red = dark.red; private set
    var Orange = dark.orange; private set
    var Blurple = dark.blurple; private set
    var Blue = dark.blue; private set
    var Purple = dark.purple; private set

    fun applyTheme(lightTheme: Boolean) {
        isLight = lightTheme
        val palette = if (lightTheme) light else dark
        Black = palette.black
        Bg = palette.bg
        Surface = palette.surface
        SurfaceElevated = palette.surfaceElevated
        SurfaceSoft = palette.surfaceSoft
        Card = palette.card
        Stroke = palette.stroke
        StrokeStrong = palette.strokeStrong
        TextPrimary = palette.textPrimary
        TextSecondary = palette.textSecondary
        TextTertiary = palette.textTertiary
        Green = palette.green
        Red = palette.red
        Orange = palette.orange
        Blurple = palette.blurple
        Blue = palette.blue
        Purple = palette.purple
    }
}

@OptIn(ExperimentalTextApi::class)
val InterFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.inter, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.inter, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.inter, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.inter, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
    Font(R.font.inter, FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(900)))
)

val RichXTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 40.sp,
        lineHeight = 42.sp,
        letterSpacing = (-1.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 37.sp,
        letterSpacing = (-1.1).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 1.4.sp
    )
)

private fun richXColorScheme(light: Boolean) = if (light) {
    lightColorScheme(
        primary = RichXColors.TextPrimary,
        onPrimary = RichXColors.Surface,
        secondary = RichXColors.TextSecondary,
        onSecondary = RichXColors.Surface,
        tertiary = RichXColors.Blurple,
        background = RichXColors.Bg,
        onBackground = RichXColors.TextPrimary,
        surface = RichXColors.Surface,
        onSurface = RichXColors.TextPrimary,
        surfaceVariant = RichXColors.SurfaceElevated,
        onSurfaceVariant = RichXColors.TextSecondary,
        outline = RichXColors.StrokeStrong,
        error = RichXColors.Red,
        onError = RichXColors.Surface
    )
} else {
    darkColorScheme(
        primary = RichXColors.TextPrimary,
        onPrimary = RichXColors.Bg,
        secondary = RichXColors.TextSecondary,
        onSecondary = RichXColors.Bg,
        tertiary = RichXColors.Blurple,
        background = RichXColors.Bg,
        onBackground = RichXColors.TextPrimary,
        surface = RichXColors.Surface,
        onSurface = RichXColors.TextPrimary,
        surfaceVariant = RichXColors.SurfaceElevated,
        onSurfaceVariant = RichXColors.TextSecondary,
        outline = RichXColors.StrokeStrong,
        error = RichXColors.Red,
        onError = RichXColors.TextPrimary
    )
}

@Composable
fun RichXTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = richXColorScheme(RichXColors.isLight),
        typography = RichXTypography,
        content = content
    )
}

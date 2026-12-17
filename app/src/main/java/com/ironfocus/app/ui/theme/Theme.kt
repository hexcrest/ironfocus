package com.ironfocus.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object IronColors {
    val OledBlack = Color(0xFF000000)
    val Obsidian = Color(0xFF0D1117)
    val SlateSurface = Color(0xFF161B22)
    val SlateBorder = Color(0xFF263040)
    val AmberPrimary = Color(0xFFF59E0B)
    val AmberBright = Color(0xFFFBBF24)
    val SilverText = Color(0xFFE2E8F0)
    val MutedText = Color(0xFF94A3B8)
    val Emerald = Color(0xFF10B981)
    val SkyCyan = Color(0xFF38BDF8)
    val Violet = Color(0xFFA78BFA)
    val Crimson = Color(0xFFEF4444)
}

private val IronFocusDarkColorScheme = darkColorScheme(
    primary = IronColors.AmberPrimary,
    onPrimary = IronColors.OledBlack,
    primaryContainer = Color(0xFF332205),
    onPrimaryContainer = IronColors.AmberBright,
    secondary = IronColors.Emerald,
    onSecondary = IronColors.OledBlack,
    tertiary = IronColors.SkyCyan,
    onTertiary = IronColors.OledBlack,
    background = IronColors.OledBlack,
    onBackground = IronColors.SilverText,
    surface = IronColors.Obsidian,
    onSurface = IronColors.SilverText,
    surfaceVariant = IronColors.SlateSurface,
    onSurfaceVariant = IronColors.MutedText,
    outline = IronColors.SlateBorder,
    error = IronColors.Crimson,
    onError = Color.White
)

private val IronTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
        color = IronColors.SilverText
    ),
    headlineMedium = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        color = IronColors.SilverText
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        color = IronColors.SilverText
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = IronColors.SilverText
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        color = IronColors.SilverText
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = IronColors.MutedText
    )
)

@Composable
fun IronFocusTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = IronFocusDarkColorScheme,
        typography = IronTypography,
        content = content
    )
}

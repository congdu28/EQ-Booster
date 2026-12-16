package com.congdu28.eqbooster.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object EqColors {
    val Obsidian = Color(0xFF0B0E14)
    val SurfaceDark = Color(0xFF131924)
    val CardDark = Color(0xFF1B2332)
    val CardBorder = Color(0xFF283449)
    val CyanAccent = Color(0xFF00E5FF)
    val CyanDim = Color(0xFF0E4455)
    val CoralAccent = Color(0xFFFF6D3B)
    val AmberWarn = Color(0xFFF59E0B)
    val EmeraldSafe = Color(0xFF22C55E)
    val RedDanger = Color(0xFFEF4444)
    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
}

private val StudioDarkColorScheme = darkColorScheme(
    primary = EqColors.CyanAccent,
    onPrimary = EqColors.Obsidian,
    secondary = EqColors.CoralAccent,
    onSecondary = EqColors.Obsidian,
    background = EqColors.Obsidian,
    onBackground = EqColors.TextPrimary,
    surface = EqColors.SurfaceDark,
    onSurface = EqColors.TextPrimary,
    surfaceVariant = EqColors.CardDark,
    onSurfaceVariant = EqColors.TextSecondary,
    outline = EqColors.CardBorder,
    error = EqColors.RedDanger
)

private val StudioTypography = Typography(
    titleLarge = TextStyle(
        fontSize = 21.sp,
        fontWeight = FontWeight.Bold,
        color = EqColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = EqColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        color = EqColors.TextPrimary
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        color = EqColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = EqColors.TextSecondary
    )
)

@Composable
fun EqBoosterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StudioDarkColorScheme,
        typography = StudioTypography,
        content = content
    )
}

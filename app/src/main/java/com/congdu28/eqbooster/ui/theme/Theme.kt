package com.congdu28.eqbooster.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.congdu28.eqbooster.model.ThemeMode

@Immutable
data class EqPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val canvasBackground: Color,
    val separator: Color,
    val gridLine: Color,
    val accent: Color,
    val accentSoft: Color,
    val green: Color,
    val warning: Color,
    val red: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val tabBarBackground: Color,
    val onAccent: Color
)

val LightEqPalette = EqPalette(
    isDark = false,
    background = Color(0xFFF2F2F7),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFE5E5EA),
    canvasBackground = Color(0xFFF7F7FA),
    separator = Color(0x14000000),
    gridLine = Color(0x0F000000),
    accent = Color(0xFF007AFF),
    accentSoft = Color(0x18007AFF),
    green = Color(0xFF34C759),
    warning = Color(0xFFFF9500),
    red = Color(0xFFFF3B30),
    textPrimary = Color(0xFF000000),
    textSecondary = Color(0xFF6C6C70),
    textTertiary = Color(0xFF8E8E93),
    tabBarBackground = Color(0xF5F9F9FB),
    onAccent = Color(0xFFFFFFFF)
)

val DarkEqPalette = EqPalette(
    isDark = true,
    background = Color(0xFF000000),
    surface = Color(0xFF141416),
    surfaceElevated = Color(0xFF222226),
    canvasBackground = Color(0xFF0D0D0F),
    separator = Color(0x14FFFFFF),
    gridLine = Color(0x0FFFFFFF),
    accent = Color(0xFF0A84FF),
    accentSoft = Color(0x240A84FF),
    green = Color(0xFF30D158),
    warning = Color(0xFFFF9F0A),
    red = Color(0xFFFF453A),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF8E8E93),
    textTertiary = Color(0xFF636366),
    tabBarBackground = Color(0xF2121214),
    onAccent = Color(0xFFFFFFFF)
)

val LocalEqPalette = staticCompositionLocalOf { DarkEqPalette }

object EqTheme {
    val colors: EqPalette
        @Composable get() = LocalEqPalette.current
}

@Composable
fun resolveIsDarkTheme(themeMode: ThemeMode): Boolean {
    return when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
}

@Composable
fun EqBoosterTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = resolveIsDarkTheme(themeMode)
    val palette = if (isDark) DarkEqPalette else LightEqPalette

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.accent,
            onSecondary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.separator,
            error = palette.red
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.accent,
            onSecondary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.separator,
            error = palette.red
        )
    }

    val typography = Typography(
        headlineMedium = TextStyle(
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.6).sp,
            color = palette.textPrimary
        ),
        titleMedium = TextStyle(
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.25).sp,
            color = palette.textPrimary
        ),
        bodyMedium = TextStyle(
            fontSize = 15.sp,
            color = palette.textPrimary
        ),
        bodySmall = TextStyle(
            fontSize = 13.sp,
            color = palette.textSecondary
        ),
        labelMedium = TextStyle(
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = palette.textSecondary
        )
    )

    CompositionLocalProvider(LocalEqPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}

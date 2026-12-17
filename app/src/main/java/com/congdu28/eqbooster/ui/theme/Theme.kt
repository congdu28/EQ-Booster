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
    background = Color(0xFF0E1015),
    surface = Color(0xFF1A1D24),
    surfaceElevated = Color(0xFF262B35),
    canvasBackground = Color(0xFF13161C),
    separator = Color(0x29FFFFFF),
    gridLine = Color(0x18FFFFFF),
    accent = Color(0xFF1A8CFF),
    accentSoft = Color(0x2E1A8CFF),
    green = Color(0xFF30D158),
    warning = Color(0xFFFF9F0A),
    red = Color(0xFFFF453A),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFA0A7B4),
    textTertiary = Color(0xFF737B8A),
    tabBarBackground = Color(0xF5151820),
    onAccent = Color(0xFFFFFFFF)
)

val MidnightBlueEqPalette = EqPalette(
    isDark = true,
    background = Color(0xFF0B1324),
    surface = Color(0xFF152038),
    surfaceElevated = Color(0xFF203052),
    canvasBackground = Color(0xFF101A2E),
    separator = Color(0x2B93C5FD),
    gridLine = Color(0x1893C5FD),
    accent = Color(0xFF38BDF8),
    accentSoft = Color(0x2E38BDF8),
    green = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    red = Color(0xFFF87171),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFF94A3B8),
    textTertiary = Color(0xFF64748B),
    tabBarBackground = Color(0xF5101A2E),
    onAccent = Color(0xFF082F49)
)

val RoyalPurpleEqPalette = EqPalette(
    isDark = true,
    background = Color(0xFF120F1E),
    surface = Color(0xFF1E1930),
    surfaceElevated = Color(0xFF2C2545),
    canvasBackground = Color(0xFF171326),
    separator = Color(0x2BC4B5FD),
    gridLine = Color(0x18C4B5FD),
    accent = Color(0xFFA855F7),
    accentSoft = Color(0x2EA855F7),
    green = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    red = Color(0xFFFB7185),
    textPrimary = Color(0xFFFAF5FF),
    textSecondary = Color(0xFFA89EC9),
    textTertiary = Color(0xFF7A6FA1),
    tabBarBackground = Color(0xF5171326),
    onAccent = Color(0xFFFFFFFF)
)

val EmeraldDarkEqPalette = EqPalette(
    isDark = true,
    background = Color(0xFF0A1614),
    surface = Color(0xFF142622),
    surfaceElevated = Color(0xFF1F3832),
    canvasBackground = Color(0xFF0F1E1B),
    separator = Color(0x2B6EE7B7),
    gridLine = Color(0x186EE7B7),
    accent = Color(0xFF10B981),
    accentSoft = Color(0x2E10B981),
    green = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    red = Color(0xFFF87171),
    textPrimary = Color(0xFFECFDF5),
    textSecondary = Color(0xFF8AB5A7),
    textTertiary = Color(0xFF5D877A),
    tabBarBackground = Color(0xF50F1E1B),
    onAccent = Color(0xFFFFFFFF)
)

val AmberGoldEqPalette = EqPalette(
    isDark = true,
    background = Color(0xFF14110D),
    surface = Color(0xFF211C15),
    surfaceElevated = Color(0xFF31291F),
    canvasBackground = Color(0xFF1A1610),
    separator = Color(0x2BFCD34D),
    gridLine = Color(0x18FCD34D),
    accent = Color(0xFFF59E0B),
    accentSoft = Color(0x2EF59E0B),
    green = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    red = Color(0xFFF87171),
    textPrimary = Color(0xFFFFFBEB),
    textSecondary = Color(0xFFBAA98B),
    textTertiary = Color(0xFF87765B),
    tabBarBackground = Color(0xF51A1610),
    onAccent = Color(0xFF1C1404)
)

val RoseLightEqPalette = EqPalette(
    isDark = false,
    background = Color(0xFFFBF1F5),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF4DFE8),
    canvasBackground = Color(0xFFFDF7FA),
    separator = Color(0x1F9F1239),
    gridLine = Color(0x129F1239),
    accent = Color(0xFFE11D48),
    accentSoft = Color(0x1CE11D48),
    green = Color(0xFF16A34A),
    warning = Color(0xFFEA580C),
    red = Color(0xFFDC2626),
    textPrimary = Color(0xFF181014),
    textSecondary = Color(0xFF6B5560),
    textTertiary = Color(0xFF967D89),
    tabBarBackground = Color(0xF5FDF7FA),
    onAccent = Color(0xFFFFFFFF)
)

val LocalEqPalette = staticCompositionLocalOf { DarkEqPalette }

object EqTheme {
    val colors: EqPalette
        @Composable get() = LocalEqPalette.current
}

fun resolvePaletteForTheme(themeMode: ThemeMode, systemIsDark: Boolean): EqPalette {
    return when (themeMode) {
        ThemeMode.SYSTEM -> if (systemIsDark) DarkEqPalette else LightEqPalette
        ThemeMode.LIGHT -> LightEqPalette
        ThemeMode.DARK -> DarkEqPalette
        ThemeMode.MIDNIGHT_BLUE -> MidnightBlueEqPalette
        ThemeMode.ROYAL_PURPLE -> RoyalPurpleEqPalette
        ThemeMode.EMERALD_DARK -> EmeraldDarkEqPalette
        ThemeMode.AMBER_GOLD -> AmberGoldEqPalette
        ThemeMode.ROSE_LIGHT -> RoseLightEqPalette
    }
}

@Composable
fun resolveIsDarkTheme(themeMode: ThemeMode): Boolean {
    return when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT, ThemeMode.ROSE_LIGHT -> false
        ThemeMode.DARK,
        ThemeMode.MIDNIGHT_BLUE,
        ThemeMode.ROYAL_PURPLE,
        ThemeMode.EMERALD_DARK,
        ThemeMode.AMBER_GOLD -> true
    }
}

@Composable
fun EqBoosterTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemIsDark = isSystemInDarkTheme()
    val palette = resolvePaletteForTheme(themeMode, systemIsDark)
    val isDark = palette.isDark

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

package com.nh.lmarenapro.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class LMArenaColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceWell: Color,
    val hairline: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroText: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentOnSoft: Color,
    val tealAccent: Color,
    val tealSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val navBarBg: Color
)

val DarkEditorialPalette = LMArenaColors(
    isDark = true,
    background = Color(0xFF0B0E13),
    surface = Color(0xFF131822),
    surfaceElevated = Color(0xFF19202D),
    surfaceWell = Color(0xFF0F141C),
    hairline = Color(0xFF232C3C),
    heroStart = Color(0xFF0E4D3B),
    heroEnd = Color(0xFF156951),
    heroText = Color(0xFFFAF8F4),
    accent = Color(0xFFD96B27),
    accentSoft = Color(0xFF2E2018),
    accentOnSoft = Color(0xFFF6A36D),
    tealAccent = Color(0xFF34B38A),
    tealSoft = Color(0xFF102A23),
    textPrimary = Color(0xFFF3F4F6),
    textSecondary = Color(0xFF9BA3B4),
    textMuted = Color(0xFF6B7385),
    success = Color(0xFF34D399),
    warning = Color(0xFFF59E0B),
    danger = Color(0xFFEF4444),
    navBarBg = Color(0xFF10141D)
)

val WarmPaperLightPalette = LMArenaColors(
    isDark = false,
    background = Color(0xFFFAF8F4),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF7F4EE),
    surfaceWell = Color(0xFFF1EDE4),
    hairline = Color(0xFFE6E0D5),
    heroStart = Color(0xFF0E4D3B),
    heroEnd = Color(0xFF156951),
    heroText = Color(0xFFFAF8F4),
    accent = Color(0xFFD96B27),
    accentSoft = Color(0xFFFCE5D6),
    accentOnSoft = Color(0xFF9E4411),
    tealAccent = Color(0xFF156951),
    tealSoft = Color(0xFFE2F1EC),
    textPrimary = Color(0xFF18201E),
    textSecondary = Color(0xFF5A6561),
    textMuted = Color(0xFF8A9490),
    success = Color(0xFF15803D),
    warning = Color(0xFFD97706),
    danger = Color(0xFFDC2626),
    navBarBg = Color(0xFFFFFFFF)
)

val LocalLMArenaColors = staticCompositionLocalOf { DarkEditorialPalette }

object LMArenaTheme {
    val colors: LMArenaColors
        @Composable
        @ReadOnlyComposable
        get() = LocalLMArenaColors.current
}

private val EditorialTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun LMArenaProTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkEditorialPalette else WarmPaperLightPalette

    val materialScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            secondary = palette.tealAccent,
            onSecondary = Color.White,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceWell,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.hairline,
            error = palette.danger
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            secondary = palette.tealAccent,
            onSecondary = Color.White,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceWell,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.hairline,
            error = palette.danger
        )
    }

    CompositionLocalProvider(LocalLMArenaColors provides palette) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = EditorialTypography,
            content = content
        )
    }
}

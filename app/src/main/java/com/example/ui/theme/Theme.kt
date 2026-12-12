package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class AppThemeMode(val label: String, val subtitle: String) {
    CYBER_DARK("Matrix Glass", "Matrix digital rain, lightning storm & clear neon-lit glass"),
    HIGH_CONTRAST("AMOLED Matrix", "Pitch black Matrix background & high-luminance neon edges"),
    DAYLIGHT_SYNTH("Daylight Studio", "Bright crisp slate & electric cyan accents")
}

private val MatrixDarkColorScheme = darkColorScheme(
    primary = CyanPrimary,
    onPrimary = Color(0xFF02140D),
    primaryContainer = Color(0x660B3527),
    onPrimaryContainer = TextPrimary,
    secondary = EmeraldAccent,
    onSecondary = Color(0xFF02160C),
    secondaryContainer = Color(0x660A3A20),
    onSecondaryContainer = TextPrimary,
    tertiary = VioletAccent,
    onTertiary = Color.White,
    background = BgPrimary,
    onBackground = TextPrimary,
    surface = BgSecondary,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = TextSecondary,
    surfaceTint = Color.Transparent,
    outline = OutlineSubtle,
    error = ErrorCrimson,
    onError = Color.White
)

private val HighContrastColorScheme = darkColorScheme(
    primary = EmeraldAccent,
    onPrimary = Color.Black,
    primaryContainer = SurfaceElevated,
    onPrimaryContainer = TextPrimary,
    secondary = CyanPrimary,
    onSecondary = Color.Black,
    secondaryContainer = SurfaceElevated,
    onSecondaryContainer = EmeraldAccent,
    tertiary = VioletAccent,
    onTertiary = Color.White,
    background = Color(0xFF010402),
    onBackground = TextPrimary,
    surface = BgPrimary,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = TextSecondary,
    surfaceTint = Color.Transparent,
    outline = EmeraldAccent,
    error = ErrorCrimson,
    onError = Color.White
)

private val DaylightSynthColorScheme = lightColorScheme(
    primary = Color(0xFF007A87),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F7FA),
    onPrimaryContainer = Color(0xFF00363D),
    secondary = Color(0xFF059669),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = Color(0xFF6D28D9),
    onTertiary = Color.White,
    background = Color(0xFFF1F5F9),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF334155),
    outline = Color(0xFF94A3B8),
    error = Color(0xFFDC2626),
    onError = Color.White
)

@Composable
fun AiForgeTheme(
    themeMode: AppThemeMode = AppThemeMode.CYBER_DARK,
    content: @Composable () -> Unit
) {
    val scheme = when (themeMode) {
        AppThemeMode.CYBER_DARK -> MatrixDarkColorScheme
        AppThemeMode.HIGH_CONTRAST -> HighContrastColorScheme
        AppThemeMode.DAYLIGHT_SYNTH -> DaylightSynthColorScheme
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = AiForgeTypography,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    @Suppress("UNUSED_PARAMETER") dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    AiForgeTheme(
        themeMode = if (darkTheme) AppThemeMode.CYBER_DARK else AppThemeMode.DAYLIGHT_SYNTH,
        content = content
    )
}

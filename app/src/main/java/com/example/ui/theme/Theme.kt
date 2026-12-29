package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AmexLightColorScheme = lightColorScheme(
    primary = AmexNavy,
    onPrimary = Color.White,
    primaryContainer = AmexSteelBlueContainer,
    onPrimaryContainer = AmexNavyDeep,
    secondary = AmexSteelBlue,
    onSecondary = Color.White,
    secondaryContainer = AmexSurfaceVariantLight,
    onSecondaryContainer = AmexInkLight,
    tertiary = AmexIndigo,
    onTertiary = Color.White,
    tertiaryContainer = AmexIndigoContainer,
    onTertiaryContainer = AmexIndigo,
    background = AmexBackgroundLight,
    onBackground = AmexInkLight,
    surface = AmexSurfaceLight,
    onSurface = AmexInkLight,
    surfaceVariant = AmexSurfaceVariantLight,
    onSurfaceVariant = AmexInkMutedLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = AmexSurfaceVariantLight,
    surfaceContainerHigh = Color(0xFFE2E8F0),
    surfaceContainerHighest = Color(0xFFD5DDE8),
    outline = AmexOutlineLight,
    outlineVariant = Color(0xFFE4EAF2),
    error = StatusFail,
    onError = Color.White,
    errorContainer = StatusFailContainerLight,
    onErrorContainer = Color(0xFF991B1B)
)

private val AmexDarkColorScheme = darkColorScheme(
    primary = AmexCyanBright,
    onPrimary = AmexNavyDeep,
    primaryContainer = Color(0xFF0C3B5E),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = AmexSteelBlue,
    onSecondary = Color.White,
    secondaryContainer = AmexSurfaceVariantDark,
    onSecondaryContainer = AmexInkDark,
    tertiary = AmexIndigoBright,
    onTertiary = Color(0xFF1E1B4B),
    tertiaryContainer = Color(0xFF312E81),
    onTertiaryContainer = Color(0xFFE0E7FF),
    background = AmexBackgroundDark,
    onBackground = AmexInkDark,
    surface = AmexSurfaceDark,
    onSurface = AmexInkDark,
    surfaceVariant = AmexSurfaceVariantDark,
    onSurfaceVariant = AmexInkMutedDark,
    surfaceContainerLowest = Color(0xFF070D16),
    surfaceContainerLow = AmexSurfaceDark,
    surfaceContainer = AmexSurfaceVariantDark,
    surfaceContainerHigh = Color(0xFF1F324D),
    surfaceContainerHighest = Color(0xFF284060),
    outline = AmexOutlineDark,
    outlineVariant = Color(0xFF1D2E46),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = StatusFailContainerDark,
    onErrorContainer = Color(0xFFFECACA)
)

val AmexShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

enum class ThemeMode(val label: String) {
    SYSTEM("Système"),
    LIGHT("Clair"),
    DARK("Sombre")
}

@Composable
fun AmexLabelTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (darkTheme) AmexDarkColorScheme else AmexLightColorScheme,
        typography = AmexTypography,
        shapes = AmexShapes,
        content = content
    )
}

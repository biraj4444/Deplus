package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MonochromeColors = darkColorScheme(
    primary = AccentWhite,
    onPrimary = OnAccentBlack,
    primaryContainer = ElevatedSurfaceHigh,
    onPrimaryContainer = PrimaryText,
    secondary = PrimaryText,
    onSecondary = OnAccentBlack,
    secondaryContainer = ElevatedSurfaceHigh,
    onSecondaryContainer = PrimaryText,
    tertiary = AccentWhite,
    onTertiary = OnAccentBlack,
    background = MainBg,
    onBackground = PrimaryText,
    surface = SecondaryBg,
    onSurface = PrimaryText,
    surfaceVariant = ElevatedSurface,
    onSurfaceVariant = SecondaryText,
    surfaceContainerLowest = MainBg,
    surfaceContainerLow = MainBg,
    surfaceContainer = ElevatedSurface,
    surfaceContainerHigh = ElevatedSurfaceHigh,
    surfaceContainerHighest = Color(0xFF1F1F1F),
    outline = BorderMono,
    outlineVariant = BorderSubtle,
    error = PrimaryText,
    onError = OnAccentBlack,
    errorContainer = Color(0xFF262626),
    onErrorContainer = PrimaryText
)

@Immutable
data class SemanticStatusColors(
    val healthy: Color,
    val healthyContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val critical: Color,
    val criticalContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val cardBorder: Color,
    val subtleText: Color
)

private val MonochromeSemantic = SemanticStatusColors(
    healthy = MonoPositive,
    healthyContainer = MonoPositiveBg,
    warning = PrimaryText,
    warningContainer = Color(0xFF1A1A1A),
    critical = MonoDanger,
    criticalContainer = MonoDangerBg,
    info = AccentWhite,
    infoContainer = Color(0xFF171717),
    cardBorder = BorderMono,
    subtleText = CaptionText
)

val LocalStatusColors = staticCompositionLocalOf { MonochromeSemantic }

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun DevicePulseTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalStatusColors provides MonochromeSemantic) {
        MaterialTheme(
            colorScheme = MonochromeColors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColors = darkColorScheme(
    primary = PulseCyan,
    onPrimary = ObsidianBg,
    primaryContainer = PulseCyanDark,
    onPrimaryContainer = PulseCyan,
    secondary = CobaltBlue,
    onSecondary = ObsidianBg,
    secondaryContainer = CobaltDark,
    onSecondaryContainer = CobaltBlue,
    tertiary = IndigoAccent,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = SlateSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateSurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = SlateSurfaceHigh,
    surfaceContainerHigh = SlateSurfaceHighest,
    surfaceContainerHighest = Color(0xFF2B3E52),
    outline = HairlineDark,
    outlineVariant = Color(0xFF1D2C3C),
    error = CoralCrit,
    onError = Color.White,
    errorContainer = CoralBgDark,
    onErrorContainer = CoralCrit
)

private val LightColors = lightColorScheme(
    primary = PulseTealLight,
    onPrimary = Color.White,
    primaryContainer = PulseTealContainerLight,
    onPrimaryContainer = Color(0xFF134E4A),
    secondary = CobaltLight,
    onSecondary = Color.White,
    secondaryContainer = CobaltContainerLight,
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFF4F46E5),
    onTertiary = Color.White,
    background = CloudBg,
    onBackground = TextPrimaryLight,
    surface = CrispSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = CrispSurfaceHigh,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9FBFD),
    surfaceContainer = CrispSurfaceHigh,
    surfaceContainerHigh = CrispSurfaceHighest,
    surfaceContainerHighest = Color(0xFFD5DFEA),
    outline = HairlineLight,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337)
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

private val DarkSemantic = SemanticStatusColors(
    healthy = EmeraldOk,
    healthyContainer = EmeraldBgDark,
    warning = AmberWarn,
    warningContainer = AmberBgDark,
    critical = CoralCrit,
    criticalContainer = CoralBgDark,
    info = CobaltBlue,
    infoContainer = CobaltDark,
    cardBorder = HairlineDark,
    subtleText = TextMutedDark
)

private val LightSemantic = SemanticStatusColors(
    healthy = Color(0xFF059669),
    healthyContainer = Color(0xFFD1FAE5),
    warning = Color(0xFFD97706),
    warningContainer = Color(0xFFFEF3C7),
    critical = Color(0xFFE11D48),
    criticalContainer = Color(0xFFFFE4E6),
    info = Color(0xFF0284C7),
    infoContainer = Color(0xFFE0F2FE),
    cardBorder = HairlineLight,
    subtleText = Color(0xFF64748B)
)

val LocalStatusColors = staticCompositionLocalOf { DarkSemantic }

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DevicePulseTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val statusColors = if (darkTheme) DarkSemantic else LightSemantic

    CompositionLocalProvider(LocalStatusColors provides statusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

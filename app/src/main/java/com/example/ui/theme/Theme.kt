package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudioDarkColorScheme = darkColorScheme(
    primary = AcidEmerald,
    onPrimary = AcidEmeraldDark,
    primaryContainer = AcidEmeraldContainer,
    onPrimaryContainer = AcidEmeraldLight,
    secondary = ElectricCoral,
    onSecondary = ElectricCoralDark,
    secondaryContainer = ElectricCoralContainer,
    onSecondaryContainer = ElectricCoralLight,
    tertiary = StudioAmber,
    onTertiary = StudioAmberDark,
    tertiaryContainer = StudioAmberContainer,
    onTertiaryContainer = StudioAmberLight,
    background = ObsidianCanvas,
    onBackground = CrispOffWhite,
    surface = GraphiteSurface,
    onSurface = CrispOffWhite,
    surfaceVariant = SlateSurfaceElevated,
    onSurfaceVariant = SoftSteel,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = GraphiteSurface,
    surfaceContainer = SlateSurfaceElevated,
    surfaceContainerHigh = SlateSurfaceHighest,
    surfaceContainerHighest = SlateSurfaceHighest,
    outline = SubtleOutline,
    outlineVariant = MutedOutline,
    error = ErrorRed,
    onError = ElectricCoralDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = ElectricCoralLight
)

private val ColorTokenLightEmeraldBg = androidx.compose.ui.graphics.Color(0xFFD6F7E2)
private val ColorTokenLightCoralBg = androidx.compose.ui.graphics.Color(0xFFFFE1E3)
private val ColorTokenLightAmberBg = androidx.compose.ui.graphics.Color(0xFFFFEED2)

private val StudioLightColorScheme = lightColorScheme(
    primary = EmeraldPrimaryLight,
    onPrimary = LightSurface,
    primaryContainer = ColorTokenLightEmeraldBg,
    onPrimaryContainer = AcidEmeraldDark,
    secondary = CoralSecondaryLight,
    onSecondary = LightSurface,
    secondaryContainer = ColorTokenLightCoralBg,
    onSecondaryContainer = ElectricCoralDark,
    tertiary = AmberTertiaryLight,
    onTertiary = LightSurface,
    tertiaryContainer = ColorTokenLightAmberBg,
    onTertiaryContainer = StudioAmberDark,
    background = LightCanvas,
    onBackground = DarkInk,
    surface = LightSurface,
    onSurface = DarkInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = SlateInk,
    outline = MutedSlateText
)

val StudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MusicMatchTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) StudioDarkColorScheme else StudioLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = StudioShapes,
        content = content
    )
}

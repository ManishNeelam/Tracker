package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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

private val LightColorScheme = lightColorScheme(
    primary = CobaltLight,
    onPrimary = Color.White,
    primaryContainer = CobaltLightContainer,
    onPrimaryContainer = OnCobaltLightContainer,
    secondary = EmeraldLight,
    onSecondary = Color.White,
    secondaryContainer = EmeraldLightContainer,
    onSecondaryContainer = OnEmeraldLightContainer,
    tertiary = AmberLight,
    onTertiary = Color.White,
    tertiaryContainer = AmberLightContainer,
    onTertiaryContainer = OnAmberLightContainer,
    error = CoralLight,
    onError = Color.White,
    errorContainer = CoralLightContainer,
    onErrorContainer = OnCoralLightContainer,
    background = SlateBgLight,
    onBackground = SlateOnBgLight,
    surface = SlateSurfaceLight,
    onSurface = SlateOnBgLight,
    surfaceVariant = SlateSurfaceVariantLight,
    onSurfaceVariant = SlateOnSurfaceVariantLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = SlateSurfaceContainerLowLight,
    surfaceContainer = SlateSurfaceLight,
    surfaceContainerHigh = SlateSurfaceContainerHighLight,
    outline = SlateOutlineLight,
    outlineVariant = SlateOutlineVariantLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = CobaltDark,
    onPrimary = Color(0xFF0A192F),
    primaryContainer = CobaltDarkContainer,
    onPrimaryContainer = OnCobaltDarkContainer,
    secondary = EmeraldDark,
    onSecondary = Color(0xFF052E16),
    secondaryContainer = EmeraldDarkContainer,
    onSecondaryContainer = OnEmeraldDarkContainer,
    tertiary = AmberDark,
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = AmberDarkContainer,
    onTertiaryContainer = OnAmberDarkContainer,
    error = CoralDark,
    onError = Color(0xFF450A0A),
    errorContainer = CoralDarkContainer,
    onErrorContainer = OnCoralDarkContainer,
    background = SlateBgDark,
    onBackground = SlateOnBgDark,
    surface = SlateSurfaceDark,
    onSurface = SlateOnBgDark,
    surfaceVariant = SlateSurfaceVariantDark,
    onSurfaceVariant = SlateOnSurfaceVariantDark,
    surfaceContainerLowest = Color(0xFF070C17),
    surfaceContainerLow = SlateSurfaceContainerLowDark,
    surfaceContainer = SlateSurfaceDark,
    surfaceContainerHigh = SlateSurfaceContainerHighDark,
    outline = SlateOutlineDark,
    outlineVariant = SlateOutlineVariantDark,
)

val ClassTrackShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Immutable
data class SemanticColors(
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
)

val LocalSemanticColors = staticCompositionLocalOf {
    SemanticColors(
        success = EmeraldLight,
        successContainer = EmeraldLightContainer,
        onSuccessContainer = OnEmeraldLightContainer,
        warning = AmberLight,
        warningContainer = AmberLightContainer,
        onWarningContainer = OnAmberLightContainer,
        danger = CoralLight,
        dangerContainer = CoralLightContainer,
        onDangerContainer = OnCoralLightContainer,
    )
}

@Composable
fun ClassTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) {
        SemanticColors(
            success = EmeraldDark,
            successContainer = EmeraldDarkContainer,
            onSuccessContainer = OnEmeraldDarkContainer,
            warning = AmberDark,
            warningContainer = AmberDarkContainer,
            onWarningContainer = OnAmberDarkContainer,
            danger = CoralDark,
            dangerContainer = CoralDarkContainer,
            onDangerContainer = OnCoralDarkContainer,
        )
    } else {
        SemanticColors(
            success = EmeraldLight,
            successContainer = EmeraldLightContainer,
            onSuccessContainer = OnEmeraldLightContainer,
            warning = AmberLight,
            warningContainer = AmberLightContainer,
            onWarningContainer = OnAmberLightContainer,
            danger = CoralLight,
            dangerContainer = CoralLightContainer,
            onDangerContainer = OnCoralLightContainer,
        )
    }

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ClassTrackTypography,
            shapes = ClassTrackShapes,
            content = content,
        )
    }
}

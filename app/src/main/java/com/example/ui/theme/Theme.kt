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

@Immutable
data class GateSemanticColors(
    val success: Color,
    val successContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val purple: Color,
    val subtleBorder: Color,
    val mutedText: Color,
    val surfaceMuted: Color
)

private val LightSemanticColors = GateSemanticColors(
    success = SemanticEmerald,
    successContainer = SemanticEmeraldBgLight,
    danger = SemanticRose,
    dangerContainer = SemanticRoseBgLight,
    warning = SemanticAmber,
    warningContainer = SemanticAmberBgLight,
    purple = SemanticPurple,
    subtleBorder = Slate200,
    mutedText = Slate500,
    surfaceMuted = Slate100
)

private val DarkSemanticColors = GateSemanticColors(
    success = SemanticEmeraldDark,
    successContainer = SemanticEmeraldBgDark,
    danger = SemanticRoseDark,
    dangerContainer = SemanticRoseBgDark,
    warning = SemanticAmberDark,
    warningContainer = SemanticAmberBgDark,
    purple = Color(0xFFA78BFA),
    subtleBorder = Slate800,
    mutedText = Slate400,
    surfaceMuted = Slate800
)

val LocalGateColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = BrandBlueSoftLight,
    onPrimaryContainer = BrandBlueDeep,
    secondary = Slate800,
    onSecondary = Color.White,
    secondaryContainer = Slate100,
    onSecondaryContainer = Slate900,
    tertiary = SemanticEmerald,
    onTertiary = Color.White,
    background = Slate50,
    onBackground = Slate900,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate600,
    outline = Slate200,
    outlineVariant = Slate100,
    error = SemanticRose,
    onError = Color.White,
    errorContainer = SemanticRoseBgLight,
    onErrorContainer = Color(0xFF881337)
)

private val DarkColorScheme = darkColorScheme(
    primary = BrandBlueDark,
    onPrimary = Color.White,
    primaryContainer = BrandBlueSoftDark,
    onPrimaryContainer = Color(0xFFBFDBFE),
    secondary = Slate100,
    onSecondary = Slate900,
    secondaryContainer = Slate800,
    onSecondaryContainer = Slate100,
    tertiary = SemanticEmeraldDark,
    onTertiary = Slate950,
    background = Slate950,
    onBackground = Slate100,
    surface = Slate900,
    onSurface = Slate100,
    surfaceVariant = Slate800,
    onSurfaceVariant = Slate400,
    outline = Slate800,
    outlineVariant = Slate700,
    error = SemanticRoseDark,
    onError = Slate950,
    errorContainer = SemanticRoseBgDark,
    onErrorContainer = Color(0xFFFECDD3)
)

private val GateShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp)
)

@Composable
fun GateEceTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semantic = if (darkTheme) DarkSemanticColors else LightSemanticColors
    CompositionLocalProvider(LocalGateColors provides semantic) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GateTypography,
            shapes = GateShapes,
            content = content
        )
    }
}

package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MidnightArcadeColorScheme = darkColorScheme(
    primary = ArcadeLime,
    onPrimary = DarkOnAccent,
    primaryContainer = ArcadeLimeContainer,
    onPrimaryContainer = ArcadeLime,
    secondary = ArcadeCoral,
    onSecondary = DarkOnAccent,
    secondaryContainer = ArcadeCoralContainer,
    onSecondaryContainer = ArcadeCoral,
    tertiary = ArcadeViolet,
    onTertiary = TextPrimary,
    tertiaryContainer = ArcadeVioletContainer,
    onTertiaryContainer = TextPrimary,
    background = MidnightBg,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = MidnightSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = MidnightBg,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = MidnightSurfaceHigh,
    surfaceContainerHigh = MidnightSurfaceHighest,
    surfaceContainerHighest = MidnightSurfaceHighest,
    outline = MidnightOutline,
    outlineVariant = MidnightOutlineSubtle,
    error = ArcadeCoral,
    onError = DarkOnAccent,
    errorContainer = ArcadeCoralContainer,
    onErrorContainer = ArcadeCoral
)

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun FateRouletteTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MidnightArcadeColorScheme,
        typography = AppTypography,
        shapes = ExpressiveShapes,
        content = content
    )
}

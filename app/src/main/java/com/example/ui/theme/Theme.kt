package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/*
 * 화면의 색은 룰렛에서만 나온다. 버튼, 스위치, 글자는 먹색(어두운 화면에서는 흰색)으로 통일해
 * 어떤 칸의 색이 깔려도 어울리고 잘 읽힌다.
 */
private val LightColors = lightColorScheme(
    primary = Ink,
    onPrimary = Color.White,
    primaryContainer = LightInset,
    onPrimaryContainer = Ink,
    secondary = Ink,
    onSecondary = Color.White,
    secondaryContainer = Ink,
    onSecondaryContainer = Color.White,
    tertiary = Ink,
    onTertiary = Color.White,
    background = LightPage,
    onBackground = Ink,
    surface = LightCard,
    onSurface = Ink,
    surfaceVariant = LightInset,
    onSurfaceVariant = LightMuted,
    surfaceTint = LightCard,
    surfaceContainerLowest = LightCard,
    surfaceContainerLow = LightPage,
    surfaceContainer = LightCard,
    surfaceContainerHigh = LightPage,
    surfaceContainerHighest = LightInset,
    inverseSurface = Ink,
    inverseOnSurface = Color.White,
    inversePrimary = Color(0xFFFFD65A),
    outline = LightMuted,
    outlineVariant = LightLine,
    error = LightAlert,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = DarkText,
    onPrimary = Ink,
    primaryContainer = DarkInset,
    onPrimaryContainer = DarkText,
    secondary = DarkText,
    onSecondary = Ink,
    secondaryContainer = DarkText,
    onSecondaryContainer = Ink,
    tertiary = DarkText,
    onTertiary = Ink,
    background = DarkPage,
    onBackground = DarkText,
    surface = DarkCard,
    onSurface = DarkText,
    surfaceVariant = DarkInset,
    onSurfaceVariant = DarkMuted,
    surfaceTint = DarkCard,
    surfaceContainerLowest = DarkPage,
    surfaceContainerLow = DarkPage,
    surfaceContainer = DarkCard,
    surfaceContainerHigh = DarkCard,
    surfaceContainerHighest = DarkInset,
    inverseSurface = DarkText,
    inverseOnSurface = Ink,
    inversePrimary = Ink,
    outline = DarkMuted,
    outlineVariant = DarkLine,
    error = DarkAlert,
    onError = Ink
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun FateRouletteTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) =
    AppTheme(if (dark) DarkColors else LightColors, content)

/** 칸의 색이 화면 전체에 깔리는 결과와 시상식용. 밝고 어두운 설정과 관계없이 먹색 글자를 쓴다. */
@Composable
fun SliceColorTheme(color: Color, content: @Composable () -> Unit) = AppTheme(
    LightColors.copy(
        background = color,
        surface = Color.White.copy(alpha = 0.5f),
        surfaceVariant = Color.White.copy(alpha = 0.5f),
        primaryContainer = Color.White.copy(alpha = 0.5f),
        onSurfaceVariant = Ink.copy(alpha = 0.78f),
        outlineVariant = Ink.copy(alpha = 0.25f)
    ),
    content
)

@Composable
private fun AppTheme(colors: ColorScheme, content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = colors, typography = AppTypography, shapes = AppShapes) {
        CompositionLocalProvider(LocalContentColor provides colors.onBackground, content = content)
    }

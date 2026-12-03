package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalDynamicTrackColors = staticCompositionLocalOf { DynamicTrackColors() }

private val NocturneShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun NocturneTheme(
    dynamicColors: DynamicTrackColors = DynamicTrackColors(),
    content: @Composable () -> Unit,
) {
    val animatedAccent by animateColorAsState(
        targetValue = dynamicColors.accent,
        animationSpec = tween(durationMillis = 500),
        label = "accentColor",
    )
    val animatedTop by animateColorAsState(
        targetValue = dynamicColors.gradientTop,
        animationSpec = tween(durationMillis = 600),
        label = "gradientTop",
    )
    val animatedMid by animateColorAsState(
        targetValue = dynamicColors.gradientMid,
        animationSpec = tween(durationMillis = 600),
        label = "gradientMid",
    )
    val animatedMini by animateColorAsState(
        targetValue = dynamicColors.miniPlayerTint,
        animationSpec = tween(durationMillis = 500),
        label = "miniTint",
    )

    val animatedDynamic = DynamicTrackColors(
        accent = animatedAccent,
        gradientTop = animatedTop,
        gradientMid = animatedMid,
        miniPlayerTint = animatedMini,
    )

    val colorScheme = darkColorScheme(
        primary = animatedAccent,
        onPrimary = Color(0xFF09090D),
        primaryContainer = animatedTop,
        onPrimaryContainer = NocturneTextPrimary,
        secondary = NocturneIndigo,
        onSecondary = Color(0xFF09090D),
        secondaryContainer = NocturneSurfaceGlass,
        onSecondaryContainer = NocturneTextPrimary,
        tertiary = NocturneRose,
        background = NocturneBackground,
        onBackground = NocturneTextPrimary,
        surface = NocturneSurface,
        onSurface = NocturneTextPrimary,
        surfaceVariant = NocturneSurfaceElevated,
        onSurfaceVariant = NocturneTextSecondary,
        surfaceContainerLowest = NocturneBackground,
        surfaceContainerLow = NocturneSurface,
        surfaceContainer = NocturneSurfaceElevated,
        surfaceContainerHigh = NocturneSurfaceGlass,
        outline = NocturneDivider,
        outlineVariant = Color(0xFF1F1F29),
        error = NocturneError,
        onError = Color(0xFF09090D),
    )

    CompositionLocalProvider(LocalDynamicTrackColors provides animatedDynamic) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NocturneTypography,
            shapes = NocturneShapes,
            content = content,
        )
    }
}

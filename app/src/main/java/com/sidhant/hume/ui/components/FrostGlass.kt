package com.sidhant.hume.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeEffectScope
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

val LocalAppHazeState = staticCompositionLocalOf<HazeState?> { null }
val LocalReduceBlur = staticCompositionLocalOf { false }

@Composable
fun Modifier.optionalHazeSource(state: HazeState): Modifier =
    if (LocalReduceBlur.current) this else hazeSource(state)

val PageGutter = 16.dp

@Composable
fun glassContentColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color.Black else Color.White

@Composable
fun glassIndicatorColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color.Black.copy(alpha = 0.08f)
    } else {
        Color.White.copy(alpha = 0.14f)
    }

@OptIn(ExperimentalHazeApi::class)
fun Modifier.hazeBlurScaled(
    state: HazeState,
    style: HazeStyle = HazeStyle.Unspecified,
    scale: Float = 0.35f,
    block: (HazeEffectScope.() -> Unit)? = null,
): Modifier = hazeEffect(state, style) {
    inputScale = HazeInputScale.Fixed(scale)
    block?.invoke(this)
}

@Composable
fun Modifier.humeGlass(
    shape: Shape,
    hazeState: HazeState? = LocalAppHazeState.current,
    tintAlpha: Float = 0.46f,
    blurRadius: Dp = 20.dp,
): Modifier {
    val reduceBlur = LocalReduceBlur.current
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val baseTint = if (isLight) Color(0xFFF8F9FB) else Color(0xFF15161A)
    val rimBrush = Brush.linearGradient(
        0f to Color.White.copy(alpha = if (isLight) 0.65f else 0.24f),
        0.5f to Color.White.copy(alpha = if (isLight) 0.12f else 0.04f),
        1f to Color.White.copy(alpha = if (isLight) 0.28f else 0.12f),
        start = Offset.Zero,
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
    )
    if (reduceBlur) {
        return clip(shape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f), shape)
            .border(0.75.dp, rimBrush, shape)
    }
    val style = HazeStyle(
        backgroundColor = MaterialTheme.colorScheme.surface,
        tints = listOf(HazeTint(baseTint.copy(alpha = tintAlpha))),
        blurRadius = blurRadius,
        noiseFactor = 0f,
        fallbackTint = HazeTint(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)),
    )
    return clip(shape)
        .then(
            if (hazeState != null) {
                Modifier.hazeBlurScaled(
                    state = hazeState,
                    style = style,
                )
            } else {
                Modifier.background(baseTint.copy(alpha = 0.85f), shape)
            },
        )
        .border(0.75.dp, rimBrush, shape)
}

@Composable
fun Modifier.thumbnailBorder(shape: Shape): Modifier {
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    return border(
        width = 0.75.dp,
        color = if (isLight) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.14f),
        shape = shape,
    )
}

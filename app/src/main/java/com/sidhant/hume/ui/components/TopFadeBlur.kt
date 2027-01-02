package com.sidhant.hume.ui.components

import androidx.compose.animation.core.EaseOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect

private val TopFadeRun = 20.dp
private val TopFadeBlurMax = 22.dp

private val TopFootFadeMask = Brush.verticalGradient(
    colorStops = Array(7) { i ->
        val t = i / 6f
        (0.55f + 0.45f * t) to Color.Black.copy(alpha = 1f - EaseOut.transform(t))
    },
)

@OptIn(ExperimentalHazeApi::class)
@Composable
fun TopFadeBlur(
    hazeState: HazeState,
    pageColor: Color,
    modifier: Modifier = Modifier,
) {
    if (LocalReduceBlur.current) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(topBarHeight() + TopFadeRun)
                .background(
                    Brush.verticalGradient(
                        0f to pageColor,
                        0.6f to pageColor.copy(alpha = 0.9f),
                        1f to Color.Transparent,
                    ),
                ),
        )
        return
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(topBarHeight() + TopFadeRun)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(TopFootFadeMask, blendMode = BlendMode.DstIn)
            }
            .hazeEffect(state = hazeState) {
                backgroundColor = pageColor
                tints = emptyList()
                blurRadius = TopFadeBlurMax
                noiseFactor = 0f
                inputScale = HazeInputScale.Fixed(0.35f)
                progressive = HazeProgressive.verticalGradient(
                    easing = EaseOut,
                    startIntensity = 1f,
                    endIntensity = 0f,
                )
            },
    )
}

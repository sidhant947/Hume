package com.sidhant.hume.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.sidhant.hume.ui.components.FrostedTopBar
import com.sidhant.hume.ui.components.LocalAppHazeState
import com.sidhant.hume.ui.components.TopFadeBlur
import dev.chrisbanes.haze.HazeState

@Composable
fun HumeTopBar(
    title: @Composable () -> Unit,
    onBack: (() -> Unit)? = null,
    transparent: Boolean = false,
    hazeState: HazeState? = LocalAppHazeState.current,
    pageColor: Color = androidx.compose.material3.MaterialTheme.colorScheme.background,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Box(Modifier.fillMaxWidth()) {
        if (!transparent && hazeState != null) {
            TopFadeBlur(hazeState = hazeState, pageColor = pageColor)
        }
        FrostedTopBar(
            title = title,
            onBack = onBack,
            hazeState = hazeState,
            actions = actions,
        )
    }
}

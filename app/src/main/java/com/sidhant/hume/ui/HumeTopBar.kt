@file:OptIn(ExperimentalMaterial3Api::class)

package com.sidhant.hume.ui

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun HumeTopBar(
    title: @Composable () -> Unit,
    onBack: (() -> Unit)? = null,
    large: Boolean = false,
    transparent: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = TopAppBarDefaults.topAppBarColors(
        containerColor = if (transparent) Color.Transparent else MaterialTheme.colorScheme.surface,
        scrolledContainerColor = if (transparent) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer,
    )
    val nav: @Composable () -> Unit = {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        }
    }
    if (large) {
        LargeTopAppBar(
            title = title,
            navigationIcon = nav,
            actions = actions,
            colors = colors,
        )
    } else {
        TopAppBar(
            title = title,
            navigationIcon = nav,
            actions = actions,
            colors = colors,
        )
    }
}

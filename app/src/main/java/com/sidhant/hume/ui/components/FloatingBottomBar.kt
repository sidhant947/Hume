package com.sidhant.hume.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sidhant.hume.ui.theme.AccentRed
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs
import kotlin.math.roundToInt

data class HumeTabItem(
    val label: String,
    val icon: @Composable (Color) -> Unit,
    val badgeCount: Int = 0,
)

private val PillInset = 5.dp
val NavBarGutter = 18.dp
val NavBarLift = 8.dp
private val TabVerticalPadding = 6.dp
private val TabIconSize = 24.dp
private val TabGap = 2.dp
private val FloatingBarFloor = 14.dp
private val TabPillSpring = spring<Float>(dampingRatio = 0.76f, stiffness = 360f)
private const val StretchFactor = 0.14f
private const val SquashFactor = 0.45f

@Composable
fun floatingBottomInsets(): WindowInsets =
    WindowInsets.navigationBars.union(WindowInsets(bottom = FloatingBarFloor))

@Composable
fun FloatingGlassTabBar(
    tabs: List<HumeTabItem>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    onActiveTabTap: () -> Unit = {},
) {
    val pillShape = remember { RoundedCornerShape(percent = 50) }
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val contentTint = glassContentColor()
    val indicatorColor = glassIndicatorColor()

    var dragOffset by remember { mutableFloatStateOf(0f) }
    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    var lastHapticTab by remember { mutableIntStateOf(selectedIndex) }
    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentOnSelect by rememberUpdatedState(onTabSelected)
    val currentLast by rememberUpdatedState(tabs.lastIndex)

    val gapPx = with(density) { 6.dp.toPx() }
    val count = tabs.size
    val tabWidthPx = if (rowSize.width > 0 && count > 0) (rowSize.width - gapPx * (count - 1)) / count else 0f
    val tabStepPx = if (rowSize.width > 0 && count > 0) (rowSize.width + gapPx) / count else 0f
    val currentStep by rememberUpdatedState(tabStepPx)

    val targetOffset = if (tabStepPx > 0f) selectedIndex * tabStepPx + dragOffset else 0f
    val animatedOffset by animateFloatAsState(
        targetValue = targetOffset,
        animationSpec = TabPillSpring,
        label = "floatingPillOffset",
    )
    val lag = if (tabStepPx > 0f) (abs(targetOffset - animatedOffset) / tabStepPx).coerceIn(0f, 1f) else 0f

    LaunchedEffect(selectedIndex) {
        dragOffset = 0f
        lastHapticTab = selectedIndex
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(floatingBottomInsets())
            .padding(horizontal = NavBarGutter)
            .padding(bottom = NavBarLift),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .humeGlass(shape = pillShape, hazeState = hazeState)
                .padding(PillInset),
        ) {
            if (tabWidthPx > 0f) {
                Box(
                    modifier = Modifier
                        .width(with(density) { tabWidthPx.toDp() })
                        .height(with(density) { rowSize.height.toDp() })
                        .graphicsLayer {
                            translationX = animatedOffset
                            scaleX = 1f + lag * StretchFactor
                            scaleY = 1f - lag * StretchFactor * SquashFactor
                        }
                        .clip(pillShape)
                        .background(indicatorColor),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { rowSize = it }
                    .pointerInput(Unit) {
                        var totalDrag = 0f
                        var startIdx = currentSelected
                        detectHorizontalDragGestures(
                            onDragStart = {
                                totalDrag = 0f
                                startIdx = currentSelected
                            },
                            onDragCancel = { dragOffset = 0f },
                            onDragEnd = {
                                val step = currentStep
                                if (step > 0f) {
                                    val next = (startIdx + totalDrag / step).coerceIn(0f, currentLast.toFloat()).roundToInt()
                                    if (next != currentSelected) currentOnSelect(next)
                                }
                                dragOffset = 0f
                            },
                            onHorizontalDrag = { _, delta ->
                                val step = currentStep
                                if (step <= 0f) return@detectHorizontalDragGestures
                                totalDrag += delta
                                val pos = (startIdx + totalDrag / step).coerceIn(0f, currentLast.toFloat())
                                dragOffset = pos * step - currentSelected * step
                                val approx = pos.roundToInt()
                                if (approx != lastHapticTab) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    lastHapticTab = approx
                                }
                            },
                        )
                    },
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { idx, tab ->
                    val selected = idx == selectedIndex
                    val scale by animateFloatAsState(
                        targetValue = if (selected) 1.07f else 1f,
                        animationSpec = TabPillSpring,
                        label = "tabScale",
                    )
                    val tint by animateColorAsState(
                        targetValue = if (selected) contentTint else contentTint.copy(alpha = 0.62f),
                        animationSpec = tween(180),
                        label = "tabTint",
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(pillShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                if (selected) {
                                    onActiveTabTap()
                                } else {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onTabSelected(idx)
                            }
                            .padding(vertical = TabVerticalPadding),
                    ) {
                        Box {
                            Box(
                                modifier = Modifier
                                    .size(TabIconSize)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                tab.icon(tint)
                            }
                            if (tab.badgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 8.dp, y = (-3).dp)
                                        .height(16.dp)
                                        .widthIn(min = 16.dp)
                                        .background(AccentRed, CircleShape)
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (tab.badgeCount > 99) "99+" else tab.badgeCount.toString(),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(TabGap))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                letterSpacing = 0.35.sp,
                            ),
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingGlassSideRail(
    tabs: List<HumeTabItem>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
) {
    val contentTint = glassContentColor()
    val indicatorColor = glassIndicatorColor()
    val shape = RoundedCornerShape(28.dp)
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = modifier
            .padding(start = 12.dp, top = 8.dp, bottom = 12.dp)
            .width(78.dp)
            .humeGlass(shape = shape, hazeState = hazeState)
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        tabs.forEachIndexed { idx, tab ->
            val selected = idx == selectedIndex
            val tint = if (selected) contentTint else contentTint.copy(alpha = 0.62f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (selected) indicatorColor else Color.Transparent)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTabSelected(idx)
                    }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box {
                    Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                        tab.icon(tint)
                    }
                    if (tab.badgeCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 8.dp, y = (-4).dp)
                                .height(16.dp)
                                .widthIn(min = 16.dp)
                                .background(AccentRed, CircleShape)
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (tab.badgeCount > 99) "99+" else tab.badgeCount.toString(),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.4.sp),
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

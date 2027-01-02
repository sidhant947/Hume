@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.sidhant.hume.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sidhant.hume.data.App
import com.sidhant.hume.data.PackageTask
import com.sidhant.hume.ui.ExpressiveEmptyState
import com.sidhant.hume.ui.HumeTopBar
import com.sidhant.hume.ui.expressivePress
import com.sidhant.hume.ui.reveal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


@Composable
internal fun CategoriesTab(
    apps: List<App>,
    horizontalMargin: Dp = 16.dp,
    onOpenCategory: (String) -> Unit,
) {
    val categories by produceState(emptyList<Triple<String, Int, List<String>>>(), apps) {
        value = withContext(Dispatchers.Default) {
            val counts = LinkedHashMap<String, Int>()
            val previews = LinkedHashMap<String, MutableList<String>>()
            for (app in apps) {
                for (cat in app.categories) {
                    counts[cat] = (counts[cat] ?: 0) + 1
                    val list = previews.getOrPut(cat) { ArrayList(3) }
                    val icon = app.iconUrl
                    if (list.size < 3 && icon != null && icon !in list) {
                        list.add(icon)
                    }
                }
            }
            val recent = recentlyAddedApps(apps)
            val sorted = counts.entries
                .sortedByDescending { it.value }
                .map { Triple(it.key, it.value, previews[it.key].orEmpty()) }
            if (recent.isNotEmpty()) {
                val recentPreviews = recent.mapNotNull { it.iconUrl }.distinct().take(3)
                listOf(Triple(RECENTLY_ADDED_CATEGORY, recent.size, recentPreviews)) + sorted
            } else {
                sorted
            }
        }
    }
    if (categories.isEmpty()) return
    val hero = categories.first()
    val rest = categories.drop(1)
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current

    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val columns = if (maxWidth >= 840.dp) 3 else 2
        val rows = remember(rest, columns) { rest.chunked(columns) }
        LazyColumn(
            Modifier.fillMaxSize().widthIn(max = 960.dp),
            contentPadding = PaddingValues(horizontal = horizontalMargin, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "cat_hero", contentType = "cat_hero") {
                CategoryHeroCard(
                    name = hero.first,
                    count = hero.second,
                    previews = hero.third,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenCategory(hero.first)
                    },
                    modifier = Modifier.reveal(0),
                )
            }
            itemsIndexed(rows, key = { idx, _ -> "cat_row_$idx" }, contentType = { _, _ -> "cat_row" }) { rowIdx, row ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    row.forEachIndexed { colIdx, (name, count, previews) ->
                        val flatIdx = rowIdx * columns + colIdx
                        val (bg, fg) = when (flatIdx) {
                            0 -> cs.secondaryContainer to cs.onSecondaryContainer
                            1 -> cs.tertiaryContainer to cs.onTertiaryContainer
                            else -> cs.surfaceContainerHigh to cs.onSurface
                        }
                        CategoryGridCard(
                            name = name,
                            count = count,
                            previews = previews,
                            containerColor = bg,
                            contentColor = fg,
                            isTonalHighlight = flatIdx < 2,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenCategory(name)
                            },
                            modifier = Modifier.weight(1f).reveal((flatIdx + 1).coerceAtMost(8)),
                        )
                    }
                    repeat(columns - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryHeroCard(
    name: String,
    count: Int,
    previews: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) 16.dp else 32.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "catHeroCorner",
    )
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(corner),
        color = cs.primaryContainer,
        modifier = modifier.fillMaxWidth().expressivePress(interactionSource),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(cs.primary),
                ) {
                    Icon(
                        categoryIcon(name),
                        contentDescription = null,
                        tint = cs.onPrimary,
                        modifier = Modifier.size(24.dp),
                    )
                }
                if (previews.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        previews.forEach { url ->
                            RemoteImage(
                                url,
                                Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)),
                                maxPx = 160,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    name,
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    color = cs.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                Surface(
                    shape = CircleShape,
                    color = cs.primary,
                ) {
                    Text(
                        "$count apps",
                        style = MaterialTheme.typography.labelLargeEmphasized.copy(fontFeatureSettings = "tnum"),
                        color = cs.onPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryGridCard(
    name: String,
    count: Int,
    previews: List<String>,
    containerColor: Color,
    contentColor: Color,
    isTonalHighlight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) 16.dp else 28.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "catGridCorner",
    )
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(corner),
        color = containerColor,
        modifier = modifier.expressivePress(interactionSource),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isTonalHighlight) contentColor.copy(alpha = 0.14f)
                            else cs.surfaceContainerHighest,
                        ),
                ) {
                    Icon(
                        categoryIcon(name),
                        contentDescription = null,
                        tint = if (isTonalHighlight) contentColor else cs.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (previews.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        previews.take(2).forEach { url ->
                            RemoteImage(
                                url,
                                Modifier.size(24.dp).clip(RoundedCornerShape(8.dp)),
                                maxPx = 96,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                name,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "$count apps",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = if (isTonalHighlight) contentColor.copy(alpha = 0.8f) else cs.onSurfaceVariant,
            )
        }
    }
}


private enum class CategorySort(val label: String) {
    DISCOVER("Discover"),
    RECENT("Recently updated"),
    NAME("A–Z"),
    INSTALLED("Installed"),
}

@Composable
internal fun CategoryScreen(
    category: String,
    apps: List<App>,
    installed: Map<String, Int>,
    cachedApkNames: Set<String>,
    listState: LazyListState,
    headerIcon: ImageVector = categoryIcon(category),
    onBack: () -> Unit,
    onOpen: (App) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val isRecentlyAdded = category == RECENTLY_ADDED_CATEGORY
    var sort by rememberSaveable(category) { mutableStateOf(CategorySort.DISCOVER) }
    var activeOnly by rememberSaveable(category) { mutableStateOf(false) }
    var shuffleSeed by rememberSaveable(category) { mutableIntStateOf(kotlin.random.Random.nextInt()) }
    val shown = remember(apps, sort, installed, activeOnly, shuffleSeed, isRecentlyAdded) {
        if (isRecentlyAdded) return@remember apps
        val nowMs = System.currentTimeMillis()
        val base = if (activeOnly) apps.filterNot { it.isStale(nowMs) } else apps
        when (sort) {
            CategorySort.DISCOVER -> base.shuffled(kotlin.random.Random(shuffleSeed)).sortedBy { it.isStale(nowMs) }
            CategorySort.RECENT -> base.sortedByDescending { it.lastUpdated }
            CategorySort.NAME -> base.sortedBy { it.name.lowercase() }
            CategorySort.INSTALLED -> base.filter { it.packageName in installed }.sortedBy { it.name.lowercase() }
        }
    }
    val installedCount = remember(apps, installed) { apps.count { it.packageName in installed } }
    val scrolled by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 120 }
    }
    val showScrollTop by remember(listState) { derivedStateOf { listState.firstVisibleItemIndex > 4 } }
    val cs = MaterialTheme.colorScheme
    Scaffold(
        topBar = {
            HumeTopBar(
                onBack = onBack,
                title = {
                    AnimatedVisibility(scrolled, enter = fadeIn(), exit = fadeOut()) {
                        Text(category, style = MaterialTheme.typography.titleLargeEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
            )
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = showScrollTop,
                enter = scaleIn(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeIn(),
                exit = scaleOut(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut(),
            ) {
                FloatingActionButton(
                    onClick = {
                        scope.launch {
                            if (listState.firstVisibleItemIndex > 15) listState.scrollToItem(5)
                            listState.animateScrollToItem(0)
                        }
                    },
                    containerColor = cs.primaryContainer,
                    contentColor = cs.onPrimaryContainer,
                ) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Scroll to top")
                }
            }
        },
    ) { inner ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.TopCenter) {
            val horizontalMargin = if (maxWidth >= 600.dp) 24.dp else 16.dp
            LazyColumn(
                Modifier.fillMaxSize().widthIn(max = 960.dp),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                contentPadding = PaddingValues(start = horizontalMargin, end = horizontalMargin, top = 8.dp, bottom = 32.dp),
            ) {
                item(key = "cat_detail_header", contentType = "cat_header") {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(cs.primaryContainer),
                            ) {
                                Icon(
                                    headerIcon,
                                    contentDescription = null,
                                    tint = cs.onPrimaryContainer,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    category,
                                    style = MaterialTheme.typography.headlineMediumEmphasized,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    if (installedCount > 0) "${shown.size} apps · $installedCount installed" else "${shown.size} apps",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = cs.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                if (isRecentlyAdded) {
                    item(key = "cat_spacer") {
                        Spacer(Modifier.height(8.dp))
                    }
                } else {
                    item(key = "cat_sort_chips", contentType = "chip_row") {
                        LazyRow(
                            contentPadding = PaddingValues(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(CategorySort.entries, key = { it.name }) { option ->
                                FilterChip(
                                    selected = sort == option,
                                    onClick = {
                                        if (option == CategorySort.DISCOVER && sort == CategorySort.DISCOVER) {
                                            shuffleSeed = kotlin.random.Random.nextInt()
                                        } else {
                                            sort = option
                                        }
                                        scope.launch { listState.scrollToItem(0) }
                                    },
                                    label = { Text(option.label, maxLines = 1, softWrap = false) },
                                )
                            }
                            item(key = "active_only") {
                                FilterChip(
                                    selected = activeOnly,
                                    onClick = {
                                        activeOnly = !activeOnly
                                        scope.launch { listState.scrollToItem(0) }
                                    },
                                    label = { Text("Active", maxLines = 1, softWrap = false) },
                                )
                            }
                        }
                    }
                }
                if (shown.isEmpty()) {
                    item(key = "cat_empty", contentType = "empty") {
                        ExpressiveEmptyState(
                            icon = Icons.Default.Search,
                            title = when {
                                sort == CategorySort.INSTALLED && activeOnly -> "No active installed apps in $category"
                                sort == CategorySort.INSTALLED -> "No installed apps in $category"
                                activeOnly -> "No active apps in $category"
                                else -> "No apps in $category"
                            },
                        )
                    }
                } else {
                    itemsIndexed(shown, key = { _, it -> it.packageName }, contentType = { _, _ -> "app_row" }) { index, app ->
                        AppRow(
                            app = app,
                            index = index,
                            count = shown.size,
                            installedCode = installed[app.packageName],
                            cachedApkNames = cachedApkNames,
                            modifier = Modifier.reveal(index),
                        ) { onOpen(app) }
                    }
                }
            }
        }
    }
}


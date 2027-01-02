package com.sidhant.hume.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sidhant.hume.data.App
import com.sidhant.hume.ui.components.LocalAppHazeState
import com.sidhant.hume.ui.components.humeGlass
import com.sidhant.hume.ui.components.optionalHazeSource
import com.sidhant.hume.ui.components.thumbnailBorder
import com.sidhant.hume.ui.components.topBarContentPadding
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun CategoriesTab(
    apps: List<App>,
    horizontalMargin: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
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
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    val startPad = contentPadding.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr)

    BoxWithConstraints(Modifier.fillMaxSize().padding(start = startPad), contentAlignment = Alignment.TopCenter) {
        val columns = if (maxWidth >= 840.dp) 3 else 2
        val rows = remember(rest, columns) { rest.chunked(columns) }
        LazyColumn(
            Modifier.fillMaxSize().widthIn(max = 960.dp),
            contentPadding = PaddingValues(
                start = horizontalMargin,
                end = horizontalMargin,
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "cat_title", contentType = "title") {
                Text(
                    "Categories",
                    style = MaterialTheme.typography.displayLarge,
                    color = cs.onBackground,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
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
                        CategoryGridCard(
                            name = name,
                            count = count,
                            previews = previews,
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
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceVariant,
        modifier = modifier.fillMaxWidth().expressivePress(interactionSource),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(cs.primary),
                ) {
                    Icon(
                        categoryIcon(name),
                        contentDescription = null,
                        tint = cs.onPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                if (previews.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        previews.forEach { url ->
                            RemoteImage(
                                url,
                                Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .thumbnailBorder(RoundedCornerShape(8.dp)),
                                maxPx = 160,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = cs.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .background(cs.primary, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        "$count apps",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.W700,
                            fontFeatureSettings = "tnum",
                        ),
                        color = cs.onPrimary,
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceVariant,
        modifier = modifier.expressivePress(interactionSource),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(cs.surfaceContainerHighest),
                ) {
                    Icon(
                        categoryIcon(name),
                        contentDescription = null,
                        tint = cs.onBackground,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (previews.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        previews.take(2).forEach { url ->
                            RemoteImage(
                                url,
                                Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .thumbnailBorder(RoundedCornerShape(6.dp)),
                                maxPx = 96,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                name,
                style = MaterialTheme.typography.titleMedium,
                color = cs.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "$count apps",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = cs.onSurfaceVariant,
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
    val hazeState = remember { HazeState() }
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
    CompositionLocalProvider(LocalAppHazeState provides hazeState) {
        Box(Modifier.fillMaxSize()) {
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .optionalHazeSource(hazeState)
                    .background(cs.background),
                contentAlignment = Alignment.TopCenter,
            ) {
                val horizontalMargin = if (maxWidth >= 600.dp) 24.dp else 16.dp
                LazyColumn(
                    Modifier.fillMaxSize().widthIn(max = 960.dp),
                    state = listState,
                    contentPadding = PaddingValues(
                        start = horizontalMargin,
                        end = horizontalMargin,
                        top = topBarContentPadding(),
                        bottom = 36.dp,
                    ),
                ) {
                    item(key = "cat_detail_header", contentType = "cat_header") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cs.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        ) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(cs.primary),
                                ) {
                                    Icon(
                                        headerIcon,
                                        contentDescription = null,
                                        tint = cs.onPrimary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        category,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = cs.onBackground,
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
                    if (!isRecentlyAdded) {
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
                                        shape = CircleShape,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = cs.primary,
                                            selectedLabelColor = cs.onPrimary,
                                            containerColor = cs.surfaceVariant,
                                            labelColor = cs.onBackground,
                                        ),
                                        border = null,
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
                                        shape = CircleShape,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = cs.primary,
                                            selectedLabelColor = cs.onPrimary,
                                            containerColor = cs.surfaceVariant,
                                            labelColor = cs.onBackground,
                                        ),
                                        border = null,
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
                                showTrailingStatusIfRelevant = true,
                                modifier = Modifier.reveal(index),
                            ) { onOpen(app) }
                        }
                    }
                }
            }
            HumeTopBar(
                hazeState = hazeState,
                onBack = onBack,
                title = {
                    AnimatedVisibility(scrolled, enter = fadeIn(), exit = fadeOut()) {
                        Text(category, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
            )
            AnimatedVisibility(
                visible = showScrollTop,
                enter = scaleIn(spring(dampingRatio = 0.78f, stiffness = 420f)) + fadeIn(),
                exit = scaleOut(spring(dampingRatio = 0.9f, stiffness = 420f)) + fadeOut(),
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            ) {
                Surface(
                    onClick = {
                        scope.launch {
                            if (listState.firstVisibleItemIndex > 15) listState.scrollToItem(5)
                            listState.animateScrollToItem(0)
                        }
                    },
                    shape = CircleShape,
                    color = Color.Transparent,
                    modifier = Modifier.size(44.dp).humeGlass(CircleShape, hazeState = hazeState),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Scroll to top", tint = cs.onBackground)
                    }
                }
            }
        }
    }
}

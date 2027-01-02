@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.sidhant.hume.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sidhant.hume.data.ApkInstaller
import com.sidhant.hume.data.App
import com.sidhant.hume.data.AppVersion
import com.sidhant.hume.data.PackageTask
import com.sidhant.hume.data.SourceResolver
import com.sidhant.hume.ui.ExpressiveEmptyState
import com.sidhant.hume.ui.ExpressiveSectionTitle
import com.sidhant.hume.ui.expressivePress
import com.sidhant.hume.ui.reveal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


@Composable
internal fun ExploreTab(
    apps: List<App>,
    installed: Map<String, Int>,
    recentSearches: List<String>,
    cachedApkNames: Set<String>,
    updates: List<Pair<App, AppVersion>>,
    query: String,
    listState: LazyListState,
    searchState: LazyListState,
    isRefreshing: Boolean,
    horizontalMargin: Dp = 16.dp,
    onQuery: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onOpen: (App) -> Unit,
    onRefresh: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenApps: () -> Unit,
    onAddRepoUrl: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val searching = query.isNotBlank()
    var searchFocused by remember { mutableStateOf(false) }
    var searchInstalledOnly by rememberSaveable { mutableStateOf(false) }
    var searchActiveOnly by rememberSaveable { mutableStateOf(false) }
    var debouncedQuery by remember { mutableStateOf(query) }
    LaunchedEffect(query) {
        if (query.isBlank()) {
            debouncedQuery = ""
        } else {
            delay(160)
            debouncedQuery = query
        }
    }
    val updatePkgs = remember(updates) { updates.mapTo(HashSet()) { it.first.packageName } }
    val results by produceState(emptyList<App>(), apps, debouncedQuery, installed, searchInstalledOnly, searchActiveOnly) {
        val q = debouncedQuery.trim()
        value = if (q.isEmpty()) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                apps.filter { app ->
                    if (searchInstalledOnly && app.packageName !in installed) return@filter false
                    if (searchActiveOnly && app.isStale()) return@filter false
                    app.name.contains(q, true) ||
                        app.packageName.contains(q, true) ||
                        app.summary.contains(q, true) ||
                        app.authorName?.contains(q, true) == true ||
                        app.categories.any { it.contains(q, true) }
                }.sortedWith(
                    compareByDescending<App> { it.name.startsWith(q, true) }
                        .thenByDescending { it.name.contains(q, true) }
                        .thenByDescending { !it.isStale() }
                        .thenByDescending { it.featureGraphicUrl != null || it.screenshots.isNotEmpty() }
                        .thenByDescending { it.lastUpdated },
                )
            }
        }
    }
    val topCategories by produceState(emptyList<String>(), apps) {
        value = withContext(Dispatchers.Default) {
            apps.asSequence()
                .flatMap { it.categories }
                .groupingBy { it }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .take(8)
                .map { it.key }
        }
    }
    var discoverSeed by rememberSaveable { mutableIntStateOf(kotlin.random.Random.nextInt()) }
    data class ExploreSections(
        val spotlights: List<App> = emptyList(),
        val freshPicks: List<App> = emptyList(),
        val newlyAdded: List<App> = emptyList(),
        val popular: List<App> = emptyList(),
        val popularGames: List<App> = emptyList(),
    )
    val sections by produceState(ExploreSections(), discoverSeed, apps) {
        value = withContext(Dispatchers.Default) {
            val pool = apps.filter {
                !it.isStale() && it.featureGraphicUrl != null && it.summary.isNotEmpty()
            }
            val spotlights = if (pool.isNotEmpty()) {
                pool.shuffled(kotlin.random.Random(discoverSeed)).take(5)
            } else {
                apps.filter { !it.isStale() && it.iconUrl != null }.take(1)
            }
            val spotlightPkgs = spotlights.mapTo(HashSet()) { it.packageName }
            val freshPicks = apps.filter {
                it.packageName !in spotlightPkgs &&
                    !it.isStale() &&
                    it.iconUrl != null
            }.shuffled(kotlin.random.Random(discoverSeed)).take(21)
            val freshPkgs = freshPicks.mapTo(HashSet()) { it.packageName }
            val newlyAdded = apps.filter {
                it.packageName !in spotlightPkgs &&
                    it.packageName !in freshPkgs &&
                    it.added > 0L &&
                    it.summary.isNotEmpty() &&
                    it.iconUrl != null
            }.sortedWith(
                compareByDescending<App> { it.added }
                    .thenByDescending { it.lastUpdated }
                    .thenByDescending { it.featureGraphicUrl != null },
            ).take(30)
            val byPkg = apps.associateBy { it.packageName }
            val popular = essentialPackages.mapNotNull { byPkg[it] }.filter { !it.isStale() }
            val popularGames = popularGamePackages.mapNotNull { byPkg[it] }.filter { !it.isStale() }
            ExploreSections(spotlights, freshPicks, newlyAdded, popular, popularGames)
        }
    }
    val spotlights = sections.spotlights
    val freshPicks = sections.freshPicks
    val newlyAdded = sections.newlyAdded
    val popular = sections.popular
    val popularGames = sections.popularGames
    val activeListState = if (searching) searchState else listState
    LaunchedEffect(activeListState.isScrollInProgress) {
        if (activeListState.isScrollInProgress) focusManager.clearFocus()
    }
    LaunchedEffect(debouncedQuery, searchInstalledOnly, searchActiveOnly) {
        if (debouncedQuery.isNotBlank()) searchState.scrollToItem(0)
    }
    val showScrollTop by remember(activeListState) {
        derivedStateOf { activeListState.firstVisibleItemIndex > 4 }
    }

    val searchBar: @Composable () -> Unit = {
        TextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalMargin, vertical = 8.dp)
                .onFocusChanged { searchFocused = it.isFocused },
            placeholder = { Text("Search apps", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQuery("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            shape = CircleShape,
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        )
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.fillMaxSize().widthIn(max = 960.dp)) {
            searchBar()
            if (searching) {
                val pastedRepoUrl = remember(query) {
                    query.trim().takeIf { SourceResolver.parseRepo(it) != null }
                }
                if (pastedRepoUrl != null) {
                    FilledTonalButton(
                        onClick = {
                            focusManager.clearFocus()
                            onAddRepoUrl(pastedRepoUrl)
                        },
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = ButtonDefaults.SmallContentPadding,
                        modifier = Modifier.padding(horizontal = horizontalMargin).padding(bottom = 8.dp),
                    ) {
                        Text("Add repo from URL", maxLines = 1, softWrap = false)
                    }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = horizontalMargin)
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${results.size} result${if (results.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                    FilterChip(
                        selected = searchInstalledOnly,
                        onClick = { searchInstalledOnly = !searchInstalledOnly },
                        label = { Text("Installed", maxLines = 1, softWrap = false) },
                    )
                    FilterChip(
                        selected = searchActiveOnly,
                        onClick = { searchActiveOnly = !searchActiveOnly },
                        label = { Text("Active", maxLines = 1, softWrap = false) },
                    )
                }
                if (results.isEmpty()) {
                    val hasFilters = searchInstalledOnly || searchActiveOnly
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        ExpressiveEmptyState(
                            icon = Icons.Default.Search,
                            title = "No apps match \"${query.trim()}\"",
                            body = if (hasFilters) {
                                "No matches with the active filters."
                            } else {
                                "Try a different name, author, category, or package ID."
                            },
                        )
                        if (hasFilters) {
                            TextButton(
                                onClick = {
                                    searchInstalledOnly = false
                                    searchActiveOnly = false
                                },
                            ) {
                                Text("Clear filters")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        state = searchState,
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                        contentPadding = PaddingValues(start = horizontalMargin, end = horizontalMargin, top = 4.dp, bottom = 32.dp),
                    ) {
                        itemsIndexed(results, key = { _, it -> it.packageName }, contentType = { _, _ -> "app_row" }) { index, app ->
                            AppRow(
                                app = app,
                                index = index,
                                count = results.size,
                                installedCode = installed[app.packageName],
                                hasUpdate = app.packageName in updatePkgs,
                                cachedApkNames = cachedApkNames,
                                modifier = Modifier.reveal(index),
                            ) {
                                focusManager.clearFocus()
                                onOpen(app)
                            }
                        }
                    }
                }
            } else {
                val pullState = rememberPullToRefreshState()
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    state = pullState,
                    onRefresh = {
                        discoverSeed = kotlin.random.Random.nextInt()
                        onRefresh()
                    },
                    indicator = {
                        PullToRefreshDefaults.LoadingIndicator(
                            state = pullState,
                            isRefreshing = isRefreshing,
                            modifier = Modifier.align(Alignment.TopCenter),
                        )
                    },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding = PaddingValues(top = 0.dp, bottom = 32.dp),
                    ) {
                        if (searchFocused && recentSearches.isNotEmpty()) {
                            item(key = "recent_searches", contentType = "chip_row") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = horizontalMargin),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                ) {
                                    items(recentSearches, key = { "recent:$it" }) { term ->
                                        AssistChip(
                                            onClick = { onQuery(term) },
                                            label = { Text(term, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        )
                                    }
                                    item(key = "clear_recent") {
                                        TextButton(onClick = onClearRecentSearches) {
                                            Text("Clear")
                                        }
                                    }
                                }
                            }
                        }
                        if (topCategories.isNotEmpty()) {
                            item(key = "quick_categories", contentType = "chip_row") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = horizontalMargin),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(bottom = 8.dp),
                                ) {
                                    items(topCategories, key = { "qcat:$it" }) { category ->
                                        AssistChip(
                                            onClick = { onOpenCategory(category) },
                                            label = { Text(category, maxLines = 1, softWrap = false) },
                                        )
                                    }
                                }
                            }
                        }
                        item(key = "status_banner", contentType = "banner") {
                            ExploreStatusBanner(
                                apps = apps,
                                updates = updates,
                                horizontalMargin = horizontalMargin,
                                onOpenApps = onOpenApps,
                            )
                        }
                        if (spotlights.isNotEmpty()) {
                            item(key = "spotlight_carousel", contentType = "carousel") {
                                val pagerState = rememberPagerState(pageCount = { spotlights.size })
                                Column(Modifier.fillMaxWidth()) {
                                    HorizontalPager(
                                        state = pagerState,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) { page ->
                                        val app = spotlights[page]
                                        FeatureSpotlight(
                                            app = app,
                                            onOpen = { onOpen(app) },
                                            modifier = Modifier.padding(horizontal = horizontalMargin, vertical = 8.dp).reveal(0),
                                        )
                                    }
                                    if (spotlights.size > 1) {
                                        Row(
                                            Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            repeat(spotlights.size) { idx ->
                                                val selected = pagerState.currentPage == idx
                                                val dotWidth by animateDpAsState(
                                                    targetValue = if (selected) 20.dp else 6.dp,
                                                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                                    label = "dotWidth",
                                                )
                                                val dotColor by animateColorAsState(
                                                    targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                                    label = "dotColor",
                                                )
                                                Box(
                                                    Modifier
                                                        .height(6.dp)
                                                        .width(dotWidth)
                                                        .clip(CircleShape)
                                                        .background(dotColor),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (freshPicks.isNotEmpty()) {
                            item(key = "fresh_header", contentType = "header") {
                                ExpressiveSectionTitle(
                                    "Explore",
                                    subtitle = "Random picks from the catalog",
                                    horizontalPadding = horizontalMargin,
                                )
                            }
                            item(key = "fresh_row", contentType = "cluster_row") {
                                CompactAppClusterRow(freshPicks, "fresh", horizontalMargin, onOpen)
                            }
                        }
                        if (newlyAdded.isNotEmpty()) {
                            item(key = "new_header", contentType = "header") {
                                ExpressiveSectionTitle(
                                    "Newly added",
                                    subtitle = "Latest additions to the catalog",
                                    horizontalPadding = horizontalMargin,
                                    onMore = { onOpenCategory(RECENTLY_ADDED_CATEGORY) },
                                )
                            }
                            item(key = "new_row", contentType = "cluster_row") {
                                CompactAppClusterRow(newlyAdded, "new", horizontalMargin, onOpen)
                            }
                        }
                        if (popular.isNotEmpty()) {
                            item(key = "popular_header", contentType = "header") {
                                ExpressiveSectionTitle(
                                    "Popular picks",
                                    subtitle = "Trusted open-source essentials",
                                    horizontalPadding = horizontalMargin,
                                )
                            }
                            itemsIndexed(popular, key = { _, it -> "popular:${it.packageName}" }, contentType = { _, _ -> "app_row" }) { index, app ->
                                Box(Modifier.padding(horizontal = horizontalMargin, vertical = 1.dp)) {
                                    AppRow(
                                        app = app,
                                        index = index,
                                        count = popular.size,
                                        installedCode = installed[app.packageName],
                                        hasUpdate = app.packageName in updatePkgs,
                                        cachedApkNames = cachedApkNames,
                                        modifier = Modifier.reveal(index),
                                    ) { onOpen(app) }
                                }
                            }
                        }
                        if (popularGames.isNotEmpty()) {
                            item(key = "popular_games_header", contentType = "header") {
                                ExpressiveSectionTitle(
                                    "Popular games",
                                    subtitle = "Open-source games & emulators",
                                    horizontalPadding = horizontalMargin,
                                    onMore = { onOpenCategory("Games") },
                                )
                            }
                            itemsIndexed(popularGames, key = { _, it -> "popgame:${it.packageName}" }, contentType = { _, _ -> "app_row" }) { index, app ->
                                Box(Modifier.padding(horizontal = horizontalMargin, vertical = 1.dp)) {
                                    AppRow(
                                        app = app,
                                        index = index,
                                        count = popularGames.size,
                                        installedCode = installed[app.packageName],
                                        hasUpdate = app.packageName in updatePkgs,
                                        cachedApkNames = cachedApkNames,
                                        modifier = Modifier.reveal(index),
                                    ) { onOpen(app) }
                                }
                            }
                        }
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = showScrollTop,
            enter = scaleIn(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeIn(),
            exit = scaleOut(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomEnd).padding(horizontalMargin),
        ) {
            FloatingActionButton(
                onClick = {
                    scope.launch {
                        if (activeListState.firstVisibleItemIndex > 15) activeListState.scrollToItem(5)
                        activeListState.animateScrollToItem(0)
                    }
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Scroll to top")
            }
        }
    }
}


@Composable
private fun FeatureSpotlight(app: App, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val interactionSource = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onOpen()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(32.dp),
        color = cs.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth().height(208.dp).expressivePress(interactionSource),
    ) {
        Box(Modifier.fillMaxSize()) {
            RemoteImage(
                app.featureGraphicUrl ?: app.screenshots.firstOrNull() ?: app.iconUrl,
                Modifier.fillMaxSize(),
                maxPx = 900,
                preferRgb565 = app.featureGraphicUrl != null || app.screenshots.isNotEmpty(),
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.1f),
                        0.45f to Color.Black.copy(alpha = 0.35f),
                        1f to Color.Black.copy(alpha = 0.85f),
                    ),
                ),
            )
            Surface(
                shape = CircleShape,
                color = cs.primaryContainer.copy(alpha = 0.92f),
                modifier = Modifier.align(Alignment.TopStart).padding(16.dp),
            ) {
                Text(
                    "Featured",
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    color = cs.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            Row(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RemoteImage(
                    app.effectiveIconUrl(),
                    Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)),
                    maxPx = 160,
                    fallbackLabel = app.name,
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        app.name,
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        app.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactAppClusterRow(
    apps: List<App>,
    keyPrefix: String,
    horizontalMargin: Dp = 16.dp,
    onOpen: (App) -> Unit,
) {
    val columns = remember(apps) { apps.chunked(3) }
    LazyRow(
        contentPadding = PaddingValues(horizontal = horizontalMargin),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        itemsIndexed(
            columns,
            key = { idx, col -> "$keyPrefix:${col.firstOrNull()?.packageName ?: idx}" },
        ) { colIdx, col ->
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.width(292.dp).reveal(colIdx),
            ) {
                col.forEach { app ->
                    CompactAppClusterItem(app = app, onOpen = { onOpen(app) })
                }
            }
        }
    }
}

@Composable
private fun CompactAppClusterItem(
    app: App,
    onOpen: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onOpen()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .expressivePress(interactionSource),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(10.dp),
        ) {
            RemoteImage(
                app.effectiveIconUrl(),
                Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)),
                maxPx = 160,
                fallbackLabel = app.name,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    app.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (app.categories.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        app.categories.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreStatusBanner(
    apps: List<App>,
    updates: List<Pair<App, AppVersion>>,
    horizontalMargin: Dp,
    onOpenApps: () -> Unit,
) {
    val activeTask by remember(apps) {
        ApkInstaller.tasks.map { tasks ->
            val entry = tasks.entries.firstOrNull { (_, t) ->
                t is PackageTask.Downloading || t is PackageTask.Installing || t is PackageTask.Queued
            } ?: return@map null
            val appName = apps.firstOrNull { it.packageName == entry.key }?.name ?: entry.key
            appName to entry.value
        }.distinctUntilChanged()
    }.collectAsState(initial = null)
    if (activeTask == null && updates.isEmpty()) return
    Surface(
        onClick = onOpenApps,
        shape = RoundedCornerShape(20.dp),
        color = if (activeTask != null) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalMargin, vertical = 8.dp),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    if (activeTask != null) {
                        val (name, t) = activeTask!!
                        Text(
                            when (t) {
                                is PackageTask.Downloading -> "Downloading $name"
                                is PackageTask.Installing -> "Installing $name"
                                else -> "Queued $name"
                            },
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (t is PackageTask.Downloading && t.progress != null) {
                            Text(
                                "${(t.progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    } else {
                        Text(
                            if (updates.size == 1) "1 update available" else "${updates.size} updates available",
                            style = MaterialTheme.typography.titleSmallEmphasized.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            updates.take(3).joinToString(", ") { it.first.name },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(
                    "View",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = if (activeTask != null) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
            val dl = activeTask?.second as? PackageTask.Downloading
            if (dl != null) {
                Spacer(Modifier.height(8.dp))
                if (dl.progress == null) {
                    LinearWavyProgressIndicator(Modifier.fillMaxWidth())
                } else {
                    LinearWavyProgressIndicator(progress = { dl.progress }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}


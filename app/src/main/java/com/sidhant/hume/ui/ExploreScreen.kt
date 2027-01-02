@file:OptIn(ExperimentalMaterial3Api::class)

package com.sidhant.hume.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sidhant.hume.data.ApkInstaller
import com.sidhant.hume.data.App
import com.sidhant.hume.data.AppVersion
import com.sidhant.hume.data.PackageTask
import com.sidhant.hume.data.SourceResolver
import com.sidhant.hume.ui.components.humeGlass
import com.sidhant.hume.ui.components.thumbnailBorder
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
    isRefreshing: Boolean,
    horizontalMargin: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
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
    val activeListState = listState
    LaunchedEffect(activeListState.isScrollInProgress) {
        if (activeListState.isScrollInProgress) focusManager.clearFocus()
    }
    LaunchedEffect(debouncedQuery, searchInstalledOnly, searchActiveOnly) {
        if (debouncedQuery.isNotBlank() && activeListState.firstVisibleItemIndex > 1) {
            activeListState.scrollToItem(0)
        }
    }
    val showScrollTop by remember(activeListState) {
        derivedStateOf { activeListState.firstVisibleItemIndex > 4 }
    }
    val topPad = contentPadding.calculateTopPadding()
    val bottomPad = contentPadding.calculateBottomPadding()
    val startPad = contentPadding.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr)
    val cs = MaterialTheme.colorScheme

    val searchBar: @Composable () -> Unit = {
        TextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalMargin, vertical = 6.dp)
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
                focusedContainerColor = cs.surfaceVariant,
                unfocusedContainerColor = cs.surfaceVariant,
                focusedTextColor = cs.onBackground,
                unfocusedTextColor = cs.onBackground,
                focusedLeadingIconColor = cs.onSurfaceVariant,
                unfocusedLeadingIconColor = cs.onSurfaceVariant,
                focusedPlaceholderColor = cs.onSurfaceVariant,
                unfocusedPlaceholderColor = cs.onSurfaceVariant,
            ),
        )
    }

    val pullState = rememberPullToRefreshState()
    Box(Modifier.fillMaxSize().padding(start = startPad), contentAlignment = Alignment.TopCenter) {
        PullToRefreshBox(
            isRefreshing = !searching && isRefreshing,
            state = pullState,
            onRefresh = {
                if (!searching) {
                    discoverSeed = kotlin.random.Random.nextInt()
                    onRefresh()
                }
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    Modifier.fillMaxSize().widthIn(max = 960.dp),
                    state = listState,
                    contentPadding = PaddingValues(top = topPad, bottom = bottomPad + 16.dp),
                ) {
                    if (!searching) {
                        item(key = "large_title", contentType = "title") {
                            Text(
                                "Explore",
                                style = MaterialTheme.typography.displayLarge,
                                color = cs.onBackground,
                                modifier = Modifier.padding(horizontal = horizontalMargin).padding(bottom = 8.dp),
                            )
                        }
                    }
                    item(key = "search_bar", contentType = "search") {
                        searchBar()
                    }
                    if (searchFocused && recentSearches.isNotEmpty()) {
                        item(key = "recent_searches", contentType = "chip_row") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = horizontalMargin),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(bottom = 6.dp),
                            ) {
                                items(recentSearches, key = { "recent:$it" }) { term ->
                                    AssistChip(
                                        onClick = { onQuery(term) },
                                        label = { Text(term, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        shape = CircleShape,
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = cs.surfaceVariant,
                                            labelColor = cs.onBackground,
                                        ),
                                        border = null,
                                    )
                                }
                                item(key = "clear_recent") {
                                    TextButton(onClick = onClearRecentSearches) { Text("Clear") }
                                }
                            }
                        }
                    }
                    if (searching) {
                        val pastedRepoUrl = query.trim().takeIf { SourceResolver.parseRepo(it) != null }
                        if (pastedRepoUrl != null) {
                            item(key = "add_repo_url", contentType = "action") {
                                TextButton(
                                    onClick = {
                                        focusManager.clearFocus()
                                        onAddRepoUrl(pastedRepoUrl)
                                    },
                                    modifier = Modifier.padding(horizontal = horizontalMargin).padding(bottom = 4.dp),
                                ) {
                                    Text("Add repo from URL", fontWeight = FontWeight.W700)
                                }
                            }
                        }
                        item(key = "search_filters", contentType = "chip_row") {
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
                                    color = cs.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 4.dp),
                                )
                                FilterChip(
                                    selected = searchInstalledOnly,
                                    onClick = { searchInstalledOnly = !searchInstalledOnly },
                                    label = { Text("Installed", maxLines = 1, softWrap = false) },
                                    shape = CircleShape,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = cs.primary,
                                        selectedLabelColor = cs.onPrimary,
                                        containerColor = cs.surfaceVariant,
                                        labelColor = cs.onBackground,
                                    ),
                                    border = null,
                                )
                                FilterChip(
                                    selected = searchActiveOnly,
                                    onClick = { searchActiveOnly = !searchActiveOnly },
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
                                if (searchInstalledOnly || searchActiveOnly) {
                                    TextButton(
                                        onClick = {
                                            searchInstalledOnly = false
                                            searchActiveOnly = false
                                        },
                                    ) {
                                        Text("Clear")
                                    }
                                }
                            }
                        }
                        if (results.isEmpty()) {
                            item(key = "search_empty", contentType = "empty") {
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
                            }
                        } else {
                            itemsIndexed(results, key = { _, it -> "res:${it.packageName}" }, contentType = { _, _ -> "app_row" }) { index, app ->
                                Box(Modifier.padding(horizontal = horizontalMargin)) {
                                    AppRow(
                                        app = app,
                                        index = index,
                                        count = results.size,
                                        installedCode = installed[app.packageName],
                                        hasUpdate = app.packageName in updatePkgs,
                                        cachedApkNames = cachedApkNames,
                                        showTrailingStatusIfRelevant = true,
                                        modifier = Modifier.reveal(index),
                                    ) {
                                        focusManager.clearFocus()
                                        onOpen(app)
                                    }
                                }
                            }
                        }
                    } else {
                        if (topCategories.isNotEmpty()) {
                            item(key = "quick_categories", contentType = "chip_row") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = horizontalMargin),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(bottom = 6.dp),
                                ) {
                                    items(topCategories, key = { "qcat:$it" }) { category ->
                                        AssistChip(
                                            onClick = { onOpenCategory(category) },
                                            label = { Text(category, maxLines = 1, softWrap = false) },
                                            shape = CircleShape,
                                            colors = AssistChipDefaults.assistChipColors(
                                                containerColor = cs.surfaceVariant,
                                                labelColor = cs.onBackground,
                                            ),
                                            border = null,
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
                                            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            repeat(spotlights.size) { idx ->
                                                val selected = pagerState.currentPage == idx
                                                val dotWidth by animateDpAsState(
                                                    targetValue = if (selected) 18.dp else 6.dp,
                                                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
                                                    label = "dotWidth",
                                                )
                                                val dotColor by animateColorAsState(
                                                    targetValue = if (selected) cs.primary else cs.outline,
                                                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 500f),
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
                                    "Discover",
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
                                Box(Modifier.padding(horizontal = horizontalMargin)) {
                                    AppRow(
                                        app = app,
                                        index = index,
                                        count = popular.size,
                                        installedCode = installed[app.packageName],
                                        hasUpdate = app.packageName in updatePkgs,
                                        cachedApkNames = cachedApkNames,
                                        showTrailingStatusIfRelevant = true,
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
                                Box(Modifier.padding(horizontal = horizontalMargin)) {
                                    AppRow(
                                        app = app,
                                        index = index,
                                        count = popularGames.size,
                                        installedCode = installed[app.packageName],
                                        hasUpdate = app.packageName in updatePkgs,
                                        cachedApkNames = cachedApkNames,
                                        showTrailingStatusIfRelevant = true,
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
            enter = scaleIn(spring(dampingRatio = 0.78f, stiffness = 420f)) + fadeIn(),
            exit = scaleOut(spring(dampingRatio = 0.9f, stiffness = 420f)) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = horizontalMargin, bottom = bottomPad + 12.dp),
        ) {
            Surface(
                onClick = {
                    scope.launch {
                        if (activeListState.firstVisibleItemIndex > 15) activeListState.scrollToItem(5)
                        activeListState.animateScrollToItem(0)
                    }
                },
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier.size(44.dp).humeGlass(CircleShape, hazeState = null),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Scroll to top", tint = cs.onBackground)
                }
            }
        }
    }
}

@Composable
private fun FeatureSpotlight(app: App, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val interactionSource = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(18.dp)
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onOpen()
        },
        interactionSource = interactionSource,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .height(212.dp)
            .thumbnailBorder(shape)
            .expressivePress(interactionSource),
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
                        0f to Color.Black.copy(alpha = 0.05f),
                        0.45f to Color.Black.copy(alpha = 0.25f),
                        1f to Color.Black.copy(alpha = 0.85f),
                    ),
                ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp)
                    .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                    .border(0.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    "FEATURED",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
            Row(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RemoteImage(
                    app.effectiveIconUrl(),
                    Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(0.75.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
                    maxPx = 160,
                    fallbackLabel = app.name,
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        app.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        app.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f),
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
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(
            columns,
            key = { idx, col -> "$keyPrefix:${col.firstOrNull()?.packageName ?: idx}" },
        ) { colIdx, col ->
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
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
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().expressivePress(interactionSource),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(10.dp),
        ) {
            RemoteImage(
                app.effectiveIconUrl(),
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .thumbnailBorder(RoundedCornerShape(11.dp)),
                maxPx = 160,
                fallbackLabel = app.name,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    app.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (app.categories.isNotEmpty()) {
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
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onOpenApps,
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceVariant,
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
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (t is PackageTask.Downloading && t.progress != null) {
                            Text(
                                "${(t.progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = cs.onSurfaceVariant,
                            )
                        }
                    } else {
                        Text(
                            if (updates.size == 1) "1 update available" else "${updates.size} updates available",
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            color = cs.onBackground,
                        )
                        Text(
                            updates.take(3).joinToString(", ") { it.first.name },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(
                    "View",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onBackground,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
            val dl = activeTask?.second as? PackageTask.Downloading
            if (dl != null) {
                Spacer(Modifier.height(8.dp))
                if (dl.progress == null) {
                    LinearProgressIndicator(Modifier.fillMaxWidth().clip(CircleShape), color = cs.primary, trackColor = cs.outline)
                } else {
                    LinearProgressIndicator(progress = { dl.progress }, modifier = Modifier.fillMaxWidth().clip(CircleShape), color = cs.primary, trackColor = cs.outline, drawStopIndicator = {})
                }
            }
        }
    }
}

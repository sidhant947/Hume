package com.sidhant.hume

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sidhant.hume.data.ApkInspector
import com.sidhant.hume.data.ApkInstaller
import com.sidhant.hume.data.App
import com.sidhant.hume.data.AppRatingSummary
import com.sidhant.hume.data.AppVersion
import com.sidhant.hume.data.HumeBackupData
import com.sidhant.hume.data.HumePrefs
import com.sidhant.hume.data.ImageCache
import com.sidhant.hume.data.InstalledSnapshot
import com.sidhant.hume.data.PackageTask
import com.sidhant.hume.data.SourceResolver
import com.sidhant.hume.data.UpdateCheckJobService
import com.sidhant.hume.data.loadCatalog
import com.sidhant.hume.data.loadReviews
import com.sidhant.hume.data.refreshCatalog
import com.sidhant.hume.data.refreshReviews
import com.sidhant.hume.ui.*
import com.sidhant.hume.ui.components.FloatingGlassSideRail
import com.sidhant.hume.ui.components.FloatingGlassTabBar
import com.sidhant.hume.ui.components.HumeTabItem
import com.sidhant.hume.ui.components.LocalAppHazeState
import com.sidhant.hume.ui.components.LocalReduceBlur
import com.sidhant.hume.ui.components.floatingBottomInsets
import com.sidhant.hume.ui.components.humeGlass
import com.sidhant.hume.ui.components.optionalHazeSource
import com.sidhant.hume.ui.components.topBarContentPadding
import com.sidhant.hume.ui.components.topBarHeight
import com.sidhant.hume.ui.theme.HumeTheme
import dev.chrisbanes.haze.HazeState
import androidx.compose.foundation.layout.asPaddingValues
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

class MainActivity : ComponentActivity() {
    private var pendingSharedUrl by mutableStateOf<String?>(null)
    private var pendingOpenTab by mutableStateOf<MainTab?>(null)

    private fun extractSharedRepoUrl(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_SEND) return null
        val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return null
        return Regex("""https?://\S+""").findAll(text)
            .map { it.value.trimEnd('.', ',', ';', ')', ']') }
            .firstOrNull { SourceResolver.parseRepo(it) != null }
    }

    private fun extractOpenTab(intent: Intent?): MainTab? =
        if (intent?.getStringExtra(UpdateCheckJobService.EXTRA_OPEN_TAB) == "apps") MainTab.APPS else null

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedRepoUrl(intent)?.let { pendingSharedUrl = it }
        extractOpenTab(intent)?.let { pendingOpenTab = it }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ImageCache.init(cacheDir)
        SourceResolver.init(cacheDir)
        ApkInstaller.refreshCachedApkIndex(cacheDir)
        pendingSharedUrl = extractSharedRepoUrl(intent)
        pendingOpenTab = extractOpenTab(intent)
        enableEdgeToEdge()
        setContent {
            val prefs = remember { getSharedPreferences(HumePrefs.PREFS_NAME, MODE_PRIVATE) }
            var themeMode by rememberSaveable {
                val saved = prefs.getString("theme", "system") ?: "system"
                mutableStateOf(if (saved == "amoled") "dark" else saved)
            }
            var githubToken by rememberSaveable { mutableStateOf(prefs.getString("github_token", "") ?: "") }
            var favorites by remember {
                mutableStateOf(prefs.getStringSet("favorites", emptySet())?.toSet().orEmpty())
            }
            var hiddenApps by remember {
                mutableStateOf(prefs.getStringSet("hidden_apps", emptySet())?.toSet().orEmpty())
            }
            var autoDeleteApk by rememberSaveable {
                mutableStateOf(prefs.getBoolean("auto_delete_apk", true))
            }
            var includePrereleases by rememberSaveable {
                mutableStateOf(prefs.getBoolean("include_prereleases", false))
            }
            var installMethod by rememberSaveable {
                mutableStateOf(prefs.getString("install_method", "standard") ?: "standard")
            }
            var bgCheckEnabled by rememberSaveable {
                mutableStateOf(prefs.getBoolean("bg_check_enabled", false))
            }
            var bgCheckWifiOnly by rememberSaveable {
                mutableStateOf(prefs.getBoolean("bg_check_wifi_only", true))
            }
            var bgCheckHours by rememberSaveable {
                mutableIntStateOf(prefs.getInt("bg_check_hours", 12).takeIf { it in setOf(6, 12, 24) } ?: 12)
            }
            var bgAutoUpdate by rememberSaveable {
                mutableStateOf(prefs.getBoolean("bg_auto_update", false))
            }
            var reduceBlur by rememberSaveable {
                mutableStateOf(prefs.getBoolean("reduce_blur", false))
            }
            var restoreNonce by remember { mutableIntStateOf(0) }
            LaunchedEffect(autoDeleteApk, installMethod) {
                ApkInstaller.autoDeleteAfterInstall = autoDeleteApk
                ApkInstaller.installMethod = installMethod
            }
            LaunchedEffect(bgCheckEnabled, bgCheckWifiOnly, bgCheckHours) {
                UpdateCheckJobService.schedule(this@MainActivity, bgCheckEnabled, bgCheckWifiOnly, bgCheckHours)
            }
            HumeTheme(
                darkTheme = when (themeMode) {
                    "light" -> false
                    "dark" -> true
                    else -> isSystemInDarkTheme()
                },
            ) {
                CompositionLocalProvider(LocalReduceBlur provides reduceBlur) {
                HumeApp(
                    themeMode = themeMode,
                    reduceBlur = reduceBlur,
                    githubToken = githubToken,
                    autoDeleteApk = autoDeleteApk,
                    includePrereleases = includePrereleases,
                    installMethod = installMethod,
                    bgCheckEnabled = bgCheckEnabled,
                    bgCheckWifiOnly = bgCheckWifiOnly,
                    bgCheckHours = bgCheckHours,
                    bgAutoUpdate = bgAutoUpdate,
                    favorites = favorites,
                    hiddenApps = hiddenApps,
                    prefs = prefs,
                    restoreNonce = restoreNonce,
                    sharedRepoUrl = pendingSharedUrl,
                    onConsumeSharedUrl = { pendingSharedUrl = null },
                    openTabRequest = pendingOpenTab,
                    onConsumeOpenTab = { pendingOpenTab = null },
                    onThemeMode = {
                        themeMode = it
                        prefs.edit().putString("theme", it).apply()
                    },
                    onReduceBlur = {
                        reduceBlur = it
                        prefs.edit().putBoolean("reduce_blur", it).apply()
                    },
                    onGithubToken = {
                        githubToken = it
                        prefs.edit().putString("github_token", it).apply()
                        SourceResolver.clearCache()
                    },
                    onAutoDeleteApk = {
                        autoDeleteApk = it
                        prefs.edit().putBoolean("auto_delete_apk", it).apply()
                    },
                    onIncludePrereleases = {
                        includePrereleases = it
                        prefs.edit().putBoolean("include_prereleases", it).apply()
                    },
                    onInstallMethod = {
                        installMethod = it
                        prefs.edit().putString("install_method", it).apply()
                    },
                    onBgCheckEnabled = {
                        bgCheckEnabled = it
                        prefs.edit().putBoolean("bg_check_enabled", it).apply()
                    },
                    onBgCheckWifiOnly = {
                        bgCheckWifiOnly = it
                        prefs.edit().putBoolean("bg_check_wifi_only", it).apply()
                    },
                    onBgCheckHours = {
                        bgCheckHours = it
                        prefs.edit().putInt("bg_check_hours", it).apply()
                    },
                    onBgAutoUpdate = {
                        bgAutoUpdate = it
                        prefs.edit().putBoolean("bg_auto_update", it).apply()
                    },
                    onBackupImported = { data ->
                        themeMode = data.themeMode
                        reduceBlur = data.reduceBlur
                        autoDeleteApk = data.autoDeleteApk
                        includePrereleases = data.includePrereleases
                        installMethod = data.installMethod
                        bgCheckEnabled = data.bgCheckEnabled
                        bgCheckWifiOnly = data.bgCheckWifiOnly
                        bgCheckHours = data.bgCheckHours
                        bgAutoUpdate = data.bgAutoUpdate
                        favorites = data.favorites
                        hiddenApps = data.hiddenApps
                        SourceResolver.clearCache()
                        restoreNonce++
                    },
                    onToggleFavorite = { pkg ->
                        val next = if (pkg in favorites) favorites - pkg else favorites + pkg
                        favorites = next
                        prefs.edit().putStringSet("favorites", next).apply()
                    },
                    onToggleHidden = { pkg ->
                        val next = if (pkg in hiddenApps) hiddenApps - pkg else hiddenApps + pkg
                        hiddenApps = next
                        prefs.edit().putStringSet("hidden_apps", next).apply()
                    },
                )
                }
            }
        }
    }
}

sealed interface LoadState {
    data object Loading : LoadState
    data class Loaded(val apps: List<App>) : LoadState
    data class Failed(val message: String) : LoadState
}

enum class MainTab { EXPLORE, CATEGORIES, APPS }

@Composable
fun HumeApp(
    themeMode: String,
    reduceBlur: Boolean,
    githubToken: String,
    autoDeleteApk: Boolean,
    includePrereleases: Boolean,
    installMethod: String,
    bgCheckEnabled: Boolean,
    bgCheckWifiOnly: Boolean,
    bgCheckHours: Int,
    bgAutoUpdate: Boolean,
    favorites: Set<String>,
    hiddenApps: Set<String>,
    prefs: android.content.SharedPreferences,
    restoreNonce: Int,
    sharedRepoUrl: String?,
    onConsumeSharedUrl: () -> Unit,
    openTabRequest: MainTab?,
    onConsumeOpenTab: () -> Unit,
    onThemeMode: (String) -> Unit,
    onReduceBlur: (Boolean) -> Unit,
    onGithubToken: (String) -> Unit,
    onAutoDeleteApk: (Boolean) -> Unit,
    onIncludePrereleases: (Boolean) -> Unit,
    onInstallMethod: (String) -> Unit,
    onBgCheckEnabled: (Boolean) -> Unit,
    onBgCheckWifiOnly: (Boolean) -> Unit,
    onBgCheckHours: (Int) -> Unit,
    onBgAutoUpdate: (Boolean) -> Unit,
    onBackupImported: (HumeBackupData) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleHidden: (String) -> Unit,
) {
    val context = LocalContext.current
    var state by remember { mutableStateOf<LoadState>(LoadState.Loading) }
    var query by rememberSaveable { mutableStateOf("") }
    var recentSearches by remember {
        mutableStateOf(
            prefs.getString("recent_searches", "")
                .orEmpty()
                .split('\n')
                .filter { it.isNotBlank() },
        )
    }
    val recordSearch: (String) -> Unit = { raw ->
        val q = raw.trim()
        if (q.length >= 2) {
            val next = (listOf(q) + recentSearches.filterNot { it.equals(q, ignoreCase = true) }).take(6)
            recentSearches = next
            prefs.edit().putString("recent_searches", next.joinToString("\n")).apply()
        }
    }
    val clearRecentSearches: () -> Unit = {
        recentSearches = emptyList()
        prefs.edit().remove("recent_searches").apply()
    }
    var customRepos by remember { mutableStateOf(HumePrefs.loadCustomRepos(prefs)) }
    var ignoredUpdates by remember { mutableStateOf(HumePrefs.loadIgnoredUpdates(prefs)) }
    var pinnedVersions by remember { mutableStateOf(HumePrefs.loadPinnedVersions(prefs)) }
    var apkFilters by remember { mutableStateOf(HumePrefs.loadApkFilters(prefs)) }
    var releaseTitleFilters by remember { mutableStateOf(HumePrefs.loadReleaseTitleFilters(prefs)) }
    var prereleaseApps by remember { mutableStateOf(HumePrefs.loadPrereleaseApps(prefs)) }
    var pinnedCerts by remember { mutableStateOf(HumePrefs.loadPinnedCerts(prefs)) }
    LaunchedEffect(restoreNonce) {
        if (restoreNonce > 0) {
            customRepos = HumePrefs.loadCustomRepos(prefs)
            ignoredUpdates = HumePrefs.loadIgnoredUpdates(prefs)
            pinnedVersions = HumePrefs.loadPinnedVersions(prefs)
            apkFilters = HumePrefs.loadApkFilters(prefs)
            releaseTitleFilters = HumePrefs.loadReleaseTitleFilters(prefs)
            prereleaseApps = HumePrefs.loadPrereleaseApps(prefs)
            pinnedCerts = HumePrefs.loadPinnedCerts(prefs)
        }
    }
    LaunchedEffect(pinnedCerts) {
        ApkInstaller.pinnedCerts = pinnedCerts
    }
    var addRepoOpen by rememberSaveable { mutableStateOf(false) }
    var addRepoInitialUrl by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(sharedRepoUrl) {
        if (!sharedRepoUrl.isNullOrBlank()) {
            addRepoInitialUrl = sharedRepoUrl
            addRepoOpen = true
            onConsumeSharedUrl()
        }
    }
    val saveCustomRepos: (List<App>) -> Unit = { list ->
        customRepos = list
        HumePrefs.saveCustomRepos(prefs, list)
    }
    val savePinnedVersion: (String, String?) -> Unit = { pkg, ver ->
        val next = if (ver.isNullOrBlank()) pinnedVersions - pkg else pinnedVersions + (pkg to ver)
        pinnedVersions = next
        HumePrefs.savePinnedVersions(prefs, next)
    }
    val saveApkFilter: (String, String?) -> Unit = { pkg, regex ->
        val trimmed = regex?.trim().orEmpty()
        val next = if (trimmed.isEmpty()) apkFilters - pkg else apkFilters + (pkg to trimmed)
        apkFilters = next
        HumePrefs.saveApkFilters(prefs, next)
    }
    val saveReleaseTitleFilter: (String, String?) -> Unit = { pkg, regex ->
        val trimmed = regex?.trim().orEmpty()
        val next = if (trimmed.isEmpty()) releaseTitleFilters - pkg else releaseTitleFilters + (pkg to trimmed)
        releaseTitleFilters = next
        HumePrefs.saveReleaseTitleFilters(prefs, next)
    }
    val savePrereleaseApp: (String, Boolean) -> Unit = { pkg, enabled ->
        val next = if (enabled) prereleaseApps + pkg else prereleaseApps - pkg
        prereleaseApps = next
        HumePrefs.savePrereleaseApps(prefs, next)
    }
    val savePinnedCert: (String, String?) -> Unit = { pkg, hash ->
        val norm = hash?.let(ApkInspector::normalizeCertHash).orEmpty()
        val next = if (norm.isEmpty()) pinnedCerts - pkg else pinnedCerts + (pkg to norm)
        pinnedCerts = next
        HumePrefs.savePinnedCerts(prefs, next)
    }
    val clearIgnoredUpdates: () -> Unit = {
        ignoredUpdates = emptyMap()
        prefs.edit().remove("ignored_updates").apply()
    }
    var activeTab by rememberSaveable { mutableStateOf(MainTab.EXPLORE) }
    var selectedPackage by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedAuthor by rememberSaveable { mutableStateOf<String?>(null) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(openTabRequest) {
        if (openTabRequest != null) {
            activeTab = openTabRequest
            selectedPackage = null
            selectedCategory = null
            selectedAuthor = null
            settingsOpen = false
            onConsumeOpenTab()
        }
    }
    var attempt by remember { mutableIntStateOf(0) }
    val installedSnapshot by ApkInstaller.observeInstalledSnapshot(context)
        .collectAsState(initial = InstalledSnapshot())
    val installed = installedSnapshot.codes
    val installedNames = installedSnapshot.names
    val cachedApkNames by ApkInstaller.cachedApkNames.collectAsState()
    val resolvedPackages by ApkInstaller.resolvedPackages.collectAsState()
    LaunchedEffect(resolvedPackages) {
        if (resolvedPackages.isEmpty()) return@LaunchedEffect
        var changed = false
        val updated = customRepos.map { app ->
            val realPkg = resolvedPackages[app.packageName]
            if (realPkg != null && realPkg != app.packageName) {
                changed = true
                if (selectedPackage == app.packageName) selectedPackage = realPkg
                app.copy(packageName = realPkg)
            } else {
                app
            }
        }
        if (changed) saveCustomRepos(updated)
    }
    var updates by remember { mutableStateOf<List<Pair<App, AppVersion>>>(emptyList()) }
    var lastSkipped by remember { mutableStateOf<Pair<App, AppVersion>?>(null) }
    val skipUpdate: (String, String) -> Unit = { pkg, ver ->
        val skippedEntry = updates.firstOrNull { (app, _) -> app.packageName == pkg }
        val next = ignoredUpdates + (pkg to ver)
        ignoredUpdates = next
        HumePrefs.saveIgnoredUpdates(prefs, next)
        updates = updates.filterNot { (app, _) -> app.packageName == pkg }
        if (skippedEntry != null) lastSkipped = skippedEntry
    }
    val undoSkipUpdate: () -> Unit = {
        val entry = lastSkipped
        if (entry != null) {
            val next = ignoredUpdates - entry.first.packageName
            ignoredUpdates = next
            HumePrefs.saveIgnoredUpdates(prefs, next)
            if (updates.none { it.first.packageName == entry.first.packageName }) {
                updates = listOf(entry) + updates
            }
            lastSkipped = null
        }
    }
    LaunchedEffect(lastSkipped) {
        if (lastSkipped != null) {
            delay(4500)
            lastSkipped = null
        }
    }
    var isRefreshing by remember { mutableStateOf(false) }
    var isInstallingSaved by remember { mutableStateOf(false) }
    var reviews by remember { mutableStateOf<Map<String, AppRatingSummary>>(emptyMap()) }
    LaunchedEffect(Unit) {
        val cachedReviews = loadReviews(context)
        if (cachedReviews.isNotEmpty()) reviews = cachedReviews
        refreshReviews(context.filesDir, prefs)?.let { reviews = it }
    }
    val homeListState = rememberLazyListState()
    val categoryListState = rememberLazyListState()
    val authorListState = rememberLazyListState()
    val appsListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                ApkInstaller.onHostResume(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(attempt) {
        state = LoadState.Loading
        val cached = loadCatalog(context)
        if (cached.isNotEmpty()) {
            state = LoadState.Loaded(cached)
        } else {
            val freshCatalog = refreshCatalog(context.filesDir, prefs)
            if (freshCatalog != null) {
                state = LoadState.Loaded(freshCatalog)
            } else {
                state = LoadState.Failed("Could not load app catalog")
            }
        }
    }

    val checkUpdates: (Boolean, Boolean) -> Unit = { force, refreshCatalogToo ->
        if (!isRefreshing) {
            scope.launch {
                isRefreshing = true
                if (refreshCatalogToo) {
                    val freshCatalog = refreshCatalog(context.filesDir, prefs)
                    if (freshCatalog != null) {
                        state = LoadState.Loaded(freshCatalog)
                    }
                    refreshReviews(context.filesDir, prefs)?.let { reviews = it }
                }
                val loadedApps = (state as? LoadState.Loaded)?.apps?.let { customRepos + it }
                if (loadedApps != null) {
                    if (force) SourceResolver.clearCache()
                    val repoSiblings = SourceResolver.siblingsByRepo(loadedApps)
                    val installedCatalogApps = loadedApps.filter { it.packageName in installed && it.packageName !in pinnedVersions && it.packageName !in hiddenApps }
                    val sem = Semaphore(4)
                    val found = coroutineScope {
                        installedCatalogApps.map { app ->
                            async {
                                sem.withPermit {
                                    val res = SourceResolver.resolve(
                                        sourceCode = app.sourceCode,
                                        githubToken = githubToken,
                                        forceRefresh = force,
                                        forUpdateCheck = true,
                                        packageName = app.packageName,
                                        siblingPackages = SourceResolver.siblingsFor(repoSiblings, app.sourceCode),
                                        includePrereleases = includePrereleases || app.packageName in prereleaseApps,
                                        apkFilterRegex = apkFilters[app.packageName],
                                        releaseTitleRegex = releaseTitleFilters[app.packageName],
                                    )
                                    val latest = res.latest ?: return@withPermit null
                                    if (ignoredUpdates[app.packageName] == latest.versionName) return@withPermit null
                                    val curName = installedNames[app.packageName]
                                    if (SourceResolver.isNewerVersion(curName, latest.versionName)) {
                                        app to latest
                                    } else {
                                        null
                                    }
                                }
                            }
                        }.awaitAll().filterNotNull()
                    }
                    updates = found
                    HumePrefs.saveCachedUpdates(prefs, found.map { (a, v) -> a.packageName to v })
                }
                isRefreshing = false
            }
        }
    }

    LaunchedEffect(state, installed, customRepos, pinnedVersions, apkFilters, releaseTitleFilters, includePrereleases, prereleaseApps) {
        val loadedApps = (state as? LoadState.Loaded)?.apps?.let { customRepos + it } ?: return@LaunchedEffect
        val installedCatalogApps = loadedApps.filter { it.packageName in installed && it.packageName !in pinnedVersions }
        if (installedCatalogApps.isNotEmpty() && updates.isEmpty()) {
            val cachedMap = HumePrefs.loadCachedUpdates(prefs)
            val hydrated = installedCatalogApps.mapNotNull { app ->
                val v = cachedMap[app.packageName] ?: return@mapNotNull null
                if (app.packageName in hiddenApps || ignoredUpdates[app.packageName] == v.versionName) return@mapNotNull null
                if (SourceResolver.isNewerVersion(installedNames[app.packageName], v.versionName)) app to v else null
            }
            if (hydrated.isNotEmpty()) {
                updates = hydrated
            } else {
                checkUpdates(false, false)
            }
        } else {
            updates = updates.filter { (app, v) ->
                app.packageName in installed &&
                    app.packageName !in pinnedVersions &&
                    ignoredUpdates[app.packageName] != v.versionName &&
                    SourceResolver.isNewerVersion(installedNames[app.packageName], v.versionName)
            }
        }
    }

    val apps = (state as? LoadState.Loaded)?.apps?.let { customRepos + it }
    val selected = remember(apps, selectedPackage) {
        selectedPackage?.let { pkg -> apps?.firstOrNull { it.packageName == pkg } }
    }

    val hasOverlay = selected != null || selectedAuthor != null || selectedCategory != null || settingsOpen
    var backProgress by remember { mutableFloatStateOf(0f) }
    PredictiveBackHandler(enabled = hasOverlay) { progress ->
        try {
            progress.collect { event ->
                backProgress = event.progress
            }
            when {
                selected != null -> selectedPackage = null
                selectedAuthor != null -> selectedAuthor = null
                selectedCategory != null -> selectedCategory = null
                settingsOpen -> settingsOpen = false
            }
        } catch (_: CancellationException) {
        } finally {
            backProgress = 0f
        }
    }
    BackHandler(enabled = !hasOverlay && activeTab != MainTab.EXPLORE) {
        activeTab = MainTab.EXPLORE
    }
    var barHidden by remember { mutableStateOf(false) }
    LaunchedEffect(activeTab) { barHidden = false }
    val barScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -10f) barHidden = true
                else if (available.y > 10f) barHidden = false
                return Offset.Zero
            }
        }
    }
    val barOffsetFraction by animateFloatAsState(
        targetValue = if (barHidden && lastSkipped == null) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
        label = "barTuck",
    )

    val mainHaze = remember { HazeState() }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        when (val s = state) {
            LoadState.Loading -> LoadingScreen()
            is LoadState.Failed -> ErrorScreen(s.message) { attempt++ }
            is LoadState.Loaded -> {
                val rawAllApps = remember(s.apps, customRepos) { customRepos + s.apps }
                val allApps = remember(rawAllApps, hiddenApps) {
                    if (hiddenApps.isEmpty()) rawAllApps else rawAllApps.filterNot { it.packageName in hiddenApps }
                }
                val visibleCustomRepos = remember(customRepos, hiddenApps) {
                    if (hiddenApps.isEmpty()) customRepos else customRepos.filterNot { it.packageName in hiddenApps }
                }
                val visibleUpdates = remember(updates, hiddenApps) {
                    if (hiddenApps.isEmpty()) updates else updates.filterNot { it.first.packageName in hiddenApps }
                }
                val repoSiblings = remember(allApps) { SourceResolver.siblingsByRepo(allApps) }
                var lastApp by remember { mutableStateOf<App?>(null) }
                selected?.let { lastApp = it }
                var lastCategory by remember { mutableStateOf<String?>(null) }
                selectedCategory?.let { lastCategory = it }
                var lastAuthor by remember { mutableStateOf<String?>(null) }
                selectedAuthor?.let { lastAuthor = it }
                val savedStateHolder = rememberSaveableStateHolder()

                val tabItems = remember(updates.size) {
                    listOf(
                        HumeTabItem(
                            label = "Explore",
                            icon = { tint -> Icon(Icons.Default.Home, contentDescription = "Explore", tint = tint) },
                        ),
                        HumeTabItem(
                            label = "Categories",
                            icon = { tint -> Icon(Icons.Default.Menu, contentDescription = "Categories", tint = tint) },
                        ),
                        HumeTabItem(
                            label = "Apps",
                            icon = { tint -> Icon(painterResource(R.drawable.ic_apps), contentDescription = "Apps", tint = tint) },
                            badgeCount = updates.size,
                        ),
                    )
                }

                val onTabSelect: (Int) -> Unit = { idx ->
                    val tab = MainTab.entries[idx]
                    when {
                        tab == MainTab.EXPLORE && activeTab == MainTab.EXPLORE -> {
                            if (query.isNotEmpty()) query = "" else scope.launch { homeListState.animateScrollToItem(0) }
                        }
                        tab == MainTab.APPS && activeTab == MainTab.APPS -> {
                            scope.launch { appsListState.animateScrollToItem(0) }
                        }
                        else -> activeTab = tab
                    }
                }

                CompositionLocalProvider(LocalAppHazeState provides mainHaze) {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 600.dp
                        val horizontalMargin = if (useRail) 24.dp else 16.dp
                        val navBottom = floatingBottomInsets().asPaddingValues().calculateBottomPadding()
                        val contentPadding = PaddingValues(
                            start = if (useRail) 96.dp else 0.dp,
                            top = topBarContentPadding(),
                            bottom = if (useRail) navBottom + 20.dp else navBottom + 86.dp,
                        )

                        Box(
                            Modifier
                                .fillMaxSize()
                                .nestedScroll(barScrollConnection)
                                .optionalHazeSource(mainHaze)
                                .background(MaterialTheme.colorScheme.background),
                        ) {
                            savedStateHolder.SaveableStateProvider(activeTab.name) {
                                when (activeTab) {
                                    MainTab.EXPLORE -> ExploreTab(
                                        apps = allApps,
                                        installed = installed,
                                        recentSearches = recentSearches,
                                        cachedApkNames = cachedApkNames,
                                        updates = updates,
                                        query = query,
                                        listState = homeListState,
                                        isRefreshing = isRefreshing,
                                        horizontalMargin = horizontalMargin,
                                        contentPadding = contentPadding,
                                        onQuery = { query = it },
                                        onClearRecentSearches = clearRecentSearches,
                                        onOpen = {
                                            if (query.isNotBlank()) recordSearch(query)
                                            selectedPackage = it.packageName
                                        },
                                        onRefresh = { checkUpdates(true, true) },
                                        onOpenCategory = {
                                            selectedCategory = it
                                            scope.launch { categoryListState.scrollToItem(0) }
                                        },
                                        onOpenApps = { activeTab = MainTab.APPS },
                                        onAddRepoUrl = { url ->
                                            addRepoInitialUrl = url
                                            addRepoOpen = true
                                        },
                                    )
                                    MainTab.CATEGORIES -> CategoriesTab(
                                        apps = allApps,
                                        horizontalMargin = horizontalMargin,
                                        contentPadding = contentPadding,
                                        onOpenCategory = {
                                            selectedCategory = it
                                            scope.launch { categoryListState.scrollToItem(0) }
                                        },
                                    )
                                    MainTab.APPS -> AppsTab(
                                        updates = visibleUpdates,
                                        installedApps = remember(allApps, installed) {
                                            allApps.filter { it.packageName in installed }
                                                .sortedBy { it.name.lowercase() }
                                        },
                                        customRepos = visibleCustomRepos,
                                        hiddenApps = remember(rawAllApps, hiddenApps) {
                                            if (hiddenApps.isEmpty()) emptyList() else rawAllApps.filter { it.packageName in hiddenApps }
                                        },
                                        savedApps = remember(allApps, favorites) {
                                            if (favorites.isEmpty()) emptyList() else allApps.filter { it.packageName in favorites }
                                        },
                                        installed = installed,
                                        installedNames = installedNames,
                                        ignoredCount = ignoredUpdates.size,
                                        cachedApkNames = cachedApkNames,
                                        isRefreshing = isRefreshing,
                                        isInstallingSaved = isInstallingSaved,
                                        listState = appsListState,
                                        horizontalMargin = horizontalMargin,
                                        contentPadding = contentPadding,
                                        onOpen = { selectedPackage = it.packageName },
                                        onUnhide = onToggleHidden,
                                        onSkipUpdate = skipUpdate,
                                        onClearIgnored = {
                                            clearIgnoredUpdates()
                                            checkUpdates(true, false)
                                        },
                                        onRefreshIndex = { checkUpdates(true, false) },
                                        onInstallAllSaved = { targets ->
                                            if (!isInstallingSaved) {
                                                scope.launch {
                                                    isInstallingSaved = true
                                                    try {
                                                        val sem = Semaphore(4)
                                                        val items = coroutineScope {
                                                            targets.map { app ->
                                                                async {
                                                                    sem.withPermit {
                                                                        val res = SourceResolver.resolve(
                                                                            sourceCode = app.sourceCode,
                                                                            githubToken = githubToken,
                                                                            packageName = app.packageName,
                                                                            siblingPackages = SourceResolver.siblingsFor(repoSiblings, app.sourceCode),
                                                                            includePrereleases = includePrereleases || app.packageName in prereleaseApps,
                                                                            apkFilterRegex = apkFilters[app.packageName],
                                                                            releaseTitleRegex = releaseTitleFilters[app.packageName],
                                                                        )
                                                                        res.latest?.let { app.packageName to it }
                                                                    }
                                                                }
                                                            }.awaitAll().filterNotNull()
                                                        }
                                                        if (items.isNotEmpty()) {
                                                            ApkInstaller.updateAll(context, items)
                                                        }
                                                    } finally {
                                                        isInstallingSaved = false
                                                    }
                                                }
                                            }
                                        },
                                        cacheDir = context.cacheDir,
                                    )
                                }
                            }
                        }

                        val topTitleVisible by remember(activeTab, query) {
                            androidx.compose.runtime.derivedStateOf {
                                when (activeTab) {
                                    MainTab.EXPLORE -> {
                                        query.isNotBlank() || homeListState.firstVisibleItemIndex > 0 || homeListState.firstVisibleItemScrollOffset > 80
                                    }
                                    MainTab.CATEGORIES -> false
                                    MainTab.APPS -> appsListState.firstVisibleItemIndex > 0 || appsListState.firstVisibleItemScrollOffset > 80
                                }
                            }
                        }
                        HumeTopBar(
                            hazeState = mainHaze,
                            title = {
                                AnimatedVisibility(topTitleVisible, enter = fadeIn(tween(180)), exit = fadeOut(tween(140))) {
                                    Text(
                                        when (activeTab) {
                                            MainTab.EXPLORE -> "Explore"
                                            MainTab.CATEGORIES -> "Categories"
                                            MainTab.APPS -> "Apps"
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            },
                            actions = {
                                if (activeTab == MainTab.EXPLORE) {
                                    IconButton(onClick = { addRepoInitialUrl = ""; addRepoOpen = true }) {
                                        Icon(Icons.Default.Add, contentDescription = "Add repo URL")
                                    }
                                }
                                if (activeTab == MainTab.APPS && updates.isNotEmpty()) {
                                    val tasks by ApkInstaller.tasks.collectAsState()
                                    val hasIdleUpdates = remember(updates, tasks) {
                                        updates.any { (app, _) ->
                                            val t = tasks[app.packageName]
                                            t == null || t is PackageTask.Failed || t is PackageTask.Downloaded
                                        }
                                    }
                                    if (hasIdleUpdates) {
                                        TextButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                if (!ApkInstaller.canUsePrivilegedInstaller() && !ApkInstaller.canInstall(context)) {
                                                    ApkInstaller.openInstallSettings(context)
                                                } else {
                                                    ApkInstaller.updateAll(context, updates.map { (a, v) -> a.packageName to v })
                                                }
                                            },
                                        ) {
                                            Text(
                                                "Update all",
                                                fontWeight = FontWeight.W700,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                                if (activeTab == MainTab.APPS) {
                                    if (isRefreshing) {
                                        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onBackground,
                                            )
                                        }
                                    } else {
                                        IconButton(onClick = { checkUpdates(true, false) }) {
                                            Icon(Icons.Default.Refresh, contentDescription = "Check updates")
                                        }
                                    }
                                }
                                IconButton(onClick = { settingsOpen = true }) {
                                    Icon(Icons.Default.Settings, contentDescription = "Settings")
                                }
                            },
                        )

                        if (useRail) {
                            FloatingGlassSideRail(
                                tabs = tabItems,
                                selectedIndex = activeTab.ordinal,
                                onTabSelected = onTabSelect,
                                hazeState = mainHaze,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(top = topBarHeight()),
                            )
                        } else {
                            FloatingGlassTabBar(
                                tabs = tabItems,
                                selectedIndex = activeTab.ordinal,
                                onTabSelected = onTabSelect,
                                hazeState = mainHaze,
                                onActiveTabTap = { onTabSelect(activeTab.ordinal) },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .graphicsLayer {
                                        translationY = barOffsetFraction * 120.dp.toPx()
                                        alpha = 1f - barOffsetFraction * 0.65f
                                    },
                            )
                        }

                        AnimatedVisibility(
                            visible = lastSkipped != null,
                            enter = slideInVertically { it } + fadeIn(tween(180)),
                            exit = slideOutVertically { it } + fadeOut(tween(160)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    bottom = if (useRail) navBottom + 20.dp else navBottom + 88.dp,
                                ),
                        ) {
                            lastSkipped?.let { (app, _) ->
                                Row(
                                    modifier = Modifier
                                        .widthIn(max = 420.dp)
                                        .fillMaxWidth()
                                        .humeGlass(CircleShape, hazeState = mainHaze)
                                        .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "Skipped ${app.name}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = undoSkipUpdate) {
                                        Text("Undo", fontWeight = FontWeight.W700)
                                    }
                                }
                            }
                        }

                        val isTopCategory = selectedCategory != null && selected == null && selectedAuthor == null
                        AnimatedVisibility(
                            visible = selectedCategory != null,
                            enter = slideInHorizontally(spring(dampingRatio = 0.9f, stiffness = 420f)) { it / 3 } + fadeIn(tween(180)),
                            exit = slideOutHorizontally(tween(180)) { it / 3 } + fadeOut(tween(160)),
                            modifier = Modifier.graphicsLayer {
                                if (isTopCategory && backProgress > 0f) {
                                    translationX = backProgress * 48.dp.toPx()
                                    val s = 1f - backProgress * 0.05f
                                    scaleX = s
                                    scaleY = s
                                }
                            },
                        ) {
                            LaunchedEffect(selectedCategory, transition.currentState, transition.targetState) {
                                if (selectedCategory == null && transition.currentState == EnterExitState.PostExit && transition.targetState == EnterExitState.PostExit) {
                                    lastCategory = null
                                }
                            }
                            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                                lastCategory?.let { cat ->
                                    CategoryScreen(
                                        category = cat,
                                        apps = if (cat == RECENTLY_ADDED_CATEGORY) {
                                            recentlyAddedApps(allApps)
                                        } else {
                                            allApps.filter { cat in it.categories }
                                        },
                                        installed = installed,
                                        cachedApkNames = cachedApkNames,
                                        listState = categoryListState,
                                        onBack = { selectedCategory = null },
                                        onOpen = { selectedPackage = it.packageName },
                                    )
                                }
                            }
                        }

                        val isTopAuthor = selectedAuthor != null && selected == null
                        AnimatedVisibility(
                            visible = selectedAuthor != null,
                            enter = slideInHorizontally(spring(dampingRatio = 0.9f, stiffness = 420f)) { it / 3 } + fadeIn(tween(180)),
                            exit = slideOutHorizontally(tween(180)) { it / 3 } + fadeOut(tween(160)),
                            modifier = Modifier.graphicsLayer {
                                if (isTopAuthor && backProgress > 0f) {
                                    translationX = backProgress * 48.dp.toPx()
                                    val s = 1f - backProgress * 0.05f
                                    scaleX = s
                                    scaleY = s
                                }
                            },
                        ) {
                            LaunchedEffect(selectedAuthor, transition.currentState, transition.targetState) {
                                if (selectedAuthor == null && transition.currentState == EnterExitState.PostExit && transition.targetState == EnterExitState.PostExit) {
                                    lastAuthor = null
                                }
                            }
                            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                                lastAuthor?.let { author ->
                                    CategoryScreen(
                                        category = author,
                                        apps = allApps.filter { it.authorName.equals(author, ignoreCase = true) },
                                        installed = installed,
                                        cachedApkNames = cachedApkNames,
                                        listState = authorListState,
                                        headerIcon = Icons.Default.Person,
                                        onBack = { selectedAuthor = null },
                                        onOpen = { selectedPackage = it.packageName },
                                    )
                                }
                            }
                        }

                        val isTopSettings = settingsOpen && selected == null && selectedAuthor == null && selectedCategory == null
                        AnimatedVisibility(
                            visible = settingsOpen,
                            enter = slideInHorizontally(spring(dampingRatio = 0.9f, stiffness = 420f)) { it / 3 } + fadeIn(tween(180)),
                            exit = slideOutHorizontally(tween(180)) { it / 3 } + fadeOut(tween(160)),
                            modifier = Modifier.graphicsLayer {
                                if (isTopSettings && backProgress > 0f) {
                                    translationX = backProgress * 48.dp.toPx()
                                    val s = 1f - backProgress * 0.05f
                                    scaleX = s
                                    scaleY = s
                                }
                            },
                        ) {
                            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                                SettingsScreen(
                                    themeMode = themeMode,
                                    reduceBlur = reduceBlur,
                                    githubToken = githubToken,
                                    autoDeleteApk = autoDeleteApk,
                                    includePrereleases = includePrereleases,
                                    installMethod = installMethod,
                                    bgCheckEnabled = bgCheckEnabled,
                                    bgCheckWifiOnly = bgCheckWifiOnly,
                                    bgCheckHours = bgCheckHours,
                                    bgAutoUpdate = bgAutoUpdate,
                                    prefs = prefs,
                                    onThemeMode = onThemeMode,
                                    onReduceBlur = onReduceBlur,
                                    onGithubToken = onGithubToken,
                                    onAutoDeleteApk = onAutoDeleteApk,
                                    onIncludePrereleases = onIncludePrereleases,
                                    onInstallMethod = onInstallMethod,
                                    onBgCheckEnabled = onBgCheckEnabled,
                                    onBgCheckWifiOnly = onBgCheckWifiOnly,
                                    onBgCheckHours = onBgCheckHours,
                                    onBgAutoUpdate = onBgAutoUpdate,
                                    onBackupImported = onBackupImported,
                                    onBack = { settingsOpen = false },
                                    onRefreshIndex = {
                                        settingsOpen = false
                                        checkUpdates(true, false)
                                    },
                                    cacheDir = context.cacheDir,
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = selected != null,
                            enter = fadeIn(tween(180)) + scaleIn(spring(dampingRatio = 0.9f, stiffness = 420f), 0.94f),
                            exit = fadeOut(tween(150)) + scaleOut(tween(150), 0.95f),
                            modifier = Modifier.graphicsLayer {
                                if (selected != null && backProgress > 0f) {
                                    translationX = backProgress * 48.dp.toPx()
                                    val s = 1f - backProgress * 0.06f
                                    scaleX = s
                                    scaleY = s
                                }
                            },
                        ) {
                            LaunchedEffect(selected, transition.currentState, transition.targetState) {
                                if (selected == null && transition.currentState == EnterExitState.PostExit && transition.targetState == EnterExitState.PostExit) {
                                    lastApp = null
                                }
                            }
                            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                                lastApp?.let { app ->
                                    key(app.packageName) {
                                        val task by remember(app.packageName) {
                                            ApkInstaller.tasks.map { it[app.packageName] }.distinctUntilChanged()
                                        }.collectAsState(initial = ApkInstaller.tasks.value[app.packageName])
                                        AppScreen(
                                            app = app,
                                            installedCode = installed[app.packageName],
                                            installedVersionName = installedNames[app.packageName],
                                            installedPackages = installed.keys,
                                            isFavorite = app.packageName in favorites,
                                            isHidden = app.packageName in hiddenApps,
                                            isCustom = customRepos.any { it.packageName == app.packageName },
                                            onToggleFavorite = { onToggleFavorite(app.packageName) },
                                            onToggleHidden = { onToggleHidden(app.packageName) },
                                            onRemoveCustom = {
                                                saveCustomRepos(customRepos.filterNot { it.packageName == app.packageName })
                                                selectedPackage = null
                                            },
                                            githubToken = githubToken,
                                            siblingPackages = SourceResolver.siblingsFor(repoSiblings, app.sourceCode),
                                            globalIncludePrereleases = includePrereleases,
                                            appIncludePrereleases = app.packageName in prereleaseApps,
                                            apkFilterRegex = apkFilters[app.packageName].orEmpty(),
                                            releaseTitleRegex = releaseTitleFilters[app.packageName].orEmpty(),
                                            pinnedVersion = pinnedVersions[app.packageName],
                                            pinnedCert = pinnedCerts[app.packageName].orEmpty(),
                                            onAppIncludePrereleases = { savePrereleaseApp(app.packageName, it) },
                                            onApkFilterRegex = { saveApkFilter(app.packageName, it) },
                                            onReleaseTitleRegex = { saveReleaseTitleFilter(app.packageName, it) },
                                            onPinnedVersion = { savePinnedVersion(app.packageName, it) },
                                            onPinnedCert = { savePinnedCert(app.packageName, it) },
                                            task = task,
                                            ratingSummary = reviews[app.packageName],
                                            related = remember(allApps, app) {
                                                allApps.filter {
                                                    it.packageName != app.packageName &&
                                                        it.categories.any { c -> c in app.categories }
                                                }.sortedByDescending { it.lastUpdated }.take(10)
                                            },
                                            onBack = { selectedPackage = null },
                                            onOpenRelated = { selectedPackage = it.packageName },
                                            onOpenCategory = {
                                                selectedPackage = null
                                                selectedAuthor = null
                                                settingsOpen = false
                                                selectedCategory = it
                                                scope.launch { categoryListState.scrollToItem(0) }
                                            },
                                            onOpenAuthor = {
                                                selectedPackage = null
                                                selectedCategory = null
                                                settingsOpen = false
                                                selectedAuthor = it
                                                scope.launch { authorListState.scrollToItem(0) }
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        if (addRepoOpen) {
                            AddRepoDialog(
                                githubToken = githubToken,
                                existingApps = allApps,
                                initialUrl = addRepoInitialUrl,
                                onDismiss = {
                                    addRepoOpen = false
                                    addRepoInitialUrl = ""
                                },
                                onAdded = { newApp ->
                                    addRepoOpen = false
                                    addRepoInitialUrl = ""
                                    val existing = allApps.firstOrNull {
                                        it.sourceCode.equals(newApp.sourceCode, ignoreCase = true)
                                    }
                                    if (existing != null) {
                                        selectedPackage = existing.packageName
                                    } else {
                                        saveCustomRepos(listOf(newApp) + customRepos)
                                        selectedPackage = newApp.packageName
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

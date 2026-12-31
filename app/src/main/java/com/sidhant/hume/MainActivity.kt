@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.sidhant.hume

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sidhant.hume.data.AntiFeature
import com.sidhant.hume.data.ApkAsset
import com.sidhant.hume.data.ApkInstaller
import com.sidhant.hume.data.ApkInspector
import com.sidhant.hume.data.ApkReport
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
import rikka.shizuku.Shizuku
import com.sidhant.hume.ui.AppRowTrailingStatus
import com.sidhant.hume.ui.ExpressiveEmptyState
import com.sidhant.hume.ui.ExpressiveSectionTitle
import com.sidhant.hume.ui.HumeTopBar
import com.sidhant.hume.ui.expressivePress
import com.sidhant.hume.ui.iconTonalPair
import com.sidhant.hume.ui.reveal
import com.sidhant.hume.ui.theme.HumeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var pendingSharedUrl by mutableStateOf<String?>(null)

    private fun extractSharedRepoUrl(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_SEND) return null
        val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return null
        return Regex("""https?://\S+""").findAll(text)
            .map { it.value.trimEnd('.', ',', ';', ')', ']') }
            .firstOrNull { SourceResolver.parseRepo(it) != null }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedRepoUrl(intent)?.let { pendingSharedUrl = it }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ImageCache.init(cacheDir)
        ApkInstaller.refreshCachedApkIndex(cacheDir)
        pendingSharedUrl = extractSharedRepoUrl(intent)
        enableEdgeToEdge()
        setContent {
            val prefs = remember { getSharedPreferences(HumePrefs.PREFS_NAME, MODE_PRIVATE) }
            var themeMode by rememberSaveable { mutableStateOf(prefs.getString("theme", "system") ?: "system") }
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
                    "dark", "amoled" -> true
                    else -> isSystemInDarkTheme()
                },
                amoled = themeMode == "amoled",
            ) {
                HumeApp(
                    themeMode = themeMode,
                    githubToken = githubToken,
                    autoDeleteApk = autoDeleteApk,
                    includePrereleases = includePrereleases,
                    installMethod = installMethod,
                    bgCheckEnabled = bgCheckEnabled,
                    bgCheckWifiOnly = bgCheckWifiOnly,
                    bgCheckHours = bgCheckHours,
                    favorites = favorites,
                    hiddenApps = hiddenApps,
                    prefs = prefs,
                    restoreNonce = restoreNonce,
                    sharedRepoUrl = pendingSharedUrl,
                    onConsumeSharedUrl = { pendingSharedUrl = null },
                    onThemeMode = {
                        themeMode = it
                        prefs.edit().putString("theme", it).apply()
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
                    onBackupImported = { data ->
                        themeMode = data.themeMode
                        autoDeleteApk = data.autoDeleteApk
                        includePrereleases = data.includePrereleases
                        installMethod = data.installMethod
                        bgCheckEnabled = data.bgCheckEnabled
                        bgCheckWifiOnly = data.bgCheckWifiOnly
                        bgCheckHours = data.bgCheckHours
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

sealed interface LoadState {
    data object Loading : LoadState
    data class Loaded(val apps: List<App>) : LoadState
    data class Failed(val message: String) : LoadState
}

enum class MainTab { EXPLORE, CATEGORIES, APPS }

@Composable
fun HumeApp(
    themeMode: String,
    githubToken: String,
    autoDeleteApk: Boolean,
    includePrereleases: Boolean,
    installMethod: String,
    bgCheckEnabled: Boolean,
    bgCheckWifiOnly: Boolean,
    bgCheckHours: Int,
    favorites: Set<String>,
    hiddenApps: Set<String>,
    prefs: android.content.SharedPreferences,
    restoreNonce: Int,
    sharedRepoUrl: String?,
    onConsumeSharedUrl: () -> Unit,
    onThemeMode: (String) -> Unit,
    onGithubToken: (String) -> Unit,
    onAutoDeleteApk: (Boolean) -> Unit,
    onIncludePrereleases: (Boolean) -> Unit,
    onInstallMethod: (String) -> Unit,
    onBgCheckEnabled: (Boolean) -> Unit,
    onBgCheckWifiOnly: (Boolean) -> Unit,
    onBgCheckHours: (Int) -> Unit,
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
    var prereleaseApps by remember { mutableStateOf(HumePrefs.loadPrereleaseApps(prefs)) }
    var pinnedCerts by remember { mutableStateOf(HumePrefs.loadPinnedCerts(prefs)) }
    LaunchedEffect(restoreNonce) {
        if (restoreNonce > 0) {
            customRepos = HumePrefs.loadCustomRepos(prefs)
            ignoredUpdates = HumePrefs.loadIgnoredUpdates(prefs)
            pinnedVersions = HumePrefs.loadPinnedVersions(prefs)
            apkFilters = HumePrefs.loadApkFilters(prefs)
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
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    val installedSnapshot by ApkInstaller.observeInstalledSnapshot(context)
        .collectAsState(initial = InstalledSnapshot())
    val installed = installedSnapshot.codes
    val installedNames = installedSnapshot.names
    val tasks by ApkInstaller.tasks.collectAsState()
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
    val skipUpdate: (String, String) -> Unit = { pkg, ver ->
        val next = ignoredUpdates + (pkg to ver)
        ignoredUpdates = next
        HumePrefs.saveIgnoredUpdates(prefs, next)
        updates = updates.filterNot { (app, _) -> app.packageName == pkg }
    }
    var isRefreshing by remember { mutableStateOf(false) }
    var reviews by remember { mutableStateOf<Map<String, AppRatingSummary>>(emptyMap()) }
    LaunchedEffect(Unit) {
        val cachedReviews = loadReviews(context)
        if (cachedReviews.isNotEmpty()) reviews = cachedReviews
        refreshReviews(context.filesDir, prefs)?.let { reviews = it }
    }
    val homeListState = rememberLazyListState()
    val searchListState = rememberLazyListState()
    val categoryListState = rememberLazyListState()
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
                }
                isRefreshing = false
            }
        }
    }

    LaunchedEffect(state, installed, customRepos, pinnedVersions, apkFilters, includePrereleases, prereleaseApps) {
        val loadedApps = (state as? LoadState.Loaded)?.apps?.let { customRepos + it } ?: return@LaunchedEffect
        val installedCatalogApps = loadedApps.filter { it.packageName in installed && it.packageName !in pinnedVersions }
        if (installedCatalogApps.isNotEmpty() && updates.isEmpty()) {
            checkUpdates(false, false)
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

    BackHandler(
        enabled = selected != null || selectedCategory != null || settingsOpen || activeTab != MainTab.EXPLORE,
    ) {
        when {
            selected != null -> selectedPackage = null
            selectedCategory != null -> selectedCategory = null
            settingsOpen -> settingsOpen = false
            activeTab != MainTab.EXPLORE -> activeTab = MainTab.EXPLORE
        }
    }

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
            val sp = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
            val fx = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
            var lastApp by remember { mutableStateOf<App?>(null) }
            selected?.let { lastApp = it }
            var lastCategory by remember { mutableStateOf<String?>(null) }
            selectedCategory?.let { lastCategory = it }
            val savedStateHolder = rememberSaveableStateHolder()
            val hasIdleUpdates = remember(updates, tasks) {
                updates.any { (app, _) ->
                    val t = tasks[app.packageName]
                    t == null || t is PackageTask.Failed || t is PackageTask.Downloaded
                }
            }

            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp
                    val horizontalMargin = if (useRail) 24.dp else 16.dp
                    Scaffold(
                        topBar = {
                            HumeTopBar(
                                title = {
                                    Text(
                                        when (activeTab) {
                                            MainTab.EXPLORE -> "Hume"
                                            MainTab.CATEGORIES -> "Categories"
                                            MainTab.APPS -> "Apps"
                                        },
                                        style = MaterialTheme.typography.titleLargeEmphasized,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                actions = {
                                    if (activeTab == MainTab.EXPLORE) {
                                        IconButton(onClick = { addRepoInitialUrl = ""; addRepoOpen = true }, shapes = IconButtonDefaults.shapes()) {
                                            Icon(Icons.Default.Add, contentDescription = "Add repo URL")
                                        }
                                    }
                                    if (activeTab == MainTab.APPS && updates.isNotEmpty() && hasIdleUpdates) {
                                        FilledTonalButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                if (!ApkInstaller.canUsePrivilegedInstaller() && !ApkInstaller.canInstall(context)) {
                                                    ApkInstaller.openInstallSettings(context)
                                                } else {
                                                    ApkInstaller.updateAll(context, updates.map { (a, v) -> a.packageName to v })
                                                }
                                            },
                                            shapes = ButtonDefaults.shapes(),
                                            contentPadding = ButtonDefaults.SmallContentPadding,
                                            modifier = Modifier.padding(end = 4.dp),
                                        ) {
                                            Text("Update all", maxLines = 1, softWrap = false)
                                        }
                                    }
                                    if (activeTab == MainTab.APPS) {
                                        IconButton(onClick = { checkUpdates(true, false) }, shapes = IconButtonDefaults.shapes()) {
                                            Icon(Icons.Default.Refresh, contentDescription = "Check updates")
                                        }
                                    }
                                    IconButton(onClick = { settingsOpen = true }, shapes = IconButtonDefaults.shapes()) {
                                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                                    }
                                },
                            )
                        },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar {
                                    NavigationBarItem(
                                        selected = activeTab == MainTab.EXPLORE,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            activeTab = MainTab.EXPLORE
                                        },
                                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                                        label = {
                                            Text(
                                                "Explore",
                                                style = if (activeTab == MainTab.EXPLORE) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                    )
                                    NavigationBarItem(
                                        selected = activeTab == MainTab.CATEGORIES,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            activeTab = MainTab.CATEGORIES
                                        },
                                        icon = { Icon(Icons.Default.Menu, contentDescription = null) },
                                        label = {
                                            Text(
                                                "Categories",
                                                style = if (activeTab == MainTab.CATEGORIES) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                    )
                                    NavigationBarItem(
                                        selected = activeTab == MainTab.APPS,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            activeTab = MainTab.APPS
                                        },
                                        icon = {
                                            BadgedBox(
                                                badge = {
                                                    if (updates.isNotEmpty()) {
                                                        Badge { Text(updates.size.toString()) }
                                                    }
                                                },
                                            ) {
                                                Icon(painterResource(R.drawable.ic_apps), contentDescription = null)
                                            }
                                        },
                                        label = {
                                            Text(
                                                "Apps",
                                                style = if (activeTab == MainTab.APPS) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                    )
                                }
                            }
                        },
                    ) { inner ->
                        Row(Modifier.fillMaxSize().padding(inner)) {
                            if (useRail) {
                                NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                                    NavigationRailItem(
                                        selected = activeTab == MainTab.EXPLORE,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            activeTab = MainTab.EXPLORE
                                        },
                                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                                        label = {
                                            Text(
                                                "Explore",
                                                style = if (activeTab == MainTab.EXPLORE) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                    )
                                    NavigationRailItem(
                                        selected = activeTab == MainTab.CATEGORIES,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            activeTab = MainTab.CATEGORIES
                                        },
                                        icon = { Icon(Icons.Default.Menu, contentDescription = null) },
                                        label = {
                                            Text(
                                                "Categories",
                                                style = if (activeTab == MainTab.CATEGORIES) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                    )
                                    NavigationRailItem(
                                        selected = activeTab == MainTab.APPS,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            activeTab = MainTab.APPS
                                        },
                                        icon = {
                                            BadgedBox(
                                                badge = {
                                                    if (updates.isNotEmpty()) {
                                                        Badge { Text(updates.size.toString()) }
                                                    }
                                                },
                                            ) {
                                                Icon(painterResource(R.drawable.ic_apps), contentDescription = null)
                                            }
                                        },
                                        label = {
                                            Text(
                                                "Apps",
                                                style = if (activeTab == MainTab.APPS) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                    )
                                }
                            }
                            Box(Modifier.weight(1f).fillMaxHeight()) {
                                savedStateHolder.SaveableStateProvider(activeTab.name) {
                                    when (activeTab) {
                                        MainTab.EXPLORE -> ExploreTab(
                                            apps = allApps,
                                            installed = installed,
                                            recentSearches = recentSearches,
                                            tasks = tasks,
                                            cachedApkNames = cachedApkNames,
                                            updates = updates,
                                            query = query,
                                            listState = homeListState,
                                            searchState = searchListState,
                                            isRefreshing = isRefreshing,
                                            horizontalMargin = horizontalMargin,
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
                                            onOpenApps = {
                                                activeTab = MainTab.APPS
                                            },
                                        )
                                    MainTab.CATEGORIES -> CategoriesTab(
                                        apps = allApps,
                                        horizontalMargin = horizontalMargin,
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
                                        tasks = tasks,
                                        cachedApkNames = cachedApkNames,
                                        isRefreshing = isRefreshing,
                                        horizontalMargin = horizontalMargin,
                                        onOpen = { selectedPackage = it.packageName },
                                        onUnhide = onToggleHidden,
                                        onSkipUpdate = skipUpdate,
                                        onClearIgnored = {
                                            clearIgnoredUpdates()
                                            checkUpdates(true, false)
                                        },
                                        onRefreshIndex = { checkUpdates(true, false) },
                                        cacheDir = context.cacheDir,
                                    )
                                }
                            }
                        }
                        }
                    }
                    AnimatedVisibility(
                        visible = selectedCategory != null,
                        enter = slideInHorizontally { it / 3 } + fadeIn(fx),
                        exit = slideOutHorizontally { it / 3 } + fadeOut(fx),
                    ) {
                        LaunchedEffect(selectedCategory, transition.currentState, transition.targetState) {
                            if (selectedCategory == null && transition.currentState == EnterExitState.PostExit && transition.targetState == EnterExitState.PostExit) {
                                lastCategory = null
                            }
                        }
                        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                            lastCategory?.let { cat ->
                                CategoryScreen(
                                    category = cat,
                                    apps = allApps.filter { cat in it.categories },
                                    installed = installed,
                                    tasks = tasks,
                                    cachedApkNames = cachedApkNames,
                                    listState = categoryListState,
                                    onBack = { selectedCategory = null },
                                    onOpen = { selectedPackage = it.packageName },
                                )
                            }
                        }
                    }
                    AnimatedVisibility(
                        visible = settingsOpen,
                        enter = slideInHorizontally { it / 3 } + fadeIn(fx),
                        exit = slideOutHorizontally { it / 3 } + fadeOut(fx),
                    ) {
                        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                            SettingsScreen(
                                themeMode = themeMode,
                                githubToken = githubToken,
                                autoDeleteApk = autoDeleteApk,
                                includePrereleases = includePrereleases,
                                installMethod = installMethod,
                                bgCheckEnabled = bgCheckEnabled,
                                bgCheckWifiOnly = bgCheckWifiOnly,
                                bgCheckHours = bgCheckHours,
                                prefs = prefs,
                                onThemeMode = onThemeMode,
                                onGithubToken = onGithubToken,
                                onAutoDeleteApk = onAutoDeleteApk,
                                onIncludePrereleases = onIncludePrereleases,
                                onInstallMethod = onInstallMethod,
                                onBgCheckEnabled = onBgCheckEnabled,
                                onBgCheckWifiOnly = onBgCheckWifiOnly,
                                onBgCheckHours = onBgCheckHours,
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
                        enter = fadeIn(fx) + scaleIn(sp, 0.92f),
                        exit = fadeOut(fx) + scaleOut(targetScale = 0.94f),
                    ) {
                        LaunchedEffect(selected, transition.currentState, transition.targetState) {
                            if (selected == null && transition.currentState == EnterExitState.PostExit && transition.targetState == EnterExitState.PostExit) {
                                lastApp = null
                            }
                        }
                        val corner by transition.animateDp(label = "detailCorner") {
                            if (it == EnterExitState.Visible) 0.dp else 48.dp
                        }
                        Surface(
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    clip = true
                                    shape = RoundedCornerShape(corner)
                                },
                            color = MaterialTheme.colorScheme.surface,
                        ) {
                            lastApp?.let { app ->
                                key(app.packageName) {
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
                                        pinnedVersion = pinnedVersions[app.packageName],
                                        pinnedCert = pinnedCerts[app.packageName].orEmpty(),
                                        onAppIncludePrereleases = { savePrereleaseApp(app.packageName, it) },
                                        onApkFilterRegex = { saveApkFilter(app.packageName, it) },
                                        onPinnedVersion = { savePinnedVersion(app.packageName, it) },
                                        onPinnedCert = { savePinnedCert(app.packageName, it) },
                                        task = tasks[app.packageName],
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
                                            settingsOpen = false
                                            selectedCategory = it
                                            scope.launch { categoryListState.scrollToItem(0) }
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

@Composable
private fun LoadingScreen() {
    Scaffold(
        topBar = { HumeTopBar(title = { Text("Hume") }) },
    ) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            LoadingIndicator()
            Spacer(Modifier.height(16.dp))
            Text(
                "Loading app catalog",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ErrorScreen(message: String, onRetry: () -> Unit) {
    Scaffold(
        topBar = { HumeTopBar(title = { Text("Hume") }) },
    ) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            Button(onClick = onRetry, shapes = ButtonDefaults.shapes()) { Text("Retry") }
        }
    }
}

@Composable
private fun ExploreTab(
    apps: List<App>,
    installed: Map<String, Int>,
    recentSearches: List<String>,
    tasks: Map<String, PackageTask>,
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
    val activeTask = remember(tasks, apps) {
        val entry = tasks.entries.firstOrNull { (_, t) ->
            t is PackageTask.Downloading || t is PackageTask.Installing || t is PackageTask.Queued
        } ?: return@remember null
        val appName = apps.firstOrNull { it.packageName == entry.key }?.name ?: entry.key
        appName to entry.value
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
                                task = tasks[app.packageName],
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
                        if (activeTask != null || updates.isNotEmpty()) {
                            item(key = "status_banner", contentType = "banner") {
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
                                                    val (name, t) = activeTask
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
                                        task = tasks[app.packageName],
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
                                        task = tasks[app.packageName],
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

private fun categoryIcon(name: String) = when (name) {
    "Tools" -> Icons.Filled.Build
    "Internet" -> Icons.Filled.Search
    "Productivity" -> Icons.Filled.CheckCircle
    "Media" -> Icons.Filled.PlayArrow
    "Games" -> Icons.Filled.Star
    "Security" -> Icons.Filled.Lock
    "Customization" -> Icons.Filled.Edit
    "Development" -> Icons.Filled.Settings
    "Health" -> Icons.Filled.Favorite
    "Navigation" -> Icons.Filled.Place
    else -> Icons.Filled.Info
}

@Composable
private fun CategoriesTab(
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
            counts.entries
                .sortedByDescending { it.value }
                .map { Triple(it.key, it.value, previews[it.key].orEmpty()) }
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
                RemoteImage(app.iconUrl, Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)), maxPx = 160)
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
                app.iconUrl,
                Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)),
                maxPx = 160,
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
private fun CategoryPill(text: String, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) 10.dp else 24.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "pillCorner",
    )
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(corner),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.expressivePress(interactionSource),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun RelatedCard(app: App, isInstalled: Boolean, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.width(236.dp).expressivePress(interactionSource),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RemoteImage(app.iconUrl, Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)), maxPx = 160)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        app.name,
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val sub = app.authorName ?: app.categories.firstOrNull()
                    sub?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (isInstalled) {
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            "Installed",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                app.summary.ifBlank { app.packageName },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private enum class CategorySort(val label: String) {
    RECENT("Recently updated"),
    NAME("A–Z"),
    INSTALLED("Installed"),
}

@Composable
private fun CategoryScreen(
    category: String,
    apps: List<App>,
    installed: Map<String, Int>,
    tasks: Map<String, PackageTask>,
    cachedApkNames: Set<String>,
    listState: LazyListState,
    onBack: () -> Unit,
    onOpen: (App) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var sort by rememberSaveable(category) { mutableStateOf(CategorySort.RECENT) }
    val shown = remember(apps, sort, installed) {
        when (sort) {
            CategorySort.RECENT -> apps
            CategorySort.NAME -> apps.sortedBy { it.name.lowercase() }
            CategorySort.INSTALLED -> apps.filter { it.packageName in installed }.sortedBy { it.name.lowercase() }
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
                                    categoryIcon(category),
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
                item(key = "cat_sort_chips", contentType = "chip_row") {
                    LazyRow(
                        contentPadding = PaddingValues(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(CategorySort.entries, key = { it.name }) { option ->
                            FilterChip(
                                selected = sort == option,
                                onClick = {
                                    sort = option
                                    scope.launch { listState.scrollToItem(0) }
                                },
                                label = { Text(option.label, maxLines = 1, softWrap = false) },
                            )
                        }
                    }
                }
                if (shown.isEmpty()) {
                    item(key = "cat_empty", contentType = "empty") {
                        ExpressiveEmptyState(
                            icon = Icons.Default.Search,
                            title = "No installed apps in $category",
                        )
                    }
                } else {
                    itemsIndexed(shown, key = { _, it -> it.packageName }, contentType = { _, _ -> "app_row" }) { index, app ->
                        AppRow(
                            app = app,
                            index = index,
                            count = shown.size,
                            installedCode = installed[app.packageName],
                            task = tasks[app.packageName],
                            cachedApkNames = cachedApkNames,
                            modifier = Modifier.reveal(index),
                        ) { onOpen(app) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRow(
    app: App,
    index: Int = 0,
    count: Int = 1,
    installedCode: Int? = null,
    hasUpdate: Boolean = false,
    task: PackageTask? = null,
    cachedApkNames: Set<String> = emptySet(),
    showTrailingStatus: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val resolved = remember(app.sourceCode, app.packageName) { SourceResolver.cached(app.sourceCode, app.packageName)?.latest }
    val stale = remember(app.lastUpdated) { app.isStale() }
    val isCached = remember(app.packageName, resolved, task, cachedApkNames) {
        resolved != null && (task is PackageTask.Downloaded ||
            ApkInstaller.apkFileName(app.packageName, resolved.versionCode, resolved.versionName) in cachedApkNames)
    }
    val shapes = ListItemDefaults.segmentedShapes(index, count)
    val statusLine = when {
        task is PackageTask.Downloading -> task.progress?.let { "Downloading · ${(it * 100).toInt()}%" } ?: "Downloading…"
        task is PackageTask.Installing -> "Installing…"
        task is PackageTask.Queued -> "Queued"
        hasUpdate -> "Update available"
        installedCode != null -> "Installed"
        else -> null
    }
    SegmentedListItem(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shapes = shapes,
        modifier = modifier.expressivePress(interactionSource),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        leadingContent = {
            RemoteImage(app.iconUrl, Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)), maxPx = 160)
        },
        trailingContent = if (showTrailingStatus) {
            {
                AppRowTrailingStatus(
                    installedCode = installedCode,
                    hasUpdate = hasUpdate,
                    task = task,
                    isCached = isCached,
                )
            }
        } else {
            null
        },
        overlineContent = app.categories.firstOrNull()?.let { cat ->
            {
                Text(
                    cat,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        supportingContent = {
            Column {
                statusLine?.let { line ->
                    Text(
                        line,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (hasUpdate || task is PackageTask.Downloading) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                if (app.summary.isNotEmpty()) {
                    Text(
                        app.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        verticalAlignment = Alignment.CenterVertically,
        interactionSource = interactionSource,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                app.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (stale && statusLine == null) {
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Text(
                        "Inactive",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RemoteImage(url: String?, modifier: Modifier, maxPx: Int = 512) {
    val initial = remember(url, maxPx) { ImageCache.peek(url, maxPx)?.asImageBitmap() }
    val bitmap by produceState<ImageBitmap?>(initial, url, maxPx) {
        if (value == null && url != null) {
            value = runCatching { ImageCache.load(url, maxPx) }.getOrNull()?.asImageBitmap()
        }
    }
    Crossfade(targetState = bitmap, animationSpec = tween(220), label = "img") { bmp ->
        if (bmp != null) {
            Image(bmp, contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop)
        } else {
            Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest))
        }
    }
}

@Composable
private fun ScreenshotImage(url: String, onClick: () -> Unit) {
    val initial = remember(url) { ImageCache.peek(url, 540)?.asImageBitmap() }
    val bitmap by produceState<ImageBitmap?>(initial, url) {
        if (value == null) {
            value = runCatching { ImageCache.load(url, 540) }.getOrNull()?.asImageBitmap()
        }
    }
    val bmp = bitmap
    if (bmp == null) {
        Box(
            Modifier.size(width = 90.dp, height = 160.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        )
    } else {
        val ratio = bmp.width.toFloat() / bmp.height.toFloat()
        Image(
            bmp,
            contentDescription = null,
            modifier = Modifier.height(160.dp).width(160.dp * ratio)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick),
            contentScale = ContentScale.Fit,
        )
    }
}

@Composable
private fun ScreenshotViewer(urls: List<String>, start: Int, onClose: () -> Unit) {
    val pager = rememberPagerState(initialPage = start.coerceIn(0, urls.lastIndex)) { urls.size }
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                ZoomableScreenshot(urls[page])
            }
            Surface(
                onClick = onClose,
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier.statusBarsPadding().padding(12.dp).size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun ZoomableScreenshot(url: String) {
    val initial = remember(url) { ImageCache.peek(url, 1080)?.asImageBitmap() }
    val bitmap by produceState<ImageBitmap?>(initial, url) {
        if (value == null) {
            value = runCatching { ImageCache.load(url, 1080) }.getOrNull()?.asImageBitmap()
        }
    }
    var scale by remember(url) { mutableStateOf(1f) }
    var offset by remember(url) { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        offset = if (scale <= 1f) Offset.Zero else Offset(offset.x + panChange.x, offset.y + panChange.y)
    }
    val bmp = bitmap
    Box(
        Modifier.fillMaxSize().transformable(state = transformState, canPan = { scale > 1f }),
        contentAlignment = Alignment.Center,
    ) {
        if (bmp == null) {
            LoadingIndicator(color = Color.White)
        } else {
            Image(
                bmp,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y,
                ),
            )
        }
    }
}

@Composable
private fun AppScreen(
    app: App,
    installedCode: Int?,
    installedVersionName: String?,
    installedPackages: Set<String>,
    isFavorite: Boolean,
    isHidden: Boolean,
    isCustom: Boolean,
    onToggleFavorite: () -> Unit,
    onToggleHidden: () -> Unit,
    onRemoveCustom: () -> Unit,
    githubToken: String,
    siblingPackages: Set<String> = emptySet(),
    globalIncludePrereleases: Boolean = false,
    appIncludePrereleases: Boolean = false,
    apkFilterRegex: String = "",
    pinnedVersion: String? = null,
    pinnedCert: String = "",
    onAppIncludePrereleases: (Boolean) -> Unit = {},
    onApkFilterRegex: (String?) -> Unit = {},
    onPinnedVersion: (String?) -> Unit = {},
    onPinnedCert: (String?) -> Unit = {},
    task: PackageTask?,
    ratingSummary: AppRatingSummary? = null,
    related: List<App>,
    onBack: () -> Unit,
    onOpenRelated: (App) -> Unit,
    onOpenCategory: (String) -> Unit,
) {
    val context = LocalContext.current
    val repoRef = remember(app.sourceCode) { SourceResolver.parseRepo(app.sourceCode) }
    val allowPre = globalIncludePrereleases || appIncludePrereleases
    var resolved by remember(app.packageName, app.sourceCode, siblingPackages, allowPre, apkFilterRegex) {
        mutableStateOf(
            SourceResolver.cached(
                sourceCode = app.sourceCode,
                packageName = app.packageName,
                siblingPackages = siblingPackages,
                includePrereleases = allowPre,
                apkFilterRegex = apkFilterRegex,
            ),
        )
    }
    var resolving by remember(app.packageName, app.sourceCode, siblingPackages, allowPre, apkFilterRegex) {
        mutableStateOf(resolved == null)
    }
    LaunchedEffect(app.packageName, app.sourceCode, githubToken, siblingPackages, allowPre, apkFilterRegex) {
        if (resolved == null) {
            resolving = true
            resolved = SourceResolver.resolve(
                sourceCode = app.sourceCode,
                githubToken = githubToken,
                packageName = app.packageName,
                siblingPackages = siblingPackages,
                includePrereleases = allowPre,
                apkFilterRegex = apkFilterRegex,
            )
            resolving = false
        }
    }
    val compatible = resolved?.latest
    val latest = compatible ?: app.latest
    var showVersionSheet by remember(app.packageName) { mutableStateOf(false) }
    var showOptionsSheet by remember(app.packageName) { mutableStateOf(false) }
    var viewer by remember { mutableStateOf<Int?>(null) }
    var cacheTick by remember(app.packageName) { mutableIntStateOf(0) }
    val cachedFile = remember(app.packageName, compatible, task, cacheTick) {
        compatible?.let { v ->
            (task as? PackageTask.Downloaded)?.file
                ?: ApkInstaller.cachedApk(context.cacheDir, app.packageName, v.versionCode, v.size, v.versionName)
        }
    }
    val cachedSigMismatch by produceState<String?>(null, cachedFile, installedCode, app.packageName) {
        value = if (cachedFile != null && installedCode != null) {
            withContext(Dispatchers.IO) {
                ApkInstaller.checkSignatureMismatch(context, cachedFile, app.packageName)
            }
        } else {
            null
        }
    }
    var conflictUninstallMessage by remember(app.packageName) { mutableStateOf<String?>(null) }
    val updating = installedCode != null && compatible != null &&
        SourceResolver.isNewerVersion(installedVersionName, compatible.versionName)
    val inspectFile = remember(cachedFile, installedCode, updating, app.packageName) {
        cachedFile ?: if (installedCode != null && !updating) {
            runCatching { File(context.packageManager.getApplicationInfo(ApkInstaller.resolveInstalledPackage(context, app.packageName), 0).sourceDir) }.getOrNull()
        } else {
            null
        }
    }
    var apkReport by remember(app.packageName) { mutableStateOf<ApkReport?>(null) }
    var inspecting by remember(app.packageName) { mutableStateOf(false) }
    var inspectProgress by remember(app.packageName) { mutableStateOf<Float?>(null) }
    var inspectError by remember(app.packageName) { mutableStateOf<String?>(null) }
    var showApkReport by remember(app.packageName) { mutableStateOf(false) }
    val inspectScope = rememberCoroutineScope()
    val startInspect: () -> Unit = {
        if (!inspecting) {
            if (apkReport != null) {
                showApkReport = true
            } else {
                inspectScope.launch {
                    inspecting = true
                    inspectError = null
                    inspectProgress = null
                    val file = inspectFile ?: runCatching {
                        val v = compatible ?: return@runCatching null
                        ApkInstaller.download(
                            v.apkUrl,
                            ApkInstaller.apkFile(context.cacheDir, app.packageName, v.versionCode, v.versionName),
                            v.size,
                            v.sha256,
                        ) { inspectProgress = it }
                    }.onFailure {
                        inspectError = it.message ?: "Download failed"
                    }.getOrNull()
                    if (file != null) {
                        cacheTick++
                        val report = ApkInspector.inspect(context, file, app.packageName)
                        if (report != null) {
                            apkReport = report
                            showApkReport = true
                        } else {
                            inspectError = "Could not inspect APK"
                        }
                    }
                    inspecting = false
                }
            }
        }
    }
    var pendingPermissionInstall by remember(app.packageName) { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, app.packageName, compatible) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && pendingPermissionInstall && ApkInstaller.canInstall(context)) {
                pendingPermissionInstall = false
                compatible?.let { v ->
                    ApkInstaller.startDownloadAndInstall(context, app.packageName, v)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val haptic = LocalHapticFeedback.current
    var prevInstalled by remember(app.packageName) { mutableStateOf(installedCode) }
    LaunchedEffect(installedCode) {
        val prev = prevInstalled
        if (installedCode != null && (prev == null || installedCode > prev)) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        prevInstalled = installedCode
    }
    val scrollState = rememberScrollState()
    val scrolled by remember { derivedStateOf { scrollState.value > 120 } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            val topIconColors = IconButtonDefaults.iconButtonColors(
                containerColor = if (scrolled) Color.Transparent else MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
            )
            TopAppBar(
                title = {
                    AnimatedVisibility(scrolled, enter = fadeIn(), exit = fadeOut()) {
                        Text(app.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, shapes = IconButtonDefaults.shapes(), colors = topIconColors) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isCustom) {
                        IconButton(
                            onClick = onRemoveCustom,
                            shapes = IconButtonDefaults.shapes(),
                            colors = topIconColors,
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove custom repo")
                        }
                    }
                    if (installedCode != null) {
                        IconButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.parse("package:${app.packageName}"),
                                        ),
                                    )
                                }
                            },
                            shapes = IconButtonDefaults.shapes(),
                            colors = topIconColors,
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = "App info")
                        }
                    }
                    IconButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, app.sourceCode ?: "https://f-droid.org/packages/${app.packageName}/")
                            context.startActivity(Intent.createChooser(shareIntent, app.name))
                        },
                        shapes = IconButtonDefaults.shapes(),
                        colors = topIconColors,
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (scrolled) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent,
                ),
            )
        },
        bottomBar = {
            AppBottomBar(
                app = app,
                compatible = compatible,
                resolving = resolving,
                resolveError = resolved?.error,
                installedCode = installedCode,
                updating = updating,
                task = task,
                cachedFile = cachedFile,
                signatureMismatchMessage = cachedSigMismatch,
                onAction = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    when {
                        installedCode != null && !updating -> {
                            val launch = ApkInstaller.launchIntent(context, app.packageName)
                            if (launch != null) {
                                runCatching { context.startActivity(launch) }
                            } else {
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.parse("package:${app.packageName}"),
                                        ),
                                    )
                                }
                            }
                        }
                        compatible == null -> Unit
                        !ApkInstaller.canUsePrivilegedInstaller(app.packageName, context.packageName) && !ApkInstaller.canInstall(context) -> {
                            pendingPermissionInstall = true
                            ApkInstaller.openInstallSettings(context)
                        }
                        cachedFile != null -> ApkInstaller.startInstallCached(context, app.packageName, cachedFile)
                        else -> ApkInstaller.startDownloadAndInstall(context, app.packageName, compatible)
                    }
                },
                onCancel = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    ApkInstaller.cancel(app.packageName)
                },
                onDeleteCached = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    compatible?.let { v ->
                        ApkInstaller.deleteCached(context.cacheDir, app.packageName, v.versionCode, v.versionName)
                        cacheTick++
                    }
                },
                onUninstall = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    ApkInstaller.uninstall(context, app.packageName)
                },
                onUninstallConflict = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    conflictUninstallMessage = (task as? PackageTask.Failed)?.message
                        ?: cachedSigMismatch
                        ?: ApkInstaller.signatureConflictMessage(context, app.packageName)
                },
            )
        },
    ) { inner ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.fillMaxSize().widthIn(max = 960.dp).verticalScroll(scrollState).padding(bottom = inner.calculateBottomPadding() + 24.dp),
        ) {
            if (app.featureGraphicUrl != null) {
                FeatureHeader(app)
            } else {
                val (auraBg, _) = iconTonalPair(
                    app.iconUrl,
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(auraBg.copy(alpha = 0.45f), MaterialTheme.colorScheme.surface),
                            ),
                        )
                        .padding(top = inner.calculateTopPadding() + 12.dp, bottom = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    RemoteImage(app.iconUrl, Modifier.size(96.dp).clip(RoundedCornerShape(26.dp)), maxPx = 256)
                }
            }

            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    app.name,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                app.authorName?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        it,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val statusText = when {
                    updating -> "Update available · ${compatible?.versionName}"
                    installedCode != null -> installedVersionName?.takeIf { it.isNotEmpty() }?.let { "Installed · v$it" } ?: "Installed"
                    else -> null
                }
                statusText?.let {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = if (updating) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            it,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (updating) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }
                val releasedAgo = latest?.added?.takeIf { it > 0 }?.let(::formatRelativeDate)
                if (!resolving && releasedAgo != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Released $releasedAgo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (app.license.isNotEmpty() || app.aiAssisted) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (app.license.isNotEmpty()) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.widthIn(max = 220.dp),
                            ) {
                                Text(
                                    app.license,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }
                        if (app.aiAssisted) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                            ) {
                                Text(
                                    "AI-assisted",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .height(IntrinsicSize.Min)
                        .padding(horizontal = 6.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val verValue = when {
                        resolving -> "…"
                        latest != null -> "v${latest.versionName.ifEmpty { "Latest" }.removePrefix("v")}"
                        else -> "—"
                    }
                    val sizeValue = when {
                        resolving -> "…"
                        latest != null && latest.size > 0 -> formatSize(latest.size)
                        else -> "Varies"
                    }
                    val totalDownloads = resolved?.totalDownloads ?: 0L
                    val showDownloads = resolving || totalDownloads > 0
                    val cellMod = Modifier.widthIn(min = 92.dp).padding(horizontal = 8.dp)
                    val versionList = resolved?.versions.orEmpty()
                    if (versionList.isNotEmpty()) {
                        Column(
                            cellMod
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showVersionSheet = true
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                verValue,
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                if (pinnedVersion != null) "Pinned" else "Version ▾",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (pinnedVersion != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    } else {
                        StatCell(value = verValue, label = "Version", modifier = cellMod)
                    }
                    VerticalDivider(Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    StatCell(value = sizeValue, label = "Size", modifier = cellMod)
                    if (showDownloads) {
                        VerticalDivider(Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        StatCell(
                            value = if (resolving) "…" else formatCount(totalDownloads),
                            label = "Downloads",
                            modifier = cellMod,
                        )
                    }
                    VerticalDivider(Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    StatActionCell(
                        label = if (isFavorite) "Saved" else "Save",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleFavorite()
                        },
                        modifier = cellMod,
                    ) {
                        Icon(
                            if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove from saved" else "Save app",
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    VerticalDivider(Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    StatActionCell(
                        label = if (isHidden) "Hidden" else "Hide",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleHidden()
                        },
                        modifier = cellMod,
                    ) {
                        Icon(
                            if (isHidden) Icons.Default.Check else Icons.Default.Clear,
                            contentDescription = if (isHidden) "Unhide app" else "Hide app",
                            tint = if (isHidden) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    VerticalDivider(Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    StatActionCell(
                        label = "Options",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showOptionsSheet = true
                        },
                        modifier = cellMod,
                    ) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "App options",
                            tint = if (appIncludePrereleases || apkFilterRegex.isNotBlank() || pinnedVersion != null || pinnedCert.isNotBlank()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    if (inspectFile != null || compatible != null) {
                        VerticalDivider(Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        StatActionCell(
                            label = if (inspecting) "Inspecting" else "Inspect",
                            onClick = startInspect,
                            modifier = cellMod,
                        ) {
                            if (inspecting) {
                                LoadingIndicator(Modifier.size(20.dp))
                            } else {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = "Inspect APK",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (app.summary.isNotEmpty()) {
                Text(
                    app.summary,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp).padding(top = 14.dp),
                )
            }

            if (app.categories.isNotEmpty()) {
                FlowRow(
                    Modifier.padding(horizontal = 20.dp).padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    app.categories.forEach { category ->
                        CategoryPill(category) { onOpenCategory(category) }
                    }
                }
            }

            val antiFeatures = remember(app) { latest?.antiFeatures.orEmpty() }
            if (antiFeatures.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                AntiFeatureCard(antiFeatures, Modifier.padding(horizontal = 20.dp))
            }

            if (app.screenshots.isNotEmpty()) {
                SectionHeader("Screenshots")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(app.screenshots) { index, url ->
                        ScreenshotImage(url) { viewer = index }
                    }
                }
            }

            val whatsNew = latest?.whatsNew.orEmpty()
            if (whatsNew.isNotBlank()) {
                SectionHeader("What's new")
                var expanded by rememberSaveable(app.packageName) { mutableStateOf(false) }
                var hasOverflow by remember { mutableStateOf(false) }
                val formatted = remember(whatsNew) { formatReleaseNotes(whatsNew) }
                Text(
                    formatted,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = if (expanded) Int.MAX_VALUE else 6,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { if (!expanded) hasOverflow = it.hasVisualOverflow },
                    modifier = Modifier.padding(horizontal = 20.dp).animateContentSize(),
                )
                if (hasOverflow || expanded) {
                    TextButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.padding(horizontal = 8.dp),
                    ) { Text(if (expanded) "Show less" else "Show more") }
                }
            }

            SectionHeader("App info")
            val infoRows = remember(app, latest, installedVersionName) {
                buildList {
                    installedVersionName?.takeIf { it.isNotEmpty() }?.let { add("Installed" to "v$it") }
                    add("Package" to app.packageName)
                    latest?.let { v ->
                        if (v.versionName.isNotEmpty()) add("Latest release" to v.versionName)
                    }
                    if (app.license.isNotEmpty()) add("License" to app.license)
                    app.authorName?.let { add("Author" to it) }
                    if (app.added > 0) add("Added" to formatDate(app.added))
                }
            }
            Column(
                Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                infoRows.forEachIndexed { i, (label, value) ->
                    SegmentedListItem(
                        shapes = ListItemDefaults.segmentedShapes(i, infoRows.size),
                        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        overlineContent = { Text(label) },
                    ) {
                        Text(value, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            if ((inspecting && inspectFile == null) || inspectError != null) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = if (inspectError != null) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            inspectError ?: inspectProgress?.let { "Downloading APK to inspect… ${(it * 100).toInt()}%" } ?: "Downloading APK to inspect…",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (inspectError != null) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (inspecting && inspectFile == null) {
                            val p = inspectProgress
                            if (p == null) {
                                LinearProgressIndicator(Modifier.fillMaxWidth())
                            } else {
                                LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth(), drawStopIndicator = {})
                            }
                        }
                    }
                }
            }

            latest?.permissions?.takeIf { it.isNotEmpty() }?.let { perms ->
                var expanded by rememberSaveable { mutableStateOf(false) }
                Spacer(Modifier.height(20.dp))
                InfoCard {
                    ExpandToggle(
                        expanded = expanded,
                        label = if (expanded) "Hide permissions" else "Permissions (${perms.size})",
                        onToggle = { expanded = !expanded },
                    )
                    AnimatedVisibility(
                        visible = expanded,
                        enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeIn(),
                        exit = shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeOut(),
                    ) {
                        FlowRow(
                            Modifier.padding(bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            perms.forEach { PermissionChip(it.removePrefix("android.permission.")) }
                        }
                    }
                }
            }

            if (!isCustom && ratingSummary != null && ratingSummary.count > 0) {
                SectionHeader("Ratings & reviews")
                InfoCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "${ratingSummary.avg} (${ratingSummary.count})",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    ratingSummary.reviews.take(5).forEach { r ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Column(Modifier.padding(vertical = 10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    r.author,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    "★ ${r.rating}/5",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (r.text.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    r.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            val links = remember(app, isCustom) {
                listOfNotNull(
                    app.sourceCode?.let { "Source code" to it },
                    app.website?.let { "Website" to it },
                    app.issueTracker?.let { "Issue tracker" to it },
                    app.changelog?.let { "Changelog" to it },
                    app.translation?.let { "Help translate" to it },
                    app.authorWebsite?.let { "Author" to it },
                    app.authorEmail?.let { "Email author" to "mailto:$it" },
                ) + app.donation.map { "Donate" to it } +
                    if (!isCustom) {
                        val reviewUrl = "https://github.com/sidhant947/Hume/issues/new?template=review.yml&package=" +
                            Uri.encode(app.packageName) +
                            "&title=" +
                            Uri.encode("[Review]: ${app.name}")
                        val reportUrl = "https://github.com/sidhant947/Hume/issues/new?title=" +
                            Uri.encode("LLM/AI usage: ${app.name} (${app.packageName})") +
                            "&body=" +
                            Uri.encode("App Name: ${app.name}\nPackage ID: ${app.packageName}\nSource: ${app.sourceCode ?: "N/A"}\n\nDetails:\n")
                        listOf(
                            "F-Droid page" to "https://f-droid.org/packages/${app.packageName}/",
                            "Write a review" to reviewUrl,
                            "Report LLM/AI usage" to reportUrl,
                        )
                    } else {
                        emptyList()
                    }
            }
            SectionHeader("Links")
            InfoCard {
                links.forEachIndexed { i, (label, url) ->
                    LinkRow(label, url) { openUrl(context, url) }
                    if (i < links.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                }
            }

            if (related.isNotEmpty()) {
                val primaryCategory = app.categories.firstOrNull()
                ExpressiveSectionTitle(
                    title = "Related apps",
                    subtitle = primaryCategory?.let { "More in $it" },
                    onMore = primaryCategory?.let { cat -> { onOpenCategory(cat) } },
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(related, key = { _, it -> it.packageName }) { idx, rel ->
                        RelatedCard(
                            app = rel,
                            isInstalled = rel.packageName in installedPackages,
                        ) { onOpenRelated(rel) }
                    }
                }
            }
        }

        conflictUninstallMessage?.let { reason ->
            AlertDialog(
                onDismissRequest = { conflictUninstallMessage = null },
                title = { Text("Uninstall ${app.name}?") },
                text = {
                    Text(
                        "$reason\n\nBack up anything you need inside ${app.name} before uninstalling.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            conflictUninstallMessage = null
                            ApkInstaller.clearError(app.packageName)
                            ApkInstaller.uninstall(context, app.packageName)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text("Uninstall")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { conflictUninstallMessage = null }) {
                        Text("Cancel")
                    }
                },
            )
        }
        viewer?.let { start ->
            ScreenshotViewer(app.screenshots, start) { viewer = null }
        }
        val report = apkReport
        if (showApkReport && report != null) {
            ApkInspectSheet(report = report, onDismiss = { showApkReport = false })
        }
        if (showVersionSheet) {
            VersionPickerSheet(
                versions = resolved?.versions.orEmpty(),
                pinnedVersion = pinnedVersion,
                onDismiss = { showVersionSheet = false },
                onInstallVersion = { chosen ->
                    showVersionSheet = false
                    if (!ApkInstaller.canUsePrivilegedInstaller(app.packageName, context.packageName) && !ApkInstaller.canInstall(context)) {
                        ApkInstaller.openInstallSettings(context)
                    } else {
                        ApkInstaller.startDownloadAndInstall(context, app.packageName, chosen)
                    }
                },
                onTogglePin = { ver ->
                    onPinnedVersion(if (pinnedVersion == ver) null else ver)
                },
            )
        }
        if (showOptionsSheet) {
            val currentAssets = compatible?.assets.orEmpty()
            val detectedCert = remember(inspectFile, app.packageName, installedCode) {
                inspectFile?.let { ApkInspector.apkSignerSha256(context, it) }
                    ?: if (installedCode != null) ApkInspector.installedSignerSha256(context, app.packageName) else null
            }
            AppOptionsSheet(
                globalIncludePrereleases = globalIncludePrereleases,
                appIncludePrereleases = appIncludePrereleases,
                apkFilterRegex = apkFilterRegex,
                currentAssets = currentAssets,
                activePinnedVersion = pinnedVersion,
                pinCandidate = installedVersionName?.takeIf { it.isNotBlank() } ?: compatible?.versionName,
                pinnedCert = pinnedCert,
                detectedCert = detectedCert,
                onDismiss = { showOptionsSheet = false },
                onAppIncludePrereleases = onAppIncludePrereleases,
                onApkFilterRegex = onApkFilterRegex,
                onPinnedVersion = onPinnedVersion,
                onPinnedCert = onPinnedCert,
            )
        }
        }
    }
}

@Composable
private fun VersionPickerSheet(
    versions: List<AppVersion>,
    pinnedVersion: String?,
    onDismiss: () -> Unit,
    onInstallVersion: (AppVersion) -> Unit,
    onTogglePin: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var expandedIdx by remember { mutableIntStateOf(0) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text("Versions & assets", style = MaterialTheme.typography.titleLargeEmphasized)
            Spacer(Modifier.height(12.dp))
            Column(
                Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                versions.forEachIndexed { idx, v ->
                    val isPinned = pinnedVersion == v.versionName
                    val isExpanded = expandedIdx == idx
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedIdx = if (isExpanded) -1 else idx },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            "v${v.versionName.removePrefix("v")}",
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                        )
                                        if (v.prerelease) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                            ) {
                                                Text(
                                                    "Pre",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                        if (isPinned) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                            ) {
                                                Text(
                                                    "Pinned",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    val meta = listOfNotNull(
                                        v.added.takeIf { it > 0 }?.let(::formatDate),
                                        v.size.takeIf { it > 0 }?.let(::formatSize),
                                        if (v.assets.size > 1) "${v.assets.size} APKs" else null,
                                    ).joinToString(" · ")
                                    if (meta.isNotEmpty()) {
                                        Text(
                                            meta,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                TextButton(onClick = { onTogglePin(v.versionName) }) {
                                    Text(if (isPinned) "Unpin" else "Pin")
                                }
                                FilledTonalButton(
                                    onClick = { onInstallVersion(v) },
                                    shapes = ButtonDefaults.shapes(),
                                    contentPadding = ButtonDefaults.SmallContentPadding,
                                ) {
                                    Text("Install")
                                }
                            }
                            if (isExpanded && v.assets.size > 1) {
                                Spacer(Modifier.height(10.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                Spacer(Modifier.height(8.dp))
                                v.assets.forEach { asset ->
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                onInstallVersion(
                                                    v.copy(
                                                        apkUrl = asset.url,
                                                        size = asset.size,
                                                        assets = listOf(asset),
                                                    ),
                                                )
                                            }
                                            .padding(vertical = 8.dp, horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                asset.name,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (asset.size > 0) {
                                                Text(
                                                    formatSize(asset.size),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        Text(
                                            "Install",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(start = 10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppOptionsSheet(
    globalIncludePrereleases: Boolean,
    appIncludePrereleases: Boolean,
    apkFilterRegex: String,
    currentAssets: List<ApkAsset>,
    activePinnedVersion: String?,
    pinCandidate: String?,
    pinnedCert: String,
    detectedCert: String?,
    onDismiss: () -> Unit,
    onAppIncludePrereleases: (Boolean) -> Unit,
    onApkFilterRegex: (String?) -> Unit,
    onPinnedVersion: (String?) -> Unit,
    onPinnedCert: (String?) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var filterDraft by remember(apkFilterRegex) { mutableStateOf(apkFilterRegex) }
    var certDraft by remember(pinnedCert) { mutableStateOf(pinnedCert) }
    val regexInvalid = remember(filterDraft) {
        filterDraft.isNotBlank() && runCatching { Regex(filterDraft.trim(), RegexOption.IGNORE_CASE) }.isFailure
    }
    val matchCount = remember(filterDraft, currentAssets) {
        if (filterDraft.isBlank() || regexInvalid) null
        else runCatching {
            val r = Regex(filterDraft.trim(), RegexOption.IGNORE_CASE)
            currentAssets.count { r.containsMatchIn(it.name) }
        }.getOrNull()
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("App options", style = MaterialTheme.typography.titleLargeEmphasized)

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Include pre-releases", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            if (globalIncludePrereleases) "Enabled globally in Settings" else "Show beta and RC tags for this app",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = globalIncludePrereleases || appIncludePrereleases,
                        enabled = !globalIncludePrereleases,
                        onCheckedChange = onAppIncludePrereleases,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Pin version", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            activePinnedVersion?.let { "Pinned at v$it (updates skipped)" }
                                ?: "Skip update checks for this app",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = activePinnedVersion != null,
                        onCheckedChange = { checked ->
                            onPinnedVersion(if (checked) pinCandidate ?: "pinned" else null)
                        },
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("APK filename filter (regex)", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        when {
                            regexInvalid -> "Invalid regular expression"
                            matchCount != null -> "Matches $matchCount of ${currentAssets.size} APK(s) in current release"
                            else -> "Example: libre|arm64"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (regexInvalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = filterDraft,
                        onValueChange = { filterDraft = it },
                        singleLine = true,
                        isError = regexInvalid,
                        placeholder = { Text("libre|foss", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        if (apkFilterRegex.isNotBlank() || filterDraft.isNotBlank()) {
                            TextButton(onClick = {
                                filterDraft = ""
                                onApkFilterRegex(null)
                            }) { Text("Clear") }
                        }
                        FilledTonalButton(
                            enabled = !regexInvalid && filterDraft.trim() != apkFilterRegex,
                            onClick = { onApkFilterRegex(filterDraft.trim().ifEmpty { null }) },
                            shapes = ButtonDefaults.shapes(),
                        ) { Text("Save") }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pinned signing certificate (SHA-256)", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Block installs unless the APK matches this signer hash.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = certDraft,
                        onValueChange = { certDraft = it },
                        maxLines = 2,
                        placeholder = { Text("AA:BB:CC:…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        if (detectedCert != null) {
                            TextButton(onClick = {
                                certDraft = detectedCert
                                onPinnedCert(detectedCert)
                            }) { Text("Use current") }
                        }
                        if (pinnedCert.isNotBlank() || certDraft.isNotBlank()) {
                            TextButton(onClick = {
                                certDraft = ""
                                onPinnedCert(null)
                            }) { Text("Clear") }
                        }
                        FilledTonalButton(
                            enabled = ApkInspector.normalizeCertHash(certDraft) != pinnedCert,
                            onClick = { onPinnedCert(certDraft.trim().ifEmpty { null }) },
                            shapes = ButtonDefaults.shapes(),
                        ) { Text("Save") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApkInspectSheet(
    report: ApkReport,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val ty = MaterialTheme.typography
    @Suppress("DEPRECATION")
    val clip = LocalClipboardManager.current
    val sdk = Build.VERSION.SDK_INT
    val deviceAbis = Build.SUPPORTED_ABIS.toSet()
    var showAllPerms by remember { mutableStateOf(false) }
    var showAllLibs by remember { mutableStateOf(false) }

    val hasWarnings = report.signatureMatchesInstalled == false ||
        report.isDebugSigned ||
        report.isDebuggable ||
        report.isTestOnly ||
        !report.compatibleWithDevice ||
        report.minSdk > sdk

    @Composable
    fun SheetSectionTitle(title: String, trailing: String? = null) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 4.dp, top = 22.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                style = ty.titleSmallEmphasized,
                color = cs.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            trailing?.let {
                Text(
                    it,
                    style = ty.labelMedium,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }

    @Composable
    fun MetricRow(
        label: String,
        value: String,
        sub: String? = null,
        warn: Boolean = false,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    label,
                    style = ty.bodyMedium,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                sub?.let {
                    Text(
                        it,
                        style = ty.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Text(
                value,
                style = ty.labelLarge,
                color = if (warn) cs.error else cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 160.dp),
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 36.dp),
        ) {
            Text("APK Inspector", style = ty.headlineSmallEmphasized)
            Spacer(Modifier.height(14.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = if (hasWarnings) cs.errorContainer else cs.primaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(
                        if (hasWarnings) Icons.Default.Warning else Icons.Default.Check,
                        contentDescription = null,
                        tint = if (hasWarnings) cs.onErrorContainer else cs.onPrimaryContainer,
                        modifier = Modifier.size(26.dp),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (hasWarnings) "Review before installing" else "Looks clean",
                            style = ty.titleMediumEmphasized,
                            color = if (hasWarnings) cs.onErrorContainer else cs.onPrimaryContainer,
                        )
                        val summaryParts = buildList {
                            add(
                                if (report.trackers.isEmpty()) "No trackers"
                                else "${report.trackers.size} tracker${if (report.trackers.size == 1) "" else "s"}",
                            )
                            when (report.signatureMatchesInstalled) {
                                true -> add("Signature verified")
                                false -> add("Signature mismatch")
                                null -> add(formatSize(report.fileSizeBytes))
                            }
                            if (!report.compatibleWithDevice) add("Unsupported CPU")
                        }
                        Text(
                            summaryParts.joinToString(" · "),
                            style = ty.bodySmall,
                            color = (if (hasWarnings) cs.onErrorContainer else cs.onPrimaryContainer).copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PermissionChip("Target Android ${ApkInspector.androidVersionLabel(report.targetSdk)}")
                PermissionChip(if (report.abis.isEmpty()) "Universal" else report.abis.joinToString(" · ") { ApkInspector.shortAbi(it) })
                report.frameworks.forEach { PermissionChip(it) }
                report.is16KbAligned?.let { ok ->
                    PermissionChip(if (ok) "16 KB aligned" else "Not 16 KB aligned")
                }
            }

            SheetSectionTitle("Compatibility & Build")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerHigh,
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricRow(
                        label = "Minimum OS",
                        value = "Android ${ApkInspector.androidVersionLabel(report.minSdk)}",
                        sub = if (report.minSdk > sdk) "Requires API ${report.minSdk}; this device is API $sdk" else "API ${report.minSdk}",
                        warn = report.minSdk > sdk,
                    )
                    MetricRow(
                        label = "Target OS",
                        value = "Android ${ApkInspector.androidVersionLabel(report.targetSdk)}",
                        sub = "API ${report.targetSdk}" + if (report.compileSdk > 0) " · Compiled API ${report.compileSdk}" else "",
                        warn = sdk >= 34 && report.targetSdk < 24,
                    )
                    MetricRow(
                        label = "Architecture",
                        value = if (report.abis.isEmpty()) "Any" else report.abis.joinToString { ApkInspector.shortAbi(it) },
                        sub = when {
                            report.abis.isEmpty() -> "No native binaries"
                            report.compatibleWithDevice -> "Matches ${deviceAbis.filter { it in report.abis }.joinToString { ApkInspector.shortAbi(it) }}"
                            else -> "Incompatible with this device"
                        },
                        warn = !report.compatibleWithDevice,
                    )
                    report.is16KbAligned?.let { ok ->
                        MetricRow(
                            label = "16 KB page size",
                            value = if (ok) "Ready" else "${report.unaligned64BitLibs.size} unaligned",
                            sub = if (ok) "64-bit libraries aligned" else report.unaligned64BitLibs.joinToString { it.fileName },
                            warn = !ok,
                        )
                    }
                    MetricRow(
                        label = "DEX bytecode",
                        value = "${report.dexCount} file${if (report.dexCount == 1) "" else "s"}",
                        sub = "${"%,d".format(report.classCount)} classes" + if (report.frameworks.isNotEmpty()) " · ${report.frameworks.joinToString()}" else "",
                    )
                    if (report.isDebuggable || report.isTestOnly) {
                        MetricRow(
                            label = "Build flags",
                            value = listOfNotNull(
                                if (report.isDebuggable) "Debuggable" else null,
                                if (report.isTestOnly) "Test-only" else null,
                            ).joinToString(" · "),
                            warn = true,
                        )
                    }
                }
            }

            SheetSectionTitle("Trackers", "${report.trackers.size} found")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerHigh,
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (report.trackers.isEmpty()) {
                        Text("No known tracker SDKs detected in DEX code.", style = ty.bodyMedium, color = cs.onSurface)
                    } else {
                        report.trackers.forEach { (name, category) ->
                            MetricRow(
                                label = name,
                                value = category,
                                warn = category == "Advertising" || category == "Attribution",
                            )
                        }
                    }
                }
            }

            SheetSectionTitle("Permissions", "${report.permissions.size} total")
            if (report.permissions.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerHigh,
                ) {
                    Text(
                        "Requests no permissions.",
                        style = ty.bodyMedium,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                val visiblePerms = if (showAllPerms) report.permissions else report.permissions.take(6)
                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    visiblePerms.forEachIndexed { idx, p ->
                        SegmentedListItem(
                            shapes = ListItemDefaults.segmentedShapes(idx, visiblePerms.size),
                            colors = ListItemDefaults.segmentedColors(containerColor = cs.surfaceContainerHigh),
                            supportingContent = {
                                Text(p.rawName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            },
                            trailingContent = {
                                if (p.isNewInUpdate || p.isSensitive) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (p.isNewInUpdate) cs.errorContainer else cs.tertiaryContainer,
                                    ) {
                                        Text(
                                            if (p.isNewInUpdate) "New" else "Sensitive",
                                            style = ty.labelSmall,
                                            color = if (p.isNewInUpdate) cs.onErrorContainer else cs.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            },
                        ) {
                            Text(
                                p.label,
                                style = ty.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (report.permissions.size > 6) {
                    TextButton(
                        onClick = { showAllPerms = !showAllPerms },
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        Text(if (showAllPerms) "Show fewer" else "Show all ${report.permissions.size} permissions")
                    }
                }
            }

            SheetSectionTitle("Components")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerHigh,
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    report.components.forEach { c ->
                        MetricRow(
                            label = c.label,
                            value = "${c.totalCount}" + if (c.exportedCount > 0) " (${c.exportedCount} exported)" else "",
                        )
                    }
                }
            }

            if (report.nativeLibs.isNotEmpty()) {
                SheetSectionTitle("Native libraries", "${report.nativeLibs.size} total")
                val visibleLibs = if (showAllLibs) report.nativeLibs else report.nativeLibs.take(6)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerHigh,
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        visibleLibs.forEach { lib ->
                            val unaligned = (lib.abi == "arm64-v8a" || lib.abi == "x86_64") &&
                                lib.pageAlign != null && lib.pageAlign < 16_384L
                            MetricRow(
                                label = lib.fileName,
                                value = "${ApkInspector.shortAbi(lib.abi)} · ${formatSize(lib.sizeBytes)}",
                                sub = if (unaligned) "Not 16 KB aligned" else null,
                                warn = unaligned,
                            )
                        }
                    }
                }
                if (report.nativeLibs.size > 6) {
                    TextButton(
                        onClick = { showAllLibs = !showAllLibs },
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        Text(if (showAllLibs) "Show fewer" else "Show all ${report.nativeLibs.size} libraries")
                    }
                }
            }

            SheetSectionTitle("Size breakdown", formatSize(report.fileSizeBytes))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerHigh,
            ) {
                val total = report.sizeBreakdown.sumOf { it.second }.coerceAtLeast(1L)
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    report.sizeBreakdown.forEach { (group, bytes) ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MetricRow(group, formatSize(bytes))
                            LinearProgressIndicator(
                                progress = { bytes.toFloat() / total },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                drawStopIndicator = {},
                            )
                        }
                    }
                }
            }

            SheetSectionTitle("Signature & Checksums")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerHigh,
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricRow(
                        label = "Installed match",
                        value = when (report.signatureMatchesInstalled) {
                            true -> "Matches"
                            false -> "Mismatch!"
                            null -> "Not installed"
                        },
                        warn = report.signatureMatchesInstalled == false,
                    )
                    if (report.isDebugSigned) {
                        MetricRow("Signing certificate", "Android Debug key", warn = true)
                    }
                    report.signerSha256?.let { sig ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Signer SHA-256", style = ty.labelMedium, color = cs.onSurfaceVariant)
                            TextButton(onClick = { clip.setText(AnnotatedString(sig)) }) { Text("Copy") }
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surfaceContainerHighest,
                        ) {
                            Text(
                                sig,
                                style = ty.bodySmall.copy(fontFamily = FontFamily.Monospace, lineHeight = 18.sp),
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("APK SHA-256", style = ty.labelMedium, color = cs.onSurfaceVariant)
                        TextButton(onClick = { clip.setText(AnnotatedString(report.apkSha256)) }) { Text("Copy") }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = cs.surfaceContainerHighest,
                    ) {
                        Text(
                            report.apkSha256,
                            style = ty.bodySmall.copy(fontFamily = FontFamily.Monospace, lineHeight = 18.sp),
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                    FilledTonalButton(
                        onClick = { openUrl(context, "https://www.virustotal.com/gui/file/${report.apkSha256}") },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Check on VirusTotal")
                    }
                }
            }
        }
    }
}

@Composable
private fun AppBottomBar(
    app: App,
    compatible: AppVersion?,
    resolving: Boolean,
    resolveError: String?,
    installedCode: Int?,
    updating: Boolean,
    task: PackageTask?,
    cachedFile: File?,
    signatureMismatchMessage: String? = null,
    onAction: () -> Unit,
    onCancel: () -> Unit,
    onDeleteCached: () -> Unit,
    onUninstall: () -> Unit,
    onUninstallConflict: () -> Unit,
) {
    val context = LocalContext.current
    val launchIntent = remember(app.packageName, installedCode) {
        if (installedCode != null) ApkInstaller.launchIntent(context, app.packageName) else null
    }
    val barShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    Surface(
        shape = barShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
            val conflictBanner = when {
                task is PackageTask.Failed -> task.message to task.isConflict
                signatureMismatchMessage != null && updating -> signatureMismatchMessage to true
                else -> null
            }
            if (conflictBanner != null) {
                Text(
                    conflictBanner.first,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                )
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val btnH = ButtonDefaults.MediumContainerHeight
                val btnMod = Modifier.heightIn(min = btnH)
                val sideMod = Modifier.size(btnH)
                val btnShapes = ButtonDefaults.shapesFor(btnH)
                val iconShapes = IconButtonDefaults.shapes()
                when {
                    resolving && installedCode == null -> {
                        Button(
                            onClick = {},
                            enabled = false,
                            shapes = btnShapes,
                            modifier = Modifier.weight(1f).then(btnMod),
                        ) {
                            LoadingIndicator(Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Finding release…", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    compatible == null && installedCode == null -> {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.weight(1f).then(btnMod),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text(
                                    resolveError ?: "No APK release found",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    task is PackageTask.Queued -> {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.weight(1f).then(btnMod),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "Queued…",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                        FilledTonalIconButton(onClick = onCancel, modifier = sideMod, shapes = iconShapes) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel")
                        }
                    }
                    task is PackageTask.Downloading -> {
                        val p by animateFloatAsState(
                            targetValue = task.progress ?: 0f,
                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                            label = "dl",
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f).then(btnMod),
                        ) {
                            Row(
                                Modifier.padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (task.progress == null) {
                                    LinearWavyProgressIndicator(Modifier.weight(1f))
                                } else {
                                    LinearWavyProgressIndicator(progress = { p }, modifier = Modifier.weight(1f))
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        "${(p * 100).toInt()}%",
                                        style = MaterialTheme.typography.titleMediumEmphasized.copy(fontFeatureSettings = "tnum"),
                                    )
                                }
                            }
                        }
                        FilledTonalIconButton(onClick = onCancel, modifier = sideMod, shapes = iconShapes) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel download")
                        }
                    }
                    task is PackageTask.Installing -> {
                        Button(
                            onClick = {},
                            enabled = false,
                            shapes = btnShapes,
                            modifier = Modifier.weight(1f).then(btnMod),
                        ) {
                            LoadingIndicator(Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Installing…", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    conflictBanner?.second == true -> {
                        Button(
                            onClick = onUninstallConflict,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                            ),
                            shapes = btnShapes,
                            modifier = Modifier.weight(1f).then(btnMod),
                        ) {
                            Text("Uninstall", style = MaterialTheme.typography.titleMedium)
                        }
                        if (cachedFile != null) {
                            FilledTonalIconButton(onClick = onDeleteCached, modifier = sideMod, shapes = iconShapes) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete downloaded APK")
                            }
                        }
                    }
                    cachedFile != null && (installedCode == null || updating) -> {
                        Button(
                            onClick = onAction,
                            shapes = btnShapes,
                            modifier = Modifier.weight(1f).then(btnMod),
                        ) {
                            Text("Install", style = MaterialTheme.typography.titleMedium)
                        }
                        FilledTonalIconButton(onClick = onDeleteCached, modifier = sideMod, shapes = iconShapes) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete downloaded APK")
                        }
                    }
                    installedCode != null && !updating -> {
                        FilledTonalIconButton(onClick = onUninstall, modifier = sideMod, shapes = iconShapes) {
                            Icon(Icons.Default.Delete, contentDescription = "Uninstall")
                        }
                        Button(
                            onClick = onAction,
                            shapes = btnShapes,
                            modifier = Modifier.weight(1f).then(btnMod),
                        ) {
                            Text(
                                if (launchIntent != null) "Open" else "App info",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                    updating -> {
                        FilledTonalIconButton(onClick = onUninstall, modifier = sideMod, shapes = iconShapes) {
                            Icon(Icons.Default.Delete, contentDescription = "Uninstall")
                        }
                        Button(
                            onClick = onAction,
                            shapes = btnShapes,
                            modifier = Modifier.weight(1f).then(btnMod),
                        ) {
                            val sizeLabel = compatible?.size?.takeIf { it > 0 }?.let(::formatSize)
                            Text(
                                listOfNotNull("Update", sizeLabel).joinToString(" · "),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    else -> {
                        Button(
                            onClick = onAction,
                            shapes = btnShapes,
                            modifier = Modifier.weight(1f).then(btnMod),
                        ) {
                            val sizeLabel = compatible?.size?.takeIf { it > 0 }?.let(::formatSize)
                            val label = if (task is PackageTask.Failed) "Retry" else "Download"
                            Text(
                                listOfNotNull(label, sizeLabel).joinToString(" · "),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCell(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier.padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            value,
            style = MaterialTheme.typography.titleMediumEmphasized,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun StatActionCell(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(Modifier.height(22.dp), contentAlignment = Alignment.Center) { icon() }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun FeatureHeader(app: App) {
    val bannerHeight = 224.dp
    val shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
    Box(Modifier.fillMaxWidth().height(bannerHeight + 48.dp)) {
        RemoteImage(
            app.featureGraphicUrl,
            Modifier.fillMaxWidth().height(bannerHeight).clip(shape),
            maxPx = 1080,
        )
        Box(
            Modifier.fillMaxWidth().height(bannerHeight).clip(shape).background(
                Brush.verticalGradient(
                    0f to MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                    0.3f to Color.Transparent,
                    0.72f to Color.Transparent,
                    1f to MaterialTheme.colorScheme.surface,
                ),
            ),
        )
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.align(Alignment.BottomCenter).size(104.dp),
        ) {
            Box(Modifier.padding(4.dp)) {
                RemoteImage(
                    app.iconUrl,
                    Modifier.fillMaxSize().clip(RoundedCornerShape(26.dp)),
                    maxPx = 256,
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmallEmphasized,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 10.dp),
    )
}

@Composable
private fun InfoCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = ShapeDefaults.Large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
    ) {
        Column(Modifier.padding(horizontal = 16.dp), content = content)
    }
}

@Composable
private fun AntiFeatureCard(antiFeatures: List<AntiFeature>, modifier: Modifier = Modifier) {
    Surface(
        shape = ShapeDefaults.Large,
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            antiFeatures.forEach { anti ->
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp).padding(top = 1.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            antiFeatureTitle(anti.key),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Text(
                            antiFeatureText(anti),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandToggle(expanded: Boolean, label: String, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "expand")
        Icon(
            Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            modifier = Modifier.rotate(rotation),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(112.dp),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PermissionChip(text: String) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun LinkRow(label: String, url: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = ShapeDefaults.Small,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodyMedium)
                Text(
                    url.removePrefix("https://").removePrefix("http://").removePrefix("mailto:"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AppsTab(
    updates: List<Pair<App, AppVersion>>,
    installedApps: List<App>,
    customRepos: List<App>,
    hiddenApps: List<App>,
    savedApps: List<App>,
    installed: Map<String, Int>,
    installedNames: Map<String, String>,
    ignoredCount: Int,
    tasks: Map<String, PackageTask>,
    cachedApkNames: Set<String>,
    isRefreshing: Boolean,
    horizontalMargin: Dp = 16.dp,
    onOpen: (App) -> Unit,
    onUnhide: (String) -> Unit,
    onSkipUpdate: (String, String) -> Unit,
    onClearIgnored: () -> Unit,
    onRefreshIndex: () -> Unit,
    cacheDir: File,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val updatePkgs = remember(updates) { updates.mapTo(HashSet()) { it.first.packageName } }
    var prevCount by remember { mutableIntStateOf(updates.size) }
    LaunchedEffect(updates.size) {
        if (prevCount > 0 && updates.isEmpty()) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        prevCount = updates.size
    }

    val pullState = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        state = pullState,
        onRefresh = onRefreshIndex,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = pullState,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        if (updates.isEmpty() && installedApps.isEmpty() && customRepos.isEmpty() && hiddenApps.isEmpty() && savedApps.isEmpty()) {
            val badgeScale = remember { Animatable(0.6f) }
            LaunchedEffect(Unit) {
                badgeScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
            }
            Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .size(84.dp)
                            .graphicsLayer {
                                scaleX = badgeScale.value
                                scaleY = badgeScale.value
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(36.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "All installed apps are up to date",
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    Modifier.fillMaxSize().widthIn(max = 960.dp),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                    contentPadding = PaddingValues(start = horizontalMargin, end = horizontalMargin, top = 8.dp, bottom = 32.dp),
                ) {
                if (updates.isEmpty()) {
                    item(key = "up_to_date_banner", contentType = "banner") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        ) {
                            Row(
                                Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    "All installed apps are up to date",
                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                } else {
                    if (installedApps.isNotEmpty()) {
                        item(key = "updates_header", contentType = "header") {
                            ExpressiveSectionTitle("Available updates", subtitle = "${updates.size} ready", horizontalPadding = 4.dp)
                        }
                    }
                    itemsIndexed(updates, key = { _, it -> "upd:${it.first.packageName}" }, contentType = { _, _ -> "update_row" }) { index, (app, version) ->
                        val task = tasks[app.packageName]
                        val cached = remember(app.packageName, version, task) {
                            (task as? PackageTask.Downloaded)?.file
                                ?: ApkInstaller.cachedApk(cacheDir, app.packageName, version.versionCode, version.size, version.versionName)
                        }
                        val shapes = ListItemDefaults.segmentedShapes(index, updates.size)
                        val interactionSource = remember { MutableInteractionSource() }
                        SegmentedListItem(
                            onClick = { onOpen(app) },
                            shapes = shapes,
                            modifier = Modifier.reveal(index).expressivePress(interactionSource),
                            colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            leadingContent = {
                                RemoteImage(app.iconUrl, Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)), maxPx = 160)
                            },
                            trailingContent = {
                                when (task) {
                                    is PackageTask.Queued -> {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "Queued",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            IconButton(onClick = { ApkInstaller.cancel(app.packageName) }, shapes = IconButtonDefaults.shapes()) {
                                                Icon(Icons.Default.Close, contentDescription = "Cancel")
                                            }
                                        }
                                    }
                                    is PackageTask.Downloading -> {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                task.progress?.let { "${(it * 100).toInt()}%" } ?: "…",
                                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            IconButton(onClick = { ApkInstaller.cancel(app.packageName) }, shapes = IconButtonDefaults.shapes()) {
                                                Icon(Icons.Default.Close, contentDescription = "Cancel")
                                            }
                                        }
                                    }
                                    is PackageTask.Installing -> {
                                        Text(
                                            "Installing…",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    else -> {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            FilledTonalButton(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    if (task is PackageTask.Failed && task.isConflict) {
                                                        ApkInstaller.clearError(app.packageName)
                                                        ApkInstaller.uninstall(context, app.packageName)
                                                    } else if (!ApkInstaller.canUsePrivilegedInstaller(app.packageName, context.packageName) && !ApkInstaller.canInstall(context)) {
                                                        ApkInstaller.openInstallSettings(context)
                                                    } else if (cached != null) {
                                                        ApkInstaller.startInstallCached(context, app.packageName, cached)
                                                    } else {
                                                        ApkInstaller.startDownloadAndInstall(context, app.packageName, version)
                                                    }
                                                },
                                                shapes = ButtonDefaults.shapes(),
                                            ) {
                                                Text(
                                                    when {
                                                        task is PackageTask.Failed && task.isConflict -> "Uninstall"
                                                        task is PackageTask.Failed -> "Retry"
                                                        cached != null -> "Install"
                                                        else -> "Update"
                                                    },
                                                )
                                            }
                                            if (version.versionName.isNotEmpty() && task == null) {
                                                IconButton(
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onSkipUpdate(app.packageName, version.versionName)
                                                    },
                                                    shapes = IconButtonDefaults.shapes(),
                                                ) {
                                                    Icon(Icons.Default.Close, contentDescription = "Skip this version")
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            supportingContent = {
                                Column {
                                    Text(
                                        listOfNotNull(
                                            version.versionName.takeIf { it.isNotEmpty() },
                                            version.size.takeIf { it > 0 }?.let(::formatSize),
                                        ).joinToString(" · "),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (task is PackageTask.Downloading) {
                                        Spacer(Modifier.height(6.dp))
                                        val p = task.progress
                                        if (p == null) {
                                            LinearWavyProgressIndicator(Modifier.fillMaxWidth())
                                        } else {
                                            LinearWavyProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
                                        }
                                    }
                                    if (task is PackageTask.Failed) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            task.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            },
                            verticalAlignment = Alignment.CenterVertically,
                            interactionSource = interactionSource,
                        ) {
                            Text(
                                app.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (ignoredCount > 0) {
                    item(key = "ignored_footer", contentType = "footer") {
                        Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                            TextButton(onClick = onClearIgnored) {
                                Text("Show $ignoredCount skipped update${if (ignoredCount == 1) "" else "s"}")
                            }
                        }
                    }
                }
                if (installedApps.isNotEmpty()) {
                    item(key = "installed_header", contentType = "header") {
                        ExpressiveSectionTitle("Installed", subtitle = "${installedApps.size} apps tracked", horizontalPadding = 4.dp)
                    }
                    itemsIndexed(installedApps, key = { _, it -> "inst:${it.packageName}" }, contentType = { _, _ -> "installed_row" }) { index, app ->
                        val interactionSource = remember { MutableInteractionSource() }
                        val verName = installedNames[app.packageName].orEmpty()
                        val launchIntent = remember(app.packageName) {
                            ApkInstaller.launchIntent(context, app.packageName)
                        }
                        SegmentedListItem(
                            onClick = { onOpen(app) },
                            shapes = ListItemDefaults.segmentedShapes(index, installedApps.size),
                            modifier = Modifier.expressivePress(interactionSource),
                            colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            leadingContent = {
                                RemoteImage(app.iconUrl, Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)), maxPx = 160)
                            },
                            trailingContent = {
                                if (launchIntent != null) {
                                    FilledTonalButton(
                                        onClick = { context.startActivity(launchIntent) },
                                        shapes = ButtonDefaults.shapes(),
                                        contentPadding = ButtonDefaults.SmallContentPadding,
                                    ) {
                                        Text("Open", maxLines = 1, softWrap = false)
                                    }
                                }
                            },
                            supportingContent = {
                                Text(
                                    if (verName.isNotEmpty()) "v$verName" else app.packageName,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            verticalAlignment = Alignment.CenterVertically,
                            interactionSource = interactionSource,
                        ) {
                            Text(
                                app.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (customRepos.isNotEmpty()) {
                    item(key = "custom_repos_header", contentType = "header") {
                        ExpressiveSectionTitle("Custom repos", subtitle = "${customRepos.size} added", horizontalPadding = 4.dp)
                    }
                    itemsIndexed(customRepos, key = { _, it -> "repo:${it.packageName}" }, contentType = { _, _ -> "app_row" }) { index, app ->
                        AppRow(
                            app = app,
                            index = index,
                            count = customRepos.size,
                            installedCode = installed[app.packageName],
                            hasUpdate = app.packageName in updatePkgs,
                            task = tasks[app.packageName],
                            cachedApkNames = cachedApkNames,
                            showTrailingStatus = true,
                        ) { onOpen(app) }
                    }
                }
                if (hiddenApps.isNotEmpty()) {
                    item(key = "hidden_header", contentType = "header") {
                        ExpressiveSectionTitle("Hidden apps", subtitle = "${hiddenApps.size} hidden • Tap to unhide", horizontalPadding = 4.dp)
                    }
                    itemsIndexed(hiddenApps, key = { _, it -> "hidden:${it.packageName}" }, contentType = { _, _ -> "app_row" }) { index, app ->
                        AppRow(
                            app = app,
                            index = index,
                            count = hiddenApps.size,
                            installedCode = installed[app.packageName],
                            hasUpdate = false,
                            task = null,
                            cachedApkNames = cachedApkNames,
                            showTrailingStatus = false,
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onUnhide(app.packageName)
                        }
                    }
                }
                if (savedApps.isNotEmpty()) {
                    item(key = "saved_header", contentType = "header") {
                        ExpressiveSectionTitle("Saved", subtitle = "${savedApps.size} bookmarked", horizontalPadding = 4.dp)
                    }
                    itemsIndexed(savedApps, key = { _, it -> "saved:${it.packageName}" }, contentType = { _, _ -> "app_row" }) { index, app ->
                        AppRow(
                            app = app,
                            index = index,
                            count = savedApps.size,
                            installedCode = installed[app.packageName],
                            hasUpdate = app.packageName in updatePkgs,
                            task = tasks[app.packageName],
                            cachedApkNames = cachedApkNames,
                            showTrailingStatus = true,
                        ) { onOpen(app) }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    themeMode: String,
    githubToken: String,
    autoDeleteApk: Boolean,
    includePrereleases: Boolean,
    installMethod: String,
    bgCheckEnabled: Boolean,
    bgCheckWifiOnly: Boolean,
    bgCheckHours: Int,
    prefs: android.content.SharedPreferences,
    onThemeMode: (String) -> Unit,
    onGithubToken: (String) -> Unit,
    onAutoDeleteApk: (Boolean) -> Unit,
    onIncludePrereleases: (Boolean) -> Unit,
    onInstallMethod: (String) -> Unit,
    onBgCheckEnabled: (Boolean) -> Unit,
    onBgCheckWifiOnly: (Boolean) -> Unit,
    onBgCheckHours: (Int) -> Unit,
    onBackupImported: (HumeBackupData) -> Unit,
    onBack: () -> Unit,
    onRefreshIndex: () -> Unit,
    cacheDir: File,
) {
    val settingsContext = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    var tokenDraft by rememberSaveable(githubToken) { mutableStateOf(githubToken) }
    var backupStatus by remember { mutableStateOf<String?>(null) }
    var shizukuAvailable by remember { mutableStateOf(ApkInstaller.isShizukuAvailable()) }
    var shizukuGranted by remember { mutableStateOf(ApkInstaller.isShizukuGranted()) }
    DisposableEffect(Unit) {
        val listener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
            shizukuAvailable = ApkInstaller.isShizukuAvailable()
            shizukuGranted = grantResult == PackageManager.PERMISSION_GRANTED
        }
        runCatching { Shizuku.addRequestPermissionResultListener(listener) }
        onDispose { runCatching { Shizuku.removeRequestPermissionResultListener(listener) } }
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onBgCheckEnabled(granted)
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val res = runCatching {
                val json = HumePrefs.exportBackupJson(prefs)
                settingsContext.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("Could not open file")
            }
            backupStatus = res.fold({ "Backup exported" }, { "Export failed: ${it.message}" })
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val res = runCatching {
                val raw = settingsContext.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
                    ?: error("Could not read file")
                HumePrefs.importBackupJson(prefs, raw).getOrThrow()
            }
            backupStatus = res.fold(
                { data ->
                    onBackupImported(data)
                    "Backup restored (${data.customRepos.size} custom, ${data.favorites.size} saved)"
                },
                { "Import failed: ${it.message}" },
            )
        }
    }
    val settingsScope = rememberCoroutineScope()
    val imageBytes by produceState(0L, tick) {
        value = withContext(Dispatchers.IO) { ImageCache.diskSize() }
    }
    val apkBytes by produceState(0L, tick) {
        value = withContext(Dispatchers.IO) { ApkInstaller.cacheSize(cacheDir) }
    }
    val modes = listOf(
        "system" to "System",
        "light" to "Light",
        "dark" to "Dark",
        "amoled" to "AMOLED",
    )
    val haptic = LocalHapticFeedback.current
    Scaffold(
        topBar = {
            HumeTopBar(
                onBack = onBack,
                title = { Text("Settings", style = MaterialTheme.typography.titleLargeEmphasized) },
            )
        },
    ) { inner ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.fillMaxSize().widthIn(max = 840.dp).verticalScroll(rememberScrollState()).padding(bottom = 32.dp),
            ) {
            SectionHeader("Appearance")
            var themeMenuOpen by remember { mutableStateOf(false) }
            val currentModeLabel = modes.firstOrNull { it.first == themeMode }?.second ?: "System"
            InfoCard {
                Box {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { themeMenuOpen = true }
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Theme", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                currentModeLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = "Select theme",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    DropdownMenu(
                        expanded = themeMenuOpen,
                        onDismissRequest = { themeMenuOpen = false },
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        modes.forEach { (key, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                trailingIcon = if (themeMode == key) {
                                    { Icon(Icons.Default.Check, contentDescription = null) }
                                } else {
                                    null
                                },
                                onClick = {
                                    themeMenuOpen = false
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onThemeMode(key)
                                },
                            )
                        }
                    }
                }
            }

            SectionHeader("Storage")
            InfoCard {
                StorageRow("Image cache", imageBytes) {
                    settingsScope.launch(Dispatchers.IO) {
                        ImageCache.clear()
                        withContext(Dispatchers.Main) { tick++ }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                StorageRow("Downloaded APKs", apkBytes) {
                    settingsScope.launch(Dispatchers.IO) {
                        ApkInstaller.clearCache(cacheDir)
                        withContext(Dispatchers.Main) { tick++ }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Auto-delete after install", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Remove downloaded APKs once installed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = autoDeleteApk,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAutoDeleteApk(it)
                        },
                    )
                }
            }

            SectionHeader("Updates")
            InfoCard {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Include pre-releases", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Allow beta and RC builds for all apps",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = includePrereleases,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onIncludePrereleases(it)
                        },
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Background update checks", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Notify when installed apps have updates",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = bgCheckEnabled,
                        onCheckedChange = { enabled ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(settingsContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onBgCheckEnabled(enabled)
                            }
                        },
                    )
                }
                if (bgCheckEnabled) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Wi-Fi only", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Skip checks on metered networks",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = bgCheckWifiOnly,
                            onCheckedChange = onBgCheckWifiOnly,
                        )
                    }
                    Text(
                        "Check interval",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(6, 12, 24).forEach { hrs ->
                            FilterChip(
                                selected = bgCheckHours == hrs,
                                onClick = { onBgCheckHours(hrs) },
                                label = { Text("${hrs}h", maxLines = 1, softWrap = false) },
                            )
                        }
                    }
                }
            }

            SectionHeader("Installer")
            InfoCard {
                Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "standard" to "Standard",
                            "shizuku" to "Shizuku",
                            "root" to "Root",
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = installMethod == key,
                                onClick = {
                                    shizukuAvailable = ApkInstaller.isShizukuAvailable()
                                    shizukuGranted = ApkInstaller.isShizukuGranted()
                                    onInstallMethod(key)
                                },
                                label = { Text(label, maxLines = 1, softWrap = false) },
                            )
                        }
                    }
                    Text(
                        when (installMethod) {
                            "shizuku" -> when {
                                shizukuGranted -> "Shizuku connected for silent updates."
                                shizukuAvailable -> "Shizuku running — grant permission to enable silent installs."
                                else -> "Start Shizuku to install updates without prompts."
                            }
                            "root" -> "Uses su + pm install for silent updates."
                            else -> "Uses Android's standard package installer."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (installMethod == "shizuku" && !shizukuGranted) {
                        var shizukuStatus by remember { mutableStateOf<String?>(null) }
                        if (shizukuAvailable) {
                            FilledTonalButton(
                                onClick = {
                                    val sent = ApkInstaller.requestShizukuPermission()
                                    shizukuAvailable = ApkInstaller.isShizukuAvailable()
                                    shizukuGranted = ApkInstaller.isShizukuGranted()
                                    shizukuStatus = if (!sent) "Shizuku is unavailable or outdated." else null
                                },
                                shapes = ButtonDefaults.shapes(),
                            ) { Text("Grant Shizuku permission") }
                        }
                        shizukuStatus?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            SectionHeader("Backup")
            InfoCard {
                Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Export or restore custom repos, saved apps, filters, pins, and settings as JSON (excludes GitHub token).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { exportLauncher.launch("hume-backup.json") },
                            shapes = ButtonDefaults.shapes(),
                        ) { Text("Export") }
                        FilledTonalButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                            shapes = ButtonDefaults.shapes(),
                        ) { Text("Import") }
                    }
                    backupStatus?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            SectionHeader("GitHub")
            InfoCard {
                Column(Modifier.padding(vertical = 12.dp)) {
                    Text(
                        "Personal access token (optional)",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "Raises GitHub release checks from 60 to 5,000 requests/hour.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    var tokenStatus by remember { mutableStateOf<String?>(null) }
                    OutlinedTextField(
                        value = tokenDraft,
                        onValueChange = {
                            tokenDraft = it
                            tokenStatus = null
                        },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        placeholder = { Text("ghp_…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            tokenStatus.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row {
                            if (tokenDraft.isNotEmpty() || githubToken.isNotEmpty()) {
                                TextButton(onClick = {
                                    tokenDraft = ""
                                    onGithubToken("")
                                    tokenStatus = "Token cleared"
                                }) { Text("Clear") }
                            }
                            FilledTonalButton(
                                onClick = {
                                    val trimmed = tokenDraft.trim()
                                    tokenDraft = trimmed
                                    onGithubToken(trimmed)
                                    tokenStatus = if (trimmed.isEmpty()) "Token cleared" else "Token saved"
                                },
                                enabled = tokenDraft.trim() != githubToken,
                                shapes = ButtonDefaults.shapes(),
                            ) { Text("Save") }
                        }
                    }
                }
            }

            Button(
                onClick = onRefreshIndex,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 20.dp).height(52.dp),
            ) {
                Text("Check for updates", style = MaterialTheme.typography.titleMedium)
            }

            SectionHeader("About & compliance")
            InfoCard {
                Text(
                    "Open-source catalog with F-Droid metadata. APKs download directly from upstream GitHub, GitLab & Codeberg releases.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                LinkRow(
                    "Request app removal",
                    "https://github.com/sidhant947/Hume/issues/new?title=App+Removal+Request",
                ) {
                    openUrl(settingsContext, "https://github.com/sidhant947/Hume/issues/new?title=App+Removal+Request")
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                LinkRow(
                    "Hume on GitHub",
                    "https://github.com/sidhant947/Hume",
                ) {
                    openUrl(settingsContext, "https://github.com/sidhant947/Hume")
                }
            }
        }
        }
    }
}

@Composable
private fun StorageRow(label: String, bytes: Long, onClear: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                if (bytes > 0) formatSize(bytes) else "Empty",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onClear, enabled = bytes > 0, shapes = ButtonDefaults.shapes()) { Text("Clear") }
    }
}

private fun antiFeatureTitle(key: String) = when (key) {
    "Ads" -> "Advertising"
    "Tracking" -> "Tracking"
    "NonFreeNet" -> "Non-free network services"
    "NonFreeDep" -> "Non-free dependencies"
    "NonFreeAdd" -> "Non-free add-ons"
    "NonFreeAssets" -> "Non-free assets"
    "NonFreeComp" -> "Non-free components"
    "UpstreamNonFree" -> "Non-free upstream"
    "KnownVuln" -> "Known vulnerability"
    "NoSourceSince" -> "Source code unavailable"
    "TetheredNet" -> "Tethered to a network service"
    "NSFW" -> "Not safe for work"
    "DisabledAlgorithm" -> "Disabled signing algorithm"
    "ApplicationDebuggable" -> "Debuggable application"
    else -> key
}

private fun antiFeatureText(anti: AntiFeature) = when {
    anti.key == "NoSourceSince" && anti.reason.isNotEmpty() -> "Has not been updated from source since version ${anti.reason}."
    anti.reason.isNotEmpty() -> anti.reason
    anti.key == "Ads" -> "Contains advertising."
    anti.key == "Tracking" -> "Tracks you or your device."
    anti.key == "NonFreeNet" -> "Promotes or depends on a non-free network service."
    anti.key == "NonFreeDep" -> "Depends on a non-free dependency."
    anti.key == "NonFreeAdd" -> "Promotes non-free add-ons."
    anti.key == "NonFreeAssets" -> "Contains or uses non-free assets."
    anti.key == "NonFreeComp" -> "Includes non-free components."
    anti.key == "UpstreamNonFree" -> "The upstream project is not free software."
    anti.key == "KnownVuln" -> "Has a known security vulnerability."
    anti.key == "NoSourceSince" -> "Has not been updated from source for a long time."
    anti.key == "TetheredNet" -> "Tethered to a specific network service."
    anti.key == "NSFW" -> "Not safe for work."
    else -> "This app has an anti-feature."
}

private fun openUrl(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

private val essentialPackages = listOf(
    "org.schabi.newpipe",
    "app.organicmaps",
    "com.beemdevelopment.aegis",
    "org.localsend.localsend_app",
    "org.fossify.notes",
    "com.ichi2.anki",
    "com.kunzisoft.keepass.free",
)

private val popularGamePackages = listOf(
    "com.sidhant.arrowescape",
    "com.sidhant.goose",
    "com.sidhant.watersort",
    "com.sidhant.blockblast",
    "com.sidhant.nonogram",
    "com.sidhant.echotiles",
    "com.sidhant.puzzle",
)

private fun App.isStale(nowMs: Long = System.currentTimeMillis()): Boolean =
    lastUpdated > 0 && nowMs - lastUpdated > 730L * 86_400_000L

private fun formatRelativeDate(ms: Long): String {
    val diff = (System.currentTimeMillis() - ms).coerceAtLeast(0L)
    val days = diff / 86_400_000L
    return when {
        days == 0L -> "today"
        days == 1L -> "yesterday"
        days < 30L -> "$days days ago"
        else -> formatDate(ms)
    }
}

@Composable
private fun AddRepoDialog(
    githubToken: String,
    existingApps: List<App>,
    initialUrl: String = "",
    onDismiss: () -> Unit,
    onAdded: (App) -> Unit,
) {
    var urlInput by remember(initialUrl) { mutableStateOf(initialUrl) }
    var busy by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        title = { Text("Add repository", style = MaterialTheme.typography.headlineSmallEmphasized) },
        text = {
            Column {
                Text(
                    "Track any GitHub, GitLab, or Codeberg repo that publishes APK releases.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = {
                        urlInput = it
                        errorText = null
                    },
                    singleLine = true,
                    enabled = !busy,
                    placeholder = { Text("https://github.com/owner/repo", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.fillMaxWidth(),
                )
                errorText?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && urlInput.isNotBlank(),
                shapes = ButtonDefaults.shapes(),
                onClick = {
                    val trimmed = urlInput.trim()
                    val ref = SourceResolver.parseRepo(trimmed)
                    if (ref == null) {
                        errorText = "Enter a valid GitHub, GitLab, or Codeberg repo URL."
                        return@Button
                    }
                    val existing = existingApps.firstOrNull {
                        it.sourceCode.equals(ref.webUrl, ignoreCase = true)
                    }
                    if (existing != null) {
                        onAdded(existing)
                        return@Button
                    }
                    busy = true
                    errorText = null
                    scope.launch {
                        val (res, fastlane) = coroutineScope {
                            val resDeferred = async { SourceResolver.resolve(ref.webUrl, githubToken) }
                            val fastlaneDeferred = async { SourceResolver.fetchFastlane(ref) }
                            resDeferred.await() to fastlaneDeferred.await()
                        }
                        busy = false
                        if (res.latest == null) {
                            errorText = res.error ?: "No APK releases found in this repository."
                        } else {
                            onAdded(
                                App(
                                    packageName = "custom:${ref.host.name.lowercase()}:${ref.fullName}",
                                    name = fastlane?.title?.takeIf { it.isNotBlank() } ?: ref.repo,
                                    summary = fastlane?.summary?.takeIf { it.isNotBlank() } ?: "${ref.host.label} · ${ref.fullName}",
                                    description = fastlane?.description?.takeIf { it.isNotBlank() } ?: "",
                                    iconUrl = fastlane?.iconUrl,
                                    featureGraphicUrl = fastlane?.featureGraphicUrl,
                                    license = "",
                                    categories = listOf("Tools"),
                                    sourceCode = ref.webUrl,
                                    website = ref.webUrl,
                                    issueTracker = null,
                                    authorName = ref.owner,
                                    added = System.currentTimeMillis(),
                                    lastUpdated = res.latest?.added ?: System.currentTimeMillis(),
                                    screenshots = emptyList(),
                                ),
                            )
                        }
                    }
                },
            ) {
                Text(if (busy) "Checking…" else "Add")
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text("Cancel") }
        },
    )
}

private fun formatDate(ms: Long) = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(ms))

private fun formatSize(bytes: Long) =
    if (bytes >= 1_000_000) String.format(Locale.US, "%.1f MB", bytes / 1_000_000.0)
    else String.format(Locale.US, "%.0f KB", bytes / 1_000.0)

private fun formatCount(count: Long) = when {
    count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0).replace(".0M", "M")
    count >= 1_000 -> String.format(Locale.US, "%.1fk", count / 1_000.0).replace(".0k", "k")
    else -> count.toString()
}

internal fun formatReleaseNotes(raw: String): AnnotatedString {
    val lines = raw.trim().replace("\r\n", "\n").lines()
    val mdLink = Regex("\\[([^\\]]+)]\\([^)]+\\)")
    val inlineToken = Regex("(\\*\\*[^*]+\\*\\*|`[^`]+`)")
    return buildAnnotatedString {
        lines.forEachIndexed { idx, line ->
            val trimmed = line.trim()
            val heading = trimmed.startsWith("#")
            val bodyLine = when {
                heading -> trimmed.trimStart('#').trim()
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> "• " + trimmed.drop(2).trim()
                else -> trimmed
            }.replace(mdLink, "$1")
            if (heading) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(bodyLine)
                }
            } else {
                var cursor = 0
                inlineToken.findAll(bodyLine).forEach { m ->
                    if (m.range.first > cursor) {
                        append(bodyLine.substring(cursor, m.range.first))
                    }
                    val token = m.value
                    when {
                        token.startsWith("**") && token.endsWith("**") ->
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(token.substring(2, token.length - 2))
                            }
                        token.startsWith("`") && token.endsWith("`") ->
                            withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) {
                                append(token.substring(1, token.length - 1))
                            }
                        else -> append(token)
                    }
                    cursor = m.range.last + 1
                }
                if (cursor < bodyLine.length) {
                    append(bodyLine.substring(cursor))
                }
            }
            if (idx < lines.lastIndex) append('\n')
        }
    }
}

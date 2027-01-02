@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.sidhant.hume.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sidhant.hume.data.AntiFeature
import com.sidhant.hume.data.ApkInspector
import com.sidhant.hume.data.ApkInstaller
import com.sidhant.hume.data.ApkReport
import com.sidhant.hume.data.App
import com.sidhant.hume.data.AppRatingSummary
import com.sidhant.hume.data.AppVersion
import com.sidhant.hume.data.ImageCache
import com.sidhant.hume.data.PackageTask
import com.sidhant.hume.data.SourceResolver
import com.sidhant.hume.ui.components.LocalAppHazeState
import com.sidhant.hume.ui.components.humeGlass
import com.sidhant.hume.ui.components.optionalHazeSource
import com.sidhant.hume.ui.components.thumbnailBorder
import com.sidhant.hume.ui.components.topBarContentPadding
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Composable
private fun ScreenshotImage(url: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    RemoteImage(
        url = url,
        modifier = Modifier
            .height(224.dp)
            .clip(shape)
            .thumbnailBorder(shape)
            .clickable(onClick = onClick),
        maxPx = 512,
        contentScale = ContentScale.FillHeight,
        preferRgb565 = true,
        placeholderWidth = 124.dp,
    )
}

@Composable
internal fun ScreenshotViewer(urls: List<String>, start: Int, onClose: () -> Unit) {
    val pager = rememberPagerState(initialPage = start.coerceIn(0, urls.lastIndex)) { urls.size }
    LaunchedEffect(pager.currentPage, urls) {
        listOf(pager.currentPage - 1, pager.currentPage + 1)
            .filter { it in urls.indices }
            .forEach { idx ->
                launch { runCatching { ImageCache.load(urls[idx], 1080, preferRgb565 = true) } }
            }
    }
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
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(14.dp)
                    .size(44.dp)
                    .border(0.5.dp, Color.White.copy(alpha = 0.25f), CircleShape),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                }
            }
            if (urls.size > 1) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(14.dp)
                        .border(0.5.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                ) {
                    Text(
                        "${pager.currentPage + 1} / ${urls.size}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoomableScreenshot(url: String) {
    val initial = remember(url) { ImageCache.peek(url, 1080, preferRgb565 = true)?.asImageBitmap() }
    val bitmap by produceState<ImageBitmap?>(initial, url) {
        if (value == null) {
            value = runCatching { ImageCache.load(url, 1080, preferRgb565 = true) }.getOrNull()?.asImageBitmap()
        }
    }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var scale by remember(url) { mutableStateOf(1f) }
    var offset by remember(url) { mutableStateOf(Offset.Zero) }
    fun clampOffset(raw: Offset, targetScale: Float): Offset {
        if (targetScale <= 1f) return Offset.Zero
        val maxX = (boxSize.width * (targetScale - 1f)) / 2f
        val maxY = (boxSize.height * (targetScale - 1f)) / 2f
        return Offset(raw.x.coerceIn(-maxX, maxX), raw.y.coerceIn(-maxY, maxY))
    }
    val transformState = rememberTransformableState { _, zoomChange, panChange, _ ->
        val nextScale = (scale * zoomChange).coerceIn(1f, 5f)
        scale = nextScale
        offset = clampOffset(Offset(offset.x + panChange.x, offset.y + panChange.y), nextScale)
    }
    val bmp = bitmap
    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { boxSize = it }
            .pointerInput(url) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.2f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                            offset = Offset.Zero
                        }
                    },
                )
            }
            .transformable(state = transformState, canPan = { scale > 1f }),
        contentAlignment = Alignment.Center,
    ) {
        if (bmp == null) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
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
internal fun AppScreen(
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
    releaseTitleRegex: String = "",
    pinnedVersion: String? = null,
    pinnedCert: String = "",
    onAppIncludePrereleases: (Boolean) -> Unit = {},
    onApkFilterRegex: (String?) -> Unit = {},
    onReleaseTitleRegex: (String?) -> Unit = {},
    onPinnedVersion: (String?) -> Unit = {},
    onPinnedCert: (String?) -> Unit = {},
    task: PackageTask?,
    ratingSummary: AppRatingSummary? = null,
    related: List<App>,
    onBack: () -> Unit,
    onOpenRelated: (App) -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenAuthor: (String) -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val hazeState = remember { HazeState() }
    val allowPre = globalIncludePrereleases || appIncludePrereleases
    var resolved by remember(app.packageName, app.sourceCode, siblingPackages, allowPre, apkFilterRegex, releaseTitleRegex) {
        mutableStateOf(
            SourceResolver.cached(
                sourceCode = app.sourceCode,
                packageName = app.packageName,
                siblingPackages = siblingPackages,
                includePrereleases = allowPre,
                apkFilterRegex = apkFilterRegex,
                releaseTitleRegex = releaseTitleRegex,
            ),
        )
    }
    var resolving by remember(app.packageName, app.sourceCode, siblingPackages, allowPre, apkFilterRegex, releaseTitleRegex) {
        mutableStateOf(resolved == null)
    }
    LaunchedEffect(app.packageName, app.sourceCode, githubToken, siblingPackages, allowPre, apkFilterRegex, releaseTitleRegex) {
        if (resolved == null) {
            resolving = true
            resolved = SourceResolver.resolve(
                sourceCode = app.sourceCode,
                githubToken = githubToken,
                packageName = app.packageName,
                siblingPackages = siblingPackages,
                includePrereleases = allowPre,
                apkFilterRegex = apkFilterRegex,
                releaseTitleRegex = releaseTitleRegex,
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

    CompositionLocalProvider(LocalAppHazeState provides hazeState) {
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .optionalHazeSource(hazeState)
                    .background(cs.background),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .widthIn(max = 960.dp)
                        .verticalScroll(scrollState)
                        .padding(bottom = 110.dp),
                ) {
                    if (app.featureGraphicUrl != null) {
                        FeatureHeader(app)
                    } else {
                        val (auraBg, _) = iconTonalPair(
                            app.effectiveIconUrl(),
                            cs.surfaceVariant,
                            cs.onBackground,
                        )
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(auraBg.copy(alpha = 0.45f), cs.background),
                                    ),
                                )
                                .padding(top = topBarContentPadding() + 8.dp, bottom = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val iconShape = RoundedCornerShape(22.dp)
                            RemoteImage(
                                app.effectiveIconUrl(),
                                Modifier.size(96.dp).clip(iconShape).thumbnailBorder(iconShape),
                                maxPx = 256,
                                fallbackLabel = app.name,
                            )
                        }
                    }

                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            app.name,
                            style = MaterialTheme.typography.headlineLarge,
                            color = cs.onBackground,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        app.authorName?.let { author ->
                            Spacer(Modifier.height(4.dp))
                            Text(
                                author,
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenAuthor(author) }
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        val statusText = when {
                            updating -> "Update available · ${compatible.versionName}"
                            installedCode != null -> installedVersionName?.takeIf { it.isNotEmpty() }?.let { "Installed · v$it" } ?: "Installed"
                            else -> null
                        }
                        statusText?.let {
                            Spacer(Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .background(if (updating) cs.primary else cs.surfaceVariant, CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (updating) cs.onPrimary else cs.onBackground,
                                )
                            }
                        }
                        val releasedAgo = latest?.added?.takeIf { it > 0 }?.let(::formatRelativeDate)
                        if (!resolving && releasedAgo != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Released $releasedAgo",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                        if (app.license.isNotEmpty() || app.aiAssisted) {
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (app.license.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .widthIn(max = 220.dp)
                                            .background(cs.surfaceVariant, CircleShape)
                                            .padding(horizontal = 12.dp, vertical = 5.dp),
                                    ) {
                                        Text(
                                            app.license,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (app.aiAssisted) {
                                    Box(
                                        modifier = Modifier
                                            .background(cs.surfaceVariant, CircleShape)
                                            .padding(horizontal = 12.dp, vertical = 5.dp),
                                    ) {
                                        Text(
                                            "AI-assisted",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = cs.onBackground,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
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
                            val cellMod = Modifier.widthIn(min = 88.dp).padding(horizontal = 8.dp)
                            val versionList = resolved?.versions.orEmpty()
                            if (versionList.isNotEmpty()) {
                                Column(
                                    cellMod
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showVersionSheet = true
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    if (resolving) {
                                        ShimmerBlock(Modifier.width(52.dp).height(18.dp))
                                    } else {
                                        Text(verValue, style = MaterialTheme.typography.titleMedium, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(
                                        if (pinnedVersion != null) "Pinned" else "Version ▾",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (pinnedVersion != null) cs.onBackground else cs.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            } else {
                                StatCell(value = verValue, label = "Version", loading = resolving, modifier = cellMod)
                            }
                            VerticalDivider(Modifier.padding(vertical = 6.dp), thickness = 0.5.dp, color = cs.outline)
                            StatCell(value = sizeValue, label = "Size", loading = resolving, modifier = cellMod)
                            if (showDownloads) {
                                VerticalDivider(Modifier.padding(vertical = 6.dp), thickness = 0.5.dp, color = cs.outline)
                                StatCell(value = if (resolving) "…" else formatCount(totalDownloads), label = "Downloads", loading = resolving, modifier = cellMod)
                            }
                            VerticalDivider(Modifier.padding(vertical = 6.dp), thickness = 0.5.dp, color = cs.outline)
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
                                    tint = cs.onBackground,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            VerticalDivider(Modifier.padding(vertical = 6.dp), thickness = 0.5.dp, color = cs.outline)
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
                                    tint = cs.onBackground,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            VerticalDivider(Modifier.padding(vertical = 6.dp), thickness = 0.5.dp, color = cs.outline)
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
                                    tint = cs.onBackground,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            if (inspectFile != null || compatible != null) {
                                VerticalDivider(Modifier.padding(vertical = 6.dp), thickness = 0.5.dp, color = cs.outline)
                                StatActionCell(
                                    label = if (inspecting) "Inspecting" else "Inspect",
                                    onClick = startInspect,
                                    modifier = cellMod,
                                ) {
                                    if (inspecting) {
                                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = cs.primary)
                                    } else {
                                        Icon(Icons.Default.Search, contentDescription = "Inspect APK", tint = cs.onBackground, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }

                    if (app.summary.isNotEmpty()) {
                        Text(
                            app.summary,
                            style = MaterialTheme.typography.bodyLarge,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp).padding(top = 14.dp),
                        )
                    }

                    if (app.categories.isNotEmpty()) {
                        FlowRow(
                            Modifier.padding(horizontal = 16.dp).padding(top = 14.dp),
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
                        Spacer(Modifier.height(18.dp))
                        AntiFeatureCard(antiFeatures, Modifier.padding(horizontal = 16.dp))
                    }

                    if (app.screenshots.isNotEmpty()) {
                        SectionHeader("Screenshots")
                        val ssListState = rememberLazyListState()
                        LazyRow(
                            state = ssListState,
                            flingBehavior = rememberSnapFlingBehavior(ssListState),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            itemsIndexed(app.screenshots, key = { _, url -> url }) { index, url ->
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
                            color = cs.onBackground,
                            maxLines = if (expanded) Int.MAX_VALUE else 6,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { if (!expanded) hasOverflow = it.hasVisualOverflow },
                            modifier = Modifier.padding(horizontal = 16.dp).animateContentSize(),
                        )
                        if (hasOverflow || expanded) {
                            TextButton(
                                onClick = { expanded = !expanded },
                                modifier = Modifier.padding(horizontal = 6.dp),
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
                    InfoCard {
                        infoRows.forEachIndexed { i, (label, value) ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                Spacer(Modifier.height(2.dp))
                                Text(value, style = MaterialTheme.typography.bodyLarge, color = cs.onBackground)
                            }
                            if (i < infoRows.lastIndex) {
                                HorizontalDivider(thickness = 0.5.dp, color = cs.outline)
                            }
                        }
                    }

                    if ((inspecting && inspectFile == null) || inspectError != null) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = if (inspectError != null) cs.errorContainer else cs.surfaceVariant,
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    inspectError ?: inspectProgress?.let { "Downloading APK to inspect… ${(it * 100).toInt()}%" } ?: "Downloading APK to inspect…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (inspectError != null) cs.onErrorContainer else cs.onSurfaceVariant,
                                )
                                if (inspecting && inspectFile == null) {
                                    val p = inspectProgress
                                    if (p == null) {
                                        LinearProgressIndicator(Modifier.fillMaxWidth().clip(CircleShape), color = cs.primary, trackColor = cs.outline)
                                    } else {
                                        LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth().clip(CircleShape), color = cs.primary, trackColor = cs.outline, drawStopIndicator = {})
                                    }
                                }
                            }
                        }
                    }

                    latest?.permissions?.takeIf { it.isNotEmpty() }?.let { perms ->
                        var expanded by rememberSaveable { mutableStateOf(false) }
                        Spacer(Modifier.height(18.dp))
                        InfoCard {
                            ExpandToggle(
                                expanded = expanded,
                                label = if (expanded) "Hide permissions" else "Permissions (${perms.size})",
                                onToggle = { expanded = !expanded },
                            )
                            AnimatedVisibility(
                                visible = expanded,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut(),
                            ) {
                                FlowRow(
                                    Modifier.padding(bottom = 14.dp),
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
                                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(18.dp), tint = cs.onBackground)
                                Text(text = "${ratingSummary.avg} (${ratingSummary.count})", style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                            }
                            ratingSummary.reviews.take(5).forEach { r ->
                                HorizontalDivider(thickness = 0.5.dp, color = cs.outline)
                                Column(Modifier.padding(vertical = 10.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(r.author, style = MaterialTheme.typography.labelLarge, color = cs.onBackground)
                                        Text("★ ${r.rating}/5", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                                    }
                                    if (r.text.isNotEmpty()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(r.text, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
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
                                val reportUrl = "https://github.com/sidhant947/Hume/issues/new?template=report-ai.yml&package=" +
                                    Uri.encode(app.packageName) +
                                    "&title=" +
                                    Uri.encode("[AI Report]: ${app.name}")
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
                                HorizontalDivider(thickness = 0.5.dp, color = cs.outline)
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
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            itemsIndexed(related, key = { _, it -> it.packageName }) { _, rel ->
                                RelatedCard(
                                    app = rel,
                                    isInstalled = rel.packageName in installedPackages,
                                ) { onOpenRelated(rel) }
                            }
                        }
                    }
                }
            }

            HumeTopBar(
                hazeState = hazeState,
                transparent = !scrolled,
                onBack = onBack,
                title = {
                    AnimatedVisibility(scrolled, enter = fadeIn(), exit = fadeOut()) {
                        Text(app.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                actions = {
                    if (isCustom) {
                        IconButton(onClick = onRemoveCustom) {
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
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share")
                    }
                },
            )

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
                hazeState = hazeState,
                modifier = Modifier.align(Alignment.BottomCenter),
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

            conflictUninstallMessage?.let { reason ->
                AlertDialog(
                    onDismissRequest = { conflictUninstallMessage = null },
                    containerColor = cs.surfaceVariant,
                    title = { Text("Uninstall ${app.name}?") },
                    text = { Text("$reason\n\nBack up anything you need inside ${app.name} before uninstalling.") },
                    confirmButton = {
                        Button(
                            onClick = {
                                conflictUninstallMessage = null
                                ApkInstaller.clearError(app.packageName)
                                ApkInstaller.uninstall(context, app.packageName)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = Color.White),
                            shape = CircleShape,
                        ) {
                            Text("Uninstall")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { conflictUninstallMessage = null }) { Text("Cancel") }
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
                    releaseTitleRegex = releaseTitleRegex,
                    currentAssets = currentAssets,
                    activePinnedVersion = pinnedVersion,
                    pinCandidate = installedVersionName?.takeIf { it.isNotBlank() } ?: compatible?.versionName,
                    pinnedCert = pinnedCert,
                    detectedCert = detectedCert,
                    onDismiss = { showOptionsSheet = false },
                    onAppIncludePrereleases = onAppIncludePrereleases,
                    onApkFilterRegex = onApkFilterRegex,
                    onReleaseTitleRegex = onReleaseTitleRegex,
                    onPinnedVersion = onPinnedVersion,
                    onPinnedCert = onPinnedCert,
                )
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
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    onAction: () -> Unit,
    onCancel: () -> Unit,
    onDeleteCached: () -> Unit,
    onUninstall: () -> Unit,
    onUninstallConflict: () -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val launchIntent = remember(app.packageName, installedCode) {
        if (installedCode != null) ApkInstaller.launchIntent(context, app.packageName) else null
    }
    val shape = RoundedCornerShape(30.dp)
    val conflictBanner = when {
        task is PackageTask.Failed -> task.message to task.isConflict
        signatureMismatchMessage != null && updating -> signatureMismatchMessage to true
        else -> null
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth()
                .humeGlass(shape = shape, hazeState = hazeState)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            if (conflictBanner != null) {
                Text(
                    conflictBanner.first,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.error,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp).padding(bottom = 6.dp),
                )
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val btnH = 46.dp
                when {
                    resolving && installedCode == null -> {
                        Button(onClick = {}, enabled = false, shape = CircleShape, modifier = Modifier.weight(1f).heightIn(min = btnH)) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Finding release…")
                        }
                    }
                    compatible == null && installedCode == null -> {
                        Box(
                            modifier = Modifier.weight(1f).heightIn(min = btnH).background(cs.surfaceVariant, CircleShape).padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(resolveError ?: "No APK release found", style = MaterialTheme.typography.titleSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    task is PackageTask.Queued -> {
                        Box(Modifier.weight(1f).heightIn(min = btnH).background(cs.surfaceVariant, CircleShape), contentAlignment = Alignment.Center) {
                            Text("Queued…", style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                        }
                        IconButton(onClick = onCancel, modifier = Modifier.size(btnH).clip(CircleShape).background(cs.surfaceVariant)) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel", tint = cs.onBackground)
                        }
                    }
                    task is PackageTask.Downloading -> {
                        val p by animateFloatAsState(targetValue = task.progress ?: 0f, label = "dl")
                        Row(
                            Modifier.weight(1f).heightIn(min = btnH).background(cs.surfaceVariant, CircleShape).padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (task.progress == null) {
                                LinearProgressIndicator(Modifier.weight(1f).clip(CircleShape), color = cs.primary, trackColor = cs.outline)
                            } else {
                                LinearProgressIndicator(progress = { p }, modifier = Modifier.weight(1f).clip(CircleShape), color = cs.primary, trackColor = cs.outline, drawStopIndicator = {})
                                Spacer(Modifier.width(12.dp))
                                Text("${(p * 100).toInt()}%", style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"), color = cs.onBackground)
                            }
                        }
                        IconButton(onClick = onCancel, modifier = Modifier.size(btnH).clip(CircleShape).background(cs.surfaceVariant)) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel download", tint = cs.onBackground)
                        }
                    }
                    task is PackageTask.Installing -> {
                        Button(onClick = {}, enabled = false, shape = CircleShape, modifier = Modifier.weight(1f).heightIn(min = btnH)) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Installing…")
                        }
                    }
                    conflictBanner?.second == true -> {
                        Button(
                            onClick = onUninstallConflict,
                            colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = Color.White),
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).heightIn(min = btnH),
                        ) {
                            Text("Uninstall")
                        }
                        if (cachedFile != null) {
                            IconButton(onClick = onDeleteCached, modifier = Modifier.size(btnH).clip(CircleShape).background(cs.surfaceVariant)) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete downloaded APK", tint = cs.onBackground)
                            }
                        }
                    }
                    cachedFile != null && (installedCode == null || updating) -> {
                        Button(onClick = onAction, shape = CircleShape, modifier = Modifier.weight(1f).heightIn(min = btnH)) {
                            Text("Install")
                        }
                        IconButton(onClick = onDeleteCached, modifier = Modifier.size(btnH).clip(CircleShape).background(cs.surfaceVariant)) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete downloaded APK", tint = cs.onBackground)
                        }
                    }
                    installedCode != null && !updating -> {
                        IconButton(onClick = onUninstall, modifier = Modifier.size(btnH).clip(CircleShape).background(cs.surfaceVariant)) {
                            Icon(Icons.Default.Delete, contentDescription = "Uninstall", tint = cs.onBackground)
                        }
                        Button(onClick = onAction, shape = CircleShape, modifier = Modifier.weight(1f).heightIn(min = btnH)) {
                            Text(if (launchIntent != null) "Open" else "App info")
                        }
                    }
                    updating -> {
                        IconButton(onClick = onUninstall, modifier = Modifier.size(btnH).clip(CircleShape).background(cs.surfaceVariant)) {
                            Icon(Icons.Default.Delete, contentDescription = "Uninstall", tint = cs.onBackground)
                        }
                        Button(onClick = onAction, shape = CircleShape, modifier = Modifier.weight(1f).heightIn(min = btnH)) {
                            val sizeLabel = compatible?.size?.takeIf { it > 0 }?.let(::formatSize)
                            Text(listOfNotNull("Update", sizeLabel).joinToString(" · "), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    else -> {
                        Button(onClick = onAction, shape = CircleShape, modifier = Modifier.weight(1f).heightIn(min = btnH)) {
                            val sizeLabel = compatible?.size?.takeIf { it > 0 }?.let(::formatSize)
                            val label = if (task is PackageTask.Failed) "Retry" else "Download"
                            Text(listOfNotNull(label, sizeLabel).joinToString(" · "), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCell(value: String, label: String, modifier: Modifier = Modifier, loading: Boolean = false) {
    Column(modifier.padding(horizontal = 6.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (loading) {
            ShimmerBlock(Modifier.width(48.dp).height(18.dp))
        } else {
            Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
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
        modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(Modifier.height(22.dp), contentAlignment = Alignment.Center) { icon() }
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun FeatureHeader(app: App) {
    val cs = MaterialTheme.colorScheme
    val bannerHeight = 236.dp
    Box(Modifier.fillMaxWidth().height(bannerHeight + 48.dp)) {
        RemoteImage(app.featureGraphicUrl, Modifier.fillMaxWidth().height(bannerHeight), maxPx = 1080, preferRgb565 = true)
        Box(
            Modifier.fillMaxWidth().height(bannerHeight).background(
                Brush.verticalGradient(
                    0f to cs.background.copy(alpha = 0.35f),
                    0.35f to Color.Transparent,
                    0.7f to Color.Transparent,
                    1f to cs.background,
                ),
            ),
        )
        val iconShape = RoundedCornerShape(22.dp)
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = cs.background,
            modifier = Modifier.align(Alignment.BottomCenter).size(102.dp),
        ) {
            Box(Modifier.padding(4.dp)) {
                RemoteImage(
                    app.effectiveIconUrl(),
                    Modifier.fillMaxSize().clip(iconShape).thumbnailBorder(iconShape),
                    maxPx = 256,
                    fallbackLabel = app.name,
                )
            }
        }
    }
}

@Composable
internal fun SectionHeader(text: String) {
    Text(
        text.uppercase(Locale.ROOT),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 8.dp),
    )
}

@Composable
internal fun InfoCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
        Column(Modifier.padding(horizontal = 16.dp), content = content)
    }
}

@Composable
private fun AntiFeatureCard(antiFeatures: List<AntiFeature>, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(14.dp), color = cs.errorContainer, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            antiFeatures.forEach { anti ->
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = cs.onErrorContainer, modifier = Modifier.size(18.dp).padding(top = 1.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(antiFeatureTitle(anti.key), style = MaterialTheme.typography.labelLarge, color = cs.onErrorContainer)
                        Text(antiFeatureText(anti), style = MaterialTheme.typography.bodySmall, color = cs.onErrorContainer)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandToggle(expanded: Boolean, label: String, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
        val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "expand")
        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.rotate(rotation), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun PermissionChip(text: String) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
    }
}

@Composable
internal fun LinkRow(label: String, url: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
            Text(
                url.removePrefix("https://").removePrefix("http://").removePrefix("mailto:"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

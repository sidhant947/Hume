@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.sidhant.hume.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sidhant.hume.data.ApkInstaller
import com.sidhant.hume.data.App
import com.sidhant.hume.data.AppVersion
import com.sidhant.hume.data.PackageTask
import com.sidhant.hume.ui.ExpressiveSectionTitle
import com.sidhant.hume.ui.expressivePress
import com.sidhant.hume.ui.reveal
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.File


@Composable
internal fun AppsTab(
    updates: List<Pair<App, AppVersion>>,
    installedApps: List<App>,
    customRepos: List<App>,
    hiddenApps: List<App>,
    savedApps: List<App>,
    installed: Map<String, Int>,
    installedNames: Map<String, String>,
    ignoredCount: Int,
    cachedApkNames: Set<String>,
    isRefreshing: Boolean,
    isInstallingSaved: Boolean,
    listState: LazyListState,
    horizontalMargin: Dp = 16.dp,
    onOpen: (App) -> Unit,
    onUnhide: (String) -> Unit,
    onSkipUpdate: (String, String) -> Unit,
    onClearIgnored: () -> Unit,
    onRefreshIndex: () -> Unit,
    onInstallAllSaved: (List<App>) -> Unit,
    cacheDir: File,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val updatePkgs = remember(updates) { updates.mapTo(HashSet()) { it.first.packageName } }
    val installableSaved = remember(savedApps, installed) {
        savedApps.filter { it.packageName !in installed }
    }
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
                    state = listState,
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
                        val task = remember(app.packageName) {
                            ApkInstaller.tasks.map { it[app.packageName] }.distinctUntilChanged()
                        }.collectAsState(initial = ApkInstaller.tasks.value[app.packageName]).value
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
                                RemoteImage(
                                    app.effectiveIconUrl(),
                                    Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)),
                                    maxPx = 160,
                                    fallbackLabel = app.name,
                                )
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
                                var notesExpanded by rememberSaveable(app.packageName, version.versionName) {
                                    mutableStateOf(false)
                                }
                                Column {
                                    Text(
                                        listOfNotNull(
                                            version.versionName.takeIf { it.isNotEmpty() },
                                            version.size.takeIf { it > 0 }?.let(::formatSize),
                                        ).joinToString(" · "),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (version.whatsNew.isNotBlank()) {
                                        if (notesExpanded) {
                                            Text(
                                                formatReleaseNotes(version.whatsNew),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier
                                                    .clickable { notesExpanded = false }
                                                    .padding(top = 4.dp),
                                            )
                                        } else {
                                            Text(
                                                version.whatsNew.trim().replace('\n', ' '),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .clickable { notesExpanded = true }
                                                    .padding(top = 2.dp),
                                            )
                                        }
                                    }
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
                                RemoteImage(
                                    app.effectiveIconUrl(),
                                    Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)),
                                    maxPx = 160,
                                    fallbackLabel = app.name,
                                )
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
                            observeTask = false,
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
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ExpressiveSectionTitle(
                                "Saved",
                                subtitle = "${savedApps.size} bookmarked",
                                horizontalPadding = 4.dp,
                                modifier = Modifier.weight(1f),
                            )
                            if (installableSaved.isNotEmpty()) {
                                FilledTonalButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (!ApkInstaller.canUsePrivilegedInstaller() && !ApkInstaller.canInstall(context)) {
                                            ApkInstaller.openInstallSettings(context)
                                        } else {
                                            onInstallAllSaved(installableSaved)
                                        }
                                    },
                                    enabled = !isInstallingSaved,
                                    shapes = ButtonDefaults.shapes(),
                                    contentPadding = ButtonDefaults.SmallContentPadding,
                                ) {
                                    Text(
                                        if (isInstallingSaved) "Preparing…" else "Install all",
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                    itemsIndexed(savedApps, key = { _, it -> "saved:${it.packageName}" }, contentType = { _, _ -> "app_row" }) { index, app ->
                        AppRow(
                            app = app,
                            index = index,
                            count = savedApps.size,
                            installedCode = installed[app.packageName],
                            hasUpdate = app.packageName in updatePkgs,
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

@file:OptIn(ExperimentalMaterial3Api::class)

package com.sidhant.hume.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sidhant.hume.data.ApkInstaller
import com.sidhant.hume.data.App
import com.sidhant.hume.data.AppVersion
import com.sidhant.hume.data.PackageTask
import com.sidhant.hume.ui.components.thumbnailBorder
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
    contentPadding: PaddingValues = PaddingValues(0.dp),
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
    val cs = MaterialTheme.colorScheme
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

    val startPad = contentPadding.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr)
    val pullState = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        state = pullState,
        onRefresh = onRefreshIndex,
        modifier = Modifier.fillMaxSize().padding(start = startPad),
    ) {
        if (updates.isEmpty() && installedApps.isEmpty() && customRepos.isEmpty() && hiddenApps.isEmpty() && savedApps.isEmpty()) {
            val badgeScale = remember { Animatable(0.6f) }
            LaunchedEffect(Unit) {
                badgeScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
            }
            Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = cs.surfaceVariant,
                        modifier = Modifier
                            .size(76.dp)
                            .graphicsLayer {
                                scaleX = badgeScale.value
                                scaleY = badgeScale.value
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(34.dp))
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("All installed apps are up to date", style = MaterialTheme.typography.titleMedium, color = cs.onSurfaceVariant)
                }
            }
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    Modifier.fillMaxSize().widthIn(max = 960.dp),
                    state = listState,
                    contentPadding = PaddingValues(
                        start = horizontalMargin,
                        end = horizontalMargin,
                        top = contentPadding.calculateTopPadding(),
                        bottom = contentPadding.calculateBottomPadding() + 16.dp,
                    ),
                ) {
                    item(key = "apps_title", contentType = "title") {
                        Text(
                            "Apps",
                            style = MaterialTheme.typography.displayLarge,
                            color = cs.onBackground,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                    }
                    if (updates.isEmpty()) {
                        item(key = "up_to_date_banner", contentType = "banner") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = cs.surfaceVariant,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            ) {
                                Row(
                                    Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = cs.onBackground)
                                    Text("All installed apps are up to date", style = MaterialTheme.typography.titleSmall, color = cs.onBackground)
                                }
                            }
                        }
                    } else {
                        if (installedApps.isNotEmpty()) {
                            item(key = "updates_header", contentType = "header") {
                                ExpressiveSectionTitle("Available updates", subtitle = "${updates.size} ready", horizontalPadding = 0.dp)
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
                            var notesExpanded by rememberSaveable(app.packageName, version.versionName) {
                                mutableStateOf(false)
                            }
                            val interactionSource = remember { MutableInteractionSource() }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .reveal(index)
                                    .expressivePress(interactionSource)
                                    .clickable(interactionSource = interactionSource, indication = null) { onOpen(app) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RemoteImage(
                                        app.effectiveIconUrl(),
                                        Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .thumbnailBorder(RoundedCornerShape(12.dp)),
                                        maxPx = 160,
                                        fallbackLabel = app.name,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(app.name, style = MaterialTheme.typography.titleMedium, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            listOfNotNull(
                                                version.versionName.takeIf { it.isNotEmpty() },
                                                version.size.takeIf { it > 0 }?.let(::formatSize),
                                            ).joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (version.whatsNew.isNotBlank()) {
                                            if (notesExpanded) {
                                                Text(
                                                    formatReleaseNotes(version.whatsNew),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = cs.onSurfaceVariant,
                                                    modifier = Modifier.clickable { notesExpanded = false }.padding(top = 4.dp),
                                                )
                                            } else {
                                                Text(
                                                    version.whatsNew.trim().replace('\n', ' '),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = cs.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.clickable { notesExpanded = true }.padding(top = 2.dp),
                                                )
                                            }
                                        }
                                        if (task is PackageTask.Downloading) {
                                            Spacer(Modifier.height(6.dp))
                                            val p = task.progress
                                            if (p == null) {
                                                LinearProgressIndicator(Modifier.fillMaxWidth().clip(CircleShape), color = cs.primary, trackColor = cs.outline)
                                            } else {
                                                LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth().clip(CircleShape), color = cs.primary, trackColor = cs.outline, drawStopIndicator = {})
                                            }
                                        }
                                        if (task is PackageTask.Failed) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(task.message, style = MaterialTheme.typography.bodySmall, color = cs.error)
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    when (task) {
                                        is PackageTask.Queued -> {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("Queued", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                                                IconButton(onClick = { ApkInstaller.cancel(app.packageName) }) {
                                                    Icon(Icons.Default.Close, contentDescription = "Cancel", tint = cs.onSurfaceVariant)
                                                }
                                            }
                                        }
                                        is PackageTask.Downloading -> {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    task.progress?.let { "${(it * 100).toInt()}%" } ?: "…",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                    color = cs.onBackground,
                                                )
                                                IconButton(onClick = { ApkInstaller.cancel(app.packageName) }) {
                                                    Icon(Icons.Default.Close, contentDescription = "Cancel", tint = cs.onSurfaceVariant)
                                                }
                                            }
                                        }
                                        is PackageTask.Installing -> {
                                            Text("Installing…", style = MaterialTheme.typography.labelMedium, color = cs.onBackground)
                                        }
                                        else -> {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                val isFailed = task is PackageTask.Failed
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(if (isFailed) cs.errorContainer else cs.primary)
                                                        .clickable {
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
                                                        }
                                                        .padding(horizontal = 14.dp, vertical = 7.dp),
                                                ) {
                                                    Text(
                                                        when {
                                                            task is PackageTask.Failed && task.isConflict -> "Uninstall"
                                                            task is PackageTask.Failed -> "Retry"
                                                            cached != null -> "Install"
                                                            else -> "Update"
                                                        },
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.W700),
                                                        color = if (isFailed) cs.onErrorContainer else cs.onPrimary,
                                                    )
                                                }
                                                if (version.versionName.isNotEmpty() && task == null) {
                                                    IconButton(
                                                        onClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onSkipUpdate(app.packageName, version.versionName)
                                                        },
                                                    ) {
                                                        Icon(Icons.Default.Close, contentDescription = "Skip this version", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                if (index < updates.lastIndex) {
                                    HorizontalDivider(Modifier.padding(start = 64.dp), thickness = 0.5.dp, color = cs.outline)
                                }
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
                            ExpressiveSectionTitle("Installed", subtitle = "${installedApps.size} apps tracked", horizontalPadding = 0.dp)
                        }
                        itemsIndexed(installedApps, key = { _, it -> "inst:${it.packageName}" }, contentType = { _, _ -> "installed_row" }) { index, app ->
                            val interactionSource = remember { MutableInteractionSource() }
                            val verName = installedNames[app.packageName].orEmpty()
                            val launchIntent = remember(app.packageName) {
                                ApkInstaller.launchIntent(context, app.packageName)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .expressivePress(interactionSource)
                                    .clickable(interactionSource = interactionSource, indication = null) { onOpen(app) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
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
                                        Text(app.name, style = MaterialTheme.typography.titleMedium, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            if (verName.isNotEmpty()) "v$verName" else app.packageName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (launchIntent != null) {
                                        Spacer(Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(cs.surfaceVariant)
                                                .clickable { context.startActivity(launchIntent) }
                                                .padding(horizontal = 14.dp, vertical = 6.dp),
                                        ) {
                                            Text("Open", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.W700), color = cs.onBackground)
                                        }
                                    }
                                }
                                if (index < installedApps.lastIndex) {
                                    HorizontalDivider(Modifier.padding(start = 60.dp), thickness = 0.5.dp, color = cs.outline)
                                }
                            }
                        }
                    }
                    if (customRepos.isNotEmpty()) {
                        item(key = "custom_repos_header", contentType = "header") {
                            ExpressiveSectionTitle("Custom repos", subtitle = "${customRepos.size} added", horizontalPadding = 0.dp)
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
                            ExpressiveSectionTitle("Hidden apps", subtitle = "${hiddenApps.size} hidden • Tap to unhide", horizontalPadding = 0.dp)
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
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                ExpressiveSectionTitle(
                                    "Saved",
                                    subtitle = "${savedApps.size} bookmarked",
                                    horizontalPadding = 0.dp,
                                    modifier = Modifier.weight(1f),
                                )
                                if (installableSaved.isNotEmpty()) {
                                    TextButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (!ApkInstaller.canUsePrivilegedInstaller() && !ApkInstaller.canInstall(context)) {
                                                ApkInstaller.openInstallSettings(context)
                                            } else {
                                                onInstallAllSaved(installableSaved)
                                            }
                                        },
                                        enabled = !isInstallingSaved,
                                    ) {
                                        Text(if (isInstallingSaved) "Preparing…" else "Install all", fontWeight = FontWeight.W700)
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

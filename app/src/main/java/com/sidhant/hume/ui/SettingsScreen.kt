@file:OptIn(ExperimentalLayoutApi::class)

package com.sidhant.hume.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.sidhant.hume.data.ApkInstaller
import com.sidhant.hume.data.App
import com.sidhant.hume.data.HumeBackupData
import com.sidhant.hume.data.HumePrefs
import com.sidhant.hume.data.ImageCache
import com.sidhant.hume.data.SourceResolver
import com.sidhant.hume.ui.components.HumeSwitch
import com.sidhant.hume.ui.components.LocalAppHazeState
import com.sidhant.hume.ui.components.SettingsGroup
import com.sidhant.hume.ui.components.SettingsPageTitle
import com.sidhant.hume.ui.components.SettingsRow
import com.sidhant.hume.ui.components.SettingsRowDivider
import com.sidhant.hume.ui.components.SettingsRowInset
import com.sidhant.hume.ui.components.optionalHazeSource
import com.sidhant.hume.ui.components.topBarContentPadding
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.File

@Composable
internal fun SettingsScreen(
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
    prefs: android.content.SharedPreferences,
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
    onBack: () -> Unit,
    onRefreshIndex: () -> Unit,
    cacheDir: File,
) {
    val settingsContext = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val hazeState = remember { HazeState() }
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
    )
    val haptic = LocalHapticFeedback.current

    CompositionLocalProvider(LocalAppHazeState provides hazeState) {
        Box(Modifier.fillMaxSize()) {
            BoxWithConstraints(
                Modifier.fillMaxSize().optionalHazeSource(hazeState).background(cs.background),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(top = topBarContentPadding(), bottom = 36.dp),
                ) {
                    SettingsPageTitle("Settings")

                    SettingsGroup(header = "Appearance") {
                        var themeMenuOpen by remember { mutableStateOf(false) }
                        val currentModeLabel = modes.firstOrNull { it.first == themeMode }?.second ?: "System"
                        SettingsRow(
                            title = "Theme",
                            onClick = { themeMenuOpen = true },
                            trailing = {
                                Box {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(currentModeLabel, style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant)
                                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = cs.onSurfaceVariant)
                                    }
                                    DropdownMenu(
                                        expanded = themeMenuOpen,
                                        onDismissRequest = { themeMenuOpen = false },
                                        containerColor = cs.surfaceContainerHigh,
                                        shape = RoundedCornerShape(14.dp),
                                        offset = androidx.compose.ui.unit.DpOffset(0.dp, 8.dp),
                                    ) {
                                        modes.forEach { (key, label) ->
                                            DropdownMenuItem(
                                                text = { Text(label, color = cs.onBackground) },
                                                trailingIcon = if (themeMode == key) {
                                                    { Icon(Icons.Default.Check, contentDescription = null, tint = cs.onBackground) }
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
                            },
                        )
                        SettingsRowDivider()
                        SettingsRow(
                            title = "Reduce blur",
                            subtitle = "Use solid surfaces for smoother performance",
                            trailing = {
                                HumeSwitch(
                                    checked = reduceBlur,
                                    onCheckedChange = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onReduceBlur(it)
                                    },
                                )
                            },
                        )
                    }

                    SettingsGroup(header = "Storage") {
                        StorageRow("Image cache", imageBytes) {
                            settingsScope.launch(Dispatchers.IO) {
                                ImageCache.clear()
                                withContext(Dispatchers.Main) { tick++ }
                            }
                        }
                        SettingsRowDivider()
                        StorageRow("Downloaded APKs", apkBytes) {
                            settingsScope.launch(Dispatchers.IO) {
                                ApkInstaller.clearCache(cacheDir)
                                withContext(Dispatchers.Main) { tick++ }
                            }
                        }
                        SettingsRowDivider()
                        SettingsRow(
                            title = "Auto-delete after install",
                            subtitle = "Remove downloaded APKs once installed",
                            trailing = {
                                HumeSwitch(
                                    checked = autoDeleteApk,
                                    onCheckedChange = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAutoDeleteApk(it)
                                    },
                                )
                            },
                        )
                    }

                    SettingsGroup(header = "Updates") {
                        SettingsRow(
                            title = "Include pre-releases",
                            subtitle = "Allow beta and RC builds for all apps",
                            trailing = {
                                HumeSwitch(
                                    checked = includePrereleases,
                                    onCheckedChange = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onIncludePrereleases(it)
                                    },
                                )
                            },
                        )
                        SettingsRowDivider()
                        SettingsRow(
                            title = "Background update checks",
                            subtitle = "Notify when installed apps have updates",
                            trailing = {
                                HumeSwitch(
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
                            },
                        )
                        if (bgCheckEnabled) {
                            SettingsRowDivider()
                            SettingsRow(
                                title = "Wi-Fi only",
                                subtitle = "Skip checks on metered networks",
                                trailing = { HumeSwitch(checked = bgCheckWifiOnly, onCheckedChange = onBgCheckWifiOnly) },
                            )
                            SettingsRowDivider()
                            SettingsRow(
                                title = "Auto-update silently",
                                subtitle = when {
                                    installMethod != "standard" -> "Install updates in background when ready"
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> "Silently updates apps installed by Hume on Android 12+"
                                    else -> "Requires Android 12+, Shizuku, or Root"
                                },
                                trailing = {
                                    HumeSwitch(
                                        checked = bgAutoUpdate,
                                        enabled = installMethod != "standard" || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                                        onCheckedChange = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onBgAutoUpdate(it)
                                        },
                                    )
                                },
                            )
                            SettingsRowDivider()
                            Column(Modifier.padding(horizontal = SettingsRowInset, vertical = 12.dp)) {
                                Text("Check interval", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(6, 12, 24).forEach { hrs ->
                                        FilterChip(
                                            selected = bgCheckHours == hrs,
                                            onClick = { onBgCheckHours(hrs) },
                                            label = { Text("${hrs}h", maxLines = 1, softWrap = false) },
                                            shape = CircleShape,
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = cs.primary,
                                                selectedLabelColor = cs.onPrimary,
                                                containerColor = cs.surfaceContainerHighest,
                                                labelColor = cs.onBackground,
                                            ),
                                            border = null,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SettingsGroup(header = "Installer") {
                        Column(Modifier.padding(horizontal = SettingsRowInset, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("standard" to "Standard", "shizuku" to "Shizuku", "root" to "Root").forEach { (key, label) ->
                                    FilterChip(
                                        selected = installMethod == key,
                                        onClick = {
                                            shizukuAvailable = ApkInstaller.isShizukuAvailable()
                                            shizukuGranted = ApkInstaller.isShizukuGranted()
                                            onInstallMethod(key)
                                        },
                                        label = { Text(label, maxLines = 1, softWrap = false) },
                                        shape = CircleShape,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = cs.primary,
                                            selectedLabelColor = cs.onPrimary,
                                            containerColor = cs.surfaceContainerHighest,
                                            labelColor = cs.onBackground,
                                        ),
                                        border = null,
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
                                color = cs.onSurfaceVariant,
                            )
                            if (installMethod == "shizuku" && !shizukuGranted) {
                                var shizukuStatus by remember { mutableStateOf<String?>(null) }
                                if (shizukuAvailable) {
                                    Button(
                                        onClick = {
                                            val sent = ApkInstaller.requestShizukuPermission()
                                            shizukuAvailable = ApkInstaller.isShizukuAvailable()
                                            shizukuGranted = ApkInstaller.isShizukuGranted()
                                            shizukuStatus = if (!sent) "Shizuku is unavailable or outdated." else null
                                        },
                                        shape = CircleShape,
                                    ) { Text("Grant Shizuku permission") }
                                }
                                shizukuStatus?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = cs.error)
                                }
                            }
                        }
                    }

                    SettingsGroup(header = "Backup") {
                        Column(Modifier.padding(horizontal = SettingsRowInset, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Export or restore custom repos, saved apps, filters, pins, and settings as JSON (excludes GitHub token).",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { exportLauncher.launch("hume-backup.json") }, shape = CircleShape) { Text("Export") }
                                Button(onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) }, shape = CircleShape) { Text("Import") }
                            }
                            backupStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = cs.onBackground) }
                        }
                    }

                    SettingsGroup(header = "GitHub") {
                        Column(Modifier.padding(horizontal = SettingsRowInset, vertical = 12.dp)) {
                            Text("Personal access token (optional)", style = MaterialTheme.typography.bodyLarge, color = cs.onBackground)
                            Text("Raises GitHub release checks from 60 to 5,000 requests/hour.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            Spacer(Modifier.height(10.dp))
                            var tokenStatus by remember { mutableStateOf<String?>(null) }
                            OutlinedTextField(
                                value = tokenDraft,
                                onValueChange = { tokenDraft = it; tokenStatus = null },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                placeholder = { Text("ghp_…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(tokenStatus.orEmpty(), style = MaterialTheme.typography.bodySmall, color = cs.onBackground)
                                Row {
                                    if (tokenDraft.isNotEmpty() || githubToken.isNotEmpty()) {
                                        TextButton(onClick = { tokenDraft = ""; onGithubToken(""); tokenStatus = "Token cleared" }) { Text("Clear") }
                                    }
                                    Button(
                                        onClick = {
                                            val trimmed = tokenDraft.trim()
                                            tokenDraft = trimmed
                                            onGithubToken(trimmed)
                                            tokenStatus = if (trimmed.isEmpty()) "Token cleared" else "Token saved"
                                        },
                                        enabled = tokenDraft.trim() != githubToken,
                                        shape = CircleShape,
                                    ) { Text("Save") }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onRefreshIndex,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 20.dp).height(50.dp),
                    ) {
                        Text("Check for updates", style = MaterialTheme.typography.titleMedium)
                    }

                    SettingsGroup(
                        header = "About & compliance",
                        footer = "Open-source catalog with F-Droid metadata. APKs download directly from upstream GitHub, GitLab & Codeberg releases.",
                    ) {
                        Box(Modifier.padding(horizontal = SettingsRowInset)) {
                            LinkRow(
                                "Request app removal",
                                "https://github.com/sidhant947/Hume/issues/new?title=App+Removal+Request",
                            ) {
                                openUrl(settingsContext, "https://github.com/sidhant947/Hume/issues/new?title=App+Removal+Request")
                            }
                        }
                        SettingsRowDivider()
                        Box(Modifier.padding(horizontal = SettingsRowInset)) {
                            LinkRow("Hume on GitHub", "https://github.com/sidhant947/Hume") {
                                openUrl(settingsContext, "https://github.com/sidhant947/Hume")
                            }
                        }
                    }
                }
            }
            HumeTopBar(
                hazeState = hazeState,
                onBack = onBack,
                title = {},
            )
        }
    }
}

@Composable
private fun StorageRow(label: String, bytes: Long, onClear: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = SettingsRowInset, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
            Text(
                if (bytes > 0) formatSize(bytes) else "Empty",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onClear, enabled = bytes > 0) { Text("Clear") }
    }
}

@Composable
internal fun AddRepoDialog(
    githubToken: String,
    existingApps: List<App>,
    initialUrl: String = "",
    onDismiss: () -> Unit,
    onAdded: (App) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var urlInput by remember(initialUrl) { mutableStateOf(initialUrl) }
    var busy by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = cs.surfaceVariant,
        shape = RoundedCornerShape(20.dp),
        title = { Text("Add repository", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column {
                Text(
                    "Track any GitHub, GitLab, or Codeberg repo that publishes APK releases.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it; errorText = null },
                    singleLine = true,
                    enabled = !busy,
                    placeholder = { Text("https://github.com/owner/repo", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.fillMaxWidth(),
                )
                errorText?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = cs.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && urlInput.isNotBlank(),
                shape = CircleShape,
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
            TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") }
        },
    )
}

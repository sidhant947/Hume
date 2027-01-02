@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.sidhant.hume.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sidhant.hume.data.ApkInstaller
import com.sidhant.hume.data.App
import com.sidhant.hume.data.HumeBackupData
import com.sidhant.hume.data.HumePrefs
import com.sidhant.hume.data.ImageCache
import com.sidhant.hume.data.SourceResolver
import rikka.shizuku.Shizuku
import com.sidhant.hume.ui.HumeTopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File


@Composable
internal fun SettingsScreen(
    themeMode: String,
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
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Auto-update silently", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                when {
                                    installMethod != "standard" -> "Install updates in background when ready"
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                                        "Silently updates apps installed by Hume on Android 12+"
                                    else -> "Requires Android 12+, Shizuku, or Root"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = bgAutoUpdate,
                            enabled = installMethod != "standard" || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                            onCheckedChange = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onBgAutoUpdate(it)
                            },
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


@Composable
internal fun AddRepoDialog(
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


@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.sidhant.hume.ui

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sidhant.hume.data.ApkAsset
import com.sidhant.hume.data.ApkInspector
import com.sidhant.hume.data.ApkReport
import com.sidhant.hume.data.App
import com.sidhant.hume.data.AppVersion


@Composable
internal fun VersionPickerSheet(
    versions: List<AppVersion>,
    pinnedVersion: String?,
    onDismiss: () -> Unit,
    onInstallVersion: (AppVersion) -> Unit,
    onTogglePin: (String) -> Unit,
) {
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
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
internal fun AppOptionsSheet(
    globalIncludePrereleases: Boolean,
    appIncludePrereleases: Boolean,
    apkFilterRegex: String,
    releaseTitleRegex: String,
    currentAssets: List<ApkAsset>,
    activePinnedVersion: String?,
    pinCandidate: String?,
    pinnedCert: String,
    detectedCert: String?,
    onDismiss: () -> Unit,
    onAppIncludePrereleases: (Boolean) -> Unit,
    onApkFilterRegex: (String?) -> Unit,
    onReleaseTitleRegex: (String?) -> Unit,
    onPinnedVersion: (String?) -> Unit,
    onPinnedCert: (String?) -> Unit,
) {
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    var filterDraft by remember(apkFilterRegex) { mutableStateOf(apkFilterRegex) }
    var titleFilterDraft by remember(releaseTitleRegex) { mutableStateOf(releaseTitleRegex) }
    var certDraft by remember(pinnedCert) { mutableStateOf(pinnedCert) }
    val regexInvalid = remember(filterDraft) {
        filterDraft.isNotBlank() && runCatching { Regex(filterDraft.trim(), RegexOption.IGNORE_CASE) }.isFailure
    }
    val titleRegexInvalid = remember(titleFilterDraft) {
        titleFilterDraft.isNotBlank() && runCatching { Regex(titleFilterDraft.trim(), RegexOption.IGNORE_CASE) }.isFailure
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
                    Text("Release title filter (regex)", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        if (titleRegexInvalid) "Invalid regular expression"
                        else "Matches release title or tag. Example: ^Release",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (titleRegexInvalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = titleFilterDraft,
                        onValueChange = { titleFilterDraft = it },
                        singleLine = true,
                        isError = titleRegexInvalid,
                        placeholder = { Text("^Release", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        if (releaseTitleRegex.isNotBlank() || titleFilterDraft.isNotBlank()) {
                            TextButton(onClick = {
                                titleFilterDraft = ""
                                onReleaseTitleRegex(null)
                            }) { Text("Clear") }
                        }
                        FilledTonalButton(
                            enabled = !titleRegexInvalid && titleFilterDraft.trim() != releaseTitleRegex,
                            onClick = { onReleaseTitleRegex(titleFilterDraft.trim().ifEmpty { null }) },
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
internal fun ApkInspectSheet(
    report: ApkReport,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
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


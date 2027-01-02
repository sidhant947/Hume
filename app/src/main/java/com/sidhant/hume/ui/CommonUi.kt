package com.sidhant.hume.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sidhant.hume.data.AntiFeature
import com.sidhant.hume.data.ApkInstaller
import com.sidhant.hume.data.App
import com.sidhant.hume.data.ImageCache
import com.sidhant.hume.data.PackageTask
import com.sidhant.hume.data.SourceResolver
import com.sidhant.hume.ui.components.thumbnailBorder
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun ShimmerBlock(modifier: Modifier = Modifier, shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(8.dp)) {
    val pulse by rememberInfiniteTransition(label = "shimmer").animateFloat(
        initialValue = 0.45f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "shimmerAlpha",
    )
    Box(
        modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = pulse)),
    )
}

@Composable
internal fun LoadingScreen() {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 68.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ShimmerBlock(Modifier.width(140.dp).height(34.dp), RoundedCornerShape(10.dp))
        ShimmerBlock(Modifier.fillMaxWidth().height(50.dp), CircleShape)
        ShimmerBlock(Modifier.fillMaxWidth().height(206.dp), RoundedCornerShape(18.dp))
        Spacer(Modifier.height(4.dp))
        repeat(5) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ShimmerBlock(Modifier.size(52.dp), RoundedCornerShape(12.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShimmerBlock(Modifier.fillMaxWidth(0.55f).height(15.dp))
                    ShimmerBlock(Modifier.fillMaxWidth(0.8f).height(12.dp))
                }
            }
        }
    }
}

@Composable
internal fun ErrorScreen(message: String, onRetry: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            Button(onClick = onRetry, shape = CircleShape) { Text("Retry") }
        }
    }
}

internal const val RECENTLY_ADDED_CATEGORY = "Recently Added"

internal fun recentlyAddedApps(apps: List<App>, limit: Int = 100): List<App> =
    apps.filter { it.added > 0L }.sortedByDescending { it.added }.take(limit)

internal fun categoryIcon(name: String) = when (name) {
    RECENTLY_ADDED_CATEGORY -> Icons.Filled.DateRange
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
internal fun CategoryPill(text: String, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        interactionSource = interactionSource,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.expressivePress(interactionSource),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
internal fun RelatedCard(app: App, isInstalled: Boolean, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.width(236.dp).expressivePress(interactionSource),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                Modifier.fillMaxWidth(),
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
                    Text(
                        app.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val sub = app.authorName ?: app.categories.firstOrNull()
                    sub?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (isInstalled) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            "Installed",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            softWrap = false,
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

@Composable
internal fun AppRow(
    app: App,
    index: Int = 0,
    count: Int = 1,
    installedCode: Int? = null,
    hasUpdate: Boolean = false,
    observeTask: Boolean = true,
    cachedApkNames: Set<String> = emptySet(),
    showTrailingStatus: Boolean = false,
    showTrailingStatusIfRelevant: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val task = remember(app.packageName, observeTask) {
        if (observeTask) {
            ApkInstaller.tasks.map { it[app.packageName] }.distinctUntilChanged()
        } else {
            emptyFlow()
        }
    }.collectAsState(initial = if (observeTask) ApkInstaller.tasks.value[app.packageName] else null).value
    val nowMs = remember { System.currentTimeMillis() }
    val stale = remember(app.lastUpdated, nowMs) { app.isStale(nowMs) }
    val isCached = remember(app.packageName, showTrailingStatus, showTrailingStatusIfRelevant, task, cachedApkNames) {
        if (!showTrailingStatus && !showTrailingStatusIfRelevant) {
            false
        } else {
            val resolved = SourceResolver.cached(app.sourceCode, app.packageName)?.latest
            resolved != null && (task is PackageTask.Downloaded ||
                ApkInstaller.apkFileName(app.packageName, resolved.versionCode, resolved.versionName) in cachedApkNames)
        }
    }
    val renderTrailing = showTrailingStatus ||
        (showTrailingStatusIfRelevant && (installedCode != null || hasUpdate || task != null || isCached))
    val statusLine = when {
        task is PackageTask.Downloading -> task.progress?.let { "Downloading · ${(it * 100).toInt()}%" } ?: "Downloading…"
        task is PackageTask.Installing -> "Installing…"
        task is PackageTask.Queued -> "Queued"
        hasUpdate -> "Update available"
        installedCode != null -> "Installed"
        else -> null
    }
    val showDivider = index < count - 1
    Column(
        modifier = modifier
            .fillMaxWidth()
            .expressivePress(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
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
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        app.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (stale && statusLine == null) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                "Inactive",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                val meta = statusLine ?: app.categories.firstOrNull()
                meta?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (hasUpdate || task is PackageTask.Downloading) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (app.summary.isNotEmpty()) {
                    Text(
                        app.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (renderTrailing) {
                Spacer(Modifier.width(12.dp))
                AppRowTrailingStatus(
                    installedCode = installedCode,
                    hasUpdate = hasUpdate,
                    task = task,
                    isCached = isCached,
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 66.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outline,
            )
        }
    }
}

@Composable
internal fun RemoteImage(
    url: String?,
    modifier: Modifier,
    maxPx: Int = 512,
    contentScale: ContentScale = ContentScale.Crop,
    preferRgb565: Boolean = false,
    placeholderWidth: Dp? = null,
    fallbackLabel: String? = null,
) {
    val initial = remember(url, maxPx, preferRgb565) {
        ImageCache.peek(url, maxPx, preferRgb565)?.asImageBitmap()
    }
    if (initial != null) {
        Image(initial, contentDescription = null, modifier = modifier, contentScale = contentScale)
        return
    }
    val bitmap by produceState<ImageBitmap?>(null, url, maxPx, preferRgb565) {
        if (url != null) {
            value = runCatching { ImageCache.load(url, maxPx, preferRgb565) }.getOrNull()?.asImageBitmap()
        }
    }
    Crossfade(targetState = bitmap, animationSpec = tween(220), label = "img") { bmp ->
        if (bmp != null) {
            Image(bmp, contentDescription = null, modifier = modifier, contentScale = contentScale)
        } else {
            val phModifier = if (placeholderWidth != null) modifier.width(placeholderWidth) else modifier
            val letter = fallbackLabel?.trim()?.firstOrNull()?.uppercaseChar()?.toString()
            if (letter != null) {
                Box(
                    phModifier.background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        letter,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Box(phModifier.background(MaterialTheme.colorScheme.surfaceVariant))
            }
        }
    }
}

private val githubOwnerRegex = Regex("""^https?://github\.com/([^/]+)/[^/]+""")

internal fun App.effectiveIconUrl(): String? {
    if (!iconUrl.isNullOrBlank()) return iconUrl
    val src = sourceCode?.trim() ?: return null
    val owner = githubOwnerRegex.find(src)?.groupValues?.getOrNull(1) ?: return null
    return "https://github.com/$owner.png?size=160"
}

internal fun antiFeatureTitle(key: String) = when (key) {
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

internal fun antiFeatureText(anti: AntiFeature) = when {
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

internal fun openUrl(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

internal val essentialPackages = listOf(
    "org.schabi.newpipe",
    "app.organicmaps",
    "com.beemdevelopment.aegis",
    "org.localsend.localsend_app",
    "org.fossify.notes",
    "com.ichi2.anki",
    "com.kunzisoft.keepass.free",
)

internal val popularGamePackages = listOf(
    "com.sidhant.arrowescape",
    "com.sidhant.goose",
    "com.sidhant.watersort",
    "com.sidhant.blockblast",
    "com.sidhant.nonogram",
    "com.sidhant.echotiles",
    "com.sidhant.puzzle",
)

internal fun App.isStale(nowMs: Long = System.currentTimeMillis()): Boolean =
    lastUpdated > 0 && nowMs - lastUpdated > 730L * 86_400_000L

internal fun formatRelativeDate(ms: Long): String {
    val diff = (System.currentTimeMillis() - ms).coerceAtLeast(0L)
    val days = diff / 86_400_000L
    return when {
        days == 0L -> "today"
        days == 1L -> "yesterday"
        days < 30L -> "$days days ago"
        else -> formatDate(ms)
    }
}

internal fun formatDate(ms: Long) = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(ms))

internal fun formatSize(bytes: Long) =
    if (bytes >= 1_000_000) String.format(Locale.US, "%.1f MB", bytes / 1_000_000.0)
    else String.format(Locale.US, "%.0f KB", bytes / 1_000.0)

internal fun formatCount(count: Long) = when {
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

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.sidhant.hume.ui

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import com.sidhant.hume.data.ImageCache
import com.sidhant.hume.data.PackageTask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun Modifier.expressivePress(interactionSource: MutableInteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "press",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun Modifier.reveal(index: Int = 0): Modifier {
    if (index > 8) return this
    var done by rememberSaveable { mutableStateOf(false) }
    if (done) return this
    val p = remember { Animatable(0f) }
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    LaunchedEffect(Unit) {
        delay(index.coerceIn(0, 8) * 35L)
        p.animateTo(1f, spec)
        done = true
    }
    return graphicsLayer {
        alpha = p.value.coerceIn(0f, 1f)
        translationY = (1f - p.value) * 24.dp.toPx()
    }
}

@Composable
fun ExpressiveSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    horizontalPadding: androidx.compose.ui.unit.Dp = 16.dp,
    onMore: (() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(
                start = horizontalPadding,
                end = (horizontalPadding - 8.dp).coerceAtLeast(8.dp),
                top = 20.dp,
                bottom = 8.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLargeEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            subtitle?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        onMore?.let {
            FilledTonalIconButton(onClick = it, shapes = IconButtonDefaults.shapes()) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "See all $title",
                )
            }
        }
    }
}

@Composable
fun ExpressiveEmptyState(icon: ImageVector, title: String, body: String? = null, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 64.dp, horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(84.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMediumEmphasized)
        body?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
fun AppRowTrailingStatus(
    installedCode: Int?,
    hasUpdate: Boolean,
    task: PackageTask?,
    isCached: Boolean,
) {
    val cs = MaterialTheme.colorScheme
    when (task) {
        is PackageTask.Downloading -> {
            Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                val p = task.progress
                if (p == null) {
                    CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                } else {
                    CircularProgressIndicator(progress = { p }, modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                }
            }
        }
        is PackageTask.Installing, PackageTask.Queued -> {
            CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 3.dp)
        }
        else -> {
            val (label, bg, fg) = when {
                task is PackageTask.Failed && task.isConflict -> Triple("Conflict", cs.errorContainer, cs.onErrorContainer)
                task is PackageTask.Failed -> Triple("Retry", cs.errorContainer, cs.onErrorContainer)
                isCached && (installedCode == null || hasUpdate) -> Triple("Install", cs.primary, cs.onPrimary)
                hasUpdate -> Triple("Update", cs.primaryContainer, cs.onPrimaryContainer)
                installedCode != null -> Triple("Open", cs.secondaryContainer, cs.onSecondaryContainer)
                else -> Triple("Get", cs.surfaceContainerHighest, cs.onSurfaceVariant)
            }
            Surface(shape = CircleShape, color = bg) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = fg,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}

private val iconColors = LruCache<String, Color>(192)

@Composable
fun iconTonalPair(url: String?, fallbackBg: Color, fallbackFg: Color): Pair<Color, Color> {
    val dominant by produceState(url?.let { iconColors.get(it) }, url) {
        if (value != null || url.isNullOrEmpty()) return@produceState
        val bmp = runCatching { ImageCache.load(url, 160) }.getOrNull() ?: return@produceState
        value = withContext(Dispatchers.Default) { dominantHueColor(bmp) }?.also { iconColors.put(url, it) }
    }
    val base = dominant ?: return fallbackBg to fallbackFg
    val hsl = FloatArray(3).also { ColorUtils.colorToHSL(base.toArgb(), it) }
    val light = MaterialTheme.colorScheme.isLightColorScheme
    return Color.hsl(hsl[0], (hsl[1] * 0.7f).coerceAtMost(0.75f), if (light) 0.88f else 0.24f) to
        Color.hsl(hsl[0], hsl[1].coerceAtMost(0.8f), if (light) 0.28f else 0.86f)
}

private val ColorScheme.isLightColorScheme: Boolean
    get() = (0.299f * background.red + 0.587f * background.green + 0.114f * background.blue) > 0.5f

private fun dominantHueColor(bmp: Bitmap): Color? {
    val bins = IntArray(24)
    val sums = FloatArray(24)
    val sats = FloatArray(24)
    val lums = FloatArray(24)
    val hsl = FloatArray(3)
    val stepX = (bmp.width / 16).coerceAtLeast(1)
    val stepY = (bmp.height / 16).coerceAtLeast(1)
    for (y in 0 until bmp.height step stepY) {
        for (x in 0 until bmp.width step stepX) {
            val px = bmp.getPixel(x, y)
            if ((px ushr 24) < 128) continue
            ColorUtils.colorToHSL(px, hsl)
            if (hsl[1] < 0.25f || hsl[2] < 0.12f || hsl[2] > 0.9f) continue
            val bin = ((hsl[0] / 15f).roundToInt()) % 24
            bins[bin]++
            sums[bin] += hsl[0]
            sats[bin] += hsl[1]
            lums[bin] += hsl[2]
        }
    }
    var best = -1
    var bestCount = 0
    for (i in 0 until 24) {
        if (bins[i] > bestCount) {
            bestCount = bins[i]
            best = i
        }
    }
    if (best < 0 || bestCount < 3) return null
    return Color.hsl(sums[best] / bestCount, sats[best] / bestCount, lums[best] / bestCount)
}

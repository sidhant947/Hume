package com.sidhant.hume.data

import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

enum class RepoHost(val label: String) {
    GITHUB("GitHub"),
    GITLAB("GitLab"),
    CODEBERG("Codeberg"),
}

data class RepoRef(val host: RepoHost, val owner: String, val repo: String) {
    val fullName: String get() = "$owner/$repo"
    val webUrl: String
        get() = when (host) {
            RepoHost.GITHUB -> "https://github.com/$owner/$repo"
            RepoHost.GITLAB -> "https://gitlab.com/$owner/$repo"
            RepoHost.CODEBERG -> "https://codeberg.org/$owner/$repo"
        }
}

data class ApkAsset(val name: String, val url: String, val size: Long)

data class ResolvedRelease(
    val versions: List<AppVersion> = emptyList(),
    val totalDownloads: Long = 0L,
    val error: String? = null,
) {
    val latest: AppVersion? get() = versions.firstOrNull()
}

data class FastlaneMetadata(
    val title: String? = null,
    val summary: String? = null,
    val description: String? = null,
    val iconUrl: String? = null,
    val featureGraphicUrl: String? = null,
)

object SourceResolver {
    private val cache = ConcurrentHashMap<String, ResolvedRelease>()

    fun cached(sourceCode: String?): ResolvedRelease? = sourceCode?.let { cache[it] }

    fun clearCache() {
        cache.clear()
    }

    fun parseRepo(url: String?): RepoRef? {
        val raw = url?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val uri = runCatching { URI(raw) }.getOrNull() ?: return null
        val hostStr = uri.host?.lowercase()?.removePrefix("www.") ?: return null
        val host = when (hostStr) {
            "github.com" -> RepoHost.GITHUB
            "gitlab.com" -> RepoHost.GITLAB
            "codeberg.org" -> RepoHost.CODEBERG
            else -> return null
        }
        val parts = uri.path.orEmpty().trim('/').split('/').filter { it.isNotEmpty() }
        if (parts.size < 2) return null
        val owner = parts[0]
        val repo = parts[1].removeSuffix(".git")
        if (owner.isEmpty() || repo.isEmpty()) return null
        return RepoRef(host, owner, repo)
    }

    suspend fun resolve(
        sourceCode: String?,
        githubToken: String = "",
        forceRefresh: Boolean = false,
        forUpdateCheck: Boolean = false,
        abis: Array<String> = Build.SUPPORTED_ABIS,
    ): ResolvedRelease = withContext(Dispatchers.IO) {
        val ref = parseRepo(sourceCode) ?: return@withContext ResolvedRelease(error = "Unsupported source URL")
        val key = sourceCode!!.trim()
        if (!forceRefresh) {
            cache[key]?.let { return@withContext it }
        }
        val result = runCatching {
            when (ref.host) {
                RepoHost.GITHUB -> {
                    val tok = githubToken.trim()
                    if (tok.isEmpty() && forUpdateCheck) {
                        fetchGitHubWeb(ref, abis)
                    } else {
                        try {
                            fetchGitHub(ref, tok, abis)
                        } catch (e: RateLimitException) {
                            fetchGitHubWeb(ref, abis)
                        }
                    }
                }
                RepoHost.GITLAB -> fetchGitLab(ref, abis)
                RepoHost.CODEBERG -> fetchCodeberg(ref, abis)
            }
        }.getOrElse { e ->
            ResolvedRelease(error = e.message ?: "Failed to fetch releases")
        }
        if (result.error == null) {
            cache[key] = result
        }
        result
    }

    private fun fetchGitHubWeb(ref: RepoRef, abis: Array<String>): ResolvedRelease {
        val latestUrl = "https://github.com/${ref.owner}/${ref.repo}/releases/latest"
        val conn = (URL(latestUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 20_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Hume/1.0")
        }
        val finalUrl = try {
            val code = conn.responseCode
            if (code !in 200..299) error("GitHub returned $code")
            conn.url.toString()
        } finally {
            conn.disconnect()
        }
        val rawTag = finalUrl.substringAfter("/releases/tag/", "").substringBefore('?').substringBefore('#')
        if (rawTag.isEmpty()) return ResolvedRelease(error = "No APK releases found on GitHub")
        val decodedTag = runCatching { URLDecoder.decode(rawTag, "UTF-8") }.getOrDefault(rawTag)
        val assetsUrl = "https://github.com/${ref.owner}/${ref.repo}/releases/expanded_assets/$rawTag"
        val html = httpGet(assetsUrl, mapOf("Accept" to "text/html"))
        val apks = parseExpandedAssets(html)
        val best = pickBestApk(apks, abis) ?: return ResolvedRelease(error = "No APK releases found on GitHub")
        return ResolvedRelease(
            versions = listOf(
                AppVersion(
                    versionName = decodedTag.removePrefix("v").removePrefix("V"),
                    versionCode = 0,
                    added = 0L,
                    apkUrl = best.url,
                    size = best.size,
                    downloads = 0L,
                    sha256 = "",
                    whatsNew = "",
                ),
            ),
        )
    }

    fun parseExpandedAssets(html: String): List<ApkAsset> {
        val linkRegex = Regex("""href="(/[^"]+/releases/download/[^"]+\.apk)"([^>]*)>""", RegexOption.IGNORE_CASE)
        val sizeRegex = Regex("""(\d+(?:\.\d+)?)\s*(GB|MB|KB|GiB|MiB|KiB|Bytes|B)\b""", RegexOption.IGNORE_CASE)
        val matches = linkRegex.findAll(html).toList()
        return matches.mapIndexed { idx, m ->
            val path = m.groupValues[1]
            val name = path.substringAfterLast('/')
            val nextStart = matches.getOrNull(idx + 1)?.range?.first ?: (m.range.last + 600).coerceAtMost(html.length)
            val slice = html.substring(m.range.last, nextStart)
            val sizeMatch = sizeRegex.find(slice)
            val size = sizeMatch?.let { parseSizeText(it.groupValues[1], it.groupValues[2]) } ?: 0L
            ApkAsset(name = name, url = "https://github.com$path", size = size)
        }
    }

    private fun parseSizeText(numStr: String, unit: String): Long {
        val n = numStr.toDoubleOrNull() ?: return 0L
        return when (unit.lowercase()) {
            "gb", "gib" -> (n * 1_000_000_000.0).toLong()
            "mb", "mib" -> (n * 1_000_000.0).toLong()
            "kb", "kib" -> (n * 1_000.0).toLong()
            "b", "bytes" -> n.toLong()
            else -> 0L
        }
    }

    private fun fetchGitHub(ref: RepoRef, token: String, abis: Array<String>): ResolvedRelease {
        val apiUrl = "https://api.github.com/repos/${ref.owner}/${ref.repo}/releases?per_page=30"
        val headers = buildMap {
            put("Accept", "application/vnd.github+json")
            if (token.isNotEmpty()) put("Authorization", "Bearer $token")
        }
        val body = httpGet(apiUrl, headers)
        val arr = JSONArray(body)
        var repoDownloads = 0L
        val versions = buildList {
            for (i in 0 until arr.length()) {
                val rel = arr.getJSONObject(i)
                if (rel.optBoolean("draft", false)) continue
                val tag = rel.optString("tag_name").ifBlank { rel.optString("name") }
                val notes = rel.optString("body").trim()
                val added = parseIsoMs(rel.optString("published_at").ifBlank { rel.optString("created_at") })
                val assetsJson = rel.optJSONArray("assets") ?: continue
                var relDownloads = 0L
                val apks = buildList {
                    for (j in 0 until assetsJson.length()) {
                        val a = assetsJson.getJSONObject(j)
                        relDownloads += a.optLong("download_count", 0L)
                        val name = a.optString("name")
                        val url = a.optString("browser_download_url")
                        val size = a.optLong("size", 0L)
                        if (name.endsWith(".apk", ignoreCase = true) && url.isNotEmpty()) {
                            add(ApkAsset(name, url, size))
                        }
                    }
                }
                repoDownloads += relDownloads
                val best = pickBestApk(apks, abis) ?: continue
                add(
                    AppVersion(
                        versionName = tag.removePrefix("v").removePrefix("V"),
                        versionCode = 0,
                        added = added,
                        apkUrl = best.url,
                        size = best.size,
                        downloads = relDownloads,
                        sha256 = "",
                        whatsNew = notes,
                    ),
                )
            }
        }
        return if (versions.isEmpty()) {
            ResolvedRelease(totalDownloads = repoDownloads, error = "No APK releases found on GitHub")
        } else {
            ResolvedRelease(versions = versions, totalDownloads = repoDownloads)
        }
    }

    private fun fetchCodeberg(ref: RepoRef, abis: Array<String>): ResolvedRelease {
        val apiUrl = "https://codeberg.org/api/v1/repos/${ref.owner}/${ref.repo}/releases?limit=30"
        val body = httpGet(apiUrl, mapOf("Accept" to "application/json"))
        val arr = JSONArray(body)
        var repoDownloads = 0L
        val versions = buildList {
            for (i in 0 until arr.length()) {
                val rel = arr.getJSONObject(i)
                if (rel.optBoolean("draft", false)) continue
                val tag = rel.optString("tag_name").ifBlank { rel.optString("name") }
                val notes = rel.optString("body").trim()
                val added = parseIsoMs(rel.optString("published_at").ifBlank { rel.optString("created_at") })
                val assetsJson = rel.optJSONArray("assets") ?: continue
                var relDownloads = 0L
                val apks = buildList {
                    for (j in 0 until assetsJson.length()) {
                        val a = assetsJson.getJSONObject(j)
                        relDownloads += a.optLong("download_count", 0L)
                        val name = a.optString("name")
                        val url = a.optString("browser_download_url")
                        val size = a.optLong("size", 0L)
                        if (name.endsWith(".apk", ignoreCase = true) && url.isNotEmpty()) {
                            add(ApkAsset(name, url, size))
                        }
                    }
                }
                repoDownloads += relDownloads
                val best = pickBestApk(apks, abis) ?: continue
                add(
                    AppVersion(
                        versionName = tag.removePrefix("v").removePrefix("V"),
                        versionCode = 0,
                        added = added,
                        apkUrl = best.url,
                        size = best.size,
                        downloads = relDownloads,
                        sha256 = "",
                        whatsNew = notes,
                    ),
                )
            }
        }
        return if (versions.isEmpty()) {
            ResolvedRelease(totalDownloads = repoDownloads, error = "No APK releases found on Codeberg")
        } else {
            ResolvedRelease(versions = versions, totalDownloads = repoDownloads)
        }
    }

    private fun fetchGitLab(ref: RepoRef, abis: Array<String>): ResolvedRelease {
        val encoded = URLEncoder.encode(ref.fullName, "UTF-8")
        val apiUrl = "https://gitlab.com/api/v4/projects/$encoded/releases?per_page=10"
        val body = httpGet(apiUrl, mapOf("Accept" to "application/json"))
        val arr = JSONArray(body)
        val versions = buildList {
            for (i in 0 until arr.length()) {
                val rel = arr.getJSONObject(i)
                val tag = rel.optString("tag_name").ifBlank { rel.optString("name") }
                val notes = rel.optString("description").trim()
                val added = parseIsoMs(rel.optString("released_at").ifBlank { rel.optString("created_at") })
                val links = rel.optJSONObject("assets")?.optJSONArray("links") ?: continue
                val apks = buildList {
                    for (j in 0 until links.length()) {
                        val l = links.getJSONObject(j)
                        val name = l.optString("name")
                        val url = l.optString("direct_asset_url").ifBlank { l.optString("url") }
                        if ((name.endsWith(".apk", true) || url.substringBefore('?').endsWith(".apk", true)) && url.isNotEmpty()) {
                            add(ApkAsset(name.ifBlank { url.substringAfterLast('/') }, url, 0L))
                        }
                    }
                }
                val best = pickBestApk(apks, abis) ?: continue
                add(
                    AppVersion(
                        versionName = tag.removePrefix("v").removePrefix("V"),
                        versionCode = 0,
                        added = added,
                        apkUrl = best.url,
                        size = best.size,
                        sha256 = "",
                        whatsNew = notes,
                    ),
                )
            }
        }
        return if (versions.isEmpty()) {
            ResolvedRelease(error = "No APK releases found on GitLab")
        } else {
            ResolvedRelease(versions = versions)
        }
    }

    fun pickBestApk(assets: List<ApkAsset>, abis: Array<String> = Build.SUPPORTED_ABIS): ApkAsset? {
        if (assets.isEmpty()) return null
        if (assets.size == 1) return assets.first()
        val abiTokens = mapOf(
            "arm64-v8a" to listOf("arm64-v8a", "arm64", "aarch64"),
            "armeabi-v7a" to listOf("armeabi-v7a", "armeabi", "armv7", "arm32"),
            "x86_64" to listOf("x86_64", "x64", "amd64"),
            "x86" to listOf("x86", "i686"),
        )
        val allKnownTokens = abiTokens.values.flatten()
        fun score(asset: ApkAsset): Int {
            val n = asset.name.lowercase()
            var s = 0
            if ("debug" in n || "unsigned" in n || "foss-debug" in n) s -= 500
            if ("fdroid" in n) s -= 10
            var matchedAbi = false
            abis.forEachIndexed { idx, abi ->
                val tokens = abiTokens[abi].orEmpty()
                if (tokens.any { it in n }) {
                    s += (1000 - idx * 100)
                    matchedAbi = true
                }
            }
            if (!matchedAbi) {
                if ("universal" in n || "all" in n || "noarch" in n) {
                    s += 400
                } else if (allKnownTokens.none { it in n }) {
                    s += 300
                } else {
                    s -= 1000
                }
            }
            return s
        }
        return assets.maxByOrNull(::score)
    }

    fun isNewerVersion(installedVersion: String?, upstreamVersion: String?): Boolean {
        val inst = normalizeVersion(installedVersion) ?: return false
        val up = normalizeVersion(upstreamVersion) ?: return false
        val len = maxOf(inst.size, up.size)
        for (i in 0 until len) {
            val a = inst.getOrElse(i) { 0 }
            val b = up.getOrElse(i) { 0 }
            if (b > a) return true
            if (b < a) return false
        }
        return false
    }

    private fun normalizeVersion(raw: String?): List<Int>? {
        val cleaned = raw?.trim()?.removePrefix("v")?.removePrefix("V") ?: return null
        if (cleaned.isEmpty()) return null
        val nums = Regex("\\d+").findAll(cleaned).mapNotNull { it.value.toIntOrNull() }.toList()
        return nums.takeIf { it.isNotEmpty() }
    }

    private class RateLimitException(message: String) : RuntimeException(message)

    private fun httpGet(url: String, headers: Map<String, String>): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", "Hume/1.0")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        return try {
            val code = conn.responseCode
            if (code == 403 || code == 429) throw RateLimitException("Rate limited by host ($code)")
            if (code !in 200..299) error("Host returned $code")
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun parseIsoMs(iso: String): Long {
        if (iso.isBlank()) return 0L
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return runCatching { fmt.parse(iso.take(19))?.time ?: 0L }.getOrDefault(0L)
    }

    suspend fun fetchFastlane(ref: RepoRef): FastlaneMetadata? = withContext(Dispatchers.IO) {
        val bases = when (ref.host) {
            RepoHost.GITHUB -> listOf("https://raw.githubusercontent.com/${ref.fullName}/HEAD")
            RepoHost.GITLAB -> listOf("https://gitlab.com/${ref.fullName}/-/raw/HEAD")
            RepoHost.CODEBERG -> listOf(
                "https://codeberg.org/${ref.fullName}/raw/branch/main",
                "https://codeberg.org/${ref.fullName}/raw/branch/master",
            )
        }
        for (base in bases) {
            for (locale in listOf("en-US", "en")) {
                val root = "$base/fastlane/metadata/android/$locale"
                val meta = coroutineScope {
                    val title = async { fetchOptionalText("$root/title.txt") }
                    val summary = async { fetchOptionalText("$root/short_description.txt") }
                    val desc = async { fetchOptionalText("$root/full_description.txt") }
                    val icon = async { "$root/images/icon.png".takeIf { urlExists(it) } }
                    val fg = async { "$root/images/featureGraphic.png".takeIf { urlExists(it) } }
                    FastlaneMetadata(
                        title = title.await(),
                        summary = summary.await(),
                        description = desc.await(),
                        iconUrl = icon.await(),
                        featureGraphicUrl = fg.await(),
                    )
                }
                if (meta.title != null || meta.summary != null || meta.description != null || meta.iconUrl != null) {
                    return@withContext meta
                }
            }
        }
        null
    }

    private fun fetchOptionalText(url: String): String? = runCatching {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5_000
            readTimeout = 8_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Hume/1.0")
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching null
            conn.inputStream.bufferedReader().use { it.readText() }.trim().takeIf { it.isNotEmpty() }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun urlExists(url: String): Boolean = runCatching {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "HEAD"
            connectTimeout = 5_000
            readTimeout = 6_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Hume/1.0")
        }
        try {
            conn.responseCode in 200..299
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(false)
}

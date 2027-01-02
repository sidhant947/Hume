package com.sidhant.hume.data

import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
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
    private data class RawRelease(
        val tag: String,
        val name: String,
        val notes: String,
        val added: Long,
        val downloads: Long,
        val apks: List<ApkAsset>,
        val prerelease: Boolean = false,
    )

    private data class RawRepoReleases(
        val releases: List<RawRelease>,
        val totalDownloads: Long,
        val latestOnly: Boolean = false,
        val hostLabel: String = "host",
    )

    private val repoCache = ConcurrentHashMap<String, RawRepoReleases>()
    private val fdroidCache = ConcurrentHashMap<String, ResolvedRelease>()

    @Volatile
    private var httpCacheDir: File? = null

    fun init(cacheDir: File) {
        httpCacheDir = File(cacheDir, "http").apply { mkdirs() }
    }

    private val BOILERPLATE_TOKENS = setOf(
        "com", "org", "net", "io", "me", "de", "fr", "ru", "uk", "eu", "ch", "at",
        "nl", "pl", "es", "it", "br", "jp", "cn", "kr", "au", "ca", "co", "in", "cc",
        "tv", "gg", "ai", "xyz", "info", "dev", "edu", "gov", "android", "app", "apps",
        "mobile", "client", "fdroid", "release", "debug", "signed", "unsigned",
        "universal", "arm64", "armv7", "armeabi", "x86", "x64", "noarch", "apk",
        "v7a", "v8a", "all",
    )

    private val PKG_ID_REGEX = Regex("""(?:^|[^a-z0-9_])([a-z][a-z0-9_]*(?:\.[a-z][a-z0-9_]*){2,})(?:$|[^a-z0-9_])""")
    private val TOKEN_SPLIT_REGEX = Regex("""[^a-z0-9]+""")
    private val CLEAN_NUMS_REGEX = Regex("(?<=[a-zA-Z])\\d+(?=[a-zA-Z])")
    private val DIGITS_REGEX = Regex("\\d+")
    private val ISO_DATE_FORMAT = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }
    private val ABI_TOKENS = mapOf(
        "arm64-v8a" to listOf("arm64-v8a", "arm64", "aarch64"),
        "armeabi-v7a" to listOf("armeabi-v7a", "armeabi", "armv7", "arm32"),
        "x86_64" to listOf("x86_64", "x64", "amd64"),
        "x86" to listOf("x86", "i686"),
    )
    private val ALL_KNOWN_ABI_TOKENS = ABI_TOKENS.values.flatten()

    private fun repoCacheKey(ref: RepoRef): String =
        "${ref.host}:${ref.owner.lowercase()}/${ref.repo.lowercase()}"

    fun siblingsByRepo(apps: List<App>): Map<String, Set<String>> {
        val map = HashMap<String, MutableSet<String>>()
        for (app in apps) {
            val ref = parseRepo(app.sourceCode) ?: continue
            if (app.packageName.startsWith("custom:")) continue
            map.getOrPut(repoCacheKey(ref)) { HashSet() }.add(app.packageName)
        }
        return map
    }

    fun siblingsFor(siblings: Map<String, Set<String>>, sourceCode: String?): Set<String> {
        val ref = parseRepo(sourceCode) ?: return emptySet()
        return siblings[repoCacheKey(ref)].orEmpty()
    }

    fun cached(
        sourceCode: String?,
        packageName: String? = null,
        siblingPackages: Set<String> = emptySet(),
        abis: Array<String> = Build.SUPPORTED_ABIS,
        includePrereleases: Boolean = false,
        apkFilterRegex: String? = null,
        releaseTitleRegex: String? = null,
    ): ResolvedRelease? {
        val ref = parseRepo(sourceCode) ?: return null
        val raw = repoCache[repoCacheKey(ref)] ?: return null
        val primary = selectRelease(raw, packageName, siblingPackages, abis, includePrereleases, apkFilterRegex, releaseTitleRegex)
        if (primary.error == null && primary.versions.isNotEmpty()) return primary
        val pkg = packageName?.trim()?.takeIf { it.isNotEmpty() && !it.startsWith("custom:") } ?: return null
        return fdroidCache[pkg]
    }

    fun clearCache() {
        repoCache.clear()
        fdroidCache.clear()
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
        packageName: String? = null,
        siblingPackages: Set<String> = emptySet(),
        includePrereleases: Boolean = false,
        apkFilterRegex: String? = null,
        releaseTitleRegex: String? = null,
    ): ResolvedRelease = withContext(Dispatchers.IO) {
        val ref = parseRepo(sourceCode) ?: return@withContext ResolvedRelease(error = "Unsupported source URL")
        val key = repoCacheKey(ref)
        val existing = if (!forceRefresh) repoCache[key] else null
        val needFull = !forUpdateCheck || includePrereleases || !releaseTitleRegex.isNullOrBlank()
        val raw = if (existing != null && (!needFull || !existing.latestOnly)) {
            existing
        } else {
            val fetched = runCatching {
                when (ref.host) {
                    RepoHost.GITHUB -> {
                        val tok = githubToken.trim()
                        if (tok.isEmpty() && forUpdateCheck && !includePrereleases) {
                            fetchGitHubWeb(ref)
                        } else {
                            try {
                                fetchGitHub(ref, tok)
                            } catch (e: RateLimitException) {
                                fetchGitHubWeb(ref)
                            }
                        }
                    }
                    RepoHost.GITLAB -> fetchGitLab(ref)
                    RepoHost.CODEBERG -> fetchCodeberg(ref)
                }
            }.getOrElse { e ->
                return@withContext ResolvedRelease(error = e.message ?: "Failed to fetch releases")
            }
            if (fetched.releases.isNotEmpty()) {
                if (existing == null || !fetched.latestOnly || existing.latestOnly) {
                    repoCache[key] = fetched
                }
            }
            fetched
        }
        val primary = selectRelease(raw, packageName, siblingPackages, abis, includePrereleases, apkFilterRegex, releaseTitleRegex)
        if (primary.versions.isNotEmpty()) return@withContext primary
        val pkg = packageName?.trim()?.takeIf { it.isNotEmpty() && !it.startsWith("custom:") }
            ?: return@withContext primary
        resolveFdroidFallback(pkg, forceRefresh) ?: primary
    }

    private fun resolveFdroidFallback(packageName: String, forceRefresh: Boolean): ResolvedRelease? {
        if (!forceRefresh) fdroidCache[packageName]?.let { return it }
        val json = runCatching {
            httpGet("https://f-droid.org/api/v1/packages/${URLEncoder.encode(packageName, "UTF-8")}", emptyMap())
        }.getOrNull() ?: return null
        val arr = runCatching { JSONObject(json).optJSONArray("packages") }.getOrNull() ?: return null
        val versions = ArrayList<AppVersion>(arr.length())
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val vc = item.optInt("versionCode", 0)
            if (vc <= 0) continue
            val vn = item.optString("versionName", vc.toString()).ifBlank { vc.toString() }
            val apkName = "${packageName}_$vc.apk"
            val apkUrl = "https://f-droid.org/repo/$apkName"
            versions.add(
                AppVersion(
                    versionName = vn,
                    versionCode = vc,
                    apkUrl = apkUrl,
                    assets = listOf(ApkAsset(apkName, apkUrl, 0L)),
                ),
            )
        }
        if (versions.isEmpty()) return null
        return ResolvedRelease(versions = versions).also { fdroidCache[packageName] = it }
    }

    private fun fetchGitHubWeb(ref: RepoRef): RawRepoReleases {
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
        if (rawTag.isEmpty()) return RawRepoReleases(emptyList(), 0L, latestOnly = true, hostLabel = "GitHub")
        val decodedTag = runCatching { URLDecoder.decode(rawTag, "UTF-8") }.getOrDefault(rawTag)
        val assetsUrl = "https://github.com/${ref.owner}/${ref.repo}/releases/expanded_assets/$rawTag"
        val html = httpGet(assetsUrl, mapOf("Accept" to "text/html"))
        val apks = parseExpandedAssets(html)
        val releases = if (apks.isEmpty()) emptyList() else listOf(
            RawRelease(
                tag = decodedTag,
                name = decodedTag,
                notes = "",
                added = 0L,
                downloads = 0L,
                apks = apks,
            ),
        )
        return RawRepoReleases(releases, 0L, latestOnly = true, hostLabel = "GitHub")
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

    private fun fetchGitHub(ref: RepoRef, token: String): RawRepoReleases {
        val apiUrl = "https://api.github.com/repos/${ref.owner}/${ref.repo}/releases?per_page=30"
        val headers = buildMap {
            put("Accept", "application/vnd.github+json")
            if (token.isNotEmpty()) put("Authorization", "Bearer $token")
        }
        val body = httpGet(apiUrl, headers)
        val arr = JSONArray(body)
        var repoDownloads = 0L
        val releases = buildList {
            for (i in 0 until arr.length()) {
                val rel = arr.getJSONObject(i)
                if (rel.optBoolean("draft", false)) continue
                val prerelease = rel.optBoolean("prerelease", false)
                val name = rel.optString("name")
                val tag = rel.optString("tag_name").ifBlank { name }
                val notes = rel.optString("body").trim()
                val added = parseIsoMs(rel.optString("published_at").ifBlank { rel.optString("created_at") })
                val assetsJson = rel.optJSONArray("assets") ?: continue
                var relDownloads = 0L
                val apks = buildList {
                    for (j in 0 until assetsJson.length()) {
                        val a = assetsJson.getJSONObject(j)
                        relDownloads += a.optLong("download_count", 0L)
                        val assetName = a.optString("name")
                        val url = a.optString("browser_download_url")
                        val size = a.optLong("size", 0L)
                        if (assetName.endsWith(".apk", ignoreCase = true) && url.isNotEmpty()) {
                            add(ApkAsset(assetName, url, size))
                        }
                    }
                }
                repoDownloads += relDownloads
                if (apks.isEmpty()) continue
                add(
                    RawRelease(
                        tag = tag,
                        name = name,
                        notes = notes,
                        added = added,
                        downloads = relDownloads,
                        apks = apks,
                        prerelease = prerelease,
                    ),
                )
            }
        }
        return RawRepoReleases(releases = releases, totalDownloads = repoDownloads, hostLabel = "GitHub")
    }

    private fun fetchCodeberg(ref: RepoRef): RawRepoReleases {
        val apiUrl = "https://codeberg.org/api/v1/repos/${ref.owner}/${ref.repo}/releases?limit=30"
        val body = httpGet(apiUrl, mapOf("Accept" to "application/json"))
        val arr = JSONArray(body)
        var repoDownloads = 0L
        val releases = buildList {
            for (i in 0 until arr.length()) {
                val rel = arr.getJSONObject(i)
                if (rel.optBoolean("draft", false)) continue
                val prerelease = rel.optBoolean("prerelease", false)
                val name = rel.optString("name")
                val tag = rel.optString("tag_name").ifBlank { name }
                val notes = rel.optString("body").trim()
                val added = parseIsoMs(rel.optString("published_at").ifBlank { rel.optString("created_at") })
                val assetsJson = rel.optJSONArray("assets") ?: continue
                var relDownloads = 0L
                val apks = buildList {
                    for (j in 0 until assetsJson.length()) {
                        val a = assetsJson.getJSONObject(j)
                        relDownloads += a.optLong("download_count", 0L)
                        val assetName = a.optString("name")
                        val url = a.optString("browser_download_url")
                        val size = a.optLong("size", 0L)
                        if (assetName.endsWith(".apk", ignoreCase = true) && url.isNotEmpty()) {
                            add(ApkAsset(assetName, url, size))
                        }
                    }
                }
                repoDownloads += relDownloads
                if (apks.isEmpty()) continue
                add(
                    RawRelease(
                        tag = tag,
                        name = name,
                        notes = notes,
                        added = added,
                        downloads = relDownloads,
                        apks = apks,
                        prerelease = prerelease,
                    ),
                )
            }
        }
        return RawRepoReleases(releases = releases, totalDownloads = repoDownloads, hostLabel = "Codeberg")
    }

    private fun fetchGitLab(ref: RepoRef): RawRepoReleases {
        val encoded = URLEncoder.encode(ref.fullName, "UTF-8")
        val apiUrl = "https://gitlab.com/api/v4/projects/$encoded/releases?per_page=10"
        val body = httpGet(apiUrl, mapOf("Accept" to "application/json"))
        val arr = JSONArray(body)
        val releases = buildList {
            for (i in 0 until arr.length()) {
                val rel = arr.getJSONObject(i)
                val name = rel.optString("name")
                val tag = rel.optString("tag_name").ifBlank { name }
                val notes = rel.optString("description").trim()
                val added = parseIsoMs(rel.optString("released_at").ifBlank { rel.optString("created_at") })
                val links = rel.optJSONObject("assets")?.optJSONArray("links") ?: continue
                val apks = buildList {
                    for (j in 0 until links.length()) {
                        val l = links.getJSONObject(j)
                        val assetName = l.optString("name")
                        val url = l.optString("direct_asset_url").ifBlank { l.optString("url") }
                        if ((assetName.endsWith(".apk", true) || url.substringBefore('?').endsWith(".apk", true)) && url.isNotEmpty()) {
                            add(ApkAsset(assetName.ifBlank { url.substringAfterLast('/') }, url, 0L))
                        }
                    }
                }
                if (apks.isEmpty()) continue
                add(RawRelease(tag = tag, name = name, notes = notes, added = added, downloads = 0L, apks = apks))
            }
        }
        return RawRepoReleases(releases = releases, totalDownloads = 0L, hostLabel = "GitLab")
    }

    private fun selectRelease(
        raw: RawRepoReleases,
        packageName: String?,
        siblingPackages: Set<String>,
        abis: Array<String>,
        includePrereleases: Boolean = false,
        apkFilterRegex: String? = null,
        releaseTitleRegex: String? = null,
    ): ResolvedRelease {
        if (raw.releases.isEmpty()) {
            return ResolvedRelease(totalDownloads = raw.totalDownloads, error = "No APK releases found on ${raw.hostLabel}")
        }
        val channelReleases = if (includePrereleases) raw.releases else raw.releases.filterNot { it.prerelease }
        if (channelReleases.isEmpty()) {
            return ResolvedRelease(totalDownloads = raw.totalDownloads, error = "No stable APK releases found on ${raw.hostLabel}")
        }
        val titleRegex = releaseTitleRegex?.trim()?.takeIf { it.isNotEmpty() }?.let {
            runCatching { Regex(it, RegexOption.IGNORE_CASE) }.getOrNull()
        }
        val titleReleases = if (titleRegex != null) {
            channelReleases.filter { rel ->
                val title = rel.name.trim().ifEmpty { rel.tag.trim() }
                titleRegex.containsMatchIn(title)
            }
        } else {
            channelReleases
        }
        if (titleReleases.isEmpty()) {
            return ResolvedRelease(totalDownloads = raw.totalDownloads, error = "No release title matched filter on ${raw.hostLabel}")
        }
        val filterRegex = apkFilterRegex?.trim()?.takeIf { it.isNotEmpty() }?.let {
            runCatching { Regex(it, RegexOption.IGNORE_CASE) }.getOrNull()
        }
        val pkg = packageName?.trim()?.lowercase()?.takeIf { it.isNotEmpty() && !it.startsWith("custom:") }
        val siblings = siblingPackages
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() && !it.startsWith("custom:") && it != pkg }
            .toSet()

        val idScoped = if (pkg != null && titleReleases.any { pkg in "${it.tag} ${it.name}".lowercase() }) {
            titleReleases.filter { rel ->
                val hay = "${rel.tag} ${rel.name}".lowercase()
                pkg in hay || !PKG_ID_REGEX.containsMatchIn(hay)
            }
        } else {
            titleReleases
        }

        val myTokens = if (pkg != null) packageTokens(pkg) else emptySet()
        val sibTokens = siblings.flatMap(::packageTokens).toSet()
        val otherTokens = sibTokens - myTokens
        val strictMine = myTokens - sibTokens

        val scored = idScoped.mapNotNull { rel ->
            val candidates = if (filterRegex != null) {
                rel.apks.filter { filterRegex.containsMatchIn(it.name) }
            } else {
                rel.apks
            }
            val best = pickBestApk(candidates, abis, pkg, siblings) ?: return@mapNotNull null
            val releaseScore = if (pkg != null && siblings.isNotEmpty()) {
                matchScore("${rel.tag} ${rel.name} ${best.name}", pkg, siblings, myTokens, strictMine, otherTokens)
            } else {
                0
            }
            Triple(rel, best to candidates, releaseScore)
        }

        val filtered = when {
            scored.isEmpty() -> emptyList()
            siblings.isEmpty() || pkg == null -> scored
            scored.any { it.third > 0 } -> scored.filter { it.third > 0 }
            scored.any { it.third >= 0 } -> scored.filter { it.third >= 0 }
            else -> scored
        }

        val versions = filtered.map { (rel, pair, _) ->
            val (best, candidates) = pair
            AppVersion(
                versionName = rel.tag.removePrefix("v").removePrefix("V"),
                versionCode = 0,
                added = rel.added,
                apkUrl = best.url,
                size = best.size,
                downloads = rel.downloads,
                sha256 = "",
                whatsNew = rel.notes,
                prerelease = rel.prerelease,
                assets = candidates,
            )
        }
        return if (versions.isEmpty()) {
            val msg = if (filterRegex != null) "No APK matched filter on ${raw.hostLabel}" else "No APK releases found on ${raw.hostLabel}"
            ResolvedRelease(totalDownloads = raw.totalDownloads, error = msg)
        } else {
            ResolvedRelease(versions = versions, totalDownloads = raw.totalDownloads)
        }
    }

    private fun packageTokens(packageName: String): Set<String> =
        packageName.lowercase()
            .split(TOKEN_SPLIT_REGEX)
            .filter { it.length >= 2 && it !in BOILERPLATE_TOKENS }
            .toSet()

    private fun matchScore(
        text: String,
        packageName: String,
        siblings: Set<String>,
        myTokens: Set<String>,
        strictMine: Set<String>,
        otherTokens: Set<String>,
    ): Int {
        val lower = text.lowercase()
        var s = 0
        if (packageName in lower) {
            s += 20_000
        } else if (siblings.any { it in lower }) {
            s -= 15_000
        }
        val words = lower.split(TOKEN_SPLIT_REGEX).filter { it.isNotEmpty() }.toSet()
        for (t in strictMine) {
            if (t in words) s += 3_000
        }
        for (t in myTokens) {
            if (t !in strictMine && t in words) s += 1_500
        }
        for (t in otherTokens) {
            if (t in words) s -= 5_000
        }
        return s
    }

    fun pickBestApk(
        assets: List<ApkAsset>,
        abis: Array<String> = Build.SUPPORTED_ABIS,
        packageName: String? = null,
        siblingPackages: Set<String> = emptySet(),
    ): ApkAsset? {
        if (assets.isEmpty()) return null
        if (assets.size == 1) return assets.first()
        val pkg = packageName?.trim()?.lowercase()?.takeIf { it.isNotEmpty() && !it.startsWith("custom:") }
        val siblings = siblingPackages
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() && !it.startsWith("custom:") && it != pkg }
            .toSet()
        val myTokens = if (pkg != null) packageTokens(pkg) else emptySet()
        val sibTokens = siblings.flatMap(::packageTokens).toSet()
        val otherTokens = sibTokens - myTokens
        val strictMine = myTokens - sibTokens
        fun score(asset: ApkAsset): Int {
            val n = asset.name.lowercase()
            var s = 0
            if (pkg != null && siblings.isNotEmpty()) {
                s += matchScore(n, pkg, siblings, myTokens, strictMine, otherTokens)
            }
            if ("debug" in n || "unsigned" in n || "foss-debug" in n) s -= 500
            if ("fdroid" in n) s -= 10
            var matchedAbi = false
            abis.forEachIndexed { idx, abi ->
                val tokens = ABI_TOKENS[abi].orEmpty()
                if (tokens.any { it in n }) {
                    s += (1000 - idx * 100)
                    matchedAbi = true
                }
            }
            if (!matchedAbi) {
                if ("universal" in n || "all" in n || "noarch" in n) {
                    s += 400
                } else if (ALL_KNOWN_ABI_TOKENS.none { it in n }) {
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
        val (instCore, instSuffix) = parseVersion(installedVersion) ?: return false
        val (upCore, upSuffix) = parseVersion(upstreamVersion) ?: return false
        val coreCmp = compareParts(instCore, upCore)
        if (coreCmp != 0) return coreCmp < 0
        return when {
            upSuffix == null -> instSuffix != null
            instSuffix == null -> false
            else -> compareParts(instSuffix, upSuffix) < 0
        }
    }

    private fun compareParts(a: List<Int>, b: List<Int>): Int {
        val len = maxOf(a.size, b.size)
        for (i in 0 until len) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    private fun parseNums(s: String): List<Int> {
        val cleaned = CLEAN_NUMS_REGEX.replace(s, "")
        return DIGITS_REGEX.findAll(cleaned).mapNotNull { it.value.toIntOrNull() }.toList()
    }

    private fun parseVersion(raw: String?): Pair<List<Int>, List<Int>?>? {
        val base = raw?.trim()?.substringBefore('+')?.trim() ?: return null
        val firstDigit = base.indexOfFirst { it.isDigit() }
        if (firstDigit < 0) return null
        val stripped = base.substring(firstDigit)
        val dashIdx = stripped.indexOf('-')
        if (dashIdx < 0) {
            val nums = parseNums(stripped).takeIf { it.isNotEmpty() } ?: return null
            return nums to null
        }
        val coreNums = parseNums(stripped.substring(0, dashIdx))
        if (coreNums.isEmpty()) return null
        return coreNums to parseNums(stripped.substring(dashIdx + 1))
    }

    private class RateLimitException(message: String) : RuntimeException(message)

    private fun httpGet(url: String, headers: Map<String, String>): String {
        val dir = httpCacheDir
        val key = if (dir != null) {
            MessageDigest.getInstance("SHA-256").digest(url.toByteArray()).joinToString("") { "%02x".format(it) }
        } else {
            null
        }
        val bodyFile = if (dir != null && key != null) File(dir, "$key.body") else null
        val etagFile = if (dir != null && key != null) File(dir, "$key.etag") else null
        val cachedEtag = if (bodyFile?.isFile == true && etagFile?.isFile == true) {
            runCatching { etagFile.readText().trim() }.getOrNull()?.takeIf { it.isNotEmpty() }
        } else {
            null
        }
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", "Hume/1.0")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
            if (cachedEtag != null) setRequestProperty("If-None-Match", cachedEtag)
        }
        val code = conn.responseCode
        if (code == 304 && bodyFile != null) {
            runCatching { conn.errorStream?.close() }
            conn.disconnect()
            return bodyFile.readText()
        }
        if (code == 403 || code == 429) {
            runCatching { conn.errorStream?.close() }
            conn.disconnect()
            throw RateLimitException("Rate limited by host ($code)")
        }
        if (code !in 200..299) {
            runCatching { conn.errorStream?.close() }
            conn.disconnect()
            error("Host returned $code")
        }
        val text = conn.inputStream.bufferedReader().use { it.readText() }
        val newEtag = conn.getHeaderField("ETag")
        if (bodyFile != null && etagFile != null && !newEtag.isNullOrBlank()) {
            runCatching {
                bodyFile.writeText(text)
                etagFile.writeText(newEtag)
            }
        }
        return text
    }

    private fun parseIsoMs(iso: String): Long {
        if (iso.isBlank()) return 0L
        return runCatching { ISO_DATE_FORMAT.get()?.parse(iso.take(19))?.time ?: 0L }.getOrDefault(0L)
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

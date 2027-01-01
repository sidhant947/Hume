package com.sidhant.hume.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.util.JsonReader
import android.util.JsonToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

data class AntiFeature(val key: String, val reason: String)

data class AppVersion(
    val versionName: String,
    val versionCode: Int = 0,
    val added: Long = 0L,
    val apkUrl: String,
    val size: Long = 0L,
    val downloads: Long = 0L,
    val sha256: String = "",
    val whatsNew: String = "",
    val minSdk: Int? = null,
    val targetSdk: Int? = null,
    val nativeCode: List<String> = emptyList(),
    val permissions: List<String> = emptyList(),
    val antiFeatures: List<AntiFeature> = emptyList(),
    val prerelease: Boolean = false,
    val assets: List<ApkAsset> = emptyList(),
)

data class App(
    val packageName: String,
    val name: String,
    val summary: String,
    val description: String,
    val iconUrl: String?,
    val featureGraphicUrl: String?,
    val license: String,
    val categories: List<String>,
    val sourceCode: String?,
    val website: String?,
    val issueTracker: String?,
    val changelog: String? = null,
    val translation: String? = null,
    val donation: List<String> = emptyList(),
    val authorName: String?,
    val authorEmail: String? = null,
    val authorWebsite: String? = null,
    val added: Long,
    val lastUpdated: Long,
    val screenshots: List<String>,
    val aiAssisted: Boolean = false,
    val versions: List<AppVersion> = emptyList(),
) {
    val latest: AppVersion? get() = versions.firstOrNull()
}

fun App.bestVersion(sdk: Int = Build.VERSION.SDK_INT, abis: Array<String> = Build.SUPPORTED_ABIS): AppVersion? {
    fun rank(v: AppVersion): Int = when {
        v.nativeCode.isEmpty() -> 1000
        else -> abis.indexOfFirst { it in v.nativeCode }.takeIf { it >= 0 } ?: -1
    }
    return versions
        .filter { (it.minSdk ?: 1) <= sdk && rank(it) >= 0 }
        .maxWithOrNull(compareBy<AppVersion> { it.versionCode }.thenByDescending { rank(it) })
}

data class AppReview(
    val author: String,
    val rating: Int,
    val text: String,
    val updated: Long,
)

data class AppRatingSummary(
    val avg: Double,
    val count: Int,
    val reviews: List<AppReview>,
)

@Volatile
private var memoryCatalog: List<App>? = null

@Volatile
private var memoryReviews: Map<String, AppRatingSummary>? = null

private const val CATALOG_URL = "https://cdn.jsdelivr.net/gh/sidhant947/Hume@main/catalog.json"
private const val REVIEWS_URL = "https://cdn.jsdelivr.net/gh/sidhant947/Hume@main/reviews.json"

private fun parseCatalogStream(stream: InputStream): List<App> =
    JsonReader(InputStreamReader(stream.buffered(32 * 1024), Charsets.UTF_8)).use { reader ->
        val list = ArrayList<App>(2048)
        reader.beginArray()
        while (reader.hasNext()) {
            readCatalogApp(reader)?.let(list::add)
        }
        reader.endArray()
        list
    }

suspend fun loadCatalog(context: Context): List<App> = withContext(Dispatchers.IO) {
    memoryCatalog?.let { return@withContext it }
    val localFile = File(context.filesDir, "catalog.json")
    val apps = if (localFile.exists() && localFile.length() > 0) {
        runCatching { localFile.inputStream().use(::parseCatalogStream) }.getOrNull()
    } else {
        null
    } ?: runCatching { context.assets.open("catalog.json").use(::parseCatalogStream) }.getOrDefault(emptyList())
    if (apps.isNotEmpty()) memoryCatalog = apps
    apps
}

private fun fetchIfModified(
    url: String,
    filesDir: File,
    fileName: String,
    etagKey: String,
    prefs: SharedPreferences,
): File? {
    val etag = prefs.getString(etagKey, null)
    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 8_000
        readTimeout = 20_000
        setRequestProperty("User-Agent", "Hume/1.0")
        setRequestProperty("Accept-Encoding", "gzip")
        if (!etag.isNullOrEmpty()) setRequestProperty("If-None-Match", etag)
    }
    val code = conn.responseCode
    if (code == 304 || code !in 200..299) {
        runCatching { conn.errorStream?.close() }
        if (code != 304) conn.disconnect()
        return null
    }
    val tmp = File(filesDir, "$fileName.tmp")
    val dest = File(filesDir, fileName)
    val rawStream = conn.inputStream
    val stream = if (conn.getHeaderField("Content-Encoding")?.equals("gzip", ignoreCase = true) == true) {
        GZIPInputStream(rawStream)
    } else {
        rawStream
    }
    stream.use { input ->
        tmp.outputStream().use { out -> input.copyTo(out) }
    }
    if (!tmp.renameTo(dest)) {
        tmp.copyTo(dest, overwrite = true)
        tmp.delete()
    }
    conn.getHeaderField("ETag")?.let { prefs.edit().putString(etagKey, it).apply() }
    return dest
}

suspend fun refreshCatalog(filesDir: File, prefs: SharedPreferences): List<App>? = withContext(Dispatchers.IO) {
    runCatching {
        val dest = fetchIfModified(CATALOG_URL, filesDir, "catalog.json", "catalog_etag", prefs) ?: return@withContext null
        val parsed = dest.inputStream().use(::parseCatalogStream)
        if (parsed.isEmpty()) return@withContext null
        memoryCatalog = parsed
        parsed
    }.getOrNull()
}

suspend fun loadReviews(context: Context): Map<String, AppRatingSummary> = withContext(Dispatchers.IO) {
    memoryReviews?.let { return@withContext it }
    val localFile = File(context.filesDir, "reviews.json")
    val reviews = if (localFile.exists() && localFile.length() > 0) {
        runCatching { localFile.inputStream().use(::parseReviewsStream) }.getOrDefault(emptyMap())
    } else {
        emptyMap()
    }
    if (reviews.isNotEmpty()) memoryReviews = reviews
    reviews
}

suspend fun refreshReviews(filesDir: File, prefs: SharedPreferences): Map<String, AppRatingSummary>? = withContext(Dispatchers.IO) {
    runCatching {
        val dest = fetchIfModified(REVIEWS_URL, filesDir, "reviews.json", "reviews_etag", prefs) ?: return@withContext null
        val parsed = dest.inputStream().use(::parseReviewsStream)
        memoryReviews = parsed
        parsed
    }.getOrNull()
}

private fun readCatalogApp(reader: JsonReader): App? {
    var packageName = ""
    var name = ""
    var summary = ""
    var description = ""
    var iconUrl: String? = null
    var featureGraphicUrl: String? = null
    var license = ""
    var categories: List<String> = emptyList()
    var sourceCode: String? = null
    var website: String? = null
    var issueTracker: String? = null
    var authorName: String? = null
    var added = 0L
    var lastUpdated = 0L
    var screenshots: List<String> = emptyList()
    var aiAssisted = false

    reader.beginObject()
    while (reader.hasNext()) {
        when (reader.nextName()) {
            "packageName" -> packageName = reader.nextStringOrNull().orEmpty()
            "name" -> name = reader.nextStringOrNull().orEmpty()
            "summary" -> summary = reader.nextStringOrNull().orEmpty()
            "description" -> description = reader.nextStringOrNull().orEmpty()
            "iconUrl" -> iconUrl = reader.nextStringOrNull()
            "featureGraphicUrl" -> featureGraphicUrl = reader.nextStringOrNull()
            "license" -> license = reader.nextStringOrNull().orEmpty()
            "categories" -> categories = reader.readStringArray()
            "sourceCode" -> sourceCode = reader.nextStringOrNull()
            "website" -> website = reader.nextStringOrNull()
            "issueTracker" -> issueTracker = reader.nextStringOrNull()
            "authorName" -> authorName = reader.nextStringOrNull()
            "added" -> added = reader.nextLongOrZero()
            "lastUpdated" -> lastUpdated = reader.nextLongOrZero()
            "screenshots" -> screenshots = reader.readStringArray()
            "aiAssisted" -> aiAssisted = reader.nextBooleanOrFalse()
            else -> reader.skipValue()
        }
    }
    reader.endObject()
    if (packageName.isEmpty() || name.isEmpty()) return null
    return App(
        packageName = packageName,
        name = name,
        summary = summary,
        description = description,
        iconUrl = iconUrl,
        featureGraphicUrl = featureGraphicUrl,
        license = license,
        categories = categories,
        sourceCode = sourceCode,
        website = website,
        issueTracker = issueTracker,
        authorName = authorName,
        added = added,
        lastUpdated = lastUpdated,
        screenshots = screenshots,
        aiAssisted = aiAssisted,
    )
}

private fun JsonReader.nextStringOrNull(): String? =
    if (peek() == JsonToken.NULL) {
        nextNull()
        null
    } else {
        nextString()
    }

private fun JsonReader.nextLongOrZero(): Long =
    if (peek() == JsonToken.NULL) {
        nextNull()
        0L
    } else {
        nextLong()
    }

private fun JsonReader.nextBooleanOrFalse(): Boolean =
    if (peek() == JsonToken.NULL) {
        nextNull()
        false
    } else {
        runCatching { nextBoolean() }.getOrDefault(false)
    }

private fun JsonReader.readStringArray(): List<String> {
    if (peek() == JsonToken.NULL) {
        nextNull()
        return emptyList()
    }
    val list = ArrayList<String>()
    beginArray()
    while (hasNext()) {
        nextStringOrNull()?.let(list::add)
    }
    endArray()
    return list
}

private fun parseReviewsStream(stream: InputStream): Map<String, AppRatingSummary> =
    JsonReader(InputStreamReader(stream.buffered(32 * 1024), Charsets.UTF_8)).use { reader ->
        val map = HashMap<String, AppRatingSummary>()
        reader.beginObject()
        while (reader.hasNext()) {
            val pkg = reader.nextName()
            map[pkg] = readRatingSummary(reader)
        }
        reader.endObject()
        map
    }

private fun readRatingSummary(reader: JsonReader): AppRatingSummary {
    var avg = 0.0
    var count = 0
    val reviews = ArrayList<AppReview>()
    reader.beginObject()
    while (reader.hasNext()) {
        when (reader.nextName()) {
            "avg" -> avg = reader.nextDouble()
            "count" -> count = reader.nextInt()
            "reviews" -> {
                reader.beginArray()
                while (reader.hasNext()) {
                    readAppReview(reader)?.let(reviews::add)
                }
                reader.endArray()
            }
            else -> reader.skipValue()
        }
    }
    reader.endObject()
    return AppRatingSummary(avg = avg, count = count, reviews = reviews)
}

private fun readAppReview(reader: JsonReader): AppReview? {
    var author = ""
    var rating = 0
    var text = ""
    var updated = 0L
    reader.beginObject()
    while (reader.hasNext()) {
        when (reader.nextName()) {
            "author" -> author = reader.nextStringOrNull().orEmpty()
            "rating" -> rating = reader.nextInt()
            "text" -> text = reader.nextStringOrNull().orEmpty()
            "updated" -> updated = reader.nextLongOrZero()
            else -> reader.skipValue()
        }
    }
    reader.endObject()
    return if (author.isNotEmpty() && rating in 1..5) AppReview(author, rating, text, updated) else null
}

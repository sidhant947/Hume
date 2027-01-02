package com.sidhant.hume.data

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class HumeBackupData(
    val themeMode: String,
    val reduceBlur: Boolean = false,
    val autoDeleteApk: Boolean,
    val includePrereleases: Boolean,
    val installMethod: String,
    val bgCheckEnabled: Boolean,
    val bgCheckWifiOnly: Boolean,
    val bgCheckHours: Int,
    val bgAutoUpdate: Boolean,
    val favorites: Set<String>,
    val hiddenApps: Set<String> = emptySet(),
    val customRepos: List<App>,
    val ignoredUpdates: Map<String, String>,
    val pinnedVersions: Map<String, String>,
    val apkFilters: Map<String, String>,
    val releaseTitleFilters: Map<String, String> = emptyMap(),
    val prereleaseApps: Set<String>,
    val pinnedCerts: Map<String, String>,
)

object HumePrefs {
    const val PREFS_NAME = "hume"

    fun loadCustomRepos(prefs: SharedPreferences): List<App> {
        val jsonRaw = prefs.getString("custom_repos_json", "").orEmpty()
        if (jsonRaw.isNotBlank()) {
            return runCatching {
                parseCustomReposArray(JSONArray(jsonRaw))
            }.getOrDefault(emptyList())
        }
        val raw = prefs.getString("custom_repos", "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.lines().mapNotNull { line ->
            val ref = SourceResolver.parseRepo(line) ?: return@mapNotNull null
            App(
                packageName = "custom:${ref.host.name.lowercase()}:${ref.fullName}",
                name = ref.repo,
                summary = "${ref.host.label} · ${ref.fullName}",
                description = "",
                iconUrl = null,
                featureGraphicUrl = null,
                license = "",
                categories = listOf("Tools"),
                sourceCode = ref.webUrl,
                website = ref.webUrl,
                issueTracker = null,
                authorName = ref.owner,
                added = 0L,
                lastUpdated = 0L,
                screenshots = emptyList(),
            )
        }
    }

    private fun parseCustomReposArray(arr: JSONArray): List<App> =
        (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val sourceCode = obj.optString("sourceCode").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val ref = SourceResolver.parseRepo(sourceCode)
            val pkg = obj.optString("packageName").takeIf { it.isNotBlank() }
                ?: ref?.let { "custom:${it.host.name.lowercase()}:${it.fullName}" }
                ?: return@mapNotNull null
            App(
                packageName = pkg,
                name = obj.optString("name").takeIf { it.isNotBlank() } ?: ref?.repo ?: pkg,
                summary = obj.optString("summary").takeIf { it.isNotBlank() }
                    ?: ref?.let { "${it.host.label} · ${it.fullName}" }.orEmpty(),
                description = obj.optString("description"),
                iconUrl = obj.optString("iconUrl").takeIf { it.isNotBlank() },
                featureGraphicUrl = obj.optString("featureGraphicUrl").takeIf { it.isNotBlank() },
                license = "",
                categories = listOf("Tools"),
                sourceCode = sourceCode,
                website = sourceCode,
                issueTracker = null,
                authorName = obj.optString("authorName").takeIf { it.isNotBlank() } ?: ref?.owner,
                added = obj.optLong("added", 0L),
                lastUpdated = obj.optLong("lastUpdated", 0L),
                screenshots = emptyList(),
            )
        }

    private fun customReposToJson(apps: List<App>): JSONArray {
        val arr = JSONArray()
        apps.forEach { app ->
            val sourceCode = app.sourceCode ?: return@forEach
            arr.put(
                JSONObject().apply {
                    put("packageName", app.packageName)
                    put("name", app.name)
                    put("summary", app.summary)
                    put("description", app.description)
                    put("iconUrl", app.iconUrl.orEmpty())
                    put("featureGraphicUrl", app.featureGraphicUrl.orEmpty())
                    put("sourceCode", sourceCode)
                    put("authorName", app.authorName.orEmpty())
                    put("added", app.added)
                    put("lastUpdated", app.lastUpdated)
                },
            )
        }
        return arr
    }

    fun saveCustomRepos(prefs: SharedPreferences, apps: List<App>) {
        prefs.edit()
            .putString("custom_repos_json", customReposToJson(apps).toString())
            .putString("custom_repos", apps.mapNotNull { it.sourceCode }.joinToString("\n"))
            .apply()
    }

    fun loadIgnoredUpdates(prefs: SharedPreferences): Map<String, String> {
        val raw = prefs.getString("ignored_updates", "").orEmpty()
        if (raw.isBlank()) return emptyMap()
        return raw.lines().mapNotNull { line ->
            val idx = line.indexOf('|')
            if (idx <= 0 || idx >= line.lastIndex) null
            else line.substring(0, idx) to line.substring(idx + 1)
        }.toMap()
    }

    fun saveIgnoredUpdates(prefs: SharedPreferences, map: Map<String, String>) {
        prefs.edit().putString("ignored_updates", map.entries.joinToString("\n") { "${it.key}|${it.value}" }).apply()
    }

    fun loadStringMap(prefs: SharedPreferences, key: String): Map<String, String> {
        val raw = prefs.getString(key, "").orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val map = LinkedHashMap<String, String>()
            obj.keys().forEach { k ->
                val v = obj.optString(k)
                if (k.isNotBlank() && v.isNotBlank()) map[k] = v
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun saveStringMap(prefs: SharedPreferences, key: String, map: Map<String, String>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank()) obj.put(k, v) }
        prefs.edit().putString(key, obj.toString()).apply()
    }

    fun loadPinnedVersions(prefs: SharedPreferences): Map<String, String> =
        loadStringMap(prefs, "pinned_versions")

    fun savePinnedVersions(prefs: SharedPreferences, map: Map<String, String>) =
        saveStringMap(prefs, "pinned_versions", map)

    fun loadApkFilters(prefs: SharedPreferences): Map<String, String> =
        loadStringMap(prefs, "apk_filters")

    fun saveApkFilters(prefs: SharedPreferences, map: Map<String, String>) =
        saveStringMap(prefs, "apk_filters", map)

    fun loadReleaseTitleFilters(prefs: SharedPreferences): Map<String, String> =
        loadStringMap(prefs, "release_title_filters")

    fun saveReleaseTitleFilters(prefs: SharedPreferences, map: Map<String, String>) =
        saveStringMap(prefs, "release_title_filters", map)

    fun loadPinnedCerts(prefs: SharedPreferences): Map<String, String> =
        loadStringMap(prefs, "pinned_certs")

    fun savePinnedCerts(prefs: SharedPreferences, map: Map<String, String>) =
        saveStringMap(prefs, "pinned_certs", map)

    fun loadPrereleaseApps(prefs: SharedPreferences): Set<String> =
        prefs.getStringSet("prerelease_apps", emptySet())?.toSet().orEmpty()

    fun savePrereleaseApps(prefs: SharedPreferences, set: Set<String>) {
        prefs.edit().putStringSet("prerelease_apps", set).apply()
    }

    fun loadBackup(prefs: SharedPreferences): HumeBackupData = HumeBackupData(
        themeMode = prefs.getString("theme", "system") ?: "system",
        reduceBlur = prefs.getBoolean("reduce_blur", false),
        autoDeleteApk = prefs.getBoolean("auto_delete_apk", true),
        includePrereleases = prefs.getBoolean("include_prereleases", false),
        installMethod = prefs.getString("install_method", "standard") ?: "standard",
        bgCheckEnabled = prefs.getBoolean("bg_check_enabled", false),
        bgCheckWifiOnly = prefs.getBoolean("bg_check_wifi_only", true),
        bgCheckHours = prefs.getInt("bg_check_hours", 12).takeIf { it in setOf(6, 12, 24) } ?: 12,
        bgAutoUpdate = prefs.getBoolean("bg_auto_update", false),
        favorites = prefs.getStringSet("favorites", emptySet())?.toSet().orEmpty(),
        hiddenApps = prefs.getStringSet("hidden_apps", emptySet())?.toSet().orEmpty(),
        customRepos = loadCustomRepos(prefs),
        ignoredUpdates = loadIgnoredUpdates(prefs),
        pinnedVersions = loadPinnedVersions(prefs),
        apkFilters = loadApkFilters(prefs),
        releaseTitleFilters = loadReleaseTitleFilters(prefs),
        prereleaseApps = loadPrereleaseApps(prefs),
        pinnedCerts = loadPinnedCerts(prefs),
    )

    fun exportBackupJson(prefs: SharedPreferences): String {
        val data = loadBackup(prefs)
        return JSONObject().apply {
            put("version", 1)
            put("themeMode", data.themeMode)
            put("reduceBlur", data.reduceBlur)
            put("autoDeleteApk", data.autoDeleteApk)
            put("includePrereleases", data.includePrereleases)
            put("installMethod", data.installMethod)
            put("bgCheckEnabled", data.bgCheckEnabled)
            put("bgCheckWifiOnly", data.bgCheckWifiOnly)
            put("bgCheckHours", data.bgCheckHours)
            put("bgAutoUpdate", data.bgAutoUpdate)
            put("favorites", JSONArray(data.favorites.toList()))
            put("hiddenApps", JSONArray(data.hiddenApps.toList()))
            put("customRepos", customReposToJson(data.customRepos))
            put("ignoredUpdates", JSONObject(data.ignoredUpdates))
            put("pinnedVersions", JSONObject(data.pinnedVersions))
            put("apkFilters", JSONObject(data.apkFilters))
            put("releaseTitleFilters", JSONObject(data.releaseTitleFilters))
            put("prereleaseApps", JSONArray(data.prereleaseApps.toList()))
            put("pinnedCerts", JSONObject(data.pinnedCerts))
        }.toString(2)
    }

    fun importBackupJson(prefs: SharedPreferences, rawJson: String): Result<HumeBackupData> = runCatching {
        val obj = JSONObject(rawJson)
        val theme = obj.optString("themeMode", prefs.getString("theme", "system") ?: "system")
            .let { if (it == "amoled") "dark" else it }
            .takeIf { it in setOf("system", "light", "dark") } ?: "system"
        val reduceBlur = obj.optBoolean("reduceBlur", prefs.getBoolean("reduce_blur", false))
        val autoDelete = obj.optBoolean("autoDeleteApk", prefs.getBoolean("auto_delete_apk", true))
        val includePre = obj.optBoolean("includePrereleases", prefs.getBoolean("include_prereleases", false))
        val installMethod = obj.optString("installMethod", prefs.getString("install_method", "standard") ?: "standard")
            .takeIf { it in setOf("standard", "shizuku", "root") } ?: "standard"
        val bgEnabled = obj.optBoolean("bgCheckEnabled", prefs.getBoolean("bg_check_enabled", false))
        val bgWifiOnly = obj.optBoolean("bgCheckWifiOnly", prefs.getBoolean("bg_check_wifi_only", true))
        val bgHours = obj.optInt("bgCheckHours", prefs.getInt("bg_check_hours", 12))
            .takeIf { it in setOf(6, 12, 24) } ?: 12
        val bgAutoUpdate = obj.optBoolean("bgAutoUpdate", prefs.getBoolean("bg_auto_update", false))

        fun readStringSet(key: String, fallback: Set<String>): Set<String> {
            val arr = obj.optJSONArray(key) ?: return fallback
            return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }.toSet()
        }

        fun readMap(key: String, fallback: Map<String, String>): Map<String, String> {
            val m = obj.optJSONObject(key) ?: return fallback
            val out = LinkedHashMap<String, String>()
            m.keys().forEach { k ->
                val v = m.optString(k)
                if (k.isNotBlank() && v.isNotBlank()) out[k] = v
            }
            return out
        }

        val favorites = readStringSet("favorites", prefs.getStringSet("favorites", emptySet())?.toSet().orEmpty())
        val hiddenApps = readStringSet("hiddenApps", prefs.getStringSet("hidden_apps", emptySet())?.toSet().orEmpty())
        val customRepos = obj.optJSONArray("customRepos")?.let(::parseCustomReposArray) ?: loadCustomRepos(prefs)
        val ignoredUpdates = readMap("ignoredUpdates", loadIgnoredUpdates(prefs))
        val pinnedVersions = readMap("pinnedVersions", loadPinnedVersions(prefs))
        val apkFilters = readMap("apkFilters", loadApkFilters(prefs))
        val releaseTitleFilters = readMap("releaseTitleFilters", loadReleaseTitleFilters(prefs))
        val prereleaseApps = readStringSet("prereleaseApps", loadPrereleaseApps(prefs))
        val pinnedCerts = readMap("pinnedCerts", loadPinnedCerts(prefs))
            .mapValues { (_, v) -> ApkInspector.normalizeCertHash(v) }
            .filterValues { it.isNotBlank() }

        prefs.edit()
            .putString("theme", theme)
            .putBoolean("reduce_blur", reduceBlur)
            .putBoolean("auto_delete_apk", autoDelete)
            .putBoolean("include_prereleases", includePre)
            .putString("install_method", installMethod)
            .putBoolean("bg_check_enabled", bgEnabled)
            .putBoolean("bg_check_wifi_only", bgWifiOnly)
            .putInt("bg_check_hours", bgHours)
            .putBoolean("bg_auto_update", bgAutoUpdate)
            .putStringSet("favorites", favorites)
            .putStringSet("hidden_apps", hiddenApps)
            .putStringSet("prerelease_apps", prereleaseApps)
            .apply()
        saveCustomRepos(prefs, customRepos)
        saveIgnoredUpdates(prefs, ignoredUpdates)
        savePinnedVersions(prefs, pinnedVersions)
        saveApkFilters(prefs, apkFilters)
        saveReleaseTitleFilters(prefs, releaseTitleFilters)
        savePinnedCerts(prefs, pinnedCerts)

        HumeBackupData(
            themeMode = theme,
            reduceBlur = reduceBlur,
            autoDeleteApk = autoDelete,
            includePrereleases = includePre,
            installMethod = installMethod,
            bgCheckEnabled = bgEnabled,
            bgCheckWifiOnly = bgWifiOnly,
            bgCheckHours = bgHours,
            bgAutoUpdate = bgAutoUpdate,
            favorites = favorites,
            hiddenApps = hiddenApps,
            customRepos = customRepos,
            ignoredUpdates = ignoredUpdates,
            pinnedVersions = pinnedVersions,
            apkFilters = apkFilters,
            releaseTitleFilters = releaseTitleFilters,
            prereleaseApps = prereleaseApps,
            pinnedCerts = pinnedCerts,
        )
    }

    fun saveCachedUpdates(prefs: SharedPreferences, updates: List<Pair<String, AppVersion>>) {
        val arr = JSONArray()
        updates.forEach { (pkg, v) ->
            arr.put(
                JSONObject().apply {
                    put("packageName", pkg)
                    put("versionName", v.versionName)
                    put("versionCode", v.versionCode)
                    put("added", v.added)
                    put("apkUrl", v.apkUrl)
                    put("size", v.size)
                    put("sha256", v.sha256)
                    put("whatsNew", v.whatsNew)
                    put("prerelease", v.prerelease)
                }
            )
        }
        prefs.edit().putString("cached_updates", arr.toString()).apply()
    }

    fun loadCachedUpdates(prefs: SharedPreferences): Map<String, AppVersion> {
        val raw = prefs.getString("cached_updates", "").orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            val out = LinkedHashMap<String, AppVersion>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val pkg = obj.optString("packageName").takeIf { it.isNotBlank() } ?: continue
                val ver = obj.optString("versionName").takeIf { it.isNotBlank() } ?: continue
                val apkUrl = obj.optString("apkUrl").takeIf { it.isNotBlank() } ?: continue
                out[pkg] = AppVersion(
                    versionName = ver,
                    versionCode = obj.optInt("versionCode", 0),
                    added = obj.optLong("added", 0L),
                    apkUrl = apkUrl,
                    size = obj.optLong("size", 0L),
                    sha256 = obj.optString("sha256"),
                    whatsNew = obj.optString("whatsNew"),
                    prerelease = obj.optBoolean("prerelease", false),
                )
            }
            out
        }.getOrDefault(emptyMap())
    }
}

package com.sidhant.hume.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.zip.ZipFile

data class ApkNativeLib(
    val fileName: String,
    val abi: String,
    val sizeBytes: Long,
    val pageAlign: Long?,
)

data class ApkPermissionInfo(
    val rawName: String,
    val label: String,
    val isSensitive: Boolean,
    val isNewInUpdate: Boolean,
)

data class ApkComponentSummary(
    val label: String,
    val totalCount: Int,
    val exportedCount: Int,
)

data class ApkReport(
    val fileSizeBytes: Long,
    val apkSha256: String,
    val signerSha256: String?,
    val signatureMatchesInstalled: Boolean?,
    val isDebugSigned: Boolean,
    val minSdk: Int,
    val targetSdk: Int,
    val compileSdk: Int,
    val isDebuggable: Boolean,
    val isTestOnly: Boolean,
    val abis: List<String>,
    val compatibleWithDevice: Boolean,
    val nativeLibs: List<ApkNativeLib>,
    val is16KbAligned: Boolean?,
    val frameworks: List<String>,
    val dexCount: Int,
    val classCount: Int,
    val sizeBreakdown: List<Pair<String, Long>>,
    val trackers: List<Pair<String, String>>,
    val permissions: List<ApkPermissionInfo>,
    val components: List<ApkComponentSummary>,
) {
    val unaligned64BitLibs: List<ApkNativeLib>
        get() = nativeLibs.filter {
            (it.abi == "arm64-v8a" || it.abi == "x86_64") && it.pageAlign != null && it.pageAlign < 16_384L
        }
}

object ApkInspector {
    private const val PAGE_16K = 16_384L
    private const val MAX_DEX_BYTES = 80L * 1024 * 1024

    private val SPECIAL_PERMISSIONS = setOf(
        "android.permission.SYSTEM_ALERT_WINDOW",
        "android.permission.MANAGE_EXTERNAL_STORAGE",
        "android.permission.REQUEST_INSTALL_PACKAGES",
        "android.permission.QUERY_ALL_PACKAGES",
        "android.permission.PACKAGE_USAGE_STATS",
        "android.permission.WRITE_SETTINGS",
        "android.permission.BIND_DEVICE_ADMIN",
        "android.permission.SCHEDULE_EXACT_ALARM",
        "android.permission.USE_FULL_SCREEN_INTENT",
    )

    private val TRACKER_PREFIXES = listOf(
        Triple("com/google/firebase/analytics", "Firebase Analytics", "Analytics"),
        Triple("com/google/android/gms/analytics", "Google Analytics", "Analytics"),
        Triple("com/google/firebase/crashlytics", "Firebase Crashlytics", "Crash Reporting"),
        Triple("com/google/firebase/perf", "Firebase Performance", "Profiling"),
        Triple("com/google/android/gms/ads", "Google AdMob", "Advertising"),
        Triple("com/facebook/appevents", "Meta App Events", "Analytics"),
        Triple("com/facebook/ads", "Meta Audience Network", "Advertising"),
        Triple("com/appsflyer", "AppsFlyer", "Attribution"),
        Triple("com/adjust/sdk", "Adjust", "Attribution"),
        Triple("io/branch", "Branch", "Attribution"),
        Triple("com/amplitude", "Amplitude", "Analytics"),
        Triple("com/mixpanel", "Mixpanel", "Analytics"),
        Triple("io/sentry", "Sentry", "Crash Reporting"),
        Triple("com/bugsnag", "Bugsnag", "Crash Reporting"),
        Triple("com/onesignal", "OneSignal", "Notifications"),
        Triple("com/applovin", "AppLovin", "Advertising"),
        Triple("com/unity3d/ads", "Unity Ads", "Advertising"),
        Triple("com/ironsource", "ironSource", "Advertising"),
        Triple("com/yandex/metrica", "AppMetrica", "Analytics"),
        Triple("org/matomo", "Matomo", "Analytics"),
        Triple("com/posthog", "PostHog", "Analytics"),
        Triple("com/microsoft/clarity", "Microsoft Clarity", "Profiling"),
    )

    fun normalizeCertHash(raw: String): String =
        raw.filter { it.isLetterOrDigit() }.uppercase().chunked(2).joinToString(":")

    fun sameCertHash(a: String?, b: String?): Boolean {
        if (a.isNullOrBlank() || b.isNullOrBlank()) return false
        return a.filter { it.isLetterOrDigit() }.equals(b.filter { it.isLetterOrDigit() }, ignoreCase = true)
    }

    fun apkSignerSha256(context: Context, apkFile: File): String? = runCatching {
        val pm = context.packageManager
        @Suppress("DEPRECATION")
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(apkFile.path, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(apkFile.path, flags)
        } ?: return@runCatching null
        extractSigningCert(info)?.let { formatSha256(it.encoded) }
    }.getOrNull()

    fun installedSignerSha256(context: Context, packageName: String): String? = runCatching {
        loadInstalledPackage(context.packageManager, packageName)?.let(::extractSigningCert)?.let { formatSha256(it.encoded) }
    }.getOrNull()

    suspend fun inspect(context: Context, apkFile: File, packageName: String): ApkReport? = withContext(Dispatchers.IO) {
        runCatching {
            val pm = context.packageManager
            val archiveInfo = loadPackageArchive(pm, apkFile) ?: return@withContext null
            val installedInfo = loadInstalledPackage(pm, packageName)

            val apkCert = extractSigningCert(archiveInfo)
            val installedCert = installedInfo?.let(::extractSigningCert)
            val apkSigner = apkCert?.let { formatSha256(it.encoded) }
            val installedSigner = installedCert?.let { formatSha256(it.encoded) }
            val sigMatch = if (apkSigner != null && installedSigner != null) apkSigner == installedSigner else null
            val isDebugCert = apkCert?.subjectX500Principal?.name?.contains("CN=Android Debug") == true

            val libs = ArrayList<ApkNativeLib>()
            val dexPackages = HashSet<String>()
            val zipEntries = ArrayList<String>()
            val sizeMap = linkedMapOf(
                "Code (DEX)" to 0L,
                "Resources" to 0L,
                "Native libs" to 0L,
                "Assets" to 0L,
                "Other" to 0L,
            )
            var dexCount = 0
            var classCount = 0
            var scannedDexBytes = 0L

            ZipFile(apkFile).use { zip ->
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (entry.isDirectory) continue
                    val path = entry.name
                    zipEntries += path

                    val bucket = when {
                        path.endsWith(".dex") -> "Code (DEX)"
                        path.startsWith("lib/") -> "Native libs"
                        path.startsWith("res/") || path == "resources.arsc" -> "Resources"
                        path.startsWith("assets/") -> "Assets"
                        else -> "Other"
                    }
                    sizeMap[bucket] = (sizeMap[bucket] ?: 0L) + entry.compressedSize.coerceAtLeast(0L)

                    if (path.startsWith("lib/") && path.endsWith(".so") && path.count { it == '/' } == 2) {
                        val abi = path.substringAfter("lib/").substringBefore('/')
                        val header = zip.getInputStream(entry).use { it.readNBytesCompat(64 * 1024) }
                        libs += ApkNativeLib(
                            fileName = path.substringAfterLast('/'),
                            abi = abi,
                            sizeBytes = entry.size.coerceAtLeast(0L),
                            pageAlign = readElfLoadAlignment(header),
                        )
                    } else if (path.startsWith("classes") && path.endsWith(".dex")) {
                        dexCount++
                        if (scannedDexBytes + entry.size <= MAX_DEX_BYTES) {
                            scannedDexBytes += entry.size.coerceAtLeast(0L)
                            val dexBytes = zip.getInputStream(entry).use { it.readBytes() }
                            classCount += collectDexPackages(dexBytes, dexPackages)
                        }
                    }
                }
            }

            val abis = libs.map { it.abi }.distinct().sorted()
            val deviceAbis = Build.SUPPORTED_ABIS.toSet()
            val runsHere = abis.isEmpty() || abis.any { it in deviceAbis }
            val libs64 = libs.filter { it.abi == "arm64-v8a" || it.abi == "x86_64" }
            val pageAligned = if (libs64.isEmpty()) null else libs64.all { (it.pageAlign ?: PAGE_16K) >= PAGE_16K }

            val installedPerms = installedInfo?.requestedPermissions?.toSet()
            val permissions = archiveInfo.requestedPermissions.orEmpty().distinct().map { perm ->
                val sensitive = isPermissionSensitive(pm, perm)
                ApkPermissionInfo(
                    rawName = perm,
                    label = formatPermissionLabel(perm),
                    isSensitive = sensitive,
                    isNewInUpdate = installedPerms != null && perm !in installedPerms,
                )
            }.sortedWith(
                compareByDescending<ApkPermissionInfo> { it.isNewInUpdate }
                    .thenByDescending { it.isSensitive }
                    .thenBy { it.label },
            )

            @Suppress("DEPRECATION")
            fun <T> summarize(label: String, array: Array<T>?, isExported: (T) -> Boolean) =
                ApkComponentSummary(label, array?.size ?: 0, array?.count(isExported) ?: 0)

            val appInfo = archiveInfo.applicationInfo
            val flags = appInfo?.flags ?: 0

            ApkReport(
                fileSizeBytes = apkFile.length(),
                apkSha256 = computeFileSha256(apkFile),
                signerSha256 = apkSigner,
                signatureMatchesInstalled = sigMatch,
                isDebugSigned = isDebugCert,
                minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) appInfo?.minSdkVersion ?: 0 else 0,
                targetSdk = appInfo?.targetSdkVersion ?: 0,
                compileSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) appInfo?.compileSdkVersion ?: 0 else 0,
                isDebuggable = (flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0,
                isTestOnly = (flags and ApplicationInfo.FLAG_TEST_ONLY) != 0,
                abis = abis,
                compatibleWithDevice = runsHere,
                nativeLibs = libs.sortedWith(compareBy({ it.abi }, { it.fileName })),
                is16KbAligned = pageAligned,
                frameworks = detectTechStack(zipEntries, dexPackages),
                dexCount = dexCount,
                classCount = classCount,
                sizeBreakdown = sizeMap.entries.filter { it.value > 0 }.sortedByDescending { it.value }.map { it.key to it.value },
                trackers = TRACKER_PREFIXES.filter { (prefix, _, _) ->
                    dexPackages.any { it == prefix || it.startsWith("$prefix/") }
                }.map { it.second to it.third }.distinct(),
                permissions = permissions,
                components = listOf(
                    summarize("Activities", archiveInfo.activities) { it.exported },
                    summarize("Services", archiveInfo.services) { it.exported },
                    summarize("Receivers", archiveInfo.receivers) { it.exported },
                    summarize("Providers", archiveInfo.providers) { it.exported },
                ),
            )
        }.getOrNull()
    }

    fun androidVersionLabel(api: Int): String = when (api) {
        0 -> "Unknown"
        in 1..20 -> "4.x"
        21, 22 -> "5"
        23 -> "6"
        24, 25 -> "7"
        26, 27 -> "8"
        28 -> "9"
        29, 30, 31 -> (api - 19).toString()
        32 -> "12L"
        else -> (api - 20).toString()
    }

    fun shortAbi(abi: String): String = when (abi) {
        "arm64-v8a" -> "ARM64"
        "armeabi-v7a" -> "ARMv7"
        "x86_64" -> "x86_64"
        "x86" -> "x86"
        else -> abi
    }

    private fun formatPermissionLabel(raw: String): String =
        raw.substringAfterLast('.').lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }

    private fun isPermissionSensitive(pm: PackageManager, perm: String): Boolean {
        if (perm in SPECIAL_PERMISSIONS) return true
        val level = runCatching {
            val info = pm.getPermissionInfo(perm, 0)
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.protection else info.protectionLevel and PermissionInfo.PROTECTION_MASK_BASE
        }.getOrNull()
        return level == PermissionInfo.PROTECTION_DANGEROUS
    }

    private fun detectTechStack(entries: List<String>, packages: Set<String>): List<String> {
        val soFiles = entries.filter { it.startsWith("lib/") }.map { it.substringAfterLast('/') }.toSet()
        return buildList {
            if ("libflutter.so" in soFiles || entries.any { it.startsWith("assets/flutter_assets/") }) add("Flutter")
            if ("libreactnativejni.so" in soFiles || "libreactnative.so" in soFiles || entries.any { it.startsWith("assets/index.android.bundle") }) {
                add(if ("libhermes.so" in soFiles) "React Native (Hermes)" else "React Native")
            }
            if ("libunity.so" in soFiles) add(if ("libil2cpp.so" in soFiles) "Unity (IL2CPP)" else "Unity")
            if ("libgodot_android.so" in soFiles) add("Godot")
            if ("libmonodroid.so" in soFiles || "libmonosgen-2.0.so" in soFiles) add(".NET MAUI")
            if (entries.any { it.startsWith("assets/capacitor.config.json") }) add("Capacitor")
            if (packages.any { it.startsWith("androidx/compose/runtime") } || entries.any { it.startsWith("META-INF/androidx.compose.runtime") }) add("Jetpack Compose")
            if (packages.any { it == "kotlin" || it.startsWith("kotlin/") } || entries.any { it == "kotlin/kotlin.kotlin_builtins" }) add("Kotlin")
        }
    }

    private fun readElfLoadAlignment(bytes: ByteArray): Long? = runCatching {
        if (bytes.size < 52) return null
        if (bytes[0] != 0x7F.toByte() || bytes[1] != 'E'.code.toByte() || bytes[2] != 'L'.code.toByte() || bytes[3] != 'F'.code.toByte()) return null
        val is64 = bytes[4] == 2.toByte()
        val order = if (bytes[5] == 1.toByte()) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN
        val buf = ByteBuffer.wrap(bytes).order(order)
        val phOffset = if (is64) buf.getLong(32).toInt() else buf.getInt(28)
        val phEntSize = buf.getShort(if (is64) 54 else 42).toInt() and 0xFFFF
        val phCount = buf.getShort(if (is64) 56 else 44).toInt() and 0xFFFF
        var minAlign: Long? = null
        for (i in 0 until phCount) {
            val offset = phOffset + i * phEntSize
            if (offset < 0 || offset + phEntSize > bytes.size) break
            if (buf.getInt(offset) == 1) {
                val align = if (is64) buf.getLong(offset + 48) else buf.getInt(offset + 28).toLong() and 0xFFFFFFFFL
                minAlign = if (minAlign == null) align else minOf(minAlign, align)
            }
        }
        minAlign
    }.getOrNull()

    private fun collectDexPackages(bytes: ByteArray, out: MutableSet<String>): Int = runCatching {
        if (bytes.size < 0x70 || bytes[0] != 'd'.code.toByte() || bytes[1] != 'e'.code.toByte() || bytes[2] != 'x'.code.toByte()) return 0
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val stringIdsOff = buf.getInt(0x3C)
        val typeIdsSize = buf.getInt(0x40)
        val typeIdsOff = buf.getInt(0x44)
        var count = 0
        for (i in 0 until typeIdsSize) {
            val typePos = typeIdsOff + i * 4
            if (typePos + 4 > bytes.size) break
            val strIdx = buf.getInt(typePos)
            val strPos = stringIdsOff + strIdx * 4
            if (strPos < 0 || strPos + 4 > bytes.size) continue
            var p = buf.getInt(strPos)
            if (p < 0 || p >= bytes.size) continue
            while (p < bytes.size && (bytes[p].toInt() and 0x80) != 0) p++
            p++
            if (p >= bytes.size || bytes[p] != 'L'.code.toByte()) continue
            var end = p + 1
            while (end < bytes.size && bytes[end] != 0.toByte()) end++
            val desc = String(bytes, p + 1, end - p - 1, Charsets.UTF_8)
            val slash = desc.lastIndexOf('/')
            if (slash > 0) out += desc.substring(0, slash)
            count++
        }
        count
    }.getOrDefault(0)

    private fun loadPackageArchive(pm: PackageManager, file: File): PackageInfo? {
        @Suppress("DEPRECATION")
        val flags = PackageManager.GET_PERMISSIONS or PackageManager.GET_ACTIVITIES or
            PackageManager.GET_SERVICES or PackageManager.GET_RECEIVERS or PackageManager.GET_PROVIDERS or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(file.path, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(file.path, flags)
            }
        }.getOrNull()
    }

    private fun loadInstalledPackage(pm: PackageManager, packageName: String): PackageInfo? {
        @Suppress("DEPRECATION")
        val flags = PackageManager.GET_PERMISSIONS or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, flags)
            }
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun extractSigningCert(info: PackageInfo): X509Certificate? = runCatching {
        val sig = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.let { if (it.hasMultipleSigners()) it.apkContentsSigners else it.signingCertificateHistory }?.lastOrNull()
        } else {
            info.signatures?.firstOrNull()
        }
        sig?.let { CertificateFactory.getInstance("X.509").generateCertificate(ByteArrayInputStream(it.toByteArray())) as X509Certificate }
    }.getOrNull()

    private fun formatSha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(":") { "%02X".format(it) }

    private fun computeFileSha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun java.io.InputStream.readNBytesCompat(maxBytes: Int): ByteArray {
        val buf = ByteArray(maxBytes)
        var total = 0
        while (total < maxBytes) {
            val read = read(buf, total, maxBytes - total)
            if (read < 0) break
            total += read
        }
        return if (total == maxBytes) buf else buf.copyOf(total)
    }
}

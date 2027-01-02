package com.sidhant.hume.data

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

sealed interface PackageTask {
    data object Queued : PackageTask
    data class Downloading(val progress: Float?) : PackageTask
    data class Downloaded(val file: File) : PackageTask
    data object Installing : PackageTask
    data class Failed(val message: String, val isConflict: Boolean = false) : PackageTask
}

data class InstalledSnapshot(
    val codes: Map<String, Int> = emptyMap(),
    val names: Map<String, String> = emptyMap(),
)

object ApkInstaller {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<String, Job>()
    private val partFiles = ConcurrentHashMap<String, File>()
    private val sessions = ConcurrentHashMap<Int, CompletableDeferred<Pair<Int, String?>>>()
    private val confirm = ConcurrentHashMap.newKeySet<Int>()
    private val pendingUserAction = ConcurrentHashMap.newKeySet<Int>()

    private val _tasks = MutableStateFlow<Map<String, PackageTask>>(emptyMap())
    val tasks: StateFlow<Map<String, PackageTask>> = _tasks.asStateFlow()

    private val _resolvedPackages = MutableStateFlow<Map<String, String>>(emptyMap())
    val resolvedPackages: StateFlow<Map<String, String>> = _resolvedPackages.asStateFlow()

    private val _cachedApkNames = MutableStateFlow<Set<String>>(emptySet())
    val cachedApkNames: StateFlow<Set<String>> = _cachedApkNames.asStateFlow()

    @Volatile
    var autoDeleteAfterInstall: Boolean = true

    @Volatile
    var installMethod: String = "standard"

    @Volatile
    var pinnedCerts: Map<String, String> = emptyMap()

    fun isShizukuAvailable(): Boolean = runCatching {
        Shizuku.pingBinder()
    }.getOrDefault(false)

    fun isShizukuGranted(): Boolean = runCatching {
        Shizuku.pingBinder() && !Shizuku.isPreV11() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun requestShizukuPermission(requestCode: Int = 9001): Boolean = runCatching {
        if (Shizuku.pingBinder() && !Shizuku.isPreV11()) {
            Shizuku.requestPermission(requestCode)
            true
        } else {
            false
        }
    }.getOrDefault(false)

    fun canUsePrivilegedInstaller(packageName: String? = null, ownPackageName: String? = null): Boolean {
        if (packageName != null && packageName == ownPackageName) return false
        return when (installMethod) {
            "shizuku" -> isShizukuGranted()
            "root" -> true
            else -> false
        }
    }

    fun canUseNativeSilentUpdate(context: Context, packageName: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        if (packageName == context.packageName) return false
        if (!canInstall(context)) return false
        val source = runCatching {
            context.packageManager.getInstallSourceInfo(packageName)
        }.getOrNull() ?: return false
        if (source.installingPackageName == context.packageName) return true
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            source.updateOwnerPackageName == context.packageName
    }

    fun apkFileName(packageName: String, versionCode: Int, versionName: String = ""): String {
        val tag = versionName.replace(Regex("[^A-Za-z0-9._-]"), "_").take(32)
        val suffix = if (versionCode > 0) "$versionCode" else tag.ifEmpty { "latest" }
        return "$packageName-$suffix.apk"
    }

    fun apkFile(cacheDir: File, packageName: String, versionCode: Int, versionName: String = ""): File =
        File(cacheDir, "apks/${apkFileName(packageName, versionCode, versionName)}")

    fun refreshCachedApkIndex(cacheDir: File) {
        scope.launch {
            val names = File(cacheDir, "apks").listFiles()
                ?.asSequence()
                ?.filter { it.isFile && it.length() > 0 && it.name.endsWith(".apk") }
                ?.mapTo(HashSet()) { it.name }
                ?: emptySet()
            _cachedApkNames.value = names
        }
    }

    fun cachedApk(cacheDir: File, packageName: String, versionCode: Int, expectedSize: Long, versionName: String = "", exactSize: Boolean = false): File? =
        apkFile(cacheDir, packageName, versionCode, versionName).takeIf {
            it.exists() && it.length() > 0 && (!exactSize || expectedSize <= 0 || it.length() == expectedSize)
        }

    fun deleteCached(cacheDir: File, packageName: String, versionCode: Int, versionName: String = "") {
        val file = apkFile(cacheDir, packageName, versionCode, versionName)
        file.delete()
        File(file.path + ".part").delete()
        _cachedApkNames.update { it - file.name }
        _tasks.update { current ->
            val task = current[packageName]
            if (task is PackageTask.Downloaded || task is PackageTask.Failed) current - packageName else current
        }
    }

    fun cacheSize(cacheDir: File): Long =
        File(cacheDir, "apks").walkTopDown().filter { it.isFile }.sumOf { it.length() }

    fun clearCache(cacheDir: File) {
        File(cacheDir, "apks").listFiles()?.forEach { it.delete() }
        _cachedApkNames.value = emptySet()
        _tasks.update { current ->
            current.filterValues { it is PackageTask.Downloading || it is PackageTask.Installing || it is PackageTask.Queued }
        }
    }

    fun canInstall(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    fun openInstallSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}"),
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }

    private val FLAVOR_SUFFIXES = setOf(
        "web", "fdroid", "foss", "github", "gh", "libre", "release", "unofficial", "beta", "nightly",
    )

    private fun stripFlavor(pkg: String): String {
        val dot = pkg.lastIndexOf('.')
        return if (dot > 0 && pkg.substring(dot + 1).lowercase() in FLAVOR_SUFFIXES) {
            pkg.substring(0, dot)
        } else {
            pkg
        }
    }

    fun isCompatiblePackage(expected: String, actual: String): Boolean =
        actual == expected || expected.startsWith("custom:") || stripFlavor(expected) == stripFlavor(actual)

    fun resolveInstalledPackage(context: Context, packageName: String): String {
        if (runCatching { context.packageManager.getPackageInfo(packageName, 0) }.isSuccess) {
            return packageName
        }
        val base = stripFlavor(packageName)
        return runCatching {
            context.packageManager.getInstalledPackages(0)
                .firstOrNull { stripFlavor(it.packageName) == base }
                ?.packageName
        }.getOrNull() ?: packageName
    }

    fun launchIntent(context: Context, packageName: String): Intent? =
        context.packageManager.getLaunchIntentForPackage(packageName)
            ?: resolveInstalledPackage(context, packageName)
                .takeIf { it != packageName }
                ?.let(context.packageManager::getLaunchIntentForPackage)

    private fun <T> Map<String, T>.withFlavorAliases(): Map<String, T> {
        val out = LinkedHashMap<String, T>(size + 16)
        out.putAll(this)
        for ((pkg, value) in this) {
            val base = stripFlavor(pkg)
            if (base != pkg && base !in out) out[base] = value
        }
        return out
    }

    fun uninstall(context: Context, packageName: String) {
        val target = resolveInstalledPackage(context, packageName)
        runCatching {
            val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:$target"))
            if (context !is android.app.Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun installedVersionCode(context: Context, packageName: String): Int? = runCatching {
        val info = context.packageManager.getPackageInfo(resolveInstalledPackage(context, packageName), 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode.toInt()
        else @Suppress("DEPRECATION") info.versionCode
    }.getOrNull()

    fun installedVersionNames(context: Context): Map<String, String> = runCatching {
        context.packageManager.getInstalledPackages(0).associate { info ->
            info.packageName to (info.versionName ?: "")
        }.withFlavorAliases()
    }.getOrDefault(emptyMap())

    fun installedPackages(context: Context): Map<String, Int> = runCatching {
        context.packageManager.getInstalledPackages(0).associate { info ->
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION") info.versionCode
            }
            info.packageName to code
        }.withFlavorAliases()
    }.getOrDefault(emptyMap())

    fun installedSnapshot(context: Context): InstalledSnapshot = runCatching {
        val list = context.packageManager.getInstalledPackages(0)
        val codes = HashMap<String, Int>(list.size)
        val names = HashMap<String, String>(list.size)
        for (info in list) {
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION") info.versionCode
            }
            codes[info.packageName] = code
            names[info.packageName] = info.versionName ?: ""
        }
        InstalledSnapshot(codes.withFlavorAliases(), names.withFlavorAliases())
    }.getOrDefault(InstalledSnapshot())

    fun observeInstalledSnapshot(context: Context): Flow<InstalledSnapshot> = callbackFlow {
        val appContext = context.applicationContext
        launch(Dispatchers.IO) {
            trySend(installedSnapshot(appContext))
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                launch(Dispatchers.IO) {
                    trySend(installedSnapshot(appContext))
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(appContext, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        awaitClose {
            runCatching { appContext.unregisterReceiver(receiver) }
        }
    }

    fun startDownloadAndInstall(
        context: Context,
        packageName: String,
        version: AppVersion,
        ask: Boolean = true,
    ) {
        val appContext = context.applicationContext
        if (jobs[packageName]?.isActive == true) return
        val job = scope.launch {
            runDownloadAndInstall(appContext, packageName, version, ask)
        }
        jobs[packageName] = job
        job.invokeOnCompletion { jobs.remove(packageName, job) }
    }

    fun startInstallCached(
        context: Context,
        packageName: String,
        file: File,
        ask: Boolean = true,
    ) {
        val appContext = context.applicationContext
        if (jobs[packageName]?.isActive == true) return
        val job = scope.launch {
            runInstallOnly(appContext, packageName, file, ask)
        }
        jobs[packageName] = job
        job.invokeOnCompletion { jobs.remove(packageName, job) }
    }

    fun updateAll(context: Context, items: List<Pair<String, AppVersion>>) {
        val appContext = context.applicationContext
        scope.launch {
            updateAllSuspending(appContext, items)
        }
    }

    suspend fun updateAllSuspending(
        context: Context,
        items: List<Pair<String, AppVersion>>,
        ask: Boolean = true,
    ) {
        val appContext = context.applicationContext
        val pending = items.filter { (pkg, _) -> jobs[pkg]?.isActive != true }
        if (pending.isEmpty()) return
        _tasks.update { current ->
            val next = current.toMutableMap()
            pending.forEach { (pkg, _) -> next[pkg] = PackageTask.Queued }
            next
        }
        coroutineScope {
            for ((pkg, version) in pending) {
                if (_tasks.value[pkg] !is PackageTask.Queued) continue
                val job = launch {
                    runDownloadAndInstall(appContext, pkg, version, ask = ask)
                }
                jobs[pkg] = job
                job.invokeOnCompletion { jobs.remove(pkg, job) }
                job.join()
            }
        }
    }

    fun cancel(packageName: String) {
        jobs.remove(packageName)?.cancel()
        partFiles.remove(packageName)?.delete()
        _tasks.update { it - packageName }
    }

    fun clearError(packageName: String) {
        _tasks.update { current ->
            if (current[packageName] is PackageTask.Failed) current - packageName else current
        }
    }

    private val FDROID_INSTALLERS = setOf(
        "org.fdroid.fdroid",
        "org.fdroid.basic",
        "com.looker.droidify",
        "org.fdroid.fdroid.privileged",
    )

    private fun isInstalledFromFdroid(context: Context, packageName: String): Boolean {
        val installer = runCatching {
            val pm = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(packageName)
            }
        }.getOrNull()
        return installer != null && installer in FDROID_INSTALLERS
    }

    fun signatureConflictMessage(context: Context, packageName: String): String =
        if (isInstalledFromFdroid(context, packageName)) {
            "Installed from F-Droid with a different signature than this upstream APK. Installing requires uninstalling first, which permanently deletes the app's data."
        } else {
            "Different signature than the installed app. Installing requires uninstalling first, which permanently deletes the app's data."
        }

    fun checkSignatureMismatch(context: Context, file: File, packageName: String): String? {
        val apkSigner = ApkInspector.apkSignerSha256(context, file) ?: return null
        val installedSigner = ApkInspector.installedSignerSha256(context, packageName) ?: return null
        return if (!ApkInspector.sameCertHash(apkSigner, installedSigner)) {
            signatureConflictMessage(context, packageName)
        } else {
            null
        }
    }

    private suspend fun runDownloadAndInstall(
        context: Context,
        packageName: String,
        version: AppVersion,
        ask: Boolean,
    ) {
        val target = apkFile(context.cacheDir, packageName, version.versionCode, version.versionName)
        val part = File(target.path + ".part")
        partFiles[packageName] = part
        try {
            val file = cachedApk(context.cacheDir, packageName, version.versionCode, version.size, version.versionName, exactSize = version.sha256.isNotEmpty())
                ?: run {
                    _tasks.update { it + (packageName to PackageTask.Downloading(null)) }
                    download(
                        url = version.apkUrl,
                        file = target,
                        expectedSize = version.size,
                        sha256 = version.sha256,
                    ) { progress ->
                        _tasks.update { it + (packageName to PackageTask.Downloading(progress)) }
                    }
                }
            partFiles.remove(packageName)
            val archivePkg = runCatching {
                context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)?.packageName
            }.getOrNull()?.takeIf { it.isNotBlank() }
            if (archivePkg != null && isCompatiblePackage(packageName, archivePkg)) {
                val mismatch = checkSignatureMismatch(context, file, archivePkg)
                if (mismatch != null) {
                    _tasks.update { it + (packageName to PackageTask.Failed(mismatch, isConflict = true)) }
                    return
                }
            }
            if (!canUsePrivilegedInstaller(packageName, context.packageName) && !canInstall(context)) {
                _tasks.update { it + (packageName to PackageTask.Downloaded(file)) }
                if (ask) openInstallSettings(context)
                return
            }
            runInstallOnly(context, packageName, file, ask)
        } catch (t: Throwable) {
            if (t is CancellationException) {
                part.delete()
                _tasks.update { it - packageName }
                throw t
            }
            _tasks.update {
                it + (packageName to PackageTask.Failed(t.message ?: "Download failed"))
            }
        } finally {
            partFiles.remove(packageName)
        }
    }

    private suspend fun runInstallOnly(
        context: Context,
        packageName: String,
        file: File,
        ask: Boolean,
    ) {
        val usePrivileged = canUsePrivilegedInstaller(packageName, context.packageName)
        if (!usePrivileged && !canInstall(context)) {
            _tasks.update { it + (packageName to PackageTask.Downloaded(file)) }
            if (ask) openInstallSettings(context)
            return
        }
        val archivePkg = runCatching {
            context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)?.packageName
        }.getOrNull()?.takeIf { it.isNotBlank() }
        if (archivePkg == null) {
            file.delete()
            _tasks.update {
                it + (packageName to PackageTask.Failed("Could not read package name from downloaded APK."))
            }
            return
        }
        if (!isCompatiblePackage(packageName, archivePkg)) {
            file.delete()
            _tasks.update {
                it + (packageName to PackageTask.Failed("Wrong APK downloaded ($archivePkg instead of $packageName)."))
            }
            return
        }
        val installPkg = archivePkg
        val taskKey = if (packageName.startsWith("custom:")) installPkg else packageName
        val apkSigner = ApkInspector.apkSignerSha256(context, file)
        val pinned = pinnedCerts[packageName]?.takeIf { it.isNotBlank() }
            ?: pinnedCerts[installPkg]?.takeIf { it.isNotBlank() }
        if (pinned != null && !ApkInspector.sameCertHash(apkSigner, pinned)) {
            file.delete()
            _tasks.update {
                it + (packageName to PackageTask.Failed("APK signature does not match pinned certificate."))
            }
            return
        }
        val mismatch = checkSignatureMismatch(context, file, installPkg)
        if (mismatch != null) {
            _tasks.update {
                it + (packageName to PackageTask.Failed(mismatch, isConflict = true))
            }
            return
        }
        _tasks.update { (it - packageName) + (taskKey to PackageTask.Installing) }
        if (archivePkg != packageName && packageName.startsWith("custom:")) {
            _resolvedPackages.update { it + (packageName to archivePkg) }
        }
        try {
            val (status, msg) = when {
                installPkg == context.packageName -> install(context, file, installPkg, ask)
                installMethod == "shizuku" && isShizukuGranted() -> installWithShizuku(file)
                installMethod == "root" -> installWithRoot(file)
                else -> install(context, file, installPkg, ask)
            }
            when (status) {
                PackageInstaller.STATUS_SUCCESS -> {
                    if (autoDeleteAfterInstall) {
                        file.delete()
                        _cachedApkNames.update { it - file.name }
                    }
                    _tasks.update { it - taskKey }
                }
                PackageInstaller.STATUS_FAILURE_ABORTED,
                PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                    _tasks.update {
                        if (file.exists()) it + (taskKey to PackageTask.Downloaded(file))
                        else it - taskKey
                    }
                }
                else -> {
                    val (text, isConflict) = mapInstallFailure(status, msg, context, installPkg)
                    _tasks.update { it + (taskKey to PackageTask.Failed(text, isConflict)) }
                }
            }
        } catch (t: Throwable) {
            if (t is CancellationException) {
                _tasks.update { it - taskKey }
                throw t
            }
            _tasks.update {
                it + (taskKey to PackageTask.Failed(t.message ?: "Could not start installer"))
            }
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun installWithShizuku(file: File): Pair<Int, String?> = withContext(Dispatchers.IO) {
        runCatching {
            val process = Shizuku.newProcess(arrayOf("pm", "install", "-r", "-S", file.length().toString()), null, null)
            runStreamInstall(process, file, "Shizuku")
        }.getOrElse { e ->
            PackageInstaller.STATUS_FAILURE to (e.message ?: "Shizuku install failed")
        }
    }

    private suspend fun installWithRoot(file: File): Pair<Int, String?> = withContext(Dispatchers.IO) {
        runCatching {
            val process = ProcessBuilder("su", "-c", "pm install -r -S ${file.length()}").start()
            runStreamInstall(process, file, "Root")
        }.getOrElse { e ->
            PackageInstaller.STATUS_FAILURE to (e.message ?: "Root install failed")
        }
    }

    private fun runStreamInstall(process: Process, file: File, label: String): Pair<Int, String?> {
        return try {
            process.outputStream.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
                out.flush()
            }
            val stdout = process.inputStream.bufferedReader().use { it.readText() }.trim()
            val stderr = process.errorStream.bufferedReader().use { it.readText() }.trim()
            val code = process.waitFor()
            val combined = listOf(stdout, stderr).filter { it.isNotBlank() }.joinToString("\n")
            if (code == 0 && stdout.contains("Success", ignoreCase = true)) {
                PackageInstaller.STATUS_SUCCESS to null
            } else if (combined.contains("UPDATE_INCOMPATIBLE", ignoreCase = true) || combined.contains("SIGNATURE", ignoreCase = true)) {
                PackageInstaller.STATUS_FAILURE_CONFLICT to combined
            } else {
                PackageInstaller.STATUS_FAILURE to (combined.ifBlank { "$label install failed (exit $code)" })
            }
        } finally {
            runCatching { process.destroy() }
        }
    }

    suspend fun install(
        context: Context,
        file: File,
        packageName: String? = null,
        ask: Boolean = true,
    ): Pair<Int, String?> = withContext(Dispatchers.IO) {
        val installer = context.packageManager.packageInstaller
        val requestSilent = !ask || (packageName != null && canUseNativeSilentUpdate(context, packageName))
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            if (!packageName.isNullOrBlank()) setAppPackageName(packageName)
            setSize(file.length())
            setInstallReason(PackageManager.INSTALL_REASON_USER)
            if (requestSilent && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }
        val id = installer.createSession(params)
        val done = CompletableDeferred<Pair<Int, String?>>()
        sessions[id] = done
        if (ask) confirm += id
        try {
            installer.openSession(id).use { session ->
                session.openWrite("base.apk", 0, file.length()).use { out ->
                    file.inputStream().use { it.copyTo(out) }
                    session.fsync(out)
                }
                val intent = Intent(context, InstallResultReceiver::class.java)
                    .setAction("com.sidhant.hume.INSTALL_CALLBACK")
                    .setPackage(context.packageName)
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                val sender = PendingIntent.getBroadcast(context, id, intent, flags)
                session.commit(sender.intentSender)
            }
            withTimeoutOrNull(if (ask) 5 * 60_000L else 3 * 60_000L) { done.await() }
                ?: (PackageInstaller.STATUS_FAILURE to "Installer timed out")
        } catch (t: Throwable) {
            runCatching { installer.abandonSession(id) }
            if (t is CancellationException) throw t
            PackageInstaller.STATUS_FAILURE to t.message
        } finally {
            sessions -= id
            confirm -= id
            pendingUserAction -= id
        }
    }

    fun onHostResume(context: Context) {
        if (pendingUserAction.isEmpty()) return
        val appContext = context.applicationContext
        scope.launch {
            delay(800)
            val pi = appContext.packageManager.packageInstaller
            pendingUserAction.toList().forEach { id ->
                if (runCatching { pi.getSessionInfo(id) }.getOrNull() == null) {
                    pendingUserAction -= id
                    confirm -= id
                    sessions[id]?.complete(PackageInstaller.STATUS_FAILURE_ABORTED to null)
                }
            }
        }
    }

    internal fun onInstallResult(context: Context, intent: Intent) {
        val id = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
        val status = intent.getIntExtra(
            PackageInstaller.EXTRA_STATUS,
            PackageInstaller.STATUS_FAILURE,
        )
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            if (id in confirm) {
                val next = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (next != null) {
                    pendingUserAction += id
                    runCatching {
                        context.startActivity(next.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }.onFailure {
                        pendingUserAction -= id
                        sessions[id]?.complete(PackageInstaller.STATUS_FAILURE to "Could not open system installer")
                    }
                    return
                }
            }
            runCatching { context.packageManager.packageInstaller.abandonSession(id) }
        }
        pendingUserAction -= id
        confirm -= id
        sessions[id]?.complete(status to intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE))
    }

    internal fun mapInstallFailure(
        status: Int,
        message: String?,
        context: Context? = null,
        packageName: String? = null,
    ): Pair<String, Boolean> = when (status) {
        PackageInstaller.STATUS_FAILURE_CONFLICT ->
            (if (context != null && packageName != null) {
                signatureConflictMessage(context, packageName)
            } else {
                "Different signature than the installed app. Installing requires uninstalling first, which permanently deletes the app's data."
            }) to true
        PackageInstaller.STATUS_FAILURE_STORAGE ->
            "Not enough storage space to install." to false
        PackageInstaller.STATUS_FAILURE_INCOMPATIBLE ->
            "This APK is not compatible with your device." to false
        PackageInstaller.STATUS_FAILURE_INVALID ->
            "The downloaded APK is invalid or corrupted." to false
        PackageInstaller.STATUS_FAILURE_BLOCKED ->
            "Installation was blocked by the system." to false
        PackageInstaller.STATUS_FAILURE_ABORTED ->
            "Installation was cancelled." to false
        else ->
            (message?.takeIf { it.isNotBlank() } ?: "Installation failed (code $status)") to false
    }

    suspend fun download(
        url: String,
        file: File,
        expectedSize: Long,
        sha256: String,
        onProgress: (Float?) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val exactSize = sha256.isNotEmpty()
        if (file.exists() && file.length() > 0 &&
            (!exactSize || expectedSize <= 0 || file.length() == expectedSize) &&
            (sha256.isEmpty() || sha256Of(file).equals(sha256, true))
        ) {
            return@withContext file
        }
        file.parentFile?.mkdirs()
        val part = File(file.path + ".part")
        var lastError: Throwable? = null
        for (attempt in 0 until 3) {
            if (attempt > 0) delay(attempt * 1500L)
            try {
                if (exactSize && expectedSize > 0 && part.exists() && part.length() > expectedSize) part.delete()
                val start = if (part.exists() && part.length() > 0) part.length() else 0L
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 120_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Hume/1.0")
                    if (start > 0) setRequestProperty("Range", "bytes=$start-")
                }
                var serverTotal = -1L
                try {
                    val code = conn.responseCode
                    if (start > 0 && code == 416) {
                        part.delete()
                        throw RetryableDownloadException("Range mismatch")
                    }
                    if (code == 408 || code == 429 || code >= 500) {
                        throw RetryableDownloadException("Server returned $code")
                    }
                    if (code !in 200..299) {
                        error("Server returned $code")
                    }
                    if (conn.contentType?.contains("text/html", ignoreCase = true) == true) {
                        error("Invalid APK response")
                    }
                    val append = start > 0 && code == 206
                    val doneStart = if (append) start else 0L
                    serverTotal = conn.contentLengthLong.takeIf { it > 0 }?.plus(doneStart) ?: -1L
                    val progressTotal = if (serverTotal > 0) serverTotal else expectedSize
                    conn.inputStream.use { input ->
                        FileOutputStream(part, append).use { out ->
                            val buf = ByteArray(64 * 1024)
                            var done = doneStart
                            var lastPct = Int.MIN_VALUE
                            var lastEmitNs = 0L
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val n = input.read(buf)
                                if (n < 0) break
                                out.write(buf, 0, n)
                                done += n
                                val pct = if (progressTotal > 0) (done * 100 / progressTotal).toInt().coerceIn(0, 100) else -1
                                val nowNs = System.nanoTime()
                                if (pct != lastPct && (pct == 100 || pct < 0 || nowNs - lastEmitNs >= 150_000_000L)) {
                                    lastPct = pct
                                    lastEmitNs = nowNs
                                    val progress = if (pct >= 0) pct / 100f else null
                                    onProgress(progress)
                                }
                            }
                        }
                    }
                } finally {
                    conn.disconnect()
                }
                val requiredSize = if (serverTotal > 0) serverTotal else if (exactSize) expectedSize else -1L
                if (requiredSize > 0 && part.length() != requiredSize) {
                    part.delete()
                    throw RetryableDownloadException("Download incomplete")
                }
                if (sha256.isNotEmpty() && !sha256Of(part).equals(sha256, true)) {
                    part.delete()
                    error("Checksum mismatch")
                }
                if (file.exists()) file.delete()
                if (!part.renameTo(file)) {
                    part.copyTo(file, overwrite = true)
                    part.delete()
                }
                _cachedApkNames.update { it + file.name }
                return@withContext file
            } catch (e: RetryableDownloadException) {
                lastError = e
            } catch (e: IOException) {
                lastError = e
            }
        }
        throw lastError ?: IOException("Download failed")
    }

    private class RetryableDownloadException(message: String) : IOException(message)

    private fun sha256Of(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        ApkInstaller.onInstallResult(context, intent)
    }
}

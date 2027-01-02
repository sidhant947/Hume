package com.sidhant.hume.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sidhant.hume.MainActivity
import com.sidhant.hume.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

class UpdateCheckJobService : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var currentJob: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val appContext = applicationContext
        currentJob?.cancel()
        val job = scope.launch {
            runCatching { checkAndNotify(appContext) }
            jobFinished(params, false)
        }
        currentJob = job
        job.invokeOnCompletion { if (currentJob === job) currentJob = null }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        currentJob?.cancel()
        currentJob = null
        return true
    }

    private suspend fun checkAndNotify(context: Context) {
        SourceResolver.init(context.cacheDir)
        val prefs = context.getSharedPreferences(HumePrefs.PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean("bg_check_enabled", false)) return
        ApkInstaller.installMethod = prefs.getString("install_method", "standard") ?: "standard"
        ApkInstaller.autoDeleteAfterInstall = prefs.getBoolean("auto_delete_apk", true)
        ApkInstaller.pinnedCerts = HumePrefs.loadPinnedCerts(prefs)
        val githubToken = prefs.getString("github_token", "") ?: ""
        val globalPre = prefs.getBoolean("include_prereleases", false)
        val prereleaseApps = HumePrefs.loadPrereleaseApps(prefs)
        val apkFilters = HumePrefs.loadApkFilters(prefs)
        val releaseTitleFilters = HumePrefs.loadReleaseTitleFilters(prefs)
        val ignoredUpdates = HumePrefs.loadIgnoredUpdates(prefs)
        val pinnedVersions = HumePrefs.loadPinnedVersions(prefs)
        val customRepos = HumePrefs.loadCustomRepos(prefs)
        val catalog = loadCatalog(context)
        val allApps = customRepos + catalog
        if (allApps.isEmpty()) return

        val installed = ApkInstaller.installedPackages(context)
        val installedNames = ApkInstaller.installedVersionNames(context)
        val repoSiblings = SourceResolver.siblingsByRepo(allApps)
        val targets = allApps.filter { it.packageName in installed && it.packageName !in pinnedVersions }
        if (targets.isEmpty()) {
            HumePrefs.saveCachedUpdates(prefs, emptyList())
            return
        }

        val sem = Semaphore(4)
        val found = coroutineScope {
            targets.map { app ->
                async {
                    sem.withPermit {
                        val res = SourceResolver.resolve(
                            sourceCode = app.sourceCode,
                            githubToken = githubToken,
                            forUpdateCheck = true,
                            packageName = app.packageName,
                            siblingPackages = SourceResolver.siblingsFor(repoSiblings, app.sourceCode),
                            includePrereleases = globalPre || app.packageName in prereleaseApps,
                            apkFilterRegex = apkFilters[app.packageName],
                            releaseTitleRegex = releaseTitleFilters[app.packageName],
                        )
                        val latest = res.latest ?: return@withPermit null
                        if (ignoredUpdates[app.packageName] == latest.versionName) return@withPermit null
                        if (SourceResolver.isNewerVersion(installedNames[app.packageName], latest.versionName)) {
                            app to latest
                        } else {
                            null
                        }
                    }
                }
            }.awaitAll().filterNotNull()
        }
        HumePrefs.saveCachedUpdates(prefs, found.map { (app, v) -> app.packageName to v })
        if (found.isEmpty()) return
        val autoUpdate = prefs.getBoolean("bg_auto_update", false)
        val wifiOnly = prefs.getBoolean("bg_check_wifi_only", true)
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val networkAllowed = !wifiOnly || cm?.isActiveNetworkMetered == false
        val remaining = if (autoUpdate && networkAllowed) {
            val (autoTargets, manualTargets) = found.partition { (app, _) ->
                ApkInstaller.canUsePrivilegedInstaller(app.packageName, context.packageName) ||
                    ApkInstaller.canUseNativeSilentUpdate(context, app.packageName)
            }
            if (autoTargets.isNotEmpty()) {
                ApkInstaller.updateAllSuspending(
                    context,
                    autoTargets.map { (app, v) -> app.packageName to v },
                    ask = false,
                )
                val updatedNames = ApkInstaller.installedVersionNames(context)
                val failed = autoTargets.filter { (app, v) ->
                    SourceResolver.isNewerVersion(updatedNames[app.packageName], v.versionName)
                }
                manualTargets + failed
            } else {
                found
            }
        } else {
            found
        }
        if (remaining.isEmpty()) {
            HumePrefs.saveCachedUpdates(prefs, emptyList())
            return
        }
        HumePrefs.saveCachedUpdates(prefs, remaining.map { (app, v) -> app.packageName to v })
        showNotification(context, remaining.map { (app, v) -> app.name to v.versionName })
    }

    private fun showNotification(context: Context, updates: List<Pair<String, String>>) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel(context)
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_OPEN_TAB, "apps")
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pending = PendingIntent.getActivity(context, 0, intent, flags)
        val title = if (updates.size == 1) "1 app update available" else "${updates.size} app updates available"
        val summary = updates.take(6).joinToString(", ") { it.first } +
            if (updates.size > 6) " +${updates.size - 6} more" else ""
        val detail = updates.joinToString("\n") { (name, ver) -> "$name · v$ver" }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_apps)
            .setContentTitle(title)
            .setContentText(summary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detail))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification) }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "open_tab"
        private const val JOB_ID = 7419
        private const val CHANNEL_ID = "hume_updates"
        private const val NOTIFICATION_ID = 7420

        private fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(CHANNEL_ID, "App updates", NotificationManager.IMPORTANCE_DEFAULT)
                nm.createNotificationChannel(channel)
            }
        }

        fun schedule(context: Context, enabled: Boolean, wifiOnly: Boolean, hours: Int) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
            if (!enabled) {
                scheduler.cancel(JOB_ID)
                return
            }
            val safeHours = hours.coerceAtLeast(1)
            val info = JobInfo.Builder(JOB_ID, ComponentName(context, UpdateCheckJobService::class.java))
                .setRequiredNetworkType(if (wifiOnly) JobInfo.NETWORK_TYPE_UNMETERED else JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true)
                .setPeriodic(safeHours * 3_600_000L)
                .build()
            scheduler.schedule(info)
        }
    }
}

package com.sidhant.hume.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

object ImageCache {
    private const val MAX_DISK_BYTES = 64L * 1024 * 1024
    private val mem = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }
    private val inFlight = ConcurrentHashMap<String, Deferred<Bitmap?>>()
    private val fetchSemaphore = Semaphore(6)
    private val saveCounter = AtomicInteger(0)

    @Volatile
    private var dir: File? = null

    fun init(cacheDir: File) {
        dir = File(cacheDir, "images").apply { mkdirs() }
    }

    fun peek(url: String?, maxPx: Int = 512, preferRgb565: Boolean = false): Bitmap? =
        url?.let { mem.get("$it#$maxPx#$preferRgb565") }

    fun diskSize(): Long = dir?.walkTopDown()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L

    fun clear() {
        mem.evictAll()
        dir?.listFiles()?.forEach { it.delete() }
    }

    suspend fun load(url: String, maxPx: Int = 512, preferRgb565: Boolean = false): Bitmap? {
        val key = "$url#$maxPx#$preferRgb565"
        mem.get(key)?.let { return it }
        inFlight[key]?.let { return it.await() }
        val created = CompletableDeferred<Bitmap?>()
        val existing = inFlight.putIfAbsent(key, created)
        if (existing != null) return existing.await()
        return try {
            val bitmap = withContext(Dispatchers.IO) {
                mem.get(key)?.let { return@withContext it }
                val file = dir?.let { File(it, sha256(url)) }
                val decodedFromDisk = file?.takeIf { it.isFile && it.length() > 0 }
                    ?.let { runCatching { decodeFile(it, maxPx, preferRgb565) }.getOrNull() }
                if (decodedFromDisk != null) {
                    runCatching { file.setLastModified(System.currentTimeMillis()) }
                    mem.put(key, decodedFromDisk)
                    return@withContext decodedFromDisk
                }
                val bytes = fetchSemaphore.withPermit {
                    runCatching { fetch(url) }.getOrNull()
                } ?: return@withContext null
                if (file != null) runCatching { save(file, bytes) }
                val bitmap = runCatching { decodeBytes(bytes, maxPx, preferRgb565) }.getOrNull() ?: return@withContext null
                mem.put(key, bitmap)
                bitmap
            }
            created.complete(bitmap)
            bitmap
        } catch (t: Throwable) {
            created.complete(null)
            null
        } finally {
            inFlight.remove(key, created)
        }
    }

    private fun fetch(url: String): ByteArray {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 20_000
        val code = conn.responseCode
        if (code !in 200..299) {
            runCatching { conn.errorStream?.close() }
            conn.disconnect()
            throw IllegalStateException("HTTP $code")
        }
        return conn.inputStream.use { it.readBytes() }
    }

    private fun save(file: File, bytes: ByteArray) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        try {
            tmp.writeBytes(bytes)
            if (!tmp.renameTo(file)) {
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
            }
            if (saveCounter.incrementAndGet() % 25 == 0) {
                trimDiskCacheIfNeeded(file.parentFile)
            }
        } finally {
            tmp.delete()
        }
    }

    private fun trimDiskCacheIfNeeded(cacheDir: File?) {
        val files = cacheDir?.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") } ?: return
        var total = files.sumOf { it.length() }
        if (total <= MAX_DISK_BYTES) return
        val sorted = files.sortedBy { it.lastModified() }
        for (f in sorted) {
            if (total <= MAX_DISK_BYTES * 3 / 4) break
            val len = f.length()
            if (f.delete()) total -= len
        }
    }

    private fun decodeFile(file: File, maxPx: Int, preferRgb565: Boolean): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BufferedInputStream(FileInputStream(file), 16 * 1024).use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        val sample = computeSampleSize(bounds.outWidth, bounds.outHeight, maxPx)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            if (preferRgb565) inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BufferedInputStream(FileInputStream(file), 16 * 1024).use {
            BitmapFactory.decodeStream(it, null, opts)
        }
    }

    private fun decodeBytes(bytes: ByteArray, maxPx: Int, preferRgb565: Boolean): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val sample = computeSampleSize(bounds.outWidth, bounds.outHeight, maxPx)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            if (preferRgb565) inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun computeSampleSize(width: Int, height: Int, maxPx: Int): Int {
        val largest = maxOf(width, height)
        var sample = 1
        while (largest / (sample * 2) >= maxPx) sample *= 2
        return sample
    }

    private fun sha256(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
}

package com.sidhant.hume.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object ImageCache {
    private val mem = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    @Volatile
    private var dir: File? = null

    fun init(cacheDir: File) {
        dir = File(cacheDir, "images").apply { mkdirs() }
    }

    fun diskSize(): Long = dir?.walkTopDown()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L

    fun clear() {
        mem.evictAll()
        dir?.listFiles()?.forEach { it.delete() }
    }

    suspend fun load(url: String, maxPx: Int = 512): Bitmap? = withContext(Dispatchers.IO) {
        val key = "$url#$maxPx"
        mem.get(key)?.let { return@withContext it }
        val file = dir?.let { File(it, sha256(key)) }
        val bytes = file?.takeIf { it.isFile && it.length() > 0 }
            ?.let { runCatching { it.readBytes() }.getOrNull() }
            ?: runCatching { fetch(url) }.getOrNull()?.also { b ->
                if (file != null) runCatching { save(file, b) }
            }
            ?: return@withContext null
        val bitmap = runCatching { decode(bytes, maxPx) }.getOrNull() ?: return@withContext null
        mem.put(key, bitmap)
        bitmap
    }

    private fun fetch(url: String): ByteArray {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 20_000
        if (conn.responseCode !in 200..299) throw IllegalStateException("HTTP ${conn.responseCode}")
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
        } finally {
            tmp.delete()
        }
    }

    private fun decode(bytes: ByteArray, maxPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxPx) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun sha256(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
}

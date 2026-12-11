package com.example.media

import android.content.Context
import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebStorage
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class CacheSweepResult(
    val filesRemoved: Int,
    val bytesFreed: Long,
    val cookiesCleared: Boolean = false,
    val summary: String
)

/**
 * Automatic stale temporary cache, WebView HTTP cache/cookie, and memory pool cleaner for AiForge.
 */
object AppCacheCleanupManager {
    private const val TAG = "AiForgeCacheSweep"
    private val _lastSweepSummary = MutableStateFlow("Cache healthy • Ready for auto-sweep")
    val lastSweepSummary: StateFlow<String> = _lastSweepSummary.asStateFlow()

    suspend fun pruneStaleCaches(
        context: Context,
        maxAgeHours: Long = 24L,
        forceTempPurge: Boolean = false
    ): CacheSweepResult = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val now = System.currentTimeMillis()
        val cutoffMillis = if (forceTempPurge) Long.MAX_VALUE else now - (maxAgeHours * 60L * 60L * 1000L)
        var removedCount = 0
        var freedBytes = 0L

        val cacheRoots = listOfNotNull(appContext.cacheDir, appContext.externalCacheDir)
        cacheRoots.forEach { root ->
            if (root.exists()) {
                val stats = sweepDirectory(root, cutoffMillis, preserveRoot = true, includeWebCaches = forceTempPurge)
                removedCount += stats.first
                freedBytes += stats.second
            }
        }

        if (forceTempPurge) {
            runCatching { BitmapPoolManager.clear() }
        }

        val freedKb = freedBytes / 1024L
        val summaryText = if (removedCount > 0) {
            "Auto-swept $removedCount stale cache item(s) (${freedKb} KB freed)"
        } else {
            "Cache clean • 0 stale temp items (> ${maxAgeHours}h)"
        }
        _lastSweepSummary.value = summaryText
        Log.d(TAG, summaryText)
        CacheSweepResult(
            filesRemoved = removedCount,
            bytesFreed = freedBytes,
            cookiesCleared = false,
            summary = summaryText
        )
    }

    /**
     * Clears WebView HTTP caches, expired/stale cookies, WebStorage, BitmapPool, and temporary cache files
     * without erasing user-created Room/Firestore records.
     */
    suspend fun clearAllCachesAndCookies(context: Context): CacheSweepResult {
        val fileSweep = pruneStaleCaches(context, maxAgeHours = 0L, forceTempPurge = true)
        var cookiesCleared = false
        withContext(Dispatchers.Main.immediate) {
            runCatching {
                val cookieManager = CookieManager.getInstance()
                cookieManager.removeAllCookies(null)
                cookieManager.flush()
                cookiesCleared = true
            }
            runCatching {
                WebStorage.getInstance().deleteAllData()
            }
        }
        val freedKb = fileSweep.bytesFreed / 1024L
        val summary = "Cleared ${fileSweep.filesRemoved} cache item(s) (${freedKb} KB) + WebView cookies & storage"
        _lastSweepSummary.value = summary
        return fileSweep.copy(cookiesCleared = cookiesCleared, summary = summary)
    }

    private fun sweepDirectory(
        dir: File,
        cutoffMillis: Long,
        preserveRoot: Boolean,
        includeWebCaches: Boolean = false
    ): Pair<Int, Long> {
        var count = 0
        var bytes = 0L
        val children = dir.listFiles() ?: return 0 to 0L
        for (child in children) {
            val nameLower = child.name.lowercase()
            if (nameLower.contains("datastore") || nameLower.contains("shared_prefs")) {
                continue
            }
            if (!includeWebCaches && nameLower.contains("cookie")) {
                continue
            }
            if (child.isDirectory) {
                val sub = sweepDirectory(child, cutoffMillis, preserveRoot = false, includeWebCaches = includeWebCaches)
                count += sub.first
                bytes += sub.second
                if (!preserveRoot && (child.listFiles()?.isEmpty() == true) && child.lastModified() < cutoffMillis) {
                    runCatching { child.delete() }
                }
            } else if (child.lastModified() < cutoffMillis || nameLower.endsWith(".tmp")) {
                val len = child.length().coerceAtLeast(0L)
                if (runCatching { child.delete() }.getOrDefault(false)) {
                    count++
                    bytes += len
                }
            }
        }
        return count to bytes
    }
}

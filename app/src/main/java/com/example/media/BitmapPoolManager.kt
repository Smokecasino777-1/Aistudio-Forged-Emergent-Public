package com.example.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import android.util.LruCache
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.atomic.AtomicInteger

data class BitmapPoolStats(
    val reusedCount: Int,
    val allocatedCount: Int,
    val pooledReusableCount: Int,
    val cachedThumbnailsCount: Int
)

/**
 * Memory-optimized Custom Bitmap Pooling System for high-fidelity Library grid thumbnails.
 * Prevents UI jank during rapid scrolling by:
 * 1. Reusing mutable Bitmap memory allocations via [BitmapFactory.Options.inBitmap] and dimension-keyed queues.
 * 2. Maintaining a fast in-memory [LruCache] that automatically recycles evicted thumbnails back into the reusable pool.
 */
object BitmapPoolManager {
    private const val TAG = "BitmapPool"
    private const val MAX_POOL_SIZE = 16
    private const val MAX_THUMB_CACHE_ENTRIES = 24

    const val THUMB_SIZE_PX = 512

    private val pool = ConcurrentHashMap<String, LinkedBlockingQueue<Bitmap>>()
    private val reusedCounter = AtomicInteger(0)
    private val allocatedCounter = AtomicInteger(0)

    private val thumbnailCache = object : LruCache<String, Bitmap>(MAX_THUMB_CACHE_ENTRIES) {
        override fun entryRemoved(
            evicted: Boolean,
            key: String?,
            oldValue: Bitmap?,
            newValue: Bitmap?
        ) {
            if (evicted && oldValue != null && oldValue !== newValue) {
                release(oldValue)
            }
        }
    }

    /**
     * Retrieves a mutable bitmap from the pool or allocates a new one if no compatible buffer is available.
     */
    fun acquire(width: Int, height: Int, config: Bitmap.Config = Bitmap.Config.ARGB_8888): Bitmap {
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        val key = "${safeW}x${safeH}_${config.name}"
        val queue = pool.getOrPut(key) { LinkedBlockingQueue() }

        while (true) {
            val candidate = queue.poll() ?: break
            if (!candidate.isRecycled && candidate.isMutable &&
                candidate.width == safeW && candidate.height == safeH
            ) {
                reusedCounter.incrementAndGet()
                candidate.eraseColor(android.graphics.Color.TRANSPARENT)
                Log.d(TAG, "Reusing bitmap from pool: $key")
                return candidate
            }
        }

        allocatedCounter.incrementAndGet()
        Log.d(TAG, "Allocating new bitmap for pool: $key")
        return runCatching {
            Bitmap.createBitmap(safeW, safeH, config)
        }.getOrElse {
            Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        }
    }

    /**
     * Returns a mutable bitmap to the pool for future reuse instead of letting GC collect it.
     */
    fun release(bitmap: Bitmap) {
        if (bitmap.isRecycled || !bitmap.isMutable) return

        val key = "${bitmap.width}x${bitmap.height}_${bitmap.config?.name ?: "ARGB_8888"}"
        val queue = pool.getOrPut(key) { LinkedBlockingQueue() }

        if (queue.size < MAX_POOL_SIZE && !queue.contains(bitmap)) {
            Log.d(TAG, "Returning bitmap to pool: $key")
            queue.offer(bitmap)
        } else if (!queue.contains(bitmap)) {
            Log.d(TAG, "Pool full for $key, recycling bitmap")
            runCatching { bitmap.recycle() }
        }
    }

    /**
     * Decodes a sampled thumbnail from disk using a pooled [BitmapFactory.Options.inBitmap] buffer
     * and caches the decoded result for zero-jank Library grid scrolling.
     */
    fun decodeSampledBitmapFromFile(
        path: String,
        reqWidth: Int = THUMB_SIZE_PX,
        reqHeight: Int = THUMB_SIZE_PX
    ): Bitmap? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists() || file.length() <= 0L) return null

        val cacheKey = "${path}_${reqWidth}x${reqHeight}_${file.lastModified()}"
        synchronized(thumbnailCache) {
            val cached = thumbnailCache.get(cacheKey)
            if (cached != null && !cached.isRecycled) {
                reusedCounter.incrementAndGet()
                return cached
            }
        }

        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(path, boundsOptions)
        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return null

        val sampleSize = calculateInSampleSize(boundsOptions, reqWidth, reqHeight)
        val targetW = (boundsOptions.outWidth / sampleSize).coerceAtLeast(1)
        val targetH = (boundsOptions.outHeight / sampleSize).coerceAtLeast(1)

        val reusableCandidate = acquire(targetW, targetH, Bitmap.Config.ARGB_8888)
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inJustDecodeBounds = false
            inMutable = true
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inBitmap = reusableCandidate
        }

        val decoded = runCatching {
            BitmapFactory.decodeFile(path, decodeOptions)
        }.getOrElse {
            // If inBitmap reuse failed due to format mismatch, return candidate to pool and decode cleanly
            release(reusableCandidate)
            runCatching {
                val fallbackOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inMutable = true
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeFile(path, fallbackOpts)
            }.getOrNull()
        }

        if (decoded != null) {
            if (decoded !== reusableCandidate) {
                release(reusableCandidate)
            }
            synchronized(thumbnailCache) {
                thumbnailCache.put(cacheKey, decoded)
            }
        } else {
            release(reusableCandidate)
        }
        return decoded
    }

    fun getStats(): BitmapPoolStats {
        val pooledCount = pool.values.sumOf { it.size }
        val cachedCount = synchronized(thumbnailCache) { thumbnailCache.size() }
        return BitmapPoolStats(
            reusedCount = reusedCounter.get(),
            allocatedCount = allocatedCounter.get(),
            pooledReusableCount = pooledCount,
            cachedThumbnailsCount = cachedCount
        )
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val (height: Int, width: Int) = options.run { outHeight to outWidth }
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            val halfHeight: Int = height / 2
            val halfWidth: Int = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    fun clear() {
        synchronized(thumbnailCache) {
            thumbnailCache.evictAll()
        }
        pool.values.forEach { queue ->
            while (true) {
                val bmp = queue.poll() ?: break
                runCatching { if (!bmp.isRecycled) bmp.recycle() }
            }
        }
        pool.clear()
    }
}

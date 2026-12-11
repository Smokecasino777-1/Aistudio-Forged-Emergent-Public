package com.example.data.local

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LibraryCacheStats(
    val totalCachedItems: Int = 0,
    val syncedItemsCount: Int = 0,
    val unsyncedItemsCount: Int = 0,
    val favoriteCount: Int = 0,
    val isOfflineMode: Boolean = false,
    val lastCacheRefreshTimestamp: Long = 0L
)

/**
 * LibraryCacheManager coordinates Room caching strategy for frequently accessed Library metadata,
 * ensuring the app remains fully responsive and usable in low-connectivity or offline scenarios.
 */
class LibraryCacheManager(context: Context) {
    private val appContext = context.applicationContext
    private val creationDao = CreationDatabase.getDatabase(appContext).creationDao()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _cacheStats = MutableStateFlow(LibraryCacheStats())
    val cacheStats: StateFlow<LibraryCacheStats> = _cacheStats.asStateFlow()

    init {
        refreshCacheStats()
    }

    fun getAllCreationsCached(): Flow<List<Creation>> {
        return creationDao.getAllCreations()
    }

    fun getCreationsByTypeCached(type: String): Flow<List<Creation>> {
        return creationDao.getCreationsByType(type)
    }

    fun searchCreationsCached(query: String): Flow<List<Creation>> {
        return creationDao.searchCreations(query)
    }

    fun refreshCacheStats() {
        scope.launch {
            runCatching {
                val total = creationDao.countCreations()
                val synced = creationDao.countSyncedCreations()
                val unsynced = total - synced
                _cacheStats.value = LibraryCacheStats(
                    totalCachedItems = total,
                    syncedItemsCount = synced,
                    unsyncedItemsCount = unsynced.coerceAtLeast(0),
                    favoriteCount = 0,
                    isOfflineMode = false,
                    lastCacheRefreshTimestamp = System.currentTimeMillis()
                )
            }.onFailure { e ->
                Log.w("LibraryCacheManager", "Failed to refresh cache stats: ${e.message}")
            }
        }
    }

    suspend fun cacheNewCreation(creation: Creation): Long = withContext(Dispatchers.IO) {
        val id = creationDao.insertCreation(creation)
        refreshCacheStats()
        id
    }

    suspend fun cacheBatchCreations(creations: List<Creation>) = withContext(Dispatchers.IO) {
        creationDao.insertAll(creations)
        refreshCacheStats()
    }

    suspend fun deleteCachedCreation(creation: Creation) = withContext(Dispatchers.IO) {
        creationDao.deleteCreation(creation)
        refreshCacheStats()
    }
}

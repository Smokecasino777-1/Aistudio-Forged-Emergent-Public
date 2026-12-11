package com.example.data.repository

import android.content.Context
import com.example.data.local.Creation
import com.example.data.local.CreationDao
import com.example.data.local.SearchHistoryEntity
import com.example.library.CreationMediaExporter
import com.example.library.StarterProjectTemplate
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class CreationWithMedia(
    val creation: Creation,
    val resolvedThumbnailFile: File?,
    val isMediaStoreExported: Boolean
)

/**
 * Repository pattern bridging Room database local cache with Android MediaStore files
 * and local file system artwork caches, allowing instant Library UI population while
 * background Firebase synchronization executes asynchronously.
 */
class CreationRepository(
    private val creationDao: CreationDao
) {
    /**
     * Observes all creations from the local Room cache and maps each creation to a [CreationWithMedia]
     * item with resolved artwork/thumbnail file paths for instant, offline-first grid rendering.
     */
    fun getCreationsWithMediaFlow(context: Context): Flow<List<CreationWithMedia>> {
        val appContext = context.applicationContext
        return creationDao.getAllCreations().map { creations ->
            mapCreationsToMedia(appContext, creations)
        }
    }

    /**
     * Observes the local Room database cache of recent projects (default top 20)
     * so the Library View populates immediately on launch before background Firebase sync completes.
     */
    fun getRecentProjectsCacheFlow(context: Context, limit: Int = 20): Flow<List<CreationWithMedia>> {
        val appContext = context.applicationContext
        return creationDao.getRecentProjectsCache(limit).map { creations ->
            mapCreationsToMedia(appContext, creations)
        }
    }

    /**
     * Observes creations filtered by a specific folder name from the local Room cache.
     */
    fun getCreationsByFolderWithMedia(context: Context, folderName: String): Flow<List<CreationWithMedia>> {
        val appContext = context.applicationContext
        val flow = if (folderName == "ALL" || folderName == "All Folders") {
            creationDao.getAllCreations()
        } else {
            creationDao.getCreationsByFolder(folderName)
        }
        return flow.map { creations ->
            mapCreationsToMedia(appContext, creations)
        }
    }

    /**
     * Search creations by query string and map to resolved media items.
     */
    fun searchCreationsWithMedia(context: Context, query: String): Flow<List<CreationWithMedia>> {
        val appContext = context.applicationContext
        return creationDao.searchCreations(query).map { creations ->
            mapCreationsToMedia(appContext, creations)
        }
    }

    /**
     * Filter creations by type ("IMAGE", "VIDEO", "MODEL_3D", "MUSIC", "AVATAR").
     */
    fun getCreationsByTypeWithMedia(context: Context, typeFilter: String): Flow<List<CreationWithMedia>> {
        val appContext = context.applicationContext
        val flow = if (typeFilter == "ALL") creationDao.getAllCreations() else creationDao.getCreationsByType(typeFilter)
        return flow.map { creations ->
            mapCreationsToMedia(appContext, creations)
        }
    }

    /**
     * Observes Room SearchHistory suggestions matching [prefix] (or the most recent queries if [prefix] is blank).
     */
    fun getSearchSuggestionsFlow(prefix: String, limit: Int = 6): Flow<List<SearchHistoryEntity>> {
        val trimmed = prefix.trim()
        return if (trimmed.isEmpty()) {
            creationDao.getRecentSearchHistory(limit)
        } else {
            creationDao.getSearchSuggestions(trimmed, limit)
        }
    }

    /**
     * Persists or updates a search query in the local Room SearchHistory table.
     */
    suspend fun recordSearchQuery(rawQuery: String) = withContext(Dispatchers.IO) {
        val cleaned = rawQuery.trim()
        if (cleaned.length < 2) return@withContext
        val existing = creationDao.getSearchHistoryByQuery(cleaned)
        val entry = SearchHistoryEntity(
            query = cleaned,
            lastUsedAt = System.currentTimeMillis(),
            useCount = (existing?.useCount ?: 0) + 1
        )
        creationDao.insertSearchHistory(entry)
    }

    suspend fun deleteSearchHistoryQuery(query: String) = withContext(Dispatchers.IO) {
        creationDao.deleteSearchHistoryQuery(query)
    }

    suspend fun clearAllSearchHistory() = withContext(Dispatchers.IO) {
        creationDao.clearAllSearchHistory()
    }

    private fun mapCreationsToMedia(appContext: Context, creations: List<Creation>): List<CreationWithMedia> {
        return creations.map { creation ->
            val resolvedFile = runCatching {
                CreationMediaExporter.ensureCreationImageFile(appContext, creation)
            }.getOrNull()

            val isExported = creation.localFilePath.contains("AiForge") ||
                (resolvedFile != null && resolvedFile.exists() && resolvedFile.length() > 0)

            CreationWithMedia(
                creation = creation,
                resolvedThumbnailFile = resolvedFile,
                isMediaStoreExported = isExported
            )
        }
    }

    suspend fun insertCreation(creation: Creation): Long = withContext(Dispatchers.IO) {
        creationDao.insertCreation(creation)
    }

    suspend fun deleteCreation(creation: Creation) = withContext(Dispatchers.IO) {
        creationDao.deleteCreation(creation)
    }

    /**
     * Batch-deletes multiple creations from both device storage and the local Room database in a single action.
     */
    suspend fun batchDeleteCreations(context: Context, items: List<Creation>): Int = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext 0
        val creationsDir = File(context.applicationContext.filesDir, "creations")
        for (item in items) {
            if (item.localFilePath.isNotBlank()) {
                runCatching {
                    val file = File(item.localFilePath)
                    if (file.exists()) file.delete()
                }
            }
            runCatching {
                val fallbackArt = File(creationsDir, "forge_artwork_${item.id.coerceAtLeast(1)}_${item.timestamp}.png")
                if (fallbackArt.exists()) fallbackArt.delete()
            }
        }
        val ids = items.map { it.id }
        creationDao.deleteCreationsByIds(ids)
        ids.size
    }

    /**
     * Batch-moves multiple creations to a target folder in the local Room database in a single action.
     */
    suspend fun batchMoveToFolder(ids: List<Long>, targetFolder: String) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        creationDao.moveCreationsToFolder(ids, targetFolder)
    }

    /**
     * Instantiates a pre-built CAD or Video starter project skeleton into the local Room cache
     * and generates its physical preview/asset file on disk.
     */
    suspend fun instantiateStarterTemplate(
        context: Context,
        template: StarterProjectTemplate
    ): Creation = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val creationsDir = File(appContext.filesDir, "creations").apply {
            if (!exists()) mkdirs()
        }
        val draftCreation = template.toRoomCreation(creationsDir)
        CreationMediaExporter.ensureCreationImageFile(appContext, draftCreation)
        if (draftCreation.type == "VIDEO") {
            CreationMediaExporter.ensureCreationVideoFile(appContext, draftCreation)
        }
        val newId = creationDao.insertCreation(draftCreation)
        draftCreation.copy(id = newId)
    }

    suspend fun exportCreationToMediaStore(context: Context, creation: Creation): Result<String> = withContext(Dispatchers.IO) {
        CreationMediaExporter.exportCreationToGallery(context.applicationContext, creation)
    }
}


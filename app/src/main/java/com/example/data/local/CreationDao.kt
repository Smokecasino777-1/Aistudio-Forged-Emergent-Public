package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for interacting with the 'Creations' table in Room.
 */
@Dao
interface CreationDao {

    @Query("SELECT * FROM Creations ORDER BY timestamp DESC")
    fun getAllCreations(): Flow<List<Creation>>

    @Query("SELECT * FROM Creations ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentProjectsCache(limit: Int = 20): Flow<List<Creation>>

    @Query("SELECT * FROM Creations WHERE folder_name = :folder ORDER BY timestamp DESC")
    fun getCreationsByFolder(folder: String): Flow<List<Creation>>

    @Query("SELECT * FROM Creations ORDER BY timestamp DESC")
    suspend fun getAllCreationsList(): List<Creation>

    @Query("SELECT * FROM Creations WHERE type = :type ORDER BY timestamp DESC")
    fun getCreationsByType(type: String): Flow<List<Creation>>

    @Query("SELECT * FROM Creations WHERE title LIKE '%' || :query || '%' OR prompt LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    fun searchCreations(query: String): Flow<List<Creation>>

    @Query("SELECT * FROM Creations WHERE is_synced = 0 ORDER BY timestamp DESC")
    fun getUnsyncedCreations(): Flow<List<Creation>>

    @Query("SELECT * FROM Creations WHERE id = :id LIMIT 1")
    suspend fun getCreationById(id: Long): Creation?

    @Query("SELECT * FROM Creations WHERE local_file_path = :path LIMIT 1")
    suspend fun getCreationByLocalFilePath(path: String): Creation?

    @Query("SELECT * FROM Creations WHERE cloud_id = :cloudId LIMIT 1")
    suspend fun getCreationByCloudId(cloudId: String): Creation?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreation(creation: Creation): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(creations: List<Creation>): List<Long>

    @Update
    suspend fun updateCreation(creation: Creation)

    @Delete
    suspend fun deleteCreation(creation: Creation)

    @Query("DELETE FROM Creations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM Creations WHERE id IN (:ids)")
    suspend fun deleteCreationsByIds(ids: List<Long>)

    @Query("UPDATE Creations SET folder_name = :targetFolder, is_synced = 0 WHERE id IN (:ids)")
    suspend fun moveCreationsToFolder(ids: List<Long>, targetFolder: String)

    @Query("DELETE FROM Creations")
    suspend fun deleteAllCreations()

    @Query("UPDATE Creations SET is_synced = 1, cloud_id = :cloudId, last_synced_at = :syncTime WHERE id = :id")
    suspend fun markAsSynced(id: Long, cloudId: String, syncTime: Long)

    @Query("SELECT COUNT(*) FROM Creations")
    suspend fun countCreations(): Int

    @Query("SELECT COUNT(*) FROM Creations WHERE is_synced = 1")
    suspend fun countSyncedCreations(): Int

    // --- Search History Room Queries ---

    @Query("SELECT * FROM SearchHistory ORDER BY last_used_at DESC LIMIT :limit")
    fun getRecentSearchHistory(limit: Int = 8): Flow<List<SearchHistoryEntity>>

    @Query("SELECT * FROM SearchHistory WHERE query LIKE '%' || :prefix || '%' ORDER BY last_used_at DESC LIMIT :limit")
    fun getSearchSuggestions(prefix: String, limit: Int = 6): Flow<List<SearchHistoryEntity>>

    @Query("SELECT * FROM SearchHistory WHERE query = :query LIMIT 1")
    suspend fun getSearchHistoryByQuery(query: String): SearchHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchHistory(entry: SearchHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSearchHistory(entries: List<SearchHistoryEntity>)

    @Query("DELETE FROM SearchHistory WHERE query = :query")
    suspend fun deleteSearchHistoryQuery(query: String)

    @Query("DELETE FROM SearchHistory")
    suspend fun clearAllSearchHistory()

    // --- Active Project 30s Auto-Save Room Queries ---

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAutoSaveState(state: AutoSaveProjectStateEntity)

    @Query("SELECT * FROM ActiveProjectAutoSave WHERE workspace_id = :workspaceId LIMIT 1")
    suspend fun getAutoSaveState(workspaceId: String): AutoSaveProjectStateEntity?

    @Query("SELECT * FROM ActiveProjectAutoSave ORDER BY last_saved_timestamp DESC")
    fun observeAllAutoSaveStates(): Flow<List<AutoSaveProjectStateEntity>>
}



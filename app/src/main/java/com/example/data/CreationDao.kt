package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for interacting with the 'Creations' table.
 */
@Dao
interface CreationDao {
    @Query("SELECT * FROM Creations ORDER BY timestamp DESC")
    fun getAllCreations(): Flow<List<CreationEntity>>

    @Query("SELECT * FROM Creations WHERE type = :type ORDER BY timestamp DESC")
    fun getCreationsByType(type: String): Flow<List<CreationEntity>>

    @Query("SELECT * FROM Creations WHERE title LIKE '%' || :query || '%' OR prompt LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    fun searchCreations(query: String): Flow<List<CreationEntity>>

    @Query("SELECT * FROM Creations WHERE id = :id LIMIT 1")
    suspend fun getCreationById(id: Long): CreationEntity?

    @Query("SELECT * FROM Creations WHERE local_file_path = :path LIMIT 1")
    suspend fun getCreationByLocalFilePath(path: String): CreationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreation(creation: CreationEntity): Long

    @Update
    suspend fun updateCreation(creation: CreationEntity)

    @Delete
    suspend fun deleteCreation(creation: CreationEntity)

    @Query("DELETE FROM Creations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM Creations")
    suspend fun countCreations(): Int
}

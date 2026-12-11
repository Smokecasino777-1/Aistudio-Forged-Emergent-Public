package com.example.data

import kotlinx.coroutines.flow.Flow

/**
 * Repository pattern implementation for abstracting Creations database access.
 */
class CreationRepository(private val creationDao: CreationDao) {

    val allCreations: Flow<List<CreationEntity>> = creationDao.getAllCreations()

    fun getCreationsByType(type: String): Flow<List<CreationEntity>> {
        return creationDao.getCreationsByType(type)
    }

    fun searchCreations(query: String): Flow<List<CreationEntity>> {
        return creationDao.searchCreations(query)
    }

    suspend fun getCreationById(id: Long): CreationEntity? {
        return creationDao.getCreationById(id)
    }

    suspend fun getCreationByLocalFilePath(path: String): CreationEntity? {
        return creationDao.getCreationByLocalFilePath(path)
    }

    suspend fun insertCreation(creation: CreationEntity): Long {
        return creationDao.insertCreation(creation)
    }

    suspend fun updateCreation(creation: CreationEntity) {
        creationDao.updateCreation(creation)
    }

    suspend fun deleteCreation(creation: CreationEntity) {
        creationDao.deleteCreation(creation)
    }

    suspend fun deleteById(id: Long) {
        creationDao.deleteById(id)
    }

    suspend fun countCreations(): Int {
        return creationDao.countCreations()
    }
}

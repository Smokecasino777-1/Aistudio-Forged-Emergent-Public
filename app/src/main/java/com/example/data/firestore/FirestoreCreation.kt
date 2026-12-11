package com.example.data.firestore

import com.example.data.local.Creation
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Type-safe Firestore entity for Creation metadata synchronized in the cloud.
 * Follows zero-trust schema and Kotlin no-arg reflection requirements.
 */
@IgnoreExtraProperties
data class FirestoreCreation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val type: String = "IMAGE",
    val prompt: String = "",
    val timestamp: Long = 0L,
    val localFilePath: String = "",
    val parameters: String = "",
    val previewColorHex: String = "#00F0FF",
    val isFavorite: Boolean = false,
    val folderName: String = "All Assets",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    /**
     * Converts to local Room Creation entity.
     */
    fun toRoomCreation(): Creation {
        return Creation(
            title = title,
            type = type,
            prompt = prompt,
            timestamp = timestamp,
            localFilePath = localFilePath,
            parameters = parameters,
            previewColorHex = previewColorHex,
            isFavorite = isFavorite,
            isSynced = true,
            cloudId = id,
            lastSyncedAt = updatedAt?.toDate()?.time ?: createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            folderName = folderName.ifBlank { "All Assets" }
        )
    }

    companion object {
        /**
         * Creates a FirestoreCreation from a local Room Creation.
         */
        fun fromRoomCreation(roomCreation: Creation, userId: String): FirestoreCreation {
            return FirestoreCreation(
                id = roomCreation.cloudId ?: "",
                userId = userId,
                title = roomCreation.title,
                type = roomCreation.type,
                prompt = roomCreation.prompt,
                timestamp = roomCreation.timestamp,
                localFilePath = roomCreation.localFilePath,
                parameters = roomCreation.parameters,
                previewColorHex = roomCreation.previewColorHex,
                isFavorite = roomCreation.isFavorite,
                folderName = roomCreation.folderName
            )
        }
    }
}

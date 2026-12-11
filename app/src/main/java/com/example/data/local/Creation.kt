package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room Data Entity representing the 'Creations' table to store content metadata,
 * including type, prompt, timestamp, local file path, and cloud synchronization state,
 * optimized with indices for fast offline-first caching and retrieval in low-connectivity scenarios.
 */
@Entity(
    tableName = "Creations",
    indices = [
        Index(value = ["type"]),
        Index(value = ["is_synced"]),
        Index(value = ["timestamp"]),
        Index(value = ["is_favorite"]),
        Index(value = ["folder_name"])
    ]
)
data class Creation(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "title")
    val title: String,

    @ColumnInfo(name = "type")
    val type: String, // e.g. IMAGE, VIDEO, MODEL_3D, MUSIC, AVATAR

    @ColumnInfo(name = "prompt")
    val prompt: String,

    @ColumnInfo(name = "timestamp")
    val timestamp: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "local_file_path")
    val localFilePath: String = "",

    @ColumnInfo(name = "parameters")
    val parameters: String = "",

    @ColumnInfo(name = "preview_color_hex")
    val previewColorHex: String = "#00F0FF",

    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean = false,

    @ColumnInfo(name = "is_synced")
    val isSynced: Boolean = false,

    @ColumnInfo(name = "cloud_id")
    val cloudId: String? = null,

    @ColumnInfo(name = "last_synced_at")
    val lastSyncedAt: Long? = null,

    @ColumnInfo(name = "folder_name")
    val folderName: String = "All Assets"
) {
    val assetUri: String
        get() = localFilePath
}

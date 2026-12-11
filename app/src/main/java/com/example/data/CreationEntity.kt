package com.example.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room Entity representing the 'Creations' table to store metadata of generated content,
 * including type, prompt, timestamp, and local file path.
 */
@Entity(tableName = "Creations")
data class CreationEntity(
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
    val parameters: String = "", // e.g. JSON or formatted resolution/aspect ratio/tempo

    @ColumnInfo(name = "preview_color_hex")
    val previewColorHex: String = "#00F0FF",

    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean = false
) {
    // Backwards-compatible alias for localFilePath
    val assetUri: String
        get() = localFilePath
}

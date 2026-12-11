package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room Entity storing the periodic 30-second auto-save snapshot of an active project
 * (Video Timeline or 3D CAD Workspace) to prevent data loss.
 */
@Entity(tableName = "ActiveProjectAutoSave")
data class AutoSaveProjectStateEntity(
    @PrimaryKey
    @ColumnInfo(name = "workspace_id")
    val workspaceId: String, // "VIDEO_TIMELINE" or "CAD_3D_WORKSPACE"

    @ColumnInfo(name = "project_title")
    val projectTitle: String,

    @ColumnInfo(name = "workspace_type")
    val workspaceType: String, // "VIDEO" or "MODEL_3D"

    @ColumnInfo(name = "serialized_payload_json")
    val serializedPayloadJson: String,

    @ColumnInfo(name = "last_saved_timestamp")
    val lastSavedTimestamp: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "auto_save_count")
    val autoSaveCount: Int = 1
)

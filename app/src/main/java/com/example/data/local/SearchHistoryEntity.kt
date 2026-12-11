package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room Entity storing user search queries in the Library View so previous searches
 * can be suggested in real time as the user types.
 */
@Entity(
    tableName = "SearchHistory",
    indices = [
        Index(value = ["last_used_at"])
    ]
)
data class SearchHistoryEntity(
    @PrimaryKey
    @ColumnInfo(name = "query")
    val query: String,

    @ColumnInfo(name = "last_used_at")
    val lastUsedAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "use_count")
    val useCount: Int = 1
)

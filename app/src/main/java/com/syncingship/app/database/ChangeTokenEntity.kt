package com.syncingship.app.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity to store change tokens for tracking Samsung Health data changes
 * Used for efficient incremental sync
 */
@Entity(tableName = "change_tokens")
data class ChangeTokenEntity(
    @PrimaryKey
    val dataType: String,  // e.g., "EXERCISE", "STEP", "HEART_RATE"
    val token: String,     // The change token from Samsung Health SDK
    val lastSyncTime: Long = System.currentTimeMillis()
)

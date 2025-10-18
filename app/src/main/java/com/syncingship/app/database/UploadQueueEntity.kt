package com.syncingship.app.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "upload_queue")
data class UploadQueueEntity(
    @PrimaryKey
    val exerciseId: String,
    val exerciseName: String,
    val exerciseType: String,
    val startTime: Long,
    val endTime: Long,
    val distance: Float,
    val calories: Float,
    val status: UploadStatus,
    val retryCount: Int = 0,
    val lastAttempt: Long? = null,
    val errorMessage: String? = null,
    val stravaActivityId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val gpxData: String? = null  // Store complete GPX content for background upload
)

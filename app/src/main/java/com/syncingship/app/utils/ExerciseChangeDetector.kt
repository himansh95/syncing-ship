package com.syncingship.app.utils

import android.content.Context
import com.samsung.android.sdk.health.data.HealthDataStore
import com.samsung.android.sdk.health.data.data.ChangeType
import com.samsung.android.sdk.health.data.data.HealthDataPoint
import com.samsung.android.sdk.health.data.request.DataTypes
import com.samsung.android.sdk.health.data.request.InstantTimeFilter
import com.syncingship.app.database.ChangeTokenEntity
import com.syncingship.app.database.UploadQueueDatabase
import com.syncingship.app.database.UploadQueueEntity
import com.syncingship.app.database.UploadStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant

/**
 * Service to detect and queue new exercises from Samsung Health using ChangeReadable interface
 * This allows efficient incremental sync without reading all data
 */
class ExerciseChangeDetector(
    private val context: Context,
    private val healthDataStore: HealthDataStore
) {
    private val TAG = "ExerciseChangeDetector"
    private val database = UploadQueueDatabase.getDatabase(context)
    private val uploadDao = database.uploadQueueDao()
    private val tokenDao = database.changeTokenDao()
    private val fileLogger = FileLogger(context)
    private val syncPreferences = SyncPreferences(context)
    
    companion object {
        private const val DATA_TYPE_KEY = "EXERCISE"
    }
    
    /**
     * Detect new or modified exercises since last sync and add them to upload queue
     * Returns the number of new exercises detected
     */
    suspend fun detectAndQueueNewExercises(): Int = withContext(Dispatchers.IO) {
        try {
            fileLogger.separator()
            fileLogger.i(TAG, "🔄 === CHANGE DETECTION START ===")
            
            // Get the last page token
            val lastToken = tokenDao.getTokenString(DATA_TYPE_KEY)
            if (lastToken != null) {
                fileLogger.i(TAG, "📖 Retrieved stored token: $lastToken")
            } else {
                fileLogger.i(TAG, "🆕 No stored token - FIRST SYNC")
            }
            
            // Build change request using the correct API
            val changeRequest = if (lastToken != null) {
                // Incremental sync - only get changes since last token
                DataTypes.EXERCISE.changedDataRequestBuilder
                    .setPageToken(lastToken)
                    .setPageSize(100)
                    .build()
            } else {
                // First sync or no token - get changes from last fetch time
                val lastFetchTime = syncPreferences.lastSamsungHealthFetchTime
                val fetchFrom = if (lastFetchTime > 0) {
                    // Fetch from last stored time
                    Instant.ofEpochMilli(lastFetchTime)
                } else {
                    // Very first sync - get changes from last 2 hours
                    Instant.now().minusSeconds(2 * 60 * 60)
                }
                val now = Instant.now()
                val timeFilter = InstantTimeFilter.of(fetchFrom, now)
                fileLogger.d(TAG, "Fetching changes from ${fetchFrom} to ${now}")
                DataTypes.EXERCISE.changedDataRequestBuilder
                    .setChangeTimeFilter(timeFilter)
                    .setPageSize(100)
                    .build()
            }
            
            // Read changes from Samsung Health
            val changeResponse = healthDataStore.readChanges(changeRequest)
            
            // Get data and next page token
            val changes = changeResponse.dataList
            val nextToken = changeResponse.pageToken
            
            fileLogger.i(TAG, "📊 Received ${changes.size} changes from Samsung Health")
            fileLogger.d(TAG, "Next page token: ${nextToken ?: "none"}")
            
            // Diagnose why we might not have a token
            if (nextToken == null) {
                if (changes.isEmpty()) {
                    fileLogger.i(TAG, "⚠️ No token received - Reason: No changes available (normal if no new exercises)")
                } else {
                    fileLogger.i(TAG, "✅ No token received - Reason: All changes retrieved in single page (${changes.size} changes)")
                }
                fileLogger.i(TAG, "Will use previous token: $lastToken for next sync")
            } else {
                // Save the new token for next sync
                val tokenEntity = ChangeTokenEntity(
                    dataType = DATA_TYPE_KEY,
                    token = nextToken
                )
                tokenDao.saveToken(tokenEntity)
                fileLogger.i(TAG, "💾 SAVED new page token: $nextToken")
                
                // Verify it was saved by reading it back
                val verifyToken = tokenDao.getTokenString(DATA_TYPE_KEY)
                fileLogger.i(TAG, "✅ VERIFIED token read back: $verifyToken")
            }
            
            // Process changes
            var queuedCount = 0
            var upsertCount = 0
            var deleteCount = 0
            var skippedCount = 0
            
            changes.forEach { change ->
                try {
                    when (change.changeType) {
                        ChangeType.UPSERT -> {
                            upsertCount++
                            // New or modified exercise
                            val exerciseData = change.upsertDataPoint
                            if (exerciseData != null) {
                                val hasLocation = shouldQueueExercise(exerciseData)
                                fileLogger.d(TAG, "Processing UPSERT: hasLocation=$hasLocation, startTime=${exerciseData.startTime}")
                                
                                if (hasLocation) {
                                    val queued = queueExerciseForUpload(exerciseData)
                                    if (queued) {
                                        queuedCount++
                                    }
                                } else {
                                    skippedCount++
                                    fileLogger.w(TAG, "Skipped exercise without location data")
                                }
                            } else {
                                fileLogger.w(TAG, "UPSERT change has null data point")
                            }
                        }
                        ChangeType.DELETE -> {
                            deleteCount++
                            // Exercise was deleted
                            val deletedUid = change.deleteDataUid
                            if (deletedUid != null) {
                                val exerciseId = generateExerciseId(deletedUid)
                                val existing = uploadDao.getByExerciseId(exerciseId)
                                if (existing != null) {
                                    fileLogger.d(TAG, "Removing deleted exercise from queue: $exerciseId")
                                    uploadDao.delete(existing)
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    fileLogger.e(TAG, "Error processing change", e)
                }
            }
            
            fileLogger.i(TAG, "Change detection summary: ${changes.size} total, $upsertCount upserts, $deleteCount deletes, $queuedCount queued, $skippedCount skipped")
            
            // Update the last fetch timestamp
            syncPreferences.lastSamsungHealthFetchTime = System.currentTimeMillis()
            fileLogger.d(TAG, "Updated last Samsung Health fetch time")
            
            queuedCount
            
        } catch (e: Exception) {
            fileLogger.e(TAG, "Error detecting exercise changes", e)
            0
        }
    }
    
    /**
     * Check if an exercise should be queued for upload
     */
    private fun shouldQueueExercise(exerciseData: HealthDataPoint): Boolean {
        // Only queue exercises with location data (required for GPX upload)
        return GpxUtils.hasLocationData(exerciseData)
    }
    
    /**
     * Queue a single exercise for upload with complete GPX data
     */
    private suspend fun queueExerciseForUpload(exerciseData: HealthDataPoint): Boolean {
        return try {
            val startTimeMillis = exerciseData.startTime.toEpochMilli()
            val exerciseId = generateExerciseId(startTimeMillis)
            
            // Check if already queued
            val existing = uploadDao.getByExerciseId(exerciseId)
            if (existing != null) {
                fileLogger.d(TAG, "Exercise already in queue: $exerciseId")
                return false
            }
            
            // Generate GPX data now while we have access to Samsung Health
            val gpxData = try {
                GpxUtils.generateGpxContent(exerciseData)
            } catch (e: Exception) {
                fileLogger.e(TAG, "Failed to generate GPX for exercise", e)
                return false
            }
            
            // Extract exercise metadata
            val exerciseName = GpxUtils.getExerciseName(exerciseData)
            val exerciseType = ExerciseUtils.getExerciseType(exerciseData)
            val endTime = exerciseData.endTime?.toEpochMilli() ?: startTimeMillis
            val distance = ExerciseUtils.getDistance(exerciseData)
            val calories = ExerciseUtils.getCalories(exerciseData)
            
            // Create queue entity with complete GPX data
            val queueEntity = UploadQueueEntity(
                exerciseId = exerciseId,
                exerciseName = exerciseName,
                exerciseType = exerciseType,
                startTime = startTimeMillis,
                endTime = endTime,
                distance = distance,
                calories = calories,
                status = UploadStatus.PENDING,
                gpxData = gpxData  // Store complete GPX for background upload
            )
            
            uploadDao.insert(queueEntity)
            fileLogger.i(TAG, "✅ Queued exercise for upload: $exerciseName (distance: ${distance}m, calories: ${calories})")
            true
            
        } catch (e: Exception) {
            fileLogger.e(TAG, "Error queuing exercise for upload", e)
            false
        }
    }
    
    private fun generateExerciseId(startTime: Long): String {
        return "exercise_${startTime}"
    }
    
    private fun generateExerciseId(healthDataId: String): String {
        return "exercise_${healthDataId}"
    }
    
    /**
     * Reset change tracking (force full sync on next run)
     */
    suspend fun resetChangeTracking() {
        withContext(Dispatchers.IO) {
            tokenDao.deleteToken(DATA_TYPE_KEY)
        }
    }
}

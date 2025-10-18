package com.syncingship.app.utils

import android.content.Context
import android.util.Log
import com.samsung.android.sdk.health.data.HealthDataStore
import com.samsung.android.sdk.health.data.data.ChangeType
import com.samsung.android.sdk.health.data.data.HealthDataPoint
import com.samsung.android.sdk.health.data.request.DataTypes
import com.syncingship.app.database.ChangeTokenEntity
import com.syncingship.app.database.UploadQueueDatabase
import com.syncingship.app.database.UploadQueueEntity
import com.syncingship.app.database.UploadStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
    
    companion object {
        private const val DATA_TYPE_KEY = "EXERCISE"
    }
    
    /**
     * Detect new or modified exercises since last sync and add them to upload queue
     * Returns the number of new exercises detected
     */
    suspend fun detectAndQueueNewExercises(): Int = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Starting change detection for exercises...")
            
            // Get the last page token
            val lastToken = tokenDao.getTokenString(DATA_TYPE_KEY)
            Log.d(TAG, "Last page token: ${lastToken ?: "none (first sync)"}")
            
            // Build change request using the correct API
            val changeRequest = if (lastToken != null) {
                // Incremental sync - only get changes since last token
                DataTypes.EXERCISE.changedDataRequestBuilder
                    .setPageToken(lastToken)
                    .setPageSize(100)
                    .build()
            } else {
                // First sync - get initial data
                DataTypes.EXERCISE.changedDataRequestBuilder
                    .setPageSize(100)
                    .build()
            }
            
            // Read changes from Samsung Health
            val changeResponse = healthDataStore.readChanges(changeRequest)
            
            // Get data and next page token
            val changes = changeResponse.dataList
            val nextToken = changeResponse.pageToken
            
            Log.d(TAG, "Received ${changes.size} changes")
            Log.d(TAG, "Next page token: ${nextToken ?: "none"}")
            
            // Save the new token for next sync
            if (nextToken != null) {
                tokenDao.saveToken(ChangeTokenEntity(
                    dataType = DATA_TYPE_KEY,
                    token = nextToken
                ))
                Log.d(TAG, "Saved new page token")
            }
            
            // Process changes
            var queuedCount = 0
            changes.forEach { change ->
                try {
                    when (change.changeType) {
                        ChangeType.UPSERT -> {
                            // New or modified exercise
                            val exerciseData = change.upsertDataPoint
                            if (exerciseData != null && shouldQueueExercise(exerciseData)) {
                                val queued = queueExerciseForUpload(exerciseData)
                                if (queued) {
                                    queuedCount++
                                }
                            }
                        }
                        ChangeType.DELETE -> {
                            // Exercise was deleted
                            val deletedUid = change.deleteDataUid
                            if (deletedUid != null) {
                                val exerciseId = generateExerciseId(deletedUid)
                                val existing = uploadDao.getByExerciseId(exerciseId)
                                if (existing != null) {
                                    Log.d(TAG, "Removing deleted exercise from queue: $exerciseId")
                                    uploadDao.delete(existing)
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error processing change", e)
                }
            }
            
            Log.d(TAG, "Queued $queuedCount new exercises for upload")
            queuedCount
            
        } catch (e: Exception) {
            Log.e(TAG, "Error detecting exercise changes", e)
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
                Log.d(TAG, "Exercise already in queue: $exerciseId")
                return false
            }
            
            // Generate GPX data now while we have access to Samsung Health
            val gpxData = try {
                GpxUtils.generateGpxContent(exerciseData)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate GPX for exercise", e)
                return false
            }
            
            // Extract exercise metadata
            val exerciseName = GpxUtils.getExerciseName(exerciseData)
            val exerciseType = extractExerciseType(exerciseData)
            val endTime = exerciseData.endTime?.toEpochMilli() ?: startTimeMillis
            val distance = extractDistance(exerciseData)
            val calories = extractCalories(exerciseData)
            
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
            Log.d(TAG, "Queued exercise for upload: $exerciseName")
            true
            
        } catch (e: Exception) {
            Log.e(TAG, "Error queuing exercise for upload", e)
            false
        }
    }
    
    private fun generateExerciseId(startTime: Long): String {
        return "exercise_${startTime}"
    }
    
    private fun generateExerciseId(healthDataId: String): String {
        return "exercise_${healthDataId}"
    }
    
    private fun extractExerciseType(exerciseData: HealthDataPoint): String {
        return try {
            exerciseData.getValue(com.samsung.android.sdk.health.data.request.DataType.ExerciseType.EXERCISE_TYPE)?.toString() ?: "Unknown"
        } catch (e: Exception) {
            "Unknown"
        }
    }
    
    private fun extractDistance(exerciseData: HealthDataPoint): Float {
        return try {
            var totalDistance = 0.0
            val sessions = exerciseData.getValue(com.samsung.android.sdk.health.data.request.DataType.ExerciseType.SESSIONS)
            if (sessions is List<*>) {
                sessions.forEach { session ->
                    session?.let { sessionObj ->
                        try {
                            val getDistanceMethod = sessionObj.javaClass.getMethod("getDistance")
                            val distanceResult = getDistanceMethod.invoke(sessionObj)
                            val distance = when (distanceResult) {
                                is Double -> distanceResult
                                is Float -> distanceResult.toDouble()
                                is Number -> distanceResult.toDouble()
                                else -> 0.0
                            }
                            totalDistance += distance
                        } catch (e: Exception) {
                            // Ignore
                        }
                    }
                }
            }
            totalDistance.toFloat()
        } catch (e: Exception) {
            0f
        }
    }
    
    private fun extractCalories(exerciseData: HealthDataPoint): Float {
        return try {
            var totalCalories = 0.0
            val sessions = exerciseData.getValue(com.samsung.android.sdk.health.data.request.DataType.ExerciseType.SESSIONS)
            if (sessions is List<*>) {
                sessions.forEach { session ->
                    session?.let { sessionObj ->
                        try {
                            val getCaloriesMethod = sessionObj.javaClass.getMethod("getCalories")
                            val caloriesResult = getCaloriesMethod.invoke(sessionObj)
                            val calories = when (caloriesResult) {
                                is Double -> caloriesResult
                                is Float -> caloriesResult.toDouble()
                                is Number -> caloriesResult.toDouble()
                                else -> 0.0
                            }
                            totalCalories += calories
                        } catch (e: Exception) {
                            // Ignore
                        }
                    }
                }
            }
            totalCalories.toFloat()
        } catch (e: Exception) {
            0f
        }
    }
    
    /**
     * Reset change tracking (force full sync on next run)
     */
    suspend fun resetChangeTracking() {
        withContext(Dispatchers.IO) {
            tokenDao.deleteToken(DATA_TYPE_KEY)
            Log.d(TAG, "Change tracking reset - next sync will be full")
        }
    }
}

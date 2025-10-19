package com.syncingship.app.workers

import android.content.Context
import android.util.Log
import androidx.work.*
import com.syncingship.app.api.StravaApiClient
import com.syncingship.app.database.UploadQueueDatabase
import com.syncingship.app.database.UploadStatus
import com.syncingship.app.utils.NotificationHelper
import com.syncingship.app.utils.StravaAuthManager
import com.syncingship.app.utils.ExerciseChangeDetector
import com.syncingship.app.utils.FileLogger
import com.samsung.android.sdk.health.data.HealthDataService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

class SyncWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    
    private val TAG = "SyncWorker"
    private val database = UploadQueueDatabase.getDatabase(context)
    private val dao = database.uploadQueueDao()
    private val authManager = StravaAuthManager(context)
    private val notificationHelper = NotificationHelper(context)
    private val apiService = StravaApiClient.apiService
    private val fileLogger = FileLogger(context)
    
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            fileLogger.separator()
            fileLogger.i(TAG, "=== Starting autonomous background sync ===")
            Log.d(TAG, "=== Starting autonomous background sync ===")
            
            // STEP 1: Detect new exercises from Samsung Health (autonomous detection)
            try {
                fileLogger.d(TAG, "Step 1: Detecting new exercises from Samsung Health...")
                Log.d(TAG, "Step 1: Detecting new exercises from Samsung Health...")
                val healthDataStore = HealthDataService.getStore(context)
                val changeDetector = ExerciseChangeDetector(context, healthDataStore)
                val newExercisesCount = changeDetector.detectAndQueueNewExercises()
                
                if (newExercisesCount > 0) {
                    fileLogger.i(TAG, "✅ Detected and queued $newExercisesCount new exercise(s)")
                    Log.d(TAG, "✅ Detected and queued $newExercisesCount new exercise(s)")
                } else {
                    fileLogger.d(TAG, "No new exercises detected")
                    Log.d(TAG, "No new exercises detected")
                }
            } catch (e: Exception) {
                fileLogger.e(TAG, "Error detecting new exercises (continuing with upload): ${e.message}", e)
                Log.e(TAG, "Error detecting new exercises (continuing with upload): ${e.message}", e)
                // Continue to upload existing queued items even if detection fails
            }
            
            // STEP 2: Check if authenticated
            if (!authManager.isAuthenticated()) {
                fileLogger.w(TAG, "Not authenticated with Strava, skipping upload")
                Log.w(TAG, "Not authenticated with Strava, skipping upload")
                return@withContext Result.success()
            }
            
            // STEP 3: Get pending uploads from the queue
            val pendingUploads = dao.getPendingUploads(limit = 20)
            
            if (pendingUploads.isEmpty()) {
                fileLogger.d(TAG, "No pending uploads in queue")
                Log.d(TAG, "No pending uploads in queue")
                return@withContext Result.success()
            }
            
            fileLogger.i(TAG, "Step 2: Processing ${pendingUploads.size} pending uploads")
            Log.d(TAG, "Step 2: Processing ${pendingUploads.size} pending uploads")
            notificationHelper.showSyncStartNotification()
            
            var successCount = 0
            var failureCount = 0
            
            // Process each pending upload using stored GPX data
            for (item in pendingUploads) {
                try {
                    fileLogger.d(TAG, "Processing upload for exercise: ${item.exerciseName}")
                    Log.d(TAG, "Processing upload for exercise: ${item.exerciseName}")
                    
                    // Check if GPX data is available
                    if (item.gpxData.isNullOrEmpty()) {
                        fileLogger.w(TAG, "No GPX data stored for ${item.exerciseName}, marking as failed")
                        Log.w(TAG, "No GPX data stored for ${item.exerciseName}, marking as failed")
                        dao.markAsFailed(
                            item.exerciseId,
                            "No GPX data available - exercise may not have location data"
                        )
                        failureCount++
                        continue
                    }
                    
                    // Update status to uploading
                    dao.update(item.copy(
                        status = UploadStatus.UPLOADING,
                        lastAttempt = System.currentTimeMillis()
                    ))
                    
                    // Upload to Strava using stored GPX data
                    val result = uploadToStrava(item)
                    
                    if (result.isSuccess) {
                        val activityId = result.getOrNull() ?: "uploaded"
                        dao.markAsSuccess(item.exerciseId, activityId)
                        successCount++
                        fileLogger.i(TAG, "Successfully uploaded ${item.exerciseName} (Activity ID: $activityId)")
                        Log.d(TAG, "Successfully uploaded ${item.exerciseName}")
                        
                        // Show notification with activity details
                        notificationHelper.showActivityUploadedNotification(
                            activityName = item.exerciseName,
                            activityId = activityId,
                            distance = item.distance,
                            calories = item.calories
                        )
                    } else {
                        val error = result.exceptionOrNull()?.message ?: "Unknown error"
                        handleUploadFailure(item, error)
                        failureCount++
                        fileLogger.e(TAG, "Failed to upload ${item.exerciseName}: $error")
                        Log.e(TAG, "Failed to upload ${item.exerciseName}: $error")
                    }
                    
                    // Rate limiting: wait 2 seconds between uploads
                    Thread.sleep(2000)
                    
                } catch (e: Exception) {
                    fileLogger.e(TAG, "Error uploading ${item.exerciseName}: ${e.message}", e)
                    Log.e(TAG, "Error uploading ${item.exerciseName}: ${e.message}", e)
                    handleUploadFailure(item, e.message ?: "Unknown error")
                    failureCount++
                }
            }
            
            // Show notification with results
            if (successCount > 0 || failureCount > 0) {
                if (failureCount == 0) {
                    notificationHelper.showSyncSuccessNotification(successCount)
                    fileLogger.i(TAG, "✅ Sync complete: $successCount exercises uploaded successfully")
                } else {
                    notificationHelper.showSyncFailureNotification(
                        "Uploaded $successCount, Failed $failureCount exercises"
                    )
                    fileLogger.w(TAG, "⚠️ Sync complete with errors: $successCount success, $failureCount failed")
                }
            }
            
            // Clean up old successful uploads (older than 7 days)
            val sevenDaysAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7)
            dao.deleteOldSuccessful(sevenDaysAgo)
            
            fileLogger.i(TAG, "=== Autonomous sync complete: $successCount success, $failureCount failed ===")
            Log.d(TAG, "=== Autonomous sync complete: $successCount success, $failureCount failed ===")
            return@withContext Result.success()
            
        } catch (e: Exception) {
            fileLogger.e(TAG, "Autonomous sync worker failed: ${e.message}", e)
            Log.e(TAG, "Autonomous sync worker failed: ${e.message}", e)
            notificationHelper.showSyncFailureNotification("Sync failed: ${e.message}")
            return@withContext Result.retry()
        }
    }
    
    
    private suspend fun handleUploadFailure(item: com.syncingship.app.database.UploadQueueEntity, error: String) {
        val newRetryCount = item.retryCount + 1
        
        if (newRetryCount >= MAX_RETRY_COUNT) {
            // Max retries reached, mark as failed
            dao.update(item.copy(
                status = UploadStatus.FAILED,
                retryCount = newRetryCount,
                errorMessage = error
            ))
        } else {
            // Retry later
            dao.update(item.copy(
                status = UploadStatus.RETRYING,
                retryCount = newRetryCount,
                errorMessage = error
            ))
        }
    }
    
    /**
     * Upload exercise to Strava using stored GPX data
     */
    private suspend fun uploadToStrava(item: com.syncingship.app.database.UploadQueueEntity): kotlin.Result<String> {
        return withContext(Dispatchers.IO) {
            try {
                // Get access token (will auto-refresh if expired)
                val accessToken = authManager.getAccessToken()
                    ?: return@withContext kotlin.Result.failure(Exception("No access token"))
                
                // Create temp GPX file from stored data
                val gpxFile = File(context.cacheDir, "temp_${item.exerciseId}.gpx")
                gpxFile.writeText(item.gpxData ?: "")
                
                try {
                    // Prepare multipart request
                    val requestFile = gpxFile.asRequestBody("application/gpx+xml".toMediaTypeOrNull())
                    val body = MultipartBody.Part.createFormData("file", gpxFile.name, requestFile)
                    
                    val dataType = "gpx".toRequestBody("text/plain".toMediaTypeOrNull())
                    val name = item.exerciseName.toRequestBody("text/plain".toMediaTypeOrNull())
                    val description = "Uploaded from Syncing Ship".toRequestBody("text/plain".toMediaTypeOrNull())
                    
                    // Map Samsung Health exercise type to Strava activity type
                    val stravaActivityType = mapToStravaActivityType(item.exerciseType)
                    val activityType = stravaActivityType.toRequestBody("text/plain".toMediaTypeOrNull())
                    
                    // Determine if activity should be muted based on distance
                    val shouldMute = shouldMuteActivity(item.distance, item.exerciseType)
                    val hideFromHome = shouldMute.toString().toRequestBody("text/plain".toMediaTypeOrNull())
                    
                    // Upload to Strava
                    val response = apiService.uploadActivity(
                        authorization = "Bearer $accessToken",
                        file = body,
                        dataType = dataType,
                        name = name,
                        description = description,
                        activityType = activityType,
                        hideFromHome = hideFromHome
                    )
                    
                    if (response.isSuccessful) {
                        val uploadResponse = response.body()
                        Log.d(TAG, "Upload successful: ${uploadResponse?.status}")
                        kotlin.Result.success(uploadResponse?.id?.toString() ?: "uploaded")
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e(TAG, "Upload failed: $errorBody")
                        kotlin.Result.failure(Exception("Upload failed: ${response.code()}"))
                    }
                } finally {
                    // Clean up temp file
                    gpxFile.delete()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error uploading to Strava", e)
                kotlin.Result.failure(e)
            }
        }
    }
    
    /**
     * Map Samsung Health exercise type to Strava activity type
     */
    private fun mapToStravaActivityType(exerciseTypeString: String?): String {
        // Try to extract numeric code from string like "RUNNING" or "1001"
        val exerciseTypeCode = exerciseTypeString?.toIntOrNull()
        
        return when (exerciseTypeCode) {
            1001 -> "Run" // Running
            11007 -> "Run" // Treadmill
            14001 -> "Ride" // Cycling
            15003 -> "Ride" // Indoor cycling
            1002 -> "Walk" // Walking
            3001 -> "Hike" // Hiking
            8001 -> "Swim" // Swimming
            10001 -> "Yoga" // Yoga
            2001 -> "WeightTraining" // Strength training
            13001 -> "Elliptical" // Elliptical
            14002 -> "Ride" // Mountain biking
            15001 -> "Ride" // Spinning
            6001 -> "RockClimbing" // Rock climbing
            7001 -> "Rowing" // Rowing
            9001 -> "IceSkate" // Ice skating
            12001 -> "AlpineSki" // Skiing
            12002 -> "Snowboard" // Snowboarding
            16001 -> "StairStepper" // Stair climbing
            else -> {
                // Fallback: Try to map by exercise type name
                when (exerciseTypeString?.uppercase()) {
                    "RUNNING", "RUN" -> "Run"
                    "CYCLING", "BIKE", "BIKING" -> "Ride"
                    "WALKING", "WALK" -> "Walk"
                    "HIKING", "HIKE" -> "Hike"
                    "SWIMMING", "SWIM" -> "Swim"
                    else -> "Workout" // Default for unknown types
                }
            }
        }
    }
    
    /**
     * Determine if activity should be muted from home feed based on distance
     */
    private fun shouldMuteActivity(distanceMeters: Float, exerciseTypeString: String?): Boolean {
        try {
            if (distanceMeters <= 0) {
                fileLogger.d(TAG, "Not muting: no distance data")
                return false // Don't mute if no distance data
            }
            
            val distanceKm = distanceMeters / 1000f
            val syncPreferences = com.syncingship.app.utils.SyncPreferences(context)
            
            // Parse numeric exercise type code
            val exerciseTypeCode = exerciseTypeString?.toIntOrNull()
            
            fileLogger.d(TAG, "Checking mute for type code: $exerciseTypeCode, distance: ${distanceKm}km")
            
            // Check against minimum distances based on activity type
            return when (exerciseTypeCode) {
                1002 -> { // Walking
                    val minDistance = syncPreferences.minWalkDistanceKm
                    if (distanceKm < minDistance) {
                        fileLogger.i(TAG, "✋ Muting walk: ${distanceKm}km < ${minDistance}km threshold")
                        Log.d(TAG, "✋ Muting walk: ${distanceKm}km < ${minDistance}km threshold")
                        true
                    } else {
                        fileLogger.d(TAG, "Not muting walk: ${distanceKm}km >= ${minDistance}km")
                        false
                    }
                }
                14001, 14002, 15001, 15003 -> { // Cycling (road, mountain, spinning, indoor)
                    val minDistance = syncPreferences.minCycleDistanceKm
                    if (distanceKm < minDistance) {
                        fileLogger.i(TAG, "✋ Muting cycle: ${distanceKm}km < ${minDistance}km threshold")
                        Log.d(TAG, "✋ Muting cycle: ${distanceKm}km < ${minDistance}km threshold")
                        true
                    } else {
                        fileLogger.d(TAG, "Not muting cycle: ${distanceKm}km >= ${minDistance}km")
                        false
                    }
                }
                else -> {
                    fileLogger.d(TAG, "Not muting: activity type $exerciseTypeCode not configured for muting")
                    false // Don't mute other activity types
                }
            }
        } catch (e: Exception) {
            fileLogger.e(TAG, "Error determining mute status", e)
            Log.e(TAG, "Error determining mute status", e)
            return false
        }
    }
    
    companion object {
        private const val MAX_RETRY_COUNT = 3
        const val WORK_NAME = "strava_sync_work"
        
        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()
            
            // Autonomous sync: Check every 15 minutes for new exercises and upload
            val syncRequest = PeriodicWorkRequestBuilder<SyncWorker>(
                15, TimeUnit.MINUTES  // Run every 15 minutes (minimum allowed)
            )
                .setConstraints(constraints)
                .setInitialDelay(2, TimeUnit.MINUTES) // Start after 2 minutes
                .build()
            
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                syncRequest
            )
            
            Log.d("SyncWorker", "✅ Scheduled autonomous background sync (every 15 min)")
        }
        
        fun scheduleImmediately(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            
            val syncRequest = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(constraints)
                .build()
            
            WorkManager.getInstance(context).enqueue(syncRequest)
            Log.d("SyncWorker", "Scheduled immediate sync work")
        }
        
        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            Log.d("SyncWorker", "Cancelled periodic sync work")
        }
    }
}

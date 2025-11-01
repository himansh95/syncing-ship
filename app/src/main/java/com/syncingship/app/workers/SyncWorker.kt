package com.syncingship.app.workers

import android.content.Context
import androidx.work.*
import com.syncingship.app.api.StravaApiClient
import com.syncingship.app.database.UploadQueueDatabase
import com.syncingship.app.database.UploadStatus
import com.syncingship.app.utils.NotificationHelper
import com.syncingship.app.utils.StravaAuthManager
import com.syncingship.app.utils.ExerciseChangeDetector
import com.syncingship.app.utils.ExerciseUtils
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
        // Skip sync during night hours (12am to 5am)
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        if (hour in 0..4) {
            fileLogger.i(TAG, "⏸ Skipping sync: Night hours (12am–5am)")
            return@withContext Result.success()
        }

        try {
            fileLogger.separator()
            fileLogger.i(TAG, "=== Starting autonomous background sync ===")
            
            // STEP 1: Detect new exercises from Samsung Health (autonomous detection)
            try {
                fileLogger.d(TAG, "Step 1: Detecting new exercises from Samsung Health...")
                val healthDataStore = HealthDataService.getStore(context)
                val changeDetector = ExerciseChangeDetector(context, healthDataStore)
                val newExercisesCount = changeDetector.detectAndQueueNewExercises()
                
                if (newExercisesCount > 0) {
                    fileLogger.i(TAG, "✅ Detected and queued $newExercisesCount new exercise(s)")
                } else {
                    fileLogger.d(TAG, "No new exercises detected")
                }
            } catch (e: Exception) {
                fileLogger.e(TAG, "Error detecting new exercises (continuing with upload): ${e.message}", e)
                // Continue to upload existing queued items even if detection fails
            }
            
            // STEP 2: Check if authenticated
            if (!authManager.isAuthenticated()) {
                fileLogger.w(TAG, "Not authenticated with Strava, skipping upload")
                return@withContext Result.success()
            }
            
            // STEP 3: Get pending uploads from the queue
            val pendingUploads = dao.getPendingUploads(limit = 20)
            
            if (pendingUploads.isEmpty()) {
                fileLogger.d(TAG, "No pending uploads in queue")
                return@withContext Result.success()
            }
            
            fileLogger.i(TAG, "Step 2: Processing ${pendingUploads.size} pending uploads")
            notificationHelper.showSyncStartNotification()
            
            var successCount = 0
            var failureCount = 0
            
            // Process each pending upload using stored GPX data
            for (item in pendingUploads) {
                try {
                    fileLogger.d(TAG, "Processing upload for exercise: ${item.exerciseName}")
                    
                    // Check if GPX data is available
                    if (item.gpxData.isNullOrEmpty()) {
                        fileLogger.w(TAG, "No GPX data stored for ${item.exerciseName}, marking as failed")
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
                    
                    // Determine if activity should be muted (before upload)
                    val wasMuted = ExerciseUtils.shouldMuteActivity(item.distance, item.exerciseType, context)
                    
                    // Upload to Strava using stored GPX data
                    val result = uploadToStrava(item)
                    
                    if (result.isSuccess) {
                        val activityId = result.getOrNull() ?: "uploaded"
                        dao.markAsSuccess(item.exerciseId, activityId)
                        successCount++
                        fileLogger.i(TAG, "Successfully uploaded ${item.exerciseName} (Activity ID: $activityId)")
                        
                        // Show notification with activity details and muting status
                        notificationHelper.showActivityUploadedNotification(
                            activityName = item.exerciseName,
                            activityId = activityId,
                            distance = item.distance,
                            calories = item.calories,
                            isMuted = wasMuted
                        )
                    } else {
                        val error = result.exceptionOrNull()?.message ?: "Unknown error"
                        handleUploadFailure(item, error)
                        failureCount++
                        fileLogger.e(TAG, "Failed to upload ${item.exerciseName}: $error")
                    }
                    
                    // Rate limiting: wait 2 seconds between uploads
                    Thread.sleep(2000)
                    
                } catch (e: Exception) {
                    fileLogger.e(TAG, "Error uploading ${item.exerciseName}: ${e.message}", e)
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
            return@withContext Result.success()
            
        } catch (e: Exception) {
            fileLogger.e(TAG, "Autonomous sync worker failed: ${e.message}", e)
            fileLogger.e(TAG, "Exception type: ${e::class.java.name}")
            fileLogger.e(TAG, "Stack trace:\n" + e.stackTrace.joinToString("\n"))
            // Only log and return success, do not show notification or retry if job was cancelled
            if (e.message?.contains("Job was cancelled") != true && e::class.java.name != "kotlinx.coroutines.JobCancellationException") {
                notificationHelper.showSyncFailureNotification("Sync failed: ${e.message}")
            }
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
     * Returns the actual activity ID (not upload ID)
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
                    val stravaActivityType = ExerciseUtils.mapToStravaActivityType(item.exerciseType)
                    val activityType = stravaActivityType.toRequestBody("text/plain".toMediaTypeOrNull())
                    
                    // Determine if activity should be muted based on distance
                    val shouldMute = ExerciseUtils.shouldMuteActivity(item.distance, item.exerciseType, context)
                    
                    fileLogger.i(TAG, "📤 Uploading: ${item.exerciseName} | Type: ${item.exerciseType} -> $stravaActivityType | Distance: ${String.format("%.2f", item.distance/1000)}km | Will mute: $shouldMute")
                    
                    // STEP 1: Upload to Strava (this returns upload ID, not activity ID)
                    val uploadResponse = apiService.uploadActivity(
                        authorization = "Bearer $accessToken",
                        file = body,
                        dataType = dataType,
                        name = name,
                        description = description,
                        activityType = activityType
                    )
                    
                    if (!uploadResponse.isSuccessful) {
                        val errorBody = uploadResponse.errorBody()?.string()
                        return@withContext kotlin.Result.failure(Exception("Upload failed: ${uploadResponse.code()} - $errorBody"))
                    }
                    
                    val uploadData = uploadResponse.body()
                        ?: return@withContext kotlin.Result.failure(Exception("Upload response is null"))
                    
                    if (uploadData.error != null) {
                        return@withContext kotlin.Result.failure(Exception("Upload error: ${uploadData.error}"))
                    }
                    
                    fileLogger.d(TAG, "Upload initiated. Upload ID: ${uploadData.id}, Status: ${uploadData.status}")
                    
                    // STEP 2: Poll for activity ID (upload processing can take a few seconds)
                    val activityId = pollForActivityId(accessToken, uploadData.id)
                        ?: return@withContext kotlin.Result.failure(Exception("Failed to get activity ID from upload"))
                    
                    fileLogger.i(TAG, "✅ Upload complete. Activity ID: $activityId")
                    
                    // STEP 3: Update activity to hide from home if needed
                    if (shouldMute) {
                        try {
                            val updateResponse = apiService.updateActivity(
                                authorization = "Bearer $accessToken",
                                activityId = activityId,
                                hideFromHome = true
                            )
                            
                            if (updateResponse.isSuccessful) {
                                fileLogger.i(TAG, "🔇 Activity $activityId hidden from home feed")
                            } else {
                                fileLogger.w(TAG, "Failed to hide activity from home: ${updateResponse.code()}")
                                // Don't fail the entire upload for this
                            }
                        } catch (e: Exception) {
                            fileLogger.w(TAG, "Error hiding activity from home: ${e.message}")
                            // Don't fail the entire upload for this
                        }
                    }
                    
                    kotlin.Result.success(activityId.toString())
                } finally {
                    // Clean up temp file
                    gpxFile.delete()
                }
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    }
    
    /**
     * Poll the upload status endpoint to get the activity ID.
     * Strava processes uploads asynchronously, so we need to wait for it.
     */
    private suspend fun pollForActivityId(accessToken: String, uploadId: Long): Long? {
        val maxAttempts = 100
        val delayMs = 2000L // 2 seconds between polls
        
        repeat(maxAttempts) { attempt ->
            try {
                val response = apiService.getUploadStatus(
                    authorization = "Bearer $accessToken",
                    uploadId = uploadId
                )
                
                if (response.isSuccessful) {
                    val statusBody = response.body()
                    fileLogger.d(TAG, "Poll attempt ${attempt + 1}: Status=${statusBody?.status}, ActivityID=${statusBody?.activity_id}")
                    
                    // Check if we have an activity ID
                    if (statusBody?.activity_id != null && statusBody.activity_id > 0) {
                        return statusBody.activity_id
                    }
                    
                    // Check for error
                    if (statusBody?.error != null) {
                        fileLogger.e(TAG, "Upload processing error: ${statusBody.error}")
                        return null
                    }
                    
                    // If status is still processing, wait and try again
                    if (statusBody?.status == "Your activity is still being processed.") {
                        kotlinx.coroutines.delay(delayMs)
                    }
                } else {
                    fileLogger.w(TAG, "Upload status check failed: ${response.code()}")
                }
            } catch (e: Exception) {
                fileLogger.e(TAG, "Error polling upload status: ${e.message}")
            }
        }
        
        fileLogger.w(TAG, "Failed to get activity ID after $maxAttempts attempts")
        return null
    }
    
    companion object {
        private const val MAX_RETRY_COUNT = 3
        const val WORK_NAME = "strava_sync_work"
        
        /**
         * Schedule immediate one-time sync.
         * 
         * This is triggered by:
         * 1. Manual sync button in UI
         * 2. After uploading activities from ExerciseActivity
         * 3. On app startup (first check)
         */
        fun scheduleImmediately(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            
            val syncRequest = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(constraints)
                .build()
            
            WorkManager.getInstance(context).enqueue(syncRequest)
        }
        
        /**
         * Schedule periodic sync to detect new exercises.
         * Runs every 30 minutes to check for new exercises from Samsung Health.
         * 
         * This is necessary because Samsung Health SDK doesn't provide
         * real-time notifications when exercises are completed. The periodic
         * check ensures exercises are eventually uploaded even if the app
         * is not opened.
         * 
         * Battery impact: ~4% per day (48 wake-ups, minimal work each time)
         */
        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            
            val syncRequest = PeriodicWorkRequestBuilder<SyncWorker>(
                30, TimeUnit.MINUTES,  // Repeat every 30 minutes
                15, TimeUnit.MINUTES   // Flex interval
            )
                .setConstraints(constraints)
                .build()
            
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,  // Update existing if already scheduled
                syncRequest
            )
        }
        
        /**
         * Cancel any pending sync work.
         */
        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}

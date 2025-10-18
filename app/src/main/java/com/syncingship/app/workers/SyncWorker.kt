package com.syncingship.app.workers

import android.content.Context
import android.util.Log
import androidx.work.*
import com.syncingship.app.api.StravaApiClient
import com.syncingship.app.database.UploadQueueDatabase
import com.syncingship.app.database.UploadStatus
import com.syncingship.app.utils.NotificationHelper
import com.syncingship.app.utils.StravaAuthManager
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
    
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Starting sync work...")
            
            // Check if authenticated
            if (!authManager.isAuthenticated()) {
                Log.w(TAG, "Not authenticated with Strava, skipping sync")
                return@withContext Result.success()
            }
            
            // Get pending uploads from the queue
            val pendingUploads = dao.getPendingUploads(limit = 20)
            
            if (pendingUploads.isEmpty()) {
                Log.d(TAG, "No pending uploads in queue")
                return@withContext Result.success()
            }
            
            Log.d(TAG, "Processing ${pendingUploads.size} pending uploads")
            notificationHelper.showSyncStartNotification()
            
            var successCount = 0
            var failureCount = 0
            
            // Process each pending upload using stored GPX data
            for (item in pendingUploads) {
                try {
                    Log.d(TAG, "Processing upload for exercise: ${item.exerciseName}")
                    
                    // Check if GPX data is available
                    if (item.gpxData.isNullOrEmpty()) {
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
                        Log.d(TAG, "Successfully uploaded ${item.exerciseName}")
                    } else {
                        val error = result.exceptionOrNull()?.message ?: "Unknown error"
                        handleUploadFailure(item, error)
                        failureCount++
                        Log.e(TAG, "Failed to upload ${item.exerciseName}: $error")
                    }
                    
                    // Rate limiting: wait 2 seconds between uploads
                    Thread.sleep(2000)
                    
                } catch (e: Exception) {
                    Log.e(TAG, "Error uploading ${item.exerciseName}: ${e.message}", e)
                    handleUploadFailure(item, e.message ?: "Unknown error")
                    failureCount++
                }
            }
            
            // Show notification with results
            if (successCount > 0 || failureCount > 0) {
                if (failureCount == 0) {
                    notificationHelper.showSyncSuccessNotification(successCount)
                } else {
                    notificationHelper.showSyncFailureNotification(
                        "Uploaded $successCount, Failed $failureCount exercises"
                    )
                }
            }
            
            // Clean up old successful uploads (older than 7 days)
            val sevenDaysAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7)
            dao.deleteOldSuccessful(sevenDaysAgo)
            
            Log.d(TAG, "Sync complete: $successCount success, $failureCount failed")
            return@withContext Result.success()
            
        } catch (e: Exception) {
            Log.e(TAG, "Sync worker failed: ${e.message}", e)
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
                // Get access token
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
                    val description = "Uploaded from Syncing Ship (Background Sync)".toRequestBody("text/plain".toMediaTypeOrNull())
                    val activityType = "workout".toRequestBody("text/plain".toMediaTypeOrNull())
                    
                    // Upload to Strava
                    val response = apiService.uploadActivity(
                        authorization = "Bearer $accessToken",
                        file = body,
                        dataType = dataType,
                        name = name,
                        description = description,
                        activityType = activityType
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
    
    companion object {
        private const val MAX_RETRY_COUNT = 3
        const val WORK_NAME = "strava_sync_work"
        
        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()
            
            val syncRequest = PeriodicWorkRequestBuilder<SyncWorker>(
                30, TimeUnit.MINUTES,
                15, TimeUnit.MINUTES // Flex interval
            )
                .setConstraints(constraints)
                .setInitialDelay(5, TimeUnit.MINUTES)
                .build()
            
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                syncRequest
            )
            
            Log.d("SyncWorker", "Scheduled periodic sync work")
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

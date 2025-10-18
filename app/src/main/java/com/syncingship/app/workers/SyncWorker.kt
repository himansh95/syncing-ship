package com.syncingship.app.workers

import android.content.Context
import android.util.Log
import androidx.work.*
import com.syncingship.app.database.UploadQueueDatabase
import com.syncingship.app.database.UploadStatus
import com.syncingship.app.utils.NotificationHelper
import com.syncingship.app.utils.StravaAuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
            
            // NOTE: Background sync currently only retries failed uploads
            // Initial uploads must be added to queue from the UI where HealthDataStore is available
            // This is because Workers cannot easily access Samsung Health SDK's HealthDataStore
            
            Log.w(TAG, "Background sync is not fully implemented - pending uploads require manual retry")
            
            // For now, just mark all pending items as requiring manual retry
            for (item in pendingUploads) {
                try {
                    Log.d(TAG, "Marking exercise for manual retry: ${item.exerciseName}")
                    
                    // Update status to retrying so user knows to manually upload
                    dao.update(item.copy(
                        status = UploadStatus.FAILED,
                        errorMessage = "Background sync not available - please upload manually",
                        lastAttempt = System.currentTimeMillis()
                    ))
                    
                    failureCount++
                    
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

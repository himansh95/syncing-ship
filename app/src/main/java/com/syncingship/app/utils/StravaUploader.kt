package com.syncingship.app.utils

import android.content.Context
import android.util.Log
import com.samsung.android.sdk.health.data.data.HealthDataPoint
import com.syncingship.app.api.StravaApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

class StravaUploader(private val context: Context) {
    
    private val TAG = "StravaUploader"
    private val authManager = StravaAuthManager(context)
    private val apiService = StravaApiClient.apiService
    private val syncPreferences = SyncPreferences(context)
    private val fileLogger = FileLogger(context)
    
    suspend fun uploadExercise(exerciseData: HealthDataPoint): Result<String> {
        return withContext(Dispatchers.IO) {
            try {
                // Check if authenticated
                if (!authManager.isAuthenticated()) {
                    return@withContext Result.failure(Exception("Not authenticated with Strava"))
                }
                
                // Check if exercise has location data
                if (!GpxUtils.hasLocationData(exerciseData)) {
                    return@withContext Result.failure(Exception("No location data available"))
                }
                
                // Generate GPX file
                val gpxFile = createTempGpxFile(exerciseData)
                    ?: return@withContext Result.failure(Exception("Failed to create GPX file"))
                
                try {
                    // Get access token (will auto-refresh if expired)
                    val accessToken = authManager.getAccessToken()
                        ?: return@withContext Result.failure(Exception("No access token"))
                    
                    // Get exercise name and type
                    val exerciseName = GpxUtils.getExerciseName(exerciseData)
                    val exerciseType = ExerciseUtils.getExerciseType(exerciseData)
                    
                    // Prepare multipart request
                    val requestFile = gpxFile.asRequestBody("application/gpx+xml".toMediaTypeOrNull())
                    val body = MultipartBody.Part.createFormData("file", gpxFile.name, requestFile)
                    
                    val dataType = "gpx".toRequestBody("text/plain".toMediaTypeOrNull())
                    val name = exerciseName.toRequestBody("text/plain".toMediaTypeOrNull())
                    val description = "Uploaded from Syncing Ship".toRequestBody("text/plain".toMediaTypeOrNull())
                    
                    // Map Samsung Health exercise type to Strava activity type
                    val stravaActivityType = ExerciseUtils.mapToStravaActivityType(exerciseType)
                    val activityType = stravaActivityType.toRequestBody("text/plain".toMediaTypeOrNull())
                    
                    // Determine if activity should be muted based on distance
                    val distance = ExerciseUtils.getDistance(exerciseData)
                    val shouldMute = ExerciseUtils.shouldMuteActivity(distance, exerciseType, context)
                    
                    fileLogger.i(TAG, "📤 Uploading: $exerciseName | Type: $exerciseType -> $stravaActivityType | Distance: ${String.format("%.2f", distance/1000)}km | Will mute: $shouldMute")
                    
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
                        fileLogger.e(TAG, "Upload failed: ${uploadResponse.code()} - $errorBody")
                        return@withContext Result.failure(Exception("Upload failed: ${uploadResponse.code()}"))
                    }
                    
                    val uploadData = uploadResponse.body()
                        ?: return@withContext Result.failure(Exception("Upload response is null"))
                    
                    if (uploadData.error != null) {
                        fileLogger.e(TAG, "Upload error: ${uploadData.error}")
                        return@withContext Result.failure(Exception("Upload error: ${uploadData.error}"))
                    }
                    
                    fileLogger.d(TAG, "Upload initiated. Upload ID: ${uploadData.id}, Status: ${uploadData.status}")
                    
                    // STEP 2: Poll for activity ID (upload processing can take a few seconds)
                    val activityId = pollForActivityId(accessToken, uploadData.id)
                        ?: return@withContext Result.failure(Exception("Failed to get activity ID from upload"))
                    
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
                    
                    Result.success("Successfully uploaded to Strava! Activity ID: $activityId")
                } finally {
                    // Clean up temp file
                    gpxFile.delete()
                }
            } catch (e: Exception) {
                Log.e("StravaUploader", "Error uploading to Strava", e)
                Result.failure(e)
            }
        }
    }
    
    /**
     * Poll the upload status endpoint to get the activity ID.
     * Strava processes uploads asynchronously, so we need to wait for it.
     */
    private suspend fun pollForActivityId(accessToken: String, uploadId: Long): Long? {
        val maxAttempts = 10
        val delayMs = 2000L // 2 seconds between polls
        
        repeat(maxAttempts) { attempt ->
            try {
                val response = apiService.getUploadStatus(
                    authorization = "Bearer $accessToken",
                    uploadId = uploadId
                )
                
                if (response.isSuccessful) {
                    val uploadStatus = response.body()
                    fileLogger.d(TAG, "Poll attempt ${attempt + 1}: Status=${uploadStatus?.status}, ActivityID=${uploadStatus?.activity_id}")
                    
                    // Check if we have an activity ID
                    if (uploadStatus?.activity_id != null && uploadStatus.activity_id > 0) {
                        return uploadStatus.activity_id
                    }
                    
                    // Check for error
                    if (uploadStatus?.error != null) {
                        fileLogger.e(TAG, "Upload processing error: ${uploadStatus.error}")
                        return null
                    }
                    
                    // If status is still processing, wait and try again
                    if (uploadStatus?.status == "Your activity is still being processed.") {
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
    
    private fun createTempGpxFile(exerciseData: HealthDataPoint): File? {
        return try {
            val cacheDir = context.cacheDir
            val tempFile = File(cacheDir, "temp_exercise_${System.currentTimeMillis()}.gpx")
            
            val gpxContent = GpxUtils.generateGpxContent(exerciseData)
            tempFile.writeText(gpxContent)
            
            Log.d("StravaUploader", "Created temp GPX file: ${tempFile.absolutePath}")
            tempFile
        } catch (e: Exception) {
            Log.e("StravaUploader", "Error creating temp GPX file", e)
            null
        }
    }
    
    fun isAuthenticated(): Boolean {
        return authManager.isAuthenticated()
    }
}

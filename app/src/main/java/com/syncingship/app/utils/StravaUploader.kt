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
    
    private val authManager = StravaAuthManager(context)
    private val apiService = StravaApiClient.apiService
    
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
                    // Get access token
                    val accessToken = authManager.getAccessToken()
                        ?: return@withContext Result.failure(Exception("No access token"))
                    
                    // Get exercise name
                    val exerciseName = GpxUtils.getExerciseName(exerciseData)
                    
                    // Prepare multipart request
                    val requestFile = gpxFile.asRequestBody("application/gpx+xml".toMediaTypeOrNull())
                    val body = MultipartBody.Part.createFormData("file", gpxFile.name, requestFile)
                    
                    val dataType = "gpx".toRequestBody("text/plain".toMediaTypeOrNull())
                    val name = exerciseName.toRequestBody("text/plain".toMediaTypeOrNull())
                    val description = "Uploaded from Syncing Ship".toRequestBody("text/plain".toMediaTypeOrNull())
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
                        Log.d("StravaUploader", "Upload successful: ${uploadResponse?.status}")
                        Result.success("Successfully uploaded to Strava!")
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("StravaUploader", "Upload failed: $errorBody")
                        Result.failure(Exception("Upload failed: ${response.code()}"))
                    }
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

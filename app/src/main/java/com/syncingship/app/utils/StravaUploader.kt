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
    private val syncPreferences = SyncPreferences(context)
    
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
                    val exerciseTypeCode = try {
                        val exerciseType = exerciseData.getValue(com.samsung.android.sdk.health.data.request.DataType.ExerciseType.EXERCISE_TYPE)
                        exerciseType?.let {
                            val ordinalMethod = it.javaClass.getMethod("ordinal")
                            ordinalMethod.invoke(it) as? Int
                        }
                    } catch (e: Exception) {
                        Log.e("StravaUploader", "Error getting exercise type", e)
                        null
                    }
                    
                    // Prepare multipart request
                    val requestFile = gpxFile.asRequestBody("application/gpx+xml".toMediaTypeOrNull())
                    val body = MultipartBody.Part.createFormData("file", gpxFile.name, requestFile)
                    
                    val dataType = "gpx".toRequestBody("text/plain".toMediaTypeOrNull())
                    val name = exerciseName.toRequestBody("text/plain".toMediaTypeOrNull())
                    val description = "Uploaded from Syncing Ship".toRequestBody("text/plain".toMediaTypeOrNull())
                    
                    // Map Samsung Health exercise type to Strava activity type
                    val stravaActivityType = mapToStravaActivityType(exerciseTypeCode)
                    val activityType = stravaActivityType.toRequestBody("text/plain".toMediaTypeOrNull())
                    
                    // Determine if activity should be muted based on distance
                    val shouldMute = shouldMuteActivity(exerciseData, exerciseTypeCode)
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
    
    /**
     * Determine if activity should be muted from home feed based on distance
     */
    private fun shouldMuteActivity(exerciseData: HealthDataPoint, exerciseTypeCode: Int?): Boolean {
        try {
            // Get distance from exercise data
            val distanceMeters = getDistance(exerciseData)
            if (distanceMeters <= 0) {
                return false // Don't mute if no distance data
            }
            
            val distanceKm = distanceMeters / 1000f
            
            // Check against minimum distances based on activity type
            return when (exerciseTypeCode) {
                1002 -> { // Walking
                    val minDistance = syncPreferences.minWalkDistanceKm
                    if (distanceKm < minDistance) {
                        Log.d("StravaUploader", "Muting walk: ${distanceKm}km < ${minDistance}km")
                        true
                    } else {
                        false
                    }
                }
                14001, 14002, 15001, 15003 -> { // Cycling (road, mountain, spinning, indoor)
                    val minDistance = syncPreferences.minCycleDistanceKm
                    if (distanceKm < minDistance) {
                        Log.d("StravaUploader", "Muting cycle: ${distanceKm}km < ${minDistance}km")
                        true
                    } else {
                        false
                    }
                }
                else -> false // Don't mute other activity types
            }
        } catch (e: Exception) {
            Log.e("StravaUploader", "Error determining mute status", e)
            return false
        }
    }
    
    /**
     * Extract distance from exercise data in meters
     */
    private fun getDistance(exerciseData: HealthDataPoint): Float {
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
                            // Ignore individual session errors
                        }
                    }
                }
            }
            totalDistance.toFloat()
        } catch (e: Exception) {
            Log.e("StravaUploader", "Error extracting distance", e)
            0f
        }
    }
    
    /**
     * Map Samsung Health exercise type to Strava activity type
     */
    private fun mapToStravaActivityType(exerciseType: Int?): String {
        return when (exerciseType) {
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
            else -> "Workout" // Default for unknown types
        }
    }
}

package com.syncingship.app.repository

import android.content.Context
import android.util.Log
import androidx.lifecycle.LiveData
import com.samsung.android.sdk.health.data.data.HealthDataPoint
import com.samsung.android.sdk.health.data.request.DataType
import com.syncingship.app.database.UploadQueueDao
import com.syncingship.app.database.UploadQueueDatabase
import com.syncingship.app.database.UploadQueueEntity
import com.syncingship.app.database.UploadStatus
import com.syncingship.app.utils.GpxUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class UploadQueueRepository(context: Context) {
    
    private val database = UploadQueueDatabase.getDatabase(context)
    private val dao: UploadQueueDao = database.uploadQueueDao()
    
    val allUploads: LiveData<List<UploadQueueEntity>> = dao.getAllUploads()
    val pendingCount: LiveData<Int> = dao.getPendingCount()
    
    suspend fun addToQueue(exerciseData: HealthDataPoint): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                // Check if exercise has location data
                if (!GpxUtils.hasLocationData(exerciseData)) {
                    Log.w("UploadQueueRepository", "Exercise has no location data")
                    return@withContext false
                }
                
                // Generate GPX data now while we have access to Samsung Health
                val gpxContent = try {
                    GpxUtils.generateGpxContent(exerciseData)
                } catch (e: Exception) {
                    Log.e("UploadQueueRepository", "Failed to generate GPX content", e)
                    return@withContext false
                }
                
                // Extract exercise information
                // Use startTime + hashCode as unique ID since HealthDataPoint doesn't have an id property
                val startTimeMillis = exerciseData.startTime.toEpochMilli()
                val exerciseId = "${startTimeMillis}_${exerciseData.hashCode()}"
                val exerciseName = GpxUtils.getExerciseName(exerciseData)
                val exerciseType = getExerciseType(exerciseData)
                val startTime = startTimeMillis
                val endTime = exerciseData.endTime?.toEpochMilli() ?: startTimeMillis
                val distance = getDistance(exerciseData)
                val calories = getCalories(exerciseData)
                
                // Check if already in queue
                val existing = dao.getByExerciseId(exerciseId)
                if (existing != null) {
                    Log.d("UploadQueueRepository", "Exercise already in queue: $exerciseId")
                    return@withContext false
                }
                
                // Create queue entity
                val queueEntity = UploadQueueEntity(
                    exerciseId = exerciseId,
                    exerciseName = exerciseName,
                    exerciseType = exerciseType,
                    startTime = startTime,
                    endTime = endTime,
                    distance = distance,
                    calories = calories,
                    status = UploadStatus.PENDING,
                    gpxData = gpxContent  // Store complete GPX for background upload
                )
                
                dao.insert(queueEntity)
                Log.d("UploadQueueRepository", "Added exercise to upload queue: $exerciseName")
                true
            } catch (e: Exception) {
                Log.e("UploadQueueRepository", "Error adding to queue", e)
                false
            }
        }
    }
    
    suspend fun removeFromQueue(exerciseId: String) {
        withContext(Dispatchers.IO) {
            val entity = dao.getByExerciseId(exerciseId)
            entity?.let { dao.delete(it) }
        }
    }
    
    suspend fun getUploadStatus(exerciseId: String): UploadStatus? {
        return withContext(Dispatchers.IO) {
            dao.getByExerciseId(exerciseId)?.status
        }
    }
    
    suspend fun isInQueue(exerciseId: String): Boolean {
        return withContext(Dispatchers.IO) {
            dao.getByExerciseId(exerciseId) != null
        }
    }
    
    private fun getExerciseType(exerciseData: HealthDataPoint): String {
        return try {
            exerciseData.getValue(DataType.ExerciseType.EXERCISE_TYPE)?.toString() ?: "Unknown"
        } catch (e: Exception) {
            "Unknown"
        }
    }
    
    private fun getDistance(exerciseData: HealthDataPoint): Float {
        return try {
            var totalDistance = 0.0
            val sessions = exerciseData.getValue(DataType.ExerciseType.SESSIONS)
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
                            Log.e("UploadQueueRepository", "Error extracting distance", e)
                        }
                    }
                }
            }
            totalDistance.toFloat()
        } catch (e: Exception) {
            0f
        }
    }
    
    private fun getCalories(exerciseData: HealthDataPoint): Float {
        return try {
            var totalCalories = 0.0
            val sessions = exerciseData.getValue(DataType.ExerciseType.SESSIONS)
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
                            Log.e("UploadQueueRepository", "Error extracting calories", e)
                        }
                    }
                }
            }
            totalCalories.toFloat()
        } catch (e: Exception) {
            0f
        }
    }
}

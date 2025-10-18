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
                
                // Extract exercise information
                val exerciseId = exerciseData.id ?: return@withContext false
                val exerciseName = GpxUtils.getExerciseName(exerciseData)
                val exerciseType = getExerciseType(exerciseData)
                val startTime = exerciseData.startTime.toInstant().toEpochMilli()
                val endTime = exerciseData.endTime.toInstant().toEpochMilli()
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
                    status = UploadStatus.PENDING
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
            val distanceValue = exerciseData.getValue(DataType.ExerciseType.DISTANCE)
            when (distanceValue) {
                is Float -> distanceValue
                is Double -> distanceValue.toFloat()
                is Int -> distanceValue.toFloat()
                else -> 0f
            }
        } catch (e: Exception) {
            0f
        }
    }
    
    private fun getCalories(exerciseData: HealthDataPoint): Float {
        return try {
            val caloriesValue = exerciseData.getValue(DataType.ExerciseType.CALORIES)
            when (caloriesValue) {
                is Float -> caloriesValue
                is Double -> caloriesValue.toFloat()
                is Int -> caloriesValue.toFloat()
                else -> 0f
            }
        } catch (e: Exception) {
            0f
        }
    }
}

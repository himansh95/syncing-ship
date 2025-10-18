package com.syncingship.app.database

import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface UploadQueueDao {
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: UploadQueueEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<UploadQueueEntity>)
    
    @Update
    suspend fun update(item: UploadQueueEntity)
    
    @Delete
    suspend fun delete(item: UploadQueueEntity)
    
    @Query("SELECT * FROM upload_queue WHERE status = :status ORDER BY startTime DESC")
    fun getByStatus(status: UploadStatus): LiveData<List<UploadQueueEntity>>
    
    @Query("SELECT * FROM upload_queue WHERE exerciseId = :exerciseId")
    suspend fun getByExerciseId(exerciseId: String): UploadQueueEntity?
    
    @Query("SELECT * FROM upload_queue WHERE status IN ('PENDING', 'RETRYING') ORDER BY startTime ASC LIMIT :limit")
    suspend fun getPendingUploads(limit: Int = 20): List<UploadQueueEntity>
    
    @Query("SELECT * FROM upload_queue ORDER BY startTime DESC")
    fun getAllUploads(): LiveData<List<UploadQueueEntity>>
    
    @Query("SELECT COUNT(*) FROM upload_queue WHERE status = 'PENDING'")
    fun getPendingCount(): LiveData<Int>
    
    @Query("DELETE FROM upload_queue WHERE status = 'SUCCESS' AND createdAt < :olderThan")
    suspend fun deleteOldSuccessful(olderThan: Long)
    
    @Query("UPDATE upload_queue SET status = 'FAILED', errorMessage = :error WHERE exerciseId = :exerciseId")
    suspend fun markAsFailed(exerciseId: String, error: String)
    
    @Query("UPDATE upload_queue SET status = 'SUCCESS', stravaActivityId = :activityId WHERE exerciseId = :exerciseId")
    suspend fun markAsSuccess(exerciseId: String, activityId: String)
}

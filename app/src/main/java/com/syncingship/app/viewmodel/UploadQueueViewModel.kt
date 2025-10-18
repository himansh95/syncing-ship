package com.syncingship.app.viewmodel

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.samsung.android.sdk.health.data.data.HealthDataPoint
import com.syncingship.app.database.UploadQueueEntity
import com.syncingship.app.database.UploadStatus
import com.syncingship.app.repository.UploadQueueRepository
import com.syncingship.app.workers.SyncWorker
import kotlinx.coroutines.launch

class UploadQueueViewModel(context: Context) : ViewModel() {
    
    private val repository = UploadQueueRepository(context)
    private val appContext = context.applicationContext
    
    val allUploads: LiveData<List<UploadQueueEntity>> = repository.allUploads
    val pendingCount: LiveData<Int> = repository.pendingCount
    
    fun addToQueue(exerciseData: HealthDataPoint) {
        viewModelScope.launch {
            val added = repository.addToQueue(exerciseData)
            if (added) {
                // Trigger immediate sync
                SyncWorker.scheduleImmediately(appContext)
            }
        }
    }
    
    fun removeFromQueue(exerciseId: String) {
        viewModelScope.launch {
            repository.removeFromQueue(exerciseId)
        }
    }
    
    fun getUploadStatus(exerciseId: String, callback: (UploadStatus?) -> Unit) {
        viewModelScope.launch {
            val status = repository.getUploadStatus(exerciseId)
            callback(status)
        }
    }
    
    fun isInQueue(exerciseId: String, callback: (Boolean) -> Unit) {
        viewModelScope.launch {
            val inQueue = repository.isInQueue(exerciseId)
            callback(inQueue)
        }
    }
    
    fun triggerSync() {
        SyncWorker.scheduleImmediately(appContext)
    }
}

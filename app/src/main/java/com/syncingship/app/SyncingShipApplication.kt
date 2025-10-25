/*
 * Copyright (C) 2024 Samsung Electronics Co., Ltd. All rights reserved
 */
package com.syncingship.app

import android.app.Application
import android.util.Log
import com.samsung.android.sdk.health.data.HealthDataService
import com.syncingship.app.utils.SyncPreferences
import com.syncingship.app.workers.SyncWorker

class SyncingShipApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        
        try {
            // Samsung Health SDK will be initialized when getStore() is called
            Log.d("SyncingShipApp", "Application started successfully")
            
            // Initialize background sync if enabled
            initializeBackgroundSync()
            
        } catch (e: Exception) {
            Log.e("SyncingShipApp", "Application startup failed", e)
        }
    }
    
    /**
     * Initialize background sync on app startup.
     * 
     * Samsung Health SDK does NOT support real-time observers or broadcasts.
     * Instead, we use periodic WorkManager to poll for changes every 15-30 minutes.
     * 
     * The change detection uses ChangedDataRequest with page tokens to efficiently
     * detect only NEW exercises since the last sync.
     */
    private fun initializeBackgroundSync() {
        val syncPreferences = SyncPreferences(this)
        
        if (syncPreferences.isAutoSyncEnabled) {
            Log.d("SyncingShipApp", "Auto-sync enabled - scheduling periodic sync worker")
            SyncWorker.schedule(this)
        } else {
            Log.d("SyncingShipApp", "Auto-sync disabled - canceling periodic sync")
            SyncWorker.cancel(this)
        }
    }
}

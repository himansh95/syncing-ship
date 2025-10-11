/*
 * Copyright (C) 2024 Samsung Electronics Co., Ltd. All rights reserved
 */
package com.syncingship.app

import android.app.Application
import android.util.Log
import com.samsung.android.sdk.health.data.HealthDataService

class SyncingShipApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        
        try {
            // Samsung Health SDK will be initialized when getStore() is called
            Log.d("SyncingShipApp", "Application started successfully")
        } catch (e: Exception) {
            Log.e("SyncingShipApp", "Application startup failed", e)
        }
    }
}

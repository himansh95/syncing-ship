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
            // Initialize Samsung Health SDK
            HealthDataService.initialize(this)
            Log.d("SyncingShipApp", "Samsung Health SDK initialized successfully")
        } catch (e: Exception) {
            Log.e("SyncingShipApp", "Failed to initialize Samsung Health SDK", e)
        }
    }
}

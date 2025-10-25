/*
 * Copyright (C) 2024 Samsung Electronics Co., Ltd. All rights reserved
 */
package com.syncingship.app.viewmodel

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.samsung.android.sdk.health.data.HealthDataService

class HealthViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when (modelClass) {
        HealthMainViewModel::class.java -> {
            try {
                HealthMainViewModel(HealthDataService.getStore(context))
            } catch (e: Exception) {
                Log.e("HealthViewModelFactory", "Failed to create HealthMainViewModel", e)
                throw e
            }
        }
        ExerciseViewModel::class.java -> {
            try {
                ExerciseViewModel(HealthDataService.getStore(context))
            } catch (e: Exception) {
                Log.e("HealthViewModelFactory", "Failed to create ExerciseViewModel", e)
                throw e
            }
        }
        else -> throw IllegalArgumentException("Unknown ViewModel class")
    } as T
}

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
        }        StepViewModel::class.java -> {
            try {
                StepViewModel(HealthDataService.getStore(context))
            } catch (e: Exception) {
                Log.e("HealthViewModelFactory", "Failed to create StepViewModel", e)
                throw e
            }
        }

        NutritionViewModel::class.java -> {
            try {
                NutritionViewModel(HealthDataService.getStore(context))
            } catch (e: Exception) {
                Log.e("HealthViewModelFactory", "Failed to create NutritionViewModel", e)
                throw e
            }
        }

        HeartRateViewModel::class.java -> {
            try {
                HeartRateViewModel(HealthDataService.getStore(context))
            } catch (e: Exception) {
                Log.e("HealthViewModelFactory", "Failed to create HeartRateViewModel", e)
                throw e
            }
        }

        SleepViewModel::class.java -> {
            try {
                SleepViewModel(HealthDataService.getStore(context))
            } catch (e: Exception) {
                Log.e("HealthViewModelFactory", "Failed to create SleepViewModel", e)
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

        ChooseFoodViewModel::class.java ->
            ChooseFoodViewModel(HealthDataService.getStore(context))

        UpdateFoodViewModel::class.java ->
            UpdateFoodViewModel(HealthDataService.getStore(context))

        else -> throw IllegalArgumentException("Unknown ViewModel class")
    } as T
}

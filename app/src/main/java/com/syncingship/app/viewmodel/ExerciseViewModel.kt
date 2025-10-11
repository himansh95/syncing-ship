/*
 * Copyright (C) 2024 Samsung Electronics Co., Ltd. All rights reserved
 */
package com.syncingship.app.viewmodel

import androidx.databinding.ObservableField
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.syncingship.app.utils.AppConstants
import com.syncingship.app.utils.dateFormat
import android.util.Log
import com.samsung.android.sdk.health.data.HealthDataStore
import com.samsung.android.sdk.health.data.data.HealthDataPoint
import com.samsung.android.sdk.health.data.request.DataTypes
import com.samsung.android.sdk.health.data.request.LocalTimeFilter
import com.samsung.android.sdk.health.data.request.Ordering
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDateTime
import kotlinx.coroutines.launch

class ExerciseViewModel(private val healthDataStore: HealthDataStore) :
    ViewModel() {

    private val _exceptionResponse = MutableStateFlow(Throwable("Default"))
    private val _exerciseData = MutableLiveData<List<HealthDataPoint>>()
    private val exceptionHandler = CoroutineExceptionHandler { _, exception ->
        viewModelScope.launch {
            _exceptionResponse.emit(exception)
        }
    }
    val exerciseData: LiveData<List<HealthDataPoint>> = _exerciseData
    val exceptionResponse: StateFlow<Throwable> = _exceptionResponse
    val dayStartTimeAsText = ObservableField<String>()

    fun readExerciseData(dateTime: LocalDateTime) {
        Log.d("ExerciseViewModel", "Reading exercise data for date: $dateTime")
        dayStartTimeAsText.set(dateTime.format(dateFormat))

        val localTimeFilter = LocalTimeFilter.of(dateTime, dateTime.plusDays(1))
        val readRequest = DataTypes.EXERCISE.readDataRequestBuilder
            .setLocalTimeFilter(localTimeFilter)
            .setOrdering(Ordering.DESC)
            .build()

        /**  Make SDK call to read exercise data */
        viewModelScope.launch(AppConstants.SCOPE_IO_DISPATCHERS + exceptionHandler) {
            try {
                Log.d("ExerciseViewModel", "Making Samsung Health API call...")
                val result = healthDataStore.readData(readRequest)
                val exerciseDataList = result.dataList
                Log.d("ExerciseViewModel", "Received ${exerciseDataList.size} exercise records")
                processDataResponse(exerciseDataList)
            } catch (e: Exception) {
                Log.e("ExerciseViewModel", "Error reading exercise data", e)
                _exerciseData.postValue(emptyList())
            }
        }
    }

    private fun processDataResponse(
        result: List<HealthDataPoint>
    ) {
        _exerciseData.postValue(result)
    }

    fun setDefaultValueToExceptionResponse() {
        viewModelScope.launch {
            _exceptionResponse.emit(Throwable("Default"))
        }
    }
}

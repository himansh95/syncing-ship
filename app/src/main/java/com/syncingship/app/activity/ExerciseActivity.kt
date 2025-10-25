/*
 * Copyright (C) 2024 Samsung Electronics Co., Ltd. All rights reserved
 */
package com.syncingship.app.activity

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.syncingship.app.R
import com.syncingship.app.databinding.ExerciseBinding
import com.syncingship.app.adapters.ExerciseAdapter
import com.syncingship.app.utils.AppConstants.currentDate
import com.syncingship.app.utils.AppConstants.minimumDate
import com.syncingship.app.utils.SwipeDetector
import com.syncingship.app.utils.SwipeDetector.OnSwipeEvent
import com.syncingship.app.utils.SwipeDetector.SwipeTypeEnum
import com.syncingship.app.utils.resolveException
import com.syncingship.app.utils.showDatePickerDialogueBox
import com.syncingship.app.utils.showToast
import com.syncingship.app.utils.ExerciseChangeDetector
import com.syncingship.app.utils.SyncPreferences
import com.syncingship.app.viewmodel.HealthViewModelFactory
import com.syncingship.app.viewmodel.ExerciseViewModel
import com.syncingship.app.viewmodel.UploadQueueViewModel
import com.syncingship.app.workers.SyncWorker
import com.samsung.android.sdk.health.data.HealthDataService
import kotlinx.coroutines.launch
import android.util.Log

class ExerciseActivity : AppCompatActivity() {

    private lateinit var binding: ExerciseBinding
    private lateinit var exerciseAdapter: ExerciseAdapter
    private lateinit var exerciseViewModel: ExerciseViewModel
    private lateinit var uploadQueueViewModel: UploadQueueViewModel
    private lateinit var changeDetector: ExerciseChangeDetector
    private lateinit var syncPreferences: SyncPreferences
    private var startDate = currentDate
    
    companion object {
        private const val TAG = "ExerciseActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        exerciseViewModel = ViewModelProvider(
            this, HealthViewModelFactory(this)
        )[ExerciseViewModel::class.java]
        
        // Initialize upload queue ViewModel
        uploadQueueViewModel = UploadQueueViewModel(this)
        
        // Initialize sync preferences
        syncPreferences = SyncPreferences(this)
        
        // Initialize change detector with HealthDataStore
        val healthDataStore = HealthDataService.getStore(this)
        changeDetector = ExerciseChangeDetector(this, healthDataStore)

        exerciseAdapter = ExerciseAdapter()

        binding = DataBindingUtil
            .setContentView<ExerciseBinding>(this, R.layout.exercise)
            .apply {
                viewModel = exerciseViewModel
                exerciseList.layoutManager = LinearLayoutManager(this@ExerciseActivity)
                exerciseList.adapter = exerciseAdapter
            }

        initializeOnClickListeners()
        setSwipeDetector()
        setExerciseDataObservers()
        setupBackgroundSync()
    }

    private fun initializeOnClickListeners() {
        binding.movePreviousDate.setOnClickListener {
            movePreviousDate()
        }

        binding.moveNextDate.setOnClickListener {
            moveNextDate()
        }

        binding.datePicker.setOnClickListener {
            showDatePickerDialogueBox(this@ExerciseActivity, startDate) { newStartDate ->
                startDate = newStartDate
                if (startDate == minimumDate) {
                    binding.movePreviousDate.setColorFilter(getColor(R.color.silver))
                } else {
                    binding.movePreviousDate.setColorFilter(getColor(R.color.black))
                }
                if (newStartDate == currentDate) {
                    binding.moveNextDate.setColorFilter(getColor(R.color.silver))
                } else {
                    binding.moveNextDate.setColorFilter(getColor(R.color.black))
                }
                exerciseViewModel.readExerciseData(startDate)
            }
        }
    }

    private fun setSwipeDetector() {
        SwipeDetector(binding.exerciseList).setOnSwipeListener(object : OnSwipeEvent {
            override fun swipeEventDetected(
                swipeType: SwipeTypeEnum
            ) {
                if (swipeType == SwipeTypeEnum.LEFT_TO_RIGHT) {
                    movePreviousDate()
                } else if (swipeType == SwipeTypeEnum.RIGHT_TO_LEFT) {
                    moveNextDate()
                }
            }
        })
    }

    private fun setExerciseDataObservers() {
        /**  Update exercise UI */
        exerciseViewModel.exerciseData.observe(this) {
            exerciseAdapter.updateList(it)
        }

        /** Show toast on exception occurrence **/
        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                exerciseViewModel.exceptionResponse.collect { exception ->
                    if(exception.message!! != "Default"){
                        showToast(this@ExerciseActivity, exception.message!!)
                        resolveException(exception, this@ExerciseActivity)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (startDate == currentDate) {
            binding.moveNextDate.setColorFilter(getColor(R.color.silver))
        }
        exerciseViewModel.readExerciseData(startDate)
        
        // Detect new exercises when activity resumes
        detectNewExercises()
    }
    
    /**
     * Setup background sync functionality
     */
    private fun setupBackgroundSync() {
        // Enable auto-sync by default (can be toggled in settings later)
        if (!syncPreferences.isAutoSyncEnabled) {
            syncPreferences.isAutoSyncEnabled = true
            Log.d(TAG, "Auto-sync enabled by default")
        }
        
        // Schedule periodic sync worker to check for new exercises
        if (syncPreferences.isAutoSyncEnabled) {
            SyncWorker.schedule(this)
            Log.d(TAG, "Periodic sync worker scheduled for exercise monitoring")
        }
        
        // Observe pending upload count
        uploadQueueViewModel.pendingCount.observe(this) { count ->
            Log.d(TAG, "Pending uploads: $count")
            // TODO: Update UI to show pending count badge
        }
    }
    
    /**
     * Detect new exercises using ChangeReadable interface and queue them for upload
     */
    private fun detectNewExercises() {
        lifecycleScope.launch {
            try {
                Log.d(TAG, "Detecting new exercises...")
                val newCount = changeDetector.detectAndQueueNewExercises()
                
                if (newCount > 0) {
                    Log.d(TAG, "Queued $newCount new exercise(s) for upload")
                    showToast(this@ExerciseActivity, "Queued $newCount new exercise(s) for background upload")
                    
                    // Trigger immediate sync for new exercises
                    SyncWorker.scheduleImmediately(this@ExerciseActivity)
                } else {
                    Log.d(TAG, "No new exercises to queue")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error detecting new exercises", e)
                // Don't show error to user - this is a background operation
            }
        }
    }

    override fun onStop() {
        super.onStop()
        exerciseViewModel.setDefaultValueToExceptionResponse()
    }

    private fun movePreviousDate() {
        if (startDate > minimumDate) {
            startDate = startDate.minusDays(1)
            if (startDate == minimumDate) {
                binding.movePreviousDate.setColorFilter(getColor(R.color.silver))
            }
            binding.moveNextDate.setColorFilter(getColor(R.color.black))
            exerciseViewModel.readExerciseData(startDate)
        }
    }

    private fun moveNextDate() {
        if (startDate < currentDate) {
            startDate = startDate.plusDays(1)
            if (startDate == currentDate) {
                binding.moveNextDate.setColorFilter(getColor(R.color.silver))
            }
            binding.movePreviousDate.setColorFilter(getColor(R.color.black))
            exerciseViewModel.readExerciseData(startDate)
        }
    }
}

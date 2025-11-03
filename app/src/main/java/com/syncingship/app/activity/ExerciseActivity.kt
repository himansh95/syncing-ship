/*
 * Copyright (C) 2024 Samsung Electronics Co., Ltd. All rights reserved
 */
package com.syncingship.app.activity

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.syncingship.app.R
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
        setContentView(R.layout.exercise_modern)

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

        // Initialize views
        initializeViews()
        
        // Setup toolbar
        setupToolbar()

        initializeOnClickListeners()
        setSwipeDetector()
        setExerciseDataObservers()
        setupBackgroundSync()
    }
    
    private fun initializeViews() {
        val recyclerView = findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rv_exercise_list)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = exerciseAdapter
    }
    
    private fun setupToolbar() {
        val toolbar = findViewById<com.google.android.material.appbar.MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun initializeOnClickListeners() {
        val btnPreviousDay = findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_previous_day)
        val btnNextDay = findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_next_day)
        val layoutDatePicker = findViewById<android.widget.LinearLayout>(R.id.layout_date_picker)
        
        btnPreviousDay.setOnClickListener {
            movePreviousDate()
        }

        btnNextDay.setOnClickListener {
            moveNextDate()
        }

        layoutDatePicker.setOnClickListener {
            showDatePickerDialogueBox(this@ExerciseActivity, startDate) { newStartDate ->
                startDate = newStartDate
                updateDateDisplay()
                updateNavigationButtons()
                exerciseViewModel.readExerciseData(startDate)
            }
        }
        
        // Initial update
        updateDateDisplay()
        updateNavigationButtons()
    }
    
    private fun updateDateDisplay() {
        val tvSelectedDate = findViewById<android.widget.TextView>(R.id.tv_selected_date)
        val tvDayLabel = findViewById<android.widget.TextView>(R.id.tv_day_label)
        
        // Format date
        val formatter = java.time.format.DateTimeFormatter.ofPattern("MMM dd, yyyy")
        tvSelectedDate.text = startDate.format(formatter)
        
        // Update day label
        tvDayLabel.text = when {
            startDate == currentDate -> "Today"
            startDate == currentDate.minusDays(1) -> "Yesterday"
            startDate == currentDate.plusDays(1) -> "Tomorrow"
            else -> {
                val dayOfWeek = startDate.dayOfWeek.toString().lowercase().replaceFirstChar { it.uppercase() }
                dayOfWeek
            }
        }
    }
    
    private fun updateNavigationButtons() {
        val btnPreviousDay = findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_previous_day)
        val btnNextDay = findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_next_day)
        
        // Disable previous button if at minimum date
        btnPreviousDay.isEnabled = startDate > minimumDate
        btnPreviousDay.alpha = if (startDate > minimumDate) 1.0f else 0.3f
        
        // Disable next button if at current date
        btnNextDay.isEnabled = startDate < currentDate
        btnNextDay.alpha = if (startDate < currentDate) 1.0f else 0.3f
    }

    private fun setSwipeDetector() {
        val recyclerView = findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rv_exercise_list)
        SwipeDetector(recyclerView).setOnSwipeListener(object : OnSwipeEvent {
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
        val recyclerView = findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rv_exercise_list)
        val emptyState = findViewById<android.widget.LinearLayout>(R.id.layout_empty_state)
        val exerciseCountCard = findViewById<com.google.android.material.card.MaterialCardView>(R.id.card_exercise_count)
        val exerciseCountText = findViewById<android.widget.TextView>(R.id.tv_exercise_count)
        val loadingState = findViewById<android.widget.LinearLayout>(R.id.layout_loading)
        
        /**  Update exercise UI */
        exerciseViewModel.exerciseData.observe(this) { exercises ->
            exerciseAdapter.updateList(exercises)
            
            // Show/hide empty state
            val isEmpty = exercises.isEmpty()
            recyclerView.visibility = if (isEmpty) android.view.View.GONE else android.view.View.VISIBLE
            emptyState.visibility = if (isEmpty) android.view.View.VISIBLE else android.view.View.GONE
            exerciseCountCard.visibility = if (isEmpty) android.view.View.GONE else android.view.View.VISIBLE
            loadingState.visibility = android.view.View.GONE
            
            // Update exercise count
            if (!isEmpty) {
                val countText = if (exercises.size == 1) "1 Activity" else "${exercises.size} Activities"
                exerciseCountText.text = countText
            }
        }

        /** Show toast on exception occurrence **/
        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                exerciseViewModel.exceptionResponse.collect { exception ->
                    if(exception.message!! != "Default"){
                        showToast(this@ExerciseActivity, exception.message!!)
                        resolveException(exception, this@ExerciseActivity)
                        // Hide loading state on error
                        loadingState.visibility = android.view.View.GONE
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateNavigationButtons()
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
            updateDateDisplay()
            updateNavigationButtons()
            exerciseViewModel.readExerciseData(startDate)
        }
    }

    private fun moveNextDate() {
        if (startDate < currentDate) {
            startDate = startDate.plusDays(1)
            updateDateDisplay()
            updateNavigationButtons()
            exerciseViewModel.readExerciseData(startDate)
        }
    }
}

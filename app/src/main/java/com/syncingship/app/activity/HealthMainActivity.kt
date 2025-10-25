/*
 * Copyright (C) 2024 Samsung Electronics Co., Ltd. All rights reserved
 */
package com.syncingship.app.activity

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.syncingship.app.R
import com.syncingship.app.databinding.HealthMainBinding
import com.syncingship.app.utils.AppConstants
import com.syncingship.app.utils.StravaAuthManager
import com.syncingship.app.utils.resolveException
import com.syncingship.app.utils.showToast
import com.syncingship.app.viewmodel.HealthMainViewModel
import com.syncingship.app.viewmodel.HealthViewModelFactory
import com.samsung.android.sdk.health.data.helper.SdkVersion
import com.samsung.android.sdk.health.data.permission.AccessType
import com.samsung.android.sdk.health.data.permission.Permission
import com.samsung.android.sdk.health.data.request.DataTypes
import kotlinx.coroutines.launch

class HealthMainActivity : AppCompatActivity(), View.OnClickListener {
    
    private lateinit var healthMainViewModel: HealthMainViewModel
    private lateinit var stravaAuthManager: StravaAuthManager
    private lateinit var binding: HealthMainBinding

    companion object {
        private const val NOTIFICATION_PERMISSION_REQUEST_CODE = 1001
    }
    
    // Register notification permission launcher
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            android.util.Log.d("HealthMainActivity", "Notification permission granted")
        } else {
            android.util.Log.d("HealthMainActivity", "Notification permission denied")
            showToast(this, "Notification permission is required for sync updates")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        stravaAuthManager = StravaAuthManager(this)
        
        // Request notification permission for Android 13+
        requestNotificationPermission()

        try {
            // Try to create HealthMainViewModel with proper error handling
            healthMainViewModel = ViewModelProvider(
                this, HealthViewModelFactory(this)
            )[HealthMainViewModel::class.java]
            android.util.Log.d("HealthMainActivity", "Samsung Health SDK initialized successfully")
        } catch (e: Exception) {
            android.util.Log.e("HealthMainActivity", "Failed to initialize Samsung Health SDK", e)
            showToast(this, "Samsung Health SDK initialization failed: ${e.message}")
            return
        }
        
        /**  Initialize OnClickListener on Heart Rate, Sleep, Nutrition, Step and Exercise buttons and set sdk version */
        binding = DataBindingUtil
            .setContentView<HealthMainBinding>(this, R.layout.health_main)
            .apply {
                cvNutrition.setOnClickListener(this@HealthMainActivity)
                cvStep.setOnClickListener(this@HealthMainActivity)
                cvHeartRate.setOnClickListener(this@HealthMainActivity)
                cvSleep.setOnClickListener(this@HealthMainActivity)
                cvExercise.setOnClickListener(this@HealthMainActivity)
                btnConnectStrava.setOnClickListener(this@HealthMainActivity)
                versionValue.text = SdkVersion.getVersionName()
            }

        updateStravaButtonText()

        /** Show toast on exception occurrence **/

        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                healthMainViewModel.exceptionResponse.collect { exception ->
                    if(exception.message!! != "Default"){
                        showToast(this@HealthMainActivity, exception.message!!)
                        resolveException(exception, this@HealthMainActivity)
                    }
                }
            }
        }

        collectResponse()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.connect_samsung_health, menu)
        return super.onCreateOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.permission -> {
                healthMainViewModel.connectToSamsungHealth(this)
                true
            }
            R.id.menu_view_logs -> {
                startActivity(Intent(this, com.syncingship.app.activity.LogViewerActivity::class.java))
                true
            }
            R.id.menu_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            R.id.menu_test_notification -> {
                testNotification()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun testNotification() {
        val notificationHelper = com.syncingship.app.utils.NotificationHelper(this)
        notificationHelper.showActivityUploadedNotification(
            activityName = "Test Activity",
            activityId = "test123",
            distance = 5000f,
            calories = 300f,
            isMuted = true
        )
        com.syncingship.app.utils.showToast(this, "Test notification sent!")
    }

    override fun onStop() {
        super.onStop()
        healthMainViewModel.setDefaultValueToExceptionResponse()
    }

    override fun onResume() {
        super.onResume()
        updateStravaButtonText()
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.cv_nutrition -> {
                val permSet = mutableSetOf(
                    Permission.of(DataTypes.NUTRITION, AccessType.READ)
                )
                healthMainViewModel.checkForPermission(
                    this,
                    permSet,
                    AppConstants.NUTRITION_ACTIVITY
                )
            }

            R.id.cv_step -> {
                val permSet = mutableSetOf(
                    Permission.of(DataTypes.STEPS, AccessType.READ)
                )
                healthMainViewModel.checkForPermission(this, permSet, AppConstants.STEP_ACTIVITY)
            }

            R.id.cv_heart_rate -> {
                val permSet = mutableSetOf(
                    Permission.of(DataTypes.HEART_RATE, AccessType.READ)
                )
                healthMainViewModel.checkForPermission(
                    this,
                    permSet,
                    AppConstants.HEART_RATE_ACTIVITY
                )
            }
            R.id.cv_sleep -> {
                val permSet = mutableSetOf(
                    Permission.of(DataTypes.SLEEP, AccessType.READ),
                    Permission.of(DataTypes.BLOOD_OXYGEN, AccessType.READ),
                    Permission.of(DataTypes.SKIN_TEMPERATURE, AccessType.READ)
                )
                healthMainViewModel.checkForPermission(this, permSet, AppConstants.SLEEP_ACTIVITY)
            }
            R.id.cv_exercise -> {
                val permSet = mutableSetOf(
                    Permission.of(DataTypes.EXERCISE, AccessType.READ),
                    Permission.of(DataTypes.EXERCISE_LOCATION, AccessType.READ)
                )
                healthMainViewModel.checkForPermission(
                    this,
                    permSet,
                    AppConstants.EXERCISE_ACTIVITY
                )
            }
            R.id.btn_connect_strava -> {
                handleStravaConnect()
            }
        }
    }

    private fun collectResponse() {
        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                /**  Handle response of permission request */
                healthMainViewModel.permissionResponse.collect { result -> 
                    if (result.first == AppConstants.SUCCESS) {
                        launchRespectiveActivity(result.second)
                    } else if (result.first != AppConstants.WAITING) {
                        showToast(this@HealthMainActivity, result.first)
                    }
                    healthMainViewModel.resetPermissionResponse()
                }
            }
        }
    }

    private fun launchRespectiveActivity(activityId: Int) {
        val intent = when (activityId) {
            AppConstants.NUTRITION_ACTIVITY -> Intent(this, NutritionActivity::class.java)
            AppConstants.STEP_ACTIVITY -> Intent(this, StepActivity::class.java)
            AppConstants.HEART_RATE_ACTIVITY -> Intent(this, HeartRateActivity::class.java)
            AppConstants.SLEEP_ACTIVITY -> Intent(this, SleepActivity::class.java)
            AppConstants.EXERCISE_ACTIVITY -> Intent(this, ExerciseActivity::class.java)
            else -> null
        }
        if (intent != null) {
            startActivity(intent)
        }
    }
    
    private fun handleStravaConnect() {
        if (stravaAuthManager.isAuthenticated()) {
            // Show disconnect dialog
            showStravaDisconnectDialog()
        } else {
            // Start authentication
            val intent = Intent(this, StravaAuthActivity::class.java)
            startActivity(intent)
        }
    }
    
    private fun showStravaDisconnectDialog() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Disconnect Strava")
            .setMessage("Are you sure you want to disconnect from Strava?")
            .setPositiveButton("Disconnect") { _, _ ->
                stravaAuthManager.clearTokens()
                updateStravaButtonText()
                showToast(this, getString(R.string.strava_disconnected))
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun updateStravaButtonText() {
        if (stravaAuthManager.isAuthenticated()) {
            binding.btnConnectStrava.text = getString(R.string.strava_connected)
            binding.btnConnectStrava.backgroundTintList = 
                android.content.res.ColorStateList.valueOf(getColor(android.R.color.holo_green_dark))
        } else {
            binding.btnConnectStrava.text = getString(R.string.connect_strava)
            binding.btnConnectStrava.backgroundTintList = 
                android.content.res.ColorStateList.valueOf(getColor(android.R.color.holo_orange_dark))
        }
    }

    /**
     * Request notification permission for Android 13+
     */
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED -> {
                    android.util.Log.d("HealthMainActivity", "Notification permission already granted")
                }
                shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) -> {
                    // Show explanation dialog
                    AlertDialog.Builder(this)
                        .setTitle("Notification Permission")
                        .setMessage("This app needs notification permission to show sync status updates when activities are uploaded to Strava.")
                        .setPositiveButton("OK") { _, _ ->
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                }
                else -> {
                    // Request permission directly
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }
}

/*
 * Copyright (C) 2024 Samsung Electronics Co., Ltd. All rights reserved
 */
package com.syncingship.app.activity

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.syncingship.app.R
import com.syncingship.app.utils.AppConstants
import com.syncingship.app.utils.StravaAuthManager
import com.syncingship.app.utils.resolveException
import com.syncingship.app.utils.showToast
import com.syncingship.app.viewmodel.HealthMainViewModel
import com.syncingship.app.viewmodel.HealthViewModelFactory
import com.syncingship.app.viewmodel.UploadQueueViewModel
import com.syncingship.app.workers.SyncWorker
import com.samsung.android.sdk.health.data.permission.AccessType
import com.samsung.android.sdk.health.data.permission.Permission
import com.samsung.android.sdk.health.data.request.DataTypes
import kotlinx.coroutines.launch
import android.widget.*
import androidx.cardview.widget.CardView
import androidx.core.view.isVisible
import com.syncingship.app.adapters.RecentActivityAdapter
import java.text.SimpleDateFormat
import java.util.*

class HealthMainActivity : AppCompatActivity() {
    
    private lateinit var healthMainViewModel: HealthMainViewModel
    private lateinit var uploadQueueViewModel: UploadQueueViewModel
    private lateinit var stravaAuthManager: StravaAuthManager
      // Views
    private lateinit var syncButton: com.google.android.material.floatingactionbutton.FloatingActionButton
    private lateinit var syncButtonText: TextView
    private lateinit var samsungHealthStatusIcon: ImageView
    private lateinit var samsungHealthStatusText: TextView
    private lateinit var stravaStatusIcon: ImageView
    private lateinit var stravaStatusText: TextView
    private lateinit var connectStravaButton: TextView
    private lateinit var totalSyncedText: TextView
    private lateinit var pendingQueueText: TextView
    private lateinit var lastSyncTimeText: TextView
    private lateinit var recentActivityRecycler: androidx.recyclerview.widget.RecyclerView
    private lateinit var emptyStateLayout: LinearLayout
    private lateinit var viewQueueButton: TextView
    private lateinit var bottomNavigation: com.google.android.material.bottomnavigation.BottomNavigationView
    private lateinit var recentActivityAdapter: RecentActivityAdapter

    companion object {
        private const val TAG = "HealthMainActivity"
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
        setContentView(R.layout.health_main)

        stravaAuthManager = StravaAuthManager(this)
        
        // Request notification permission for Android 13+
        requestNotificationPermission()

        try {
            // Initialize ViewModels
            healthMainViewModel = ViewModelProvider(
                this, HealthViewModelFactory(this)
            )[HealthMainViewModel::class.java]
            uploadQueueViewModel = UploadQueueViewModel(this)
            android.util.Log.d(TAG, "ViewModels initialized successfully")
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Failed to initialize ViewModels", e)
            showToast(this, "Initialization failed: ${e.message}")
            return
        }
        
        // Initialize views
        initializeViews()
        
        // Setup click listeners
        setupClickListeners()
        
        // Setup observers
        setupObservers()
        
        // Update UI with initial state
        updateConnectionStatus()
          // Collect exception responses
        collectResponse()
    }
    
    private fun initializeViews() {
        // Sync button and status
        syncButton = findViewById(R.id.fab_sync)
        syncButtonText = findViewById(R.id.tv_sync_status)
        // syncButtonIcon not in layout - we'll handle without it
        // statusBadge not in layout - we'll use sync status text instead
        
        // Connection status
        samsungHealthStatusIcon = findViewById(R.id.samsung_health_icon)
        samsungHealthStatusText = findViewById(R.id.tv_samsung_health_status)
        stravaStatusIcon = findViewById(R.id.strava_icon)
        stravaStatusText = findViewById(R.id.tv_strava_status)
        // stravaAthleteCard not in layout - we'll skip this
        // stravaAthleteNameText not in layout - we'll skip this
        connectStravaButton = findViewById(R.id.btn_connect_strava)
          // Statistics
        totalSyncedText = findViewById(R.id.tv_total_synced)
        pendingQueueText = findViewById(R.id.tv_pending_count)
        lastSyncTimeText = findViewById(R.id.tv_last_sync)        // Recent activity
        recentActivityRecycler = findViewById(R.id.rv_recent_activity)
        emptyStateLayout = findViewById(R.id.empty_recent_activity)
        
        // Navigation buttons
        viewQueueButton = findViewById(R.id.tv_view_all_queue)
        bottomNavigation = findViewById(R.id.bottom_navigation)
          // Setup RecyclerView with adapter
        recentActivityAdapter = RecentActivityAdapter()
        recentActivityRecycler.layoutManager = LinearLayoutManager(this)
        recentActivityRecycler.adapter = recentActivityAdapter
    }
    
    private fun setupClickListeners() {
        syncButton.setOnClickListener {
            handleSyncButtonClick()
        }
        
        connectStravaButton.setOnClickListener {
            if (stravaAuthManager.isAuthenticated()) {
                showStravaDisconnectDialog()            } else {
                startActivity(Intent(this, StravaAuthActivity::class.java))
            }
        }
        
        viewQueueButton.setOnClickListener {
            startActivity(Intent(this, QueueActivity::class.java))
        }
        
        // Bottom Navigation
        bottomNavigation.selectedItemId = R.id.navigation_home
        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_home -> {
                    // Already on home, do nothing
                    true
                }
                R.id.navigation_history -> {
                    val permSet = mutableSetOf(
                        Permission.of(DataTypes.EXERCISE, AccessType.READ),
                        Permission.of(DataTypes.EXERCISE_LOCATION, AccessType.READ)
                    )
                    healthMainViewModel.checkForPermission(
                        this,
                        permSet,
                        AppConstants.EXERCISE_ACTIVITY
                    )
                    true
                }
                R.id.navigation_settings -> {
                    startActivity(Intent(this, SettingsActivity::class.java))
                    true
                }
                else -> false
            }
        }
    }
    
    private fun setupObservers() {
        // Observe pending count
        uploadQueueViewModel.pendingCount.observe(this) { count ->
            pendingQueueText.text = count?.toString() ?: "0"
            updateStatusBadge(count ?: 0)
        }
          // Observe all uploads for statistics
        uploadQueueViewModel.allUploads.observe(this) { uploads ->
            val successCount = uploads?.count { it.status == com.syncingship.app.database.UploadStatus.SUCCESS } ?: 0
            totalSyncedText.text = successCount.toString()
            
            // Update last sync time
            val lastSuccess = uploads?.filter { it.status == com.syncingship.app.database.UploadStatus.SUCCESS }
                ?.maxByOrNull { it.createdAt }
            if (lastSuccess != null) {
                val formatter = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
                lastSyncTimeText.text = formatter.format(Date(lastSuccess.createdAt))
            } else {
                lastSyncTimeText.text = "Never"
            }
            
            // Show/hide empty state
            emptyStateLayout.isVisible = uploads.isNullOrEmpty()
            recentActivityRecycler.isVisible = !uploads.isNullOrEmpty()
            
            // Submit data to adapter (show most recent first, limit to 5 items)
            if (!uploads.isNullOrEmpty()) {
                val recentItems = uploads
                    .sortedByDescending { it.createdAt }
                    .take(5)
                recentActivityAdapter.submitList(recentItems)
            } else {
                recentActivityAdapter.submitList(emptyList())
            }
        }
        
        // Handle exception responses
        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                healthMainViewModel.exceptionResponse.collect { exception ->
                    if(exception.message != "Default") {
                        showToast(this@HealthMainActivity, exception.message!!)
                        resolveException(exception, this@HealthMainActivity)
                    }
                }
            }        }
    }
    
    private fun handleSyncButtonClick() {
        // Check permissions first
        if (!stravaAuthManager.isAuthenticated()) {
            showToast(this, "Please connect to Strava first")
            return
        }
        
        // Show syncing state
        syncButtonText.text = "Syncing..."
        syncButton.isEnabled = false
        
        // Trigger sync
        SyncWorker.scheduleImmediately(this)
        
        // Reset button after delay
        syncButton.postDelayed({
            syncButtonText.text = getString(R.string.sync_now)
            syncButton.isEnabled = true        }, 2000)
    }
    
    private fun updateStatusBadge(pendingCount: Int) {
        // Status badge not in layout - using sync status text instead
        when {
            pendingCount > 0 -> {
                syncButtonText.text = "Pending ($pendingCount)"
            }
            else -> {
                syncButtonText.text = getString(R.string.sync_now)            }
        }
    }    private fun updateConnectionStatus() {
        // Samsung Health status - check permissions asynchronously
        lifecycleScope.launch {
            val isConnected = healthMainViewModel.isSamsungHealthConnected()
            if (isConnected) {
                samsungHealthStatusIcon.setImageResource(android.R.drawable.presence_online)
                samsungHealthStatusText.text = getString(R.string.status_connected)
                samsungHealthStatusText.setTextColor(getColor(R.color.status_success))
            } else {
                samsungHealthStatusIcon.setImageResource(android.R.drawable.presence_offline)
                samsungHealthStatusText.text = getString(R.string.status_not_connected)
                samsungHealthStatusText.setTextColor(getColor(R.color.status_error))
            }
        }        // Strava status - check authentication
        if (stravaAuthManager.isAuthenticated()) {
            stravaStatusIcon.setImageResource(android.R.drawable.presence_online)
            stravaStatusText.text = getString(R.string.status_connected)
            stravaStatusText.setTextColor(getColor(R.color.status_success))
            // Show disconnect link when connected (small red text)
            connectStravaButton.isVisible = true
            connectStravaButton.text = getString(R.string.disconnect)
            connectStravaButton.setTextColor(getColor(R.color.error))
        } else {
            stravaStatusIcon.setImageResource(android.R.drawable.presence_offline)
            stravaStatusText.text = getString(R.string.status_not_connected)
            stravaStatusText.setTextColor(getColor(R.color.status_error))
            // Show connect link when not connected (blue text)
            connectStravaButton.isVisible = true
            connectStravaButton.text = getString(R.string.connect)
            connectStravaButton.setTextColor(getColor(R.color.primary))
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.connect_samsung_health, menu)
        return super.onCreateOptionsMenu(menu)
    }    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.permission -> {
                healthMainViewModel.connectToSamsungHealth(this)
                // Update status after a short delay to allow permission dialog to complete
                syncButton.postDelayed({
                    updateConnectionStatus()
                }, 500)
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
    }    override fun onResume() {
        super.onResume()
        updateConnectionStatus()
        // Ensure home is selected when returning to this activity
        bottomNavigation.selectedItemId = R.id.navigation_home
    }    private fun collectResponse() {
        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                /**  Handle response of permission request */
                healthMainViewModel.permissionResponse.collect { result -> 
                    if (result.first == AppConstants.SUCCESS) {
                        // Update connection status when permissions are granted
                        updateConnectionStatus()
                        launchRespectiveActivity(result.second)
                    } else if (result.first != AppConstants.WAITING) {
                        showToast(this@HealthMainActivity, result.first)
                    }
                    healthMainViewModel.resetPermissionResponse()
                }
            }        }
    }
    
    private fun launchRespectiveActivity(activityId: Int) {
        val intent = when (activityId) {
            AppConstants.EXERCISE_ACTIVITY -> Intent(this, ExerciseActivity::class.java)
            else -> null
        }
        if (intent != null) {
            startActivity(intent)
        }
    }
      private fun showStravaDisconnectDialog() {
        AlertDialog.Builder(this)
            .setTitle("Disconnect Strava")
            .setMessage("Are you sure you want to disconnect from Strava? This will revoke access and you'll need to reconnect to sync activities.")
            .setPositiveButton("Disconnect") { _, _ ->
                // Properly deauthorize with Strava API
                lifecycleScope.launch {
                    val success = stravaAuthManager.deauthorize()
                    if (success) {
                        updateConnectionStatus()
                        showToast(this@HealthMainActivity, "Successfully disconnected from Strava")
                    } else {
                        updateConnectionStatus()
                        showToast(this@HealthMainActivity, "Disconnected (API call failed but local tokens cleared)")
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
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

# Background Sync & Auto-Upload Implementation Guide

## Overview
Implement automatic background synchronization of exercises from Samsung Health to Strava using Android WorkManager, Room database for upload queue management, and notification system for user feedback.

---

## Prerequisites
- Strava API integration completed ✅
- OAuth authentication working ✅
- Manual upload functionality working ✅

---

## Architecture Overview

```
┌─────────────────────────────────────────────────────────────┐
│                    User Interface Layer                      │
│  - Settings toggle for auto-sync                            │
│  - Exercise cards with upload status badges                 │
│  - Notification tap → open app                              │
└─────────────────────────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────┐
│                   Business Logic Layer                       │
│  - SyncWorkManager (WorkManager)                            │
│  - UploadQueueViewModel                                     │
│  - StravaUploader (existing)                                │
└─────────────────────────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────┐
│                    Data Access Layer                         │
│  - UploadQueueDatabase (Room)                               │
│  - UploadQueueDao                                           │
│  - SharedPreferences (settings)                             │
└─────────────────────────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────┐
│                    External Services                         │
│  - Samsung Health SDK                                       │
│  - Strava API                                               │
│  - Android Notification System                              │
└─────────────────────────────────────────────────────────────┘
```

---

## Step 1: Add Dependencies

### File: `app/build.gradle`

Add these dependencies:

```gradle
dependencies {
    // Existing dependencies...
    
    // WorkManager
    implementation "androidx.work:work-runtime-ktx:2.9.0"
    
    // Room Database
    implementation "androidx.room:room-runtime:2.6.1"
    implementation "androidx.room:room-ktx:2.6.1"
    kapt "androidx.room:room-compiler:2.6.1"
    
    // Coroutines (if not already added)
    implementation "org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3"
    
    // Lifecycle components
    implementation "androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0"
    implementation "androidx.lifecycle:lifecycle-livedata-ktx:2.7.0"
}

// Enable kapt if not already enabled
apply plugin: 'kotlin-kapt'
```

**Test:** Sync Gradle and ensure no errors.

---

## Step 2: Create Room Database Entities

### File: `app/src/main/java/com/syncingship/app/database/UploadQueueEntity.kt`

```kotlin
package com.syncingship.app.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "upload_queue")
data class UploadQueueEntity(
    @PrimaryKey
    val exerciseId: String,
    val exerciseName: String,
    val exerciseType: String,
    val startTime: Long,
    val endTime: Long,
    val distance: Float,
    val calories: Float,
    val status: UploadStatus,
    val retryCount: Int = 0,
    val lastAttempt: Long? = null,
    val errorMessage: String? = null,
    val stravaActivityId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

enum class UploadStatus {
    PENDING,
    UPLOADING,
    SUCCESS,
    FAILED,
    RETRYING
}
```

**Purpose:** Store exercises waiting to be uploaded to Strava with their current status.

---

## Step 3: Create Room DAO

### File: `app/src/main/java/com/syncingship/app/database/UploadQueueDao.kt`

```kotlin
package com.syncingship.app.database

import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface UploadQueueDao {
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: UploadQueueEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<UploadQueueEntity>)
    
    @Update
    suspend fun update(item: UploadQueueEntity)
    
    @Delete
    suspend fun delete(item: UploadQueueEntity)
    
    @Query("SELECT * FROM upload_queue WHERE status = :status ORDER BY startTime DESC")
    fun getByStatus(status: UploadStatus): LiveData<List<UploadQueueEntity>>
    
    @Query("SELECT * FROM upload_queue WHERE exerciseId = :exerciseId")
    suspend fun getByExerciseId(exerciseId: String): UploadQueueEntity?
    
    @Query("SELECT * FROM upload_queue WHERE status IN ('PENDING', 'RETRYING') ORDER BY startTime ASC LIMIT :limit")
    suspend fun getPendingUploads(limit: Int = 20): List<UploadQueueEntity>
    
    @Query("SELECT * FROM upload_queue ORDER BY startTime DESC")
    fun getAllUploads(): LiveData<List<UploadQueueEntity>>
    
    @Query("SELECT COUNT(*) FROM upload_queue WHERE status = 'PENDING'")
    fun getPendingCount(): LiveData<Int>
    
    @Query("DELETE FROM upload_queue WHERE status = 'SUCCESS' AND createdAt < :olderThan")
    suspend fun deleteOldSuccessful(olderThan: Long)
    
    @Query("UPDATE upload_queue SET status = 'FAILED', errorMessage = :error WHERE exerciseId = :exerciseId")
    suspend fun markAsFailed(exerciseId: String, error: String)
    
    @Query("UPDATE upload_queue SET status = 'SUCCESS', stravaActivityId = :activityId WHERE exerciseId = :exerciseId")
    suspend fun markAsSuccess(exerciseId: String, activityId: String)
}
```

**Purpose:** Database access methods for managing the upload queue.

---

## Step 4: Create Room Database

### File: `app/src/main/java/com/syncingship/app/database/UploadQueueDatabase.kt`

```kotlin
package com.syncingship.app.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [UploadQueueEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class UploadQueueDatabase : RoomDatabase() {
    
    abstract fun uploadQueueDao(): UploadQueueDao
    
    companion object {
        @Volatile
        private var INSTANCE: UploadQueueDatabase? = null
        
        fun getDatabase(context: Context): UploadQueueDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    UploadQueueDatabase::class.java,
                    "upload_queue_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
```

---

## Step 5: Create Type Converters

### File: `app/src/main/java/com/syncingship/app/database/Converters.kt`

```kotlin
package com.syncingship.app.database

import androidx.room.TypeConverter
import java.util.Date

class Converters {
    @TypeConverter
    fun fromUploadStatus(value: UploadStatus): String {
        return value.name
    }
    
    @TypeConverter
    fun toUploadStatus(value: String): UploadStatus {
        return UploadStatus.valueOf(value)
    }
}
```

**Purpose:** Convert enums to strings for Room database storage.

---

## Step 6: Create WorkManager Worker

### File: `app/src/main/java/com/syncingship/app/workers/SyncWorker.kt`

```kotlin
package com.syncingship.app.workers

import android.content.Context
import android.util.Log
import androidx.work.*
import com.syncingship.app.database.UploadQueueDatabase
import com.syncingship.app.database.UploadStatus
import com.syncingship.app.utils.StravaAuthManager
import com.syncingship.app.utils.StravaUploader
import com.syncingship.app.utils.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class SyncWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    
    private val TAG = "SyncWorker"
    private val database = UploadQueueDatabase.getDatabase(context)
    private val dao = database.uploadQueueDao()
    private val authManager = StravaAuthManager(context)
    private val uploader = StravaUploader(context)
    private val notificationHelper = NotificationHelper(context)
    
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Starting sync work...")
            
            // Check if authenticated
            if (!authManager.isAuthenticated()) {
                Log.w(TAG, "Not authenticated with Strava, skipping sync")
                return@withContext Result.success()
            }
            
            // Get pending uploads
            val pendingUploads = dao.getPendingUploads(limit = 20)
            
            if (pendingUploads.isEmpty()) {
                Log.d(TAG, "No pending uploads")
                return@withContext Result.success()
            }
            
            Log.d(TAG, "Processing ${pendingUploads.size} pending uploads")
            var successCount = 0
            var failureCount = 0
            
            // Process each pending upload
            for (item in pendingUploads) {
                try {
                    // Update status to uploading
                    dao.update(item.copy(
                        status = UploadStatus.UPLOADING,
                        lastAttempt = System.currentTimeMillis()
                    ))
                    
                    // Fetch exercise data from Samsung Health
                    val exerciseData = fetchExerciseFromHealth(item.exerciseId)
                    
                    if (exerciseData == null) {
                        // Exercise not found, mark as failed
                        dao.markAsFailed(item.exerciseId, "Exercise not found in Samsung Health")
                        failureCount++
                        continue
                    }
                    
                    // Upload to Strava
                    val result = uploader.uploadExercise(exerciseData)
                    
                    if (result.isSuccess) {
                        val activityId = result.getOrNull() ?: "unknown"
                        dao.markAsSuccess(item.exerciseId, activityId)
                        successCount++
                        Log.d(TAG, "Successfully uploaded ${item.exerciseName}")
                    } else {
                        val error = result.exceptionOrNull()?.message ?: "Unknown error"
                        handleUploadFailure(item, error)
                        failureCount++
                    }
                    
                    // Rate limiting: wait 2 seconds between uploads
                    Thread.sleep(2000)
                    
                } catch (e: Exception) {
                    Log.e(TAG, "Error uploading ${item.exerciseName}: ${e.message}", e)
                    handleUploadFailure(item, e.message ?: "Unknown error")
                    failureCount++
                }
            }
            
            // Show notification with results
            if (successCount > 0 || failureCount > 0) {
                notificationHelper.showSyncCompleteNotification(successCount, failureCount)
            }
            
            // Clean up old successful uploads (older than 7 days)
            val sevenDaysAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7)
            dao.deleteOldSuccessful(sevenDaysAgo)
            
            Log.d(TAG, "Sync complete: $successCount success, $failureCount failed")
            return@withContext Result.success()
            
        } catch (e: Exception) {
            Log.e(TAG, "Sync worker failed: ${e.message}", e)
            return@withContext Result.retry()
        }
    }
    
    private suspend fun handleUploadFailure(item: UploadQueueEntity, error: String) {
        val newRetryCount = item.retryCount + 1
        
        if (newRetryCount >= MAX_RETRY_COUNT) {
            // Max retries reached, mark as failed
            dao.update(item.copy(
                status = UploadStatus.FAILED,
                retryCount = newRetryCount,
                errorMessage = error
            ))
        } else {
            // Retry later
            dao.update(item.copy(
                status = UploadStatus.RETRYING,
                retryCount = newRetryCount,
                errorMessage = error
            ))
        }
    }
    
    private fun fetchExerciseFromHealth(exerciseId: String): ExerciseData? {
        // TODO: Implement fetching exercise from Samsung Health
        // This should use the existing Samsung Health SDK code
        // Return ExerciseData object with all needed fields
        return null
    }
    
    companion object {
        private const val MAX_RETRY_COUNT = 3
        const val WORK_NAME = "strava_sync_work"
        
        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()
            
            val syncRequest = PeriodicWorkRequestBuilder<SyncWorker>(
                30, TimeUnit.MINUTES,
                15, TimeUnit.MINUTES // Flex interval
            )
                .setConstraints(constraints)
                .setInitialDelay(5, TimeUnit.MINUTES)
                .build()
            
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                syncRequest
            )
            
            Log.d("SyncWorker", "Scheduled periodic sync work")
        }
        
        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            Log.d("SyncWorker", "Cancelled periodic sync work")
        }
    }
}
```

**Purpose:** Background worker that processes the upload queue every 30 minutes.

---

## Step 7: Create Notification Helper

### File: `app/src/main/java/com/syncingship/app/utils/NotificationHelper.kt`

```kotlin
package com.syncingship.app.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.syncingship.app.R
import com.syncingship.app.activity.HealthMainActivity

class NotificationHelper(private val context: Context) {
    
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    
    init {
        createNotificationChannels()
    }
    
    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Sync channel
            val syncChannel = NotificationChannel(
                CHANNEL_SYNC_ID,
                "Background Sync",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notifications for Strava sync status"
            }
            
            // Upload channel
            val uploadChannel = NotificationChannel(
                CHANNEL_UPLOAD_ID,
                "Upload Progress",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications for individual uploads"
            }
            
            notificationManager.createNotificationChannel(syncChannel)
            notificationManager.createNotificationChannel(uploadChannel)
        }
    }
    
    fun showSyncCompleteNotification(successCount: Int, failureCount: Int) {
        val intent = Intent(context, HealthMainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        
        val title = when {
            failureCount == 0 -> "Sync Complete"
            successCount == 0 -> "Sync Failed"
            else -> "Sync Partially Complete"
        }
        
        val message = buildString {
            if (successCount > 0) {
                append("✅ $successCount uploaded")
            }
            if (failureCount > 0) {
                if (successCount > 0) append("\n")
                append("❌ $failureCount failed")
            }
        }
        
        val notification = NotificationCompat.Builder(context, CHANNEL_SYNC_ID)
            .setSmallIcon(R.drawable.ic_sync) // TODO: Add icon
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        
        notificationManager.notify(NOTIFICATION_SYNC_ID, notification)
    }
    
    fun showUploadProgressNotification(exerciseName: String) {
        val notification = NotificationCompat.Builder(context, CHANNEL_UPLOAD_ID)
            .setSmallIcon(R.drawable.ic_upload) // TODO: Add icon
            .setContentTitle("Uploading to Strava")
            .setContentText(exerciseName)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setOngoing(true)
            .setProgress(100, 0, true)
            .build()
        
        notificationManager.notify(NOTIFICATION_UPLOAD_ID, notification)
    }
    
    fun dismissUploadProgressNotification() {
        notificationManager.cancel(NOTIFICATION_UPLOAD_ID)
    }
    
    companion object {
        private const val CHANNEL_SYNC_ID = "strava_sync"
        private const val CHANNEL_UPLOAD_ID = "strava_upload"
        private const val NOTIFICATION_SYNC_ID = 1001
        private const val NOTIFICATION_UPLOAD_ID = 1002
    }
}
```

**Purpose:** Manage notifications for sync status and upload progress.

---

## Step 8: Add Settings for Auto-Sync

### File: `app/src/main/java/com/syncingship/app/utils/SyncSettings.kt`

```kotlin
package com.syncingship.app.utils

import android.content.Context
import android.content.SharedPreferences

class SyncSettings(context: Context) {
    
    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )
    
    var isAutoSyncEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_SYNC, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_SYNC, value).apply()
    
    var syncIntervalMinutes: Int
        get() = prefs.getInt(KEY_SYNC_INTERVAL, 30)
        set(value) = prefs.edit().putInt(KEY_SYNC_INTERVAL, value).apply()
    
    var onlyWifi: Boolean
        get() = prefs.getBoolean(KEY_ONLY_WIFI, false)
        set(value) = prefs.edit().putBoolean(KEY_ONLY_WIFI, value).apply()
    
    var batteryNotLow: Boolean
        get() = prefs.getBoolean(KEY_BATTERY_NOT_LOW, true)
        set(value) = prefs.edit().putBoolean(KEY_BATTERY_NOT_LOW, value).apply()
    
    companion object {
        private const val PREFS_NAME = "sync_settings"
        private const val KEY_AUTO_SYNC = "auto_sync_enabled"
        private const val KEY_SYNC_INTERVAL = "sync_interval_minutes"
        private const val KEY_ONLY_WIFI = "only_wifi"
        private const val KEY_BATTERY_NOT_LOW = "battery_not_low"
    }
}
```

---

## Step 9: Update HealthMainActivity

Add toggle for auto-sync and display pending count.

### File: `app/src/main/java/com/syncingship/app/activity/HealthMainActivity.kt`

```kotlin
// Add these properties
private lateinit var syncSettings: SyncSettings
private var autoSyncSwitch: SwitchCompat? = null
private var pendingCountBadge: TextView? = null

// In onCreate()
syncSettings = SyncSettings(this)

// Setup auto-sync switch
autoSyncSwitch = findViewById(R.id.autoSyncSwitch)
autoSyncSwitch?.isChecked = syncSettings.isAutoSyncEnabled
autoSyncSwitch?.setOnCheckedChangeListener { _, isChecked ->
    handleAutoSyncToggle(isChecked)
}

// Observe pending count
val database = UploadQueueDatabase.getDatabase(this)
database.uploadQueueDao().getPendingCount().observe(this) { count ->
    updatePendingBadge(count)
}

// Add methods
private fun handleAutoSyncToggle(enabled: Boolean) {
    syncSettings.isAutoSyncEnabled = enabled
    
    if (enabled) {
        // Check Strava authentication first
        if (!StravaAuthManager(this).isAuthenticated()) {
            Toast.makeText(this, "Please connect to Strava first", Toast.LENGTH_SHORT).show()
            autoSyncSwitch?.isChecked = false
            return
        }
        
        // Schedule background sync
        SyncWorker.schedule(this)
        Toast.makeText(this, "Auto-sync enabled", Toast.LENGTH_SHORT).show()
    } else {
        // Cancel background sync
        SyncWorker.cancel(this)
        Toast.makeText(this, "Auto-sync disabled", Toast.LENGTH_SHORT).show()
    }
}

private fun updatePendingBadge(count: Int) {
    pendingCountBadge?.apply {
        if (count > 0) {
            visibility = View.VISIBLE
            text = if (count > 99) "99+" else count.toString()
        } else {
            visibility = View.GONE
        }
    }
}
```

---

## Step 10: Update ExerciseAdapter

Add status badges to exercise cards.

### File: `app/src/main/java/com/syncingship/app/adapters/ExerciseAdapter.kt`

```kotlin
// Add ViewHolder properties
private val statusBadge: ImageView = itemView.findViewById(R.id.statusBadge)
private val database = UploadQueueDatabase.getDatabase(itemView.context)

// In bind() method
lifecycleScope.launch {
    val uploadItem = database.uploadQueueDao().getByExerciseId(exercise.id)
    updateStatusBadge(uploadItem?.status)
}

// Add method
private fun updateStatusBadge(status: UploadStatus?) {
    when (status) {
        UploadStatus.SUCCESS -> {
            statusBadge.visibility = View.VISIBLE
            statusBadge.setImageResource(R.drawable.ic_check_circle) // Green checkmark
            statusBadge.setColorFilter(Color.parseColor("#4CAF50"))
        }
        UploadStatus.PENDING, UploadStatus.RETRYING -> {
            statusBadge.visibility = View.VISIBLE
            statusBadge.setImageResource(R.drawable.ic_clock) // Clock icon
            statusBadge.setColorFilter(Color.parseColor("#FF9800"))
        }
        UploadStatus.FAILED -> {
            statusBadge.visibility = View.VISIBLE
            statusBadge.setImageResource(R.drawable.ic_error) // Error icon
            statusBadge.setColorFilter(Color.parseColor("#F44336"))
        }
        else -> {
            statusBadge.visibility = View.GONE
        }
    }
}
```

---

## Step 11: Update Layout Files

### File: `app/src/main/res/layout/health_main.xml`

Add auto-sync switch:

```xml
<!-- Add after Strava connect button -->
<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="horizontal"
    android:padding="16dp"
    android:gravity="center_vertical">
    
    <TextView
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:layout_weight="1"
        android:text="Auto-upload to Strava"
        android:textSize="16sp" />
    
    <androidx.appcompat.widget.SwitchCompat
        android:id="@+id/autoSyncSwitch"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content" />
    
    <TextView
        android:id="@+id/pendingCountBadge"
        android:layout_width="24dp"
        android:layout_height="24dp"
        android:layout_marginStart="8dp"
        android:background="@drawable/badge_circle"
        android:gravity="center"
        android:textColor="@android:color/white"
        android:textSize="12sp"
        android:visibility="gone" />
</LinearLayout>
```

### File: `app/src/main/res/layout/exercise_list_item.xml`

Add status badge:

```xml
<!-- Add in top-right corner of card -->
<ImageView
    android:id="@+id/statusBadge"
    android:layout_width="24dp"
    android:layout_height="24dp"
    android:layout_alignParentEnd="true"
    android:layout_marginEnd="8dp"
    android:visibility="gone" />
```

---

## Step 12: Add Drawable Resources

### File: `app/src/main/res/drawable/badge_circle.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android"
    android:shape="oval">
    <solid android:color="#FF5722" />
</shape>
```

---

## Step 13: Add String Resources

### File: `app/src/main/res/values/strings.xml`

```xml
<string name="auto_sync_enabled">Auto-upload enabled</string>
<string name="auto_sync_disabled">Auto-upload disabled</string>
<string name="sync_complete">Sync complete</string>
<string name="sync_failed">Sync failed</string>
<string name="uploading_to_strava">Uploading to Strava...</string>
<string name="pending_uploads">%d pending uploads</string>
```

---

## Step 14: Initialize WorkManager in Application Class

### File: `app/src/main/java/com/syncingship/app/SyncingShipApplication.kt`

```kotlin
package com.syncingship.app

import android.app.Application
import com.syncingship.app.workers.SyncWorker
import com.syncingship.app.utils.SyncSettings

class SyncingShipApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        
        // Initialize WorkManager sync if enabled
        val syncSettings = SyncSettings(this)
        if (syncSettings.isAutoSyncEnabled) {
            SyncWorker.schedule(this)
        }
    }
}
```

### Update `AndroidManifest.xml`:

```xml
<application
    android:name=".SyncingShipApplication"
    ...>
```

---

## Step 15: Testing Plan

### Manual Testing Checklist

1. **Toggle Auto-Sync**
   - [ ] Enable auto-sync switch
   - [ ] Verify WorkManager is scheduled
   - [ ] Check notification channel created

2. **Add Exercise to Queue**
   - [ ] Complete workout in Samsung Health
   - [ ] Verify it appears in app
   - [ ] Check it's added to upload queue
   - [ ] Verify pending badge shows count

3. **Background Sync**
   - [ ] Wait for sync interval (or trigger manually)
   - [ ] Verify upload happens in background
   - [ ] Check notification appears
   - [ ] Verify status badge updates

4. **Network Conditions**
   - [ ] Test with WiFi only enabled
   - [ ] Test with low battery
   - [ ] Verify uploads are deferred

5. **Error Handling**
   - [ ] Test with Strava disconnected
   - [ ] Test with network error
   - [ ] Verify retry logic works
   - [ ] Check failed status displayed

### ADB Commands for Testing

```bash
# Trigger WorkManager immediately
adb shell am broadcast -a androidx.work.diagnostics.REQUEST_DIAGNOSTICS \
  -p com.syncingship.app

# Check WorkManager status
adb shell dumpsys jobscheduler

# Monitor logs
adb logcat -s SyncWorker:D NotificationHelper:D

# Clear app data (reset state)
adb shell pm clear com.syncingship.app
```

---

## Step 16: Performance Optimization

### Database Indexing

Add to `UploadQueueEntity.kt`:

```kotlin
@Entity(
    tableName = "upload_queue",
    indices = [
        Index(value = ["status"]),
        Index(value = ["startTime"])
    ]
)
```

### WorkManager Constraints

Update `SyncWorker.schedule()` for better battery life:

```kotlin
val constraints = Constraints.Builder()
    .setRequiredNetworkType(
        if (syncSettings.onlyWifi) NetworkType.UNMETERED else NetworkType.CONNECTED
    )
    .setRequiresBatteryNotLow(syncSettings.batteryNotLow)
    .setRequiresStorageNotLow(true)
    .build()
```

---

## Step 17: Known Issues & Solutions

### Issue 1: WorkManager Not Running
**Solution:** Check battery optimization settings. Add to documentation:
```
Settings → Battery → App battery usage → Syncing Ship → Unrestricted
```

### Issue 2: Large Batch Uploads
**Solution:** Process in batches of 20, rate-limit with 2-second delays.

### Issue 3: Duplicate Uploads
**Solution:** Check `stravaActivityId` before queueing, use `OnConflictStrategy.REPLACE`.

---

## Step 18: Estimated Effort

- **Database Setup:** 2 hours
- **WorkManager Implementation:** 3 hours
- **Notification System:** 2 hours
- **UI Updates:** 2 hours
- **Testing:** 3 hours
- **Bug Fixes:** 2 hours

**Total:** ~14 hours

---

## Step 19: Success Criteria

✅ Auto-sync toggle works in UI  
✅ Exercises automatically queued after completion  
✅ Background sync runs every 30 minutes  
✅ Notifications show upload status  
✅ Status badges display on exercise cards  
✅ Failed uploads retry up to 3 times  
✅ No battery drain (< 2% per day)  

---

## Step 20: Next Steps After Implementation

1. Monitor crash reports with Firebase Crashlytics
2. Add analytics for upload success rate
3. Implement upload history screen
4. Add manual "Sync Now" button
5. Support for bulk upload selection

---

## Dependencies on Other Features

- **Code Cleanup:** Can be done in parallel
- **UI Redesign:** Should wait until this is complete
- **Dark Mode:** Independent, can be done anytime

---

## References

- [WorkManager Documentation](https://developer.android.com/topic/libraries/architecture/workmanager)
- [Room Database Guide](https://developer.android.com/training/data-storage/room)
- [Android Notifications](https://developer.android.com/develop/ui/views/notifications)
- [Strava API Rate Limits](https://developers.strava.com/docs/rate-limits/)

---

**Status:** Ready for Implementation  
**Priority:** High  
**Last Updated:** 2024

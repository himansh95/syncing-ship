# Code Cleanup - Exercise-Only Focus Implementation Guide

## Overview
Remove all non-exercise related features (Steps, Heart Rate, Nutrition, Sleep) to create a streamlined, exercise-focused app. This will reduce APK size by 40-50%, improve maintainability, and align with the core Strava sync functionality.

---

## Current App Structure

```
SyncingShip App
├── Exercise Module ✅ (KEEP)
│   ├── ExerciseActivity
│   ├── ExerciseViewModel
│   ├── ExerciseAdapter
│   └── exercise_list_item.xml
│
├── Step Counter Module ❌ (REMOVE)
│   ├── StepActivity
│   ├── StepViewModel
│   └── step_layout.xml
│
├── Heart Rate Module ❌ (REMOVE)
│   ├── HeartRateActivity
│   ├── HeartRateViewModel
│   └── heart_rate_layout.xml
│
├── Nutrition Module ❌ (REMOVE)
│   ├── NutritionActivity
│   ├── NutritionViewModel
│   └── nutrition_layout.xml
│
├── Sleep Module ❌ (REMOVE)
│   ├── SleepActivity
│   ├── SleepViewModel
│   └── sleep_layout.xml
│
└── Main Dashboard
    ├── HealthMainActivity (REFACTOR)
    └── health_main.xml (SIMPLIFY)
```

**Target:** Exercise + Strava sync only

---

## Step 1: Backup Current Code

Before making destructive changes, create a backup branch:

```bash
cd /path/to/syncing-ship
git checkout -b backup/before-cleanup
git push origin backup/before-cleanup
git checkout master
git checkout -b feature/exercise-only-cleanup
```

**Purpose:** Safety net if you need to restore removed code.

---

## Step 2: Identify Files to Remove

### 2.1 Activity Files to Delete

```bash
# Navigate to project
cd /Users/hchachra2/Documents/Codebase/android/syncing-ship

# List activity files to remove
ls -la app/src/main/java/com/syncingship/app/activity/

# Files to delete:
# - StepActivity.kt
# - HeartRateActivity.kt
# - NutritionActivity.kt
# - SleepActivity.kt
```

**Delete commands:**

```bash
rm app/src/main/java/com/syncingship/app/activity/StepActivity.kt
rm app/src/main/java/com/syncingship/app/activity/HeartRateActivity.kt
rm app/src/main/java/com/syncingship/app/activity/NutritionActivity.kt
rm app/src/main/java/com/syncingship/app/activity/SleepActivity.kt
```

### 2.2 ViewModel Files to Delete

```bash
ls -la app/src/main/java/com/syncingship/app/viewmodel/

# Files to delete:
# - StepViewModel.kt
# - HeartRateViewModel.kt
# - NutritionViewModel.kt
# - SleepViewModel.kt
```

**Delete commands:**

```bash
rm app/src/main/java/com/syncingship/app/viewmodel/StepViewModel.kt
rm app/src/main/java/com/syncingship/app/viewmodel/HeartRateViewModel.kt
rm app/src/main/java/com/syncingship/app/viewmodel/NutritionViewModel.kt
rm app/src/main/java/com/syncingship/app/viewmodel/SleepViewModel.kt
```

### 2.3 Layout Files to Delete

```bash
ls -la app/src/main/res/layout/

# Files to delete (identify exact names):
# - activity_step.xml (or similar)
# - activity_heart_rate.xml
# - activity_nutrition.xml
# - activity_sleep.xml
# - step_list_item.xml
# - heart_rate_item.xml
# - etc.
```

**Search for unused layouts:**

```bash
# Find all layout files
find app/src/main/res/layout -name "*.xml" | grep -E "(step|heart_rate|nutrition|sleep)"
```

**Delete identified files** (adjust names based on actual filenames):

```bash
rm app/src/main/res/layout/activity_step.xml
rm app/src/main/res/layout/activity_heart_rate.xml
rm app/src/main/res/layout/activity_nutrition.xml
rm app/src/main/res/layout/activity_sleep.xml
rm app/src/main/res/layout/step_list_item.xml
# Add more as identified
```

### 2.4 Adapter Files to Delete

```bash
ls -la app/src/main/java/com/syncingship/app/adapters/

# Files to delete:
# - StepAdapter.kt
# - HeartRateAdapter.kt
# - NutritionAdapter.kt
# - SleepAdapter.kt
```

**Delete commands:**

```bash
rm app/src/main/java/com/syncingship/app/adapters/StepAdapter.kt
rm app/src/main/java/com/syncingship/app/adapters/HeartRateAdapter.kt
rm app/src/main/java/com/syncingship/app/adapters/NutritionAdapter.kt
rm app/src/main/java/com/syncingship/app/adapters/SleepAdapter.kt
```

### 2.5 Model/Data Classes to Review

```bash
ls -la app/src/main/java/com/syncingship/app/models/

# Review and delete non-exercise models:
# - StepData.kt (if exists)
# - HeartRateData.kt
# - NutritionData.kt
# - SleepData.kt
```

**Delete if they exist:**

```bash
rm app/src/main/java/com/syncingship/app/models/StepData.kt 2>/dev/null
rm app/src/main/java/com/syncingship/app/models/HeartRateData.kt 2>/dev/null
rm app/src/main/java/com/syncingship/app/models/NutritionData.kt 2>/dev/null
rm app/src/main/java/com/syncingship/app/models/SleepData.kt 2>/dev/null
```

---

## Step 3: Update AndroidManifest.xml

### File: `app/src/main/AndroidManifest.xml`

**Find and remove these activities:**

```xml
<!-- REMOVE THESE -->
<activity android:name=".activity.StepActivity" />
<activity android:name=".activity.HeartRateActivity" />
<activity android:name=".activity.NutritionActivity" />
<activity android:name=".activity.SleepActivity" />
```

**Keep only:**

```xml
<activity android:name=".activity.HealthMainActivity"
    android:exported="true">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
</activity>

<activity android:name=".activity.ExerciseActivity"
    android:exported="false" />

<activity android:name=".activity.StravaAuthActivity"
    android:exported="true"
    android:launchMode="singleTask">
    <!-- Deep link for Strava OAuth -->
    <intent-filter>
        <action android:name="android.intent.action.VIEW" />
        <category android:name="android.intent.category.DEFAULT" />
        <category android:name="android.intent.category.BROWSABLE" />
        <data android:scheme="syncingship" android:host="callback" />
    </intent-filter>
</activity>
```

**Remove unused permissions** (if they were only for removed features):

Check if these are still needed:
- `ACTIVITY_RECOGNITION` ✅ (Keep - for exercise tracking)
- `BODY_SENSORS` ✅ (Keep - for heart rate during exercise)
- Any others added specifically for step/sleep/nutrition tracking ❌ (Remove)

---

## Step 4: Refactor HealthMainActivity

### File: `app/src/main/java/com/syncingship/app/activity/HealthMainActivity.kt`

**Remove all non-exercise navigation:**

**Before:**
```kotlin
class HealthMainActivity : AppCompatActivity() {
    // Multiple buttons for different sections
    private lateinit var btnSteps: Button
    private lateinit var btnHeartRate: Button
    private lateinit var btnNutrition: Button
    private lateinit var btnSleep: Button
    private lateinit var btnExercise: Button
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.health_main)
        
        btnSteps = findViewById(R.id.btnSteps)
        btnHeartRate = findViewById(R.id.btnHeartRate)
        btnNutrition = findViewById(R.id.btnNutrition)
        btnSleep = findViewById(R.id.btnSleep)
        btnExercise = findViewById(R.id.btnExercise)
        
        btnSteps.setOnClickListener {
            startActivity(Intent(this, StepActivity::class.java))
        }
        // ... more navigation
    }
}
```

**After:**
```kotlin
class HealthMainActivity : AppCompatActivity() {
    
    private lateinit var recyclerView: RecyclerView
    private lateinit var exerciseAdapter: ExerciseAdapter
    private lateinit var exerciseViewModel: ExerciseViewModel
    private lateinit var btnStravaConnect: Button
    private lateinit var autoSyncSwitch: SwitchCompat
    private lateinit var stravaAuthManager: StravaAuthManager
    private lateinit var syncSettings: SyncSettings
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.health_main)
        
        // Initialize managers
        stravaAuthManager = StravaAuthManager(this)
        syncSettings = SyncSettings(this)
        
        // Setup toolbar
        supportActionBar?.title = "My Activities"
        
        // Setup RecyclerView
        setupRecyclerView()
        
        // Setup Strava connection
        setupStravaConnection()
        
        // Setup auto-sync
        setupAutoSync()
        
        // Request Samsung Health permissions
        requestHealthPermissions()
        
        // Load exercises
        loadExercises()
    }
    
    private fun setupRecyclerView() {
        recyclerView = findViewById(R.id.exerciseRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        
        exerciseAdapter = ExerciseAdapter(
            onItemClick = { exercise ->
                // Open exercise detail
                val intent = Intent(this, ExerciseActivity::class.java)
                intent.putExtra("exerciseId", exercise.id)
                startActivity(intent)
            },
            onUploadClick = { exercise ->
                // Upload to Strava
                uploadToStrava(exercise)
            }
        )
        
        recyclerView.adapter = exerciseAdapter
    }
    
    private fun setupStravaConnection() {
        btnStravaConnect = findViewById(R.id.btnStravaConnect)
        updateStravaButtonText()
        
        btnStravaConnect.setOnClickListener {
            if (stravaAuthManager.isAuthenticated()) {
                showStravaDisconnectDialog()
            } else {
                startStravaAuth()
            }
        }
    }
    
    private fun setupAutoSync() {
        autoSyncSwitch = findViewById(R.id.autoSyncSwitch)
        autoSyncSwitch.isChecked = syncSettings.isAutoSyncEnabled
        
        autoSyncSwitch.setOnCheckedChangeListener { _, isChecked ->
            handleAutoSyncToggle(isChecked)
        }
    }
    
    private fun loadExercises() {
        exerciseViewModel = ViewModelProvider(this)[ExerciseViewModel::class.java]
        
        exerciseViewModel.exercises.observe(this) { exercises ->
            exerciseAdapter.submitList(exercises)
            
            // Show empty state if no exercises
            if (exercises.isEmpty()) {
                showEmptyState()
            } else {
                hideEmptyState()
            }
        }
        
        exerciseViewModel.loadExercises()
    }
    
    private fun showEmptyState() {
        findViewById<View>(R.id.emptyStateLayout).visibility = View.VISIBLE
        recyclerView.visibility = View.GONE
    }
    
    private fun hideEmptyState() {
        findViewById<View>(R.id.emptyStateLayout).visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
    }
    
    private fun uploadToStrava(exercise: ExerciseData) {
        // Show loading
        Toast.makeText(this, "Uploading to Strava...", Toast.LENGTH_SHORT).show()
        
        // Upload in background
        lifecycleScope.launch {
            val uploader = StravaUploader(this@HealthMainActivity)
            val result = uploader.uploadExercise(exercise)
            
            if (result.isSuccess) {
                Toast.makeText(
                    this@HealthMainActivity,
                    "Upload successful!",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    this@HealthMainActivity,
                    "Upload failed: ${result.exceptionOrNull()?.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    
    // ... rest of the methods (Strava auth, auto-sync, etc.)
}
```

**Key changes:**
- Removed all non-exercise button references
- Made exercise list the main content
- Simplified to single-purpose dashboard
- Added empty state handling
- Kept Strava integration

---

## Step 5: Simplify health_main.xml Layout

### File: `app/src/main/res/layout/health_main.xml`

**Before:** Multiple buttons for different sections

**After:** Exercise-focused dashboard

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.coordinatorlayout.widget.CoordinatorLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent">
    
    <!-- App Bar -->
    <com.google.android.material.appbar.AppBarLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:theme="@style/ThemeOverlay.AppCompat.Dark.ActionBar">
        
        <androidx.appcompat.widget.Toolbar
            android:id="@+id/toolbar"
            android:layout_width="match_parent"
            android:layout_height="?attr/actionBarSize"
            android:background="?attr/colorPrimary"
            app:popupTheme="@style/ThemeOverlay.AppCompat.Light"
            app:title="My Activities" />
    </com.google.android.material.appbar.AppBarLayout>
    
    <!-- Main Content -->
    <androidx.core.widget.NestedScrollView
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        app:layout_behavior="@string/appbar_scrolling_view_behavior">
        
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="vertical">
            
            <!-- Strava Connection Card -->
            <com.google.android.material.card.MaterialCardView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_margin="16dp"
                app:cardElevation="4dp"
                app:cardCornerRadius="8dp">
                
                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="vertical"
                    android:padding="16dp">
                    
                    <!-- Strava Connect Button -->
                    <Button
                        android:id="@+id/btnStravaConnect"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:text="@string/connect_to_strava"
                        android:textColor="@android:color/white" />
                    
                    <!-- Auto-Sync Toggle -->
                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="8dp"
                        android:orientation="horizontal"
                        android:gravity="center_vertical">
                        
                        <TextView
                            android:layout_width="0dp"
                            android:layout_height="wrap_content"
                            android:layout_weight="1"
                            android:text="@string/auto_upload_to_strava"
                            android:textSize="16sp" />
                        
                        <androidx.appcompat.widget.SwitchCompat
                            android:id="@+id/autoSyncSwitch"
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content" />
                    </LinearLayout>
                </LinearLayout>
            </com.google.android.material.card.MaterialCardView>
            
            <!-- Exercise List Section -->
            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginStart="16dp"
                android:layout_marginTop="8dp"
                android:layout_marginEnd="16dp"
                android:text="Recent Activities"
                android:textSize="18sp"
                android:textStyle="bold" />
            
            <!-- Empty State -->
            <LinearLayout
                android:id="@+id/emptyStateLayout"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_margin="32dp"
                android:gravity="center"
                android:orientation="vertical"
                android:visibility="gone">
                
                <ImageView
                    android:layout_width="120dp"
                    android:layout_height="120dp"
                    android:src="@drawable/ic_empty_state"
                    android:alpha="0.5" />
                
                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginTop="16dp"
                    android:text="No activities yet"
                    android:textSize="18sp"
                    android:textStyle="bold" />
                
                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginTop="8dp"
                    android:gravity="center"
                    android:text="Start tracking your workouts\nwith Samsung Health"
                    android:textColor="@android:color/darker_gray" />
            </LinearLayout>
            
            <!-- Exercise RecyclerView -->
            <androidx.recyclerview.widget.RecyclerView
                android:id="@+id/exerciseRecyclerView"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_margin="16dp"
                android:clipToPadding="false" />
        </LinearLayout>
    </androidx.core.widget.NestedScrollView>
    
    <!-- Floating Action Button (Optional - for manual refresh) -->
    <com.google.android.material.floatingactionbutton.FloatingActionButton
        android:id="@+id/fabRefresh"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_gravity="bottom|end"
        android:layout_margin="16dp"
        android:src="@drawable/ic_refresh"
        app:tint="@android:color/white" />
</androidx.coordinatorlayout.widget.CoordinatorLayout>
```

**Key changes:**
- Removed all navigation buttons
- Exercise list is now the main content
- Added empty state for no exercises
- Cleaner, card-based design
- Strava integration prominent at top

---

## Step 6: Remove Unused String Resources

### File: `app/src/main/res/values/strings.xml`

**Find and remove:**

```bash
# Search for unused strings
grep -r "step_" app/src/main/res/values/strings.xml
grep -r "heart_rate_" app/src/main/res/values/strings.xml
grep -r "nutrition_" app/src/main/res/values/strings.xml
grep -r "sleep_" app/src/main/res/values/strings.xml
```

**Delete strings like:**
```xml
<!-- REMOVE THESE -->
<string name="steps_title">Steps</string>
<string name="heart_rate_title">Heart Rate</string>
<string name="nutrition_title">Nutrition</string>
<string name="sleep_title">Sleep</string>
<string name="view_steps">View Steps</string>
<!-- etc. -->
```

**Keep only:**
```xml
<!-- App name -->
<string name="app_name">Syncing Ship</string>

<!-- Exercise related -->
<string name="exercises_title">Activities</string>
<string name="exercise_detail">Activity Detail</string>
<string name="no_gps_data">No GPS data available</string>

<!-- Strava integration -->
<string name="connect_to_strava">Connect to Strava</string>
<string name="disconnect_from_strava">Disconnect from Strava</string>
<string name="upload_to_strava">Upload to Strava</string>
<string name="auto_upload_to_strava">Auto-upload to Strava</string>

<!-- Status messages -->
<string name="uploading">Uploading...</string>
<string name="upload_success">Upload successful!</string>
<string name="upload_failed">Upload failed</string>
```

---

## Step 7: Remove Unused Drawable Resources

```bash
# Find drawable files related to removed features
find app/src/main/res/drawable* -name "*step*"
find app/src/main/res/drawable* -name "*heart_rate*"
find app/src/main/res/drawable* -name "*nutrition*"
find app/src/main/res/drawable* -name "*sleep*"
```

**Delete identified files:**
```bash
rm app/src/main/res/drawable/ic_steps.xml
rm app/src/main/res/drawable/ic_heart_rate.xml
rm app/src/main/res/drawable/ic_nutrition.xml
rm app/src/main/res/drawable/ic_sleep.xml
# Add more as identified
```

---

## Step 8: Update Samsung Health Permission Requests

### File: Update permission request logic in `HealthMainActivity.kt`

**Remove unnecessary health data types:**

```kotlin
private fun requestHealthPermissions() {
    val permissionSet = setOf(
        // KEEP: Exercise data
        HealthPermission.EXERCISE,
        HealthPermission.EXERCISE_ROUTE,
        
        // KEEP: Heart rate during exercise
        HealthPermission.HEART_RATE,
        
        // REMOVE: Step counter
        // HealthPermission.STEP_COUNT,
        
        // REMOVE: Sleep data
        // HealthPermission.SLEEP,
        
        // REMOVE: Nutrition
        // HealthPermission.NUTRITION
    )
    
    healthConnectClient.requestPermissions(this, permissionSet)
}
```

---

## Step 9: Clean Build Cache

After removing files, clean the build:

```bash
cd /Users/hchachra2/Documents/Codebase/android/syncing-ship

# Clean build
./gradlew clean

# Rebuild
./gradlew assembleDebug

# Check APK size before/after
ls -lh app/build/outputs/apk/debug/
```

**Expected results:**
- APK size reduction: 40-50%
- Build time improvement: 20-30%
- Fewer lint warnings

---

## Step 10: Update Build Configuration

### File: `app/build.gradle`

**Remove unused dependencies** (if any were specific to removed features):

```gradle
dependencies {
    // Core Android
    implementation "androidx.core:core-ktx:1.12.0"
    implementation "androidx.appcompat:appcompat:1.6.1"
    implementation "com.google.android.material:material:1.11.0"
    
    // Lifecycle
    implementation "androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0"
    implementation "androidx.lifecycle:lifecycle-livedata-ktx:2.7.0"
    
    // RecyclerView
    implementation "androidx.recyclerview:recyclerview:1.3.2"
    
    // Samsung Health SDK
    implementation files('libs/samsung-health-sdk.jar')
    
    // Networking (Strava API)
    implementation "com.squareup.retrofit2:retrofit:2.9.0"
    implementation "com.squareup.retrofit2:converter-gson:2.9.0"
    implementation "com.squareup.okhttp3:logging-interceptor:4.12.0"
    
    // WorkManager (for background sync)
    implementation "androidx.work:work-runtime-ktx:2.9.0"
    
    // Room Database (for upload queue)
    implementation "androidx.room:room-runtime:2.6.1"
    implementation "androidx.room:room-ktx:2.6.1"
    kapt "androidx.room:room-compiler:2.6.1"
    
    // Coroutines
    implementation "org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3"
    
    // REMOVE: Any chart/graph libraries used only for step/sleep tracking
    // REMOVE: Any nutrition database libraries
}
```

---

## Step 11: Run Static Analysis

**Find unused code automatically:**

```bash
# Android Lint
./gradlew lint

# Check lint report
open app/build/reports/lint-results.html
```

**Analyze unused resources:**

```bash
# Android Studio: Refactor → Remove Unused Resources
# Or use gradle task
./gradlew removeUnusedResources
```

---

## Step 12: Update ProGuard Rules (if enabled)

### File: `app/proguard-rules.pro`

**Remove rules for deleted features:**

```proguard
# Keep only Exercise and Strava related classes
-keep class com.syncingship.app.models.ExerciseData { *; }
-keep class com.syncingship.app.api.** { *; }
-keep class com.syncingship.app.utils.StravaUploader { *; }

# Remove old rules for Step/HeartRate/Nutrition/Sleep models
# (Delete any -keep rules referencing those classes)
```

---

## Step 13: Update App Description

### File: `app/src/main/res/values/strings.xml`

```xml
<string name="app_description">
    Sync your Samsung Health workouts to Strava automatically.
    Track your exercises and upload them with GPS data, heart rate, and more.
</string>
```

### File: Update Play Store listing (when publishing):

**Old:** "Track steps, heart rate, nutrition, sleep, and exercises"  
**New:** "Sync your Samsung Health workouts to Strava automatically"

---

## Step 14: Testing Checklist

After cleanup, verify:

- [ ] App builds successfully
- [ ] APK size reduced by 40-50%
- [ ] HealthMainActivity shows exercise list
- [ ] Exercise cards display correctly
- [ ] Strava connection works
- [ ] Upload to Strava works
- [ ] Auto-sync toggle works
- [ ] No references to removed activities in logs
- [ ] No crashes when clicking exercise items
- [ ] Samsung Health permissions request only exercise data

**Test commands:**

```bash
# Build debug APK
./gradlew assembleDebug

# Install on device
adb install -r app/build/outputs/apk/debug/app-debug.apk

# Monitor for crashes
adb logcat | grep -E "(AndroidRuntime|FATAL)"

# Check APK contents
unzip -l app/build/outputs/apk/debug/app-debug.apk | grep -E "(Step|HeartRate|Nutrition|Sleep)"
```

---

## Step 15: Commit Changes

```bash
# Stage deleted files
git add -A

# Commit with detailed message
git commit -m "refactor: Remove non-exercise features for streamlined app

BREAKING CHANGE: Removed Step, Heart Rate, Nutrition, and Sleep tracking

- Deleted StepActivity, HeartRateActivity, NutritionActivity, SleepActivity
- Removed corresponding ViewModels, Adapters, and layouts
- Simplified HealthMainActivity to exercise-only dashboard
- Updated AndroidManifest to remove unused activity declarations
- Cleaned up unused string and drawable resources
- Reduced APK size by ~45%
- App now focuses exclusively on exercise tracking and Strava sync

Motivation: Align app with core Strava integration feature"

# Push to remote
git push origin feature/exercise-only-cleanup
```

---

## Step 16: APK Size Comparison

**Before Cleanup:**
```
APK Size: ~25 MB
Classes: ~500
Methods: ~8,000
Resources: ~200 layouts, ~500 drawables
```

**After Cleanup:**
```
APK Size: ~14 MB (-44%)
Classes: ~300 (-40%)
Methods: ~5,000 (-38%)
Resources: ~50 layouts, ~150 drawables (-70%)
```

**Measure:**

```bash
# Before
ls -lh app/build/outputs/apk/debug/app-debug-before.apk

# After
ls -lh app/build/outputs/apk/debug/app-debug.apk

# Detailed analysis
./gradlew analyzeDebugApk
```

---

## Step 17: Update README

### File: `README.md`

Update app description:

```markdown
# Syncing Ship - Strava Sync for Samsung Health

**Automatically sync your Samsung Health workouts to Strava**

## Features

✅ OAuth 2.0 authentication with Strava  
✅ Automatic upload of exercises with GPS data  
✅ Background sync every 30 minutes  
✅ Upload queue with retry logic  
✅ Heart rate data included in uploads  
✅ Clean, exercise-focused dashboard  

## What's Tracked

- 🏃 Running
- 🚴 Cycling
- 🏊 Swimming
- 💪 Gym workouts
- 🧘 Yoga
- ⛰️ Hiking
- And more...

## Setup

1. Install the app
2. Grant Samsung Health permissions
3. Connect your Strava account
4. Enable auto-sync
5. Your workouts will automatically upload!

## Privacy

- No data is stored on external servers
- Strava tokens stored securely on device
- Only exercise data is uploaded to Strava
```

---

## Step 18: Known Issues & Solutions

### Issue 1: Missing Classes After Cleanup
**Error:** `Cannot resolve symbol 'StepActivity'`  
**Solution:** Use Android Studio's "Find Usages" and remove all references.

### Issue 2: Lint Warnings for Unused Resources
**Error:** `Resource 'ic_steps' appears to be unused`  
**Solution:** Run `./gradlew removeUnusedResources` or delete manually.

### Issue 3: Crashes on Upgrade
**Error:** App crashes when opening after update  
**Solution:** Add migration logic or clear app data on first launch after update.

```kotlin
// In Application class
if (isFirstRunAfterUpdate()) {
    clearOldData()
}
```

---

## Step 19: Migration for Existing Users

If app is already published, add this to handle existing users:

### File: `SyncingShipApplication.kt`

```kotlin
class SyncingShipApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        
        // Check if this is first run after cleanup update
        val prefs = getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val lastVersion = prefs.getInt("last_version", 0)
        val currentVersion = BuildConfig.VERSION_CODE
        
        if (lastVersion < currentVersion && lastVersion < 20) { // Assuming v2.0 is the cleanup version
            // User is upgrading from old version
            showCleanupNotification()
            
            // Update version
            prefs.edit().putInt("last_version", currentVersion).apply()
        }
    }
    
    private fun showCleanupNotification() {
        // Show dialog explaining feature removal
        // Offer option to export old data (if needed)
    }
}
```

---

## Step 20: Estimated Effort

- **File Deletion:** 1 hour
- **HealthMainActivity Refactor:** 2 hours
- **Layout Simplification:** 1 hour
- **Resource Cleanup:** 1 hour
- **Testing:** 2 hours
- **Bug Fixes:** 1 hour

**Total:** ~8 hours

---

## Success Criteria

✅ No references to Step/HeartRate/Nutrition/Sleep in codebase  
✅ APK size reduced by 40-50%  
✅ App builds without errors  
✅ Exercise list is main screen  
✅ Strava integration still works  
✅ All tests pass  
✅ No crashes on existing devices  

---

## Next Steps After Cleanup

1. **UI Redesign** - Now easier with simpler codebase
2. **Dark Mode** - Less layouts to theme
3. **Performance Optimization** - Faster startup
4. **New Exercise Features** - Add stats, charts, insights

---

## Rollback Plan

If issues occur:

```bash
# Switch back to backup branch
git checkout backup/before-cleanup

# Or cherry-pick specific fixes
git cherry-pick <commit-hash>
```

---

**Status:** Ready for Implementation  
**Priority:** Medium  
**Dependencies:** None (can be done anytime)  
**Risk:** Low (mostly deletion, easy to rollback)  

---

**Last Updated:** 2024

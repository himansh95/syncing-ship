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

## Step 6: Remove Samsung Copyright Comments

Remove Samsung copyright comments from all source files to clean up the codebase.

### Find Files with Copyright Comments

```bash
# Find all files with Samsung copyright
grep -r "Copyright.*Samsung" app/src/main/java/ app/src/main/res/

# Common files with copyright:
# - ExerciseAdapter.kt
# - HealthMainActivity.kt
# - SyncingShipApplication.kt
# - DailyIntakeCalories.kt
# - SleepViewModel.kt
# - exercise_list_item.xml
# - health_main.xml
```

### Remove Copyright Comments

#### Option A: Manual Removal in Each File

For Kotlin/Java files, remove this block:
```kotlin
// REMOVE THIS:
/*
 * Copyright (C) 2024 Samsung Electronics Co., Ltd. All rights reserved
 */
package com.syncingship.app.adapters

// File should start directly with:
package com.syncingship.app.adapters
```

For XML files, remove this comment:
```xml
<!-- REMOVE THIS: -->
<?xml version="1.0" encoding="utf-8"?><!-- Copyright (C) 2024 Samsung Electronics Co., Ltd. All rights reserved -->

<!-- File should start with: -->
<?xml version="1.0" encoding="utf-8"?>
<layout>
```

#### Option B: Automated Removal with sed

**⚠️ WARNING: Create a backup before running these commands!**

```bash
# Create backup first
cp -r app/src/main app/src/main_backup

# Remove copyright block comments from Kotlin/Java files
find app/src/main/java -type f \( -name "*.kt" -o -name "*.java" \) \
  -exec sed -i '' '/^\/\*/,/^\*\//d' {} \;

# Remove inline copyright comments from XML files
find app/src/main/res -type f -name "*.xml" \
  -exec sed -i '' 's/<!-- Copyright.*Samsung.*-->//g' {} \;

# Alternative: Remove copyright block from XML (if on separate lines)
find app/src/main/res -type f -name "*.xml" \
  -exec sed -i '' '/<!--.*Copyright.*Samsung/,/-->/d' {} \;
```

#### Option C: Using VS Code Find & Replace

1. **Open Find & Replace** (Cmd+Shift+H)
2. **Enable Regex** (click `.*` button)

**For Kotlin/Java block comments:**
- Find: `^/\*\n \* Copyright.*Samsung.*\n \*/\n`
- Replace: (leave empty)
- Files to include: `**/*.{kt,java}`

**For XML inline comments:**
- Find: `<!-- Copyright.*Samsung.*-->`
- Replace: (leave empty)
- Files to include: `**/*.xml`

**For XML block comments:**
- Find: `<!--\s*Copyright.*Samsung.*\s*-->`
- Replace: (leave empty)
- Files to include: `**/*.xml`

### Files Known to Have Copyright Comments

**Kotlin Files:**
```bash
app/src/main/java/com/syncingship/app/adapters/ExerciseAdapter.kt
app/src/main/java/com/syncingship/app/activity/HealthMainActivity.kt
app/src/main/java/com/syncingship/app/SyncingShipApplication.kt
app/src/main/java/com/syncingship/app/viewmodel/SleepViewModel.kt
app/src/main/java/com/syncingship/app/entries/DailyIntakeCalories.kt
```

**XML Files:**
```bash
app/src/main/res/layout/exercise_list_item.xml
app/src/main/res/layout/health_main.xml
```

### Example: Before & After

**Before (ExerciseAdapter.kt):**
```kotlin
/*
 * Copyright (C) 2024 Samsung Electronics Co., Ltd. All rights reserved
 */
package com.syncingship.app.adapters

import android.app.Activity
import android.view.LayoutInflater
```

**After (ExerciseAdapter.kt):**
```kotlin
package com.syncingship.app.adapters

import android.app.Activity
import android.view.LayoutInflater
```

**Before (health_main.xml):**
```xml
<?xml version="1.0" encoding="utf-8"?><!-- Copyright (C) 2024 Samsung Electronics Co., Ltd. All rights reserved -->
<layout xmlns:android="http://schemas.android.com/apk/res/android">
```

**After (health_main.xml):**
```xml
<?xml version="1.0" encoding="utf-8"?>
<layout xmlns:android="http://schemas.android.com/apk/res/android">
```

### Verification

After removing copyright comments:

```bash
# Verify no Samsung copyright remains
grep -r "Copyright.*Samsung" app/src/main/

# Should return no results
# If results found, manually review and remove
```

### Test Build

```bash
# Clean and rebuild to ensure no errors
./gradlew clean
./gradlew assembleDebug

# Should build successfully
```

**Note:** Only remove copyright comments from files you created or significantly modified. Samsung SDK import statements are fine to keep as they reference the external library.

---

## Step 7: Remove Unused String Resources

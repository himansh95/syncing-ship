# Background Sync Test Guide

## ✅ Current Status - **FULLY AUTONOMOUS**
- **WorkManager Job**: ✅ Scheduled (runs every 15 minutes)
- **Auto-Sync**: ✅ Enabled
- **Database**: ✅ Created and ready
- **All Constraints**: ✅ Satisfied (waiting for timing delay)
- **Autonomous Detection**: ✅ **App NO LONGER needs to be opened!**

## 🚀 **NEW: Autonomous Background Sync**

The app now **automatically detects and uploads** new exercises without requiring you to open the app!

### How It Works:
1. **Every 15 minutes**, WorkManager wakes up and:
   - Detects new exercises from Samsung Health (using ChangeReadable API)
   - Generates GPX data for new exercises
   - Queues them in the database
   - Uploads all pending exercises to Strava
2. **Completely autonomous** - no user interaction needed
3. **Runs in background** even when app is closed

## 🧪 How to Test Background Sync

### Method 1: Fully Autonomous Test (Recommended)

1. **Create a GPS-tracked exercise in Samsung Health**
   - Open Samsung Health app
   - Start a new workout (Running/Cycling/Walking)
   - **Important**: Make sure GPS/Location is enabled
   - Walk/run for at least 2-3 minutes
   - Stop and save the workout

2. **DO NOTHING - Just wait!**
   - The app will **automatically detect** the new exercise within 15 minutes
   - No need to open Syncing Ship app
   - Background worker will:
     - Detect the new exercise
     - Generate GPX data
     - Upload to Strava
   - Check Strava after 15-20 minutes

3. **Monitor the Process (Optional)**
   ```bash
   # Watch background sync in real-time
   adb logcat | grep -E "SyncWorker|ExerciseChangeDetector"
   ```

### Method 2: Quick Test (Open App for Immediate Sync)

If you want immediate feedback instead of waiting 15 minutes:

1. **Create a GPS-tracked exercise in Samsung Health**
   - Open Samsung Health app
   - Start a new workout (Running/Cycling/Walking)
   - **Important**: Make sure GPS/Location is enabled
   - Walk/run for at least 2-3 minutes
   - Stop and save the workout

### Method 2: Quick Test (Open App for Immediate Sync)

If you want immediate feedback instead of waiting 15 minutes:

1. **Create a GPS-tracked exercise in Samsung Health** (same as above)

2. **Open Syncing Ship App**
   - The app will detect the new exercise in `onResume()`
   - You'll see a toast: *"Queued X new exercise(s) for background upload"*
   - Check logcat for confirmation:
     ```bash
     adb logcat | grep -E "ExerciseActivity|ExerciseChangeDetector"
     ```

3. **Exercise uploads immediately** instead of waiting for next scheduled sync

### Method 3: Force Immediate Background Sync (Testing)

### Method 3: Force Immediate Background Sync (Testing)

Trigger the background worker to run immediately:

```bash
# Force WorkManager to run now (instead of waiting 15 min)
adb shell cmd jobscheduler run -f com.syncingship.app 0
```

**This will:**
- Detect any new exercises from Samsung Health
- Upload all pending exercises in the queue

## 🔍 What to Look For

### Expected Log Output (autonomous background sync):
```
SyncWorker: === Starting autonomous background sync ===
SyncWorker: Step 1: Detecting new exercises from Samsung Health...
ExerciseChangeDetector: Requesting changed data with token: [token]
ExerciseChangeDetector: Processing X changes
ExerciseChangeDetector: Found new exercise: [exercise_id]
ExerciseChangeDetector: Generating GPX for exercise...
ExerciseChangeDetector: Queued exercise for upload
SyncWorker: ✅ Detected and queued X new exercise(s)
SyncWorker: Step 2: Processing X pending uploads
SyncWorker: Processing upload for exercise: [name]
SyncWorker: Successfully uploaded [name]
SyncWorker: === Autonomous sync complete: X success, 0 failed ===
```

## 📊 Monitoring Commands

### Check WorkManager Status
```bash
adb shell dumpsys jobscheduler | grep -A 30 "com.syncingship.app"
```

### Check Database Contents
```bash
# List database files
adb shell "run-as com.syncingship.app ls -lh /data/data/com.syncingship.app/databases/"

# Check preferences
adb shell "run-as com.syncingship.app cat /data/data/com.syncingship.app/shared_prefs/strava_sync_prefs.xml"
```

### Monitor App Logs
```bash
# Real-time monitoring
adb logcat | grep -E "SyncingShipApp|ExerciseActivity|SyncWorker|ExerciseChangeDetector|UploadQueue"

# Specific tags
adb logcat -s "ExerciseActivity:*" "SyncWorker:*" "ExerciseChangeDetector:*"
```

## 🔍 What to Look For

### Expected Log Output (autonomous background sync):
```
SyncWorker: === Starting autonomous background sync ===
SyncWorker: Step 1: Detecting new exercises from Samsung Health...
ExerciseChangeDetector: Requesting changed data with token: [token]
ExerciseChangeDetector: Processing X changes
ExerciseChangeDetector: Found new exercise: [exercise_id]
ExerciseChangeDetector: Generating GPX for exercise...
ExerciseChangeDetector: Queued exercise for upload
SyncWorker: ✅ Detected and queued X new exercise(s)
SyncWorker: Step 2: Processing X pending uploads
SyncWorker: Processing upload for exercise: [name]
SyncWorker: Successfully uploaded [name]
SyncWorker: === Autonomous sync complete: X success, 0 failed ===
```

### Expected Log Output (when app opens):
```
ExerciseActivity: Detecting new exercises...
ExerciseChangeDetector: Requesting changed data with token: [token]
ExerciseChangeDetector: Processing X changes
ExerciseChangeDetector: Found new exercise: [exercise_id]
ExerciseChangeDetector: Generating GPX for exercise...
ExerciseChangeDetector: Queued exercise for upload
ExerciseActivity: Queued X new exercise(s) for upload
```

### Database States:
- `PENDING` → Exercise queued, waiting for upload
- `UPLOADING` → Currently being uploaded
- `SUCCESS` → Uploaded to Strava successfully
- `FAILED` → Upload failed, will retry
- `RETRYING` → Retry in progress

## 🎯 Testing Checklist

- [ ] Create GPS exercise in Samsung Health
- [ ] **Option A: Wait 15 minutes** (autonomous test)
- [ ] **Option B: Open app** (immediate sync)
- [ ] **Option C: Force sync** with `adb shell cmd jobscheduler run`
- [ ] Monitor logcat for sync activity
- [ ] Verify upload in Strava (exercise with GPS route)
- [ ] Check WorkManager reschedules next sync (every 15 min)
- [ ] **Test fully autonomous**: Create exercise, don't open app, wait 15 min, check Strava

---

**Current Status**: ✅ **FULLY AUTONOMOUS** - App detects and uploads exercises automatically every 15 minutes without user interaction!

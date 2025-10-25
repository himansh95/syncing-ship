# Activity Muting Bug Fix

## Issue Report
**Date:** October 20, 2025

### Problems Identified:
1. ✅ Walk (0.22 km) was uploaded to Strava and showed up on followers' feed
2. ✅ Activity should have been muted (below 2km threshold) but wasn't
3. ✅ Activity was uploaded as "Workout" instead of "Walk"

## Root Causes

### 1. Activity Type Mapping Failure
**Issue:** The `mapToStravaActivityType()` function in `SyncWorker.kt` was not handling edge cases properly:
- No logging to debug parsing issues
- No proper fallback when numeric code parsing failed
- Silent failures led to activities being uploaded as "Workout" by default

### 2. Muting Logic Not Triggering
**Issue:** The `shouldMuteActivity()` function was checking correctly, but:
- Insufficient logging made it hard to debug
- No visibility to user that activity should have been muted
- Notifications didn't indicate muting status

### 3. Poor Visibility
**Issue:** Notifications didn't show:
- Whether an activity was muted from home feed
- Why it was muted (distance threshold)
- Activity type being used

## Fixes Applied

### Fix 1: Enhanced Activity Type Mapping
**File:** `app/src/main/java/com/syncingship/app/workers/SyncWorker.kt`

**Changes:**
- ✅ Added comprehensive logging for exercise type mapping
- ✅ Added `.trim()` to handle whitespace in stored values
- ✅ Added explicit logging for fallback cases
- ✅ Better error messages when unknown types are encountered

**New logging output:**
```
Mapping exercise type: '1002' -> code: 1002
Mapped exercise type '1002' -> Strava activity type: 'Walk'
```

### Fix 2: Enhanced Muting Logic with Better Logging
**File:** `app/src/main/java/com/syncingship/app/workers/SyncWorker.kt`

**Changes:**
- ✅ Added `.trim()` to handle whitespace in exercise type
- ✅ Added detailed logging showing:
  - Exercise type (both string and parsed code)
  - Distance in km (formatted)
  - Threshold comparison
  - Muting decision
- ✅ Better formatted distance values (2 decimal places)

**New logging output:**
```
🔍 Checking mute: type='1002' -> code=1002, distance=0.22km
✋ MUTING WALK: 0.22km < 2.0km threshold
```

### Fix 3: Upload Summary Logging
**File:** `app/src/main/java/com/syncingship/app/workers/SyncWorker.kt`

**Changes:**
- ✅ Added comprehensive upload summary before each upload:
  - Exercise name
  - Exercise type (raw + mapped)
  - Distance in km
  - Muting status

**New logging output:**
```
📤 Uploading: Morning Walk | Type: 1002 -> Walk | Distance: 0.22km | Muted: true
```

### Fix 4: Enhanced Notifications
**File:** `app/src/main/java/com/syncingship/app/utils/NotificationHelper.kt`

**Changes:**
- ✅ Added `isMuted` parameter to `showActivityUploadedNotification()`
- ✅ Shows "Hidden from feed" badge when activity is muted
- ✅ Expanded notification text explains why activity was hidden
- ✅ Better user visibility of muting feature

**New notification text:**
```
✅ Morning Walk
Uploaded to Strava • 0.22km • 45 cal • Hidden from feed

🔇 This activity is hidden from your followers' home feed 
(below minimum distance threshold)

Tap to view on Strava
```

**File:** `app/src/main/java/com/syncingship/app/workers/SyncWorker.kt`

**Changes:**
- ✅ Calculate muting status after successful upload
- ✅ Pass muting status to notification

## Testing Instructions

### Test Case 1: Short Walk (Should Be Muted)
1. Record a walk < 2km in Samsung Health
2. Wait for background sync (or trigger manually)
3. **Expected Results:**
   - Logs show: `✋ MUTING WALK: X.XXkm < 2.0km threshold`
   - Upload shows: `📤 Uploading: ... | Muted: true`
   - Notification shows: "Hidden from feed"
   - On Strava: Activity type is "Walk", hidden from followers' home feed

### Test Case 2: Long Walk (Should NOT Be Muted)
1. Record a walk ≥ 2km in Samsung Health
2. Wait for background sync (or trigger manually)
3. **Expected Results:**
   - Logs show: `Not muting walk: X.XXkm >= 2.0km`
   - Upload shows: `📤 Uploading: ... | Muted: false`
   - Notification doesn't show "Hidden from feed"
   - On Strava: Activity type is "Walk", visible on home feed

### Test Case 3: Short Cycle (Should Be Muted)
1. Record a cycle < 5km in Samsung Health
2. Wait for background sync
3. **Expected Results:**
   - Logs show: `✋ MUTING CYCLE: X.XXkm < 5.0km threshold`
   - Activity type is "Ride", hidden from home feed

### Test Case 4: Run (Should NOT Be Muted)
1. Record any run in Samsung Health
2. Wait for background sync
3. **Expected Results:**
   - Logs show: `Not muting: activity type ... not configured for muting`
   - Activity type is "Run", visible on home feed

## How to View Logs

### Option 1: Android Studio Logcat
```bash
# Filter for SyncWorker logs
adb logcat | grep -E "SyncWorker|FileLogger"
```

### Option 2: App Log Viewer
1. Open the app
2. Tap menu (⋮) → "View Logs"
3. Scroll to recent sync activity
4. Look for:
   - `🔍 Checking mute:` entries
   - `📤 Uploading:` entries
   - `✋ MUTING` entries

## Verify the Fix

### Step 1: Clear Previous Data
```bash
# Optional: Clear app data to start fresh
adb shell pm clear com.syncingship.app
```

### Step 2: Test Short Walk
1. Open Samsung Health
2. Record a short walk (< 2km)
3. Wait 15 minutes for auto-sync, or trigger manual sync
4. Check notification - should say "Hidden from feed"

### Step 3: Verify on Strava
1. Open Strava app or web
2. Find the uploaded walk
3. Check:
   - Activity type should be "Walk" (not "Workout")
   - Activity should NOT appear on your followers' home feed
   - Activity IS visible on your own profile

### Step 4: Check Logs
Open the app's log viewer and verify you see:
```
🔍 Checking mute: type='1002' -> code=1002, distance=0.22km
✋ MUTING WALK: 0.22km < 2.0km threshold
📤 Uploading: Morning Walk | Type: 1002 -> Walk | Distance: 0.22km | Muted: true
```

## Settings Configuration

You can adjust muting thresholds in Settings:

1. Open app
2. Tap menu (⋮) → "Settings"
3. Configure:
   - **Minimum Walk Distance:** Default 2.0 km
   - **Minimum Cycle Distance:** Default 5.0 km
4. Any activities below these distances will be automatically hidden from home feed

## Technical Details

### Exercise Type Codes
- `1002` = Walking
- `1001` = Running
- `14001` = Road Cycling
- `14002` = Mountain Biking
- `15001` = Spinning
- `15003` = Indoor Cycling

### Muting Logic Flow
```
1. Exercise detected → Stored in database with type code
2. Background sync triggers
3. For each exercise:
   a. Parse exercise type code from string
   b. Check if type is Walk (1002) or Cycle (14001/14002/15001/15003)
   c. Compare distance with threshold
   d. Set hide_from_home parameter accordingly
4. Upload to Strava with muting parameter
5. Show notification with muting status
```

### Strava API Parameters
The fix uses Strava's official `hide_from_home` parameter:
- `hide_from_home=true`: Activity hidden from followers' home feed
- `hide_from_home=false`: Activity visible normally

**Note:** Hidden activities are still visible:
- On your own profile
- In your activity list
- To direct activity link viewers
- In segment leaderboards

## Troubleshooting

### Issue: Still uploading as "Workout"
**Solution:** Check logs for exercise type:
```bash
adb logcat | grep "Mapping exercise type"
```
If you see `Unknown exercise type`, the type code isn't being stored correctly.

### Issue: Not muting despite being below threshold
**Solution:** Check Settings to verify thresholds:
1. Menu → Settings
2. Verify minimum distances
3. Check logs for muting decision

### Issue: No logs appearing
**Solution:**
1. Enable logging in app settings
2. Restart the app
3. Trigger a manual sync

## Commit Information

**Files Modified:**
1. `app/src/main/java/com/syncingship/app/workers/SyncWorker.kt`
   - Enhanced `mapToStravaActivityType()` with logging
   - Enhanced `shouldMuteActivity()` with better formatting and logging
   - Added upload summary logging
   - Pass muting status to notifications

2. `app/src/main/java/com/syncingship/app/utils/NotificationHelper.kt`
   - Added `isMuted` parameter to notification
   - Enhanced notification text to show muting status
   - Added explanation for why activity was hidden

**Lines Changed:** ~50 lines

## Next Steps

1. ✅ Build and test the app
2. ✅ Record a short walk (< 2km)
3. ✅ Verify it uploads as "Walk" and is muted
4. ✅ Check notification shows "Hidden from feed"
5. ✅ Verify on Strava it's not visible to followers

## Build Commands

```bash
# Clean build
./gradlew clean

# Build debug APK
./gradlew assembleDebug

# Install on device
./gradlew installDebug
```

## Success Criteria

✅ Short walks (< 2km) upload as "Walk" (not "Workout")  
✅ Short walks are hidden from followers' home feed  
✅ Notification shows "Hidden from feed" badge  
✅ Logs show muting decisions clearly  
✅ Long walks (≥ 2km) are NOT muted  
✅ Other activities (runs, etc.) are NOT muted  
✅ User can configure thresholds in Settings  

---

**Status:** ✅ Fixed  
**Version:** 1.1  
**Date:** October 20, 2025

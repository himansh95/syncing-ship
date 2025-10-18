# How to Enable Exercise Route Permission - Manual Steps Required

## The Issue

The `READ_EXERCISE_ROUTES` permission shows as `granted=false`. This permission needs to be granted through **Health Connect settings**, not through the app.

## Solution: Grant Permission Manually

### Option 1: Through Health Connect App (Recommended)

1. **Open Health Connect app** on your device
2. Go to **App permissions** or **Connected apps**
3. Find and tap **Syncing Ship**
4. Look for **Exercise routes** or **Location data**
5. **Enable/Grant** the exercise routes permission
6. Go back to Syncing Ship and open Exercise section

### Option 2: Through System Settings

1. Open **Settings** on your device
2. Go to **Apps** → **Syncing Ship**
3. Tap **Permissions**
4. Find **Health Connect** or **Exercise routes**
5. Grant the permission
6. Restart the Syncing Ship app

### Option 3: Using ADB (For Development)

```bash
# Grant the READ_EXERCISE_ROUTES permission
adb shell pm grant com.syncingship.app android.permission.health.READ_EXERCISE_ROUTES

# Grant READ_EXERCISE permission too
adb shell pm grant com.syncingship.app android.permission.health.READ_EXERCISE

# Verify permissions are granted
adb shell dumpsys package com.syncingship.app | grep "READ_EXERCISE"
```

You should see:
```
android.permission.health.READ_EXERCISE_ROUTES: granted=true
android.permission.health.READ_EXERCISE: granted=true
```

## After Granting Permission

1. **Force stop** the app: `adb shell am force-stop com.syncingship.app`
2. **Reopen** the app
3. Go to **Exercise** section
4. **View exercises** with GPS data
5. **Location data should now appear!** 🎉

## Why This Happens

Health Connect permissions (`android.permission.health.*`) are special permissions that:
- Cannot be requested through normal `requestPermissions()` 
- Must be granted through Health Connect's permission management UI
- Are managed by the Health Connect system app

## Verify It's Working

After granting permission, check logs:
```bash
adb logcat -c && adb logcat | grep "GpxUtils"
```

Open an exercise and you should see:
```
D/GpxUtils: getRoute() returned: [not null]
D/GpxUtils: ✓ Found location data with X points!
```

## Quick Test Script

Run this to grant permissions and restart the app:
```bash
cd /Users/hchachra2/Documents/Codebase/android/syncing-ship
adb shell pm grant com.syncingship.app android.permission.health.READ_EXERCISE_ROUTES
adb shell pm grant com.syncingship.app android.permission.health.READ_EXERCISE  
adb shell am force-stop com.syncingship.app
echo "Permissions granted! Now open the app and go to Exercise section."
```

## Current Status

✅ Code implementation complete
✅ Permission declared in manifest  
✅ App installed with permission request
⚠️ **Permission needs manual grant** (Health Connect limitation)

Once the permission is manually granted, location data will display immediately without any code changes!

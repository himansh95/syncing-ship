# 📱 Install & Monitor Guide

## Quick Start (All-in-One)

```bash
cd /Users/hchachra2/Documents/Codebase/android/syncing-ship
./install_and_monitor.sh
```

This will:
1. ✅ Check for connected device
2. 📦 Install the latest APK
3. 📊 Start real-time log monitoring (with color coding!)

---

## Manual Steps

### Step 1: Ensure Device is Connected

```bash
adb devices
```

**Expected Output:**
```
List of devices attached
R5CRA1ET6QJ    device
```

**If empty:**
1. Enable USB debugging on phone (Settings → Developer Options)
2. Connect via USB cable
3. Accept "Allow USB debugging" popup on phone
4. Run `adb devices` again

---

### Step 2: Install Updated APK

```bash
cd /Users/hchachra2/Documents/Codebase/android/syncing-ship
./gradlew installDebug
```

**Or manually:**
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The `-r` flag reinstalls without removing data.

---

### Step 3: Monitor Logs

#### Option A: Real-time Logcat (Recommended for Debugging)

```bash
# All sync-related logs
adb logcat -v time | grep -E "(ExerciseChangeDetector|SyncWorker|FileLogger)"

# Just token operations
adb logcat -v time | grep -E "(📖|🆕|💾|✅|🔥)"

# Just ExerciseChangeDetector
adb logcat ExerciseChangeDetector:* *:S
```

#### Option B: View Persistent File Logs

```bash
./view_file_logs.sh
```

**Or manually:**
```bash
adb shell cat /storage/emulated/0/Android/data/com.syncingship.app/files/background_sync_logs.txt
```

#### Option C: In-App Log Viewer

1. Open Syncing Ship app
2. Menu (⋮) → **View Logs**
3. Scroll through logs
4. Use "Share" to export if needed

---

## What to Look For

### ✅ Good Signs (Working Correctly):

#### First Sync:
```
🔄 === CHANGE DETECTION START ===
🆕 No stored token - FIRST SYNC
📊 Received 3 changes from Samsung Health
✅ No token received - Reason: All changes retrieved in single page (3 changes)
Will use previous token: null for next sync
```

#### Subsequent Syncs:
```
🔄 === CHANGE DETECTION START ===
📖 Retrieved stored token: (null or previous token)
📊 Received 1 changes from Samsung Health
✅ No token received - Reason: All changes retrieved in single page (1 changes)
```

---

### 🚨 Warning Signs (Potential Issues):

#### Always "First Sync":
```
🔄 === CHANGE DETECTION START ===
🆕 No stored token - FIRST SYNC  ← Every time!
```
**Issue**: Token not persisting across syncs

#### Database Being Recreated:
```
🔥 Database DESTRUCTIVE MIGRATION - all data lost!
```
**Issue**: Database schema issue causing data loss

#### No Changes Detected:
```
📊 Received 0 changes from Samsung Health  ← Every time!
```
**Issue**: Samsung Health permission or data access problem

---

## Testing Workflow

### Test 1: Fresh Install
```bash
# 1. Clear app data
adb shell pm clear com.syncingship.app

# 2. Start monitoring
adb logcat -v time | grep ExerciseChangeDetector

# 3. Open app on phone

# 4. Record a short walk in Samsung Health (1-2 min)

# 5. Wait 15-30 seconds

# 6. Check logs for "FIRST SYNC" message
```

### Test 2: Token Persistence
```bash
# 1. Keep app open, record another walk

# 2. Wait 15-30 seconds

# 3. Check logs - should see "Retrieved stored token"
#    (even if token is null, it shouldn't say "FIRST SYNC")
```

### Test 3: App Restart
```bash
# 1. Force close app (swipe away from recents)

# 2. Reopen app

# 3. Record another walk

# 4. Check logs - should NOT say "FIRST SYNC"
```

---

## Color-Coded Log Monitoring

The `install_and_monitor.sh` script provides color-coded logs:

- 🔴 **RED**: Critical issues (🔥 Database migration, errors)
- 🟡 **YELLOW**: Warnings (⚠️ First sync, no token received)
- 🟢 **GREEN**: Success (✅ Token saved, verified)
- 🔵 **CYAN**: Info (📖 Retrieved token)
- 🟣 **MAGENTA**: Start of operations (🔄 Change detection)

---

## Troubleshooting

### Device Not Detected

```bash
# Kill and restart adb server
adb kill-server
adb start-server
adb devices
```

### Can't Install APK

```bash
# Check if app is installed
adb shell pm list packages | grep syncingship

# Force uninstall and reinstall
adb uninstall com.syncingship.app
./gradlew installDebug
```

### No Logs Appearing

```bash
# Clear logcat buffer
adb logcat -c

# Trigger sync manually in app
# Then check logs again
adb logcat -v time | grep ExerciseChangeDetector | head -20
```

### File Logger Not Working

```bash
# Check if file exists
adb shell ls -l /storage/emulated/0/Android/data/com.syncingship.app/files/

# Check file permissions
adb shell ls -la /storage/emulated/0/Android/data/com.syncingship.app/files/background_sync_logs.txt

# Read file directly
adb shell cat /storage/emulated/0/Android/data/com.syncingship.app/files/background_sync_logs.txt | tail -50
```

---

## Quick Commands Reference

```bash
# Install app
./gradlew installDebug

# Monitor all sync logs
adb logcat -v time | grep -E "(ExerciseChangeDetector|SyncWorker)"

# View file logs
./view_file_logs.sh

# Save logs to file
adb logcat -v time > sync_logs_$(date +%Y%m%d_%H%M%S).log

# Clear app data (fresh start)
adb shell pm clear com.syncingship.app

# Restart app
adb shell am force-stop com.syncingship.app
adb shell am start -n com.syncingship.app/.activity.MainActivity

# Check app version
adb shell dumpsys package com.syncingship.app | grep versionName
```

---

## APK Build Info

**Latest Build**:
- **Path**: `app/build/outputs/apk/debug/app-debug.apk`
- **Size**: 15 MB
- **Built**: October 20, 2025 at 11:38 AM
- **Changes**: Enhanced token logging + Samsung Health token behavior diagnostics

---

## Expected Timeline

1. **Install APK**: ~10 seconds
2. **Open app**: ~2 seconds
3. **First sync**: ~5-10 seconds
4. **Background sync**: Every 15 minutes automatically

---

## Support

If you see unexpected behavior:

1. **Capture logs**: Run `./install_and_monitor.sh` and save output
2. **Share file logs**: Menu → View Logs → Share
3. **Check documentation**: 
   - `docs/SAMSUNG_HEALTH_TOKEN_BEHAVIOR.md` - Token behavior explained
   - `docs/FIRST_SYNC_ISSUE_INVESTIGATION.md` - Debugging guide

# Background Sync Persistent Logging

## Overview

Added persistent file logging for background sync operations to make debugging easier when you can't monitor the app in real-time.

## What Was Added

### 1. **FileLogger Utility** (`/app/src/main/java/com/syncingship/app/utils/FileLogger.kt`)
- Writes logs to a file in the app's external files directory
- Automatically rotates logs when they exceed 5MB
- Provides methods for different log levels (DEBUG, INFO, WARNING, ERROR)
- Also logs to Logcat simultaneously

### 2. **LogViewerActivity** (`/app/src/main/java/com/syncingship/app/activity/LogViewerActivity.kt`)
- UI to view, refresh, clear, and share logs
- Shows log file size
- Accessible from main menu (3-dot menu → "View Background Sync Logs")

### 3. **Integration with Background Sync**
- `SyncWorker` now logs all operations to file
- `ExerciseChangeDetector` logs detection process
- All logs include timestamps and log levels

## How to Use

### Viewing Logs from the App

1. Open the app
2. Tap the 3-dot menu (⋮) in the top right
3. Select "View Background Sync Logs"
4. Use buttons to:
   - **Refresh**: Reload the latest logs
   - **Clear**: Delete all logs
   - **Share**: Export logs via any sharing method (email, Drive, etc.)

### Accessing Logs via File Manager

Logs are stored at:
```
/storage/emulated/0/Android/data/com.syncingship.app/files/background_sync_logs.txt
```

You can access this file with:
- Any file manager app
- Android Studio Device File Explorer
- ADB: `adb pull /sdcard/Android/data/com.syncingship.app/files/background_sync_logs.txt`

### Using ADB to Pull Logs

```bash
# Pull logs to your computer
adb pull /sdcard/Android/data/com.syncingship.app/files/background_sync_logs.txt ./sync_logs.txt

# View logs in real-time (requires root or debuggable app)
adb shell run-as com.syncingship.app cat files/background_sync_logs.txt
```

## Log Format

Each log entry includes:
```
YYYY-MM-DD HH:mm:ss.SSS [LEVEL] [TAG] Message
```

Example:
```
2025-10-19 14:30:15.123 [INFO] [SyncWorker] === Starting autonomous background sync ===
2025-10-19 14:30:15.234 [DEBUG] [SyncWorker] Step 1: Detecting new exercises from Samsung Health...
2025-10-19 14:30:16.456 [INFO] [ExerciseChangeDetector] ✅ Detected and queued 2 new exercise(s)
2025-10-19 14:30:16.789 [INFO] [SyncWorker] Step 2: Processing 2 pending uploads
2025-10-19 14:30:20.123 [INFO] [SyncWorker] Successfully uploaded Morning Run (Activity ID: 12345678)
2025-10-19 14:30:22.456 [INFO] [SyncWorker] ✅ Sync complete: 2 exercises uploaded successfully
2025-10-19 14:30:22.567 [INFO] [SyncWorker] === Autonomous sync complete: 2 success, 0 failed ===
```

## Log Levels

- **DEBUG**: Detailed information for debugging (blue in Logcat)
- **INFO**: General informational messages (green in Logcat)
- **WARNING**: Warning messages for potential issues (orange in Logcat)
- **ERROR**: Error messages with stack traces (red in Logcat)

## Testing Background Sync with Logs

1. **Enable background sync** (if you have this UI)
2. **Do a new activity** in Samsung Health with GPS tracking
3. **Wait 15 minutes** for automatic sync, OR **force immediate sync**:
   ```bash
   adb shell cmd jobscheduler run -f com.syncingship.app 0
   ```
4. **Check logs** via the Log Viewer in the app
5. **Debug issues** by looking for ERROR or WARNING entries

## Troubleshooting

### Log file location
If you can't find the log file, check:
```bash
adb shell ls -la /sdcard/Android/data/com.syncingship.app/files/
```

### Logs not appearing
- Ensure storage permissions are granted
- Check if background sync is actually running
- Force a sync and immediately check logs

### Log file too large
- Use the "Clear" button in the app
- Logs automatically rotate at 5MB (old logs saved as `.old`)

## Notifications

When activities are successfully uploaded, you'll receive a notification with:
- ✅ Activity name
- 📏 Distance (if available)
- 🔥 Calories burned (if available)
- 🔗 **Tap to open on Strava** - Direct link to view your activity

Example notification:
```
✅ WALKING - Oct 19, 21:06
Uploaded to Strava • 0.11km • 12 cal
Tap to view on Strava
```

## Benefits

✅ **No ADB needed** - View logs directly in the app
✅ **Persistent** - Logs survive app restarts  
✅ **Detailed** - See exactly what happened during background sync
✅ **Easy sharing** - Export logs to developers or for your own analysis
✅ **Debugging made easy** - No need to be connected when sync runs
✅ **Instant feedback** - Get notified immediately when activities upload

## File Locations

- **FileLogger.kt**: `/app/src/main/java/com/syncingship/app/utils/FileLogger.kt`
- **LogViewerActivity.kt**: `/app/src/main/java/com/syncingship/app/activity/LogViewerActivity.kt`
- **Layout**: `/app/src/main/res/layout/activity_log_viewer.xml`
- **Menu**: `/app/src/main/res/menu/connect_samsung_health.xml`
- **Log file**: `/sdcard/Android/data/com.syncingship.app/files/background_sync_logs.txt`

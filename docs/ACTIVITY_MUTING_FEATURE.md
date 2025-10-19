# Activity Muting Feature

## Overview

Added a new feature that automatically mutes short walking and cycling activities from the Strava home feed. This feature allows users to configure minimum distances for walks and cycles - activities below these thresholds will be automatically muted (hidden from followers' feeds) when uploaded to Strava.

## What Was Added

### 1. **Updated SyncPreferences** (`/app/src/main/java/com/syncingship/app/utils/SyncPreferences.kt`)

Added two new user-configurable preferences:
- `minWalkDistanceKm`: Minimum distance for walks (default: 2.0 km)
- `minCycleDistanceKm`: Minimum distance for cycles (default: 5.0 km)

Activities below these distances will be automatically muted from the Strava home feed.

### 2. **Updated Strava API Service** (`/app/src/main/java/com/syncingship/app/api/StravaApiService.kt`)

Added support for the `hide_from_home` parameter in the upload API call, which is a Strava feature that mutes activities from followers' home feeds while keeping them visible on the user's profile.

### 3. **Enhanced StravaUploader** (`/app/src/main/java/com/syncingship/app/utils/StravaUploader.kt`)

Added intelligent muting logic:
- `shouldMuteActivity()`: Determines if an activity should be muted based on type and distance
- `getDistance()`: Extracts distance from Samsung Health exercise data
- Automatically applies muting for:
  - **Walks** (exercise type 1002) below configured minimum
  - **Cycling** activities (types 14001, 14002, 15001, 15003) below configured minimum

### 4. **New SettingsActivity** (`/app/src/main/java/com/syncingship/app/activity/SettingsActivity.kt`)

A new settings screen that allows users to:
- View current minimum distance thresholds
- Tap on settings to edit values via dialog
- See informative descriptions of what muting does
- Values are saved automatically and persist across app sessions

### 5. **New Settings Layout** (`/app/src/main/res/layout/activity_settings.xml`)

A clean, modern UI featuring:
- 🚶 Walking distance setting with emoji and clear labeling
- 🚴 Cycling distance setting with emoji and clear labeling
- Orange Strava-colored distance values
- Information section explaining muting behavior
- Tap-to-edit interaction design

### 6. **Updated Main Menu** (`/app/src/main/res/menu/connect_samsung_health.xml`)

Added a new "Settings" menu item in the app's main menu.

### 7. **Updated HealthMainActivity** (`/app/src/main/java/com/syncingship/app/activity/HealthMainActivity.kt`)

Added menu handler to open SettingsActivity when Settings menu item is tapped.

### 8. **Updated AndroidManifest.xml**

Registered the new SettingsActivity.

## How It Works

### User Experience Flow

1. **Open Settings**
   - User opens the app
   - Taps the 3-dot menu (⋮) in the top right
   - Selects "Settings"

2. **Configure Thresholds**
   - User sees current minimum distances for walks and cycles
   - Taps on either setting
   - Dialog appears with current value
   - User enters new distance (in km)
   - Taps "Save"

3. **Automatic Muting During Upload**
   - When an activity is uploaded to Strava
   - App checks activity type (walk or cycle)
   - If distance < minimum threshold for that activity type
   - Activity is automatically marked as `hide_from_home: true`
   - Upload proceeds with muting enabled

### Technical Flow

```
Upload Activity
    ↓
Get Exercise Type & Distance
    ↓
Is it Walk or Cycle?
    ↓ Yes
Compare distance with threshold
    ↓
Distance < Threshold?
    ↓ Yes
Set hide_from_home: true
    ↓
Upload to Strava
```

## Configuration Options

| Setting | Default | Description |
|---------|---------|-------------|
| Minimum Walk Distance | 2.0 km | Walks shorter than this will be muted |
| Minimum Cycle Distance | 5.0 km | Rides shorter than this will be muted |

## Activity Types Affected

### Walking Activities (Muted if < minimum walk distance)
- Walking (type 1002)

### Cycling Activities (Muted if < minimum cycle distance)
- Road Cycling (type 14001)
- Mountain Biking (type 14002)
- Spinning (type 15001)
- Indoor Cycling (type 15003)

### Not Affected by Muting
- Running
- Hiking
- Swimming
- All other activity types

## Benefits

✅ **Automatic** - No manual intervention needed after setup  
✅ **Configurable** - Set your own thresholds  
✅ **Smart** - Only mutes walks and cycles, not other activities  
✅ **Persistent** - Settings saved across app sessions  
✅ **Transparent** - Clear logging of muting decisions  
✅ **Reversible** - Muted activities can be unmuted on Strava later

## What "Muting" Means

When an activity is muted (`hide_from_home: true`):
- ❌ Won't appear in followers' home feeds
- ✅ Still visible on your Strava profile
- ✅ Still counts toward your stats
- ✅ Still appears in your activity list
- ✅ Can be unmuted later on Strava web or app

## Examples

### Example 1: Short Walk
```
Activity: Walk
Distance: 1.5 km
Threshold: 2.0 km
Result: ✅ MUTED (1.5 < 2.0)
```

### Example 2: Long Walk
```
Activity: Walk
Distance: 3.2 km
Threshold: 2.0 km
Result: ❌ NOT MUTED (3.2 >= 2.0)
```

### Example 3: Short Ride
```
Activity: Cycling
Distance: 4.0 km
Threshold: 5.0 km
Result: ✅ MUTED (4.0 < 5.0)
```

### Example 4: Run (Any Distance)
```
Activity: Run
Distance: 1.0 km
Threshold: N/A
Result: ❌ NOT MUTED (not walk/cycle)
```

## Testing

### To Test the Feature

1. **Configure Settings**
   ```
   - Open app → Menu → Settings
   - Set Walk minimum to 2.0 km
   - Set Cycle minimum to 5.0 km
   ```

2. **Upload Short Walk**
   ```
   - Do a 1.5 km walk in Samsung Health
   - Upload to Strava via app
   - Check logcat for: "Muting walk: 1.5km < 2.0km"
   - Verify on Strava it's muted
   ```

3. **Upload Short Cycle**
   ```
   - Do a 4.0 km ride in Samsung Health
   - Upload to Strava via app
   - Check logcat for: "Muting cycle: 4.0km < 5.0km"
   - Verify on Strava it's muted
   ```

4. **Upload Long Activity**
   ```
   - Do a 6.0 km ride
   - Upload to Strava
   - Should NOT be muted
   - Should appear in followers' feeds
   ```

### Debug Logging

Look for these log messages in Logcat (tag: `StravaUploader`):
```
Muting walk: 1.5km < 2.0km
Muting cycle: 4.0km < 5.0km
```

## Files Modified/Created

### Modified Files
1. `/app/src/main/java/com/syncingship/app/utils/SyncPreferences.kt` - Added distance preferences
2. `/app/src/main/java/com/syncingship/app/api/StravaApiService.kt` - Added hide_from_home parameter
3. `/app/src/main/java/com/syncingship/app/utils/StravaUploader.kt` - Added muting logic
4. `/app/src/main/java/com/syncingship/app/activity/HealthMainActivity.kt` - Added settings menu handler
5. `/app/src/main/res/menu/connect_samsung_health.xml` - Added settings menu item
6. `/app/src/main/AndroidManifest.xml` - Registered SettingsActivity

### New Files
1. `/app/src/main/java/com/syncingship/app/activity/SettingsActivity.kt` - Settings screen
2. `/app/src/main/res/layout/activity_settings.xml` - Settings UI layout

## Future Enhancements

Potential improvements for the future:
- Add more activity types (running, hiking, etc.)
- Support time-based thresholds (e.g., mute activities < 15 minutes)
- Support calorie-based thresholds
- Add preview/test mode to see what would be muted
- Add statistics showing muted vs. public activities
- Support per-activity-type commute flagging
- Bulk mute/unmute from history

## Troubleshooting

### Settings not saving
- Check SharedPreferences are being written
- Verify SyncPreferences is initialized properly

### Activities not being muted
- Check logcat for muting decisions
- Verify distance extraction is working
- Confirm exercise type codes match

### UI not updating
- Call `updateWalkDistanceDisplay()` and `updateCycleDistanceDisplay()` after changes
- Check findViewById is finding correct views

## Success!

✅ Users can now automatically mute short walks and cycles from Strava home feeds  
✅ Fully configurable via clean Settings UI  
✅ Works automatically during background sync  
✅ Preserves all activity data while reducing feed noise

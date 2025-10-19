# GPX Export Implementation - Complete Summary

## Overview
Successfully implemented GPX file export functionality for Samsung Health exercise data with GPS tracking. The exported GPX files are compatible with fitness platforms like Strava, Komoot, and others.

## Features Implemented

### 1. **GPS Route Data Extraction**
- Extracts latitude, longitude, altitude, and timestamps from Samsung Health `ExerciseLocation` objects
- Uses reflection to call methods on Samsung Health SDK classes
- Successfully tested with 527 GPS points from a biking session

### 2. **Heart Rate Data Integration**
- Extracts heart rate data from `ExerciseLog` objects (separate from GPS locations)
- Matches heart rate samples to GPS points by timestamp (within 5-second tolerance)
- Includes heart rate in GPX trackpoint extensions using Garmin's format:
```xml
<extensions>
<gpxtpx:TrackPointExtension>
<gpxtpx:hr>74</gpxtpx:hr>
</gpxtpx:TrackPointExtension>
</extensions>
```

### 3. **GPS Accuracy Filtering**
- **CRITICAL FIX**: Filters out GPS points with poor accuracy (>50 meters)
- Prevents unrealistic speed spikes in Strava (e.g., 85 km/h from GPS jumps)
- Only includes high-quality GPS data in exported files

### 4. **Exercise Metadata**
- Extracts and includes exercise information at the end of GPX files:
  - `exercisetype`: Exercise type code (e.g., 64 for BIKING)
  - `distance`: Total distance in meters
  - `elevationgain`: Total elevation gain in meters
  - `avggradient`: Average gradient percentage
  - `duration`: Duration in milliseconds
  - `avgspeed`: Average speed in m/s

### 5. **Smart File Management**
- Files saved to `Downloads/SyncingShip/` folder (user-accessible)
- Uses MediaStore API for Android 10+ (scoped storage)
- Intelligent duplicate handling: adds counter before `.gpx` extension (e.g., `BIKING_20251018_095609_2.gpx`)
- Filename format: `{ExerciseType}_{YYYYMMDD_HHmmss}.gpx`

### 6. **Samsung Health Format Compatibility**
- Matches Samsung Health's own GPX export format
- Uses `<metadate>` (not `<metadata>`) to match their format
- Includes Garmin namespace for trackpoint extensions
- Compact XML formatting without extra indentation

## Technical Implementation

### Data Structures

#### LocationPoint
```kotlin
data class LocationPoint(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double? = null,
    val timestamp: Long? = null,
    val heartRate: Int? = null
)
```

#### ExerciseMetadata
```kotlin
data class ExerciseMetadata(
    val exerciseTypeCode: Int? = null,
    val distance: Double? = null,
    val elevationGain: Double? = null,
    val avgGradient: Double? = null,
    val duration: Long? = null,
    val avgSpeed: Double? = null
)
```

### Key Methods

1. **hasLocationData()** - Checks if exercise has GPS route data
2. **getLocationData()** - Extracts GPS points with heart rate matching and accuracy filtering
3. **createGpxFile()** - Main function to create GPX file
4. **extractExerciseLogData()** - Extracts heart rate from ExerciseLog
5. **extractExerciseMetadata()** - Extracts exercise statistics
6. **buildGpxContent()** - Generates GPX XML content

### Reflection Usage
Samsung Health SDK classes are accessed via reflection:
- `ExerciseSession.getRoute()` → `List<ExerciseLocation>`
- `ExerciseSession.getLog()` → `List<ExerciseLog>`
- `ExerciseLocation.getLatitude()` → Float
- `ExerciseLocation.getLongitude()` → Float
- `ExerciseLocation.getAltitude()` → Float?
- `ExerciseLocation.getAccuracy()` → Float?
- `ExerciseLocation.getTimestamp()` → Instant
- `ExerciseLog.getHeartRate()` → Float?
- `ExerciseLog.getTimestamp()` → Instant

## GPX File Format

### Example GPX Structure
```xml
<?xml version="1.0" encoding="UTF-8"?>
<gpx xmlns="http://www.topografix.com/GPX/1/1" 
     xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" 
     xmlns:gpxtpx="http://www.garmin.com/xmlschemas/TrackPointExtension/v1" 
     version="1.1" creator="Syncing Ship">
<metadate>2025-10-18T04:26:09Z</metadate>
<trk>
<name>BIKING</name>
<trkseg>
<trkpt lat="13.0384427" lon="77.6170421">
<ele>946.416</ele>
<time>2025-10-18T04:26:33Z</time>
<extensions>
<gpxtpx:TrackPointExtension>
<gpxtpx:hr>74</gpxtpx:hr>
</gpxtpx:TrackPointExtension>
</extensions>
</trkpt>
<!-- More trackpoints... -->
</trkseg>
</trk>
<exerciseinfo>
<exercisetype>64</exercisetype>
<distance>2115.16796875</distance>
<elevationgain>21.456</elevationgain>
<avggradient>2.742863899822565</avggradient>
<duration>667822</duration>
<avgspeed>3.8238783</avgspeed>
</exerciseinfo>
</gpx>
```

## UI Integration

### ExerciseAdapter Updates
- Download button appears only for exercises with GPS data
- Displays GPS info: point count, start/end coordinates, elevation gain
- Permission handling for storage access
- Toast notifications for success/error feedback

### Layout Changes
- Added download button to `exercise_list_item.xml`
- Location info section shows when GPS data is available
- Clean, user-friendly interface

## Testing Results

### ✅ Successful Tests
1. **GPS Data Extraction**: 527 points extracted from biking session
2. **Heart Rate Matching**: 641 heart rate samples matched to GPS points
3. **File Creation**: GPX files created in Downloads/SyncingShip/
4. **Strava Upload**: Successfully uploaded and verified on Strava
5. **Duplicate Handling**: Files properly numbered (e.g., `_2.gpx`, `_3.gpx`)

### 🔧 Fixed Issues
1. **GPS Accuracy Filtering**: Prevents unrealistic speed spikes (85 km/h issue)
2. **Type Conversions**: Proper Float→Double and Instant→Long conversions
3. **Heart Rate Source**: Correctly extracts from ExerciseLog, not ExerciseLocation
4. **File Naming**: Smart duplicate prevention

## Why Speed Data Was Removed

**Decision**: Do NOT include per-trackpoint speed data in GPX files

**Reasons**:
1. Samsung Health doesn't include it in their own exports
2. Strava calculates speed from GPS coordinates (standard practice)
3. GPS accuracy filtering is the proper solution for speed spikes
4. Including speed would make files unnecessarily large

**Solution for Speed Issues**:
- Filter out GPS points with accuracy >50 meters
- This eliminates GPS jumps that cause unrealistic speeds
- Strava will calculate accurate speeds from clean GPS data

## Files Modified

1. `/app/src/main/java/com/syncingship/app/utils/GpxUtils.kt` - NEW
   - Complete GPX export implementation
   - 478 lines of code

2. `/app/src/main/java/com/syncingship/app/adapters/ExerciseAdapter.kt`
   - Download button setup
   - Location data display
   - Permission handling

3. `/app/src/main/res/layout/exercise_list_item.xml`
   - Download button UI
   - Location info section

## Dependencies

- Samsung Health Data SDK (`samsung-health-data-api-1.0.0.aar`)
- Android MediaStore API (for file storage)
- Kotlin Reflection

## Version Control

- All changes committed with hash: `71607e0`
- 44 files changed, 2458 insertions

## Next Steps / Future Enhancements

1. **Export All Exercises** - Batch export functionality
2. **Direct Upload** - Upload to Strava/Komoot without downloading
3. **Activity Type Mapping** - Map Samsung Health types to Strava activity types
4. **Progress Indicator** - Show progress for large exports
5. **Export Settings** - User preferences for filtering/formatting

## Known Limitations

1. Requires Samsung Health data permission
2. Only exports exercises with GPS route data
3. Heart rate matching limited to 5-second tolerance
4. Exercise metadata extraction may fail for some fields (using reflection)

## References

- GPX 1.1 Specification: http://www.topografix.com/GPX/1/1/
- Garmin TrackPoint Extension: http://www.garmin.com/xmlschemas/TrackPointExtension/v1
- Samsung Health SDK Documentation (limited public availability)

---

**Implementation Date**: October 18, 2025  
**Status**: ✅ Complete and Tested  
**Strava Compatibility**: ✅ Verified

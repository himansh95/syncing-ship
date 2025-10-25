# Samsung Health Change Detection - The Truth

## Summary

**Samsung Health SDK does NOT support:**
- ❌ Real-time observers (`HealthDataObserver` does not exist)
- ❌ Automatic broadcast intents when data changes
- ❌ Push notifications for new exercises

**Samsung Health SDK DOES support:**
- ✅ **ChangedDataRequest** with page tokens to detect changes
- ✅ Polling-based change detection (efficient with tokens)

## The Correct Approach

### How Change Detection Actually Works

Samsung Health uses a **token-based change tracking system**:

1. **First Request**: Call `getChanges()` without a token
   - Returns all exercises + a `nextPageToken`
   
2. **Subsequent Requests**: Call `getChanges(nextPageToken)`
   - Returns ONLY exercises added since that token
   - Returns a new `nextPageToken` for the next check

3. **Store the Token**: Save the token locally between checks
   - When app checks again, only NEW exercises are returned
   - Very efficient (no need to re-process old data)

### Implementation

```kotlin
// Initial request (no token)
val request = DataTypes.EXERCISE.changedDataRequestBuilder
    .setPageSize(100)
    .build()

val response = healthDataStore.getChanges(request)
val exercises = response.data
val nextToken = response.nextPageToken  // Save this!

// Later request (with saved token)
val request = DataTypes.EXERCISE.changedDataRequestBuilder
    .setPageToken(savedToken)  // Only get NEW data
    .setPageSize(100)
    .build()
```

## Our Solution: Periodic WorkManager

Since Samsung Health doesn't push notifications, we use **WorkManager** to poll periodically:

### Architecture

```
App Startup (SyncingShipApplication)
    ↓
    ├─ Is auto-sync enabled?
    │   ├─ YES → SyncWorker.schedule()  (periodic, every 15-30 min)
    │   └─ NO  → SyncWorker.cancel()
    ↓
SyncWorker runs periodically
    ↓
    ├─ Step 1: ExerciseChangeDetector.detectAndQueueNewExercises()
    │           Uses ChangedDataRequest with saved page token
    │           Only processes NEW exercises since last check
    │
    ├─ Step 2: Get pending uploads from queue
    │
    └─ Step 3: Upload to Strava
```

### Battery Impact

- **Frequency**: Every 15-30 minutes (with 15-min flex window)
- **Network**: Only runs when connected to internet
- **Efficiency**: Change token means we don't re-process old data
- **Estimated battery usage**: ~2-4% per day (48 wake-ups, minimal work each time)

### Code Locations

1. **Scheduling**: `SyncingShipApplication.initializeBackgroundSync()`
2. **Worker**: `SyncWorker.schedule()` and `SyncWorker.doWork()`
3. **Change Detection**: `ExerciseChangeDetector.detectAndQueueNewExercises()`
4. **Token Storage**: `SyncPreferences.lastSyncToken`

### ✅ Periodic WorkManager (Current Solution)
- **Pros**: Reliable, battery-optimized, works with change tokens
- **Cons**: 15-30 minute delay before new exercises are detected
- **Status**: ✅ IMPLEMENTED AND WORKING

## Testing

To verify the solution works:

```bash
# 1. Enable auto-sync in app
# 2. Complete an exercise in Samsung Health
# 3. Wait up to 30 minutes
# 4. Check logs to see automatic detection

adb logcat | grep SyncWorker
```

Expected output:
```
SyncWorker: Detected and queued 1 new exercise(s)
SyncWorker: Successfully uploaded [Exercise Name]
```

## Conclusion

**There is no way to get instant notifications from Samsung Health SDK.**

The best we can do is:
- Poll every 15-30 minutes using WorkManager
- Use ChangedDataRequest with tokens for efficiency
- Accept the 15-30 minute delay as a limitation of the SDK

This is a **platform limitation**, not a bug in our app.

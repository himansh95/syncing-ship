# Strava API Integration Complete

## Overview
Successfully integrated Strava API into the Syncing Ship Android app, allowing users to upload their exercises with GPS data directly to Strava.

## ⚠️ Security Note

**Strava API credentials are stored securely in `local.properties` and are NOT committed to git.**

To configure:
1. Copy `local.properties.template` to `local.properties`
2. Add your Strava credentials:
   ```properties
   strava.client.id=YOUR_CLIENT_ID
   strava.client.secret=YOUR_CLIENT_SECRET
   ```
3. Credentials are automatically injected into BuildConfig at build time

**Never commit `local.properties` to version control!**

## Files Created/Modified

### 1. New Files Created

#### `/app/src/main/java/com/syncingship/app/activity/StravaAuthActivity.kt`
- Handles OAuth 2.0 authentication flow with Strava
- Exchanges authorization code for access tokens
- Saves tokens securely using SharedPreferences

#### `/app/src/main/java/com/syncingship/app/api/StravaApiService.kt`
- Retrofit API interface for Strava endpoints
- Defines endpoints for token exchange, refresh, and activity upload
- Data classes for Strava API responses

#### `/app/src/main/java/com/syncingship/app/api/StravaApiClient.kt`
- Retrofit client singleton
- Configured with logging interceptor for debugging
- Base URL: `https://www.strava.com/`

#### `/app/src/main/java/com/syncingship/app/utils/StravaConfig.kt`
- Centralized configuration for Strava credentials
- Contains Client ID, Client Secret, and OAuth URLs

#### `/app/src/main/java/com/syncingship/app/utils/StravaAuthManager.kt`
- Manages Strava authentication tokens
- Handles token storage and retrieval
- Checks token validity

#### `/app/src/main/java/com/syncingship/app/utils/StravaUploader.kt`
- Handles exercise upload to Strava
- Generates GPX files from Samsung Health data
- Uploads as multipart/form-data

### 2. Modified Files

#### `/app/src/main/AndroidManifest.xml`
- Added `StravaAuthActivity` with deep link intent filter
- Deep link scheme: `syncingship://callback`

#### `/app/src/main/res/layout/health_main.xml`
- Added "Connect to Strava" button
- Button changes color based on connection status

#### `/app/src/main/java/com/syncingship/app/activity/HealthMainActivity.kt`
- Added Strava authentication manager
- Handles connect/disconnect button clicks
- Updates button text and color based on auth status
- Shows AlertDialog for disconnect confirmation

#### `/app/src/main/res/layout/exercise_list_item.xml`
- Already has "Upload to Strava" button for each exercise
- Button only visible for exercises with GPS data

#### `/app/src/main/java/com/syncingship/app/adapters/ExerciseAdapter.kt`
- Already implements Strava upload functionality
- Checks authentication status before upload
- Shows progress and result messages

#### `/app/src/main/java/com/syncingship/app/utils/GpxUtils.kt`
- Added `getExerciseName()` method
- Added `generateGpxContent()` method
- Generates GPX files compatible with Strava

#### `/app/src/main/res/values/strings.xml`
- Already contains all Strava-related strings

#### `/app/build.gradle`
- Already has `okhttp3:logging-interceptor` dependency

## How It Works

### User Flow

1. **Connect to Strava**
   - User taps "Connect to Strava" button on main screen
   - App opens Strava authorization page in browser
   - User logs in and grants permissions
   - Browser redirects back to app with authorization code
   - App exchanges code for access token
   - Token is saved securely

2. **Upload Exercise to Strava**
   - User navigates to Exercise section
   - Exercises with GPS data show "Upload to Strava" button
   - User taps upload button
   - App generates GPX file from Samsung Health data
   - GPX file is uploaded to Strava via API
   - Success/failure message is shown

3. **Disconnect from Strava**
   - User taps "Strava Connected" button (green)
   - Confirmation dialog appears
   - User confirms disconnect
   - Tokens are cleared
   - Button returns to "Connect to Strava" (orange)

### Technical Details

#### OAuth 2.0 Flow
```
1. User clicks "Connect to Strava"
2. App opens: https://www.strava.com/oauth/mobile/authorize?
   - client_id={YOUR_CLIENT_ID}
   - redirect_uri=syncingship://callback
   - response_type=code
   - scope=activity:write,activity:read

3. User authorizes in browser
4. Strava redirects to: syncingship://callback?code=XXXXX
5. App intercepts deep link
6. App exchanges code for token:
   POST https://www.strava.com/oauth/token
   - client_id={YOUR_CLIENT_ID}
   - client_secret={YOUR_CLIENT_SECRET}
   - code=XXXXX
   - grant_type=authorization_code

7. App receives:
   - access_token
   - refresh_token
   - expires_at

8. Tokens saved in SharedPreferences
```

#### Upload Flow
```
1. App generates GPX file from Samsung Health data
2. GPX includes:
   - GPS coordinates (lat/lon/altitude)
   - Timestamps
   - Heart rate data (if available)
   - Exercise metadata (distance, duration, etc.)

3. Upload to Strava:
   POST https://www.strava.com/api/v3/uploads
   Headers:
   - Authorization: Bearer {access_token}
   Body (multipart/form-data):
   - file: {gpx_file}
   - data_type: gpx
   - name: {exercise_name}
   - description: "Uploaded from Syncing Ship"
   - activity_type: workout

4. Strava processes upload asynchronously
5. App shows success message
```

## Testing

### Prerequisites
- Samsung device with Samsung Health app installed
- Exercise data with GPS location in Samsung Health
- Internet connection

### Test Steps

1. **Test Connection**
   ```
   - Open Syncing Ship app
   - Tap "Connect to Strava" button
   - Browser opens with Strava login
   - Log in with Strava account
   - Grant permissions
   - App redirects back
   - Button changes to "Strava Connected" (green)
   ```

2. **Test Upload**
   ```
   - Grant Exercise permissions
   - Open Exercise section
   - Find exercise with GPS data
   - Orange "Upload to Strava" button should be visible
   - Tap upload button
   - Wait for "Successfully uploaded to Strava!" message
   - Check Strava app/website for uploaded activity
   ```

3. **Test Disconnect**
   ```
   - Tap "Strava Connected" button
   - Confirm disconnect
   - Button returns to "Connect to Strava" (orange)
   - Try to upload - should show "Please connect to Strava first"
   ```

## Troubleshooting

### Common Issues

1. **"Unresolved reference: btnConnectStrava"**
   - Run: `./gradlew clean build`
   - This regenerates data binding classes

2. **Deep link not working**
   - Check AndroidManifest.xml has the intent-filter
   - Verify redirect URI matches: `syncingship://callback`
   - Check Strava app settings match

3. **Upload fails**
   - Verify authentication token is valid
   - Check exercise has GPS data
   - Enable logging to see API errors
   - Check internet connection

4. **Button not visible**
   - Exercise must have location data
   - GPX export button and Strava upload button only show for GPS-enabled exercises
   - Check location permissions granted

### Debug Logging

The app includes detailed logging:
```
- StravaAuth: Authentication flow
- StravaUploader: Upload process
- StravaApiClient: HTTP requests/responses
- GpxUtils: GPX generation
- ExerciseAdapter: Button visibility logic
```

Use Android Studio Logcat to view logs.

## API Rate Limits

Strava has rate limits:
- **200 requests per 15 minutes**
- **2,000 requests per day**

The app handles this by:
- Only uploading when user explicitly taps button
- Showing progress/error messages
- No automatic bulk uploads

## Security Notes

1. **Tokens are stored in SharedPreferences** (encrypted on Android 6+)
2. **Client Secret is embedded in app** (standard for mobile OAuth)
3. **HTTPS only** for all API calls
4. **Deep link** is app-specific (syncingship://)

## Future Enhancements

Potential improvements:
1. Token refresh logic (when token expires)
2. Activity type mapping (run, ride, swim, etc.)
3. Batch upload multiple exercises
4. Edit activity name/description before upload
5. View upload history
6. Manual activity sync from Strava to Samsung Health

## Success!

The Strava integration is now complete and ready to use. Users can:
- ✅ Connect their Strava account
- ✅ Upload exercises with GPS data
- ✅ Disconnect from Strava
- ✅ See upload status messages

Build is successful with only minor warnings (unused variables).

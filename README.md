# Syncing Ship 🚢

**Autonomous Samsung Health to Strava sync for Android**

Syncing Ship automatically syncs your GPS-tracked exercises from Samsung Health to Strava in the background. Once configured, the app operates completely autonomously - no user interaction required!

[![Version](https://img.shields.io/badge/version-2.0-blue.svg)](https://github.com/yourusername/syncing-ship)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-29-green.svg)](https://developer.android.com/about/versions/10)
[![Target SDK](https://img.shields.io/badge/Target%20SDK-33-green.svg)](https://developer.android.com/about/versions/13)
[![Language](https://img.shields.io/badge/language-Kotlin-purple.svg)](https://kotlinlang.org/)

---

## ✨ Features

### 🤖 Fully Autonomous
- **Zero manual intervention** after initial setup
- Automatically detects new exercises in Samsung Health every 15 minutes
- Generates GPX files with heart rate data
- Queues and uploads to Strava in the background
- Retry logic with exponential backoff for failed uploads

### 🏃 Exercise Support
- Running, Cycling, Swimming, Hiking, Gym Workouts, Yoga, and more
- Full GPS route data (latitude, longitude, elevation)
- Heart rate data embedded in GPX files
- Exercise statistics (distance, duration, pace, calories)
- Activity type mapping to Strava categories

### 📊 Smart UI
- **Main Dashboard**: Recent activity feed with sync statistics
- **Upload Queue**: View all pending, uploading, and completed uploads
- **Exercise History**: Browse exercises by date with calendar view
- **Activity Muting**: Choose which exercises to exclude from sync
- Real-time sync status indicators
- Auto-sync toggle for background synchronization

### 🔐 Secure & Private
- OAuth 2.0 authentication with Strava
- API credentials stored securely in local.properties (not in version control)
- Token refresh handling
- Secure credential storage with SharedPreferences

### 🎨 Modern Design
- Ocean-themed Material Design UI
- Custom ship icon with sync arrows
- Dark mode support
- Smooth animations and transitions
- Bottom navigation for easy access

---

## 📸 Screenshots

<div align="center">
  <img src="docs/screens/home_page.jpeg" alt="Home Page" width="200"/>
  <img src="docs/screens/exercise_history.jpeg" alt="Exercise History" width="200"/>
  <img src="docs/screens/upload_queue.jpeg" alt="Upload Queue" width="200"/>
  <img src="docs/screens/settings.jpeg" alt="Settings" width="200"/>
</div>

<p align="center">
  <em>Home Dashboard • Exercise History • Upload Queue • Settings</em>
</p>

---

## 📱 How It Works

```
┌─────────────────────┐
│  Samsung Health     │ ← User records GPS exercise
│  (GPS Exercise)     │
└──────────┬──────────┘
           │
           │ (Automatic detection every 15 min)
           ▼
┌─────────────────────┐
│  Syncing Ship       │ ← WorkManager background worker
│  - Detect changes   │ ← ExerciseChangeDetector
│  - Generate GPX     │ ← GPX with heart rate data
│  - Queue upload     │ ← Room database queue
└──────────┬──────────┘
           │
           │ (Automatic upload)
           ▼
┌─────────────────────┐
│  Strava             │ ← Exercise appears on Strava
│  (New Activity)     │
└─────────────────────┘
```

### Workflow

1. **Record Exercise**: Use Samsung Health to track a GPS workout (running, cycling, etc.)
2. **Close App**: You don't need to open Syncing Ship
3. **Wait**: Within 15 minutes, the app automatically:
   - Detects the new exercise
   - Generates a GPX file with route and heart rate data
   - Queues it for upload
   - Uploads to Strava
4. **Verify**: Check your Strava feed - the exercise is already there! 🎉

---

## 🚀 Installation & Setup

### Prerequisites

- **Android Device**: Running Android 10 (API 29) or higher
- **Samsung Health**: Installed and configured with at least one exercise
- **Strava Account**: Free or paid account
- **Strava API Credentials**: Required for OAuth authentication

### 1. Get Strava API Credentials

1. Go to https://www.strava.com/settings/api
2. Create a new application:
   - **Application Name**: "Syncing Ship" (or your preferred name)
   - **Category**: "Health"
   - **Website**: Your website (can be placeholder)
   - **Authorization Callback Domain**: `https://redirectmeto.com/syncingship://callback`
3. Note your **Client ID** and **Client Secret**

### 2. Clone & Configure

```bash
# Clone the repository
git clone https://github.com/yourusername/syncing-ship.git
cd syncing-ship

# Create local.properties with your credentials
cat > local.properties << EOF
sdk.dir=/Users/$(whoami)/Library/Android/sdk
strava.client.id=YOUR_CLIENT_ID_HERE
strava.client.secret=YOUR_CLIENT_SECRET_HERE
EOF
```

⚠️ **Never commit local.properties to version control!** It contains sensitive API credentials.

### 3. Build the App

```bash
# Build debug APK
./gradlew assembleDebug

# Install on connected device
./gradlew installDebug
```

The APK will be located at:
```
app/build/outputs/apk/debug/app-debug.apk
```

### 4. First-Time Setup

1. **Launch app** from your device
2. **Grant Samsung Health permissions** when prompted
3. **Connect to Strava**:
   - Tap "Connect Strava" button
   - Sign in to Strava
   - Authorize the app
4. **Enable Auto-Sync**: Toggle the "Auto-Sync" switch (on by default)
5. **Close the app** - it will now work in the background!

---

## 🛠️ Development

### Project Structure


```
syncing-ship/
├── app/
│   ├── build.gradle                         # App dependencies & config
│   ├── libs/
│   │   └── samsung-health-data-api-1.0.0.aar # Samsung Health SDK
│   └── src/main/
│       ├── AndroidManifest.xml              # Permissions & activities
│       ├── java/com/syncingship/app/
│       │   ├── SyncingShipApplication.kt    # Application class
│       │   ├── activity/
│       │   │   ├── HealthMainActivity.kt    # Main dashboard
│       │   │   ├── ExerciseActivity.kt      # Exercise history
│       │   │   ├── QueueActivity.kt         # Upload queue
│       │   │   ├── StravaAuthActivity.kt    # OAuth callback
│       │   │   └── SettingsActivity.kt      # App settings
│       │   ├── adapters/
│       │   │   ├── RecentActivityAdapter.kt # Main feed adapter
│       │   │   ├── ExerciseAdapter.kt       # Exercise list adapter
│       │   │   └── QueueAdapter.kt          # Queue list adapter
│       │   ├── api/
│       │   │   ├── StravaApiService.kt      # Retrofit API interface
│       │   │   ├── StravaApiClient.kt       # OkHttp client
│       │   │   └── StravaConfig.kt          # API configuration
│       │   ├── database/
│       │   │   ├── UploadQueueDatabase.kt   # Room database
│       │   │   ├── UploadQueueDao.kt        # Database queries
│       │   │   ├── UploadQueueEntity.kt     # Upload queue model
│       │   │   └── Converters.kt            # Type converters
│       │   ├── model/
│       │   │   ├── Exercise.kt              # Exercise data model
│       │   │   ├── StravaTokenResponse.kt   # OAuth token model
│       │   │   └── StravaUploadResponse.kt  # Upload response model
│       │   ├── repository/
│       │   │   └── ExerciseRepository.kt    # Data access layer
│       │   ├── utils/
│       │   │   ├── StravaAuthManager.kt     # Token management
│       │   │   ├── StravaUploader.kt        # Upload logic
│       │   │   ├── ExerciseChangeDetector.kt # New exercise detection
│       │   │   ├── GpxGenerator.kt          # GPX file generation
│       │   │   ├── FileLogger.kt            # Persistent logging
│       │   │   └── NotificationHelper.kt    # Sync notifications
│       │   ├── viewmodel/
│       │   │   ├── HealthMainViewModel.kt   # Main screen logic
│       │   │   ├── ExerciseViewModel.kt     # Exercise screen logic
│       │   │   └── UploadQueueViewModel.kt  # Queue screen logic
│       │   └── workers/
│       │       └── SyncWorker.kt            # Background sync worker
│       └── res/
│           ├── drawable/
│           │   ├── ic_launcher_background.xml # Ocean waves
│           │   └── ic_launcher_foreground.xml # Ship icon
│           ├── layout/
│           │   ├── health_main.xml          # Main dashboard UI
│           │   ├── exercise.xml             # Exercise history UI
│           │   ├── activity_queue.xml       # Queue UI
│           │   ├── item_recent_activity.xml # Activity card
│           │   ├── item_exercise.xml        # Exercise list item
│           │   └── item_queue.xml           # Queue list item
│           ├── values/
│           │   ├── colors.xml               # Ocean theme colors
│           │   ├── strings.xml              # App strings
│           │   └── themes.xml               # Material themes
│           └── mipmap-anydpi-v26/           # Adaptive icons
├── docs/                                    # Detailed documentation
│   ├── PROJECT_STATUS.md                    # Current status & roadmap
│   ├── AUTONOMOUS_SYNC_COMPLETE.md          # Background sync guide
│   ├── STRAVA_INTEGRATION_COMPLETE.md       # Strava setup guide
│   ├── API_CREDENTIALS_SECURITY.md          # Security best practices
│   └── ...                                  # More guides
├── build.gradle                             # Project-level config
├── settings.gradle                          # Module configuration
├── gradle.properties                        # Gradle settings
├── local.properties.template                # Template for API keys
└── README.md                                # This file
```

### Key Technologies

| Component | Technology | Purpose |
|-----------|------------|---------|
| **Language** | Kotlin | Modern Android development |
| **Architecture** | MVVM | Separation of concerns |
| **UI Framework** | Material Design 3 | Modern, consistent UI |
| **Database** | Room | Local data persistence |
| **Background Work** | WorkManager | Reliable background sync |
| **Network** | Retrofit + OkHttp | API communication |
| **Dependency Injection** | Manual (ViewModelFactory) | Lifecycle-aware components |
| **Async** | Kotlin Coroutines | Non-blocking operations |
| **Health Data** | Samsung Health SDK | Exercise data access |
| **Authentication** | OAuth 2.0 | Secure Strava login |

### Build Configuration

```gradle
// app/build.gradle
android {
    compileSdk 34
    
    defaultConfig {
        applicationId "com.syncingship.app"
        minSdk 29        // Android 10+
        targetSdk 33     // Android 13
        versionCode 1
        versionName "2.0"
    }
    
    buildFeatures {
        dataBinding true
        viewBinding true
        buildConfig true
    }
}

dependencies {
    // Core Android
    implementation 'androidx.core:core-ktx:1.10.1'
    implementation 'androidx.appcompat:appcompat:1.6.1'
    implementation 'com.google.android.material:material:1.9.0'
    
    // Architecture Components
    implementation 'androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0'
    implementation 'androidx.lifecycle:lifecycle-livedata-ktx:2.7.0'
    
    // Background Work
    implementation 'androidx.work:work-runtime-ktx:2.9.0'
    
    // Database
    implementation 'androidx.room:room-runtime:2.6.1'
    implementation 'androidx.room:room-ktx:2.6.1'
    kapt 'androidx.room:room-compiler:2.6.1'
    
    // Network
    implementation 'com.squareup.retrofit2:retrofit:2.9.0'
    implementation 'com.squareup.retrofit2:converter-gson:2.9.0'
    implementation 'com.squareup.okhttp3:okhttp:4.11.0'
    implementation 'com.squareup.okhttp3:logging-interceptor:4.11.0'
    
    // Samsung Health SDK
    implementation files('libs/samsung-health-data-api-1.0.0.aar')
}
```

### Development Commands

```bash
# Clean build artifacts
./gradlew clean

# Build debug APK
./gradlew assembleDebug

# Build release APK (requires signing config)
./gradlew assembleRelease

# Install on connected device
./gradlew installDebug

# Run all checks (lint, tests, etc.)
./gradlew check

# View build variants
./gradlew tasks
```

---

## 📲 Device Management

### ADB Commands

```bash
# List connected devices
adb devices

# Install APK manually
adb install app/build/outputs/apk/debug/app-debug.apk

# Uninstall app
adb uninstall com.syncingship.app

# Launch app
adb shell am start -n com.syncingship.app/.activity.HealthMainActivity

# Force background sync (for testing)
adb shell cmd jobscheduler run -f com.syncingship.app 0

# View app logs
adb logcat | grep -i "SyncWorker\|StravaUploader\|ExerciseChangeDetector"

# Check if app is installed
adb shell pm list packages | grep syncingship

# Clear app data (reset to fresh state)
adb shell pm clear com.syncingship.app

# Grant notification permission (Android 13+)
adb shell pm grant com.syncingship.app android.permission.POST_NOTIFICATIONS
```

### Monitoring Background Sync

```bash
# View WorkManager jobs
adb shell dumpsys jobscheduler | grep com.syncingship.app

# Monitor file logs (app writes to Downloads)
adb shell ls -la /storage/emulated/0/Download/SyncingShip/

# Pull log file to computer
adb pull /storage/emulated/0/Download/SyncingShip/app_log.txt
```

---

## 🐛 Troubleshooting

### Common Issues

#### 1. "Samsung Health not connected"
**Solution:**
- Open Samsung Health app
- Grant all requested permissions in Syncing Ship
- Restart both apps

#### 2. "Strava authentication failed"
**Solution:**
- Check that API credentials in `local.properties` are correct
- Verify redirect URI is set to `syncingship` in Strava API settings
- Clear app data and re-authenticate

#### 3. "Exercises not syncing automatically"
**Solution:**
```bash
# Check if WorkManager is scheduled
adb shell dumpsys jobscheduler | grep com.syncingship.app

# Force immediate sync
adb shell cmd jobscheduler run -f com.syncingship.app 0

# Check logs for errors
adb logcat | grep -i "SyncWorker"
```

#### 4. "Upload failed - GPS data missing"
**Reason:** Only GPS-tracked exercises are supported
**Solution:**
- Ensure exercise was recorded with GPS in Samsung Health
- Check exercise has route data (latitude/longitude points)

#### 5. Battery optimization blocking sync
**Solution:**
- Go to Settings → Apps → Syncing Ship → Battery
- Select "Unrestricted" battery usage
- This allows background sync to run reliably

### Debug Mode

Enable detailed logging:
1. Open app settings
2. Tap "View Logs"
3. Logs are saved to: `/storage/emulated/0/Download/SyncingShip/app_log.txt`

---

## 🎨 Customization

### Theme Colors

The app uses an ocean-themed color palette inspired by ships and the sea:

```xml
<!-- res/values/colors.xml -->
<color name="ocean_blue_light">#FF2196F3</color>  <!-- Light ocean blue -->
<color name="ocean_blue">#FF1976D2</color>         <!-- Primary ocean blue -->
<color name="ocean_blue_dark">#FF1565C0</color>    <!-- Dark ocean blue -->
<color name="ship_white">#FFFFFFFF</color>         <!-- Ship white -->
<color name="sail_cream">#FFF8F9FA</color>         <!-- Sail cream -->
<color name="rope_brown">#FF8D6E63</color>         <!-- Rope brown accent -->
```

### Sync Frequency

Change background sync interval (default: 15 minutes):

```kotlin
// SyncingShipApplication.kt
private fun scheduleSyncWorker() {
    val syncRequest = PeriodicWorkRequestBuilder<SyncWorker>(
        30, TimeUnit.MINUTES  // Change to desired interval
    )
    // ...
}
```

⚠️ **Note:** Android enforces a minimum interval of 15 minutes for periodic work.

### Exercise Type Mapping

Customize how Samsung Health activities map to Strava:

```kotlin
// StravaUploader.kt
private fun mapExerciseTypeToStravaActivityType(exerciseType: String): String {
    return when (exerciseType) {
        "com.samsung.health.exercise.running" -> "Run"
        "com.samsung.health.exercise.cycling" -> "Ride"
        "com.samsung.health.exercise.swimming" -> "Swim"
        // Add custom mappings here
        else -> "Workout"
    }
}
```

---

## 📊 Architecture Deep Dive

### MVVM Pattern

```
┌──────────────┐
│     View     │ (Activity/Fragment)
│  - UI Logic │
└──────┬───────┘
       │ observes
       ▼
┌──────────────┐
│  ViewModel   │
│  - UI State  │
│  - Business  │
└──────┬───────┘
       │ uses
       ▼
┌──────────────┐
│ Repository   │
│ - Data Logic │
└──────┬───────┘
       │ accesses
       ▼
┌──────────────┬──────────────┬──────────────┐
│ Room DB      │ Samsung SDK  │ Strava API   │
└──────────────┴──────────────┴──────────────┘
```

### Background Sync Flow

```kotlin
// 1. WorkManager schedules periodic work
WorkManager.getInstance(context).enqueueUniquePeriodicWork(
    "sync_worker",
    ExistingPeriodicWorkPolicy.KEEP,
    syncRequest
)

// 2. SyncWorker executes every 15 minutes
class SyncWorker : CoroutineWorker() {
    override suspend fun doWork(): Result {
        // Step 1: Detect new exercises
        val newCount = changeDetector.detectAndQueueNewExercises()
        
        // Step 2: Upload pending exercises
        val pendingUploads = dao.getPendingUploads(limit = 20)
        for (upload in pendingUploads) {
            stravaUploader.uploadExercise(exercise, upload.id)
        }
    }
}

// 3. ExerciseChangeDetector finds new exercises
fun detectAndQueueNewExercises(): Int {
    val lastSyncTime = getLastSyncTime()
    val newExercises = repository.getExercisesSince(lastSyncTime)
    newExercises.forEach { queueForUpload(it) }
}

// 4. StravaUploader sends to Strava
suspend fun uploadExercise(exercise: Exercise, queueId: Long) {
    val gpxFile = gpxGenerator.generateGpx(exercise)
    val response = stravaApiService.uploadActivity(gpxFile)
    dao.updateStatus(queueId, UploadStatus.SUCCESS)
}
```

---

## 🔐 Security & Privacy

### Data Security

- **API Credentials**: Stored in `local.properties` (never committed to Git)
- **OAuth Tokens**: Encrypted SharedPreferences
- **Local Data**: Room database (SQLite) with device encryption
- **Network**: HTTPS only for all API calls

### Permissions Required

```xml
<!-- Samsung Health access -->
<uses-permission android:name="com.samsung.android.providers.health.permission.READ" />
<uses-permission android:name="com.samsung.android.providers.health.permission.WRITE" />

<!-- Internet for Strava API -->
<uses-permission android:name="android.permission.INTERNET" />

<!-- GPX file export (Android 9 and below) -->
<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" />

<!-- Notifications (Android 13+) -->
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

### What Data is Synced?

**Synced to Strava:**
- Exercise type, date, and time
- Duration and distance
- GPS route (latitude, longitude, elevation)
- Heart rate data (embedded in GPX)
- Calories burned

**NOT Synced:**
- Personal information
- Other health data (sleep, nutrition, etc.)
- Historical data before app installation
- Exercises without GPS data

---

## 📄 Version Control

### Git Setup

```bash
# Initialize repository
git init
git add .
git commit -m "Initial commit: Syncing Ship v2.0"

# Create .gitignore (already included)
# Ensures local.properties and build artifacts are excluded
```

### Important: After Cloning

```bash
# 1. Clone the repo
git clone https://github.com/yourusername/syncing-ship.git
cd syncing-ship

# 2. Create local.properties (REQUIRED)
cat > local.properties << EOF
sdk.dir=/Users/$(whoami)/Library/Android/sdk
strava.client.id=YOUR_CLIENT_ID
strava.client.secret=YOUR_CLIENT_SECRET
EOF

# 3. Build the app
./gradlew assembleDebug
```

### Files Tracked by Git

✅ **Included:**
- Source code (`app/src/`)
- Build scripts (`build.gradle`, `settings.gradle`)
- Resources (layouts, drawables, strings)
- Documentation (`README.md`, `docs/`)
- Gradle wrapper (`gradlew`, `gradle/`)
- `.gitignore`, `local.properties.template`

❌ **Excluded:**
- `local.properties` (contains API secrets)
- `build/`, `.gradle/` (generated files)
- `.idea/`, `*.iml` (IDE configuration)
- `*.apk`, `*.aab` (compiled apps)

---

## 🗺️ Roadmap

### Current Version: 2.0 ✅

- [x] Strava OAuth integration
- [x] Manual exercise upload
- [x] GPX generation with heart rate
- [x] Background sync every 15 minutes
- [x] Upload queue with retry logic
- [x] Activity muting
- [x] Dark mode support
- [x] Persistent file logging

### Future Enhancements 🚧

#### v2.1 - User Customization
- [ ] Configurable sync interval
- [ ] Custom activity type mappings
- [ ] Exclude specific exercise types
- [ ] Sync only on WiFi option

#### v2.2 - Analytics
- [ ] Sync statistics dashboard
- [ ] Upload success rate charts
- [ ] Data usage tracking
- [ ] Weekly/monthly summary

#### v3.0 - Advanced Features
- [ ] Multi-platform support (Garmin, Google Fit)
- [ ] Bi-directional sync (Strava → Samsung Health)
- [ ] Duplicate detection
- [ ] Batch GPX export
- [ ] Cloud backup of queue

See `docs/FUTURE_ROADMAP.md` for detailed feature plans.

---

## 📚 Documentation

Detailed guides available in `docs/`:

- **PROJECT_STATUS.md** - Current implementation status and roadmap
- **AUTONOMOUS_SYNC_COMPLETE.md** - How background sync works
- **STRAVA_INTEGRATION_COMPLETE.md** - Strava API setup guide
- **API_CREDENTIALS_SECURITY.md** - Security best practices
- **GPX_EXPORT_IMPLEMENTATION.md** - GPX file format details
- **ACTIVITY_MUTING_FEATURE.md** - How to exclude exercises
- **BACKGROUND_SYNC_TEST_GUIDE.md** - Testing background sync
- **INSTALLATION_COMPLETE.md** - Step-by-step installation

---

## 🧪 Testing

### Manual Testing

1. **First Sync Test:**
   ```bash
   # Record a GPS exercise in Samsung Health
   # Open Syncing Ship
   # Tap "Sync Now"
   # Verify exercise appears in queue
   # Check Strava for uploaded activity
   ```

2. **Background Sync Test:**
   ```bash
   # Record GPS exercise in Samsung Health
   # DON'T open Syncing Ship
   # Wait 15 minutes (or force with ADB)
   adb shell cmd jobscheduler run -f com.syncingship.app 0
   # Check Strava for uploaded activity
   ```

3. **Retry Logic Test:**
   ```bash
   # Disable internet on device
   # Record exercise and trigger sync
   # Verify "Failed" status in queue
   # Re-enable internet
   # Verify automatic retry and success
   ```

### Automated Testing (Future)

```bash
# Run unit tests
./gradlew test

# Run instrumented tests
./gradlew connectedAndroidTest

# Generate test coverage report
./gradlew jacocoTestReport
```

---

## 🤝 Contributing

This is currently a personal project, but contributions are welcome!

### How to Contribute

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

### Code Style

- Follow [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html)
- Use meaningful variable and function names
- Add comments for complex logic
- Update documentation for new features

---

## 📄 License

This project is for **educational and personal use**.

**Important Notes:**
- Complies with Strava API Terms of Service
- Complies with Samsung Health SDK Terms
- Not affiliated with Strava or Samsung
- Use at your own risk

---

## 🙏 Acknowledgments

- **Samsung Health SDK** - For providing exercise data access
- **Strava API** - For enabling activity uploads
- **Android Jetpack** - For modern architecture components
- **Material Design** - For UI/UX guidelines

---

## 📞 Support

### Issues

Found a bug? [Open an issue](https://github.com/yourusername/syncings-ship/issues)

### FAQ

**Q: Why only GPS exercises?**  
A: Strava requires GPS route data for most activity types. Exercises without GPS (like gym workouts) can't be uploaded with full details.

**Q: Can I sync historical data?**  
A: Currently, only new exercises recorded after app installation are synced. Historical sync is planned for v3.0.

**Q: Does this drain battery?**  
A: Minimal impact. WorkManager runs every 15 minutes for ~2-5 seconds. Battery optimization is respected.

**Q: Is my data safe?**  
A: Yes. All data stays on your device. Only GPS exercise data is sent to Strava via their official API.

---

## 📊 Stats

![Lines of Code](https://img.shields.io/badge/lines%20of%20code-~8000-blue)
![Kotlin](https://img.shields.io/badge/Kotlin-100%25-purple)
![Build Status](https://img.shields.io/badge/build-passing-brightgreen)

---

**Made with ❤️ for runners, cyclists, and fitness enthusiasts**

*Ship icon inspired by the Strava sync workflow - smooth sailing from Samsung Health to Strava!* ⚓🚢

# Syncing Ship Android App

A simple Android application built with Kotlin that displays "Hello World" with a custom ship-themed interface and icon.

## 📱 App Details

- **Package Name**: `com.syncingship.app`
- **App Name**: Syncing Ship
- **Language**: Kotlin
- **Min SDK**: 29 (Android 10)
- **Target SDK**: 33 (Android 13)
- **Build System**: Gradle 8.0 (LTS)

## 🎨 Features

- **Custom XML/SVG App Icon**: No PNG files used - all icons are vector-based
  - Ocean blue background with wave patterns
  - Ship design with sync arrows on the sail
  - Adaptive icon support with monochrome variant
- **Ocean Theme**: Blue color scheme inspired by ships and the sea
- **Light Theme Only**: No dark theme support (as requested)
- **Material Design**: Uses Material Components with custom theming

## 🏗️ Project Structure

```
syncing-ship/
├── app/
│   ├── build.gradle                    # App-level build configuration
│   └── src/main/
│       ├── AndroidManifest.xml         # App manifest
│       ├── java/com/syncingship/app/
│       │   └── MainActivity.kt         # Main activity (displays Hello World)
│       └── res/
│           ├── drawable/
│           │   ├── ic_launcher_background.xml  # Ocean waves background
│           │   └── ic_launcher_foreground.xml  # Ship with sync arrows
│           ├── layout/
│           │   └── activity_main.xml           # Main layout (Hello World)
│           ├── mipmap-anydpi-v26/
│           │   ├── ic_launcher.xml             # Adaptive icon
│           │   └── ic_launcher_round.xml       # Round adaptive icon
│           ├── values/
│           │   ├── colors.xml                  # Ocean/ship themed colors
│           │   ├── strings.xml                 # App strings
│           │   └── themes.xml                  # Light theme only
│           └── xml/
│               ├── backup_rules.xml            # Backup configuration
│               └── data_extraction_rules.xml   # Data extraction rules
├── build.gradle                        # Project-level build configuration
├── settings.gradle                     # Project settings
├── gradle.properties                   # Gradle properties
├── local.properties                    # Local SDK path
└── gradlew                            # Gradle wrapper script
```

## 🛠️ Prerequisites

- **Android SDK**: Installed at `/Users/hchachra2/Library/Android/sdk`
- **Java**: Version 19+ (tested with Java 19.0.1)
- **Android Device**: With USB debugging enabled
- **ADB**: Android Debug Bridge for device communication

## 🚀 Building and Running

### 1. Build the App
```bash
cd /Users/hchachra2/Documents/Codebase/android/syncing-ship
./gradlew assembleDebug
```

### 2. Connect Android Device
- Enable **Developer Options**: Go to Settings > About phone > Tap "Build number" 7 times
- Enable **USB Debugging**: Settings > Developer options > USB debugging
- Connect device via USB cable
- Allow USB debugging when prompted

### 3. Verify Device Connection
```bash
adb devices
```
Should show your device as `device` (not `unauthorized`)

### 4. Install on Device
```bash
./gradlew installDebug
```

### 5. Launch the App
```bash
adb shell am start -n com.syncingship.app/.MainActivity
```

## 🔧 Development Commands

### Build Commands
```bash
# Clean build
./gradlew clean

# Build debug APK
./gradlew assembleDebug

# Build release APK
./gradlew assembleRelease

# Install debug version
./gradlew installDebug

# Run all tasks
./gradlew build
```

### Device Management
```bash
# List connected devices
adb devices

# Install APK manually
adb install app/build/outputs/apk/debug/app-debug.apk

# Uninstall app
adb uninstall com.syncingship.app

# Launch app
adb shell am start -n com.syncingship.app/.MainActivity

# View app logs
adb logcat | grep -i syncingship

# Check installed packages
adb shell pm list packages | grep syncingship
```

## 🎨 Customization

### Colors (res/values/colors.xml)
- `ocean_blue_light`: #FF2196F3 - Light ocean blue
- `ocean_blue`: #FF1976D2 - Primary ocean blue
- `ocean_blue_dark`: #FF1565C0 - Dark ocean blue
- `ship_white`: #FFFFFFFF - Ship white
- `sail_cream`: #FFF8F9FA - Sail cream color
- `rope_brown`: #FF8D6E63 - Rope brown accent

### App Icon Components
- **Background**: Ocean waves with gradient blue colors
- **Foreground**: Ship with mast, sail, and sync arrows
- **Monochrome**: Ship silhouette for themed icons

## 📋 Technical Specifications

### Dependencies
```gradle
implementation 'androidx.core:core-ktx:1.10.1'
implementation 'androidx.appcompat:appcompat:1.6.1'
implementation 'com.google.android.material:material:1.9.0'
implementation 'androidx.constraintlayout:constraintlayout:2.1.4'
```

### Build Configuration
- **Compile SDK**: 33
- **Min SDK**: 29 (Android 10+)
- **Target SDK**: 33 (Android 13)
- **Java Compatibility**: 1.8
- **Kotlin JVM Target**: 1.8

### App Permissions
- No special permissions required
- Standard Android app permissions only

## 🚫 Design Decisions

### No Dark Theme Support
The app intentionally does not support dark theme:
- Uses `Theme.MaterialComponents.Light.DarkActionBar` as base
- `android:forceDarkAllowed="false"` explicitly disables dark mode
- No `values-night` directory created

### XML/SVG Icons Only
- No PNG files used for app icons
- All icons are vector drawables (XML/SVG)
- Scalable and crisp on all screen densities
- Smaller APK size

## 📱 What the App Does

1. **Displays "Hello World"** in large, bold text centered on screen
2. **Uses ocean-themed colors** throughout the interface
3. **Shows custom ship icon** in the app launcher with sync arrows
4. **Provides clean Material Design** interface
5. **Maintains light theme** regardless of system settings

## 🐛 Troubleshooting

### Build Issues
- Ensure Android SDK path is correct in `local.properties`
- Check Java version compatibility
- Run `./gradlew clean` before rebuilding

### Device Connection Issues
- Verify USB debugging is enabled
- Try different USB cable/port
- Revoke and re-authorize USB debugging
- Restart ADB daemon: `adb kill-server && adb start-server`

### Installation Issues
- Ensure device has enough storage space
- Check if app is already installed (uninstall first)
- Verify device architecture compatibility

## 🗂️ Version Control

### Git Repository Setup
The project uses Git for version control with a comprehensive `.gitignore` file that excludes:
- Build artifacts (`build/`, `*.apk`, `*.aab`)
- Local configuration (`local.properties`)
- IDE files (`.idea/`, `*.iml`)
- System files (`.DS_Store`)
- Gradle cache (`.gradle/`)

### Important Git Commands
```bash
# Clone repository (when shared)
git clone <repository-url>

# Create local.properties file after cloning
echo "sdk.dir=/Users/$(whoami)/Library/Android/sdk" > local.properties

# View commit history
git log --oneline

# Check status
git status

# Add changes
git add .

# Commit changes
git commit -m "Your commit message"

# Create new branch for features
git checkout -b feature/your-feature-name
```

### Files Tracked by Git
✅ **Included in version control:**
- Source code (`app/src/`)
- Build configurations (`build.gradle`, `gradle.properties`)
- App resources (layouts, drawables, values)
- Documentation (`README.md`)
- Gradle wrapper (`gradlew`, `gradle/`)
- Project configuration (`.gitignore`, `settings.gradle`)

❌ **Excluded from version control:**
- `local.properties` (contains local SDK paths)
- `build/` directories (generated files)
- `.gradle/` cache
- IDE configuration files
- APK/AAB files

## 📄 License

This project is for educational/development purposes.

## 🔄 Version History

- **v1.0** (Initial Release)
  - Basic "Hello World" functionality
  - Custom ship-themed app icon
  - Ocean blue color scheme
  - Light theme only support
  - Kotlin implementation

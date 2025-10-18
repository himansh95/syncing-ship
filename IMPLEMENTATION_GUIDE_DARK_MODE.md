# Dark Mode Implementation Guide

## Overview
Implement system-wide dark theme support with automatic system preference detection, manual toggle in settings, and proper handling of all UI components, colors, and assets.

---

## Design Goals

1. **System Integration:** Follow Android system dark mode preference
2. **Manual Override:** Allow users to choose Light/Dark/System
3. **Consistency:** All screens and components support dark theme
4. **Performance:** Smooth theme switching without lag
5. **Accessibility:** Maintain proper contrast ratios

---

## Dark Mode Color Palette

### Light Theme (Existing)
```
Background: #FFFFFF
Surface: #F7F7F8
Text Primary: #242428
Text Secondary: #6D6D78
Text Tertiary: #A0A0A8
Divider: #E5E5E8
Primary: #FC4C02 (Strava Orange)
```

### Dark Theme (New)
```
Background: #121212
Surface: #1E1E1E
Surface Elevated: #2C2C2C
Text Primary: #FFFFFF
Text Secondary: #B3B3B3
Text Tertiary: #808080
Divider: #2C2C2C
Primary: #FF6B35 (Lighter Orange for dark bg)
```

---

## Step 1: Create Night Color Resources

### File: `app/src/main/res/values-night/colors.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <!-- Background Colors (Dark) -->
    <color name="background">#121212</color>
    <color name="surface">#1E1E1E</color>
    <color name="surface_elevated">#2C2C2C</color>
    
    <!-- Text Colors (Dark) -->
    <color name="text_primary">#FFFFFF</color>
    <color name="text_secondary">#B3B3B3</color>
    <color name="text_tertiary">#808080</color>
    
    <!-- Divider (Dark) -->
    <color name="divider">#2C2C2C</color>
    
    <!-- Primary - Lighter orange for better visibility on dark bg -->
    <color name="strava_orange">#FF6B35</color>
    <color name="strava_orange_dark">#FC4C02</color>
    <color name="strava_orange_light">#FF8C5A</color>
    <color name="strava_orange_transparent">#40FF6B35</color>
    
    <!-- Accent Colors (Same as light theme) -->
    <color name="success_green">#4CAF50</color>
    <color name="error_red">#F44336</color>
    <color name="warning_amber">#FF9800</color>
    <color name="info_blue">#2196F3</color>
    
    <!-- Exercise Type Colors (Adjusted for dark theme) -->
    <color name="running">#FF6B35</color>
    <color name="cycling">#26C6DA</color>
    <color name="swimming">#5C6BC0</color>
    <color name="gym">#AB47BC</color>
    <color name="yoga">#9CCC65</color>
    <color name="hiking">#8D6E63</color>
</resources>
```

---

## Step 2: Create Dark Theme in themes.xml

### File: `app/src/main/res/values-night/themes.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.SyncingShip" parent="Theme.Material3.Dark.NoActionBar">
        <!-- Primary colors -->
        <item name="colorPrimary">@color/strava_orange</item>
        <item name="colorPrimaryVariant">@color/strava_orange_dark</item>
        <item name="colorOnPrimary">@android:color/black</item>
        
        <!-- Secondary colors -->
        <item name="colorSecondary">@color/strava_orange</item>
        <item name="colorSecondaryVariant">@color/strava_orange_dark</item>
        <item name="colorOnSecondary">@android:color/black</item>
        
        <!-- Background colors -->
        <item name="android:colorBackground">@color/background</item>
        <item name="colorSurface">@color/surface</item>
        <item name="colorOnBackground">@color/text_primary</item>
        <item name="colorOnSurface">@color/text_primary</item>
        
        <!-- Status bar -->
        <item name="android:statusBarColor">@color/background</item>
        <item name="android:windowLightStatusBar">false</item>
        
        <!-- Navigation bar -->
        <item name="android:navigationBarColor">@color/background</item>
        <item name="android:windowLightNavigationBar">false</item>
        
        <!-- Material components -->
        <item name="materialCardViewStyle">@style/Widget.SyncingShip.CardView.Dark</item>
        
        <!-- Elevation overlay (important for dark theme) -->
        <item name="elevationOverlayEnabled">true</item>
        <item name="elevationOverlayColor">?attr/colorOnSurface</item>
        
        <!-- Window background -->
        <item name="android:windowBackground">@color/background</item>
    </style>
    
    <!-- Dark CardView Style -->
    <style name="Widget.SyncingShip.CardView.Dark" parent="Widget.Material3.CardView.Elevated">
        <item name="cardCornerRadius">16dp</item>
        <item name="cardElevation">4dp</item>
        <item name="contentPadding">16dp</item>
        <item name="cardBackgroundColor">@color/surface_elevated</item>
    </style>
</resources>
```

---

## Step 3: Create Theme Settings Manager

### File: `app/src/main/java/com/syncingship/app/utils/ThemeManager.kt`

```kotlin
package com.syncingship.app.utils

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate

class ThemeManager(context: Context) {
    
    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )
    
    enum class ThemeMode {
        LIGHT,
        DARK,
        SYSTEM
    }
    
    var themeMode: ThemeMode
        get() {
            val mode = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
            return ThemeMode.valueOf(mode ?: ThemeMode.SYSTEM.name)
        }
        set(value) {
            prefs.edit().putString(KEY_THEME_MODE, value.name).apply()
            applyTheme(value)
        }
    
    fun applyTheme(mode: ThemeMode = themeMode) {
        when (mode) {
            ThemeMode.LIGHT -> {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }
            ThemeMode.DARK -> {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            }
            ThemeMode.SYSTEM -> {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
            }
        }
    }
    
    fun isDarkMode(context: Context): Boolean {
        return when (themeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM -> {
                val currentNightMode = context.resources.configuration.uiMode and
                        android.content.res.Configuration.UI_MODE_NIGHT_MASK
                currentNightMode == android.content.res.Configuration.UI_MODE_NIGHT_YES
            }
        }
    }
    
    companion object {
        private const val PREFS_NAME = "theme_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
    }
}
```

---

## Step 4: Initialize Theme in Application Class

### File: `app/src/main/java/com/syncingship/app/SyncingShipApplication.kt`

```kotlin
package com.syncingship.app

import android.app.Application
import com.syncingship.app.utils.ThemeManager
import com.syncingship.app.workers.SyncWorker
import com.syncingship.app.utils.SyncSettings

class SyncingShipApplication : Application() {
    
    lateinit var themeManager: ThemeManager
        private set
    
    override fun onCreate() {
        super.onCreate()
        
        // Initialize theme manager
        themeManager = ThemeManager(this)
        
        // Apply saved theme preference
        themeManager.applyTheme()
        
        // Initialize WorkManager sync if enabled
        val syncSettings = SyncSettings(this)
        if (syncSettings.isAutoSyncEnabled) {
            SyncWorker.schedule(this)
        }
    }
}
```

---

## Step 5: Create Settings Activity

### File: `app/src/main/java/com/syncingship/app/activity/SettingsActivity.kt`

```kotlin
package com.syncingship.app.activity

import android.os.Bundle
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.syncingship.app.R
import com.syncingship.app.databinding.ActivitySettingsBinding
import com.syncingship.app.utils.ThemeManager

class SettingsActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivitySettingsBinding
    private lateinit var themeManager: ThemeManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // Setup toolbar
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Settings"
        
        // Initialize theme manager
        themeManager = ThemeManager(this)
        
        // Setup UI
        setupThemeSelector()
    }
    
    private fun setupThemeSelector() {
        // Display current theme
        updateThemeText()
        
        // Click listener
        binding.themeLayout.setOnClickListener {
            showThemeDialog()
        }
    }
    
    private fun updateThemeText() {
        val currentTheme = when (themeManager.themeMode) {
            ThemeManager.ThemeMode.LIGHT -> "Light"
            ThemeManager.ThemeMode.DARK -> "Dark"
            ThemeManager.ThemeMode.SYSTEM -> "System Default"
        }
        binding.tvThemeValue.text = currentTheme
    }
    
    private fun showThemeDialog() {
        val themes = arrayOf("Light", "Dark", "System Default")
        val currentThemeIndex = when (themeManager.themeMode) {
            ThemeManager.ThemeMode.LIGHT -> 0
            ThemeManager.ThemeMode.DARK -> 1
            ThemeManager.ThemeMode.SYSTEM -> 2
        }
        
        MaterialAlertDialogBuilder(this)
            .setTitle("Choose Theme")
            .setSingleChoiceItems(themes, currentThemeIndex) { dialog, which ->
                val newTheme = when (which) {
                    0 -> ThemeManager.ThemeMode.LIGHT
                    1 -> ThemeManager.ThemeMode.DARK
                    else -> ThemeManager.ThemeMode.SYSTEM
                }
                
                // Save and apply theme
                themeManager.themeMode = newTheme
                
                // Update UI
                updateThemeText()
                
                // Dismiss dialog
                dialog.dismiss()
                
                // Theme will be applied automatically by ThemeManager
            }
            .show()
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
```

---

## Step 6: Create Settings Layout

### File: `app/src/main/res/layout/activity_settings.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.coordinatorlayout.widget.CoordinatorLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="?attr/android:colorBackground">
    
    <!-- App Bar -->
    <com.google.android.material.appbar.AppBarLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        app:elevation="0dp">
        
        <androidx.appcompat.widget.Toolbar
            android:id="@+id/toolbar"
            android:layout_width="match_parent"
            android:layout_height="?attr/actionBarSize"
            android:background="?attr/colorPrimary"
            app:titleTextColor="?attr/colorOnPrimary" />
    </com.google.android.material.appbar.AppBarLayout>
    
    <!-- Settings Content -->
    <androidx.core.widget.NestedScrollView
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        app:layout_behavior="@string/appbar_scrolling_view_behavior">
        
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="vertical">
            
            <!-- Appearance Section -->
            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:padding="16dp"
                android:text="Appearance"
                android:textColor="?attr/colorPrimary"
                android:textSize="14sp"
                android:textStyle="bold" />
            
            <!-- Theme Selector Card -->
            <com.google.android.material.card.MaterialCardView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginStart="16dp"
                android:layout_marginEnd="16dp"
                android:layout_marginBottom="8dp"
                app:cardCornerRadius="12dp"
                app:cardElevation="2dp"
                app:strokeColor="@color/divider"
                app:strokeWidth="1dp">
                
                <LinearLayout
                    android:id="@+id/themeLayout"
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="horizontal"
                    android:padding="16dp"
                    android:gravity="center_vertical"
                    android:background="?attr/selectableItemBackground">
                    
                    <ImageView
                        android:layout_width="24dp"
                        android:layout_height="24dp"
                        android:src="@drawable/ic_theme"
                        android:tint="?attr/colorPrimary" />
                    
                    <LinearLayout
                        android:layout_width="0dp"
                        android:layout_height="wrap_content"
                        android:layout_weight="1"
                        android:layout_marginStart="16dp"
                        android:orientation="vertical">
                        
                        <TextView
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="Theme"
                            android:textColor="?attr/colorOnSurface"
                            android:textSize="16sp"
                            android:textStyle="bold" />
                        
                        <TextView
                            android:id="@+id/tvThemeValue"
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:layout_marginTop="4dp"
                            android:text="System Default"
                            android:textColor="@color/text_secondary"
                            android:textSize="14sp" />
                    </LinearLayout>
                    
                    <ImageView
                        android:layout_width="24dp"
                        android:layout_height="24dp"
                        android:src="@drawable/ic_chevron_right"
                        android:tint="@color/text_tertiary" />
                </LinearLayout>
            </com.google.android.material.card.MaterialCardView>
            
            <!-- Sync Section -->
            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="16dp"
                android:padding="16dp"
                android:text="Sync"
                android:textColor="?attr/colorPrimary"
                android:textSize="14sp"
                android:textStyle="bold" />
            
            <!-- Auto-Sync Card -->
            <com.google.android.material.card.MaterialCardView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginStart="16dp"
                android:layout_marginEnd="16dp"
                android:layout_marginBottom="8dp"
                app:cardCornerRadius="12dp"
                app:cardElevation="2dp"
                app:strokeColor="@color/divider"
                app:strokeWidth="1dp">
                
                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="horizontal"
                    android:padding="16dp"
                    android:gravity="center_vertical">
                    
                    <ImageView
                        android:layout_width="24dp"
                        android:layout_height="24dp"
                        android:src="@drawable/ic_sync"
                        android:tint="?attr/colorPrimary" />
                    
                    <LinearLayout
                        android:layout_width="0dp"
                        android:layout_height="wrap_content"
                        android:layout_weight="1"
                        android:layout_marginStart="16dp"
                        android:orientation="vertical">
                        
                        <TextView
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="Auto-upload to Strava"
                            android:textColor="?attr/colorOnSurface"
                            android:textSize="16sp"
                            android:textStyle="bold" />
                        
                        <TextView
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:layout_marginTop="4dp"
                            android:text="Automatically upload workouts"
                            android:textColor="@color/text_secondary"
                            android:textSize="14sp" />
                    </LinearLayout>
                    
                    <androidx.appcompat.widget.SwitchCompat
                        android:id="@+id/switchAutoSync"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content" />
                </LinearLayout>
            </com.google.android.material.card.MaterialCardView>
            
            <!-- About Section -->
            <TextView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="16dp"
                android:padding="16dp"
                android:text="About"
                android:textColor="?attr/colorPrimary"
                android:textSize="14sp"
                android:textStyle="bold" />
            
            <!-- Version Card -->
            <com.google.android.material.card.MaterialCardView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginStart="16dp"
                android:layout_marginEnd="16dp"
                android:layout_marginBottom="16dp"
                app:cardCornerRadius="12dp"
                app:cardElevation="2dp"
                app:strokeColor="@color/divider"
                app:strokeWidth="1dp">
                
                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="vertical"
                    android:padding="16dp">
                    
                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:orientation="horizontal"
                        android:gravity="center_vertical">
                        
                        <ImageView
                            android:layout_width="24dp"
                            android:layout_height="24dp"
                            android:src="@drawable/ic_info"
                            android:tint="?attr/colorPrimary" />
                        
                        <TextView
                            android:layout_width="0dp"
                            android:layout_height="wrap_content"
                            android:layout_weight="1"
                            android:layout_marginStart="16dp"
                            android:text="Version"
                            android:textColor="?attr/colorOnSurface"
                            android:textSize="16sp"
                            android:textStyle="bold" />
                        
                        <TextView
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="2.0.0"
                            android:textColor="@color/text_secondary"
                            android:textSize="14sp" />
                    </LinearLayout>
                </LinearLayout>
            </com.google.android.material.card.MaterialCardView>
        </LinearLayout>
    </androidx.core.widget.NestedScrollView>
</androidx.coordinatorlayout.widget.CoordinatorLayout>
```

---

## Step 7: Handle Dynamic Theme in Activities

### Update All Activities to Support Theme Changes

Add this to each activity's `onCreate()`:

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    // Apply theme before super.onCreate()
    val themeManager = ThemeManager(this)
    themeManager.applyTheme()
    
    super.onCreate(savedInstanceState)
    // ...rest of onCreate
}
```

---

## Step 8: Update Drawable Icons for Dark Theme

### File: `app/src/main/res/drawable-night/ic_strava_logo.xml`

Create dark theme versions of icons that need different colors:

```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#FF6B35"
        android:pathData="M12,2L2,22h8l2,-4l2,4h8L12,2z" />
</vector>
```

---

## Step 9: Update Image Resources

For image assets (logos, illustrations), create two versions:

```
app/src/main/res/
├── drawable/
│   └── splash_logo.png (light theme)
└── drawable-night/
    └── splash_logo.png (dark theme)
```

---

## Step 10: Handle WebView Dark Mode

If you have any WebViews (for OAuth, etc.):

```kotlin
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
    val isDarkMode = themeManager.isDarkMode(this)
    if (isDarkMode) {
        webView.settings.forceDark = WebSettings.FORCE_DARK_ON
    } else {
        webView.settings.forceDark = WebSettings.FORCE_DARK_OFF
    }
}
```

---

## Step 11: Test Dark Mode

### Manual Testing Checklist

- [ ] **Light Theme:**
  - All screens readable
  - Proper contrast
  - Images look good
  
- [ ] **Dark Theme:**
  - All screens readable
  - No bright white elements
  - Proper contrast maintained
  - Icons visible
  
- [ ] **Theme Switching:**
  - Switch from Light → Dark (smooth transition)
  - Switch from Dark → Light (smooth transition)
  - Switch to System (follows system setting)
  
- [ ] **System Theme:**
  - App follows system dark mode toggle
  - Updates immediately when system changes
  
- [ ] **Edge Cases:**
  - Status bar color correct
  - Navigation bar color correct
  - Dialogs use correct theme
  - Notifications use correct colors

### ADB Commands for Testing

```bash
# Force dark mode
adb shell "cmd uimode night yes"

# Force light mode
adb shell "cmd uimode night no"

# Reset to auto
adb shell "cmd uimode night auto"

# Take screenshots
adb shell screencap -p /sdcard/dark_mode_test.png
```

---

## Step 12: Performance Optimization

### Avoid Layout Re-inflation

Use `?attr/` color references instead of `@color/` where possible:

```xml
<!-- Bad - will re-inflate on theme change -->
<TextView
    android:textColor="@color/text_primary" />

<!-- Good - updates dynamically -->
<TextView
    android:textColor="?attr/colorOnSurface" />
```

### Cache Theme-dependent Resources

```kotlin
class ResourceCache(private val context: Context) {
    private var cachedIsDarkMode: Boolean? = null
    private var cachedPrimaryColor: Int? = null
    
    fun getPrimaryColor(): Int {
        val isDarkMode = isDarkMode()
        if (cachedPrimaryColor == null || cachedIsDarkMode != isDarkMode) {
            cachedPrimaryColor = context.getColor(R.color.strava_orange)
            cachedIsDarkMode = isDarkMode
        }
        return cachedPrimaryColor!!
    }
    
    private fun isDarkMode(): Boolean {
        return (context.resources.configuration.uiMode and 
                Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }
}
```

---

## Step 13: Update AndroidManifest.xml

Ensure configuration changes are handled properly:

```xml
<activity
    android:name=".activity.HealthMainActivity"
    android:configChanges="uiMode"
    android:exported="true">
    <!-- This prevents recreation on theme change -->
</activity>
```

---

## Step 14: Add Theme Preview Images

Create preview images for settings:

```
app/src/main/res/
├── drawable/
│   ├── theme_preview_light.png
│   ├── theme_preview_dark.png
│   └── theme_preview_system.png
```

---

## Step 15: Estimated Effort

- **Color Resources:** 2 hours
- **Theme Manager:** 1 hour
- **Settings UI:** 2 hours
- **Apply to All Activities:** 2 hours
- **Update Drawables:** 2 hours
- **Testing:** 3 hours
- **Bug Fixes:** 2 hours

**Total:** ~14 hours

---

## Step 16: Success Criteria

✅ Light and dark themes fully implemented  
✅ Follows system dark mode preference  
✅ Manual theme toggle in settings  
✅ All screens support both themes  
✅ Proper contrast maintained  
✅ Smooth theme switching  
✅ No visual glitches  
✅ Status bar colors correct  

---

## Step 17: Known Issues & Solutions

### Issue 1: White Flash on Theme Change
**Solution:** Use `android:windowBackground` in theme.

### Issue 2: Status Bar Stays Light
**Solution:** Update `android:windowLightStatusBar` in dark theme.

### Issue 3: Dialogs Don't Update
**Solution:** Use `MaterialAlertDialogBuilder` instead of `AlertDialog`.

### Issue 4: Images Too Bright in Dark Mode
**Solution:** Create separate `drawable-night` versions.

---

## Step 18: Accessibility Considerations

### Minimum Contrast Ratios

- **Normal Text:** 4.5:1
- **Large Text:** 3:1
- **UI Components:** 3:1

### Test with Accessibility Scanner

```bash
# Install Accessibility Scanner from Play Store
# Or use ADB
adb shell am start -a android.intent.action.VIEW \
  -d "market://details?id=com.google.android.apps.accessibility.auditor"
```

---

## Step 19: Update Documentation

Add to README.md:

```markdown
## Dark Mode

Syncing Ship supports dark mode with three options:
- **Light:** Always use light theme
- **Dark:** Always use dark theme
- **System Default:** Follow system setting (recommended)

To change theme:
1. Open Settings
2. Tap "Theme"
3. Choose your preference
```

---

## Step 20: Analytics (Optional)

Track theme usage:

```kotlin
// In ThemeManager
fun logThemeChange(mode: ThemeMode) {
    // Firebase Analytics
    val bundle = Bundle().apply {
        putString("theme_mode", mode.name)
    }
    FirebaseAnalytics.getInstance(context).logEvent("theme_changed", bundle)
}
```

---

## Commit Message Template

```bash
git commit -m "feat: Add dark mode support

- Created night color resources
- Implemented ThemeManager for theme switching
- Added Settings screen with theme selector
- Support for Light/Dark/System modes
- Updated all layouts and drawables for dark theme
- Proper status bar and navigation bar colors
- Smooth theme transitions

Closes #XX"
```

---

**Status:** Ready for Implementation  
**Priority:** Medium  
**Dependencies:** None (can be done anytime)  
**Risk:** Low (mostly additive, no breaking changes)  

---

**Last Updated:** 2024

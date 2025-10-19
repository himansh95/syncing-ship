# Modern UI Redesign - Strava-Inspired Implementation Guide

## Overview
Transform the app with a modern, Strava-inspired design featuring Material Design 3, card-based layouts, smooth animations, Strava's signature orange accent (#FC4C02), and route map previews.

---

## Design Goals

1. **Visual Identity:** Strava-inspired orange (#FC4C02) with clean, modern aesthetics
2. **User Experience:** Intuitive navigation, smooth transitions, delightful interactions
3. **Information Hierarchy:** Clear data presentation with stats grids and cards
4. **Performance:** 60fps animations, optimized rendering
5. **Accessibility:** High contrast, readable fonts, proper touch targets

---

## Design Inspiration

### Strava Color Palette

```
Primary Orange: #FC4C02 (Strava's signature)
Dark Orange: #E34402
Light Orange: #FF6B35

Text Primary: #242428
Text Secondary: #6D6D78
Text Tertiary: #A0A0A8

Background: #FFFFFF
Surface: #F7F7F8
Divider: #E5E5E8

Success Green: #4CAF50
Error Red: #F44336
Warning Amber: #FF9800
```

---

## Step 1: Add Material Design 3 Dependencies

### File: `app/build.gradle`

```gradle
dependencies {
    // Material Design 3
    implementation "com.google.android.material:material:1.11.0"
    
    // ViewPager2 for smooth swiping
    implementation "androidx.viewpager2:viewpager2:1.0.0"
    
    // Lottie for animations
    implementation "com.airbnb.android:lottie:6.3.0"
    
    // Coil for image loading (map previews)
    implementation "io.coil-kt:coil:2.5.0"
    
    // ConstraintLayout
    implementation "androidx.constraintlayout:constraintlayout:2.1.4"
    
    // CardView
    implementation "androidx.cardview:cardview:1.0.0"
    
    // Google Maps (for route previews)
    implementation "com.google.android.gms:play-services-maps:18.2.0"
}
```

---

## Step 2: Create Material Design 3 Theme

### File: `app/src/main/res/values/themes.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.SyncingShip" parent="Theme.Material3.Light.NoActionBar">
        <!-- Primary colors (Strava Orange) -->
        <item name="colorPrimary">@color/strava_orange</item>
        <item name="colorPrimaryVariant">@color/strava_orange_dark</item>
        <item name="colorOnPrimary">@android:color/white</item>
        
        <!-- Secondary colors -->
        <item name="colorSecondary">@color/strava_orange</item>
        <item name="colorSecondaryVariant">@color/strava_orange_dark</item>
        <item name="colorOnSecondary">@android:color/white</item>
        
        <!-- Background colors -->
        <item name="android:colorBackground">@color/background</item>
        <item name="colorSurface">@color/surface</item>
        <item name="colorOnBackground">@color/text_primary</item>
        <item name="colorOnSurface">@color/text_primary</item>
        
        <!-- Status bar -->
        <item name="android:statusBarColor">@color/strava_orange</item>
        <item name="android:windowLightStatusBar">false</item>
        
        <!-- Navigation bar -->
        <item name="android:navigationBarColor">@color/background</item>
        <item name="android:windowLightNavigationBar">true</item>
        
        <!-- Material components -->
        <item name="materialCardViewStyle">@style/Widget.SyncingShip.CardView</item>
        <item name="textAppearanceHeadline5">@style/TextAppearance.SyncingShip.Headline5</item>
        <item name="textAppearanceBody1">@style/TextAppearance.SyncingShip.Body1</item>
        
        <!-- Elevation -->
        <item name="elevationOverlayEnabled">true</item>
        
        <!-- Shapes -->
        <item name="shapeAppearanceSmallComponent">@style/ShapeAppearance.SyncingShip.SmallComponent</item>
        <item name="shapeAppearanceMediumComponent">@style/ShapeAppearance.SyncingShip.MediumComponent</item>
    </style>
    
    <!-- CardView Style -->
    <style name="Widget.SyncingShip.CardView" parent="Widget.Material3.CardView.Elevated">
        <item name="cardCornerRadius">16dp</item>
        <item name="cardElevation">4dp</item>
        <item name="contentPadding">16dp</item>
    </style>
    
    <!-- Text Styles -->
    <style name="TextAppearance.SyncingShip.Headline5" parent="TextAppearance.Material3.HeadlineSmall">
        <item name="fontFamily">sans-serif-medium</item>
        <item name="android:textSize">24sp</item>
        <item name="android:textColor">@color/text_primary</item>
    </style>
    
    <style name="TextAppearance.SyncingShip.Body1" parent="TextAppearance.Material3.BodyMedium">
        <item name="fontFamily">sans-serif</item>
        <item name="android:textSize">16sp</item>
        <item name="android:textColor">@color/text_secondary</item>
    </style>
    
    <!-- Shape Styles -->
    <style name="ShapeAppearance.SyncingShip.SmallComponent" parent="ShapeAppearance.Material3.SmallComponent">
        <item name="cornerFamily">rounded</item>
        <item name="cornerSize">8dp</item>
    </style>
    
    <style name="ShapeAppearance.SyncingShip.MediumComponent" parent="ShapeAppearance.Material3.MediumComponent">
        <item name="cornerFamily">rounded</item>
        <item name="cornerSize">16dp</item>
    </style>
</resources>
```

---

## Step 3: Define Color Resources

### File: `app/src/main/res/values/colors.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <!-- Strava Orange Palette -->
    <color name="strava_orange">#FC4C02</color>
    <color name="strava_orange_dark">#E34402</color>
    <color name="strava_orange_light">#FF6B35</color>
    <color name="strava_orange_transparent">#40FC4C02</color>
    
    <!-- Text Colors -->
    <color name="text_primary">#242428</color>
    <color name="text_secondary">#6D6D78</color>
    <color name="text_tertiary">#A0A0A8</color>
    
    <!-- Background Colors -->
    <color name="background">#FFFFFF</color>
    <color name="surface">#F7F7F8</color>
    <color name="divider">#E5E5E8</color>
    
    <!-- Accent Colors -->
    <color name="success_green">#4CAF50</color>
    <color name="error_red">#F44336</color>
    <color name="warning_amber">#FF9800</color>
    <color name="info_blue">#2196F3</color>
    
    <!-- Exercise Type Colors -->
    <color name="running">#FC4C02</color>
    <color name="cycling">#00BCD4</color>
    <color name="swimming">#3F51B5</color>
    <color name="gym">#9C27B0</color>
    <color name="yoga">#8BC34A</color>
    <color name="hiking">#795548</color>
</resources>
```

---

## Step 4: Create Modern Main Dashboard Layout

### File: `app/src/main/res/layout/activity_main_redesign.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.coordinatorlayout.widget.CoordinatorLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    xmlns:tools="http://schemas.android.com/tools"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/background">
    
    <!-- App Bar with Strava Orange -->
    <com.google.android.material.appbar.AppBarLayout
        android:id="@+id/appBarLayout"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:background="@color/strava_orange"
        android:elevation="0dp"
        app:elevation="0dp">
        
        <com.google.android.material.appbar.CollapsingToolbarLayout
            android:layout_width="match_parent"
            android:layout_height="200dp"
            app:layout_scrollFlags="scroll|exitUntilCollapsed"
            app:contentScrim="@color/strava_orange"
            app:expandedTitleMarginStart="16dp"
            app:expandedTitleMarginBottom="16dp"
            app:expandedTitleTextAppearance="@style/TextAppearance.SyncingShip.ExpandedTitle">
            
            <!-- Header Stats -->
            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="match_parent"
                android:orientation="vertical"
                android:padding="16dp"
                android:gravity="bottom"
                app:layout_collapseMode="parallax">
                
                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="My Activities"
                    android:textColor="@android:color/white"
                    android:textSize="32sp"
                    android:textStyle="bold"
                    android:fontFamily="sans-serif-medium" />
                
                <!-- Weekly Stats Grid -->
                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:layout_marginTop="16dp"
                    android:orientation="horizontal">
                    
                    <!-- This Week -->
                    <LinearLayout
                        android:layout_width="0dp"
                        android:layout_height="wrap_content"
                        android:layout_weight="1"
                        android:orientation="vertical">
                        
                        <TextView
                            android:id="@+id/tvWeeklyCount"
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="12"
                            android:textColor="@android:color/white"
                            android:textSize="28sp"
                            android:textStyle="bold" />
                        
                        <TextView
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="This Week"
                            android:textColor="@color/strava_orange_light"
                            android:textSize="12sp" />
                    </LinearLayout>
                    
                    <!-- Distance -->
                    <LinearLayout
                        android:layout_width="0dp"
                        android:layout_height="wrap_content"
                        android:layout_weight="1"
                        android:orientation="vertical">
                        
                        <TextView
                            android:id="@+id/tvWeeklyDistance"
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="45.2 km"
                            android:textColor="@android:color/white"
                            android:textSize="28sp"
                            android:textStyle="bold" />
                        
                        <TextView
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="Distance"
                            android:textColor="@color/strava_orange_light"
                            android:textSize="12sp" />
                    </LinearLayout>
                    
                    <!-- Calories -->
                    <LinearLayout
                        android:layout_width="0dp"
                        android:layout_height="wrap_content"
                        android:layout_weight="1"
                        android:orientation="vertical">
                        
                        <TextView
                            android:id="@+id/tvWeeklyCalories"
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="2,450"
                            android:textColor="@android:color/white"
                            android:textSize="28sp"
                            android:textStyle="bold" />
                        
                        <TextView
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="Calories"
                            android:textColor="@color/strava_orange_light"
                            android:textSize="12sp" />
                    </LinearLayout>
                </LinearLayout>
            </LinearLayout>
            
            <!-- Collapsed Toolbar -->
            <androidx.appcompat.widget.Toolbar
                android:id="@+id/toolbar"
                android:layout_width="match_parent"
                android:layout_height="?attr/actionBarSize"
                app:layout_collapseMode="pin"
                app:popupTheme="@style/ThemeOverlay.AppCompat.Light" />
        </com.google.android.material.appbar.CollapsingToolbarLayout>
    </com.google.android.material.appbar.AppBarLayout>
    
    <!-- Main Content -->
    <androidx.core.widget.NestedScrollView
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:clipToPadding="false"
        app:layout_behavior="@string/appbar_scrolling_view_behavior">
        
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="vertical"
            android:paddingBottom="80dp">
            
            <!-- Strava Connection Card -->
            <com.google.android.material.card.MaterialCardView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_margin="16dp"
                app:cardCornerRadius="16dp"
                app:cardElevation="4dp"
                app:strokeColor="@color/divider"
                app:strokeWidth="1dp">
                
                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="horizontal"
                    android:padding="16dp"
                    android:gravity="center_vertical">
                    
                    <ImageView
                        android:layout_width="48dp"
                        android:layout_height="48dp"
                        android:src="@drawable/ic_strava_logo"
                        android:contentDescription="Strava logo" />
                    
                    <LinearLayout
                        android:layout_width="0dp"
                        android:layout_height="wrap_content"
                        android:layout_weight="1"
                        android:layout_marginStart="16dp"
                        android:orientation="vertical">
                        
                        <TextView
                            android:id="@+id/tvStravaStatus"
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="Connected to Strava"
                            android:textColor="@color/text_primary"
                            android:textSize="16sp"
                            android:textStyle="bold" />
                        
                        <TextView
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:layout_marginTop="4dp"
                            android:text="Auto-sync enabled"
                            android:textColor="@color/text_secondary"
                            android:textSize="14sp" />
                    </LinearLayout>
                    
                    <com.google.android.material.button.MaterialButton
                        android:id="@+id/btnStravaAction"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Settings"
                        app:icon="@drawable/ic_settings"
                        style="@style/Widget.Material3.Button.TextButton" />
                </LinearLayout>
            </com.google.android.material.card.MaterialCardView>
            
            <!-- Filter Chips -->
            <HorizontalScrollView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="8dp"
                android:paddingStart="16dp"
                android:paddingEnd="16dp"
                android:scrollbars="none">
                
                <com.google.android.material.chip.ChipGroup
                    android:id="@+id/chipGroupFilter"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    app:singleSelection="true"
                    app:selectionRequired="false">
                    
                    <com.google.android.material.chip.Chip
                        android:id="@+id/chipAll"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="All"
                        android:checked="true"
                        style="@style/Widget.Material3.Chip.Filter" />
                    
                    <com.google.android.material.chip.Chip
                        android:id="@+id/chipRunning"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Running"
                        app:chipIcon="@drawable/ic_running"
                        style="@style/Widget.Material3.Chip.Filter" />
                    
                    <com.google.android.material.chip.Chip
                        android:id="@+id/chipCycling"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Cycling"
                        app:chipIcon="@drawable/ic_cycling"
                        style="@style/Widget.Material3.Chip.Filter" />
                    
                    <com.google.android.material.chip.Chip
                        android:id="@+id/chipSwimming"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Swimming"
                        app:chipIcon="@drawable/ic_swimming"
                        style="@style/Widget.Material3.Chip.Filter" />
                </com.google.android.material.chip.ChipGroup>
            </HorizontalScrollView>
            
            <!-- Activity List Header -->
            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginStart="16dp"
                android:layout_marginTop="16dp"
                android:layout_marginEnd="16dp"
                android:orientation="horizontal"
                android:gravity="center_vertical">
                
                <TextView
                    android:layout_width="0dp"
                    android:layout_height="wrap_content"
                    android:layout_weight="1"
                    android:text="Recent Activities"
                    android:textColor="@color/text_primary"
                    android:textSize="20sp"
                    android:textStyle="bold" />
                
                <com.google.android.material.button.MaterialButton
                    android:id="@+id/btnSort"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="Sort"
                    app:icon="@drawable/ic_sort"
                    style="@style/Widget.Material3.Button.TextButton" />
            </LinearLayout>
            
            <!-- Exercise RecyclerView -->
            <androidx.recyclerview.widget.RecyclerView
                android:id="@+id/recyclerViewExercises"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="8dp"
                android:clipToPadding="false"
                android:paddingStart="16dp"
                android:paddingEnd="16dp"
                tools:listitem="@layout/item_exercise_card" />
            
            <!-- Empty State -->
            <LinearLayout
                android:id="@+id/emptyStateLayout"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_margin="32dp"
                android:gravity="center"
                android:orientation="vertical"
                android:visibility="gone">
                
                <com.airbnb.lottie.LottieAnimationView
                    android:layout_width="200dp"
                    android:layout_height="200dp"
                    app:lottie_rawRes="@raw/empty_state_animation"
                    app:lottie_autoPlay="true"
                    app:lottie_loop="true" />
                
                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginTop="16dp"
                    android:text="No activities yet"
                    android:textColor="@color/text_primary"
                    android:textSize="20sp"
                    android:textStyle="bold" />
                
                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginTop="8dp"
                    android:gravity="center"
                    android:text="Start tracking your workouts\nwith Samsung Health"
                    android:textColor="@color/text_secondary"
                    android:textSize="16sp" />
            </LinearLayout>
        </LinearLayout>
    </androidx.core.widget.NestedScrollView>
    
    <!-- Bottom Navigation -->
    <com.google.android.material.bottomnavigation.BottomNavigationView
        android:id="@+id/bottomNavigation"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_gravity="bottom"
        android:background="@color/background"
        app:elevation="8dp"
        app:menu="@menu/bottom_nav_menu"
        app:labelVisibilityMode="labeled"
        app:itemIconTint="@color/bottom_nav_item_color"
        app:itemTextColor="@color/bottom_nav_item_color" />
    
    <!-- FAB for Manual Sync -->
    <com.google.android.material.floatingactionbutton.FloatingActionButton
        android:id="@+id/fabRefresh"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_gravity="bottom|end"
        android:layout_margin="16dp"
        android:layout_marginBottom="88dp"
        android:src="@drawable/ic_refresh"
        android:contentDescription="Refresh activities"
        app:tint="@android:color/white"
        app:backgroundTint="@color/strava_orange" />
</androidx.coordinatorlayout.widget.CoordinatorLayout>
```

---

## Step 5: Create Modern Exercise Card Layout

### File: `app/src/main/res/layout/item_exercise_card.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<com.google.android.material.card.MaterialCardView
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    xmlns:tools="http://schemas.android.com/tools"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_marginBottom="12dp"
    app:cardCornerRadius="16dp"
    app:cardElevation="2dp"
    app:strokeColor="@color/divider"
    app:strokeWidth="1dp">
    
    <androidx.constraintlayout.widget.ConstraintLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:padding="16dp">
        
        <!-- Exercise Type Icon -->
        <com.google.android.material.imageview.ShapeableImageView
            android:id="@+id/ivExerciseIcon"
            android:layout_width="48dp"
            android:layout_height="48dp"
            android:background="@color/strava_orange_transparent"
            android:padding="12dp"
            android:src="@drawable/ic_running"
            android:tint="@color/strava_orange"
            app:shapeAppearanceOverlay="@style/ShapeAppearance.SyncingShip.Circle"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintTop_toTopOf="parent" />
        
        <!-- Exercise Name -->
        <TextView
            android:id="@+id/tvExerciseName"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_marginStart="12dp"
            android:layout_marginEnd="8dp"
            android:text="Morning Run"
            android:textColor="@color/text_primary"
            android:textSize="18sp"
            android:textStyle="bold"
            android:maxLines="1"
            android:ellipsize="end"
            app:layout_constraintStart_toEndOf="@id/ivExerciseIcon"
            app:layout_constraintEnd_toStartOf="@id/ivStatusBadge"
            app:layout_constraintTop_toTopOf="@id/ivExerciseIcon" />
        
        <!-- Date/Time -->
        <TextView
            android:id="@+id/tvDateTime"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_marginTop="2dp"
            android:text="Today at 7:30 AM"
            android:textColor="@color/text_secondary"
            android:textSize="14sp"
            app:layout_constraintStart_toStartOf="@id/tvExerciseName"
            app:layout_constraintEnd_toEndOf="@id/tvExerciseName"
            app:layout_constraintTop_toBottomOf="@id/tvExerciseName" />
        
        <!-- Status Badge -->
        <ImageView
            android:id="@+id/ivStatusBadge"
            android:layout_width="24dp"
            android:layout_height="24dp"
            android:src="@drawable/ic_check_circle"
            android:tint="@color/success_green"
            android:visibility="gone"
            app:layout_constraintEnd_toEndOf="parent"
            app:layout_constraintTop_toTopOf="parent"
            tools:visibility="visible" />
        
        <!-- Divider -->
        <View
            android:id="@+id/divider"
            android:layout_width="0dp"
            android:layout_height="1dp"
            android:layout_marginTop="12dp"
            android:background="@color/divider"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintEnd_toEndOf="parent"
            app:layout_constraintTop_toBottomOf="@id/ivExerciseIcon" />
        
        <!-- Map Preview (if GPS data available) -->
        <com.google.android.material.imageview.ShapeableImageView
            android:id="@+id/ivMapPreview"
            android:layout_width="0dp"
            android:layout_height="120dp"
            android:layout_marginTop="12dp"
            android:scaleType="centerCrop"
            android:visibility="gone"
            app:shapeAppearanceOverlay="@style/ShapeAppearance.SyncingShip.SmallComponent"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintEnd_toEndOf="parent"
            app:layout_constraintTop_toBottomOf="@id/divider"
            tools:visibility="visible"
            tools:src="@drawable/map_placeholder" />
        
        <!-- Stats Grid -->
        <LinearLayout
            android:id="@+id/statsGrid"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_marginTop="12dp"
            android:orientation="horizontal"
            android:weightSum="3"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintEnd_toEndOf="parent"
            app:layout_constraintTop_toBottomOf="@id/ivMapPreview">
            
            <!-- Distance -->
            <LinearLayout
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:orientation="vertical"
                android:gravity="center">
                
                <ImageView
                    android:layout_width="20dp"
                    android:layout_height="20dp"
                    android:src="@drawable/ic_distance"
                    android:tint="@color/text_tertiary" />
                
                <TextView
                    android:id="@+id/tvDistance"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginTop="4dp"
                    android:text="5.2 km"
                    android:textColor="@color/text_primary"
                    android:textSize="16sp"
                    android:textStyle="bold" />
                
                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="Distance"
                    android:textColor="@color/text_tertiary"
                    android:textSize="12sp" />
            </LinearLayout>
            
            <!-- Duration -->
            <LinearLayout
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:orientation="vertical"
                android:gravity="center">
                
                <ImageView
                    android:layout_width="20dp"
                    android:layout_height="20dp"
                    android:src="@drawable/ic_timer"
                    android:tint="@color/text_tertiary" />
                
                <TextView
                    android:id="@+id/tvDuration"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginTop="4dp"
                    android:text="32:15"
                    android:textColor="@color/text_primary"
                    android:textSize="16sp"
                    android:textStyle="bold" />
                
                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="Duration"
                    android:textColor="@color/text_tertiary"
                    android:textSize="12sp" />
            </LinearLayout>
            
            <!-- Pace or Speed -->
            <LinearLayout
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:orientation="vertical"
                android:gravity="center">
                
                <ImageView
                    android:layout_width="20dp"
                    android:layout_height="20dp"
                    android:src="@drawable/ic_pace"
                    android:tint="@color/text_tertiary" />
                
                <TextView
                    android:id="@+id/tvPace"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginTop="4dp"
                    android:text="6:12"
                    android:textColor="@color/text_primary"
                    android:textSize="16sp"
                    android:textStyle="bold" />
                
                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="Pace /km"
                    android:textColor="@color/text_tertiary"
                    android:textSize="12sp" />
            </LinearLayout>
        </LinearLayout>
        
        <!-- Secondary Stats (Heart Rate, Calories) -->
        <LinearLayout
            android:id="@+id/secondaryStats"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_marginTop="8dp"
            android:orientation="horizontal"
            android:weightSum="2"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintEnd_toEndOf="parent"
            app:layout_constraintTop_toBottomOf="@id/statsGrid">
            
            <!-- Heart Rate -->
            <LinearLayout
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:orientation="horizontal"
                android:gravity="center_vertical">
                
                <ImageView
                    android:layout_width="16dp"
                    android:layout_height="16dp"
                    android:src="@drawable/ic_heart"
                    android:tint="@color/error_red" />
                
                <TextView
                    android:id="@+id/tvHeartRate"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginStart="6dp"
                    android:text="145 bpm avg"
                    android:textColor="@color/text_secondary"
                    android:textSize="14sp" />
            </LinearLayout>
            
            <!-- Calories -->
            <LinearLayout
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:orientation="horizontal"
                android:gravity="center_vertical">
                
                <ImageView
                    android:layout_width="16dp"
                    android:layout_height="16dp"
                    android:src="@drawable/ic_fire"
                    android:tint="@color/warning_amber" />
                
                <TextView
                    android:id="@+id/tvCalories"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginStart="6dp"
                    android:text="342 kcal"
                    android:textColor="@color/text_secondary"
                    android:textSize="14sp" />
            </LinearLayout>
        </LinearLayout>
        
        <!-- Divider -->
        <View
            android:id="@+id/divider2"
            android:layout_width="0dp"
            android:layout_height="1dp"
            android:layout_marginTop="12dp"
            android:background="@color/divider"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintEnd_toEndOf="parent"
            app:layout_constraintTop_toBottomOf="@id/secondaryStats" />
        
        <!-- Actions -->
        <LinearLayout
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_marginTop="8dp"
            android:orientation="horizontal"
            android:gravity="end"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintEnd_toEndOf="parent"
            app:layout_constraintTop_toBottomOf="@id/divider2">
            
            <com.google.android.material.button.MaterialButton
                android:id="@+id/btnViewDetails"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="View"
                app:icon="@drawable/ic_arrow_forward"
                app:iconGravity="end"
                style="@style/Widget.Material3.Button.TextButton" />
            
            <com.google.android.material.button.MaterialButton
                android:id="@+id/btnUploadToStrava"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginStart="8dp"
                android:text="Upload"
                android:visibility="gone"
                app:icon="@drawable/ic_strava_small"
                app:backgroundTint="@color/strava_orange"
                style="@style/Widget.Material3.Button"
                tools:visibility="visible" />
        </LinearLayout>
    </androidx.constraintlayout.widget.ConstraintLayout>
</com.google.android.material.card.MaterialCardView>
```

---

## Step 6: Create Bottom Navigation Menu

### File: `app/src/main/res/menu/bottom_nav_menu.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<menu xmlns:android="http://schemas.android.com/apk/res/android">
    <item
        android:id="@+id/nav_home"
        android:icon="@drawable/ic_home"
        android:title="Home" />
    
    <item
        android:id="@+id/nav_stats"
        android:icon="@drawable/ic_chart"
        android:title="Stats" />
    
    <item
        android:id="@+id/nav_settings"
        android:icon="@drawable/ic_settings"
        android:title="Settings" />
</menu>
```

---

## Step 7: Create Color State List for Bottom Nav

### File: `app/src/main/res/color/bottom_nav_item_color.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:color="@color/strava_orange" android:state_checked="true" />
    <item android:color="@color/text_tertiary" />
</selector>
```

---

## Step 8: Add Smooth Animations

### File: `app/src/main/res/anim/slide_in_right.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<set xmlns:android="http://schemas.android.com/apk/res/android"
    android:duration="300"
    android:interpolator="@android:anim/decelerate_interpolator">
    
    <translate
        android:fromXDelta="100%"
        android:toXDelta="0%" />
    
    <alpha
        android:fromAlpha="0.0"
        android:toAlpha="1.0" />
</set>
```

### File: `app/src/main/res/anim/slide_out_left.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<set xmlns:android="http://schemas.android.com/apk/res/android"
    android:duration="300"
    android:interpolator="@android:anim/accelerate_interpolator">
    
    <translate
        android:fromXDelta="0%"
        android:toXDelta="-100%" />
    
    <alpha
        android:fromAlpha="1.0"
        android:toAlpha="0.0" />
</set>
```

### File: `app/src/main/res/anim/fade_in.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<alpha xmlns:android="http://schemas.android.com/apk/res/android"
    android:duration="200"
    android:fromAlpha="0.0"
    android:toAlpha="1.0"
    android:interpolator="@android:anim/decelerate_interpolator" />
```

---

## Step 9: Implement Modern ExerciseAdapter

### File: `app/src/main/java/com/syncingship/app/adapters/ModernExerciseAdapter.kt`

```kotlin
package com.syncingship.app.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.syncingship.app.R
import com.syncingship.app.databinding.ItemExerciseCardBinding
import com.syncingship.app.models.ExerciseData
import java.text.SimpleDateFormat
import java.util.*

class ModernExerciseAdapter(
    private val onItemClick: (ExerciseData) -> Unit,
    private val onUploadClick: (ExerciseData) -> Unit
) : ListAdapter<ExerciseData, ModernExerciseAdapter.ExerciseViewHolder>(ExerciseDiffCallback()) {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExerciseViewHolder {
        val binding = ItemExerciseCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ExerciseViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: ExerciseViewHolder, position: Int) {
        val exercise = getItem(position)
        holder.bind(exercise)
        
        // Add animation
        holder.itemView.animation = AnimationUtils.loadAnimation(
            holder.itemView.context,
            R.anim.fade_in
        )
    }
    
    inner class ExerciseViewHolder(
        private val binding: ItemExerciseCardBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        
        init {
            binding.root.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onItemClick(getItem(position))
                }
            }
            
            binding.btnUploadToStrava.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onUploadClick(getItem(position))
                }
            }
        }
        
        fun bind(exercise: ExerciseData) {
            with(binding) {
                // Exercise name and type
                tvExerciseName.text = exercise.name
                ivExerciseIcon.setImageResource(getExerciseIcon(exercise.type))
                ivExerciseIcon.setBackgroundColor(getExerciseColor(exercise.type))
                
                // Date/Time
                tvDateTime.text = formatDateTime(exercise.startTime)
                
                // Stats
                tvDistance.text = formatDistance(exercise.distance)
                tvDuration.text = formatDuration(exercise.duration)
                tvPace.text = formatPace(exercise.distance, exercise.duration)
                
                // Heart rate
                if (exercise.avgHeartRate > 0) {
                    tvHeartRate.text = "${exercise.avgHeartRate} bpm avg"
                    tvHeartRate.visibility = View.VISIBLE
                } else {
                    tvHeartRate.visibility = View.GONE
                }
                
                // Calories
                tvCalories.text = "${exercise.calories.toInt()} kcal"
                
                // Map preview (if GPS data available)
                if (exercise.hasGpsData) {
                    ivMapPreview.visibility = View.VISIBLE
                    // Load map preview (static map or thumbnail)
                    loadMapPreview(exercise)
                    
                    // Show upload button
                    btnUploadToStrava.visibility = View.VISIBLE
                } else {
                    ivMapPreview.visibility = View.GONE
                    btnUploadToStrava.visibility = View.GONE
                }
                
                // Status badge
                updateStatusBadge(exercise.uploadStatus)
            }
        }
        
        private fun loadMapPreview(exercise: ExerciseData) {
            if (exercise.routeData.isNotEmpty()) {
                // Generate static map URL from Google Maps Static API
                val firstPoint = exercise.routeData.first()
                val lastPoint = exercise.routeData.last()
                
                val mapUrl = buildStaticMapUrl(
                    start = firstPoint,
                    end = lastPoint,
                    path = exercise.routeData
                )
                
                binding.ivMapPreview.load(mapUrl) {
                    crossfade(true)
                    placeholder(R.drawable.map_placeholder)
                }
            }
        }
        
        private fun buildStaticMapUrl(
            start: Pair<Double, Double>,
            end: Pair<Double, Double>,
            path: List<Pair<Double, Double>>
        ): String {
            // Google Maps Static API URL
            val baseUrl = "https://maps.googleapis.com/maps/api/staticmap"
            val size = "400x200"
            val zoom = "14"
            
            // Encode path for polyline
            val encodedPath = encodePolyline(path)
            
            return "$baseUrl?size=$size&zoom=$zoom&path=enc:$encodedPath&key=YOUR_API_KEY"
        }
        
        private fun encodePolyline(path: List<Pair<Double, Double>>): String {
            // Polyline encoding algorithm
            // See: https://developers.google.com/maps/documentation/utilities/polylinealgorithm
            // Simplified version:
            return path.joinToString("|") { "${it.first},${it.second}" }
        }
        
        private fun updateStatusBadge(status: UploadStatus?) {
            when (status) {
                UploadStatus.SUCCESS -> {
                    binding.ivStatusBadge.visibility = View.VISIBLE
                    binding.ivStatusBadge.setImageResource(R.drawable.ic_check_circle)
                    binding.ivStatusBadge.setColorFilter(
                        binding.root.context.getColor(R.color.success_green)
                    )
                    binding.btnUploadToStrava.visibility = View.GONE
                }
                UploadStatus.PENDING, UploadStatus.RETRYING -> {
                    binding.ivStatusBadge.visibility = View.VISIBLE
                    binding.ivStatusBadge.setImageResource(R.drawable.ic_clock)
                    binding.ivStatusBadge.setColorFilter(
                        binding.root.context.getColor(R.color.warning_amber)
                    )
                }
                UploadStatus.FAILED -> {
                    binding.ivStatusBadge.visibility = View.VISIBLE
                    binding.ivStatusBadge.setImageResource(R.drawable.ic_error)
                    binding.ivStatusBadge.setColorFilter(
                        binding.root.context.getColor(R.color.error_red)
                    )
                }
                else -> {
                    binding.ivStatusBadge.visibility = View.GONE
                }
            }
        }
        
        private fun getExerciseIcon(type: String): Int {
            return when (type.lowercase()) {
                "running" -> R.drawable.ic_running
                "cycling" -> R.drawable.ic_cycling
                "swimming" -> R.drawable.ic_swimming
                "gym" -> R.drawable.ic_gym
                "yoga" -> R.drawable.ic_yoga
                "hiking" -> R.drawable.ic_hiking
                else -> R.drawable.ic_exercise
            }
        }
        
        private fun getExerciseColor(type: String): Int {
            return when (type.lowercase()) {
                "running" -> binding.root.context.getColor(R.color.running)
                "cycling" -> binding.root.context.getColor(R.color.cycling)
                "swimming" -> binding.root.context.getColor(R.color.swimming)
                "gym" -> binding.root.context.getColor(R.color.gym)
                "yoga" -> binding.root.context.getColor(R.color.yoga)
                "hiking" -> binding.root.context.getColor(R.color.hiking)
                else -> binding.root.context.getColor(R.color.strava_orange)
            }
        }
        
        private fun formatDateTime(timestamp: Long): String {
            val sdf = SimpleDateFormat("MMM d 'at' h:mm a", Locale.getDefault())
            val now = Calendar.getInstance()
            val exerciseDate = Calendar.getInstance().apply {
                timeInMillis = timestamp
            }
            
            return when {
                now.get(Calendar.DAY_OF_YEAR) == exerciseDate.get(Calendar.DAY_OF_YEAR) -> {
                    "Today at ${SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))}"
                }
                now.get(Calendar.DAY_OF_YEAR) - 1 == exerciseDate.get(Calendar.DAY_OF_YEAR) -> {
                    "Yesterday at ${SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))}"
                }
                else -> sdf.format(Date(timestamp))
            }
        }
        
        private fun formatDistance(meters: Float): String {
            val km = meters / 1000
            return String.format("%.2f km", km)
        }
        
        private fun formatDuration(seconds: Long): String {
            val hours = seconds / 3600
            val minutes = (seconds % 3600) / 60
            val secs = seconds % 60
            
            return if (hours > 0) {
                String.format("%d:%02d:%02d", hours, minutes, secs)
            } else {
                String.format("%d:%02d", minutes, secs)
            }
        }
        
        private fun formatPace(meters: Float, seconds: Long): String {
            val km = meters / 1000
            if (km <= 0) return "--"
            
            val paceSeconds = seconds / km
            val paceMinutes = (paceSeconds / 60).toInt()
            val paceSecs = (paceSeconds % 60).toInt()
            
            return String.format("%d:%02d", paceMinutes, paceSecs)
        }
    }
    
    class ExerciseDiffCallback : DiffUtil.ItemCallback<ExerciseData>() {
        override fun areItemsTheSame(oldItem: ExerciseData, newItem: ExerciseData): Boolean {
            return oldItem.id == newItem.id
        }
        
        override fun areContentsTheSame(oldItem: ExerciseData, newItem: ExerciseData): Boolean {
            return oldItem == newItem
        }
    }
}
```

---

## Step 10: Add Shape Appearance Styles

### File: `app/src/main/res/values/styles.xml`

```xml
<resources>
    <style name="ShapeAppearance.SyncingShip.Circle" parent="">
        <item name="cornerFamily">rounded</item>
        <item name="cornerSize">50%</item>
    </style>
    
    <style name="TextAppearance.SyncingShip.ExpandedTitle" parent="TextAppearance.Material3.HeadlineLarge">
        <item name="android:textColor">@android:color/white</item>
        <item name="android:textSize">32sp</item>
        <item name="android:fontFamily">sans-serif-medium</item>
    </style>
</resources>
```

---

## Step 11: Estimated Effort

- **Theme & Colors:** 2 hours
- **Main Dashboard Layout:** 4 hours
- **Exercise Card Design:** 3 hours
- **Adapter with Animations:** 3 hours
- **Bottom Navigation:** 2 hours
- **Map Previews:** 3 hours
- **Testing & Polish:** 3 hours

**Total:** ~20 hours

---

## Step 12: Success Criteria

✅ Strava orange (#FC4C02) throughout UI  
✅ Material Design 3 components used  
✅ Smooth 60fps animations  
✅ Card-based exercise list  
✅ Bottom navigation implemented  
✅ Map previews for GPS activities  
✅ Clean, modern typography  
✅ Proper spacing and elevation  

---

## Step 13: Testing

```bash
# Test UI on different screen sizes
adb shell wm size

# Test animations
adb shell settings put global animator_duration_scale 1.0

# Take screenshots for comparison
adb shell screencap -p /sdcard/screenshot.png
```

---

**Status:** Ready for Implementation  
**Priority:** Medium  
**Dependencies:** Code cleanup should be done first  

---

**Last Updated:** 2024

package com.syncingship.app.utils

import android.content.Context
import android.content.SharedPreferences

class SyncPreferences(context: Context) {
    
    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )
    
    companion object {
        private const val PREFS_NAME = "strava_sync_prefs"
        private const val KEY_AUTO_SYNC_ENABLED = "auto_sync_enabled"
        private const val KEY_LAST_SAMSUNG_HEALTH_FETCH_TIME = "last_samsung_health_fetch_time"
        private const val KEY_WIFI_ONLY = "wifi_only"
        private const val KEY_LAST_SYNC_TIME = "last_sync_time"
        private const val KEY_MIN_WALK_DISTANCE = "min_walk_distance_km"
        private const val KEY_MIN_CYCLE_DISTANCE = "min_cycle_distance_km"
    }
    
    var isAutoSyncEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_SYNC_ENABLED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_AUTO_SYNC_ENABLED, value).apply()
        }
    
    var lastSamsungHealthFetchTime: Long
        get() = prefs.getLong(KEY_LAST_SAMSUNG_HEALTH_FETCH_TIME, 0L)
        set(value) {
            prefs.edit().putLong(KEY_LAST_SAMSUNG_HEALTH_FETCH_TIME, value).apply()
        }
    
    var wifiOnly: Boolean
        get() = prefs.getBoolean(KEY_WIFI_ONLY, true)
        set(value) {
            prefs.edit().putBoolean(KEY_WIFI_ONLY, value).apply()
        }
    
    var lastSyncTime: Long
        get() = prefs.getLong(KEY_LAST_SYNC_TIME, 0L)
        set(value) {
            prefs.edit().putLong(KEY_LAST_SYNC_TIME, value).apply()
        }
    
    /**
     * Minimum distance (in km) for walking activities below which they will be muted from home feed
     * Default: 2.0 km
     */
    var minWalkDistanceKm: Float
        get() = prefs.getFloat(KEY_MIN_WALK_DISTANCE, 2.0f)
        set(value) {
            prefs.edit().putFloat(KEY_MIN_WALK_DISTANCE, value).apply()
        }
    
    /**
     * Minimum distance (in km) for cycling activities below which they will be muted from home feed
     * Default: 5.0 km
     */
    var minCycleDistanceKm: Float
        get() = prefs.getFloat(KEY_MIN_CYCLE_DISTANCE, 5.0f)
        set(value) {
            prefs.edit().putFloat(KEY_MIN_CYCLE_DISTANCE, value).apply()
        }
}

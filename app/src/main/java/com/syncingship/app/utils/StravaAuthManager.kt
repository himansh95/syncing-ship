package com.syncingship.app.utils

import android.content.Context
import android.content.SharedPreferences
import android.util.Log

class StravaAuthManager(context: Context) {
    private val prefs: SharedPreferences = 
        context.getSharedPreferences("strava_prefs", Context.MODE_PRIVATE)
    
    fun saveAccessToken(token: String) {
        prefs.edit().putString("access_token", token).apply()
        Log.d("StravaAuthManager", "Access token saved")
    }
    
    fun getAccessToken(): String? {
        return prefs.getString("access_token", null)
    }
    
    fun saveRefreshToken(token: String) {
        prefs.edit().putString("refresh_token", token).apply()
    }
    
    fun getRefreshToken(): String? {
        return prefs.getString("refresh_token", null)
    }
    
    fun saveTokenExpiry(expiresAt: Long) {
        prefs.edit().putLong("expires_at", expiresAt).apply()
    }
    
    fun getTokenExpiry(): Long {
        return prefs.getLong("expires_at", 0L)
    }
    
    fun isTokenValid(): Boolean {
        val expiresAt = getTokenExpiry()
        val currentTime = System.currentTimeMillis() / 1000
        return expiresAt > currentTime && getAccessToken() != null
    }
    
    fun clearTokens() {
        prefs.edit().clear().apply()
        Log.d("StravaAuthManager", "Tokens cleared")
    }
    
    fun isAuthenticated(): Boolean {
        return getAccessToken() != null
    }
}

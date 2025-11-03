package com.syncingship.app.utils

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.syncingship.app.BuildConfig
import com.syncingship.app.api.StravaApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class StravaAuthManager(context: Context) {
    private val prefs: SharedPreferences = 
        context.getSharedPreferences("strava_prefs", Context.MODE_PRIVATE)
    
    private val apiService = StravaApiClient.apiService
    
    companion object {
        private const val TAG = "StravaAuthManager"
        // Load credentials from BuildConfig (injected from local.properties)
        private val CLIENT_ID = BuildConfig.STRAVA_CLIENT_ID
        private val CLIENT_SECRET = BuildConfig.STRAVA_CLIENT_SECRET
    }
    
    fun saveAccessToken(token: String) {
        prefs.edit().putString("access_token", token).apply()
        Log.d(TAG, "Access token saved")
    }
    
    /**
     * Get access token, automatically refreshing if expired
     */
    suspend fun getAccessToken(): String? {
        val currentToken = prefs.getString("access_token", null)
        
        // If token is still valid, return it
        if (isTokenValid()) {
            return currentToken
        }
        
        // Token expired or about to expire, try to refresh
        Log.d(TAG, "Access token expired or expiring soon, attempting refresh...")
        return refreshAccessToken()
    }
    
    /**
     * Get access token synchronously (for non-suspending contexts)
     * WARNING: This may return an expired token!
     */
    fun getAccessTokenSync(): String? {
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
        // Consider token invalid if it expires in less than 5 minutes
        val buffer = 300 // 5 minutes buffer
        return expiresAt > (currentTime + buffer) && getAccessTokenSync() != null
    }
    
    /**
     * Refresh the access token using the refresh token
     */
    private suspend fun refreshAccessToken(): String? = withContext(Dispatchers.IO) {
        try {
            val refreshToken = getRefreshToken()
            if (refreshToken == null) {
                Log.e(TAG, "No refresh token available, user needs to re-authenticate")
                return@withContext null
            }
            
            Log.d(TAG, "Refreshing access token...")
            val response = apiService.refreshToken(
                clientId = CLIENT_ID,
                clientSecret = CLIENT_SECRET,
                refreshToken = refreshToken,
                grantType = "refresh_token"
            )
            
            if (response.isSuccessful) {
                val tokenResponse = response.body()
                if (tokenResponse != null) {
                    saveAccessToken(tokenResponse.access_token)
                    saveRefreshToken(tokenResponse.refresh_token)
                    saveTokenExpiry(tokenResponse.expires_at)
                    
                    Log.d(TAG, "✅ Token refreshed successfully")
                    return@withContext tokenResponse.access_token
                }
            } else {
                Log.e(TAG, "Token refresh failed: ${response.code()} - ${response.message()}")
                return@withContext null
            }
            
            null
        } catch (e: Exception) {
            Log.e(TAG, "Error refreshing token", e)
            null
        }
    }
    
    /**
     * Properly deauthorize with Strava API and clear local tokens
     * This is REQUIRED by Strava API guidelines
     */
    suspend fun deauthorize(): Boolean = withContext(Dispatchers.IO) {
        try {
            val accessToken = getAccessTokenSync()
            if (accessToken != null) {
                Log.d(TAG, "Deauthorizing with Strava API...")
                val response = apiService.deauthorize(accessToken)
                
                if (response.isSuccessful) {
                    Log.d(TAG, "✅ Successfully deauthorized with Strava")
                } else {
                    Log.w(TAG, "Deauthorize API call failed: ${response.code()}, but clearing local tokens anyway")
                }
            }
            
            // Clear local tokens regardless of API call result
            clearTokens()
            return@withContext true
        } catch (e: Exception) {
            Log.e(TAG, "Error during deauthorization, clearing local tokens anyway", e)
            clearTokens()
            return@withContext false
        }
    }
    
    fun clearTokens() {
        prefs.edit().clear().apply()
        Log.d(TAG, "Tokens cleared")
    }
    
    fun isAuthenticated(): Boolean {
        return getAccessTokenSync() != null
    }
}

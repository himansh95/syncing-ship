package com.syncingship.app.activity

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.syncingship.app.R
import com.syncingship.app.api.StravaApiClient
import com.syncingship.app.utils.StravaAuthManager
import com.syncingship.app.utils.StravaConfig
import kotlinx.coroutines.launch

class StravaAuthActivity : AppCompatActivity() {
    
    private lateinit var authManager: StravaAuthManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        authManager = StravaAuthManager(this)
        
        // Check if this is a callback from Strava
        val data = intent?.data
        if (data != null && data.toString().contains("code=")) {
            // This is a callback with authorization code
            handleStravaCallback(intent)
        } else {
            // Start OAuth flow and immediately finish
            startStravaOAuth()
            finish()
        }
    }
    
    private fun startStravaOAuth() {
        val authUrl = Uri.parse(StravaConfig.AUTHORIZATION_URL).buildUpon()
            .appendQueryParameter("client_id", StravaConfig.CLIENT_ID)
            .appendQueryParameter("redirect_uri", StravaConfig.REDIRECT_URI)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("approval_prompt", "auto")
            .appendQueryParameter("scope", StravaConfig.SCOPE)
            .build()
        
        val intent = Intent(Intent.ACTION_VIEW, authUrl)
        startActivity(intent)
        // Don't call finish() here - it's called in onCreate
    }
    
    private fun handleStravaCallback(intent: Intent) {
        val uri = intent.data
        if (uri == null) {
            showError("Invalid callback data")
            return
        }
        
        val code = uri.getQueryParameter("code")
        val error = uri.getQueryParameter("error")
        
        when {
            code != null -> {
                // Exchange code for access token
                exchangeCodeForToken(code)
            }
            error != null -> {
                showError("Authorization failed: $error")
                finish()
            }
            else -> {
                showError("Invalid callback")
                finish()
            }
        }
    }
    
    private fun exchangeCodeForToken(code: String) {
        lifecycleScope.launch {
            try {
                val response = StravaApiClient.apiService.exchangeToken(
                    clientId = StravaConfig.CLIENT_ID,
                    clientSecret = StravaConfig.CLIENT_SECRET,
                    code = code
                )
                
                if (response.isSuccessful) {
                    val tokenResponse = response.body()
                    if (tokenResponse != null) {
                        // Save tokens
                        authManager.saveAccessToken(tokenResponse.access_token)
                        authManager.saveRefreshToken(tokenResponse.refresh_token)
                        authManager.saveTokenExpiry(tokenResponse.expires_at)
                        
                        Log.d("StravaAuth", "Successfully authenticated with Strava")
                        Toast.makeText(
                            this@StravaAuthActivity,
                            getString(R.string.strava_connected),
                            Toast.LENGTH_LONG
                        ).show()
                        
                        // Navigate back to main activity with clear top flag
                        val intent = Intent(this@StravaAuthActivity, HealthMainActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        startActivity(intent)
                        finish()
                    } else {
                        showError("Empty response from Strava")
                        finish()
                    }
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("StravaAuth", "Token exchange failed: $errorBody")
                    showError("Authentication failed: ${response.code()}")
                    finish()
                }
                        } catch (e: Exception) {
                Log.e("StravaAuth", "Error exchanging token", e)
                showError("Authentication error: ${e.message}")
                finish()
            }
        }
    }
    
    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        Log.e("StravaAuth", message)
    }
}


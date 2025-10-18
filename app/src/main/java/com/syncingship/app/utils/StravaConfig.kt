package com.syncingship.app.utils

import com.syncingship.app.BuildConfig

object StravaConfig {
    // API credentials loaded from local.properties (not in version control)
    const val CLIENT_ID = BuildConfig.STRAVA_CLIENT_ID
    const val CLIENT_SECRET = BuildConfig.STRAVA_CLIENT_SECRET
    
    const val REDIRECT_URI = "https://redirectmeto.com/syncingship://callback"
    const val AUTHORIZATION_URL = "https://www.strava.com/oauth/mobile/authorize"
    const val TOKEN_URL = "https://www.strava.com/oauth/token"
    const val UPLOAD_URL = "https://www.strava.com/api/v3/uploads"
    const val SCOPE = "activity:write,activity:read"
}

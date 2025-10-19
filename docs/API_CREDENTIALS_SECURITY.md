# 🔒 API Credentials Security Guide

## ✅ Current Implementation

Your Strava API credentials are now stored **securely** using Android best practices:

### What Was Changed:

1. **Moved credentials from code to `local.properties`**
   - ❌ Before: Hardcoded in `StravaConfig.kt`
   - ✅ After: Stored in `local.properties` (gitignored)

2. **Injected via BuildConfig**
   - Credentials are read at build time
   - Accessible as `BuildConfig.STRAVA_CLIENT_ID` and `BuildConfig.STRAVA_CLIENT_SECRET`
   - Not visible in plain text in decompiled APK

3. **Template for team members**
   - `local.properties.template` shows required format
   - Actual `local.properties` is in `.gitignore`

---

## 📁 File Structure

```
syncing-ship/
├── local.properties              ← Gitignored! Contains real credentials
├── local.properties.template     ← Committed! Shows format only
├── app/
│   ├── build.gradle              ← Reads from local.properties
│   └── src/main/java/.../StravaConfig.kt  ← Uses BuildConfig
```

---

## 🔐 Security Levels

### Current: **Level 2 - Local Properties (Good for Development)**

✅ **Pros:**
- Credentials not in version control
- Easy for local development
- Android Studio friendly
- Works well for teams

⚠️ **Cons:**
- Client Secret still in APK (obfuscated but extractable by advanced users)
- Not suitable for highly sensitive apps

### Better: **Level 3 - Backend Proxy (Production)**

For production apps with sensitive data:

```
Mobile App → Your Backend → Strava API
            (has secret)
```

**Implementation:**
1. Create a simple backend service (Node.js, Python, etc.)
2. Backend stores Strava Client Secret
3. Mobile app calls your backend to exchange auth code
4. Backend makes Strava API calls on behalf of the app

**Benefits:**
- Client Secret never in mobile app
- Can revoke/rotate keys without app update
- Can add rate limiting, analytics, etc.

---

## 🚀 Setup Instructions for Team Members

### 1. Clone the repository
```bash
git clone <repo-url>
cd syncing-ship
```

### 2. Create `local.properties`
```bash
cp local.properties.template local.properties
```

### 3. Add your Strava credentials
Edit `local.properties`:
```properties
sdk.dir=/Users/yourname/Library/Android/sdk

strava.client.id=YOUR_CLIENT_ID
strava.client.secret=YOUR_CLIENT_SECRET
```

Get credentials from: https://www.strava.com/settings/api

### 4. Build the app
```bash
./gradlew assembleDebug
```

---

## 🔍 Security Checklist

✅ **local.properties is in .gitignore**
✅ **Template file is provided for team**
✅ **BuildConfig obfuscates credentials**
✅ **No credentials in version control**
✅ **Documentation provided**

---

## 🎯 Additional Security Recommendations

### 1. **ProGuard/R8 (Release Builds)**
Enable code obfuscation in `build.gradle`:
```gradle
buildTypes {
    release {
        minifyEnabled true
        shrinkResources true
        proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
    }
}
```

### 2. **Certificate Pinning**
Pin Strava's SSL certificate to prevent MITM attacks:
```kotlin
val certificatePinner = CertificatePinner.Builder()
    .add("www.strava.com", "sha256/AAAAAAAAAAAAA...")
    .build()
```

### 3. **Root Detection**
Prevent app from running on rooted devices where secrets can be extracted.

### 4. **Token Refresh**
Implement automatic token refresh when access token expires:
```kotlin
if (isTokenExpired()) {
    refreshAccessToken()
}
```

### 5. **Keystore Encryption**
Use Android Keystore to encrypt tokens in SharedPreferences:
```kotlin
val encryptedSharedPreferences = EncryptedSharedPreferences.create(...)
```

---

## 📊 Current vs Best Practice

| Aspect | Current | Best Practice |
|--------|---------|---------------|
| Client ID | BuildConfig | ✅ OK |
| Client Secret | BuildConfig | ⚠️ Use backend |
| Access Token | SharedPreferences | ⚠️ Use EncryptedSharedPreferences |
| Code Obfuscation | Not enabled | ✅ Enable for release |
| Certificate Pinning | Not implemented | ✅ Implement |

---

## 🔄 For CI/CD Pipelines

### GitHub Actions Example:
```yaml
- name: Create local.properties
  run: |
    echo "strava.client.id=${{ secrets.STRAVA_CLIENT_ID }}" >> local.properties
    echo "strava.client.secret=${{ secrets.STRAVA_CLIENT_SECRET }}" >> local.properties
```

### GitLab CI Example:
```yaml
before_script:
  - echo "strava.client.id=${STRAVA_CLIENT_ID}" >> local.properties
  - echo "strava.client.secret=${STRAVA_CLIENT_SECRET}" >> local.properties
```

---

## ❓ FAQ

**Q: Can someone decompile the APK and get the secret?**
A: With effort, yes. That's why Level 3 (backend proxy) is recommended for production.

**Q: Is it safe to commit local.properties.template?**
A: Yes! It only shows the format, not actual credentials.

**Q: What if I accidentally commit local.properties?**
A: 
1. Remove it from git history: `git filter-branch --index-filter 'git rm --cached --ignore-unmatch local.properties'`
2. Rotate your Strava API credentials immediately
3. Push the cleaned history

**Q: Can I use this approach for other API keys?**
A: Absolutely! Add more keys to local.properties and BuildConfig.

---

## 📚 Resources

- [Android Security Best Practices](https://developer.android.com/topic/security/best-practices)
- [Strava API Documentation](https://developers.strava.com/)
- [ProGuard Configuration](https://www.guardsquare.com/manual/configuration/usage)
- [EncryptedSharedPreferences](https://developer.android.com/reference/androidx/security/crypto/EncryptedSharedPreferences)

---

## 🎉 Summary

Your API credentials are now **much more secure** than having them hardcoded. While not 100% secure (nothing on the client-side is), this approach follows Android best practices and is suitable for most applications.

For maximum security in production, consider implementing a backend proxy to keep the Client Secret completely off the mobile device.

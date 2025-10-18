package com.syncingship.app.utils

import android.content.Context
import android.util.Log
import com.samsung.android.sdk.health.data.data.HealthDataPoint
import com.samsung.android.sdk.health.data.request.DataType
import java.io.File

object GpxUtils {
    
    fun hasLocationData(exerciseData: HealthDataPoint): Boolean {
        try {
            Log.d("GpxUtils", "=== Checking for location data ===")
            val sessions = exerciseData.getValue(DataType.ExerciseType.SESSIONS)
            
            if (sessions is List<*>) {
                Log.d("GpxUtils", "Sessions is a List with ${sessions.size} items")
                sessions.forEachIndexed { index, session ->
                    session?.let { sessionObj ->
                        Log.d("GpxUtils", "Session $index class: ${sessionObj.javaClass}")
                        
                        try {
                            val getRouteMethod = sessionObj.javaClass.getMethod("getRoute")
                            val route = getRouteMethod.invoke(sessionObj)
                            Log.d("GpxUtils", "Route result: $route")
                            
                            // route is already a List<ExerciseLocation>
                            if (route is List<*> && route.isNotEmpty()) {
                                Log.d("GpxUtils", "✓ Found location data with ${route.size} points!")
                                return true
                            } else {
                                Log.d("GpxUtils", "Route is empty or null")
                            }
                        } catch (e: Exception) {
                            Log.d("GpxUtils", "No getRoute() method: ${e.message}")
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("GpxUtils", "Error checking for location data", e)
        }
        Log.d("GpxUtils", "✗ No location data found")
        return false
    }
    
    fun getLocationData(exerciseData: HealthDataPoint): List<LocationPoint> {
        val locationPoints = mutableListOf<LocationPoint>()
        
        try {
            Log.d("GpxUtils", "=== Extracting location data ===")
            val sessions = exerciseData.getValue(DataType.ExerciseType.SESSIONS)
            if (sessions is List<*>) {
                sessions.forEachIndexed { sessionIndex, session ->
                    session?.let { sessionObj ->
                        try {
                            val getRouteMethod = sessionObj.javaClass.getMethod("getRoute")
                            val route = getRouteMethod.invoke(sessionObj)
                            
                            // route is already a List<ExerciseLocation>
                            if (route is List<*>) {
                                Log.d("GpxUtils", "Session $sessionIndex has ${route.size} location points")
                                route.forEachIndexed { locIndex, location ->
                                        location?.let { locationObj ->
                                            try {
                                                // ExerciseLocation has getLatitude(), getLongitude() returning float
                                                val getLatitudeMethod = locationObj.javaClass.getMethod("getLatitude")
                                                val latResult = getLatitudeMethod.invoke(locationObj)
                                                val latitude = when (latResult) {
                                                    is Float -> latResult.toDouble()
                                                    is Double -> latResult
                                                    else -> null
                                                }
                                                
                                                val getLongitudeMethod = locationObj.javaClass.getMethod("getLongitude")
                                                val lonResult = getLongitudeMethod.invoke(locationObj)
                                                val longitude = when (lonResult) {
                                                    is Float -> lonResult.toDouble()
                                                    is Double -> lonResult
                                                    else -> null
                                                }
                                                
                                                // getAltitude() returns Float (nullable)
                                                var altitude: Double? = null
                                                try {
                                                    val getAltitudeMethod = locationObj.javaClass.getMethod("getAltitude")
                                                    val altResult = getAltitudeMethod.invoke(locationObj)
                                                    altitude = when (altResult) {
                                                        is Float -> altResult.toDouble()
                                                        is Double -> altResult
                                                        else -> null
                                                    }
                                                } catch (e: Exception) {
                                                }
                                                
                                                // getTimestamp() returns Instant
                                                var timestamp: Long? = null
                                                try {
                                                    val getTimestampMethod = locationObj.javaClass.getMethod("getTimestamp")
                                                    val tsResult = getTimestampMethod.invoke(locationObj)
                                                    timestamp = if (tsResult is java.time.Instant) {
                                                        tsResult.toEpochMilli()
                                                    } else {
                                                        null
                                                    }
                                                } catch (e: Exception) {
                                                    Log.d("GpxUtils", "No timestamp: ${e.message}")
                                                }
                                                
                                                if (latitude != null && longitude != null) {
                                                    locationPoints.add(LocationPoint(latitude, longitude, altitude, timestamp))
                                                }
                                            } catch (e: Exception) {
                                                Log.e("GpxUtils", "Error extracting location point", e)
                                            }
                                        }
                                    }
                                }
                        } catch (e: Exception) {
                            Log.d("GpxUtils", "No route in session $sessionIndex")
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("GpxUtils", "Error extracting location data", e)
        }
        
        Log.d("GpxUtils", "=== Total extracted: ${locationPoints.size} location points ===")
        return locationPoints
    }

    fun createGpxFile(context: Context, exerciseData: HealthDataPoint): File? {
        try {
            Log.d("GpxUtils", "=== Creating GPX file ===")
            
            // Get location data
            val locationPoints = getLocationData(exerciseData)
            
            if (locationPoints.isEmpty()) {
                Log.w("GpxUtils", "No location points to export")
                return null
            }
            
            Log.d("GpxUtils", "Creating GPX with ${locationPoints.size} points")
            
            // Get exercise info
            val exerciseType = exerciseData.getValue(DataType.ExerciseType.EXERCISE_TYPE)
            val exerciseTypeName = exerciseType?.name ?: "Exercise"
            
            // Create filename with timestamp
            val startTime = exerciseData.startTime.toEpochMilli()
            val dateFormat = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.getDefault())
            val timestamp = dateFormat.format(java.util.Date(startTime))
            val baseFilename = "${exerciseTypeName}_${timestamp}"
            
            // Build GPX content
            val gpxContent = buildGpxContent(locationPoints, exerciseTypeName, startTime)
            
            // For Android 10+ (API 29+), use MediaStore to save to Downloads/SyncingShip
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                val relativePath = "${android.os.Environment.DIRECTORY_DOWNLOADS}/SyncingShip"
                
                // Find unique filename to avoid OS appending (1) after .gpx
                val filename = findUniqueFilename(context, baseFilename, relativePath)
                
                val contentValues = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, filename)
                    put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/gpx+xml")
                    put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                }
                
                val resolver = context.contentResolver
                val uri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { outputStream ->
                        outputStream.write(gpxContent.toByteArray())
                    }
                    Log.i("GpxUtils", "GPX file created successfully via MediaStore: $filename")
                    // Return a dummy file object with the name (URI-based, not actual File)
                    return File(relativePath, filename)
                } else {
                    Log.e("GpxUtils", "Failed to create MediaStore entry")
                    return null
                }
            } else {
                // For older Android versions, use direct file access
                val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(
                    android.os.Environment.DIRECTORY_DOWNLOADS
                )
                val syncingShipDir = File(downloadsDir, "SyncingShip")
                if (!syncingShipDir.exists()) {
                    syncingShipDir.mkdirs()
                }
                
                // Find unique filename
                var counter = 0
                var filename = "$baseFilename.gpx"
                var gpxFile = File(syncingShipDir, filename)
                
                while (gpxFile.exists()) {
                    counter++
                    filename = "${baseFilename}_$counter.gpx"
                    gpxFile = File(syncingShipDir, filename)
                }
                
                gpxFile.writeText(gpxContent)
                
                Log.i("GpxUtils", "GPX file created successfully: ${gpxFile.absolutePath}")
                return gpxFile
            }
            
        } catch (e: Exception) {
            Log.e("GpxUtils", "Error creating GPX file", e)
            return null
        }
    }
    
    private fun buildGpxContent(locationPoints: List<LocationPoint>, name: String, startTime: Long): String {
        val sb = StringBuilder()
        
        // GPX header
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append("<gpx version=\"1.1\" creator=\"Syncing Ship\"\n")
        sb.append("  xmlns=\"http://www.topografix.com/GPX/1/1\"\n")
        sb.append("  xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\n")
        sb.append("  xsi:schemaLocation=\"http://www.topografix.com/GPX/1/1 http://www.topografix.com/GPX/1/1/gpx.xsd\">\n")
        
        // Metadata
        sb.append("  <metadata>\n")
        sb.append("    <name>$name</name>\n")
        sb.append("    <time>${formatTimestamp(startTime)}</time>\n")
        sb.append("  </metadata>\n")
        
        // Track
        sb.append("  <trk>\n")
        sb.append("    <name>$name</name>\n")
        sb.append("    <trkseg>\n")
        
        // Track points
        locationPoints.forEach { point ->
            sb.append("      <trkpt lat=\"${point.latitude}\" lon=\"${point.longitude}\">\n")
            
            // Elevation if available
            point.altitude?.let { alt ->
                sb.append("        <ele>$alt</ele>\n")
            }
            
            // Timestamp if available
            point.timestamp?.let { ts ->
                sb.append("        <time>${formatTimestamp(ts)}</time>\n")
            }
            
            sb.append("      </trkpt>\n")
        }
        
        sb.append("    </trkseg>\n")
        sb.append("  </trk>\n")
        sb.append("</gpx>")
        
        return sb.toString()
    }
    
    private fun formatTimestamp(timestamp: Long): String {
        val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.getDefault())
        dateFormat.timeZone = java.util.TimeZone.getTimeZone("UTC")
        return dateFormat.format(java.util.Date(timestamp))
    }
    
    private fun findUniqueFilename(context: Context, baseFilename: String, relativePath: String): String {
        val resolver = context.contentResolver
        var filename = "$baseFilename.gpx"
        var counter = 0
        
        // Query MediaStore to check if file exists
        val projection = arrayOf(android.provider.MediaStore.MediaColumns.DISPLAY_NAME)
        val selection = "${android.provider.MediaStore.MediaColumns.RELATIVE_PATH}=? AND ${android.provider.MediaStore.MediaColumns.DISPLAY_NAME}=?"
        
        while (true) {
            val selectionArgs = arrayOf("$relativePath/", filename)
            val cursor = resolver.query(
                android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                null
            )
            
            val exists = cursor?.use { it.count > 0 } ?: false
            
            if (!exists) {
                break
            }
            
            counter++
            filename = "${baseFilename}_$counter.gpx"
        }
        
        return filename
    }
    
    data class LocationPoint(
        val latitude: Double,
        val longitude: Double,
        val altitude: Double? = null,
        val timestamp: Long? = null
    )
}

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
                        // First, extract exercise log data (heart rate and speed)
                        val logDataMap = extractExerciseLogData(sessionObj)
                        Log.d("GpxUtils", "Extracted ${logDataMap.size} exercise log samples")
                        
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
                                                
                                                // getAccuracy() returns Float (nullable) - GPS accuracy in meters
                                                var accuracy: Float? = null
                                                try {
                                                    val getAccuracyMethod = locationObj.javaClass.getMethod("getAccuracy")
                                                    val accResult = getAccuracyMethod.invoke(locationObj)
                                                    accuracy = when (accResult) {
                                                        is Float -> accResult
                                                        is Double -> accResult.toFloat()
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
                                                
                                                // Match heart rate from the exercise logs using timestamp
                                                var heartRate: Int? = null
                                                if (timestamp != null) {
                                                    val logData = findClosestLogData(timestamp, logDataMap)
                                                    heartRate = logData?.heartRate
                                                }
                                                
                                                // Filter out points with poor GPS accuracy (> 50 meters)
                                                // This prevents speed spikes from GPS jumps
                                                val MAX_ACCURACY_METERS = 50f
                                                val isAccurate = accuracy == null || accuracy <= MAX_ACCURACY_METERS
                                                
                                                if (latitude != null && longitude != null && isAccurate) {
                                                    locationPoints.add(LocationPoint(latitude, longitude, altitude, timestamp, heartRate))
                                                } else if (!isAccurate) {
                                                    Log.d("GpxUtils", "Skipping point with poor accuracy: ${accuracy}m")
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
            
            // Extract exercise metadata from sessions
            val exerciseMetadata = extractExerciseMetadata(exerciseData)
            
            // Create filename with timestamp
            val startTime = exerciseData.startTime.toEpochMilli()
            val dateFormat = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.getDefault())
            val timestamp = dateFormat.format(java.util.Date(startTime))
            val baseFilename = "${exerciseTypeName}_${timestamp}"
            
            // Build GPX content
            val gpxContent = buildGpxContent(locationPoints, exerciseTypeName, startTime, exerciseMetadata)
            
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
    
    private fun buildGpxContent(
        locationPoints: List<LocationPoint>, 
        name: String, 
        startTime: Long,
        metadata: ExerciseMetadata?
    ): String {
        val sb = StringBuilder()
        
        // GPX header - matching Samsung Health format
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append("<gpx xmlns=\"http://www.topografix.com/GPX/1/1\" ")
        sb.append("xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" ")
        sb.append("xmlns:gpxtpx=\"http://www.garmin.com/xmlschemas/TrackPointExtension/v1\" ")
        sb.append("version=\"1.1\" creator=\"Syncing Ship\" ")
        sb.append("xsi:schemaLocation=\"http://www.topografix.com/GPX/1/1 http://www.topografix.com/GPX/1/1/gpx.xsd ")
        sb.append("http://www.garmin.com/xmlschemas/TrackPointExtension/v1 http://www.garmin.com/xmlschemas/TrackPointExtensionv1.xsd\">\n")
        
        // Metadata - matching sample format (uses metadate, not metadata)
        sb.append("<metadate>${formatTimestamp(startTime)}</metadate>\n")
        
        // Track
        sb.append("<trk>\n")
        sb.append("<name>$name</name>\n")
        sb.append("<trkseg>\n")
        
        // Track points - compact format without extra indentation
        locationPoints.forEach { point ->
            // Format coordinates to 7 decimal places (matching Samsung Health)
            val lat = String.format("%.7f", point.latitude)
            val lon = String.format("%.7f", point.longitude)
            sb.append("<trkpt lat=\"$lat\" lon=\"$lon\">\n")
            
            // Elevation if available
            point.altitude?.let { alt ->
                sb.append("<ele>$alt</ele>\n")
            }
            
            // Timestamp if available
            point.timestamp?.let { ts ->
                sb.append("<time>${formatTimestamp(ts)}</time>\n")
            }
            
            // Heart rate extension if available (matching Samsung Health format)
            point.heartRate?.let { hr ->
                sb.append("<extensions>\n")
                sb.append("<gpxtpx:TrackPointExtension>\n")
                sb.append("<gpxtpx:hr>$hr</gpxtpx:hr>\n")
                sb.append("</gpxtpx:TrackPointExtension>\n")
                sb.append("</extensions>\n")
            }
            
            sb.append("</trkpt>\n")
        }
        
        sb.append("</trkseg>\n")
        sb.append("</trk>\n")
        
        // Exercise info section - matching Samsung Health format
        metadata?.let { meta ->
            sb.append("<exerciseinfo>\n")
            meta.exerciseTypeCode?.let { sb.append("<exercisetype>$it</exercisetype>\n") }
            meta.distance?.let { sb.append("<distance>$it</distance>\n") }
            meta.elevationGain?.let { sb.append("<elevationgain>$it</elevationgain>\n") }
            meta.avgGradient?.let { sb.append("<avggradient>$it</avggradient>\n") }
            meta.duration?.let { sb.append("<duration>$it</duration>\n") }
            meta.avgSpeed?.let { sb.append("<avgspeed>$it</avgspeed>\n") }
            sb.append("</exerciseinfo>\n")
        }
        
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
    
    private data class ExerciseLogData(
        val heartRate: Int? = null
    )
    
    private fun extractExerciseLogData(session: Any): Map<Long, ExerciseLogData> {
        val logDataMap = mutableMapOf<Long, ExerciseLogData>()
        
        try {
            val getLogMethod = session.javaClass.getMethod("getLog")
            val logs = getLogMethod.invoke(session)
            
            if (logs is List<*>) {
                logs.forEach { log ->
                    log?.let { logObj ->
                        try {
                            // Get timestamp
                            val getTimestampMethod = logObj.javaClass.getMethod("getTimestamp")
                            val tsResult = getTimestampMethod.invoke(logObj)
                            val timestamp = if (tsResult is java.time.Instant) {
                                tsResult.toEpochMilli()
                            } else {
                                null
                            }
                            
                            // Get heart rate
                            var heartRate: Int? = null
                            try {
                                val getHeartRateMethod = logObj.javaClass.getMethod("getHeartRate")
                                val hrResult = getHeartRateMethod.invoke(logObj)
                                heartRate = when (hrResult) {
                                    is Float -> hrResult.toInt()
                                    is Int -> hrResult
                                    else -> null
                                }
                            } catch (e: Exception) {
                                // Heart rate not available
                            }
                            
                            if (timestamp != null && heartRate != null) {
                                logDataMap[timestamp] = ExerciseLogData(heartRate)
                            }
                        } catch (e: Exception) {
                            Log.d("GpxUtils", "Error extracting data from log: ${e.message}")
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.d("GpxUtils", "Error getting exercise logs: ${e.message}")
        }
        
        return logDataMap
    }
    
    private fun findClosestLogData(timestamp: Long, logDataMap: Map<Long, ExerciseLogData>): ExerciseLogData? {
        if (logDataMap.isEmpty()) return null
        
        // Find the log sample with the closest timestamp (within 5 seconds)
        val maxDiff = 5000L // 5 seconds
        var closestTimestamp: Long? = null
        var minDiff = Long.MAX_VALUE
        
        logDataMap.keys.forEach { logTimestamp ->
            val diff = kotlin.math.abs(timestamp - logTimestamp)
            if (diff < minDiff) {
                minDiff = diff
                closestTimestamp = logTimestamp
            }
        }
        
        return if (closestTimestamp != null && minDiff <= maxDiff) {
            logDataMap[closestTimestamp]
        } else {
            null
        }
    }
    
    data class LocationPoint(
        val latitude: Double,
        val longitude: Double,
        val altitude: Double? = null,
        val timestamp: Long? = null,
        val heartRate: Int? = null
    )
    
    data class ExerciseMetadata(
        val exerciseTypeCode: Int? = null,
        val distance: Double? = null,         // in meters
        val elevationGain: Double? = null,    // in meters
        val avgGradient: Double? = null,      // in percentage
        val duration: Long? = null,           // in milliseconds
        val avgSpeed: Double? = null          // in m/s
    )
    
    private fun extractExerciseMetadata(exerciseData: HealthDataPoint): ExerciseMetadata? {
        try {
            Log.d("GpxUtils", "=== Extracting exercise metadata ===")
            
            val exerciseType = exerciseData.getValue(DataType.ExerciseType.EXERCISE_TYPE)
            
            // Try to get the exercise type code - it's typically stored as an ordinal or similar
            var exerciseTypeCode: Int? = null
            if (exerciseType != null) {
                try {
                    // For enums, ordinal() gives a numeric value
                    val ordinalMethod = exerciseType.javaClass.getMethod("ordinal")
                    exerciseTypeCode = ordinalMethod.invoke(exerciseType) as? Int
                    Log.d("GpxUtils", "Exercise type code: $exerciseTypeCode")
                } catch (e: Exception) {
                    Log.d("GpxUtils", "Could not get exercise type code: ${e.message}")
                }
            }
            
            val sessions = exerciseData.getValue(DataType.ExerciseType.SESSIONS)
            if (sessions is List<*> && sessions.isNotEmpty()) {
                val session = sessions[0] ?: return null
                
                var distance: Double? = null
                var duration: Long? = null
                var elevationGain: Double? = null
                var avgSpeed: Double? = null
                
                try {
                    // getDistance() returns Distance object
                    val getDistanceMethod = session.javaClass.getMethod("getDistance")
                    val distanceObj = getDistanceMethod.invoke(session)
                    if (distanceObj != null) {
                        // Distance.inMeters returns double
                        val inMetersMethod = distanceObj.javaClass.getMethod("inMeters")
                        val distanceValue = inMetersMethod.invoke(distanceObj)
                        distance = when (distanceValue) {
                            is Double -> distanceValue
                            is Float -> distanceValue.toDouble()
                            else -> null
                        }
                        Log.d("GpxUtils", "Distance: $distance meters")
                    }
                } catch (e: Exception) {
                    Log.d("GpxUtils", "Error getting distance: ${e.message}")
                }
                
                try {
                    // getDuration() returns Duration object
                    val getDurationMethod = session.javaClass.getMethod("getDuration")
                    val durationObj = getDurationMethod.invoke(session)
                    if (durationObj != null) {
                        // Duration.toMillis() returns long
                        val toMillisMethod = durationObj.javaClass.getMethod("toMillis")
                        val durationValue = toMillisMethod.invoke(durationObj)
                        duration = when (durationValue) {
                            is Long -> durationValue
                            is Int -> durationValue.toLong()
                            else -> null
                        }
                        Log.d("GpxUtils", "Duration: $duration ms")
                    }
                } catch (e: Exception) {
                    Log.d("GpxUtils", "Error getting duration: ${e.message}")
                }
                
                try {
                    // getElevation() returns Elevation object
                    val getElevationMethod = session.javaClass.getMethod("getElevation")
                    val elevationObj = getElevationMethod.invoke(session)
                    if (elevationObj != null) {
                        // Elevation.getGain() returns Length
                        val getGainMethod = elevationObj.javaClass.getMethod("getGain")
                        val gainObj = getGainMethod.invoke(elevationObj)
                        if (gainObj != null) {
                            // Length.inMeters returns double
                            val inMetersMethod = gainObj.javaClass.getMethod("inMeters")
                            val gainValue = inMetersMethod.invoke(gainObj)
                            elevationGain = when (gainValue) {
                                is Double -> gainValue
                                is Float -> gainValue.toDouble()
                                else -> null
                            }
                            Log.d("GpxUtils", "Elevation gain: $elevationGain meters")
                        }
                    }
                } catch (e: Exception) {
                    Log.d("GpxUtils", "Error getting elevation: ${e.message}")
                }
                
                try {
                    // getSpeed() returns Speed object
                    val getSpeedMethod = session.javaClass.getMethod("getSpeed")
                    val speedObj = getSpeedMethod.invoke(session)
                    if (speedObj != null) {
                        // Speed.getAvg() returns Velocity
                        val getAvgMethod = speedObj.javaClass.getMethod("getAvg")
                        val avgVelocityObj = getAvgMethod.invoke(speedObj)
                        if (avgVelocityObj != null) {
                            // Velocity.inMetersPerSecond returns double
                            val inMetersPerSecondMethod = avgVelocityObj.javaClass.getMethod("inMetersPerSecond")
                            val speedValue = inMetersPerSecondMethod.invoke(avgVelocityObj)
                            avgSpeed = when (speedValue) {
                                is Double -> speedValue
                                is Float -> speedValue.toDouble()
                                else -> null
                            }
                            Log.d("GpxUtils", "Avg speed: $avgSpeed m/s")
                        }
                    }
                } catch (e: Exception) {
                    Log.d("GpxUtils", "Error getting speed: ${e.message}")
                }
                
                // Calculate average gradient if we have distance and elevation gain
                val avgGradient = if (distance != null && elevationGain != null && distance > 0) {
                    (elevationGain / distance) * 100.0
                } else {
                    null
                }
                
                Log.d("GpxUtils", "Avg gradient: $avgGradient%")
                
                return ExerciseMetadata(
                    exerciseTypeCode = exerciseTypeCode,
                    distance = distance,
                    elevationGain = elevationGain,
                    avgGradient = avgGradient,
                    duration = duration,
                    avgSpeed = avgSpeed
                )
            }
        } catch (e: Exception) {
            Log.e("GpxUtils", "Error extracting exercise metadata", e)
        }
        
        return null
    }

    fun getExerciseName(exerciseData: HealthDataPoint): String {
        val exerciseTypeCode = getExerciseType(exerciseData)
        val startTime = exerciseData.startTime.toEpochMilli()
        val hour = java.util.Calendar.getInstance().apply { timeInMillis = startTime }.get(java.util.Calendar.HOUR_OF_DAY)
        
        // Extract distance and calories for creative naming
        val distanceMeters = extractDistance(exerciseData)
        val distanceKm = distanceMeters / 1000f
        val calories = extractCalories(exerciseData)
        
        // Time-of-day prefix
        val timePrefix = when (hour) {
            in 5..11 -> "Morning"
            in 12..17 -> "Afternoon"
            in 18..21 -> "Evening"
            else -> "Night"
        }
        
        // Generate creative name based on activity type
        return when (exerciseTypeCode) {
            1001, 11007 -> { // Running, Treadmill
                when {
                    distanceKm >= 42 -> "Marathon Run 🏆"
                    distanceKm >= 21 -> "Half Marathon 🎯"
                    distanceKm >= 10 -> "${String.format("%.0f", distanceKm)}K Run"
                    distanceKm >= 5 -> "5K Run"
                    distanceKm >= 1 -> "$timePrefix Jog"
                    else -> "$timePrefix Run"
                }
            }
            1002 -> { // Walking
                when {
                    distanceKm >= 10 -> "Epic ${String.format("%.0f", distanceKm)}K Walk"
                    distanceKm >= 5 -> "${String.format("%.0f", distanceKm)}K Walk"
                    else -> "$timePrefix Stroll"
                }
            }
            3001 -> { // Hiking
                when {
                    distanceKm >= 15 -> "Epic Hike"
                    distanceKm >= 10 -> "Long Hike"
                    else -> "$timePrefix Hike"
                }
            }
            14001, 14002, 15001, 15003 -> { // Cycling variants
                when {
                    distanceKm >= 160 -> "Gran Fondo 🚴"  // 100+ miles
                    distanceKm >= 100 -> "Century Ride 🚴"
                    distanceKm >= 50 -> "${String.format("%.0f", distanceKm)}K Ride"
                    distanceKm >= 20 -> "$timePrefix Ride"
                    else -> "Quick Spin"
                }
            }
            8001 -> { // Swimming
                when {
                    distanceKm >= 2 -> "Long Swim"
                    distanceKm >= 1 -> "${String.format("%.1f", distanceKm)}K Swim"
                    else -> "$timePrefix Swim"
                }
            }
            10001 -> "$timePrefix Yoga" // Yoga
            2001 -> { // Strength training
                when {
                    calories >= 500 -> "Intense Workout 💪"
                    calories >= 300 -> "Strength Session"
                    else -> "$timePrefix Weights"
                }
            }
            13001 -> "$timePrefix Elliptical" // Elliptical
            6001 -> "$timePrefix Climb" // Rock climbing
            7001 -> "$timePrefix Row" // Rowing
            9001 -> "$timePrefix Skate" // Ice skating
            12001 -> "$timePrefix Ski" // Skiing
            12002 -> "$timePrefix Snowboard" // Snowboarding
            16001 -> "$timePrefix Stairs" // Stair climbing
            else -> "$timePrefix Workout"
        }
    }
    
    private fun extractDistance(exerciseData: HealthDataPoint): Float {
        return try {
            var totalDistance = 0.0
            val sessions = exerciseData.getValue(DataType.ExerciseType.SESSIONS)
            if (sessions is List<*>) {
                sessions.forEach { session ->
                    session?.let { sessionObj ->
                        try {
                            val getDistanceMethod = sessionObj.javaClass.getMethod("getDistance")
                            val distanceResult = getDistanceMethod.invoke(sessionObj)
                            val distance = when (distanceResult) {
                                is Double -> distanceResult
                                is Float -> distanceResult.toDouble()
                                is Number -> distanceResult.toDouble()
                                else -> 0.0
                            }
                            totalDistance += distance
                        } catch (e: Exception) {
                            // Ignore
                        }
                    }
                }
            }
            totalDistance.toFloat()
        } catch (e: Exception) {
            0f
        }
    }
    
    private fun extractDuration(exerciseData: HealthDataPoint): Long {
        return try {
            val endTime = exerciseData.endTime?.toEpochMilli() ?: 0
            val startTime = exerciseData.startTime.toEpochMilli()
            endTime - startTime
        } catch (e: Exception) {
            0L
        }
    }
    
    private fun extractCalories(exerciseData: HealthDataPoint): Float {
        return try {
            var totalCalories = 0.0
            val sessions = exerciseData.getValue(DataType.ExerciseType.SESSIONS)
            if (sessions is List<*>) {
                sessions.forEach { session ->
                    session?.let { sessionObj ->
                        try {
                            val getCaloriesMethod = sessionObj.javaClass.getMethod("getCalories")
                            val caloriesResult = getCaloriesMethod.invoke(sessionObj)
                            val calories = when (caloriesResult) {
                                is Double -> caloriesResult
                                is Float -> caloriesResult.toDouble()
                                is Number -> caloriesResult.toDouble()
                                else -> 0.0
                            }
                            totalCalories += calories
                        } catch (e: Exception) {
                            // Ignore
                        }
                    }
                }
            }
            totalCalories.toFloat()
        } catch (e: Exception) {
            0f
        }
    }
    
    fun getExerciseType(exerciseData: HealthDataPoint): Int? {
        return try {
            val exerciseType = exerciseData.getValue(DataType.ExerciseType.EXERCISE_TYPE)
            if (exerciseType != null) {
                // Get the ordinal value of the enum
                val ordinalMethod = exerciseType.javaClass.getMethod("ordinal")
                ordinalMethod.invoke(exerciseType) as? Int
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e("GpxUtils", "Error getting exercise type", e)
            null
        }
    }
    
    fun generateGpxContent(exerciseData: HealthDataPoint): String {
        val locationPoints = getLocationData(exerciseData)
        val exerciseType = exerciseData.getValue(DataType.ExerciseType.EXERCISE_TYPE)
        val exerciseTypeName = exerciseType?.name ?: "Exercise"
        val startTime = exerciseData.startTime.toEpochMilli()
        val exerciseMetadata = extractExerciseMetadata(exerciseData)
        
        return buildGpxContent(locationPoints, exerciseTypeName, startTime, exerciseMetadata)
    }
}

package com.syncingship.app.utils

import android.content.Context
import com.samsung.android.sdk.health.data.data.HealthDataPoint
import com.samsung.android.sdk.health.data.request.DataType

/**
 * Centralized utilities for exercise data extraction and mapping
 */
object ExerciseUtils {
    
    /**
     * Extract exercise type name from HealthDataPoint
     * Returns the exercise type as a string (e.g., "WALKING", "CYCLING")
     */
    fun getExerciseType(exerciseData: HealthDataPoint): String {
        return try {
            val exerciseType = exerciseData.getValue(DataType.ExerciseType.EXERCISE_TYPE)
            exerciseType?.toString() ?: "UNKNOWN"
        } catch (e: Exception) {
            "UNKNOWN"
        }
    }
    
    /**
     * Extract total distance from exercise sessions in meters
     */
    fun getDistance(exerciseData: HealthDataPoint): Float {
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
                            // Ignore individual session errors
                        }
                    }
                }
            }
            totalDistance.toFloat()
        } catch (e: Exception) {
            0f
        }
    }
    
    /**
     * Extract total calories from exercise sessions
     */
    fun getCalories(exerciseData: HealthDataPoint): Float {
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
                            // Ignore individual session errors
                        }
                    }
                }
            }
            totalCalories.toFloat()
        } catch (e: Exception) {
            0f
        }
    }
    
    /**
     * Map Samsung Health exercise type to Strava activity type
     * Handles both string names (e.g., "WALKING") and is case-insensitive
     */
    fun mapToStravaActivityType(exerciseType: String?): String {
        if (exerciseType.isNullOrBlank()) {
            return "Workout"
        }
        
        return when (exerciseType.trim().uppercase()) {
            "RUNNING", "RUN" -> "Run"
            "CYCLING", "BIKE", "BIKING", "INDOOR_CYCLING", "MOUNTAIN_BIKING", "SPINNING" -> "Ride"
            "WALKING", "WALK" -> "Walk"
            "HIKING", "HIKE" -> "Hike"
            "SWIMMING", "SWIM" -> "Swim"
            "YOGA" -> "Yoga"
            "STRENGTH_TRAINING", "WEIGHT_TRAINING", "WEIGHTS" -> "WeightTraining"
            "ELLIPTICAL" -> "Elliptical"
            "ROCK_CLIMBING", "CLIMBING" -> "RockClimbing"
            "ROWING", "ROW" -> "Rowing"
            "ICE_SKATING", "SKATING" -> "IceSkate"
            "SKIING", "SKI" -> "AlpineSki"
            "SNOWBOARDING", "SNOWBOARD" -> "Snowboard"
            "STAIR_CLIMBING", "STAIRS" -> "StairStepper"
            "TREADMILL" -> "Run"
            "UNKNOWN" -> "Workout"
            else -> "Workout" // Default for unrecognized types
        }
    }
    
    /**
     * Determine if an activity should be muted (hidden from followers' home feed)
     * based on distance thresholds configured in preferences
     * 
     * @param distanceMeters Total distance in meters
     * @param exerciseType Exercise type string (e.g., "WALKING", "CYCLING")
     * @param context Android context to access preferences
     * @return true if activity should be muted, false otherwise
     */
    fun shouldMuteActivity(
        distanceMeters: Float,
        exerciseType: String?,
        context: Context
    ): Boolean {
        try {
            if (distanceMeters <= 0) {
                return false // Don't mute if no distance data
            }
            
            if (exerciseType.isNullOrBlank()) {
                return false // Don't mute if type is unknown
            }
            
            val distanceKm = distanceMeters / 1000f
            val syncPreferences = SyncPreferences(context)
            
            return when (exerciseType.trim().uppercase()) {
                "WALKING", "WALK" -> {
                    val minDistance = syncPreferences.minWalkDistanceKm
                    distanceKm < minDistance
                }
                "CYCLING", "BIKE", "BIKING", "INDOOR_CYCLING", "MOUNTAIN_BIKING", "SPINNING" -> {
                    val minDistance = syncPreferences.minCycleDistanceKm
                    distanceKm < minDistance
                }
                else -> false // Don't mute other activity types
            }
        } catch (e: Exception) {
            return false
        }
    }
}

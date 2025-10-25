/*
 * Copyright (C) 2024 Samsung Electronics Co., Ltd. All rights reserved
 */
package com.syncingship.app.adapters

import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import com.syncingship.app.R
import com.syncingship.app.databinding.ExerciseListItemBinding
import com.syncingship.app.utils.GpxUtils
import com.syncingship.app.utils.StravaUploader
import com.syncingship.app.utils.ExerciseUtils
import android.util.Log
import com.samsung.android.sdk.health.data.data.HealthDataPoint
import com.samsung.android.sdk.health.data.request.DataType
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class ExerciseAdapter : RecyclerView.Adapter<ExerciseAdapter.ExerciseViewHolder>() {

    private val exerciseDataList = mutableListOf<HealthDataPoint>()
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExerciseViewHolder {
        val binding: ExerciseListItemBinding = DataBindingUtil.inflate(
            LayoutInflater.from(parent.context),
            R.layout.exercise_list_item,
            parent,
            false
        )
        return ExerciseViewHolder(binding)
    }

    override fun getItemCount(): Int = exerciseDataList.size

    override fun onBindViewHolder(holder: ExerciseViewHolder, position: Int) {
        holder.bind(exerciseDataList[position])
    }

    fun updateList(exerciseList: List<HealthDataPoint>) {
        exerciseDataList.clear()
        exerciseDataList.addAll(exerciseList)
        notifyDataSetChanged()
    }

    class ExerciseViewHolder(private val binding: ExerciseListItemBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(exerciseData: HealthDataPoint) {
            // Debug: Log the HealthDataPoint for analysis
            Log.d("ExerciseAdapter", "=== BIND METHOD CALLED ===")
            Log.d("ExerciseAdapter", "Exercise HealthDataPoint: $exerciseData")
            Log.d("ExerciseAdapter", "Start time: ${exerciseData.startTime}")
            Log.d("ExerciseAdapter", "End time: ${exerciseData.endTime}")
            
            // Real data: Start time from HealthDataPoint
            binding.startTime.text = SimpleDateFormat("HH:mm", Locale.getDefault())
                .format(Date(exerciseData.startTime.toEpochMilli()))
            
            // Real data: Exercise type using Samsung Health constants
            val exerciseType = ExerciseUtils.getExerciseType(exerciseData)
            binding.exerciseType.text = exerciseType
            
            // Real data: Duration - Calculate from start/end times since DURATION field doesn't exist
            val duration = exerciseData.endTime?.let { endTime ->
                val calculatedDurationMs = endTime.toEpochMilli() - exerciseData.startTime.toEpochMilli()
                val durationMinutes = calculatedDurationMs / (60 * 1000)
                "${durationMinutes}m"
            } ?: "N/A"
            binding.duration.text = duration
            
            // Extract exercise session data - now we know the structure!
            var totalCalories = 0.0
            var totalDistance = 0.0
            
            try {
                val sessions = exerciseData.getValue(DataType.ExerciseType.SESSIONS)
                Log.d("ExerciseAdapter", "Sessions data: $sessions")
                
                if (sessions is List<*>) {
                    val sessionCount = sessions.size
                    Log.d("ExerciseAdapter", "Found $sessionCount exercise sessions")
                    
                    sessions.forEach { session ->
                        session?.let { sessionObj ->
                            try {
                                // Extract calories using reflection
                                val getCaloriesMethod = sessionObj.javaClass.getMethod("getCalories")
                                val caloriesResult = getCaloriesMethod.invoke(sessionObj)
                                val calories = when (caloriesResult) {
                                    is Double -> caloriesResult
                                    is Float -> caloriesResult.toDouble()
                                    is Number -> caloriesResult.toDouble()
                                    else -> 0.0
                                }
                                totalCalories += calories
                                
                                // Extract distance using reflection
                                val getDistanceMethod = sessionObj.javaClass.getMethod("getDistance")
                                val distanceResult = getDistanceMethod.invoke(sessionObj)
                                val distance = when (distanceResult) {
                                    is Double -> distanceResult
                                    is Float -> distanceResult.toDouble()
                                    is Number -> distanceResult.toDouble()
                                    else -> 0.0
                                }
                                totalDistance += distance

                                Log.d("ExerciseAdapter", "Session - Calories: $calories, Distance: $distance meters")
                            } catch (e: Exception) {
                                Log.e("ExerciseAdapter", "Error extracting session data", e)
                            }
                        }
                    }
                    
                    // Display the extracted data
                    binding.calories.text = if (totalCalories > 0) "${totalCalories.toInt()} cal" else "N/A"
                    
                    // Convert meters to kilometers for display
                    binding.distance.text = if (totalDistance > 0) {
                        val distanceKm = totalDistance / 1000.0
                        String.format("%.2f km", distanceKm)
                    } else "N/A"
                    
                    Log.d("ExerciseAdapter", "Total - Calories: ${totalCalories.toInt()}, Distance: ${String.format("%.2f", totalDistance/1000)} km")
                    
                } else {
                    binding.calories.text = "No sessions"
                    binding.distance.text = "No sessions"
                }
                
            } catch (e: Exception) {
                Log.e("ExerciseAdapter", "Error extracting session data: ${e.message}")
                binding.calories.text = "Error"
                binding.distance.text = "Error"
            }
            
            // Check if exercise has location data and show/hide download button accordingly
            setupDownloadButton(exerciseData)
            
            // Setup Strava upload button
            setupStravaUploadButton(exerciseData)
            
            // Display location data information
            displayLocationData(exerciseData)
        }
        
        private fun setupDownloadButton(exerciseData: HealthDataPoint) {
            try {
                Log.d("ExerciseAdapter", "=== Setting up download button ===")
                Log.d("ExerciseAdapter", "About to call GpxUtils.hasLocationData()...")
                val hasLocationData = GpxUtils.hasLocationData(exerciseData)
                Log.d("ExerciseAdapter", "GpxUtils returned: $hasLocationData")
                Log.d("ExerciseAdapter", "Exercise has location data: $hasLocationData")
                
                if (hasLocationData) {
                    binding.downloadGpxButton.visibility = View.VISIBLE
                    binding.downloadGpxButton.setOnClickListener {
                        Log.d("ExerciseAdapter", "GPX download button clicked!")
                        handleGpxDownload(exerciseData)
                    }
                    Log.d("ExerciseAdapter", "Download GPX button made VISIBLE")
                } else {
                    binding.downloadGpxButton.visibility = View.GONE
                    Log.d("ExerciseAdapter", "Download GPX button hidden - no location data")
                }
            } catch (e: Exception) {
                Log.e("ExerciseAdapter", "Error setting up download button", e)
            }
        }
        
        private fun setupStravaUploadButton(exerciseData: HealthDataPoint) {
            try {
                val context = binding.root.context
                val hasLocationData = GpxUtils.hasLocationData(exerciseData)
                
                if (hasLocationData) {
                    binding.uploadStravaButton.visibility = View.VISIBLE
                    binding.uploadStravaButton.setOnClickListener {
                        handleStravaUpload(exerciseData)
                    }
                    Log.d("ExerciseAdapter", "Strava upload button made VISIBLE")
                } else {
                    binding.uploadStravaButton.visibility = View.GONE
                    Log.d("ExerciseAdapter", "Strava upload button hidden - no location data")
                }
            } catch (e: Exception) {
                Log.e("ExerciseAdapter", "Error setting up Strava upload button", e)
            }
        }
        
        private fun handleStravaUpload(exerciseData: HealthDataPoint) {
            val context = binding.root.context
            
            // Check if context is a LifecycleOwner (Activity or Fragment)
            if (context !is LifecycleOwner) {
                Toast.makeText(context, "Unable to upload from this context", Toast.LENGTH_SHORT).show()
                return
            }
            
            val stravaUploader = StravaUploader(context)
            
            // Check if authenticated
            if (!stravaUploader.isAuthenticated()) {
                Toast.makeText(
                    context,
                    context.getString(R.string.strava_auth_required),
                    Toast.LENGTH_SHORT
                ).show()
                return
            }
            
            // Show uploading message
            Toast.makeText(
                context,
                context.getString(R.string.uploading_to_strava),
                Toast.LENGTH_SHORT
            ).show()
            
            // Disable button during upload
            binding.uploadStravaButton.isEnabled = false
            
            // Upload to Strava
            context.lifecycleScope.launch {
                val result = stravaUploader.uploadExercise(exerciseData)
                
                // Re-enable button
                binding.uploadStravaButton.isEnabled = true
                
                result.onSuccess { message ->
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    Log.i("ExerciseAdapter", "Strava upload successful")
                }.onFailure { error ->
                    val errorMessage = error.message ?: context.getString(R.string.upload_failed)
                    Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                    Log.e("ExerciseAdapter", "Strava upload failed", error)
                }
            }
        }
        
        private fun displayLocationData(exerciseData: HealthDataPoint) {
            try {
                Log.d("ExerciseAdapter", "Extracting location data...")
                
                // Get location data from sessions -> route
                val locationPoints = mutableListOf<com.samsung.android.sdk.health.data.data.entries.ExerciseLocation>()
                val sessions = exerciseData.getValue(DataType.ExerciseType.SESSIONS)
                
                if (sessions is List<*>) {
                    sessions.forEach { session ->
                        session?.let { sessionObj ->
                            try {
                                val getRouteMethod = sessionObj.javaClass.getMethod("getRoute")
                                val route = getRouteMethod.invoke(sessionObj)
                                if (route is List<*>) {
                                    route.forEach { location ->
                                        Log.d("ExerciseAdapter", "Extracted location object: $location")
                                        if (location is com.samsung.android.sdk.health.data.data.entries.ExerciseLocation) {
                                            locationPoints.add(location)
                                        }
                                    }
                                }
                            } catch (e: Exception) {
                                Log.e("ExerciseAdapter", "Error extracting route from session", e)
                            }
                        }
                    }
                }
                
                if (locationPoints.isNotEmpty()) {
                    binding.locationLayout.visibility = View.VISIBLE
                    
                    // Display location information
                    val firstPoint = locationPoints.first()
                    val lastPoint = locationPoints.last()
                    
                    val locationInfo = buildString {
                        append("GPS Points: ${locationPoints.size}\n")
                        append("Start: ${String.format("%.6f", firstPoint.latitude)}, ${String.format("%.6f", firstPoint.longitude)}\n")
                        
                        if (locationPoints.size > 1) {
                            append("End: ${String.format("%.6f", lastPoint.latitude)}, ${String.format("%.6f", lastPoint.longitude)}")
                        }
                        
                        // Calculate elevation gain if altitude data is available
                        val altitudes = locationPoints.mapNotNull { it.altitude }
                        if (altitudes.isNotEmpty()) {
                            val minAlt = altitudes.minOrNull() ?: 0.0f
                            val maxAlt = altitudes.maxOrNull() ?: 0.0f
                            val elevationGain = maxAlt - minAlt
                            if (elevationGain > 0) {
                                append("\nElevation Gain: ${String.format("%.0f", elevationGain)} m")
                            }
                        }
                    }
                    
                    binding.locationInfo.text = locationInfo
                    Log.d("ExerciseAdapter", "Location data displayed: ${locationPoints.size} points")
                } else {
                    binding.locationLayout.visibility = View.GONE
                    Log.d("ExerciseAdapter", "No location data to display")
                }
            } catch (e: Exception) {
                Log.e("ExerciseAdapter", "Error displaying location data", e)
                binding.locationLayout.visibility = View.GONE
            }
        }
        
        private fun handleGpxDownload(exerciseData: HealthDataPoint) {
            val context = binding.root.context
            
            // Check permissions for older Android versions
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.WRITE_EXTERNAL_STORAGE) 
                    != PackageManager.PERMISSION_GRANTED) {
                    
                    // Request permission if context is an Activity
                    if (context is Activity) {
                        ActivityCompat.requestPermissions(
                            context,
                            arrayOf(android.Manifest.permission.WRITE_EXTERNAL_STORAGE),
                            REQUEST_WRITE_STORAGE_PERMISSION
                        )
                        return
                    } else {
                        Toast.makeText(
                            context, 
                            "Storage permission required to save GPX file", 
                            Toast.LENGTH_SHORT
                        ).show()
                        return
                    }
                }
            }
            
            // Create and save GPX file
            try {
                val gpxFile = GpxUtils.createGpxFile(context, exerciseData)
                
                if (gpxFile != null) {
                    val message = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        "GPX file saved: ${gpxFile.name}"
                    } else {
                        "GPX file saved to Downloads: ${gpxFile.name}"
                    }
                    
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    Log.i("ExerciseAdapter", "GPX file created: ${gpxFile.absolutePath}")
                } else {
                    Toast.makeText(
                        context, 
                        "Failed to create GPX file", 
                        Toast.LENGTH_SHORT
                    ).show()
                    Log.w("ExerciseAdapter", "Failed to create GPX file for exercise")
                }
            } catch (e: Exception) {
                Toast.makeText(
                    context, 
                    "Error creating GPX file: ${e.message}", 
                    Toast.LENGTH_SHORT
                ).show()
                Log.e("ExerciseAdapter", "Error creating GPX file", e)
            }
        }
        
        private fun getExerciseTypeName(exerciseType: DataType.ExerciseType.PredefinedExerciseType?): String {
            return exerciseType?.name ?: "Exercise"
        }
        
        companion object {
            private const val REQUEST_WRITE_STORAGE_PERMISSION = 1001
        }
    }
}

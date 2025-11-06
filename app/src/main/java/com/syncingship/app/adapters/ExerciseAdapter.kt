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
import android.widget.TextView
import android.widget.ImageView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.syncingship.app.R
import com.syncingship.app.utils.GpxUtils
import com.syncingship.app.utils.StravaUploader
import com.syncingship.app.utils.ExerciseUtils
import android.util.Log
import com.samsung.android.sdk.health.data.data.HealthDataPoint
import com.samsung.android.sdk.health.data.request.DataType
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class ExerciseAdapter : RecyclerView.Adapter<ExerciseAdapter.ExerciseViewHolder>() {

    private val exerciseDataList = mutableListOf<HealthDataPoint>()
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExerciseViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_exercise, parent, false)
        Log.d("ExerciseAdapter", "onCreateViewHolder - inflated view: $view")
        
        // Deep inspection of the view hierarchy
        fun inspectView(v: View, depth: Int = 0) {
            val indent = "  ".repeat(depth)
            val idName = try {
                if (v.id != View.NO_ID) view.context.resources.getResourceEntryName(v.id) else "NO_ID"
            } catch (e: Exception) {
                "INVALID_ID"
            }
            Log.d("ExerciseAdapter", "$indent${v.javaClass.simpleName} id=$idName")
            if (v is ViewGroup) {
                for (i in 0 until v.childCount) {
                    inspectView(v.getChildAt(i), depth + 1)
                }
            }
        }
        inspectView(view)
        
        return ExerciseViewHolder(view)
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

    class ExerciseViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        private val tvExerciseType: TextView
        private val tvExerciseEmoji: TextView
        private val tvStartTime: TextView
        private val tvDuration: TextView
        private val tvDistance: TextView
        private val tvCalories: TextView
        private val tvExerciseSyncStatus: TextView?
        private val btnDownloadGpx: MaterialButton
        private val btnSyncToStrava: MaterialButton
        
        init {
            Log.d("ExerciseAdapter", "ExerciseViewHolder init - itemView: $itemView")
            tvExerciseType = itemView.findViewById(R.id.tv_exercise_type) ?: run {
                Log.e("ExerciseAdapter", "tv_exercise_type is NULL!")
                throw NullPointerException("tv_exercise_type not found")
            }
            tvExerciseEmoji = itemView.findViewById(R.id.tv_exercise_emoji) ?: run {
                Log.e("ExerciseAdapter", "tv_exercise_emoji is NULL!")
                throw NullPointerException("tv_exercise_emoji not found")
            }
            tvStartTime = itemView.findViewById(R.id.tv_start_time) ?: run {
                Log.e("ExerciseAdapter", "tv_start_time is NULL!")
                throw NullPointerException("tv_start_time not found")
            }
            tvDuration = itemView.findViewById(R.id.tv_duration) ?: run {
                Log.e("ExerciseAdapter", "tv_duration is NULL!")
                throw NullPointerException("tv_duration not found")
            }
            tvDistance = itemView.findViewById(R.id.tv_distance) ?: run {
                Log.e("ExerciseAdapter", "tv_distance is NULL!")
                throw NullPointerException("tv_distance not found")
            }
            tvCalories = itemView.findViewById(R.id.tv_calories) ?: run {
                Log.e("ExerciseAdapter", "tv_calories is NULL!")
                throw NullPointerException("tv_calories not found")
            }
            // Sync status badge - TODO: Uncomment when R.id is generated properly
            // tvExerciseSyncStatus = itemView.findViewById(R.id.exercise_item_sync_status)
            tvExerciseSyncStatus = null // Placeholder for now
            btnDownloadGpx = itemView.findViewById(R.id.btn_download_gpx) ?: run {
                Log.e("ExerciseAdapter", "btn_download_gpx is NULL!")
                throw NullPointerException("btn_download_gpx not found")
            }
            btnSyncToStrava = itemView.findViewById(R.id.btn_sync_to_strava) ?: run {
                Log.e("ExerciseAdapter", "btn_sync_to_strava is NULL!")
                throw NullPointerException("btn_sync_to_strava not found")
            }
        }

        fun bind(exerciseData: HealthDataPoint) {
            // Debug: Log the HealthDataPoint for analysis
            Log.d("ExerciseAdapter", "=== BIND METHOD CALLED ===")
            Log.d("ExerciseAdapter", "Exercise HealthDataPoint: $exerciseData")
            Log.d("ExerciseAdapter", "Start time: ${exerciseData.startTime}")
            Log.d("ExerciseAdapter", "End time: ${exerciseData.endTime}")
            
            // Real data: Start time from HealthDataPoint
            tvStartTime.text = SimpleDateFormat("HH:mm", Locale.getDefault())
                .format(Date(exerciseData.startTime.toEpochMilli()))
            
            // Real data: Exercise type using Samsung Health constants
            val exerciseType = ExerciseUtils.getExerciseType(exerciseData)
            tvExerciseType.text = exerciseType
            
            // Set exercise emoji based on type
            Log.d("ExerciseAdapter", "Determining emoji for exercise type: $exerciseType")
            tvExerciseEmoji.text = ExerciseUtils.getExerciseEmoji(exerciseType)
            
            // Real data: Duration - Calculate from start/end times since DURATION field doesn't exist
            val duration = exerciseData.endTime?.let { endTime ->
                val calculatedDurationMs = endTime.toEpochMilli() - exerciseData.startTime.toEpochMilli()
                val durationMinutes = calculatedDurationMs / (60 * 1000)
                "${durationMinutes}m"
            } ?: "N/A"
            tvDuration.text = duration
            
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
                    tvCalories.text = if (totalCalories > 0) "${totalCalories.toInt()}" else "N/A"
                    
                    // Convert meters to kilometers for display
                    tvDistance.text = if (totalDistance > 0) {
                        val distanceKm = totalDistance / 1000.0
                        String.format("%.2f km", distanceKm)
                    } else "N/A"
                    
                    Log.d("ExerciseAdapter", "Total - Calories: ${totalCalories.toInt()}, Distance: ${String.format("%.2f", totalDistance/1000)} km")
                    
                } else {
                    tvCalories.text = "N/A"
                    tvDistance.text = "N/A"
                }
                
            } catch (e: Exception) {
                Log.e("ExerciseAdapter", "Error extracting session data: ${e.message}")
                tvCalories.text = "N/A"
                tvDistance.text = "N/A"
            }
            
            // Check if exercise has location data and show/hide buttons accordingly
            val hasLocationData = GpxUtils.hasLocationData(exerciseData)
            setupDownloadButton(exerciseData, hasLocationData)
            setupStravaUploadButton(exerciseData, hasLocationData)
        }
        
        private fun setupDownloadButton(exerciseData: HealthDataPoint, hasLocationData: Boolean) {
            try {
                Log.d("ExerciseAdapter", "=== Setting up download button ===")
                Log.d("ExerciseAdapter", "Exercise has location data: $hasLocationData")
                
                if (hasLocationData) {
                    btnDownloadGpx.visibility = View.VISIBLE
                    btnDownloadGpx.setOnClickListener {
                        Log.d("ExerciseAdapter", "GPX download button clicked!")
                        handleGpxDownload(exerciseData)
                    }
                    Log.d("ExerciseAdapter", "Download GPX button made VISIBLE")
                } else {
                    btnDownloadGpx.visibility = View.GONE
                    Log.d("ExerciseAdapter", "Download GPX button hidden - no location data")
                }
            } catch (e: Exception) {
                Log.e("ExerciseAdapter", "Error setting up download button", e)
            }
        }
        
        private fun setupStravaUploadButton(exerciseData: HealthDataPoint, hasLocationData: Boolean) {
            try {
                if (hasLocationData) {
                    btnSyncToStrava.visibility = View.VISIBLE
                    btnSyncToStrava.setOnClickListener {
                        handleStravaUpload(exerciseData)
                    }
                    Log.d("ExerciseAdapter", "Strava upload button made VISIBLE")
                } else {
                    btnSyncToStrava.visibility = View.GONE
                    Log.d("ExerciseAdapter", "Strava upload button hidden - no location data")
                }
            } catch (e: Exception) {
                Log.e("ExerciseAdapter", "Error setting up Strava upload button", e)
            }
        }
        
        private fun handleStravaUpload(exerciseData: HealthDataPoint) {
            val context = itemView.context
            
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
            btnSyncToStrava.isEnabled = false
            
            // Upload to Strava
            context.lifecycleScope.launch {
                val result = stravaUploader.uploadExercise(exerciseData)
                
                // Re-enable button
                btnSyncToStrava.isEnabled = true
                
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
        
        private fun handleGpxDownload(exerciseData: HealthDataPoint) {
            val context = itemView.context
            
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

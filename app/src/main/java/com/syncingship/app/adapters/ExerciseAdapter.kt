/*
 * Copyright (C) 2024 Samsung Electronics Co., Ltd. All rights reserved
 */
package com.syncingship.app.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.databinding.DataBindingUtil
import androidx.recyclerview.widget.RecyclerView
import com.syncingship.app.R
import com.syncingship.app.databinding.ExerciseListItemBinding
import android.util.Log
import com.samsung.android.sdk.health.data.data.HealthDataPoint
import com.samsung.android.sdk.health.data.request.DataType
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
            Log.d("ExerciseAdapter", "Exercise HealthDataPoint: $exerciseData")
            Log.d("ExerciseAdapter", "Start time: ${exerciseData.startTime}")
            Log.d("ExerciseAdapter", "End time: ${exerciseData.endTime}")
            
            // Real data: Start time from HealthDataPoint
            binding.startTime.text = SimpleDateFormat("HH:mm", Locale.getDefault())
                .format(Date(exerciseData.startTime.toEpochMilli()))
            
            // Real data: Exercise type using Samsung Health constants
            val exerciseType = exerciseData.getValue(DataType.ExerciseType.EXERCISE_TYPE)
            binding.exerciseType.text = getExerciseTypeName(exerciseType)
            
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
        }

        private fun getExerciseTypeName(exerciseType: DataType.ExerciseType.PredefinedExerciseType?): String {
            return exerciseType?.name ?: "Exercise"
        }

    }
}

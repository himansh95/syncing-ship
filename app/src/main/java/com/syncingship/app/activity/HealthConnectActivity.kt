package com.syncingship.app.activity

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.databinding.DataBindingUtil
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.lifecycle.lifecycleScope
import com.syncingship.app.R
import com.syncingship.app.databinding.ActivityHealthConnectBinding
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZonedDateTime

class HealthConnectActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityHealthConnectBinding
    private lateinit var healthConnectClient: HealthConnectClient
    
    private val PERMISSIONS = setOf(
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class)
    )
    
    // Exercise type names mapping
    private fun getExerciseTypeName(type: Int): String {
        return when (type) {
            1 -> "Back extension"
            2 -> "Badminton"
            3 -> "Barbell shoulder press"
            4 -> "Baseball"
            5 -> "Basketball"
            6 -> "Bench press"
            7 -> "Bench sit up"
            8 -> "Biking"
            9 -> "Biking, stationary"
            10 -> "Boot camp"
            11 -> "Boxing"
            12 -> "Burpee"
            13 -> "Calisthenics"
            14 -> "Cricket"
            15 -> "Crunch"
            16 -> "Dancing"
            17 -> "Deadlift"
            18 -> "Dumbbell curl (bicep)"
            19 -> "Elliptical"
            20 -> "Exercise class"
            21 -> "Fencing"
            22 -> "Football (American)"
            23 -> "Football (Australian)"
            24 -> "Forward twist"
            25 -> "Frisbee"
            26 -> "Golf"
            27 -> "Guided breathing"
            28 -> "Gymnastics"
            29 -> "Handball"
            30 -> "High intensity interval training"
            31 -> "Hiking"
            32 -> "Ice hockey"
            33 -> "Ice skating"
            34 -> "Jumping jack"
            35 -> "Jump rope"
            36 -> "Kayaking"
            37 -> "Kettlebell swing"
            38 -> "Kickboxing"
            39 -> "Kitesurfing"
            40 -> "Lat pull-down"
            41 -> "Lunge"
            42 -> "Martial arts"
            43 -> "Meditation"
            44 -> "Paddling"
            45 -> "Para gliding"
            46 -> "Pilates"
            47 -> "Plank"
            48 -> "Racquetball"
            49 -> "Rock climbing"
            50 -> "Roller hockey"
            51 -> "Roller skating"
            52 -> "Rowing"
            53 -> "Rowing machine"
            54 -> "Rugby"
            55 -> "Running"
            56 -> "Running on sand"
            57 -> "Running, treadmill"
            58 -> "Sailing"
            59 -> "Scuba diving"
            60 -> "Skating"
            61 -> "Skiing"
            62 -> "Snowboarding"
            63 -> "Snowshoeing"
            64 -> "Soccer"
            65 -> "Softball"
            66 -> "Squash"
            67 -> "Squat"
            68 -> "Stair climbing"
            69 -> "Stair climbing machine"
            70 -> "Strength training"
            71 -> "Stretching"
            72 -> "Surfing"
            73 -> "Swimming, open water"
            74 -> "Swimming, pool"
            75 -> "Table tennis"
            76 -> "Tennis"
            77 -> "Upper twist"
            78 -> "Volleyball"
            79 -> "Walking"
            80 -> "Water polo"
            81 -> "Weightlifting"
            82 -> "Wheelchair"
            83 -> "Yoga"
            else -> "Unknown ($type)"
        }
    }
    
    // Use the permission contract properly
    private val requestPermissions = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        Log.d("HealthConnect", "Permissions result: $granted")
        lifecycleScope.launch {
            checkPermissionsAndLoadData()
        }
        if (granted.containsAll(PERMISSIONS)) {
            Toast.makeText(this, "All permissions granted!", Toast.LENGTH_SHORT).show()
        } else {
            val missing = PERMISSIONS - granted
            Toast.makeText(this, "Missing permissions: ${missing.size}", Toast.LENGTH_LONG).show()
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        binding = DataBindingUtil.setContentView(this, R.layout.activity_health_connect)
        
        // Check if Health Connect is available
        val availabilityStatus = HealthConnectClient.getSdkStatus(this)
        Log.d("HealthConnect", "SDK Status on create: $availabilityStatus")
        
        if (availabilityStatus == HealthConnectClient.SDK_UNAVAILABLE) {
            Toast.makeText(this, "Health Connect is not available on this device", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        
        if (availabilityStatus == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED) {
            Toast.makeText(this, "Please update Health Connect", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        
        healthConnectClient = HealthConnectClient.getOrCreate(this)
        
        setupViews()
        checkPermissionsAndLoadData()
    }
    
    private fun setupViews() {
        binding.btnRequestPermissions.setOnClickListener {
            requestHealthConnectPermissions()
        }
        
        binding.btnOpenHealthConnect.setOnClickListener {
            openHealthConnectSettings()
        }
        
        binding.btnLoadExercises.setOnClickListener {
            loadExerciseData()
        }
        
        binding.btnLoadSteps.setOnClickListener {
            loadStepsData()
        }
        
        binding.btnLoadHeartRate.setOnClickListener {
            loadHeartRateData()
        }
    }
    
    private fun openHealthConnectSettings() {
        try {
            // Open Health Connect app permissions specifically for this app
            val intent = Intent("androidx.health.ACTION_MANAGE_HEALTH_PERMISSIONS").apply {
                putExtra("android.intent.extra.PACKAGE_NAME", packageName)
            }
            startActivity(intent)
            Toast.makeText(this, "Grant permissions for Syncing Ship app", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Log.e("HealthConnect", "Failed to open Health Connect app permissions", e)
            // Try general Health Connect settings
            try {
                val intent = Intent("androidx.health.ACTION_HEALTH_CONNECT_SETTINGS")
                startActivity(intent)
                Toast.makeText(this, "Please find Syncing Ship in Connected Apps", Toast.LENGTH_LONG).show()
            } catch (e2: Exception) {
                // Try to open the Health Connect app directly
                try {
                    val intent = packageManager.getLaunchIntentForPackage("com.google.android.apps.healthdata")
                    if (intent != null) {
                        startActivity(intent)
                        Toast.makeText(this, "Please enable permissions in Health Connect", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(this, "Health Connect app not found", Toast.LENGTH_LONG).show()
                    }
                } catch (e3: Exception) {
                    Toast.makeText(this, "Unable to open Health Connect", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    
    private fun checkPermissionsAndLoadData() {
        lifecycleScope.launch {
            try {
                val granted = healthConnectClient.permissionController.getGrantedPermissions()
                Log.d("HealthConnect", "Currently granted permissions: $granted")
                
                if (granted.containsAll(PERMISSIONS)) {
                    binding.tvPermissionStatus.text = "Permissions: Granted ✓ (${granted.size}/${PERMISSIONS.size})"
                    loadHealthConnectData()
                } else {
                    val missing = PERMISSIONS - granted
                    binding.tvPermissionStatus.text = "Permissions: Missing ${missing.size} of ${PERMISSIONS.size}\nTap 'Request Permissions' to grant access"
                }
            } catch (e: Exception) {
                Log.e("HealthConnect", "Error checking permissions", e)
                binding.tvPermissionStatus.text = "Error checking permissions: ${e.message}"
            }
        }
    }
    
    private fun requestHealthConnectPermissions() {
        try {
            Log.d("HealthConnect", "Requesting permissions: $PERMISSIONS")
            Log.d("HealthConnect", "Package name: $packageName")
            
            // Directly launch the permission request
            requestPermissions.launch(PERMISSIONS)
            
        } catch (e: Exception) {
            Log.e("HealthConnect", "Error requesting permissions", e)
            Toast.makeText(this, "Error: ${e.message}\nTry 'Open Health Connect Settings' button", Toast.LENGTH_LONG).show()
        }
    }
    
    private fun loadHealthConnectData() {
        binding.tvDataStatus.text = "Ready to load data. Use buttons above."
    }
    
    private fun loadExerciseData() {
        lifecycleScope.launch {
            try {
                // Check permissions first
                val granted = healthConnectClient.permissionController.getGrantedPermissions()
                val exercisePermission = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
                
                if (!granted.contains(exercisePermission)) {
                    binding.tvDataStatus.text = "Permission denied. Please grant Exercise permission first."
                    return@launch
                }
                
                val startTime = ZonedDateTime.now().minusDays(30).toInstant()
                val endTime = Instant.now()
                
                binding.tvDataStatus.text = "Loading exercise data..."
                
                val response = healthConnectClient.readRecords(
                    ReadRecordsRequest(
                        ExerciseSessionRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
                    )
                )
                
                val exercises = response.records.sortedByDescending { it.startTime }
                
                val dataText = buildString {
                    appendLine("Exercise Sessions (Last 30 days): ${exercises.size}")
                    appendLine("(Showing newest first)")
                    appendLine()
                    appendLine("Note: GPS route data access requires READ_EXERCISE_ROUTES")
                    appendLine("permission and is only available if the source app")
                    appendLine("shared location data to Health Connect.")
                    appendLine()
                    exercises.take(10).forEach { exercise ->
                        val typeName = getExerciseTypeName(exercise.exerciseType)
                        appendLine("Exercise: $typeName")
                        appendLine("Type Code: ${exercise.exerciseType}")
                        appendLine("Start: ${exercise.startTime}")
                        appendLine("End: ${exercise.endTime}")
                        appendLine("Title: ${exercise.title ?: "N/A"}")
                        appendLine("Metadata ID: ${exercise.metadata.id}")
                        appendLine("---")
                    }
                    if (exercises.size > 10) {
                        appendLine("... and ${exercises.size - 10} more")
                    }
                }
                
                binding.tvDataStatus.text = dataText
                Log.d("HealthConnect", "Loaded ${exercises.size} exercise sessions")
                
            } catch (e: Exception) {
                val errorMsg = "Error loading exercises: ${e.message}"
                binding.tvDataStatus.text = errorMsg
                Log.e("HealthConnect", errorMsg, e)
            }
        }
    }
    
    private fun loadStepsData() {
        lifecycleScope.launch {
            try {
                // Check permissions first
                val granted = healthConnectClient.permissionController.getGrantedPermissions()
                val stepsPermission = HealthPermission.getReadPermission(StepsRecord::class)
                
                if (!granted.contains(stepsPermission)) {
                    binding.tvDataStatus.text = "Permission denied. Please grant Steps permission first."
                    return@launch
                }
                
                val startTime = ZonedDateTime.now().minusDays(7).toInstant()
                val endTime = Instant.now()
                
                binding.tvDataStatus.text = "Loading steps data..."
                
                val response = healthConnectClient.readRecords(
                    ReadRecordsRequest(
                        StepsRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
                    )
                )
                
                val steps = response.records.sortedByDescending { it.startTime }
                val totalSteps = steps.sumOf { it.count }
                
                val dataText = buildString {
                    appendLine("Steps (Last 7 days)")
                    appendLine("Total Steps: $totalSteps")
                    appendLine("Number of Records: ${steps.size}")
                    appendLine("(Showing newest first)")
                    appendLine()
                    steps.take(20).forEach { step ->
                        appendLine("Steps: ${step.count}")
                        appendLine("Time: ${step.startTime} to ${step.endTime}")
                        appendLine("---")
                    }
                    if (steps.size > 20) {
                        appendLine("... and ${steps.size - 20} more records")
                    }
                }
                
                binding.tvDataStatus.text = dataText
                Log.d("HealthConnect", "Loaded ${steps.size} step records, total: $totalSteps")
                
            } catch (e: Exception) {
                val errorMsg = "Error loading steps: ${e.message}"
                binding.tvDataStatus.text = errorMsg
                Log.e("HealthConnect", errorMsg, e)
            }
        }
    }
    
    private fun loadHeartRateData() {
        lifecycleScope.launch {
            try {
                // Check permissions first
                val granted = healthConnectClient.permissionController.getGrantedPermissions()
                val heartRatePermission = HealthPermission.getReadPermission(HeartRateRecord::class)
                
                if (!granted.contains(heartRatePermission)) {
                    binding.tvDataStatus.text = "Permission denied. Please grant Heart Rate permission first."
                    return@launch
                }
                
                val startTime = ZonedDateTime.now().minusDays(1).toInstant()
                val endTime = Instant.now()
                
                binding.tvDataStatus.text = "Loading heart rate data..."
                
                val response = healthConnectClient.readRecords(
                    ReadRecordsRequest(
                        HeartRateRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
                    )
                )
                
                val heartRates = response.records.sortedByDescending { it.startTime }
                
                val dataText = buildString {
                    appendLine("Heart Rate (Last 24 hours)")
                    appendLine("Number of Records: ${heartRates.size}")
                    appendLine("(Showing newest first)")
                    appendLine()
                    heartRates.take(20).forEach { hr ->
                        val samples = hr.samples
                        if (samples.isNotEmpty()) {
                            val avgBpm = samples.map { it.beatsPerMinute }.average()
                            appendLine("Avg BPM: ${avgBpm.toInt()}")
                            appendLine("Samples: ${samples.size}")
                            appendLine("Time: ${hr.startTime}")
                            appendLine("---")
                        }
                    }
                    if (heartRates.size > 20) {
                        appendLine("... and ${heartRates.size - 20} more records")
                    }
                }
                
                binding.tvDataStatus.text = dataText
                Log.d("HealthConnect", "Loaded ${heartRates.size} heart rate records")
                
            } catch (e: Exception) {
                val errorMsg = "Error loading heart rate: ${e.message}"
                binding.tvDataStatus.text = errorMsg
                Log.e("HealthConnect", errorMsg, e)
            }
        }
    }
}

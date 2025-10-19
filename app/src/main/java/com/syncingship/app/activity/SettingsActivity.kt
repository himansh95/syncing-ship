package com.syncingship.app.activity

import android.os.Bundle
import android.view.MenuItem
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.syncingship.app.R
import com.syncingship.app.utils.SyncPreferences

class SettingsActivity : AppCompatActivity() {
    
    private lateinit var syncPreferences: SyncPreferences
    private lateinit var tvWalkDistance: TextView
    private lateinit var tvCycleDistance: TextView
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        
        // Setup toolbar
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Settings"
        
        // Initialize preferences
        syncPreferences = SyncPreferences(this)
        
        // Find views
        tvWalkDistance = findViewById(R.id.tv_walk_distance)
        tvCycleDistance = findViewById(R.id.tv_cycle_distance)
        
        // Setup click listeners
        findViewById<LinearLayout>(R.id.layout_walk_distance).setOnClickListener {
            showDistanceDialog(
                title = "Minimum Walk Distance",
                currentValue = syncPreferences.minWalkDistanceKm,
                onSave = { newValue ->
                    syncPreferences.minWalkDistanceKm = newValue
                    updateWalkDistanceDisplay()
                }
            )
        }
        
        findViewById<LinearLayout>(R.id.layout_cycle_distance).setOnClickListener {
            showDistanceDialog(
                title = "Minimum Cycle Distance",
                currentValue = syncPreferences.minCycleDistanceKm,
                onSave = { newValue ->
                    syncPreferences.minCycleDistanceKm = newValue
                    updateCycleDistanceDisplay()
                }
            )
        }
        
        // Update displays
        updateWalkDistanceDisplay()
        updateCycleDistanceDisplay()
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    
    private fun updateWalkDistanceDisplay() {
        val distance = syncPreferences.minWalkDistanceKm
        tvWalkDistance.text = String.format("%.1f km", distance)
    }
    
    private fun updateCycleDistanceDisplay() {
        val distance = syncPreferences.minCycleDistanceKm
        tvCycleDistance.text = String.format("%.1f km", distance)
    }
    
    private fun showDistanceDialog(
        title: String,
        currentValue: Float,
        onSave: (Float) -> Unit
    ) {
        val editText = EditText(this).apply {
            setText(String.format("%.1f", currentValue))
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or 
                        android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            hint = "Distance in km"
            setPadding(50, 40, 50, 40)
        }
        
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage("Activities below this distance will be muted from Strava home feed")
            .setView(editText)
            .setPositiveButton("Save") { _, _ ->
                val text = editText.text.toString()
                val newValue = text.toFloatOrNull()
                if (newValue != null && newValue >= 0) {
                    onSave(newValue)
                } else {
                    Toast.makeText(
                        this,
                        "Please enter a valid distance",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}

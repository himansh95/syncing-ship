package com.syncingship.app.activity

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.syncingship.app.R
import com.syncingship.app.utils.FileLogger

class LogViewerActivity : AppCompatActivity() {
    
    private lateinit var fileLogger: FileLogger
    private lateinit var logTextView: TextView
    private lateinit var scrollView: ScrollView
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_log_viewer)
        
        fileLogger = FileLogger(this)
        
        logTextView = findViewById(R.id.logTextView)
        scrollView = findViewById(R.id.logScrollView)
        
        val refreshButton: Button = findViewById(R.id.btnRefreshLogs)
        val clearButton: Button = findViewById(R.id.btnClearLogs)
        val shareButton: Button = findViewById(R.id.btnShareLogs)
        
        refreshButton.setOnClickListener { loadLogs() }
        clearButton.setOnClickListener { clearLogs() }
        shareButton.setOnClickListener { shareLogs() }
        
        loadLogs()
    }
    
    private fun loadLogs() {
        val logs = fileLogger.getLogContents()
        
        if (logs.isEmpty()) {
            logTextView.text = "No logs available yet.\n\nLogs will appear here after background sync runs."
        } else {
            logTextView.text = logs
            scrollView.post {
                scrollView.fullScroll(ScrollView.FOCUS_DOWN)
            }
        }
        
        val sizeKB = fileLogger.getLogSizeKB()
        val path = fileLogger.getLogFilePath()
        supportActionBar?.subtitle = "Size: ${sizeKB}KB"
    }
    
    private fun clearLogs() {
        fileLogger.clearLogs()
        loadLogs()
        Toast.makeText(this, "Logs cleared", Toast.LENGTH_SHORT).show()
    }
    
    private fun shareLogs() {
        val logs = fileLogger.getLogContents()
        
        if (logs.isEmpty()) {
            Toast.makeText(this, "No logs to share", Toast.LENGTH_SHORT).show()
            return
        }
        
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Syncing Ship - Background Sync Logs")
            putExtra(Intent.EXTRA_TEXT, logs)
        }
        
        startActivity(Intent.createChooser(shareIntent, "Share logs via..."))
    }
}

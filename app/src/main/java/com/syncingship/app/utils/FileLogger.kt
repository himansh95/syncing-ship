package com.syncingship.app.utils

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

/**
 * Persistent file logger for debugging background operations
 * Logs are saved to app's external files directory for easy access
 */
class FileLogger(private val context: Context) {
    
    private val logFile: File
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
    
    companion object {
        private const val LOG_FILE_NAME = "background_sync_logs.txt"
        private const val MAX_LOG_SIZE = 5 * 1024 * 1024 // 5MB
        private const val TAG = "FileLogger"
    }
    
    init {
        // Use external files directory so logs can be accessed via file manager
        val logDir = context.getExternalFilesDir(null) ?: context.filesDir
        logFile = File(logDir, LOG_FILE_NAME)
        
        // Create file if it doesn't exist
        if (!logFile.exists()) {
            logFile.createNewFile()
            log("FileLogger", "Log file created at: ${logFile.absolutePath}")
        }
        
        // Rotate log if it's too large
        rotateLogIfNeeded()
    }
    
    /**
     * Log a message to file
     */
    fun log(tag: String, message: String, level: LogLevel = LogLevel.DEBUG) {
        try {
            val timestamp = dateFormat.format(Date())
            val logLine = "$timestamp [${level.name}] [$tag] $message\n"
            
            // Write to file
            logFile.appendText(logLine)
            
            // Also log to Logcat
            when (level) {
                LogLevel.DEBUG -> Log.d(tag, message)
                LogLevel.INFO -> Log.i(tag, message)
                LogLevel.WARNING -> Log.w(tag, message)
                LogLevel.ERROR -> Log.e(tag, message)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write to log file", e)
        }
    }
    
    /**
     * Log with debug level
     */
    fun d(tag: String, message: String) = log(tag, message, LogLevel.DEBUG)
    
    /**
     * Log with info level
     */
    fun i(tag: String, message: String) = log(tag, message, LogLevel.INFO)
    
    /**
     * Log with warning level
     */
    fun w(tag: String, message: String) = log(tag, message, LogLevel.WARNING)
    
    /**
     * Log with error level
     */
    fun e(tag: String, message: String, throwable: Throwable? = null) {
        var message = message
        if (throwable != null) {
            message += "\n${throwable.stackTraceToString()}"
        }
        log(tag, message, LogLevel.ERROR)
    }
    
    /**
     * Add a separator line to the log
     */
    fun separator() {
        try {
            logFile.appendText("${"=".repeat(80)}\n")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write separator", e)
        }
    }
    
    /**
     * Get the log file path
     */
    fun getLogFilePath(): String = logFile.absolutePath
    
    /**
     * Get the log file contents
     */
    fun getLogContents(): String {
        return try {
            logFile.readText()
        } catch (e: Exception) {
            "Error reading log file: ${e.message}"
        }
    }
    
    /**
     * Clear the log file
     */
    fun clearLogs() {
        try {
            logFile.writeText("")
            log(TAG, "Logs cleared")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear logs", e)
        }
    }
    
    /**
     * Rotate log file if it exceeds max size
     */
    private fun rotateLogIfNeeded() {
        try {
            if (logFile.exists() && logFile.length() > MAX_LOG_SIZE) {
                val backupFile = File(logFile.parent, "${LOG_FILE_NAME}.old")
                
                // Delete old backup if exists
                if (backupFile.exists()) {
                    backupFile.delete()
                }
                
                // Rename current log to backup
                logFile.renameTo(backupFile)
                
                // Create new log file
                logFile.createNewFile()
                log(TAG, "Log file rotated (was ${logFile.length() / 1024}KB)")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to rotate log file", e)
        }
    }
    
    /**
     * Get log file size in KB
     */
    fun getLogSizeKB(): Long {
        return if (logFile.exists()) logFile.length() / 1024 else 0
    }
    
    enum class LogLevel {
        DEBUG, INFO, WARNING, ERROR
    }
}

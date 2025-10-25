package com.syncingship.app.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.syncingship.app.R
import com.syncingship.app.activity.HealthMainActivity

class NotificationHelper(private val context: Context) {
    
    companion object {
        const val CHANNEL_ID = "strava_sync_channel"
        const val CHANNEL_NAME = "Strava Sync"
        const val NOTIFICATION_ID = 1001
    }
    
    private val notificationManager = 
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    
    init {
        createNotificationChannel()
    }
    
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications for Strava sync status"
            }
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    fun showSyncStartNotification() {
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Syncing to Strava")
            .setContentText("Uploading exercises...")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setOngoing(true)
            .build()
        
        notificationManager.notify(NOTIFICATION_ID, notification)
    }
    
    fun showSyncSuccessNotification(count: Int) {
        val intent = Intent(context, HealthMainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Sync Complete")
            .setContentText("Successfully uploaded $count exercise${if (count > 1) "s" else ""} to Strava")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        
        notificationManager.notify(NOTIFICATION_ID, notification)
    }
    
    fun showActivityUploadedNotification(
        activityName: String,
        activityId: String,
        distance: Float? = null,
        calories: Float? = null,
        isMuted: Boolean = false
    ) {
        // Create intent to open Strava activity
        val stravaUrl = "https://www.strava.com/activities/$activityId"
        FileLogger(context).d("NotificationHelper", "Opening Strava activity: $stravaUrl")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(stravaUrl))
        val pendingIntent = PendingIntent.getActivity(
            context,
            activityId.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        
        // Build content text with details
        val contentText = buildString {
            append("Uploaded to Strava")
            if (distance != null && distance > 0) {
                append(" • ${String.format("%.2f", distance / 1000)}km")
            }
            if (calories != null && calories > 0) {
                append(" • ${calories.toInt()} cal")
            }
            if (isMuted) {
                append(" • Hidden from feed")
            }
        }
        
        val bigText = buildString {
            append(contentText)
            if (isMuted) {
                append("\n\n🔇 This activity is hidden from your followers' home feed (below minimum distance threshold)")
            }
            append("\n\nTap to view on Strava")
        }
        
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("✅ $activityName")
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle()
            .bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        
        // Use unique notification ID for each activity
        notificationManager.notify(activityId.hashCode(), notification)
    }
    
    fun showSyncFailureNotification(errorMessage: String) {
        val intent = Intent(context, HealthMainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Sync Failed")
            .setContentText(errorMessage)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        
        notificationManager.notify(NOTIFICATION_ID, notification)
    }
    
    fun dismissNotification() {
        notificationManager.cancel(NOTIFICATION_ID)
    }
}

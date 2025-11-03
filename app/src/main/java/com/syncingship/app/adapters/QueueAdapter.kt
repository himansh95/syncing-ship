package com.syncingship.app.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.syncingship.app.R
import com.syncingship.app.database.UploadQueueEntity
import com.syncingship.app.database.UploadStatus
import java.text.SimpleDateFormat
import java.util.*

class QueueAdapter(
    private val onRetryClick: (UploadQueueEntity) -> Unit,
    private val onDeleteClick: (UploadQueueEntity) -> Unit
) : ListAdapter<UploadQueueEntity, QueueAdapter.ViewHolder>(DiffCallback()) {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_queue, parent, false)
        return ViewHolder(view, onRetryClick, onDeleteClick)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    class ViewHolder(
        itemView: View,
        private val onRetryClick: (UploadQueueEntity) -> Unit,
        private val onDeleteClick: (UploadQueueEntity) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {
        private val activityName: TextView = itemView.findViewById(R.id.tv_activity_name)
        private val activityDate: TextView = itemView.findViewById(R.id.tv_activity_date)
        private val distance: TextView = itemView.findViewById(R.id.tv_distance)
        private val calories: TextView = itemView.findViewById(R.id.tv_calories)
        private val statusBadge: TextView = itemView.findViewById(R.id.tv_status_badge)
        private val activityIcon: ImageView = itemView.findViewById(R.id.iv_activity_icon)
        private val retryCount: TextView = itemView.findViewById(R.id.tv_retry_count)
        private val errorMessage: TextView = itemView.findViewById(R.id.tv_error_message)
        private val actionsLayout: LinearLayout = itemView.findViewById(R.id.layout_actions)
        private val retryButton: Button = itemView.findViewById(R.id.btn_retry)
        private val deleteButton: Button = itemView.findViewById(R.id.btn_delete)
        private val stravaId: TextView = itemView.findViewById(R.id.tv_strava_id)
        
        fun bind(item: UploadQueueEntity) {
            // Basic info
            activityName.text = item.exerciseName
            
            // Format date
            val dateFormat = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
            activityDate.text = dateFormat.format(Date(item.startTime))
            
            // Format distance and calories
            val distanceKm = item.distance / 1000
            distance.text = String.format("%.2f km", distanceKm)
            calories.text = String.format("%.0f cal", item.calories)
            
            // Set activity icon based on type
            activityIcon.setImageResource(getActivityIcon(item.exerciseType))
            
            // Set status badge
            when (item.status) {
                UploadStatus.SUCCESS -> {
                    statusBadge.text = "Synced"
                    statusBadge.setBackgroundResource(R.drawable.status_badge_success)
                    statusBadge.setTextColor(itemView.context.getColor(R.color.status_success))
                    
                    // Show Strava ID
                    if (!item.stravaActivityId.isNullOrEmpty()) {
                        stravaId.text = "Strava ID: ${item.stravaActivityId}"
                        stravaId.isVisible = true
                    } else {
                        stravaId.isVisible = false
                    }
                    
                    // Hide actions and error
                    actionsLayout.isVisible = false
                    errorMessage.isVisible = false
                    retryCount.isVisible = false
                }
                UploadStatus.PENDING -> {
                    statusBadge.text = "Pending"
                    statusBadge.setBackgroundResource(R.drawable.status_badge_pending)
                    statusBadge.setTextColor(itemView.context.getColor(R.color.status_warning))
                    
                    // Show actions
                    actionsLayout.isVisible = true
                    stravaId.isVisible = false
                    errorMessage.isVisible = false
                    retryCount.isVisible = false
                }
                UploadStatus.UPLOADING -> {
                    statusBadge.text = "Uploading"
                    statusBadge.setBackgroundResource(R.drawable.status_badge_pending)
                    statusBadge.setTextColor(itemView.context.getColor(R.color.status_info))
                    
                    // Hide actions (can't interact while uploading)
                    actionsLayout.isVisible = false
                    stravaId.isVisible = false
                    errorMessage.isVisible = false
                    retryCount.isVisible = false
                }
                UploadStatus.FAILED -> {
                    statusBadge.text = "Failed"
                    statusBadge.setBackgroundResource(R.drawable.status_badge_failed)
                    statusBadge.setTextColor(itemView.context.getColor(R.color.status_error))
                    
                    // Show error message
                    if (!item.errorMessage.isNullOrEmpty()) {
                        errorMessage.text = item.errorMessage
                        errorMessage.isVisible = true
                    } else {
                        errorMessage.isVisible = false
                    }
                    
                    // Show retry count if retried
                    if (item.retryCount > 0) {
                        retryCount.text = "Retries: ${item.retryCount}"
                        retryCount.isVisible = true
                    } else {
                        retryCount.isVisible = false
                    }
                    
                    // Show actions
                    actionsLayout.isVisible = true
                    stravaId.isVisible = false
                }
                UploadStatus.RETRYING -> {
                    statusBadge.text = "Retrying"
                    statusBadge.setBackgroundResource(R.drawable.status_badge_pending)
                    statusBadge.setTextColor(itemView.context.getColor(R.color.status_warning))
                    
                    // Show retry count
                    if (item.retryCount > 0) {
                        retryCount.text = "Retries: ${item.retryCount}"
                        retryCount.isVisible = true
                    } else {
                        retryCount.isVisible = false
                    }
                    
                    // Hide actions (can't interact while retrying)
                    actionsLayout.isVisible = false
                    errorMessage.isVisible = false
                    stravaId.isVisible = false
                }
            }
            
            // Set click listeners for action buttons
            retryButton.setOnClickListener { onRetryClick(item) }
            deleteButton.setOnClickListener { onDeleteClick(item) }
        }
        
        private fun getActivityIcon(exerciseType: String): Int {
            return when {
                exerciseType.contains("run", ignoreCase = true) -> R.drawable.ic_exercise
                exerciseType.contains("walk", ignoreCase = true) -> R.drawable.ic_exercise
                exerciseType.contains("cycle", ignoreCase = true) -> R.drawable.ic_exercise
                exerciseType.contains("bike", ignoreCase = true) -> R.drawable.ic_exercise
                else -> R.drawable.ic_exercise
            }
        }
    }
    
    class DiffCallback : DiffUtil.ItemCallback<UploadQueueEntity>() {
        override fun areItemsTheSame(oldItem: UploadQueueEntity, newItem: UploadQueueEntity): Boolean {
            return oldItem.exerciseId == newItem.exerciseId
        }
        
        override fun areContentsTheSame(oldItem: UploadQueueEntity, newItem: UploadQueueEntity): Boolean {
            return oldItem == newItem
        }
    }
}

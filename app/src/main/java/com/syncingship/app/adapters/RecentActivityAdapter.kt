package com.syncingship.app.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.syncingship.app.R
import com.syncingship.app.database.UploadQueueEntity
import com.syncingship.app.database.UploadStatus
import com.syncingship.app.utils.ExerciseUtils
import java.text.SimpleDateFormat
import java.util.*
import android.util.Log

class RecentActivityAdapter : ListAdapter<UploadQueueEntity, RecentActivityAdapter.ViewHolder>(DiffCallback()) {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_recent_activity, parent, false)
        return ViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val activityName: TextView = itemView.findViewById(R.id.tv_activity_name)
        private val activityDetails: TextView = itemView.findViewById(R.id.tv_activity_details)
        private val statusBadge: TextView = itemView.findViewById(R.id.tv_status_badge)
        private val activityEmoji: TextView = itemView.findViewById(R.id.tv_activity_emoji)
        
        fun bind(item: UploadQueueEntity) {
            activityName.text = item.exerciseName
            
            // Format distance and calories combined
            val distanceKm = item.distance / 1000
            activityDetails.text = String.format("%.2f km • %.0f cal", distanceKm, item.calories)
            
            // Set status badge
            when (item.status) {
                UploadStatus.SUCCESS -> {
                    statusBadge.text = "Synced"
                    statusBadge.setBackgroundResource(R.drawable.status_badge_success)
                    statusBadge.setTextColor(itemView.context.getColor(R.color.status_success))
                }
                UploadStatus.PENDING -> {
                    statusBadge.text = "Pending"
                    statusBadge.setBackgroundResource(R.drawable.status_badge_pending)
                    statusBadge.setTextColor(itemView.context.getColor(R.color.status_warning))
                }
                UploadStatus.UPLOADING -> {
                    statusBadge.text = "Uploading"
                    statusBadge.setBackgroundResource(R.drawable.status_badge_pending)
                    statusBadge.setTextColor(itemView.context.getColor(R.color.status_info))
                }
                UploadStatus.FAILED -> {
                    statusBadge.text = "Failed"
                    statusBadge.setBackgroundResource(R.drawable.status_badge_failed)
                    statusBadge.setTextColor(itemView.context.getColor(R.color.status_error))
                }
                UploadStatus.RETRYING -> {
                    statusBadge.text = "Retrying"
                    statusBadge.setBackgroundResource(R.drawable.status_badge_pending)
                    statusBadge.setTextColor(itemView.context.getColor(R.color.status_warning))
                }
            }
            
            // Set activity emoji based on type
            Log.d("RecentActivityAdapter", "Determining emoji for exercise type: ${item.exerciseType}")
            activityEmoji.text = ExerciseUtils.getExerciseEmoji(item.exerciseType)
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

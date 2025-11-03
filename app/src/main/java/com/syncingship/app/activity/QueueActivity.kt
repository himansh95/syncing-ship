package com.syncingship.app.activity

import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.syncingship.app.R
import com.syncingship.app.adapters.QueueAdapter
import com.syncingship.app.database.UploadQueueDatabase
import com.syncingship.app.database.UploadQueueEntity
import com.syncingship.app.database.UploadStatus
import com.syncingship.app.utils.showToast
import com.syncingship.app.viewmodel.UploadQueueViewModel
import com.syncingship.app.workers.SyncWorker
import kotlinx.coroutines.launch
import android.widget.LinearLayout
import android.widget.TextView

class QueueActivity : AppCompatActivity() {
    
    private lateinit var uploadQueueViewModel: UploadQueueViewModel
    private lateinit var queueAdapter: QueueAdapter
    
    // Views
    private lateinit var toolbar: MaterialToolbar
    private lateinit var chipGroupFilter: ChipGroup
    private lateinit var chipAll: Chip
    private lateinit var chipPending: Chip
    private lateinit var chipFailed: Chip
    private lateinit var chipSuccess: Chip
    private lateinit var totalCountText: TextView
    private lateinit var pendingCountText: TextView
    private lateinit var failedCountText: TextView
    private lateinit var queueRecyclerView: RecyclerView
    private lateinit var emptyStateLayout: LinearLayout
    private lateinit var emptyTitleText: TextView
    private lateinit var emptyMessageText: TextView
    
    private var currentFilter: UploadStatus? = null
    private var allUploads: List<UploadQueueEntity> = emptyList()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_queue)
        
        // Initialize ViewModel
        uploadQueueViewModel = UploadQueueViewModel(this)
        
        // Initialize views
        initializeViews()
        
        // Setup toolbar
        setupToolbar()
        
        // Setup filter chips
        setupFilterChips()
        
        // Setup adapter
        setupAdapter()
        
        // Observe data
        observeData()
    }
    
    private fun initializeViews() {
        toolbar = findViewById(R.id.toolbar)
        chipGroupFilter = findViewById(R.id.chip_group_filter)
        chipAll = findViewById(R.id.chip_all)
        chipPending = findViewById(R.id.chip_pending)
        chipFailed = findViewById(R.id.chip_failed)
        chipSuccess = findViewById(R.id.chip_success)
        totalCountText = findViewById(R.id.tv_total_count)
        pendingCountText = findViewById(R.id.tv_pending_count)
        failedCountText = findViewById(R.id.tv_failed_count)
        queueRecyclerView = findViewById(R.id.rv_queue)
        emptyStateLayout = findViewById(R.id.empty_state)
        emptyTitleText = findViewById(R.id.tv_empty_title)
        emptyMessageText = findViewById(R.id.tv_empty_message)
    }
    
    private fun setupToolbar() {
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener {
            finish()
        }
    }
    
    private fun setupFilterChips() {
        chipAll.setOnClickListener { applyFilter(null) }
        chipPending.setOnClickListener { applyFilter(UploadStatus.PENDING) }
        chipFailed.setOnClickListener { applyFilter(UploadStatus.FAILED) }
        chipSuccess.setOnClickListener { applyFilter(UploadStatus.SUCCESS) }
    }
    
    private fun setupAdapter() {
        queueAdapter = QueueAdapter(
            onRetryClick = { item -> handleRetry(item) },
            onDeleteClick = { item -> handleDelete(item) }
        )
        
        queueRecyclerView.layoutManager = LinearLayoutManager(this)
        queueRecyclerView.adapter = queueAdapter
    }
    
    private fun observeData() {
        // Observe all uploads
        uploadQueueViewModel.allUploads.observe(this) { uploads ->
            allUploads = uploads ?: emptyList()
            
            // Update statistics
            updateStatistics()
            
            // Apply current filter
            applyFilter(currentFilter)
        }
    }
    
    private fun updateStatistics() {
        val total = allUploads.size
        val pending = allUploads.count { 
            it.status == UploadStatus.PENDING || it.status == UploadStatus.RETRYING 
        }
        val failed = allUploads.count { it.status == UploadStatus.FAILED }
        
        totalCountText.text = total.toString()
        pendingCountText.text = pending.toString()
        failedCountText.text = failed.toString()
    }
    
    private fun applyFilter(status: UploadStatus?) {
        currentFilter = status
        
        val filteredList = if (status == null) {
            allUploads
        } else {
            allUploads.filter { it.status == status }
        }
        
        // Sort by date (newest first)
        val sortedList = filteredList.sortedByDescending { it.startTime }
        
        // Update adapter
        queueAdapter.submitList(sortedList)
        
        // Show/hide empty state
        val isEmpty = sortedList.isEmpty()
        queueRecyclerView.isVisible = !isEmpty
        emptyStateLayout.isVisible = isEmpty
        
        // Update empty state message
        if (isEmpty) {
            when (status) {
                null -> {
                    emptyTitleText.text = "No uploads found"
                    emptyMessageText.text = "Your upload queue is empty"
                }
                UploadStatus.PENDING -> {
                    emptyTitleText.text = "No pending uploads"
                    emptyMessageText.text = "All activities have been processed"
                }
                UploadStatus.FAILED -> {
                    emptyTitleText.text = "No failed uploads"
                    emptyMessageText.text = "Great! All uploads were successful"
                }
                UploadStatus.SUCCESS -> {
                    emptyTitleText.text = "No synced activities"
                    emptyMessageText.text = "Sync some activities to see them here"
                }
                else -> {
                    emptyTitleText.text = "No uploads found"
                    emptyMessageText.text = "No items match this filter"
                }
            }
        }
    }
    
    private fun handleRetry(item: UploadQueueEntity) {
        AlertDialog.Builder(this)
            .setTitle("Retry Upload")
            .setMessage("Do you want to retry uploading \"${item.exerciseName}\" to Strava?")
            .setPositiveButton("Retry") { _, _ ->
                lifecycleScope.launch {
                    try {
                        // Update status to pending to retry
                        val updatedItem = item.copy(
                            status = UploadStatus.PENDING,
                            errorMessage = null
                        )
                        UploadQueueDatabase.getDatabase(this@QueueActivity)
                            .uploadQueueDao()
                            .update(updatedItem)
                        
                        // Trigger sync
                        SyncWorker.scheduleImmediately(this@QueueActivity)
                        
                        showToast(this@QueueActivity, "Retrying upload...")
                    } catch (e: Exception) {
                        showToast(this@QueueActivity, "Failed to retry: ${e.message}")
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun handleDelete(item: UploadQueueEntity) {
        AlertDialog.Builder(this)
            .setTitle("Delete Upload")
            .setMessage("Are you sure you want to delete \"${item.exerciseName}\" from the queue?")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    try {
                        UploadQueueDatabase.getDatabase(this@QueueActivity)
                            .uploadQueueDao()
                            .delete(item)
                        
                        showToast(this@QueueActivity, "Upload deleted")
                    } catch (e: Exception) {
                        showToast(this@QueueActivity, "Failed to delete: ${e.message}")
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}

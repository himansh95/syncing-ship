/*
 * Copyright (C) 2024 Samsung Electronics Co., Ltd. All rights reserved
 */
package com.syncingship.app.activity

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.syncingship.app.HeartRateActivityBinding
import com.syncingship.app.R
import com.syncingship.app.adapters.HeartRateAdapter
import com.syncingship.app.utils.AppConstants.currentDate
import com.syncingship.app.utils.AppConstants.minimumDate
import com.syncingship.app.utils.SwipeDetector
import com.syncingship.app.utils.SwipeDetector.OnSwipeEvent
import com.syncingship.app.utils.SwipeDetector.SwipeTypeEnum
import com.syncingship.app.utils.resolveException
import com.syncingship.app.utils.showDatePickerDialogueBox
import com.syncingship.app.utils.showToast
import com.syncingship.app.viewmodel.HealthViewModelFactory
import com.syncingship.app.viewmodel.HeartRateViewModel
import kotlinx.coroutines.launch

class HeartRateActivity : AppCompatActivity() {

    private lateinit var binding: HeartRateActivityBinding
    private lateinit var heartRateAdapter: HeartRateAdapter
    private lateinit var heartRateViewModel: HeartRateViewModel
    private var startDate = currentDate

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        heartRateViewModel = ViewModelProvider(
            this, HealthViewModelFactory(this)
        )[HeartRateViewModel::class.java]

        heartRateAdapter = HeartRateAdapter()

        binding = DataBindingUtil
            .setContentView<HeartRateActivityBinding>(this, R.layout.heart_rate)
            .apply {
                viewModel = heartRateViewModel
                heartRateList.layoutManager = LinearLayoutManager(this@HeartRateActivity)
                heartRateList.adapter = heartRateAdapter
            }

        initializeOnClickListeners()
        setSwipeDetector()
        setHeartRateDataObservers()
    }

    private fun initializeOnClickListeners() {
        binding.movePreviousDate.setOnClickListener {
            movePreviousDate()
        }

        binding.moveNextDate.setOnClickListener {
            moveNextDate()
        }

        binding.datePicker.setOnClickListener {
            showDatePickerDialogueBox(this@HeartRateActivity, startDate) { newStartDate ->
                startDate = newStartDate
                if (startDate == minimumDate) {
                    binding.movePreviousDate.setColorFilter(getColor(R.color.silver))
                } else {
                    binding.movePreviousDate.setColorFilter(getColor(R.color.black))
                }
                if (newStartDate == currentDate) {
                    binding.moveNextDate.setColorFilter(getColor(R.color.silver))
                } else {
                    binding.moveNextDate.setColorFilter(getColor(R.color.black))
                }
                heartRateViewModel.readHeartRateData(startDate)
            }
        }
    }

    private fun setSwipeDetector() {
        SwipeDetector(binding.heartRateList).setOnSwipeListener(object : OnSwipeEvent {
            override fun swipeEventDetected(
                swipeType: SwipeTypeEnum
            ) {
                if (swipeType == SwipeTypeEnum.LEFT_TO_RIGHT) {
                    movePreviousDate()
                } else if (swipeType == SwipeTypeEnum.RIGHT_TO_LEFT) {
                    moveNextDate()
                }
            }
        })
    }

    private fun setHeartRateDataObservers() {
        /**  Update heart rate UI */
        heartRateViewModel.dailyHeartRate.observe(this) {
            heartRateAdapter.updateList(it)
        }

        /** Show toast on exception occurrence **/
        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                heartRateViewModel.exceptionResponse.collect { exception ->
                    if(exception.message!! != "Default"){
                        showToast(this@HeartRateActivity, exception.message!!)
                        resolveException(exception, this@HeartRateActivity)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (startDate == currentDate) {
            binding.moveNextDate.setColorFilter(getColor(R.color.silver))
        }
        heartRateViewModel.readHeartRateData(startDate)
    }

    override fun onStop() {
        super.onStop()
        heartRateViewModel.setDefaultValueToExceptionResponse()
    }

    private fun movePreviousDate() {
        if (startDate > minimumDate) {
            startDate = startDate.minusDays(1)
            if (startDate == minimumDate) {
                binding.movePreviousDate.setColorFilter(getColor(R.color.silver))
            }
            binding.moveNextDate.setColorFilter(getColor(R.color.black))
            heartRateViewModel.readHeartRateData(startDate)
        }
    }

    private fun moveNextDate() {
        if (startDate < currentDate) {
            startDate = startDate.plusDays(1)
            if (startDate == currentDate) {
                binding.moveNextDate.setColorFilter(getColor(R.color.silver))
            }
            binding.movePreviousDate.setColorFilter(getColor(R.color.black))
            heartRateViewModel.readHeartRateData(startDate)
        }
    }
}

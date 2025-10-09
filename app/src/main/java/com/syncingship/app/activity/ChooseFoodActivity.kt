package com.syncingship.app.activity

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.syncingship.app.ChooseFoodActivityBinding
import com.syncingship.app.R
import com.syncingship.app.adapters.ChooseFoodAdapter
import com.syncingship.app.entries.FoodInfoTable
import com.syncingship.app.utils.getMealType
import com.syncingship.app.utils.getTime
import com.syncingship.app.utils.resolveException
import com.syncingship.app.utils.showToast
import com.syncingship.app.viewmodel.ChooseFoodViewModel
import com.syncingship.app.viewmodel.HealthViewModelFactory
import com.samsung.android.sdk.health.data.request.DataType.NutritionType.MealType
import kotlinx.coroutines.launch

class ChooseFoodActivity : AppCompatActivity() {

    private lateinit var binding: ChooseFoodActivityBinding
    private lateinit var chooseFoodViewModel: ChooseFoodViewModel
    private lateinit var chooseFoodAdapter: ChooseFoodAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        chooseFoodViewModel = ViewModelProvider(
            this, HealthViewModelFactory(this)
        )[ChooseFoodViewModel::class.java]

        chooseFoodAdapter = ChooseFoodAdapter(chooseFoodViewModel)

        binding = DataBindingUtil
            .setContentView<ChooseFoodActivityBinding>(this, R.layout.choose_food)
            .apply {
                viewModel = chooseFoodViewModel
                chooseFoodList.layoutManager = LinearLayoutManager(this@ChooseFoodActivity)
                chooseFoodList.adapter = chooseFoodAdapter
            }

        setup(getMealType(intent), getTime(intent))
        setChooseFoodObserver()
    }

    override fun onStop() {
        super.onStop()
        chooseFoodViewModel.setDefaultValueToExceptionResponse()
    }

    private fun setup(mealType: MealType, time: String) {
        chooseFoodAdapter.updateList(mealType, FoodInfoTable.keys(), time)
    }

    private fun setChooseFoodObserver() {
        /** Show insert success response */
        chooseFoodViewModel.nutritionInsertResponse.observe(this) {
            showToast(this, "Data inserted")
            finish()
        }

        /** Show toast on exception occurrence **/
        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                chooseFoodViewModel.exceptionResponse.collect { exception ->
                    if(exception.message!! != "Default"){
                        showToast(this@ChooseFoodActivity, exception.message!!)
                        resolveException(exception, this@ChooseFoodActivity)
                    }
                }
            }
        }
    }
}

package com.example.sharedbudget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.sharedbudget.data.local.AppDatabase
import com.example.sharedbudget.data.remote.NetworkModule
import com.example.sharedbudget.data.repository.BudgetRepository
import com.example.sharedbudget.ui.screens.MainBudgetScreen
import com.example.sharedbudget.ui.theme.SharedBudgetTheme
import com.example.sharedbudget.ui.viewmodel.BudgetViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Ініціалізація локальної БД, репозиторію та ViewModel
        val database = AppDatabase.getInstance(applicationContext)
        val repository = BudgetRepository(
            budgetApi = NetworkModule.budgetApiService,
            nbuApi = NetworkModule.nbuApiService,
            budgetDao = database.budgetDao()
        )

        val viewModelFactory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return BudgetViewModel(repository) as T
            }
        }
        val budgetViewModel = ViewModelProvider(this, viewModelFactory)[BudgetViewModel::class.java]

        setContent {
            SharedBudgetTheme {
                MainBudgetScreen(viewModel = budgetViewModel)
            }
        }
    }
}
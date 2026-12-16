package com.example.sharedbudget.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sharedbudget.data.local.entity.TransactionEntity
import com.example.sharedbudget.data.remote.dto.CreateTransactionRequest
import com.example.sharedbudget.data.repository.BudgetRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BudgetUiState(
    val transactions: List<TransactionEntity> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class BudgetViewModel(
    private val repository: BudgetRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BudgetUiState())
    val uiState: StateFlow<BudgetUiState> = _uiState.asStateFlow()

    fun loadGroupData(groupId: Int) {
        // 1. Підписка на локальні дані Room
        viewModelScope.launch {
            repository.observeTransactions(groupId).collect { list ->
                _uiState.update { it.copy(transactions = list) }
            }
        }
        // 2. Фонова синхронізація з сервером та API НБУ
        refreshData(groupId)
    }

    fun refreshData(groupId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.refreshCurrencyRates()
            val result = repository.syncTransactions(groupId)
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
        }
    }

    fun createExpense(groupId: Int, categoryId: Int, amount: Double, currency: String, note: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val request = CreateTransactionRequest(
                groupId = groupId,
                categoryId = categoryId,
                type = "expense",
                amount = amount,
                currency = currency,
                note = note
            )
            val result = repository.addTransaction(request)
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
        }
    }
}
package com.example.sharedbudget.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sharedbudget.data.local.entity.TransactionEntity
import com.example.sharedbudget.data.remote.dto.CategoryDto
import com.example.sharedbudget.data.remote.dto.CreateTransactionRequest
import com.example.sharedbudget.data.remote.dto.GoalDto
import com.example.sharedbudget.data.remote.dto.GroupBalanceDto
import com.example.sharedbudget.data.remote.dto.GroupDetailsDto
import com.example.sharedbudget.data.repository.BudgetRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BudgetUiState(
    val transactions: List<TransactionEntity> = emptyList(),
    val balance: GroupBalanceDto? = null,
    val categories: List<CategoryDto> = emptyList(),
    val goals: List<GoalDto> = emptyList(),
    val groupDetails: GroupDetailsDto? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class BudgetViewModel(
    private val repository: BudgetRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BudgetUiState())
    val uiState: StateFlow<BudgetUiState> = _uiState.asStateFlow()

    fun loadGroupData(groupId: Int) {
        viewModelScope.launch {
            repository.observeTransactions(groupId).collect { list ->
                _uiState.update { it.copy(transactions = list) }
            }
        }
        refreshData(groupId)
    }

    fun refreshData(groupId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.refreshCurrencyRates()

            val txResult = repository.syncTransactions(groupId)
            val balanceResult = repository.getGroupBalance(groupId)
            val categoriesResult = repository.getCategories()
            val goalsResult = repository.getSavingsGoals(groupId)
            val detailsResult = repository.getGroupDetails(groupId)

            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    balance = balanceResult.getOrNull() ?: state.balance,
                    categories = categoriesResult.getOrNull() ?: state.categories,
                    goals = goalsResult.getOrNull() ?: state.goals,
                    groupDetails = detailsResult.getOrNull() ?: state.groupDetails,
                    errorMessage = txResult.exceptionOrNull()?.message
                )
            }
        }
    }

    fun createTransaction(
        groupId: Int,
        categoryId: Int,
        type: String,
        amount: Double,
        currency: String,
        note: String?
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val request = CreateTransactionRequest(
                groupId = groupId,
                categoryId = categoryId,
                type = type,
                amount = amount,
                currency = currency,
                note = note
            )
            val result = repository.addTransaction(request)
            val balanceResult = repository.getGroupBalance(groupId)
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    balance = balanceResult.getOrNull() ?: state.balance,
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
        }
    }

    fun deleteTransaction(groupId: Int, transactionId: Int) {
        viewModelScope.launch {
            val result = repository.deleteTransaction(transactionId)
            val balanceResult = repository.getGroupBalance(groupId)
            _uiState.update { state ->
                state.copy(
                    balance = balanceResult.getOrNull() ?: state.balance,
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
        }
    }

    fun createGoal(groupId: Int, title: String, targetAmount: Double, deadline: String?) {
        viewModelScope.launch {
            val result = repository.createSavingsGoal(groupId, title, targetAmount, deadline)
            val goalsResult = repository.getSavingsGoals(groupId)
            _uiState.update { state ->
                state.copy(
                    goals = goalsResult.getOrNull() ?: state.goals,
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
        }
    }

    fun contributeToGoal(groupId: Int, goalId: Int, amount: Double) {
        viewModelScope.launch {
            val result = repository.contributeToGoal(goalId, amount)
            val goalsResult = repository.getSavingsGoals(groupId)
            _uiState.update { state ->
                state.copy(
                    goals = goalsResult.getOrNull() ?: state.goals,
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
        }
    }
}
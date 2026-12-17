package com.example.sharedbudget.data.repository

import com.example.sharedbudget.data.local.dao.BudgetDao
import com.example.sharedbudget.data.local.entity.TransactionEntity
import com.example.sharedbudget.data.remote.api.BudgetApiService
import com.example.sharedbudget.data.remote.api.NbuApiService
import com.example.sharedbudget.data.remote.dto.CategoryDto
import com.example.sharedbudget.data.remote.dto.ContributeGoalRequest
import com.example.sharedbudget.data.remote.dto.CreateGoalRequest
import com.example.sharedbudget.data.remote.dto.CreateTransactionRequest
import com.example.sharedbudget.data.remote.dto.GoalDto
import com.example.sharedbudget.data.remote.dto.GroupBalanceDto
import com.example.sharedbudget.data.remote.dto.GroupDetailsDto
import com.example.sharedbudget.data.remote.dto.toEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class BudgetRepository(
    private val budgetApi: BudgetApiService,
    private val nbuApi: NbuApiService,
    private val budgetDao: BudgetDao
) {
    fun observeTransactions(groupId: Int): Flow<List<TransactionEntity>> {
        return budgetDao.getTransactionsByGroup(groupId)
    }

    suspend fun syncTransactions(groupId: Int): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = budgetApi.getGroupTransactions(groupId)
            if (response.isSuccessful && response.body() != null) {
                val entities = response.body()!!.map { it.toEntity() }
                budgetDao.insertTransactions(entities)
                Result.success(Unit)
            } else {
                Result.failure(Exception("Помилка сервера: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addTransaction(request: CreateTransactionRequest): Result<TransactionEntity> =
        withContext(Dispatchers.IO) {
            try {
                val response = budgetApi.createTransaction(request.groupId, request)
                if (response.isSuccessful && response.body() != null) {
                    val entity = response.body()!!.toEntity()
                    budgetDao.insertTransaction(entity)
                    Result.success(entity)
                } else {
                    Result.failure(Exception("Не вдалося зберегти транзакцію: ${response.code()}"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun deleteTransaction(transactionId: Int): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = budgetApi.deleteTransaction(transactionId)
            if (response.isSuccessful) {
                budgetDao.deleteTransactionById(transactionId)
                Result.success(Unit)
            } else {
                Result.failure(Exception("Не вдалося видалити: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getGroupBalance(groupId: Int): Result<GroupBalanceDto> = withContext(Dispatchers.IO) {
        try {
            val response = budgetApi.getGroupBalance(groupId)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Помилка балансу: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCategories(): Result<List<CategoryDto>> = withContext(Dispatchers.IO) {
        try {
            val response = budgetApi.getCategories()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Помилка категорій: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getSavingsGoals(groupId: Int): Result<List<GoalDto>> = withContext(Dispatchers.IO) {
        try {
            val response = budgetApi.getSavingsGoals(groupId)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Помилка цілей: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createSavingsGoal(
        groupId: Int,
        title: String,
        targetAmount: Double,
        deadline: String?
    ): Result<GoalDto> = withContext(Dispatchers.IO) {
        try {
            val response = budgetApi.createSavingsGoal(
                groupId,
                CreateGoalRequest(title = title, targetAmount = targetAmount, deadline = deadline)
            )
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Не вдалося створити ціль: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun contributeToGoal(goalId: Int, amount: Double): Result<GoalDto> =
        withContext(Dispatchers.IO) {
            try {
                val response = budgetApi.contributeToGoal(goalId, ContributeGoalRequest(amount))
                if (response.isSuccessful && response.body() != null) {
                    Result.success(response.body()!!)
                } else {
                    Result.failure(Exception("Не вдалося поповнити ціль: ${response.code()}"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun getGroupDetails(groupId: Int): Result<GroupDetailsDto> = withContext(Dispatchers.IO) {
        try {
            val response = budgetApi.getGroupDetails(groupId)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Помилка деталей групи: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun refreshCurrencyRates(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = nbuApi.getExchangeRates()
            if (response.isSuccessful && response.body() != null) {
                val rates = response.body()!!.map { it.toEntity() }
                budgetDao.insertCurrencyRates(rates)
                Result.success(Unit)
            } else {
                Result.failure(Exception("Не вдалося отримати курси НБУ"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
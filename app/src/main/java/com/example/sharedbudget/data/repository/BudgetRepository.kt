package com.example.sharedbudget.data.repository

import com.example.sharedbudget.data.local.dao.BudgetDao
import com.example.sharedbudget.data.local.entity.TransactionEntity
import com.example.sharedbudget.data.remote.api.BudgetApiService
import com.example.sharedbudget.data.remote.api.NbuApiService
import com.example.sharedbudget.data.remote.dto.CreateTransactionRequest
import com.example.sharedbudget.data.remote.dto.toEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class BudgetRepository(
    private val budgetApi: BudgetApiService,
    private val nbuApi: NbuApiService,
    private val budgetDao: BudgetDao
) {
    // Потік транзакцій із локальної БД (автоматично оновлює UI)
    fun observeTransactions(groupId: Int): Flow<List<TransactionEntity>> {
        return budgetDao.getTransactionsByGroup(groupId)
    }

    // Синхронізація транзакцій із сервером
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

    // Додавання нової витрати з подальшим кешуванням у Room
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

    // Оновлення локального кешу курсів валют через API НБУ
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
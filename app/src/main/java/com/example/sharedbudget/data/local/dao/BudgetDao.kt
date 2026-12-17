package com.example.sharedbudget.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.sharedbudget.data.local.entity.CurrencyRateEntity
import com.example.sharedbudget.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {

    // Реактивне отримання всіх транзакцій групи, відсортованих за датою (новіші зверху)
    @Query("SELECT * FROM transactions WHERE group_id = :groupId ORDER BY transaction_date DESC")
    fun getTransactionsByGroup(groupId: Int): Flow<List<TransactionEntity>>

    // Збереження або оновлення списку транзакцій після синхронізації з сервером
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    // Збереження однієї нової транзакції
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity)

    // Видалення транзакції за ідентифікатором
    @Query("DELETE FROM transactions WHERE id = :transactionId")
    suspend fun deleteTransactionById(transactionId: Int)

    // Збереження актуальних курсів валют НБУ
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCurrencyRates(rates: List<CurrencyRateEntity>)

    // Отримання курсу конкретної валюти з локального кешу
    @Query("SELECT * FROM currency_rates WHERE currency_code = :code LIMIT 1")
    suspend fun getCurrencyRate(code: String): CurrencyRateEntity?

}
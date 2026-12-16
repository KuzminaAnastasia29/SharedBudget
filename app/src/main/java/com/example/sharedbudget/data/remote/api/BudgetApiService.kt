package com.example.sharedbudget.data.remote.api

import com.example.sharedbudget.data.remote.dto.CreateTransactionRequest
import com.example.sharedbudget.data.remote.dto.NbuCurrencyDto
import com.example.sharedbudget.data.remote.dto.TransactionDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface BudgetApiService {

    // Отримання списку транзакцій для конкретної бюджетної групи
    @GET("api/groups/{groupId}/transactions")
    suspend fun getGroupTransactions(
        @Path("groupId") groupId: Int
    ): Response<List<TransactionDto>>

    // Створення нової транзакції (сервер виконує фінальну конвертацію та зберігає в PostgreSQL)
    @POST("api/groups/{groupId}/transactions")
    suspend fun createTransaction(
        @Path("groupId") groupId: Int,
        @Body request: CreateTransactionRequest
    ): Response<TransactionDto>

    // Видалення транзакції
    @DELETE("api/transactions/{transactionId}")
    suspend fun deleteTransaction(
        @Path("transactionId") transactionId: Int
    ): Response<Unit>
}

interface NbuApiService {

    // Отримання актуальних курсів валют від Національного банку України
    @GET("NBUStatService/v1/statdirectory/exchange")
    suspend fun getExchangeRates(
        @Query("json") json: String = ""
    ): Response<List<NbuCurrencyDto>>
}
package com.example.sharedbudget.data.remote.api

import com.example.sharedbudget.data.remote.dto.CategoryDto
import com.example.sharedbudget.data.remote.dto.ContributeGoalRequest
import com.example.sharedbudget.data.remote.dto.CreateGoalRequest
import com.example.sharedbudget.data.remote.dto.CreateTransactionRequest
import com.example.sharedbudget.data.remote.dto.GoalDto
import com.example.sharedbudget.data.remote.dto.GroupBalanceDto
import com.example.sharedbudget.data.remote.dto.GroupDetailsDto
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

    // Баланс та ліміт групи
    @GET("api/groups/{groupId}/balance")
    suspend fun getGroupBalance(
        @Path("groupId") groupId: Int
    ): Response<GroupBalanceDto>

    // Список транзакцій групи
    @GET("api/groups/{groupId}/transactions")
    suspend fun getGroupTransactions(
        @Path("groupId") groupId: Int
    ): Response<List<TransactionDto>>

    // Створення нової транзакції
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

    // Список категорій
    @GET("api/categories")
    suspend fun getCategories(): Response<List<CategoryDto>>

    // Цілі накопичення
    @GET("api/groups/{groupId}/goals")
    suspend fun getSavingsGoals(
        @Path("groupId") groupId: Int
    ): Response<List<GoalDto>>

    @POST("api/groups/{groupId}/goals")
    suspend fun createSavingsGoal(
        @Path("groupId") groupId: Int,
        @Body request: CreateGoalRequest
    ): Response<GoalDto>

    @POST("api/goals/{goalId}/contribute")
    suspend fun contributeToGoal(
        @Path("goalId") goalId: Int,
        @Body request: ContributeGoalRequest
    ): Response<GoalDto>

    // Деталі групи та учасники
    @GET("api/groups/{groupId}/details")
    suspend fun getGroupDetails(
        @Path("groupId") groupId: Int
    ): Response<GroupDetailsDto>
}

interface NbuApiService {

    // Отримання актуальних курсів валют від Національного банку України
    @GET("NBUStatService/v1/statdirectory/exchange")
    suspend fun getExchangeRates(
        @Query("json") json: String = ""
    ): Response<List<NbuCurrencyDto>>
}
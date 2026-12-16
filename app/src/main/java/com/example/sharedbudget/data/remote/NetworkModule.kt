package com.example.sharedbudget.data.remote

import com.example.sharedbudget.data.remote.api.BudgetApiService
import com.example.sharedbudget.data.remote.api.NbuApiService
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object NetworkModule {

    private const val BACKEND_BASE_URL = "http://10.0.2.2:8000/" // Локальний сервер для емулятора Android
    private const val NBU_BASE_URL = "https://bank.gov.ua/"

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val budgetApiService: BudgetApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BACKEND_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(BudgetApiService::class.java)
    }

    val nbuApiService: NbuApiService by lazy {
        Retrofit.Builder()
            .baseUrl(NBU_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(NbuApiService::class.java)
    }
}
package com.example.sharedbudget.data.remote.dto

import com.example.sharedbudget.data.local.entity.CurrencyRateEntity
import com.example.sharedbudget.data.local.entity.TransactionEntity
import com.google.gson.annotations.SerializedName

// Запит на створення нової транзакції (від клієнта до сервера)
data class CreateTransactionRequest(
    @SerializedName("group_id") val groupId: Int,
    @SerializedName("category_id") val categoryId: Int,
    @SerializedName("type") val type: String,
    @SerializedName("amount") val amount: Double,
    @SerializedName("currency") val currency: String,
    @SerializedName("note") val note: String?
)

// Відповідь сервера зі збереженою та сконвертованою транзакцією
data class TransactionDto(
    @SerializedName("id") val id: Int,
    @SerializedName("group_id") val groupId: Int,
    @SerializedName("user_id") val userId: Int?,
    @SerializedName("author_name") val authorName: String,
    @SerializedName("category_id") val categoryId: Int?,
    @SerializedName("type") val type: String,
    @SerializedName("amount") val amount: Double,
    @SerializedName("currency") val currency: String,
    @SerializedName("exchange_rate") val exchangeRate: Double,
    @SerializedName("converted_amount") val convertedAmount: Double,
    @SerializedName("note") val note: String?,
    @SerializedName("transaction_date") val transactionDate: Long
)

// Відповідь стороннього API НБУ (https://bank.gov.ua/NBUStatService/v1/statdirectory/exchange?json)
data class NbuCurrencyDto(
    @SerializedName("r030") val numericCode: Int,
    @SerializedName("txt") val currencyName: String,
    @SerializedName("rate") val rate: Double,
    @SerializedName("cc") val currencyCode: String, // "EUR", "USD"
    @SerializedName("exchangedate") val exchangeDate: String
)

// Функції-мапери для збереження мережевих даних у локальну БД Room
fun TransactionDto.toEntity(): TransactionEntity = TransactionEntity(
    id = id,
    groupId = groupId,
    userId = userId,
    authorName = authorName,
    categoryId = categoryId,
    type = type,
    amount = amount,
    currency = currency,
    exchangeRate = exchangeRate,
    convertedAmount = convertedAmount,
    note = note,
    transactionDate = transactionDate
)

fun NbuCurrencyDto.toEntity(): CurrencyRateEntity = CurrencyRateEntity(
    currencyCode = currencyCode,
    rateToUah = rate,
    updatedAt = System.currentTimeMillis()
)
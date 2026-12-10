package com.example.sharedbudget.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "budget_groups")
data class BudgetGroupEntity(
    @PrimaryKey
    val id: Int,
    val title: String,
    val description: String?,
    @ColumnInfo(name = "base_currency")
    val baseCurrency: String = "UAH",
    @ColumnInfo(name = "monthly_limit")
    val monthlyLimit: Double?,
    @ColumnInfo(name = "invite_code")
    val inviteCode: String
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey
    val id: Int,
    @ColumnInfo(name = "group_id")
    val groupId: Int?, // null для системних категорій
    val name: String,
    val type: String,  // "income" або "expense"
    @ColumnInfo(name = "icon_name")
    val iconName: String?,
    @ColumnInfo(name = "color_hex")
    val colorHex: String = "#4CAF50"
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = BudgetGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["group_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["group_id", "transaction_date"]),
        Index(value = ["category_id"])
    ]
)
data class TransactionEntity(
    @PrimaryKey
    val id: Int,
    @ColumnInfo(name = "group_id")
    val groupId: Int,
    @ColumnInfo(name = "user_id")
    val userId: Int?,
    @ColumnInfo(name = "author_name")
    val authorName: String,
    @ColumnInfo(name = "category_id")
    val categoryId: Int?,
    val type: String, // "income" або "expense"
    val amount: Double,
    val currency: String,
    @ColumnInfo(name = "exchange_rate")
    val exchangeRate: Double,
    @ColumnInfo(name = "converted_amount")
    val convertedAmount: Double,
    val note: String?,
    @ColumnInfo(name = "transaction_date")
    val transactionDate: Long // Timestamp у мілісекундах
)

@Entity(tableName = "currency_rates")
data class CurrencyRateEntity(
    @PrimaryKey
    @ColumnInfo(name = "currency_code")
    val currencyCode: String, // "USD", "EUR", "PLN"
    @ColumnInfo(name = "rate_to_uah")
    val rateToUah: Double,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)
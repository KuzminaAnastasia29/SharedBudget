package com.example.sharedbudget.data.remote.dto

import com.google.gson.annotations.SerializedName

data class GroupBalanceDto(
    @SerializedName("group_id") val groupId: Int,
    val title: String,
    @SerializedName("base_currency") val baseCurrency: String,
    @SerializedName("monthly_limit") val monthlyLimit: Double?,
    @SerializedName("total_income") val totalIncome: Double,
    @SerializedName("total_expense") val totalExpense: Double,
    @SerializedName("current_balance") val currentBalance: Double
)

data class CategoryDto(
    val id: Int,
    val name: String,
    val type: String, // "income" або "expense"
    @SerializedName("icon_name") val iconName: String?,
    @SerializedName("color_hex") val colorHex: String
)

data class GoalDto(
    val id: Int,
    @SerializedName("group_id") val groupId: Int,
    val title: String,
    @SerializedName("target_amount") val targetAmount: Double,
    @SerializedName("current_amount") val currentAmount: Double,
    val deadline: String?
)

data class CreateGoalRequest(
    val title: String,
    @SerializedName("target_amount") val targetAmount: Double,
    val deadline: String? = null
)

data class ContributeGoalRequest(
    val amount: Double
)

data class GroupMemberDto(
    @SerializedName("user_id") val userId: Int,
    val username: String,
    val email: String,
    val role: String
)

data class GroupDetailsDto(
    val id: Int,
    val title: String,
    val description: String?,
    @SerializedName("base_currency") val baseCurrency: String,
    @SerializedName("monthly_limit") val monthlyLimit: Double?,
    @SerializedName("invite_code") val inviteCode: String,
    val members: List<GroupMemberDto>
)
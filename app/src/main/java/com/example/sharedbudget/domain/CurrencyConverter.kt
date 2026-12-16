package com.example.sharedbudget.domain

import com.example.sharedbudget.data.local.dao.BudgetDao
import kotlin.math.roundToInt

data class ConversionResult(
    val convertedAmount: Double,
    val appliedRate: Double
)

class CurrencyConverter(
    private val budgetDao: BudgetDao
) {
    /**
     * Конвертує суму з [fromCurrency] у базову валюту бюджету [toCurrency]
     * на основі закешованих курсів API НБУ.
     */
    suspend fun convert(
        amount: Double,
        fromCurrency: String,
        toCurrency: String
    ): ConversionResult? {
        val from = fromCurrency.uppercase()
        val to = toCurrency.uppercase()

        // Якщо валюта витрати збігається з базовою валютою бюджету
        if (from == to) {
            return ConversionResult(
                convertedAmount = roundToTwoDecimals(amount),
                appliedRate = 1.0
            )
        }

        // Отримуємо курси обох валют до UAH (для самої UAH курс = 1.0)
        val fromRateToUah = if (from == "UAH") 1.0 else budgetDao.getCurrencyRate(from)?.rateToUah
        val toRateToUah = if (to == "UAH") 1.0 else budgetDao.getCurrencyRate(to)?.rateToUah

        if (fromRateToUah == null || toRateToUah == null || toRateToUah == 0.0) {
            return null // Курс ще не завантажено в локальний кеш
        }

        // Розрахунок крос-курсу (наприклад, 100 PLN -> EUR через UAH)
        val crossRate = fromRateToUah / toRateToUah
        val converted = amount * crossRate

        return ConversionResult(
            convertedAmount = roundToTwoDecimals(converted),
            appliedRate = (crossRate * 10000.0).roundToInt() / 10000.0
        )
    }

    private fun roundToTwoDecimals(value: Double): Double {
        return (value * 100.0).roundToInt() / 100.0
    }
}
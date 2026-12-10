package com.example.sharedbudget.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sharedbudget.ui.theme.ExpenseRed
import com.example.sharedbudget.ui.theme.IncomeGreen
import com.example.sharedbudget.ui.theme.TextSecondary

@Composable
fun TransactionItem(
    categoryName: String,
    authorName: String,
    isExpense: Boolean,
    originalAmount: Double,
    originalCurrency: String,
    convertedAmount: Double,
    baseCurrency: String,
    categoryColor: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Кольоровий індикатор категорії
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(categoryColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = categoryName.take(1).uppercase(),
                    color = categoryColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Назва категорії та автор витрати
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = categoryName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )
                Text(
                    text = "Додав(ла): $authorName",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }

            // Сума в базовій валюті та оригінал (якщо була конвертація)
            Column(horizontalAlignment = Alignment.End) {
                val sign = if (isExpense) "-" else "+"
                Text(
                    text = "$sign${"%.2f".format(convertedAmount)} $baseCurrency",
                    color = if (isExpense) ExpenseRed else IncomeGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                if (originalCurrency != baseCurrency) {
                    Text(
                        text = "${"%.2f".format(originalAmount)} $originalCurrency",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
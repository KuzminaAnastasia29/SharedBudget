package com.example.sharedbudget.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.sharedbudget.data.local.entity.TransactionEntity
import com.example.sharedbudget.ui.viewmodel.BudgetViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainBudgetScreen(
    viewModel: BudgetViewModel,
    groupId: Int = 1
) {
    val uiState by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    // Завантажуємо дані групи при старті екрана
    LaunchedEffect(groupId) {
        viewModel.loadGroupData(groupId)
    }

    // Підрахунок поточного балансу зі списку транзакцій
    val totalBalance = remember(uiState.transactions) {
        uiState.transactions.sumOf { tx ->
            if (tx.type == "income") tx.convertedAmount else -tx.convertedAmount
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("SharedBudget") },
                actions = {
                    IconButton(onClick = { viewModel.refreshData(groupId) }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Оновити дані"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Додати витрату"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Картка загального балансу
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Спільний баланс групи",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = String.format("%.2f UAH", totalBalance),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (uiState.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
            }

            uiState.errorMessage?.let { error ->
                Text(
                    text = "Помилка синхронізації: $error",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            Text(
                text = "Останні транзакції",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            if (uiState.transactions.isEmpty() && !uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Транзакцій поки немає. Натисніть «+», щоб додати витрату.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(uiState.transactions, key = { it.id }) { transaction ->
                        TransactionCard(transaction = transaction)
                    }
                }
            }
        }
    }

    // Діалогова форма додавання нової витрати
    if (showAddDialog) {
        AddExpenseDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { amount, currency, note ->
                viewModel.createExpense(
                    groupId = groupId,
                    categoryId = 1,
                    amount = amount,
                    currency = currency,
                    note = note.ifBlank { null }
                )
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun TransactionCard(transaction: TransactionEntity) {
    val isExpense = transaction.type == "expense"
    val sign = if (isExpense) "-" else "+"
    val amountColor = if (isExpense) Color(0xFFD32F2F) else Color(0xFF388E3C)

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.note ?: "Витрата",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "${transaction.amount} ${transaction.currency}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "$sign${String.format("%.2f", transaction.convertedAmount)} UAH",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = amountColor
            )
        }
    }
}

@Composable
private fun AddExpenseDialog(
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, currency: String, note: String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var selectedCurrency by remember { mutableStateOf("UAH") }
    var noteText by remember { mutableStateOf("") }
    val currencies = listOf("UAH", "USD", "EUR", "PLN")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Нова витрата") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Сума") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    currencies.forEach { code ->
                        FilterChip(
                            selected = selectedCurrency == code,
                            onClick = { selectedCurrency = code },
                            label = { Text(code) }
                        )
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Коментар (наприклад, Продукти)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedAmount = amountText.replace(",", ".").toDoubleOrNull()
                    if (parsedAmount != null && parsedAmount > 0) {
                        onConfirm(parsedAmount, selectedCurrency, noteText)
                    }
                }
            ) {
                Text("Зберегти")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Скасувати")
            }
        }
    )
}
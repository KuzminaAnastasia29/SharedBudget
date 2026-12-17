package com.example.sharedbudget.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.sharedbudget.data.local.entity.TransactionEntity
import com.example.sharedbudget.data.remote.dto.CategoryDto
import com.example.sharedbudget.data.remote.dto.GoalDto
import com.example.sharedbudget.data.remote.dto.GroupBalanceDto
import com.example.sharedbudget.data.remote.dto.GroupDetailsDto
import com.example.sharedbudget.ui.viewmodel.BudgetViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainBudgetScreen(
    viewModel: BudgetViewModel,
    groupId: Int = 1
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) } // 0 - Бюджет, 1 - Цілі, 2 - Група
    var showAddTxDialog by remember { mutableStateOf(false) }
    var showAddGoalDialog by remember { mutableStateOf(false) }
    var goalToContribute by remember { mutableStateOf<GoalDto?>(null) }

    LaunchedEffect(groupId) {
        viewModel.loadGroupData(groupId)
    }

    val totalBalance = uiState.balance?.currentBalance ?: remember(uiState.transactions) {
        uiState.transactions.sumOf { tx ->
            if (tx.type == "income") tx.convertedAmount else -tx.convertedAmount
        }
    }

    val categoryMap = remember(uiState.categories) {
        uiState.categories.associateBy { it.id }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(uiState.groupDetails?.title ?: "SharedBudget")
                },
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
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Бюджет") },
                    label = { Text("Бюджет") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Star, contentDescription = "Цілі") },
                    label = { Text("Цілі") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Група") },
                    label = { Text("Група") }
                )
            }
        },
        floatingActionButton = {
            when (selectedTab) {
                0 -> FloatingActionButton(onClick = { showAddTxDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Додати транзакцію")
                }
                1 -> FloatingActionButton(onClick = { showAddGoalDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Додати ціль")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            if (uiState.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(6.dp))
            }

            uiState.errorMessage?.let { error ->
                Text(
                    text = "Помилка синхронізації: $error",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            when (selectedTab) {
                0 -> BudgetTabContent(
                    totalBalance = totalBalance,
                    balanceDto = uiState.balance,
                    transactions = uiState.transactions,
                    categoryMap = categoryMap,
                    isLoading = uiState.isLoading,
                    onDeleteTransaction = { txId ->
                        viewModel.deleteTransaction(groupId, txId)
                    }
                )
                1 -> GoalsTabContent(
                    goals = uiState.goals,
                    onContributeClick = { goal -> goalToContribute = goal }
                )
                2 -> GroupTabContent(
                    details = uiState.groupDetails
                )
            }
        }
    }

    if (showAddTxDialog) {
        AddTransactionDialog(
            categories = uiState.categories,
            onDismiss = { showAddTxDialog = false },
            onConfirm = { type, categoryId, amount, currency, note ->
                viewModel.createTransaction(
                    groupId = groupId,
                    categoryId = categoryId,
                    type = type,
                    amount = amount,
                    currency = currency,
                    note = note.ifBlank { null }
                )
                showAddTxDialog = false
            }
        )
    }

    if (showAddGoalDialog) {
        AddGoalDialog(
            onDismiss = { showAddGoalDialog = false },
            onConfirm = { title, targetAmount, deadline ->
                viewModel.createGoal(
                    groupId = groupId,
                    title = title,
                    targetAmount = targetAmount,
                    deadline = deadline.ifBlank { null }
                )
                showAddGoalDialog = false
            }
        )
    }

    goalToContribute?.let { goal ->
        ContributeGoalDialog(
            goal = goal,
            onDismiss = { goalToContribute = null },
            onConfirm = { amount ->
                viewModel.contributeToGoal(groupId, goal.id, amount)
                goalToContribute = null
            }
        )
    }
}

@Composable
private fun BudgetTabContent(
    totalBalance: Double,
    balanceDto: GroupBalanceDto?,
    transactions: List<TransactionEntity>,
    categoryMap: Map<Int, CategoryDto>,
    isLoading: Boolean,
    onDeleteTransaction: (Int) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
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

            if (balanceDto != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Доходи: +${String.format("%.2f", balanceDto.totalIncome)} UAH",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF2E7D32),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Витрати: -${String.format("%.2f", balanceDto.totalExpense)} UAH",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFC62828),
                        fontWeight = FontWeight.Medium
                    )
                }

                val limit = balanceDto.monthlyLimit
                if (limit != null && limit > 0) {
                    val progress = (balanceDto.totalExpense / limit).toFloat().coerceIn(0f, 1f)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Місячний ліміт витрат: ${String.format("%.0f", balanceDto.totalExpense)} / ${String.format("%.0f", limit)} UAH",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = if (progress >= 0.9f) Color(0xFFD32F2F) else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }

    Text(
        text = "Останні транзакції",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(vertical = 8.dp)
    )

    if (transactions.isEmpty() && !isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Транзакцій поки немає. Натисніть «+», щоб додати.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 84.dp)
        ) {
            items(transactions, key = { it.id }) { transaction ->
                val categoryName = transaction.categoryId?.let { categoryMap[it]?.name }
                TransactionCard(
                    transaction = transaction,
                    categoryName = categoryName,
                    onDelete = { onDeleteTransaction(transaction.id) }
                )
            }
        }
    }
}

@Composable
private fun TransactionCard(
    transaction: TransactionEntity,
    categoryName: String?,
    onDelete: () -> Unit
) {
    val isExpense = transaction.type == "expense"
    val sign = if (isExpense) "-" else "+"
    val amountColor = if (isExpense) Color(0xFFD32F2F) else Color(0xFF388E3C)

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.note ?: categoryName ?: if (isExpense) "Витрата" else "Дохід",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                val subtitle = buildString {
                    if (!categoryName.isNullOrBlank()) append("$categoryName • ")
                    append("${transaction.amount} ${transaction.currency}")
                    if (transaction.authorName.isNotBlank()) append(" • ${transaction.authorName}")
                }
                Text(
                    text = subtitle,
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
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Видалити",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun GoalsTabContent(
    goals: List<GoalDto>,
    onContributeClick: (GoalDto) -> Unit
) {
    Text(
        text = "Спільні цілі накопичення",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(vertical = 12.dp)
    )

    if (goals.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Цілей поки немає. Натисніть «+», щоб створити скарбничку.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 84.dp)
        ) {
            items(goals, key = { it.id }) { goal ->
                val progress = if (goal.targetAmount > 0) {
                    (goal.currentAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f)
                } else 0f

                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = goal.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${String.format("%.2f", goal.currentAmount)} / ${String.format("%.2f", goal.targetAmount)} UAH",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (!goal.deadline.isNullOrBlank()) {
                                    Text(
                                        text = "Дедлайн: ${goal.deadline}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            FilledTonalButton(onClick = { onContributeClick(goal) }) {
                                Text("Поповнити")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupTabContent(details: GroupDetailsDto?) {
    if (details == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text("Завантаження інформації про групу...")
        }
        return
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = details.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (!details.description.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = details.description,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Код запрошення: ${details.inviteCode}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Базова валюта: ${details.baseCurrency}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    details.monthlyLimit?.let {
                        Text(
                            text = "Місячний ліміт: ${String.format("%.2f", it)} ${details.baseCurrency}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Учасники групи (${details.members.size})",
                style = MaterialTheme.typography.titleMedium
            )
        }

        items(details.members, key = { it.userId }) { member ->
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = member.username,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = member.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AssistChip(
                        onClick = {},
                        label = { Text(member.role.uppercase()) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AddTransactionDialog(
    categories: List<CategoryDto>,
    onDismiss: () -> Unit,
    onConfirm: (type: String, categoryId: Int, amount: Double, currency: String, note: String) -> Unit
) {
    var selectedType by remember { mutableStateOf("expense") }
    var amountText by remember { mutableStateOf("") }
    var selectedCurrency by remember { mutableStateOf("UAH") }
    var noteText by remember { mutableStateOf("") }
    val currencies = listOf("UAH", "USD", "EUR", "PLN")

    val filteredCategories = remember(categories, selectedType) {
        categories.filter { it.type == selectedType }
    }
    var selectedCategoryId by remember(filteredCategories) {
        mutableIntStateOf(filteredCategories.firstOrNull()?.id ?: 1)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (selectedType == "expense") "Нова витрата" else "Новий дохід") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedType == "expense",
                        onClick = { selectedType = "expense" },
                        label = { Text("Витрата") }
                    )
                    FilterChip(
                        selected = selectedType == "income",
                        onClick = { selectedType = "income" },
                        label = { Text("Дохід") }
                    )
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Сума") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    currencies.forEach { code ->
                        FilterChip(
                            selected = selectedCurrency == code,
                            onClick = { selectedCurrency = code },
                            label = { Text(code) }
                        )
                    }
                }

                if (filteredCategories.isNotEmpty()) {
                    Text("Категорія:", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filteredCategories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Коментар") },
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
                        onConfirm(selectedType, selectedCategoryId, parsedAmount, selectedCurrency, noteText)
                    }
                }
            ) {
                Text("Зберегти")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Скасувати") }
        }
    )
}

@Composable
private fun AddGoalDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, targetAmount: Double, deadline: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Нова ціль накопичення") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Назва (напр. Відпустка)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it },
                    label = { Text("Цільова сума (UAH)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deadline,
                    onValueChange = { deadline = it },
                    label = { Text("Дедлайн (YYYY-MM-DD, необов'язково)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = targetText.replace(",", ".").toDoubleOrNull()
                    if (title.isNotBlank() && target != null && target > 0) {
                        onConfirm(title.trim(), target, deadline.trim())
                    }
                }
            ) {
                Text("Створити")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Скасувати") }
        }
    )
}

@Composable
private fun ContributeGoalDialog(
    goal: GoalDto,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double) -> Unit
) {
    var amountText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Поповнити «${goal.title}»") },
        text = {
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Сума поповнення (UAH)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.replace(",", ".").toDoubleOrNull()
                    if (amount != null && amount > 0) {
                        onConfirm(amount)
                    }
                }
            ) {
                Text("Поповнити")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Скасувати") }
        }
    )
}
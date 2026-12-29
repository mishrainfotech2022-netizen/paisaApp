package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.domain.MoneyFormatter
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.PaisaTheme
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDetailScreen(
    date: LocalDate,
    allTransactions: List<TransactionItem>,
    currencyCode: String,
    currencySymbol: String,
    onBack: () -> Unit,
    onAddForDate: (TransactionType, LocalDate) -> Unit,
    onEditTransaction: (TransactionItem) -> Unit,
    onDeleteTransaction: (TransactionItem) -> Unit
) {
    BackHandler(onBack = onBack)

    val dayTransactions = remember(date, allTransactions) {
        allTransactions.filter { it.date == date }.sortedByDescending { it.id }
    }
    val dayIncome = remember(dayTransactions) {
        dayTransactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amountPaise }
    }
    val dayExpense = remember(dayTransactions) {
        dayTransactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaise }
    }
    val dayNet = dayIncome - dayExpense

    var pendingDelete by remember { mutableStateOf<TransactionItem?>(null) }

    pendingDelete?.let { tx ->
        ConfirmDeleteDialog(
            title = "Delete ${tx.type.label}?",
            message = "Remove \"${tx.title}\" (${MoneyFormatter.format(tx.amountPaise, currencyCode, currencySymbol)})? Balances will recalculate automatically.",
            onConfirm = {
                onDeleteTransaction(tx)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = MoneyFormatter.formatDate(date),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = if (date == LocalDate.now()) "Today" else date.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("date_detail_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { onAddForDate(TransactionType.INCOME, date) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("date_add_income_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PaisaTheme.colors.income,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Income")
                }
                Button(
                    onClick = { onAddForDate(TransactionType.EXPENSE, date) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("date_add_expense_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PaisaTheme.colors.expense,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Rounded.Remove, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Expense")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(horizontalAlignment = Alignment.Start) {
                                Text("Income", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = MoneyFormatter.format(dayIncome, currencyCode, currencySymbol),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    color = PaisaTheme.colors.income,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Expenses", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = MoneyFormatter.format(dayExpense, currencyCode, currencySymbol),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    color = PaisaTheme.colors.expense,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Net", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = MoneyFormatter.format(dayNet, currencyCode, currencySymbol, showSign = dayNet > 0),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    color = if (dayNet >= 0) PaisaTheme.colors.income else PaisaTheme.colors.expense,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (dayTransactions.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder)
                        ) {
                            EmptyStateView(
                                title = "No entries on this day",
                                subtitle = "Use the buttons below to record income or expenses for ${MoneyFormatter.formatDate(date)}."
                            )
                        }
                    }
                } else {
                    item {
                        Text(
                            text = "${dayTransactions.size} transaction${if (dayTransactions.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(dayTransactions, key = { it.id }) { tx ->
                        TransactionRowCard(
                            transaction = tx,
                            currencyCode = currencyCode,
                            currencySymbol = currencySymbol,
                            onClick = { onEditTransaction(tx) },
                            onEdit = { onEditTransaction(tx) },
                            onDelete = { pendingDelete = tx }
                        )
                    }
                }
            }
        }
    }
}

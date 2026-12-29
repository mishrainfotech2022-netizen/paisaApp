package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.HistoryFilters
import com.example.data.model.PaisaConstants
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.domain.MoneyFormatter
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.PaisaTheme
import com.example.ui.viewmodel.PaisaTrackUiState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    uiState: PaisaTrackUiState,
    filters: HistoryFilters,
    onUpdateFilters: ((HistoryFilters) -> HistoryFilters) -> Unit,
    onClearFilters: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpCurrentMonth: () -> Unit,
    onAddTransaction: (TransactionType, LocalDate) -> Unit,
    onEditTransaction: (TransactionItem) -> Unit,
    onDeleteTransaction: (TransactionItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by rememberSaveable { mutableStateOf(TransactionType.EXPENSE) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showPaymentMenu by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<TransactionItem?>(null) }

    val currencyCode = uiState.config.currencyCode
    val currencySymbol = uiState.config.currencySymbol
    val accentColor = if (activeTab == TransactionType.INCOME) PaisaTheme.colors.income else PaisaTheme.colors.expense
    val accentBg = if (activeTab == TransactionType.INCOME) PaisaTheme.colors.incomeContainer else PaisaTheme.colors.expenseContainer

    val categoriesForTab = PaisaConstants.categoriesFor(activeTab)

    val filteredTransactions = remember(
        uiState.allTransactions,
        uiState.selectedMonth,
        activeTab,
        filters
    ) {
        uiState.allTransactions.filter { tx ->
            if (tx.type != activeTab) return@filter false
            if (filters.selectedDate != null) {
                if (tx.date != filters.selectedDate) return@filter false
            } else if (filters.filterBySelectedMonth) {
                if (tx.yearMonth != uiState.selectedMonth) return@filter false
            }
            if (filters.selectedCategory != null && tx.category != filters.selectedCategory) {
                return@filter false
            }
            if (filters.selectedPaymentMethod != null && tx.paymentMethod != filters.selectedPaymentMethod) {
                return@filter false
            }
            if (filters.query.isNotBlank()) {
                val q = filters.query.trim().lowercase()
                val matches = tx.title.lowercase().contains(q) ||
                    tx.notes.lowercase().contains(q) ||
                    tx.category.lowercase().contains(q)
                if (!matches) return@filter false
            }
            true
        }
    }

    val filteredTotal = remember(filteredTransactions) {
        filteredTransactions.sumOf { it.amountPaise }
    }

    if (showDatePicker) {
        val initialMillis = (filters.selectedDate ?: LocalDate.now())
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            onUpdateFilters { it.copy(selectedDate = picked) }
                        }
                        showDatePicker = false
                    }
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onUpdateFilters { it.copy(selectedDate = null) }
                        showDatePicker = false
                    }
                ) { Text(if (filters.selectedDate != null) "Clear" else "Cancel") }
            }
        ) {
            DatePicker(state = state)
        }
    }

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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 88.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Transaction History",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Browse, search, and filter income & expenses",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Segmented Tabs: Expense History | Income History
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(TransactionType.EXPENSE, TransactionType.INCOME).forEach { tab ->
                            val selected = activeTab == tab
                            val pillColor = if (tab == TransactionType.INCOME) {
                                PaisaTheme.colors.income
                            } else PaisaTheme.colors.expense
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("history_tab_${tab.name.lowercase()}")
                                    .clickable {
                                        activeTab = tab
                                        // Reset category filter if it belongs to the other type
                                        if (filters.selectedCategory != null &&
                                            filters.selectedCategory !in PaisaConstants.categoriesFor(tab)
                                        ) {
                                            onUpdateFilters { it.copy(selectedCategory = null) }
                                        }
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) pillColor else Color.Transparent
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (tab == TransactionType.EXPENSE) "Expense History" else "Income History",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Month selector (when filtering by month)
            if (filters.filterBySelectedMonth && filters.selectedDate == null) {
                item {
                    MonthSelectorBar(
                        selectedMonth = uiState.selectedMonth,
                        onPrevious = onPreviousMonth,
                        onNext = onNextMonth,
                        onJumpToday = onJumpCurrentMonth
                    )
                }
            }

            // Search Field
            item {
                OutlinedTextField(
                    value = filters.query,
                    onValueChange = { q -> onUpdateFilters { it.copy(query = q) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input"),
                    placeholder = { Text("Search by title, category, or note") },
                    leadingIcon = {
                        Icon(Icons.Outlined.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (filters.query.isNotEmpty()) {
                            IconButton(onClick = { onUpdateFilters { it.copy(query = "") } }) {
                                Icon(Icons.Outlined.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }

            // Filter Chips Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !filters.filterBySelectedMonth && filters.selectedDate == null,
                        onClick = {
                            onUpdateFilters {
                                it.copy(
                                    filterBySelectedMonth = !it.filterBySelectedMonth,
                                    selectedDate = null
                                )
                            }
                        },
                        label = {
                            Text(if (filters.filterBySelectedMonth) "This Month" else "All Months")
                        },
                        modifier = Modifier.testTag("history_scope_chip")
                    )

                    FilterChip(
                        selected = filters.selectedDate != null,
                        onClick = { showDatePicker = true },
                        label = {
                            Text(filters.selectedDate?.let { MoneyFormatter.formatDate(it) } ?: "Date")
                        },
                        leadingIcon = {
                            Icon(Icons.Outlined.CalendarMonth, null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accentBg,
                            selectedLabelColor = accentColor,
                            selectedLeadingIconColor = accentColor
                        ),
                        modifier = Modifier.testTag("history_date_filter_chip")
                    )

                    Box {
                        FilterChip(
                            selected = filters.selectedCategory != null,
                            onClick = { showCategoryMenu = true },
                            label = { Text(filters.selectedCategory ?: "Category") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Category, null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentBg,
                                selectedLabelColor = accentColor,
                                selectedLeadingIconColor = accentColor
                            ),
                            modifier = Modifier.testTag("history_category_filter_chip")
                        )
                        DropdownMenu(
                            expanded = showCategoryMenu,
                            onDismissRequest = { showCategoryMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Categories") },
                                onClick = {
                                    onUpdateFilters { it.copy(selectedCategory = null) }
                                    showCategoryMenu = false
                                }
                            )
                            categoriesForTab.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat) },
                                    onClick = {
                                        onUpdateFilters { it.copy(selectedCategory = cat) }
                                        showCategoryMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Box {
                        FilterChip(
                            selected = filters.selectedPaymentMethod != null,
                            onClick = { showPaymentMenu = true },
                            label = { Text(filters.selectedPaymentMethod ?: "Payment") },
                            leadingIcon = {
                                Icon(Icons.Outlined.CreditCard, null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentBg,
                                selectedLabelColor = accentColor,
                                selectedLeadingIconColor = accentColor
                            ),
                            modifier = Modifier.testTag("history_payment_filter_chip")
                        )
                        DropdownMenu(
                            expanded = showPaymentMenu,
                            onDismissRequest = { showPaymentMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Methods") },
                                onClick = {
                                    onUpdateFilters { it.copy(selectedPaymentMethod = null) }
                                    showPaymentMenu = false
                                }
                            )
                            PaisaConstants.PAYMENT_METHODS.forEach { method ->
                                DropdownMenuItem(
                                    text = { Text(method) },
                                    onClick = {
                                        onUpdateFilters { it.copy(selectedPaymentMethod = method) }
                                        showPaymentMenu = false
                                    }
                                )
                            }
                        }
                    }

                    if (filters.activeFilterCount > 0) {
                        TextButton(onClick = onClearFilters) {
                            Text("Clear (${filters.activeFilterCount})")
                        }
                    }
                }
            }

            // Total Summary Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = accentBg.copy(alpha = 0.72f)),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.24f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = when {
                                    filters.selectedDate != null -> "Total on ${MoneyFormatter.formatDate(filters.selectedDate)}"
                                    filters.filterBySelectedMonth -> "${MoneyFormatter.formatShortMonth(uiState.selectedMonth)} Total ${activeTab.label}"
                                    else -> "All-Time Filtered ${activeTab.label}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor
                            )
                            Text(
                                text = "${filteredTransactions.size} entry${if (filteredTransactions.size == 1) "" else "s"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = MoneyFormatter.format(filteredTotal, currencyCode, currencySymbol),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                            color = accentColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (filteredTransactions.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder)
                    ) {
                        EmptyStateView(
                            title = "No ${activeTab.label.lowercase()} records found",
                            subtitle = if (filters.activeFilterCount > 0) {
                                "Try clearing your search or filters to see more transactions."
                            } else {
                                "Tap the + button below to record your first ${activeTab.label.lowercase()} entry."
                            }
                        )
                    }
                }
            } else {
                items(filteredTransactions, key = { it.id }) { tx ->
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

        FloatingActionButton(
            onClick = { onAddTransaction(activeTab, LocalDate.now()) },
            containerColor = accentColor,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
                .testTag("history_fab_add")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add ${activeTab.label}"
            )
        }
    }
}

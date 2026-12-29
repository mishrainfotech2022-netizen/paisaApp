package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.domain.BudgetAlertLevel
import com.example.domain.MoneyFormatter
import com.example.ui.components.BudgetAlertBanner
import com.example.ui.components.BudgetProgressBar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.PaisaTheme
import com.example.ui.viewmodel.PaisaTrackUiState
import java.time.LocalDate

@Composable
fun HomeScreen(
    uiState: PaisaTrackUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpCurrentMonth: () -> Unit,
    onAddTransaction: (TransactionType, LocalDate) -> Unit,
    onEditTransaction: (TransactionItem) -> Unit,
    onViewAllHistory: () -> Unit,
    onOpenBudgetSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currencyCode = uiState.config.currencyCode
    val currencySymbol = uiState.config.currencySymbol
    val summary = uiState.monthlySummary
    val budget = uiState.budgetStatus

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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // App Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "PaisaTrack",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Offline personal ledger",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "Local",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Month Selector
            item {
                MonthSelectorBar(
                    selectedMonth = uiState.selectedMonth,
                    onPrevious = onPreviousMonth,
                    onNext = onNextMonth,
                    onJumpToday = onJumpCurrentMonth
                )
            }

            // Card 1: Hero Total Available Balance
            item {
                HeroBalanceCard(
                    totalBalancePaise = uiState.totalAvailableBalancePaise,
                    closingBalancePaise = summary.closingBalancePaise,
                    selectedMonthLabel = MoneyFormatter.formatShortMonth(uiState.selectedMonth),
                    currencyCode = currencyCode,
                    currencySymbol = currencySymbol,
                    initialCapitalPaise = uiState.config.openingCapitalPaise
                )
            }

            // Quick Action Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { onAddTransaction(TransactionType.INCOME, LocalDate.now()) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("quick_add_income_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PaisaTheme.colors.income,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Add Income",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = { onAddTransaction(TransactionType.EXPENSE, LocalDate.now()) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("quick_add_expense_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PaisaTheme.colors.expense,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Add Expense",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            // Budget warning banner if >= 80% or >= 100%
            if (budget.alertLevel == BudgetAlertLevel.WARNING_80 ||
                budget.alertLevel == BudgetAlertLevel.EXCEEDED_100
            ) {
                item {
                    BudgetAlertBanner(
                        budgetStatus = budget,
                        currencyCode = currencyCode,
                        currencySymbol = currencySymbol,
                        onSetOrEditBudget = onOpenBudgetSettings
                    )
                }
            }

            // Cards 2 & 3: Opening Balance + Monthly Savings
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        title = "Opening Balance",
                        value = MoneyFormatter.format(summary.openingBalancePaise, currencyCode, currencySymbol),
                        subtitle = "Carried forward",
                        icon = Icons.Outlined.AccountBalanceWallet,
                        accent = MaterialTheme.colorScheme.primary,
                        accentBg = MaterialTheme.colorScheme.primaryContainer,
                        valueColor = if (summary.openingBalancePaise >= 0) {
                            MaterialTheme.colorScheme.onSurface
                        } else PaisaTheme.colors.expense,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Monthly Savings",
                        value = MoneyFormatter.format(
                            summary.savingsPaise,
                            currencyCode,
                            currencySymbol,
                            showSign = summary.savingsPaise > 0
                        ),
                        subtitle = if (summary.savingsPaise >= 0) "Net positive" else "Over income",
                        icon = Icons.Outlined.Savings,
                        accent = if (summary.savingsPaise >= 0) PaisaTheme.colors.income else PaisaTheme.colors.expense,
                        accentBg = if (summary.savingsPaise >= 0) PaisaTheme.colors.incomeContainer else PaisaTheme.colors.expenseContainer,
                        valueColor = if (summary.savingsPaise >= 0) PaisaTheme.colors.income else PaisaTheme.colors.expense,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Cards 4 & 5: Monthly Income + Monthly Expenses
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        title = "Monthly Income",
                        value = MoneyFormatter.format(summary.incomePaise, currencyCode, currencySymbol),
                        subtitle = MoneyFormatter.formatShortMonth(uiState.selectedMonth),
                        icon = Icons.AutoMirrored.Outlined.TrendingUp,
                        accent = PaisaTheme.colors.income,
                        accentBg = PaisaTheme.colors.incomeContainer,
                        valueColor = PaisaTheme.colors.income,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Monthly Expenses",
                        value = MoneyFormatter.format(summary.expensePaise, currencyCode, currencySymbol),
                        subtitle = MoneyFormatter.formatShortMonth(uiState.selectedMonth),
                        icon = Icons.AutoMirrored.Outlined.TrendingDown,
                        accent = PaisaTheme.colors.expense,
                        accentBg = PaisaTheme.colors.expenseContainer,
                        valueColor = PaisaTheme.colors.expense,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Card 6: Monthly Budget Remaining
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("budget_remaining_card")
                        .clickable(onClick = onOpenBudgetSettings),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.TrackChanges,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Monthly Budget Remaining",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (budget.limitPaise > 0L) {
                                            "Budget ${MoneyFormatter.format(budget.limitPaise, currencyCode, currencySymbol)}"
                                        } else "Tap to set a monthly limit",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (budget.limitPaise > 0L) {
                                Text(
                                    text = MoneyFormatter.formatPercent(budget.usagePercent),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = when (budget.alertLevel) {
                                        BudgetAlertLevel.EXCEEDED_100 -> PaisaTheme.colors.expense
                                        BudgetAlertLevel.WARNING_80 -> PaisaTheme.colors.warning
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (budget.limitPaise > 0L) {
                            Spacer(Modifier.height(12.dp))
                            BudgetProgressBar(budgetStatus = budget)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Spent: ${MoneyFormatter.format(budget.spentPaise, currencyCode, currencySymbol)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (budget.remainingPaise >= 0) {
                                        "Left: ${MoneyFormatter.format(budget.remainingPaise, currencyCode, currencySymbol)}"
                                    } else {
                                        "Over: ${MoneyFormatter.format(-budget.remainingPaise, currencyCode, currencySymbol)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (budget.remainingPaise >= 0) PaisaTheme.colors.income else PaisaTheme.colors.expense,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Income vs Expense Summary Card
            item {
                IncomeVsExpenseSummaryCard(
                    incomePaise = summary.incomePaise,
                    expensePaise = summary.expensePaise,
                    savingsPaise = summary.savingsPaise,
                    currencyCode = currencyCode,
                    currencySymbol = currencySymbol
                )
            }

            // Recent Transactions
            item {
                SectionHeader(
                    title = "Recent Transactions",
                    actionLabel = if (uiState.allTransactions.isNotEmpty()) "View All" else null,
                    onActionClick = onViewAllHistory
                )
            }

            if (uiState.recentTransactions.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder)
                    ) {
                        EmptyStateView(
                            title = "No transactions yet",
                            subtitle = "Add your first income or expense to start tracking your balance and calendar."
                        )
                    }
                }
            } else {
                items(uiState.recentTransactions, key = { it.id }) { tx ->
                    TransactionRowCard(
                        transaction = tx,
                        currencyCode = currencyCode,
                        currencySymbol = currencySymbol,
                        onClick = { onEditTransaction(tx) }
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HeroBalanceCard(
    totalBalancePaise: Long,
    closingBalancePaise: Long,
    selectedMonthLabel: String,
    currencyCode: String,
    currencySymbol: String,
    initialCapitalPaise: Long
) {
    val startColor = PaisaTheme.colors.heroStart
    val endColor = PaisaTheme.colors.heroEnd
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(startColor, endColor)))
            .testTag("hero_balance_card")
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.minDimension * 0.72f,
                center = Offset(size.width * 0.92f, size.height * 0.15f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.minDimension * 0.48f,
                center = Offset(size.width * 0.12f, size.height * 1.05f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Text(
                text = "Total Available Balance",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.85f)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = MoneyFormatter.format(totalBalancePaise, currencyCode, currencySymbol),
                style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "$selectedMonthLabel Closing",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                    Text(
                        text = MoneyFormatter.format(closingBalancePaise, currencyCode, currencySymbol),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "Capital ${MoneyFormatter.format(initialCapitalPaise, currencyCode, currencySymbol)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    accentBg: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = valueColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun IncomeVsExpenseSummaryCard(
    incomePaise: Long,
    expensePaise: Long,
    savingsPaise: Long,
    currencyCode: String,
    currencySymbol: String
) {
    val total = (incomePaise + expensePaise).coerceAtLeast(1L)
    val incomeFraction = (incomePaise.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val expenseFraction = (expensePaise.toFloat() / total.toFloat()).coerceIn(0f, 1f)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Income vs Expense",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Savings ${
                        MoneyFormatter.format(savingsPaise, currencyCode, currencySymbol, showSign = savingsPaise > 0)
                    }",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = if (savingsPaise >= 0) PaisaTheme.colors.income else PaisaTheme.colors.expense,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (incomePaise == 0L && expensePaise == 0L) {
                    Spacer(Modifier.fillMaxSize())
                } else {
                    if (incomeFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(incomeFraction.coerceAtLeast(0.02f))
                                .height(12.dp)
                                .background(PaisaTheme.colors.income)
                        )
                    }
                    if (expenseFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(expenseFraction.coerceAtLeast(0.02f))
                                .height(12.dp)
                                .background(PaisaTheme.colors.expense)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        tint = PaisaTheme.colors.income,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "In: ${MoneyFormatter.format(incomePaise, currencyCode, currencySymbol)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = PaisaTheme.colors.income,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = null,
                        tint = PaisaTheme.colors.expense,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Out: ${MoneyFormatter.format(expensePaise, currencyCode, currencySymbol)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = PaisaTheme.colors.expense,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

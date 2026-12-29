package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.MoneyFormatter
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.DailySpendingBarChart
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GroupedIncomeExpenseBarChart
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.SavingsTrendLineChart
import com.example.ui.components.YearSelectorBar
import com.example.ui.theme.ChartColors
import com.example.ui.theme.PaisaTheme
import com.example.ui.viewmodel.PaisaTrackUiState
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private enum class ReportMode(val label: String) {
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

@Composable
fun ReportsScreen(
    uiState: PaisaTrackUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpCurrentMonth: () -> Unit,
    onPreviousYear: () -> Unit,
    onNextYear: () -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by rememberSaveable { mutableStateOf(ReportMode.MONTHLY) }
    val currencyCode = uiState.config.currencyCode
    val currencySymbol = uiState.config.currencySymbol
    val report = uiState.monthlyReport
    val yearly = uiState.yearlyReport

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Reports & Analytics",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Live analytics powered by your local database",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Monthly / Yearly Mode Switch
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
                        ReportMode.entries.forEach { option ->
                            val selected = mode == option
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("reports_mode_${option.name.lowercase()}")
                                    .clickable { mode = option },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = option.label,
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

            if (mode == ReportMode.MONTHLY) {
                item {
                    MonthSelectorBar(
                        selectedMonth = uiState.selectedMonth,
                        onPrevious = onPreviousMonth,
                        onNext = onNextMonth,
                        onJumpToday = onJumpCurrentMonth
                    )
                }

                // Monthly Income / Expense / Savings Report Cards
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ReportStatCard(
                            label = "Income",
                            amount = MoneyFormatter.format(report.summary.incomePaise, currencyCode, currencySymbol),
                            deltaText = formatDeltaText(
                                report.comparison.incomeDeltaPaise,
                                report.comparison.incomeDeltaPercent,
                                currencyCode,
                                currencySymbol
                            ),
                            positiveIsGood = true,
                            isDeltaPositive = report.comparison.incomeDeltaPaise >= 0L,
                            valueColor = PaisaTheme.colors.income,
                            modifier = Modifier.weight(1f)
                        )
                        ReportStatCard(
                            label = "Expenses",
                            amount = MoneyFormatter.format(report.summary.expensePaise, currencyCode, currencySymbol),
                            deltaText = formatDeltaText(
                                report.comparison.expenseDeltaPaise,
                                report.comparison.expenseDeltaPercent,
                                currencyCode,
                                currencySymbol
                            ),
                            positiveIsGood = false,
                            isDeltaPositive = report.comparison.expenseDeltaPaise >= 0L,
                            valueColor = PaisaTheme.colors.expense,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Monthly Savings + Previous Month Comparison
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Monthly Savings & Previous Month Comparison",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = MoneyFormatter.formatShortMonth(uiState.selectedMonth),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = MoneyFormatter.format(
                                            report.summary.savingsPaise,
                                            currencyCode,
                                            currencySymbol,
                                            showSign = report.summary.savingsPaise > 0
                                        ),
                                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                        color = if (report.summary.savingsPaise >= 0) PaisaTheme.colors.income else PaisaTheme.colors.expense,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "vs ${MoneyFormatter.formatShortMonth(report.previousSummary.yearMonth)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = MoneyFormatter.format(
                                            report.comparison.savingsDeltaPaise,
                                            currencyCode,
                                            currencySymbol,
                                            showSign = report.comparison.savingsDeltaPaise > 0
                                        ),
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                        color = if (report.comparison.savingsDeltaPaise >= 0) PaisaTheme.colors.income else PaisaTheme.colors.expense,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider(color = PaisaTheme.colors.cardBorder)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Opening: ${MoneyFormatter.format(report.summary.openingBalancePaise, currencyCode, currencySymbol)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Closing: ${MoneyFormatter.format(report.summary.closingBalancePaise, currencyCode, currencySymbol)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Category-wise Expense Breakdown
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Category-wise Expense Breakdown",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(12.dp))
                            if (report.expenseByCategory.isEmpty()) {
                                EmptyStateView(
                                    title = "No expenses this month",
                                    subtitle = "Add expenses to see your category donut chart and breakdown."
                                )
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CategoryDonutChart(items = report.expenseByCategory)
                                }
                                Spacer(Modifier.height(16.dp))
                                report.expenseByCategory.forEachIndexed { idx, item ->
                                    val dotColor = ChartColors[idx % ChartColors.size]
                                    Column(modifier = Modifier.padding(vertical = 5.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(dotColor)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = item.category,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "(${MoneyFormatter.formatPercent(item.percentage)})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = MoneyFormatter.format(item.amountPaise, currencyCode, currencySymbol),
                                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        LinearProgressIndicator(
                                            progress = { (item.percentage / 100.0).toFloat().coerceIn(0f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(CircleShape),
                                            color = dotColor,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                            strokeCap = StrokeCap.Round
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Daily Spending Report & Highest Spending Day
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Daily Spending Report",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(10.dp))
                            val highest = report.highestSpendingDay
                            if (highest == null) {
                                Text(
                                    text = "No daily spending recorded for ${MoneyFormatter.formatMonth(uiState.selectedMonth)}.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = PaisaTheme.colors.expenseContainer,
                                    border = BorderStroke(1.dp, PaisaTheme.colors.expense.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.EventBusy,
                                            contentDescription = null,
                                            tint = PaisaTheme.colors.expense,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Highest Spending Day",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = PaisaTheme.colors.expense,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = MoneyFormatter.formatFullDate(highest.date),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = MoneyFormatter.format(highest.expensePaise, currencyCode, currencySymbol),
                                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                            color = PaisaTheme.colors.expense,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                DailySpendingBarChart(
                                    dailyExpenses = report.dailyExpenses,
                                    highestDayOfMonth = highest.date.dayOfMonth
                                )
                            }
                        }
                    }
                }
            } else {
                // Yearly Report Mode
                item {
                    YearSelectorBar(
                        year = uiState.selectedReportYear,
                        onPrevious = onPreviousYear,
                        onNext = onNextYear
                    )
                }

                // Yearly Totals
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
                            Column {
                                Text("Yearly Income", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = MoneyFormatter.format(yearly.totalIncomePaise, currencyCode, currencySymbol),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    color = PaisaTheme.colors.income,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Yearly Expense", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = MoneyFormatter.format(yearly.totalExpensePaise, currencyCode, currencySymbol),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    color = PaisaTheme.colors.expense,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Yearly Savings", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = MoneyFormatter.format(
                                        yearly.totalSavingsPaise,
                                        currencyCode,
                                        currencySymbol,
                                        showSign = yearly.totalSavingsPaise > 0
                                    ),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    color = if (yearly.totalSavingsPaise >= 0) PaisaTheme.colors.income else PaisaTheme.colors.expense,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Income vs Expense Grouped Bar Chart
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Income vs Expense (${yearly.year})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(10.dp))
                            GroupedIncomeExpenseBarChart(monthlySummaries = yearly.monthlySummaries)
                        }
                    }
                }

                // Monthly Savings Trend Chart
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Monthly Savings Trend (${yearly.year})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(10.dp))
                            SavingsTrendLineChart(monthlySummaries = yearly.monthlySummaries)
                        }
                    }
                }

                // 12-Month Breakdown Table
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Month-by-Month Summary",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text("Month", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.9f))
                                Text("Income", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.1f))
                                Text("Expense", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.1f))
                                Text("Savings", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.1f))
                            }
                            Spacer(Modifier.height(6.dp))
                            HorizontalDivider(color = PaisaTheme.colors.cardBorder)
                            yearly.monthlySummaries.forEach { m ->
                                val monthLabel = YearMonth.of(m.yearMonth.year, m.yearMonth.monthValue)
                                    .month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = monthLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(0.9f)
                                    )
                                    Text(
                                        text = MoneyFormatter.formatCompact(m.incomePaise, currencySymbol, currencyCode == "INR"),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = PaisaTheme.colors.income,
                                        modifier = Modifier.weight(1.1f),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = MoneyFormatter.formatCompact(m.expensePaise, currencySymbol, currencyCode == "INR"),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = PaisaTheme.colors.expense,
                                        modifier = Modifier.weight(1.1f),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = (if (m.savingsPaise > 0) "+" else if (m.savingsPaise < 0) "-" else "") +
                                            MoneyFormatter.formatCompact(m.savingsPaise, currencySymbol, currencyCode == "INR"),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = if (m.savingsPaise >= 0) PaisaTheme.colors.income else PaisaTheme.colors.expense,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1.1f),
                                        maxLines = 1
                                    )
                                }
                                HorizontalDivider(color = PaisaTheme.colors.cardBorder.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ReportStatCard(
    label: String,
    amount: String,
    deltaText: String,
    positiveIsGood: Boolean,
    isDeltaPositive: Boolean,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val isGoodTrend = (isDeltaPositive && positiveIsGood) || (!isDeltaPositive && !positiveIsGood)
    val trendColor = if (isGoodTrend) PaisaTheme.colors.income else PaisaTheme.colors.expense
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = amount,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = valueColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isDeltaPositive) Icons.AutoMirrored.Outlined.TrendingUp else Icons.AutoMirrored.Outlined.TrendingDown,
                    contentDescription = null,
                    tint = trendColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = deltaText,
                    style = MaterialTheme.typography.labelSmall,
                    color = trendColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatDeltaText(
    deltaPaise: Long,
    deltaPercent: Double?,
    currencyCode: String,
    currencySymbol: String
): String {
    if (deltaPaise == 0L) return "Same as last month"
    val pct = deltaPercent?.let { " (${MoneyFormatter.formatPercent(it)})" } ?: ""
    val prefix = if (deltaPaise > 0) "+" else ""
    return "$prefix${MoneyFormatter.format(deltaPaise, currencyCode, currencySymbol)}$pct"
}

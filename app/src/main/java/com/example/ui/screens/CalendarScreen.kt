package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PaisaConstants
import com.example.data.model.TransactionType
import com.example.domain.DaySummary
import com.example.domain.MoneyFormatter
import com.example.ui.components.MonthSelectorBar
import com.example.ui.theme.PaisaTheme
import com.example.ui.viewmodel.PaisaTrackUiState
import java.time.DayOfWeek
import java.time.LocalDate

@Composable
fun CalendarScreen(
    uiState: PaisaTrackUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpCurrentMonth: () -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onQuickAddForToday: (TransactionType) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedMonth = uiState.selectedMonth
    val today = LocalDate.now()
    val firstDay = selectedMonth.atDay(1)
    val daysInMonth = selectedMonth.lengthOfMonth()
    // Sun = 0, Mon = 1, ... Sat = 6
    val leadingBlanks = when (firstDay.dayOfWeek) {
        DayOfWeek.SUNDAY -> 0
        DayOfWeek.MONDAY -> 1
        DayOfWeek.TUESDAY -> 2
        DayOfWeek.WEDNESDAY -> 3
        DayOfWeek.THURSDAY -> 4
        DayOfWeek.FRIDAY -> 5
        DayOfWeek.SATURDAY -> 6
    }
    val totalSlots = ((leadingBlanks + daysInMonth + 6) / 7) * 7
    val weeks = (0 until totalSlots / 7).toList()
    val weekdayLabels = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    val currencyOption = PaisaConstants.currencyFor(uiState.config.currencyCode)
    val symbol = uiState.config.currencySymbol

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
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Monthly Calendar",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap any date to view, add, edit, or delete entries",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                MonthSelectorBar(
                    selectedMonth = selectedMonth,
                    onPrevious = onPreviousMonth,
                    onNext = onNextMonth,
                    onJumpToday = onJumpCurrentMonth
                )
            }

            // Monthly Summary Strip
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        CalendarSummaryPill(
                            label = "Income",
                            amount = MoneyFormatter.format(
                                uiState.monthlySummary.incomePaise,
                                uiState.config.currencyCode,
                                symbol
                            ),
                            color = PaisaTheme.colors.income,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(34.dp)
                                .background(PaisaTheme.colors.cardBorder)
                                .align(Alignment.CenterVertically)
                        )
                        CalendarSummaryPill(
                            label = "Expenses",
                            amount = MoneyFormatter.format(
                                uiState.monthlySummary.expensePaise,
                                uiState.config.currencyCode,
                                symbol
                            ),
                            color = PaisaTheme.colors.expense,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(34.dp)
                                .background(PaisaTheme.colors.cardBorder)
                                .align(Alignment.CenterVertically)
                        )
                        CalendarSummaryPill(
                            label = "Savings",
                            amount = MoneyFormatter.format(
                                uiState.monthlySummary.savingsPaise,
                                uiState.config.currencyCode,
                                symbol,
                                showSign = uiState.monthlySummary.savingsPaise > 0
                            ),
                            color = if (uiState.monthlySummary.savingsPaise >= 0) {
                                PaisaTheme.colors.income
                            } else PaisaTheme.colors.expense,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Interactive Calendar Grid Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calendar_grid_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)) {
                        // Weekday headers
                        Row(modifier = Modifier.fillMaxWidth()) {
                            weekdayLabels.forEachIndexed { idx, day ->
                                Text(
                                    text = day,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (idx == 0) PaisaTheme.colors.expense.copy(alpha = 0.85f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        weeks.forEach { weekIndex ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                for (col in 0 until 7) {
                                    val slot = weekIndex * 7 + col
                                    val dayNumber = slot - leadingBlanks + 1
                                    if (dayNumber in 1..daysInMonth) {
                                        val date = selectedMonth.atDay(dayNumber)
                                        val summary = uiState.daySummaries[date]
                                        CalendarDayCell(
                                            dayNumber = dayNumber,
                                            isToday = date == today,
                                            daySummary = summary,
                                            currencySymbol = symbol,
                                            useIndianUnits = currencyOption.usesIndianGrouping,
                                            onClick = { onDateSelected(date) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        Spacer(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(64.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Legend
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = PaisaTheme.colors.income, label = "Daily Income")
                    LegendDot(color = PaisaTheme.colors.expense, label = "Daily Expense")
                    LegendDot(color = MaterialTheme.colorScheme.primary, label = "Today")
                }
            }

            // Quick Add Today Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { onQuickAddForToday(TransactionType.INCOME) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("calendar_add_income_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PaisaTheme.colors.income,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Income", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = { onQuickAddForToday(TransactionType.EXPENSE) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("calendar_add_expense_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PaisaTheme.colors.expense,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.Remove, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Expense", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            item { Spacer(Modifier.height(10.dp)) }
        }
    }
}

@Composable
private fun CalendarDayCell(
    dayNumber: Int,
    isToday: Boolean,
    daySummary: DaySummary?,
    currencySymbol: String,
    useIndianUnits: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasTransactions = daySummary?.hasTransactions == true
    val bgColor = when {
        isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        hasTransactions -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
        else -> Color.Transparent
    }
    val borderColor = when {
        isToday -> MaterialTheme.colorScheme.primary
        hasTransactions -> PaisaTheme.colors.cardBorder
        else -> Color.Transparent
    }

    Column(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(
                        width = if (isToday) 1.5.dp else 1.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(10.dp)
                    )
                } else Modifier
            )
            .testTag("calendar_day_$dayNumber")
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = dayNumber.toString(),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (isToday || hasTransactions) FontWeight.Bold else FontWeight.Medium
            )
            if (hasTransactions) {
                Spacer(Modifier.width(2.dp))
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                daySummary.incomePaise > 0 && daySummary.expensePaise > 0 -> MaterialTheme.colorScheme.primary
                                daySummary.incomePaise > 0 -> PaisaTheme.colors.income
                                else -> PaisaTheme.colors.expense
                            }
                        )
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            if ((daySummary?.incomePaise ?: 0L) > 0L) {
                Text(
                    text = MoneyFormatter.formatCompact(daySummary!!.incomePaise, currencySymbol, useIndianUnits),
                    fontSize = 8.5.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = PaisaTheme.colors.income,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
            if ((daySummary?.expensePaise ?: 0L) > 0L) {
                Text(
                    text = MoneyFormatter.formatCompact(daySummary!!.expensePaise, currencySymbol, useIndianUnits),
                    fontSize = 8.5.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = PaisaTheme.colors.expense,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}

@Composable
private fun CalendarSummaryPill(
    label: String,
    amount: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = amount,
            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            color = color,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

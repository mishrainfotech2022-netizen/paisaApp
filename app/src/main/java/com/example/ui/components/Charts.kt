package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.domain.CategoryBreakdown
import com.example.domain.MonthlySummary
import com.example.ui.theme.ChartColors
import com.example.ui.theme.PaisaTheme
import kotlin.math.abs

private val MONTH_SHORT = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")

@Composable
fun GroupedIncomeExpenseBarChart(
    monthlySummaries: List<MonthlySummary>,
    modifier: Modifier = Modifier
) {
    val incomeColor = PaisaTheme.colors.income
    val expenseColor = PaisaTheme.colors.expense
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val maxVal = monthlySummaries
        .maxOfOrNull { maxOf(it.incomePaise, it.expensePaise) }
        ?.coerceAtLeast(1L) ?: 1L

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ChartLegendItem(incomeColor, "Income")
            ChartLegendItem(expenseColor, "Expense")
        }
        Spacer(Modifier.height(12.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
        ) {
            val count = monthlySummaries.size.coerceAtLeast(1)
            val horizontalLines = 3
            for (i in 0..horizontalLines) {
                val y = size.height * (i.toFloat() / horizontalLines.toFloat())
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val groupWidth = size.width / count
            val barWidth = (groupWidth * 0.3f).coerceIn(4.dp.toPx(), 12.dp.toPx())
            val barGap = 2.dp.toPx()

            monthlySummaries.forEachIndexed { idx, summary ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val incHeight = (summary.incomePaise.toFloat() / maxVal.toFloat()) * (size.height - 6.dp.toPx())
                val expHeight = (summary.expensePaise.toFloat() / maxVal.toFloat()) * (size.height - 6.dp.toPx())

                if (summary.incomePaise > 0L) {
                    drawRoundRect(
                        color = incomeColor,
                        topLeft = Offset(centerX - barWidth - barGap / 2f, size.height - incHeight),
                        size = Size(barWidth, incHeight.coerceAtLeast(3.dp.toPx())),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }
                if (summary.expensePaise > 0L) {
                    drawRoundRect(
                        color = expenseColor,
                        topLeft = Offset(centerX + barGap / 2f, size.height - expHeight),
                        size = Size(barWidth, expHeight.coerceAtLeast(3.dp.toPx())),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            monthlySummaries.forEachIndexed { idx, _ ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = MONTH_SHORT.getOrElse(idx) { "" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun SavingsTrendLineChart(
    monthlySummaries: List<MonthlySummary>,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val positiveColor = PaisaTheme.colors.income
    val negativeColor = PaisaTheme.colors.expense
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val minVal = monthlySummaries.minOfOrNull { it.savingsPaise }?.coerceAtMost(0L) ?: 0L
    val maxVal = monthlySummaries.maxOfOrNull { it.savingsPaise }?.coerceAtLeast(0L) ?: 0L
    val span = (maxVal - minVal).coerceAtLeast(1L)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            if (monthlySummaries.isEmpty()) return@Canvas
            val padY = 12.dp.toPx()
            val usableH = size.height - padY * 2f

            fun yFor(value: Long): Float {
                val ratio = (value - minVal).toFloat() / span.toFloat()
                return padY + usableH * (1f - ratio)
            }

            // Zero baseline
            val zeroY = yFor(0L)
            drawLine(
                color = gridColor,
                start = Offset(0f, zeroY),
                end = Offset(size.width, zeroY),
                strokeWidth = 1.5.dp.toPx()
            )

            val stepX = if (monthlySummaries.size > 1) {
                size.width / (monthlySummaries.size - 1)
            } else 0f

            val points = monthlySummaries.mapIndexed { idx, m ->
                Offset(idx * stepX, yFor(m.savingsPaise))
            }

            val linePath = Path().apply {
                points.forEachIndexed { idx, pt ->
                    if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(points.last().x, zeroY)
                lineTo(points.first().x, zeroY)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.24f), lineColor.copy(alpha = 0.02f))
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )

            points.forEachIndexed { idx, pt ->
                val value = monthlySummaries[idx].savingsPaise
                val dotColor = if (value >= 0L) positiveColor else negativeColor
                drawCircle(color = Color.White, radius = 5.dp.toPx(), center = pt)
                drawCircle(color = dotColor, radius = 3.5.dp.toPx(), center = pt)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            monthlySummaries.forEachIndexed { idx, _ ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = MONTH_SHORT.getOrElse(idx) { "" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryDonutChart(
    items: List<CategoryBreakdown>,
    modifier: Modifier = Modifier
) {
    val total = items.sumOf { it.amountPaise }.coerceAtLeast(1L)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = modifier.size(164.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(164.dp)) {
            val strokeWidth = 24.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)

            if (items.isEmpty()) {
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )
            } else {
                var startAngle = -90f
                items.forEachIndexed { idx, item ->
                    val sweep = (item.amountPaise.toFloat() / total.toFloat()) * 360f
                    drawArc(
                        color = ChartColors[idx % ChartColors.size],
                        startAngle = startAngle,
                        sweepAngle = sweep.coerceAtLeast(2f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${items.size}",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (items.size == 1) "Category" else "Categories",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun DailySpendingBarChart(
    dailyExpenses: Map<Int, Long>,
    highestDayOfMonth: Int?,
    modifier: Modifier = Modifier
) {
    val normalColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
    val highestColor = PaisaTheme.colors.expense
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxVal = dailyExpenses.values.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    val days = dailyExpenses.keys.sorted()

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
        ) {
            if (days.isEmpty()) return@Canvas
            drawLine(
                color = gridColor,
                start = Offset(0f, size.height),
                end = Offset(size.width, size.height),
                strokeWidth = 1.dp.toPx()
            )
            val slot = size.width / days.size
            val barW = (slot * 0.68f).coerceAtLeast(3.dp.toPx())
            days.forEachIndexed { idx, day ->
                val amt = dailyExpenses[day] ?: 0L
                if (amt > 0L) {
                    val h = (amt.toFloat() / maxVal.toFloat()) * (size.height - 8.dp.toPx())
                    val color = if (day == highestDayOfMonth) highestColor else normalColor
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(idx * slot + (slot - barW) / 2f, size.height - h),
                        size = Size(barW, h.coerceAtLeast(3.dp.toPx())),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val midDay = (days.lastOrNull() ?: 30) / 2
            Text("Day 1", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Day $midDay", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Day ${days.lastOrNull() ?: 30}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (abs(maxVal) > 1L) {
            Spacer(Modifier.height(4.dp))
            ChartLegendItem(highestColor, "Highest spending day")
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

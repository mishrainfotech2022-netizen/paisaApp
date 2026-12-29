package com.example.domain

import com.example.data.model.CurrencyOption
import com.example.data.model.PaisaConstants
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

enum class BudgetAlertLevel {
    NONE,
    ON_TRACK,
    WARNING_80,
    EXCEEDED_100
}

data class BudgetStatus(
    val yearMonth: YearMonth,
    val limitPaise: Long,
    val spentPaise: Long,
    val remainingPaise: Long,
    val usagePercent: Double,
    val alertLevel: BudgetAlertLevel,
    val isCustomForMonth: Boolean
)

data class MonthlySummary(
    val yearMonth: YearMonth,
    val openingBalancePaise: Long,
    val incomePaise: Long,
    val expensePaise: Long,
    val savingsPaise: Long,
    val closingBalancePaise: Long,
    val transactionCount: Int
)

data class DaySummary(
    val date: LocalDate,
    val incomePaise: Long,
    val expensePaise: Long,
    val transactionCount: Int
) {
    val netPaise: Long get() = incomePaise - expensePaise
    val hasTransactions: Boolean get() = transactionCount > 0
}

data class CategoryBreakdown(
    val category: String,
    val amountPaise: Long,
    val percentage: Double,
    val transactionCount: Int
)

data class MonthDelta(
    val incomeDeltaPaise: Long,
    val incomeDeltaPercent: Double?,
    val expenseDeltaPaise: Long,
    val expenseDeltaPercent: Double?,
    val savingsDeltaPaise: Long
)

data class MonthlyReport(
    val summary: MonthlySummary,
    val previousSummary: MonthlySummary,
    val comparison: MonthDelta,
    val expenseByCategory: List<CategoryBreakdown>,
    val incomeByCategory: List<CategoryBreakdown>,
    val dailyExpenses: Map<Int, Long>,
    val highestSpendingDay: DaySummary?,
    val budgetStatus: BudgetStatus
)

data class YearlyReport(
    val year: Int,
    val totalIncomePaise: Long,
    val totalExpensePaise: Long,
    val totalSavingsPaise: Long,
    val monthlySummaries: List<MonthlySummary>
)

object FinanceCalculator {

    fun calculateTotalAvailableBalance(
        initialCapitalPaise: Long,
        allTransactions: List<TransactionItem>
    ): Long {
        var totalIncome = 0L
        var totalExpense = 0L
        for (tx in allTransactions) {
            if (tx.type == TransactionType.INCOME) {
                totalIncome += tx.amountPaise
            } else {
                totalExpense += tx.amountPaise
            }
        }
        return initialCapitalPaise + totalIncome - totalExpense
    }

    /**
     * Opening Balance(M) = Initial Capital + all income before M - all expenses before M.
     * Carried-forward balances are NEVER counted as new income.
     */
    fun calculateMonthlySummary(
        yearMonth: YearMonth,
        initialCapitalPaise: Long,
        allTransactions: List<TransactionItem>
    ): MonthlySummary {
        var priorIncome = 0L
        var priorExpense = 0L
        var monthIncome = 0L
        var monthExpense = 0L
        var monthCount = 0

        for (tx in allTransactions) {
            when {
                tx.yearMonth.isBefore(yearMonth) -> {
                    if (tx.type == TransactionType.INCOME) priorIncome += tx.amountPaise
                    else priorExpense += tx.amountPaise
                }
                tx.yearMonth == yearMonth -> {
                    monthCount++
                    if (tx.type == TransactionType.INCOME) monthIncome += tx.amountPaise
                    else monthExpense += tx.amountPaise
                }
            }
        }

        val opening = initialCapitalPaise + priorIncome - priorExpense
        val savings = monthIncome - monthExpense
        val closing = opening + monthIncome - monthExpense

        return MonthlySummary(
            yearMonth = yearMonth,
            openingBalancePaise = opening,
            incomePaise = monthIncome,
            expensePaise = monthExpense,
            savingsPaise = savings,
            closingBalancePaise = closing,
            transactionCount = monthCount
        )
    }

    fun calculateBudgetStatus(
        yearMonth: YearMonth,
        spentPaise: Long,
        monthBudgetMap: Map<String, Long>,
        defaultBudgetPaise: Long
    ): BudgetStatus {
        val hasExplicitEntry = monthBudgetMap.containsKey(yearMonth.toString())
        val customLimit = monthBudgetMap[yearMonth.toString()]
        val effectiveLimit = if (hasExplicitEntry) customLimit ?: 0L else defaultBudgetPaise
        val isCustom = hasExplicitEntry

        if (effectiveLimit <= 0L) {
            return BudgetStatus(
                yearMonth = yearMonth,
                limitPaise = 0L,
                spentPaise = spentPaise,
                remainingPaise = 0L,
                usagePercent = 0.0,
                alertLevel = BudgetAlertLevel.NONE,
                isCustomForMonth = isCustom
            )
        }

        val remaining = effectiveLimit - spentPaise
        val usagePercent = (spentPaise.toDouble() / effectiveLimit.toDouble()) * 100.0
        val alertLevel = when {
            usagePercent >= 100.0 -> BudgetAlertLevel.EXCEEDED_100
            usagePercent >= 80.0 -> BudgetAlertLevel.WARNING_80
            else -> BudgetAlertLevel.ON_TRACK
        }

        return BudgetStatus(
            yearMonth = yearMonth,
            limitPaise = effectiveLimit,
            spentPaise = spentPaise,
            remainingPaise = remaining,
            usagePercent = usagePercent,
            alertLevel = alertLevel,
            isCustomForMonth = isCustom
        )
    }

    fun calculateDaySummariesForMonth(
        yearMonth: YearMonth,
        allTransactions: List<TransactionItem>
    ): Map<LocalDate, DaySummary> {
        val grouped = allTransactions
            .filter { it.yearMonth == yearMonth }
            .groupBy { it.date }

        return grouped.mapValues { (date, txs) ->
            val inc = txs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountPaise }
            val exp = txs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaise }
            DaySummary(
                date = date,
                incomePaise = inc,
                expensePaise = exp,
                transactionCount = txs.size
            )
        }
    }

    fun calculateMonthlyReport(
        yearMonth: YearMonth,
        initialCapitalPaise: Long,
        allTransactions: List<TransactionItem>,
        monthBudgetMap: Map<String, Long>,
        defaultBudgetPaise: Long
    ): MonthlyReport {
        val current = calculateMonthlySummary(yearMonth, initialCapitalPaise, allTransactions)
        val previous = calculateMonthlySummary(yearMonth.minusMonths(1), initialCapitalPaise, allTransactions)

        val monthTxs = allTransactions.filter { it.yearMonth == yearMonth }
        val expenseTxs = monthTxs.filter { it.type == TransactionType.EXPENSE }
        val incomeTxs = monthTxs.filter { it.type == TransactionType.INCOME }

        val expenseByCategory = buildCategoryBreakdown(expenseTxs, current.expensePaise)
        val incomeByCategory = buildCategoryBreakdown(incomeTxs, current.incomePaise)

        val daySummaries = calculateDaySummariesForMonth(yearMonth, allTransactions)
        val dailyExpenses = (1..yearMonth.lengthOfMonth()).associateWith { day ->
            daySummaries[yearMonth.atDay(day)]?.expensePaise ?: 0L
        }
        val highestDay = daySummaries.values
            .filter { it.expensePaise > 0L }
            .maxByOrNull { it.expensePaise }

        val incomeDelta = current.incomePaise - previous.incomePaise
        val expenseDelta = current.expensePaise - previous.expensePaise
        val savingsDelta = current.savingsPaise - previous.savingsPaise

        val comparison = MonthDelta(
            incomeDeltaPaise = incomeDelta,
            incomeDeltaPercent = percentChange(previous.incomePaise, current.incomePaise),
            expenseDeltaPaise = expenseDelta,
            expenseDeltaPercent = percentChange(previous.expensePaise, current.expensePaise),
            savingsDeltaPaise = savingsDelta
        )

        val budgetStatus = calculateBudgetStatus(
            yearMonth = yearMonth,
            spentPaise = current.expensePaise,
            monthBudgetMap = monthBudgetMap,
            defaultBudgetPaise = defaultBudgetPaise
        )

        return MonthlyReport(
            summary = current,
            previousSummary = previous,
            comparison = comparison,
            expenseByCategory = expenseByCategory,
            incomeByCategory = incomeByCategory,
            dailyExpenses = dailyExpenses,
            highestSpendingDay = highestDay,
            budgetStatus = budgetStatus
        )
    }

    fun calculateYearlyReport(
        year: Int,
        initialCapitalPaise: Long,
        allTransactions: List<TransactionItem>
    ): YearlyReport {
        val summaries = (1..12).map { month ->
            calculateMonthlySummary(
                yearMonth = YearMonth.of(year, month),
                initialCapitalPaise = initialCapitalPaise,
                allTransactions = allTransactions
            )
        }
        val totalIncome = summaries.sumOf { it.incomePaise }
        val totalExpense = summaries.sumOf { it.expensePaise }
        return YearlyReport(
            year = year,
            totalIncomePaise = totalIncome,
            totalExpensePaise = totalExpense,
            totalSavingsPaise = totalIncome - totalExpense,
            monthlySummaries = summaries
        )
    }

    private fun buildCategoryBreakdown(
        transactions: List<TransactionItem>,
        totalPaise: Long
    ): List<CategoryBreakdown> {
        if (transactions.isEmpty() || totalPaise <= 0L) return emptyList()
        return transactions
            .groupBy { it.category }
            .map { (category, list) ->
                val sum = list.sumOf { it.amountPaise }
                CategoryBreakdown(
                    category = category,
                    amountPaise = sum,
                    percentage = (sum.toDouble() / totalPaise.toDouble()) * 100.0,
                    transactionCount = list.size
                )
            }
            .sortedByDescending { it.amountPaise }
    }

    private fun percentChange(previous: Long, current: Long): Double? {
        if (previous == 0L) return null
        return ((current - previous).toDouble() / abs(previous).toDouble()) * 100.0
    }
}

object MoneyFormatter {

    private val monthFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    private val shortMonthFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault())
    private val dateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())
    private val fullDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy", Locale.getDefault())

    fun formatMonth(yearMonth: YearMonth): String = yearMonth.format(monthFormatter)
    fun formatShortMonth(yearMonth: YearMonth): String = yearMonth.format(shortMonthFormatter)
    fun formatDate(date: LocalDate): String = date.format(dateFormatter)
    fun formatFullDate(date: LocalDate): String = date.format(fullDateFormatter)

    /**
     * Parses a user-entered decimal string (e.g. "50000", "1,234.50") safely into integer paise.
     * Returns null if invalid.
     */
    fun parseAmountToPaise(input: String): Long? {
        val cleaned = input.trim().replace(",", "").replace(" ", "")
        if (cleaned.isEmpty()) return null
        return try {
            val bd = BigDecimal(cleaned)
                .multiply(BigDecimal(100))
                .setScale(0, RoundingMode.HALF_UP)
            bd.longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    fun paiseToEditableString(paise: Long): String {
        if (paise == 0L) return ""
        val absPaise = abs(paise)
        val whole = absPaise / 100
        val frac = absPaise % 100
        return if (frac == 0L) whole.toString()
        else String.format(Locale.US, "%d.%02d", whole, frac)
    }

    fun format(
        paise: Long,
        currencyCode: String = "INR",
        currencySymbol: String? = null,
        showSign: Boolean = false
    ): String {
        val option = PaisaConstants.currencyFor(currencyCode)
        val symbol = currencySymbol ?: option.symbol
        val isNegative = paise < 0L
        val absPaise = abs(paise)
        val whole = absPaise / 100
        val frac = absPaise % 100

        val groupedWhole = if (option.usesIndianGrouping) {
            formatIndianGrouping(whole)
        } else {
            val symbols = DecimalFormatSymbols(Locale.US)
            DecimalFormat("#,##0", symbols).format(whole)
        }

        val number = if (frac == 0L) {
            groupedWhole
        } else {
            "$groupedWhole.${String.format(Locale.US, "%02d", frac)}"
        }

        val prefix = when {
            isNegative -> "-$symbol"
            showSign && paise > 0L -> "+$symbol"
            else -> symbol
        }
        return "$prefix$number"
    }

    /**
     * Compact amount string for tight calendar day cells (e.g. ₹1.2k, ₹450, ₹2.5L).
     */
    fun formatCompact(paise: Long, currencySymbol: String = "₹", useIndianUnits: Boolean = true): String {
        val absRupees = abs(paise) / 100.0
        val formatted = when {
            useIndianUnits && absRupees >= 10000000 -> formatTrimmed(absRupees / 10000000.0) + "Cr"
            useIndianUnits && absRupees >= 100000 -> formatTrimmed(absRupees / 100000.0) + "L"
            absRupees >= 1000 -> formatTrimmed(absRupees / 1000.0) + "k"
            else -> {
                val whole = abs(paise) / 100
                whole.toString()
            }
        }
        return "$currencySymbol$formatted"
    }

    private fun formatTrimmed(value: Double): String {
        val rounded = String.format(Locale.US, "%.1f", value)
        return rounded.removeSuffix(".0")
    }

    private fun formatIndianGrouping(number: Long): String {
        val str = number.toString()
        if (str.length <= 3) return str
        val lastThree = str.substring(str.length - 3)
        val remaining = str.substring(0, str.length - 3)
        val sb = StringBuilder()
        var i = remaining.length
        while (i > 0) {
            val start = maxOf(0, i - 2)
            if (sb.isNotEmpty()) sb.insert(0, ",")
            sb.insert(0, remaining.substring(start, i))
            i -= 2
        }
        return "$sb,$lastThree"
    }

    fun formatPercent(percent: Double): String {
        val absVal = abs(percent)
        val rounded = String.format(Locale.US, "%.1f", absVal).removeSuffix(".0")
        return "$rounded%"
    }

    fun formatCsvAmount(paise: Long): String {
        val bd = BigDecimal(paise).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        return bd.toPlainString()
    }
}

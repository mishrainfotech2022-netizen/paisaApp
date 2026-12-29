package com.example

import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.domain.BudgetAlertLevel
import com.example.domain.FinanceCalculator
import com.example.domain.MoneyFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class FinanceCalculatorTest {

    private fun tx(
        id: Long,
        type: TransactionType,
        rupees: Long,
        year: Int,
        month: Int,
        day: Int,
        category: String = if (type == TransactionType.INCOME) "Salary" else "Food"
    ): TransactionItem {
        val date = LocalDate.of(year, month, day)
        return TransactionItem(
            id = id,
            type = type,
            amountPaise = rupees * 100L,
            title = "Item $id",
            category = category,
            date = date,
            yearMonth = YearMonth.from(date),
            paymentMethod = "UPI",
            notes = "",
            createdAt = 0L,
            updatedAt = 0L
        )
    }

    @Test
    fun carryForwardBalanceMatchesExactRulesWithoutDoubleCounting() {
        val initialCapital = 50_000L * 100L // ₹50,000
        val transactions = listOf(
            tx(1, TransactionType.INCOME, 30_000, 2026, 1, 5, "Salary"),
            tx(2, TransactionType.EXPENSE, 10_000, 2026, 1, 10, "Bills"),
            tx(3, TransactionType.INCOME, 25_000, 2026, 2, 5, "Salary"),
            tx(4, TransactionType.EXPENSE, 35_000, 2026, 2, 20, "Shopping")
        )

        val jan = FinanceCalculator.calculateMonthlySummary(
            yearMonth = YearMonth.of(2026, 1),
            initialCapitalPaise = initialCapital,
            allTransactions = transactions
        )
        assertEquals(50_000_00L, jan.openingBalancePaise)
        assertEquals(30_000_00L, jan.incomePaise)
        assertEquals(10_000_00L, jan.expensePaise)
        assertEquals(20_000_00L, jan.savingsPaise)
        assertEquals(70_000_00L, jan.closingBalancePaise)

        val feb = FinanceCalculator.calculateMonthlySummary(
            yearMonth = YearMonth.of(2026, 2),
            initialCapitalPaise = initialCapital,
            allTransactions = transactions
        )
        // Next month opening MUST equal previous month closing
        assertEquals(jan.closingBalancePaise, feb.openingBalancePaise)
        // Carried-forward balance is NOT counted as income
        assertEquals(25_000_00L, feb.incomePaise)
        assertEquals(35_000_00L, feb.expensePaise)
        assertEquals(-10_000_00L, feb.savingsPaise)
        assertEquals(60_000_00L, feb.closingBalancePaise)

        // Total Available Balance = 50k + 55k - 45k = 60k
        val total = FinanceCalculator.calculateTotalAvailableBalance(initialCapital, transactions)
        assertEquals(60_000_00L, total)
        assertEquals(feb.closingBalancePaise, total)
    }

    @Test
    fun editingOrDeletingOldTransactionRecalculatesSubsequentBalances() {
        val initialCapital = 10_000_00L
        val original = listOf(
            tx(1, TransactionType.EXPENSE, 2_000, 2026, 3, 2)
        )
        val aprilBefore = FinanceCalculator.calculateMonthlySummary(
            YearMonth.of(2026, 4), initialCapital, original
        )
        assertEquals(8_000_00L, aprilBefore.openingBalancePaise)

        // Suppose old March transaction is edited from ₹2,000 to ₹5,000
        val edited = listOf(
            tx(1, TransactionType.EXPENSE, 5_000, 2026, 3, 2)
        )
        val aprilAfterEdit = FinanceCalculator.calculateMonthlySummary(
            YearMonth.of(2026, 4), initialCapital, edited
        )
        assertEquals(5_000_00L, aprilAfterEdit.openingBalancePaise)

        // Suppose old March transaction is deleted
        val aprilAfterDelete = FinanceCalculator.calculateMonthlySummary(
            YearMonth.of(2026, 4), initialCapital, emptyList()
        )
        assertEquals(10_000_00L, aprilAfterDelete.openingBalancePaise)
    }

    @Test
    fun budgetThresholdsTriggerAt80And100Percent() {
        val ym = YearMonth.of(2026, 12)
        val budgets = mapOf(ym.toString() to 20_000_00L)

        val onTrack = FinanceCalculator.calculateBudgetStatus(ym, 10_000_00L, budgets, 0L)
        assertEquals(BudgetAlertLevel.ON_TRACK, onTrack.alertLevel)
        assertEquals(10_000_00L, onTrack.remainingPaise)

        val warn80 = FinanceCalculator.calculateBudgetStatus(ym, 16_000_00L, budgets, 0L)
        assertEquals(BudgetAlertLevel.WARNING_80, warn80.alertLevel)
        assertEquals(80.0, warn80.usagePercent, 0.01)

        val exceeded = FinanceCalculator.calculateBudgetStatus(ym, 22_500_00L, budgets, 0L)
        assertEquals(BudgetAlertLevel.EXCEEDED_100, exceeded.alertLevel)
        assertEquals(-2_500_00L, exceeded.remainingPaise)
    }

    @Test
    fun monthlyReportFindsHighestSpendingDayAndCategoryBreakdown() {
        val transactions = listOf(
            tx(1, TransactionType.EXPENSE, 500, 2026, 6, 3, "Food"),
            tx(2, TransactionType.EXPENSE, 2_500, 2026, 6, 15, "Travel"),
            tx(3, TransactionType.EXPENSE, 1_000, 2026, 6, 15, "Food")
        )
        val report = FinanceCalculator.calculateMonthlyReport(
            yearMonth = YearMonth.of(2026, 6),
            initialCapitalPaise = 0L,
            allTransactions = transactions,
            monthBudgetMap = emptyMap(),
            defaultBudgetPaise = 0L
        )
        val highest = requireNotNull(report.highestSpendingDay)
        assertEquals(LocalDate.of(2026, 6, 15), highest.date)
        assertEquals(3_500_00L, highest.expensePaise)
        assertEquals("Travel", report.expenseByCategory.first().category)
    }

    @Test
    fun indianCurrencyFormattingAndPaiseParsingAreExact() {
        assertEquals("₹1,25,000", MoneyFormatter.format(125_000_00L, "INR"))
        assertEquals("₹50,000.50", MoneyFormatter.format(50_000_50L, "INR"))
        assertEquals("-₹1,200", MoneyFormatter.format(-1_200_00L, "INR"))
        assertEquals(123456L, MoneyFormatter.parseAmountToPaise("1,234.56"))
        assertEquals(5000000L, MoneyFormatter.parseAmountToPaise("50000"))
        assertNull(MoneyFormatter.parseAmountToPaise("abc"))
        assertTrue(MoneyFormatter.formatCompact(250_000_00L, "₹", true) == "₹2.5L")
    }
}

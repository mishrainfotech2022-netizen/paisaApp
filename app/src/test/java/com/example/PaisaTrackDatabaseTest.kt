package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PaisaTrackDatabase
import com.example.data.model.TransactionType
import com.example.data.repository.PaisaTrackRepository
import com.example.domain.BudgetAlertLevel
import com.example.domain.FinanceCalculator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PaisaTrackDatabaseTest {

    private lateinit var database: PaisaTrackDatabase
    private lateinit var repository: PaisaTrackRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, PaisaTrackDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = PaisaTrackRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun roomCrudAndCalendarTotalsUpdateAccurately() = runTest {
        val day = LocalDate.of(2026, 12, 15)
        repository.completeOnboarding(
            openingCapitalPaise = 50_000_00L,
            currencyCode = "INR",
            currencySymbol = "₹",
            monthlyBudgetPaise = 20_000_00L,
            currentMonth = YearMonth.of(2026, 12)
        )

        // Add Income & Expense
        repository.saveTransaction(
            type = TransactionType.INCOME,
            amountPaise = 30_000_00L,
            title = "Salary, December",
            category = "Salary",
            date = day,
            paymentMethod = "Bank Transfer",
            notes = "Monthly credit"
        )
        repository.saveTransaction(
            type = TransactionType.EXPENSE,
            amountPaise = 16_000_00L,
            title = "Groceries",
            category = "Food",
            date = day,
            paymentMethod = "UPI",
            notes = ""
        )

        var all = repository.allTransactions.first()
        assertEquals(2, all.size)

        // Verify calendar totals for the day
        var days = FinanceCalculator.calculateDaySummariesForMonth(YearMonth.of(2026, 12), all)
        assertEquals(30_000_00L, days[day]?.incomePaise)
        assertEquals(16_000_00L, days[day]?.expensePaise)

        // Verify 80% budget warning (16k of 20k)
        var budgets = repository.allBudgets.first()
        var budgetStatus = FinanceCalculator.calculateBudgetStatus(
            YearMonth.of(2026, 12),
            spentPaise = 16_000_00L,
            monthBudgetMap = budgets,
            defaultBudgetPaise = 20_000_00L
        )
        assertEquals(BudgetAlertLevel.WARNING_80, budgetStatus.alertLevel)

        // Edit expense to 21,000 -> exceeds 100% budget and updates calendar total
        val expenseTx = all.first { it.type == TransactionType.EXPENSE }
        repository.saveTransaction(
            id = expenseTx.id,
            type = TransactionType.EXPENSE,
            amountPaise = 21_000_00L,
            title = "Groceries & Appliances",
            category = "Household",
            date = day,
            paymentMethod = "Credit Card",
            notes = "Updated"
        )
        all = repository.allTransactions.first()
        days = FinanceCalculator.calculateDaySummariesForMonth(YearMonth.of(2026, 12), all)
        assertEquals(21_000_00L, days[day]?.expensePaise)

        budgetStatus = FinanceCalculator.calculateBudgetStatus(
            YearMonth.of(2026, 12),
            spentPaise = 21_000_00L,
            monthBudgetMap = budgets,
            defaultBudgetPaise = 20_000_00L
        )
        assertEquals(BudgetAlertLevel.EXCEEDED_100, budgetStatus.alertLevel)

        // Verify CSV export escapes commas properly
        val csv = repository.generateCsvExport()
        assertTrue(csv.contains("\"Salary, December\""))
        assertTrue(csv.contains("21000.00"))

        // Verify Backup -> Clear/Wipe -> Restore round-trip preserves everything
        val backupJson = repository.generateBackupJson()
        val preview = repository.parseBackupPreview(backupJson).getOrThrow()
        assertEquals(2, preview.transactionCount)
        assertEquals(1, preview.budgetCount)
        assertEquals(50_000_00L, preview.openingCapitalPaise)

        // Corrupt backup must fail safely
        assertTrue(repository.parseBackupPreview("{\"app\":\"Other\"}").isFailure)
        assertTrue(repository.parseBackupPreview("not-json").isFailure)

        // Mutate capital & delete tx, then restore backup
        repository.updateOpeningCapital(1_000_00L)
        repository.deleteTransaction(expenseTx.id)
        assertEquals(1, repository.allTransactions.first().size)

        val restoredCount = repository.restoreBackupJson(backupJson).getOrThrow()
        assertEquals(2, restoredCount)
        assertEquals(50_000_00L, repository.appConfig.first().openingCapitalPaise)

        // Verify explicit per-month budget reset overrides default budget
        repository.setMonthlyBudget(YearMonth.of(2026, 12), limitPaise = 0L, applyAsDefault = false)
        budgets = repository.allBudgets.first()
        val resetStatus = FinanceCalculator.calculateBudgetStatus(
            YearMonth.of(2026, 12),
            spentPaise = 5_000_00L,
            monthBudgetMap = budgets,
            defaultBudgetPaise = 20_000_00L
        )
        assertEquals(BudgetAlertLevel.NONE, resetStatus.alertLevel)
        assertEquals(0L, resetStatus.limitPaise)
    }
}

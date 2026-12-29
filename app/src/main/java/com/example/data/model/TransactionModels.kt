package com.example.data.model

import java.time.LocalDate
import java.time.YearMonth

enum class TransactionType(val value: String, val label: String) {
    INCOME("INCOME", "Income"),
    EXPENSE("EXPENSE", "Expense");

    companion object {
        fun fromValue(value: String): TransactionType =
            entries.firstOrNull { it.value.equals(value, ignoreCase = true) } ?: EXPENSE
    }
}

enum class ThemeMode(val value: String, val label: String) {
    LIGHT("LIGHT", "Light"),
    DARK("DARK", "Dark"),
    SYSTEM("SYSTEM", "System Default");

    companion object {
        fun fromValue(value: String): ThemeMode =
            entries.firstOrNull { it.value.equals(value, ignoreCase = true) } ?: LIGHT
    }
}

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val label: String,
    val usesIndianGrouping: Boolean = false
)

object PaisaConstants {
    const val DEFAULT_APK_RELEASES_URL =
        "https://github.com/mishrainfotech2022-netizen/paisaApp/releases"

    val INCOME_CATEGORIES = listOf(
        "Salary",
        "Business Income",
        "Bonus",
        "Gift",
        "Other Income"
    )

    val EXPENSE_CATEGORIES = listOf(
        "Food",
        "Travel",
        "Shopping",
        "Bills",
        "Medical",
        "Education",
        "Fuel",
        "Entertainment",
        "Household",
        "Other"
    )

    val PAYMENT_METHODS = listOf(
        "UPI",
        "Cash",
        "Bank Transfer",
        "Debit Card",
        "Credit Card",
        "Other"
    )

    val CURRENCIES = listOf(
        CurrencyOption("INR", "₹", "Indian Rupee (₹)", usesIndianGrouping = true),
        CurrencyOption("USD", "$", "US Dollar ($)"),
        CurrencyOption("EUR", "€", "Euro (€)"),
        CurrencyOption("GBP", "£", "British Pound (£)"),
        CurrencyOption("AED", "AED ", "UAE Dirham (AED)"),
        CurrencyOption("JPY", "¥", "Japanese Yen (¥)")
    )

    fun categoriesFor(type: TransactionType): List<String> =
        if (type == TransactionType.INCOME) INCOME_CATEGORIES else EXPENSE_CATEGORIES

    fun currencyFor(code: String): CurrencyOption =
        CURRENCIES.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: CURRENCIES.first()
}

data class TransactionItem(
    val id: Long,
    val type: TransactionType,
    val amountPaise: Long,
    val title: String,
    val category: String,
    val date: LocalDate,
    val yearMonth: YearMonth,
    val paymentMethod: String,
    val notes: String,
    val createdAt: Long,
    val updatedAt: Long
)

data class AppConfig(
    val openingCapitalPaise: Long = 0L,
    val currencyCode: String = "INR",
    val currencySymbol: String = "₹",
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val defaultMonthlyBudgetPaise: Long = 0L,
    val hasCompletedOnboarding: Boolean = false,
    val apkUpdateUrl: String = PaisaConstants.DEFAULT_APK_RELEASES_URL
)

data class HistoryFilters(
    val query: String = "",
    val selectedDate: LocalDate? = null,
    val selectedCategory: String? = null,
    val selectedPaymentMethod: String? = null,
    val filterBySelectedMonth: Boolean = true
) {
    val activeFilterCount: Int
        get() = listOfNotNull(
            selectedDate,
            selectedCategory,
            selectedPaymentMethod
        ).size + if (query.isNotBlank()) 1 else 0
}

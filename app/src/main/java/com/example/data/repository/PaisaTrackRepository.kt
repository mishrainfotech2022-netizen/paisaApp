package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AppConfigEntity
import com.example.data.local.MonthlyBudgetEntity
import com.example.data.local.PaisaTrackDatabase
import com.example.data.local.TransactionEntity
import com.example.data.model.AppConfig
import com.example.data.model.ThemeMode
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.domain.MoneyFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

data class BackupPreview(
    val schemaVersion: Int,
    val exportedAtMillis: Long,
    val transactionCount: Int,
    val budgetCount: Int,
    val openingCapitalPaise: Long,
    val currencyCode: String,
    val rawJson: String
)

class PaisaTrackRepository(private val database: PaisaTrackDatabase) {
    private val transactionDao = database.transactionDao()
    private val budgetDao = database.budgetDao()
    private val configDao = database.appConfigDao()

    val allTransactions: Flow<List<TransactionItem>> =
        transactionDao.observeAllTransactions().map { list -> list.map { it.toDomain() } }

    val allBudgets: Flow<Map<String, Long>> =
        budgetDao.observeAllBudgets().map { list -> list.associate { it.yearMonth to it.limitPaise } }

    val appConfig: Flow<AppConfig> =
        configDao.observeConfig().map { it?.toDomain() ?: AppConfig() }

    suspend fun saveTransaction(
        id: Long = 0L,
        type: TransactionType,
        amountPaise: Long,
        title: String,
        category: String,
        date: LocalDate,
        paymentMethod: String,
        notes: String
    ) {
        val now = System.currentTimeMillis()
        val yearMonth = YearMonth.from(date).toString()
        if (id == 0L) {
            transactionDao.insertTransaction(
                TransactionEntity(
                    type = type.value,
                    amountPaise = amountPaise,
                    title = title.trim(),
                    category = category,
                    dateEpochDay = date.toEpochDay(),
                    yearMonth = yearMonth,
                    paymentMethod = paymentMethod,
                    notes = notes.trim(),
                    createdAt = now,
                    updatedAt = now
                )
            )
        } else {
            val existing = transactionDao.getTransactionById(id)
            transactionDao.updateTransaction(
                TransactionEntity(
                    id = id,
                    type = type.value,
                    amountPaise = amountPaise,
                    title = title.trim(),
                    category = category,
                    dateEpochDay = date.toEpochDay(),
                    yearMonth = yearMonth,
                    paymentMethod = paymentMethod,
                    notes = notes.trim(),
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now
                )
            )
        }
    }

    suspend fun deleteTransaction(id: Long) {
        transactionDao.deleteTransactionById(id)
    }

    suspend fun setMonthlyBudget(yearMonth: YearMonth, limitPaise: Long, applyAsDefault: Boolean = false) {
        database.withTransaction {
            budgetDao.upsertBudget(
                MonthlyBudgetEntity(
                    yearMonth = yearMonth.toString(),
                    limitPaise = limitPaise.coerceAtLeast(0L),
                    updatedAt = System.currentTimeMillis()
                )
            )
            if (applyAsDefault) {
                val current = configDao.getConfigOnce() ?: AppConfigEntity()
                configDao.upsertConfig(current.copy(defaultMonthlyBudgetPaise = limitPaise.coerceAtLeast(0L)))
            }
        }
    }

    suspend fun completeOnboarding(
        openingCapitalPaise: Long,
        currencyCode: String,
        currencySymbol: String,
        monthlyBudgetPaise: Long,
        currentMonth: YearMonth
    ) {
        database.withTransaction {
            val current = configDao.getConfigOnce() ?: AppConfigEntity()
            configDao.upsertConfig(
                current.copy(
                    openingCapitalPaise = openingCapitalPaise,
                    currencyCode = currencyCode,
                    currencySymbol = currencySymbol,
                    defaultMonthlyBudgetPaise = monthlyBudgetPaise.coerceAtLeast(0L),
                    hasCompletedOnboarding = true
                )
            )
            if (monthlyBudgetPaise > 0L) {
                budgetDao.upsertBudget(
                    MonthlyBudgetEntity(
                        yearMonth = currentMonth.toString(),
                        limitPaise = monthlyBudgetPaise,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun updateOpeningCapital(openingCapitalPaise: Long) {
        val current = configDao.getConfigOnce() ?: AppConfigEntity()
        configDao.upsertConfig(current.copy(openingCapitalPaise = openingCapitalPaise))
    }

    suspend fun updateCurrency(code: String, symbol: String) {
        val current = configDao.getConfigOnce() ?: AppConfigEntity()
        configDao.upsertConfig(current.copy(currencyCode = code, currencySymbol = symbol))
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        val current = configDao.getConfigOnce() ?: AppConfigEntity()
        configDao.upsertConfig(current.copy(themeMode = mode.value))
    }

    suspend fun updateApkUrl(url: String) {
        val current = configDao.getConfigOnce() ?: AppConfigEntity()
        configDao.upsertConfig(current.copy(apkUpdateUrl = url.trim()))
    }

    suspend fun generateCsvExport(): String = withContext(Dispatchers.Default) {
        val config = configDao.getConfigOnce()?.toDomain() ?: AppConfig()
        val txs = transactionDao.getAllTransactionsOnce().map { it.toDomain() }
        val sb = StringBuilder()
        sb.appendLine("Date,Month,Type,Title,Category,Amount (${config.currencyCode}),Payment Method,Notes")
        for (tx in txs) {
            val row = listOf(
                tx.date.toString(),
                tx.yearMonth.toString(),
                tx.type.label,
                escapeCsv(tx.title),
                escapeCsv(tx.category),
                MoneyFormatter.formatCsvAmount(tx.amountPaise),
                escapeCsv(tx.paymentMethod),
                escapeCsv(tx.notes)
            )
            sb.appendLine(row.joinToString(","))
        }
        sb.toString()
    }

    suspend fun generateBackupJson(): String = withContext(Dispatchers.Default) {
        val config = configDao.getConfigOnce() ?: AppConfigEntity()
        val budgets = budgetDao.getAllBudgetsOnce()
        val transactions = transactionDao.getAllTransactionsOnce()

        val root = JSONObject()
        root.put("app", "PaisaTrack")
        root.put("schemaVersion", 1)
        root.put("exportedAtMillis", Instant.now().toEpochMilli())

        root.put("config", JSONObject().apply {
            put("openingCapitalPaise", config.openingCapitalPaise)
            put("currencyCode", config.currencyCode)
            put("currencySymbol", config.currencySymbol)
            put("themeMode", config.themeMode)
            put("defaultMonthlyBudgetPaise", config.defaultMonthlyBudgetPaise)
            put("hasCompletedOnboarding", config.hasCompletedOnboarding)
            put("apkUpdateUrl", config.apkUpdateUrl)
        })

        val budgetsArr = JSONArray()
        for (b in budgets) {
            budgetsArr.put(JSONObject().apply {
                put("yearMonth", b.yearMonth)
                put("limitPaise", b.limitPaise)
                put("updatedAt", b.updatedAt)
            })
        }
        root.put("budgets", budgetsArr)

        val txArr = JSONArray()
        for (t in transactions) {
            txArr.put(JSONObject().apply {
                put("type", t.type)
                put("amountPaise", t.amountPaise)
                put("title", t.title)
                put("category", t.category)
                put("dateEpochDay", t.dateEpochDay)
                put("yearMonth", t.yearMonth)
                put("paymentMethod", t.paymentMethod)
                put("notes", t.notes)
                put("createdAt", t.createdAt)
                put("updatedAt", t.updatedAt)
            })
        }
        root.put("transactions", txArr)

        root.toString(2)
    }

    fun parseBackupPreview(rawJson: String): Result<BackupPreview> = runCatching {
        val root = JSONObject(rawJson)
        val appName = root.optString("app", "")
        require(appName == "PaisaTrack") { "Selected file is not a valid PaisaTrack backup." }
        val schemaVersion = root.getInt("schemaVersion")
        require(schemaVersion <= 1) { "Backup version ($schemaVersion) is newer than this app supports." }
        val configObj = root.getJSONObject("config")
        val budgetsArr = root.optJSONArray("budgets") ?: JSONArray()
        val txArr = root.optJSONArray("transactions") ?: JSONArray()
        for (i in 0 until budgetsArr.length()) {
            val b = budgetsArr.getJSONObject(i)
            YearMonth.parse(b.getString("yearMonth"))
            require(b.getLong("limitPaise") >= 0L) { "Backup contains an invalid negative budget." }
        }
        for (i in 0 until txArr.length()) {
            val t = txArr.getJSONObject(i)
            YearMonth.parse(t.getString("yearMonth"))
            require(t.getLong("amountPaise") > 0L) { "Backup contains an invalid transaction amount." }
        }
        BackupPreview(
            schemaVersion = schemaVersion,
            exportedAtMillis = root.optLong("exportedAtMillis", System.currentTimeMillis()),
            transactionCount = txArr.length(),
            budgetCount = budgetsArr.length(),
            openingCapitalPaise = configObj.optLong("openingCapitalPaise", 0L),
            currencyCode = configObj.optString("currencyCode", "INR"),
            rawJson = rawJson
        )
    }

    suspend fun restoreBackupJson(rawJson: String): Result<Int> = runCatching {
        val root = JSONObject(rawJson)
        require(root.optString("app", "") == "PaisaTrack") {
            "Selected file is not a valid PaisaTrack backup."
        }
        val configObj = root.getJSONObject("config")
        val newConfig = AppConfigEntity(
            id = 1,
            openingCapitalPaise = configObj.optLong("openingCapitalPaise", 0L),
            currencyCode = configObj.optString("currencyCode", "INR"),
            currencySymbol = configObj.optString("currencySymbol", "₹"),
            themeMode = configObj.optString("themeMode", ThemeMode.LIGHT.value),
            defaultMonthlyBudgetPaise = configObj.optLong("defaultMonthlyBudgetPaise", 0L),
            hasCompletedOnboarding = true,
            apkUpdateUrl = configObj.optString("apkUpdateUrl", "").ifBlank {
                com.example.data.model.PaisaConstants.DEFAULT_APK_RELEASES_URL
            }
        )

        val budgetsArr = root.optJSONArray("budgets") ?: JSONArray()
        val budgets = mutableListOf<MonthlyBudgetEntity>()
        for (i in 0 until budgetsArr.length()) {
            val obj = budgetsArr.getJSONObject(i)
            budgets.add(
                MonthlyBudgetEntity(
                    yearMonth = obj.getString("yearMonth"),
                    limitPaise = obj.getLong("limitPaise"),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }

        val txArr = root.optJSONArray("transactions") ?: JSONArray()
        val transactions = mutableListOf<TransactionEntity>()
        for (i in 0 until txArr.length()) {
            val obj = txArr.getJSONObject(i)
            transactions.add(
                TransactionEntity(
                    type = obj.getString("type"),
                    amountPaise = obj.getLong("amountPaise"),
                    title = obj.getString("title"),
                    category = obj.getString("category"),
                    dateEpochDay = obj.getLong("dateEpochDay"),
                    yearMonth = obj.getString("yearMonth"),
                    paymentMethod = obj.getString("paymentMethod"),
                    notes = obj.optString("notes", ""),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }

        database.withTransaction {
            transactionDao.clearAllTransactions()
            budgetDao.clearAllBudgets()
            configDao.upsertConfig(newConfig)
            if (budgets.isNotEmpty()) budgetDao.upsertAllBudgets(budgets)
            if (transactions.isNotEmpty()) transactionDao.insertAllTransactions(transactions)
        }
        transactions.size
    }

    private fun escapeCsv(value: String): String {
        val sanitized = value.replace("\r", " ").replace("\n", " ")
        return if (sanitized.contains(",") || sanitized.contains("\"")) {
            "\"${sanitized.replace("\"", "\"\"")}\""
        } else {
            sanitized
        }
    }
}

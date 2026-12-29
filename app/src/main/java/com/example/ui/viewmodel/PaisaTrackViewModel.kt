package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppConfig
import com.example.data.model.HistoryFilters
import com.example.data.model.PaisaConstants
import com.example.data.model.ThemeMode
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.data.repository.BackupPreview
import com.example.data.repository.PaisaTrackRepository
import com.example.data.update.ApkUpdateManager
import com.example.data.update.ApkUpdateState
import com.example.domain.BudgetStatus
import com.example.domain.DaySummary
import com.example.domain.FinanceCalculator
import com.example.domain.MonthlyReport
import com.example.domain.MonthlySummary
import com.example.domain.YearlyReport
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

data class PaisaTrackUiState(
    val isLoading: Boolean = true,
    val config: AppConfig = AppConfig(),
    val allTransactions: List<TransactionItem> = emptyList(),
    val monthBudgets: Map<String, Long> = emptyMap(),
    val selectedMonth: YearMonth = YearMonth.now(),
    val selectedReportYear: Int = YearMonth.now().year,
    val totalAvailableBalancePaise: Long = 0L,
    val monthlySummary: MonthlySummary = MonthlySummary(
        yearMonth = YearMonth.now(),
        openingBalancePaise = 0L,
        incomePaise = 0L,
        expensePaise = 0L,
        savingsPaise = 0L,
        closingBalancePaise = 0L,
        transactionCount = 0
    ),
    val budgetStatus: BudgetStatus = FinanceCalculator.calculateBudgetStatus(
        YearMonth.now(), 0L, emptyMap(), 0L
    ),
    val daySummaries: Map<LocalDate, DaySummary> = emptyMap(),
    val recentTransactions: List<TransactionItem> = emptyList(),
    val monthlyReport: MonthlyReport = FinanceCalculator.calculateMonthlyReport(
        YearMonth.now(), 0L, emptyList(), emptyMap(), 0L
    ),
    val yearlyReport: YearlyReport = FinanceCalculator.calculateYearlyReport(
        YearMonth.now().year, 0L, emptyList()
    )
)

sealed interface UiEvent {
    data class ShowSnackbar(val message: String) : UiEvent
    data class RequestInstallApk(val apkFile: File) : UiEvent
    data class RequestUnknownAppsPermission(val apkFile: File) : UiEvent
}

private data class CombinedDbData(
    val config: AppConfig,
    val transactions: List<TransactionItem>,
    val budgets: Map<String, Long>,
    val selectedMonth: YearMonth,
    val selectedYear: Int
)

class PaisaTrackViewModel(
    private val repository: PaisaTrackRepository,
    val apkUpdateManager: ApkUpdateManager
) : ViewModel() {

    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    private val _selectedReportYear = MutableStateFlow(YearMonth.now().year)

    private val _historyFilters = MutableStateFlow(HistoryFilters())
    val historyFilters: StateFlow<HistoryFilters> = _historyFilters.asStateFlow()

    private val _apkUpdateState = MutableStateFlow<ApkUpdateState>(ApkUpdateState.Idle)
    val apkUpdateState: StateFlow<ApkUpdateState> = _apkUpdateState.asStateFlow()

    private val _backupPreview = MutableStateFlow<BackupPreview?>(null)
    val backupPreview: StateFlow<BackupPreview?> = _backupPreview.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private var downloadJob: Job? = null

    val uiState: StateFlow<PaisaTrackUiState> = combine(
        repository.appConfig,
        repository.allTransactions,
        repository.allBudgets,
        _selectedMonth,
        _selectedReportYear
    ) { config, transactions, budgets, month, year ->
        CombinedDbData(config, transactions, budgets, month, year)
    }.map { data ->
        val totalBalance = FinanceCalculator.calculateTotalAvailableBalance(
            initialCapitalPaise = data.config.openingCapitalPaise,
            allTransactions = data.transactions
        )
        val monthlySummary = FinanceCalculator.calculateMonthlySummary(
            yearMonth = data.selectedMonth,
            initialCapitalPaise = data.config.openingCapitalPaise,
            allTransactions = data.transactions
        )
        val budgetStatus = FinanceCalculator.calculateBudgetStatus(
            yearMonth = data.selectedMonth,
            spentPaise = monthlySummary.expensePaise,
            monthBudgetMap = data.budgets,
            defaultBudgetPaise = data.config.defaultMonthlyBudgetPaise
        )
        val daySummaries = FinanceCalculator.calculateDaySummariesForMonth(
            yearMonth = data.selectedMonth,
            allTransactions = data.transactions
        )
        val monthlyReport = FinanceCalculator.calculateMonthlyReport(
            yearMonth = data.selectedMonth,
            initialCapitalPaise = data.config.openingCapitalPaise,
            allTransactions = data.transactions,
            monthBudgetMap = data.budgets,
            defaultBudgetPaise = data.config.defaultMonthlyBudgetPaise
        )
        val yearlyReport = FinanceCalculator.calculateYearlyReport(
            year = data.selectedYear,
            initialCapitalPaise = data.config.openingCapitalPaise,
            allTransactions = data.transactions
        )
        val recent = data.transactions
            .sortedWith(compareByDescending<TransactionItem> { it.date }.thenByDescending { it.id })
            .take(6)

        PaisaTrackUiState(
            isLoading = false,
            config = data.config,
            allTransactions = data.transactions,
            monthBudgets = data.budgets,
            selectedMonth = data.selectedMonth,
            selectedReportYear = data.selectedYear,
            totalAvailableBalancePaise = totalBalance,
            monthlySummary = monthlySummary,
            budgetStatus = budgetStatus,
            daySummaries = daySummaries,
            recentTransactions = recent,
            monthlyReport = monthlyReport,
            yearlyReport = yearlyReport
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PaisaTrackUiState(isLoading = true)
    )

    fun selectPreviousMonth() {
        _selectedMonth.value = _selectedMonth.value.minusMonths(1)
        _selectedReportYear.value = _selectedMonth.value.year
    }

    fun selectNextMonth() {
        _selectedMonth.value = _selectedMonth.value.plusMonths(1)
        _selectedReportYear.value = _selectedMonth.value.year
    }

    fun jumpToCurrentMonth() {
        val now = YearMonth.now()
        _selectedMonth.value = now
        _selectedReportYear.value = now.year
    }

    fun selectMonth(month: YearMonth) {
        _selectedMonth.value = month
        _selectedReportYear.value = month.year
    }

    fun selectPreviousYear() {
        _selectedReportYear.value = _selectedReportYear.value - 1
    }

    fun selectNextYear() {
        _selectedReportYear.value = _selectedReportYear.value + 1
    }

    fun updateHistoryFilters(transform: (HistoryFilters) -> HistoryFilters) {
        _historyFilters.value = transform(_historyFilters.value)
    }

    fun clearHistoryFilters() {
        _historyFilters.value = HistoryFilters(
            filterBySelectedMonth = _historyFilters.value.filterBySelectedMonth
        )
    }

    fun completeOnboarding(
        openingCapitalPaise: Long,
        currencyCode: String,
        monthlyBudgetPaise: Long
    ) {
        viewModelScope.launch {
            val currency = PaisaConstants.currencyFor(currencyCode)
            repository.completeOnboarding(
                openingCapitalPaise = openingCapitalPaise,
                currencyCode = currency.code,
                currencySymbol = currency.symbol,
                monthlyBudgetPaise = monthlyBudgetPaise,
                currentMonth = YearMonth.now()
            )
            _events.emit(UiEvent.ShowSnackbar("Welcome to PaisaTrack! Your local ledger is ready."))
        }
    }

    fun saveTransaction(
        id: Long,
        type: TransactionType,
        amountPaise: Long,
        title: String,
        category: String,
        date: LocalDate,
        paymentMethod: String,
        notes: String,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveTransaction(
                id = id,
                type = type,
                amountPaise = amountPaise,
                title = title,
                category = category,
                date = date,
                paymentMethod = paymentMethod,
                notes = notes
            )
            val verb = if (id == 0L) "added" else "updated"
            _events.emit(UiEvent.ShowSnackbar("${type.label} $verb successfully"))
            onSaved()
        }
    }

    fun deleteTransaction(id: Long, label: String = "Transaction") {
        viewModelScope.launch {
            repository.deleteTransaction(id)
            _events.emit(UiEvent.ShowSnackbar("$label deleted. Balances recalculated."))
        }
    }

    fun saveMonthlyBudget(yearMonth: YearMonth, limitPaise: Long, applyAsDefault: Boolean) {
        viewModelScope.launch {
            repository.setMonthlyBudget(yearMonth, limitPaise, applyAsDefault)
            val message = if (limitPaise <= 0L) {
                "Budget cleared for $yearMonth"
            } else {
                "Monthly budget updated"
            }
            _events.emit(UiEvent.ShowSnackbar(message))
        }
    }

    fun updateOpeningCapital(newCapitalPaise: Long) {
        viewModelScope.launch {
            repository.updateOpeningCapital(newCapitalPaise)
            _events.emit(UiEvent.ShowSnackbar("Opening capital updated. All balances recalculated."))
        }
    }

    fun updateCurrency(code: String) {
        viewModelScope.launch {
            val currency = PaisaConstants.currencyFor(code)
            repository.updateCurrency(currency.code, currency.symbol)
            _events.emit(UiEvent.ShowSnackbar("Currency set to ${currency.label}"))
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.updateThemeMode(mode)
        }
    }

    fun updateApkUrl(url: String) {
        viewModelScope.launch {
            repository.updateApkUrl(url)
            _apkUpdateState.value = ApkUpdateState.Idle
            _events.emit(
                UiEvent.ShowSnackbar(
                    if (url.isBlank()) "Update URL cleared" else "GitHub Releases URL saved"
                )
            )
        }
    }

    suspend fun buildCsvExport(): String = repository.generateCsvExport()

    suspend fun buildBackupJson(): String = repository.generateBackupJson()

    fun prepareBackupRestore(rawJson: String) {
        repository.parseBackupPreview(rawJson)
            .onSuccess { preview -> _backupPreview.value = preview }
            .onFailure { error ->
                viewModelScope.launch {
                    _events.emit(
                        UiEvent.ShowSnackbar(error.message ?: "Invalid backup file")
                    )
                }
            }
    }

    fun dismissBackupPreview() {
        _backupPreview.value = null
    }

    fun confirmBackupRestore() {
        val preview = _backupPreview.value ?: return
        _backupPreview.value = null
        viewModelScope.launch {
            repository.restoreBackupJson(preview.rawJson)
                .onSuccess { count ->
                    _events.emit(
                        UiEvent.ShowSnackbar("Restored $count transactions & all settings safely.")
                    )
                }
                .onFailure { err ->
                    _events.emit(
                        UiEvent.ShowSnackbar("Restore failed: ${err.message ?: "Unknown error"}")
                    )
                }
        }
    }

    fun notifyMessage(message: String) {
        viewModelScope.launch {
            _events.emit(UiEvent.ShowSnackbar(message))
        }
    }

    fun startApkUpdateCheckAndDownload(configuredUrl: String) {
        val url = configuredUrl.trim()
        if (url.isEmpty()) {
            _apkUpdateState.value = ApkUpdateState.Error(
                "No GitHub Releases URL configured. Tap Configure URL above to enter your repository's releases or direct .apk link."
            )
            return
        }

        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _apkUpdateState.value = ApkUpdateState.Checking
            val resolved = apkUpdateManager.resolveLatestApk(url)
            resolved.onFailure { err ->
                _apkUpdateState.value = ApkUpdateState.Error(
                    err.message ?: "Failed to check latest release."
                )
                return@launch
            }
            val asset = resolved.getOrThrow()
            _apkUpdateState.value = ApkUpdateState.Downloading(
                progressPercent = 0,
                downloadedBytes = 0L,
                totalBytes = -1L,
                versionLabel = asset.versionLabel
            )
            val result = apkUpdateManager.downloadApk(asset) { percent, downloaded, total ->
                _apkUpdateState.value = ApkUpdateState.Downloading(
                    progressPercent = percent,
                    downloadedBytes = downloaded,
                    totalBytes = total,
                    versionLabel = asset.versionLabel
                )
            }
            result.onSuccess { apkFile ->
                val needsPermission = !apkUpdateManager.canInstallUnknownApps()
                _apkUpdateState.value = ApkUpdateState.ReadyToInstall(
                    apkFile = apkFile,
                    versionLabel = asset.versionLabel,
                    needsInstallPermission = needsPermission
                )
                _events.emit(UiEvent.ShowSnackbar("APK downloaded: ${asset.versionLabel}"))
            }.onFailure { err ->
                _apkUpdateState.value = ApkUpdateState.Error(
                    err.message ?: "APK download failed."
                )
            }
        }
    }

    fun cancelApkDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _apkUpdateState.value = ApkUpdateState.Idle
    }

    fun refreshInstallPermissionState() {
        val current = _apkUpdateState.value
        if (current is ApkUpdateState.ReadyToInstall) {
            _apkUpdateState.value = current.copy(
                needsInstallPermission = !apkUpdateManager.canInstallUnknownApps()
            )
        }
    }

    fun triggerApkInstall(apkFile: File) {
        viewModelScope.launch {
            if (apkUpdateManager.canInstallUnknownApps()) {
                _events.emit(UiEvent.RequestInstallApk(apkFile))
            } else {
                _events.emit(UiEvent.RequestUnknownAppsPermission(apkFile))
            }
        }
    }

    fun getTransactionById(id: Long): TransactionItem? =
        uiState.value.allTransactions.firstOrNull { it.id == id }

    class Factory(
        private val repository: PaisaTrackRepository,
        private val apkUpdateManager: ApkUpdateManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(PaisaTrackViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return PaisaTrackViewModel(repository, apkUpdateManager) as T
        }
    }
}

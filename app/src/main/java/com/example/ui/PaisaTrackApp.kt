package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.TransactionType
import com.example.ui.screens.AddEditTransactionScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DateDetailScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.PaisaTrackTheme
import com.example.ui.viewmodel.PaisaTrackViewModel
import com.example.ui.viewmodel.UiEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object Routes {
    const val HOME = "home"
    const val CALENDAR = "calendar"
    const val HISTORY = "history"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"
    const val DATE_DETAIL = "date_detail/{epochDay}"
    const val ADD_INCOME = "add_income?epochDay={epochDay}"
    const val ADD_EXPENSE = "add_expense?epochDay={epochDay}"
    const val EDIT_TRANSACTION = "edit_transaction/{txId}"

    fun dateDetail(date: LocalDate): String = "date_detail/${date.toEpochDay()}"
    fun addIncome(date: LocalDate = LocalDate.now()): String =
        "add_income?epochDay=${date.toEpochDay()}"
    fun addExpense(date: LocalDate = LocalDate.now()): String =
        "add_expense?epochDay=${date.toEpochDay()}"
    fun addTransaction(type: TransactionType, date: LocalDate = LocalDate.now()): String =
        if (type == TransactionType.INCOME) addIncome(date) else addExpense(date)
    fun editTransaction(txId: Long): String = "edit_transaction/$txId"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val MAIN_TABS = listOf(
    BottomNavTab(Routes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    BottomNavTab(Routes.CALENDAR, "Calendar", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    BottomNavTab(Routes.HISTORY, "History", Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
    BottomNavTab(Routes.REPORTS, "Reports", Icons.Rounded.Assessment, Icons.Outlined.Assessment),
    BottomNavTab(Routes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
)

@Composable
fun PaisaTrackApp(viewModel: PaisaTrackViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val historyFilters by viewModel.historyFilters.collectAsStateWithLifecycle()
    val apkUpdateState by viewModel.apkUpdateState.collectAsStateWithLifecycle()
    val backupPreview by viewModel.backupPreview.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    var openBudgetDialogInSettings by remember { mutableStateOf(false) }
    var pendingApkFile by remember { mutableStateOf<File?>(null) }

    val unknownAppsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshInstallPermissionState()
        val file = pendingApkFile
        if (file != null && viewModel.apkUpdateManager.canInstallUnknownApps()) {
            runCatching {
                context.startActivity(viewModel.apkUpdateManager.createInstallApkIntent(file))
            }.onFailure {
                viewModel.notifyMessage("Unable to open installer: ${it.message}")
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val csv = viewModel.buildCsvExport()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csv.toByteArray(Charsets.UTF_8))
                        } ?: error("Could not open file for writing")
                    }
                }.onSuccess {
                    viewModel.notifyMessage("CSV exported successfully.")
                }.onFailure {
                    viewModel.notifyMessage("CSV export failed: ${it.message}")
                }
            }
        }
    }

    val backupJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.buildBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Could not open file for writing")
                    }
                }.onSuccess {
                    viewModel.notifyMessage("Database backup saved successfully.")
                }.onFailure {
                    viewModel.notifyMessage("Backup failed: ${it.message}")
                }
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        } ?: error("Could not read selected file")
                    }
                }.onSuccess { rawJson ->
                    viewModel.prepareBackupRestore(rawJson)
                }.onFailure {
                    viewModel.notifyMessage("Could not open backup: ${it.message}")
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowSnackbar -> snackbarHostState.showSnackbar(event.message)
                is UiEvent.RequestInstallApk -> {
                    runCatching {
                        context.startActivity(viewModel.apkUpdateManager.createInstallApkIntent(event.apkFile))
                    }.onFailure {
                        snackbarHostState.showSnackbar("Failed to open APK installer: ${it.message}")
                    }
                }
                is UiEvent.RequestUnknownAppsPermission -> {
                    pendingApkFile = event.apkFile
                    runCatching {
                        unknownAppsPermissionLauncher.launch(
                            viewModel.apkUpdateManager.createUnknownAppsPermissionIntent()
                        )
                    }.onFailure {
                        snackbarHostState.showSnackbar("Enable 'Install unknown apps' in Android Settings.")
                    }
                }
            }
        }
    }

    PaisaTrackTheme(themeMode = uiState.config.themeMode) {
        when {
            uiState.isLoading -> {
                Scaffold(containerColor = MaterialTheme.colorScheme.background) { inner ->
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(inner),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            !uiState.config.hasCompletedOnboarding -> {
                OnboardingScreen(
                    onComplete = { capital, currency, budget ->
                        viewModel.completeOnboarding(capital, currency, budget)
                    }
                )
            }

            else -> {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                val showBottomChrome = currentRoute in MAIN_TABS.map { it.route }

                val navigateTab: (String) -> Unit = { route ->
                    navController.navigate(route) {
                        popUpTo(Routes.HOME) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 700.dp && showBottomChrome

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                MAIN_TABS.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_rail_${tab.route}")
                                    )
                                }
                            }
                        }

                        Scaffold(
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                if (showBottomChrome && !useRail) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        tonalElevation = 3.dp
                                    ) {
                                        MAIN_TABS.forEach { tab ->
                                            val selected = currentRoute == tab.route
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { navigateTab(tab.route) },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                },
                                                label = { Text(tab.label, maxLines = 1) },
                                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            NavHost(
                                navController = navController,
                                startDestination = Routes.HOME,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                composable(Routes.HOME) {
                                    HomeScreen(
                                        uiState = uiState,
                                        onPreviousMonth = viewModel::selectPreviousMonth,
                                        onNextMonth = viewModel::selectNextMonth,
                                        onJumpCurrentMonth = viewModel::jumpToCurrentMonth,
                                        onAddTransaction = { type, date ->
                                            navController.navigate(Routes.addTransaction(type, date))
                                        },
                                        onEditTransaction = { tx ->
                                            navController.navigate(Routes.editTransaction(tx.id))
                                        },
                                        onViewAllHistory = { navigateTab(Routes.HISTORY) },
                                        onOpenBudgetSettings = {
                                            openBudgetDialogInSettings = true
                                            navigateTab(Routes.SETTINGS)
                                        }
                                    )
                                }

                                composable(Routes.CALENDAR) {
                                    CalendarScreen(
                                        uiState = uiState,
                                        onPreviousMonth = viewModel::selectPreviousMonth,
                                        onNextMonth = viewModel::selectNextMonth,
                                        onJumpCurrentMonth = viewModel::jumpToCurrentMonth,
                                        onDateSelected = { date ->
                                            navController.navigate(Routes.dateDetail(date))
                                        },
                                        onQuickAddForToday = { type ->
                                            navController.navigate(Routes.addTransaction(type, LocalDate.now()))
                                        }
                                    )
                                }

                                composable(Routes.HISTORY) {
                                    HistoryScreen(
                                        uiState = uiState,
                                        filters = historyFilters,
                                        onUpdateFilters = viewModel::updateHistoryFilters,
                                        onClearFilters = viewModel::clearHistoryFilters,
                                        onPreviousMonth = viewModel::selectPreviousMonth,
                                        onNextMonth = viewModel::selectNextMonth,
                                        onJumpCurrentMonth = viewModel::jumpToCurrentMonth,
                                        onAddTransaction = { type, date ->
                                            navController.navigate(Routes.addTransaction(type, date))
                                        },
                                        onEditTransaction = { tx ->
                                            navController.navigate(Routes.editTransaction(tx.id))
                                        },
                                        onDeleteTransaction = { tx ->
                                            viewModel.deleteTransaction(tx.id, tx.title)
                                        }
                                    )
                                }

                                composable(Routes.REPORTS) {
                                    ReportsScreen(
                                        uiState = uiState,
                                        onPreviousMonth = viewModel::selectPreviousMonth,
                                        onNextMonth = viewModel::selectNextMonth,
                                        onJumpCurrentMonth = viewModel::jumpToCurrentMonth,
                                        onPreviousYear = viewModel::selectPreviousYear,
                                        onNextYear = viewModel::selectNextYear
                                    )
                                }

                                composable(Routes.SETTINGS) {
                                    val stamp = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                                    SettingsScreen(
                                        uiState = uiState,
                                        apkUpdateState = apkUpdateState,
                                        backupPreview = backupPreview,
                                        openBudgetDialogOnStart = openBudgetDialogInSettings,
                                        onConsumeBudgetDialogTrigger = { openBudgetDialogInSettings = false },
                                        onUpdateOpeningCapital = viewModel::updateOpeningCapital,
                                        onSaveMonthlyBudget = { limit, applyDefault ->
                                            viewModel.saveMonthlyBudget(uiState.selectedMonth, limit, applyDefault)
                                        },
                                        onUpdateCurrency = viewModel::updateCurrency,
                                        onUpdateThemeMode = viewModel::updateThemeMode,
                                        onUpdateApkUrl = viewModel::updateApkUrl,
                                        onExportCsv = {
                                            exportCsvLauncher.launch("paisatrack_transactions_$stamp.csv")
                                        },
                                        onBackupDatabase = {
                                            backupJsonLauncher.launch("paisatrack_backup_$stamp.json")
                                        },
                                        onSelectRestoreFile = {
                                            restoreBackupLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                                        },
                                        onConfirmRestore = viewModel::confirmBackupRestore,
                                        onDismissRestorePreview = viewModel::dismissBackupPreview,
                                        onDownloadLatestApk = {
                                            viewModel.startApkUpdateCheckAndDownload(uiState.config.apkUpdateUrl)
                                        },
                                        onCancelApkDownload = viewModel::cancelApkDownload,
                                        onInstallDownloadedApk = { file ->
                                            viewModel.triggerApkInstall(file)
                                        },
                                        onOpenReleasesPage = { url ->
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            }.onFailure {
                                                viewModel.notifyMessage("Unable to open browser for $url")
                                            }
                                        }
                                    )
                                }

                                composable(
                                    route = Routes.DATE_DETAIL,
                                    arguments = listOf(navArgument("epochDay") { type = NavType.LongType })
                                ) { entry ->
                                    val epochDay = entry.arguments?.getLong("epochDay") ?: LocalDate.now().toEpochDay()
                                    val date = LocalDate.ofEpochDay(epochDay)
                                    DateDetailScreen(
                                        date = date,
                                        allTransactions = uiState.allTransactions,
                                        currencyCode = uiState.config.currencyCode,
                                        currencySymbol = uiState.config.currencySymbol,
                                        onBack = { navController.popBackStack() },
                                        onAddForDate = { type, selectedDate ->
                                            navController.navigate(Routes.addTransaction(type, selectedDate))
                                        },
                                        onEditTransaction = { tx ->
                                            navController.navigate(Routes.editTransaction(tx.id))
                                        },
                                        onDeleteTransaction = { tx ->
                                            viewModel.deleteTransaction(tx.id, tx.title)
                                        }
                                    )
                                }

                                // Dedicated full-screen page: Add Income
                                composable(
                                    route = Routes.ADD_INCOME,
                                    arguments = listOf(
                                        navArgument("epochDay") {
                                            type = NavType.LongType
                                            defaultValue = LocalDate.now().toEpochDay()
                                        }
                                    )
                                ) { entry ->
                                    val epochDay = entry.arguments?.getLong("epochDay") ?: LocalDate.now().toEpochDay()
                                    AddEditTransactionScreen(
                                        existingTransaction = null,
                                        initialType = TransactionType.INCOME,
                                        initialDate = LocalDate.ofEpochDay(epochDay),
                                        currencyCode = uiState.config.currencyCode,
                                        currencySymbol = uiState.config.currencySymbol,
                                        onBack = { navController.popBackStack() },
                                        onSave = { id, type, amountPaise, title, category, date, paymentMethod, notes ->
                                            viewModel.saveTransaction(
                                                id = id,
                                                type = type,
                                                amountPaise = amountPaise,
                                                title = title,
                                                category = category,
                                                date = date,
                                                paymentMethod = paymentMethod,
                                                notes = notes,
                                                onSaved = {
                                                    viewModel.selectMonth(java.time.YearMonth.from(date))
                                                    navController.popBackStack()
                                                }
                                            )
                                        }
                                    )
                                }

                                // Dedicated full-screen page: Add Expense
                                composable(
                                    route = Routes.ADD_EXPENSE,
                                    arguments = listOf(
                                        navArgument("epochDay") {
                                            type = NavType.LongType
                                            defaultValue = LocalDate.now().toEpochDay()
                                        }
                                    )
                                ) { entry ->
                                    val epochDay = entry.arguments?.getLong("epochDay") ?: LocalDate.now().toEpochDay()
                                    AddEditTransactionScreen(
                                        existingTransaction = null,
                                        initialType = TransactionType.EXPENSE,
                                        initialDate = LocalDate.ofEpochDay(epochDay),
                                        currencyCode = uiState.config.currencyCode,
                                        currencySymbol = uiState.config.currencySymbol,
                                        onBack = { navController.popBackStack() },
                                        onSave = { id, type, amountPaise, title, category, date, paymentMethod, notes ->
                                            viewModel.saveTransaction(
                                                id = id,
                                                type = type,
                                                amountPaise = amountPaise,
                                                title = title,
                                                category = category,
                                                date = date,
                                                paymentMethod = paymentMethod,
                                                notes = notes,
                                                onSaved = {
                                                    viewModel.selectMonth(java.time.YearMonth.from(date))
                                                    navController.popBackStack()
                                                }
                                            )
                                        }
                                    )
                                }

                                // Dedicated full-screen page: Edit Transaction
                                composable(
                                    route = Routes.EDIT_TRANSACTION,
                                    arguments = listOf(
                                        navArgument("txId") {
                                            type = NavType.LongType
                                        }
                                    )
                                ) { entry ->
                                    val txId = entry.arguments?.getLong("txId") ?: 0L
                                    val existing = uiState.allTransactions.firstOrNull { it.id == txId }

                                    if (existing == null) {
                                        LaunchedEffect(txId) {
                                            navController.popBackStack()
                                        }
                                    } else {
                                        AddEditTransactionScreen(
                                            existingTransaction = existing,
                                            initialType = existing.type,
                                            initialDate = existing.date,
                                            currencyCode = uiState.config.currencyCode,
                                            currencySymbol = uiState.config.currencySymbol,
                                            onBack = { navController.popBackStack() },
                                            onSave = { id, type, amountPaise, title, category, date, paymentMethod, notes ->
                                                viewModel.saveTransaction(
                                                    id = id,
                                                    type = type,
                                                    amountPaise = amountPaise,
                                                    title = title,
                                                    category = category,
                                                    date = date,
                                                    paymentMethod = paymentMethod,
                                                    notes = notes,
                                                    onSaved = {
                                                        viewModel.selectMonth(java.time.YearMonth.from(date))
                                                        navController.popBackStack()
                                                    }
                                                )
                                            },
                                            onDelete = { id, title ->
                                                viewModel.deleteTransaction(id, title)
                                                navController.popBackStack()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

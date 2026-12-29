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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.PaisaConstants
import com.example.data.model.ThemeMode
import com.example.data.repository.BackupPreview
import com.example.data.update.ApkUpdateState
import com.example.domain.BudgetAlertLevel
import com.example.domain.MoneyFormatter
import com.example.ui.components.BudgetAlertBanner
import com.example.ui.components.BudgetProgressBar
import com.example.ui.theme.PaisaTheme
import com.example.ui.viewmodel.PaisaTrackUiState
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun SettingsScreen(
    uiState: PaisaTrackUiState,
    apkUpdateState: ApkUpdateState,
    backupPreview: BackupPreview?,
    openBudgetDialogOnStart: Boolean,
    onConsumeBudgetDialogTrigger: () -> Unit,
    onUpdateOpeningCapital: (Long) -> Unit,
    onSaveMonthlyBudget: (limitPaise: Long, applyAsDefault: Boolean) -> Unit,
    onUpdateCurrency: (String) -> Unit,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onUpdateApkUrl: (String) -> Unit,
    onExportCsv: () -> Unit,
    onBackupDatabase: () -> Unit,
    onSelectRestoreFile: () -> Unit,
    onConfirmRestore: () -> Unit,
    onDismissRestorePreview: () -> Unit,
    onDownloadLatestApk: () -> Unit,
    onCancelApkDownload: () -> Unit,
    onInstallDownloadedApk: (File) -> Unit,
    onOpenReleasesPage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCapitalDialog by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showApkUrlDialog by remember { mutableStateOf(false) }

    LaunchedEffect(openBudgetDialogOnStart) {
        if (openBudgetDialogOnStart) {
            showBudgetDialog = true
            onConsumeBudgetDialogTrigger()
        }
    }

    val config = uiState.config
    val budget = uiState.budgetStatus

    if (showCapitalDialog) {
        EditOpeningCapitalDialog(
            currentPaise = config.openingCapitalPaise,
            currencySymbol = config.currencySymbol,
            onSave = {
                onUpdateOpeningCapital(it)
                showCapitalDialog = false
            },
            onDismiss = { showCapitalDialog = false }
        )
    }

    if (showBudgetDialog) {
        EditMonthlyBudgetDialog(
            monthLabel = MoneyFormatter.formatMonth(uiState.selectedMonth),
            currentLimitPaise = budget.limitPaise,
            currencySymbol = config.currencySymbol,
            onSave = { limit, applyDefault ->
                onSaveMonthlyBudget(limit, applyDefault)
                showBudgetDialog = false
            },
            onDismiss = { showBudgetDialog = false }
        )
    }

    if (showCurrencyDialog) {
        CurrencyPickerDialog(
            currentCode = config.currencyCode,
            onSelect = {
                onUpdateCurrency(it)
                showCurrencyDialog = false
            },
            onDismiss = { showCurrencyDialog = false }
        )
    }

    if (showApkUrlDialog) {
        ConfigureApkUrlDialog(
            currentUrl = config.apkUpdateUrl,
            onSave = {
                onUpdateApkUrl(it)
                showApkUrlDialog = false
            },
            onDismiss = { showApkUrlDialog = false }
        )
    }

    if (backupPreview != null) {
        RestoreBackupConfirmDialog(
            preview = backupPreview,
            onConfirm = onConfirmRestore,
            onDismiss = onDismissRestorePreview
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Manage capital, budgets, theme, backups & updates",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Financial Settings Group
            item {
                SettingsGroupCard(title = "Financial Settings") {
                    SettingsRow(
                        icon = Icons.Outlined.AccountBalanceWallet,
                        title = "Edit Opening Capital",
                        subtitle = MoneyFormatter.format(config.openingCapitalPaise, config.currencyCode, config.currencySymbol),
                        onClick = { showCapitalDialog = true },
                        testTag = "settings_opening_capital_row"
                    )
                    HorizontalDivider(color = PaisaTheme.colors.cardBorder)
                    SettingsRow(
                        icon = Icons.Outlined.TrackChanges,
                        title = "Monthly Budget (${MoneyFormatter.formatShortMonth(uiState.selectedMonth)})",
                        subtitle = if (budget.limitPaise > 0L) {
                            "${MoneyFormatter.format(budget.limitPaise, config.currencyCode, config.currencySymbol)} • ${MoneyFormatter.formatPercent(budget.usagePercent)} used"
                        } else "Not set — tap to configure",
                        onClick = { showBudgetDialog = true },
                        testTag = "settings_budget_row"
                    )
                    if (budget.limitPaise > 0L) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BudgetProgressBar(budgetStatus = budget)
                            if (budget.alertLevel == BudgetAlertLevel.WARNING_80 ||
                                budget.alertLevel == BudgetAlertLevel.EXCEEDED_100
                            ) {
                                BudgetAlertBanner(
                                    budgetStatus = budget,
                                    currencyCode = config.currencyCode,
                                    currencySymbol = config.currencySymbol,
                                    onSetOrEditBudget = { showBudgetDialog = true }
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = PaisaTheme.colors.cardBorder)
                    SettingsRow(
                        icon = Icons.Outlined.CurrencyExchange,
                        title = "Currency",
                        subtitle = PaisaConstants.currencyFor(config.currencyCode).label,
                        onClick = { showCurrencyDialog = true },
                        testTag = "settings_currency_row"
                    )
                }
            }

            // Appearance Group
            item {
                SettingsGroupCard(title = "Appearance") {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Theme Mode",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = config.themeMode == mode,
                                    onClick = { onUpdateThemeMode(mode) },
                                    label = {
                                        Text(
                                            text = if (mode == ThemeMode.SYSTEM) "System" else mode.label,
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_chip_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Data Safety & Backup Group
            item {
                SettingsGroupCard(title = "Offline Data & Backup") {
                    SettingsRow(
                        icon = Icons.Outlined.FileDownload,
                        title = "Export Financial Data to CSV",
                        subtitle = "Save spreadsheet-compatible record of all entries",
                        onClick = onExportCsv,
                        testTag = "settings_export_csv_row"
                    )
                    HorizontalDivider(color = PaisaTheme.colors.cardBorder)
                    SettingsRow(
                        icon = Icons.Outlined.Backup,
                        title = "Backup Database",
                        subtitle = "Save full local backup (capital, budgets & transactions)",
                        onClick = onBackupDatabase,
                        testTag = "settings_backup_db_row"
                    )
                    HorizontalDivider(color = PaisaTheme.colors.cardBorder)
                    SettingsRow(
                        icon = Icons.Outlined.Restore,
                        title = "Restore Backup",
                        subtitle = "Restore records from a previously saved backup file",
                        onClick = onSelectRestoreFile,
                        testTag = "settings_restore_db_row"
                    )
                }
            }

            // App Updates Group (Deliberate Internet-only APK updater)
            item {
                SettingsGroupCard(title = "App Updates (GitHub Releases)") {
                    SettingsRow(
                        icon = Icons.Outlined.Link,
                        title = "Configure GitHub Releases URL",
                        subtitle = if (config.apkUpdateUrl.isBlank()) {
                            "Not configured yet — tap to set your HTTPS URL"
                        } else config.apkUpdateUrl,
                        onClick = { showApkUrlDialog = true },
                        testTag = "settings_apk_url_row"
                    )
                    HorizontalDivider(color = PaisaTheme.colors.cardBorder)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Internet is only used when you tap the button below. All financial tracking works 100% offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        when (apkUpdateState) {
                            is ApkUpdateState.Checking -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "Checking latest release...",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                            is ApkUpdateState.Downloading -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Downloading ${apkUpdateState.versionLabel}",
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (apkUpdateState.progressPercent >= 0) {
                                            Text(
                                                text = "${apkUpdateState.progressPercent}%",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    if (apkUpdateState.progressPercent >= 0) {
                                        LinearProgressIndicator(
                                            progress = { apkUpdateState.progressPercent / 100f },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(4.dp)),
                                            strokeCap = StrokeCap.Round
                                        )
                                    } else {
                                        LinearProgressIndicator(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                        )
                                    }
                                    Text(
                                        text = formatBytes(apkUpdateState.downloadedBytes) +
                                            if (apkUpdateState.totalBytes > 0L) " / ${formatBytes(apkUpdateState.totalBytes)}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    TextButton(onClick = onCancelApkDownload) {
                                        Text("Cancel Download")
                                    }
                                }
                            }
                            is ApkUpdateState.ReadyToInstall -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = PaisaTheme.colors.incomeContainer
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = PaisaTheme.colors.income
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Download complete",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = PaisaTheme.colors.income
                                            )
                                            Text(
                                                text = if (apkUpdateState.needsInstallPermission) {
                                                    "Grant 'Install unknown apps' permission to continue."
                                                } else {
                                                    "Ready to install ${apkUpdateState.versionLabel}"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                                Button(
                                    onClick = { onInstallDownloadedApk(apkUpdateState.apkFile) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("install_apk_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Outlined.SystemUpdate, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (apkUpdateState.needsInstallPermission) "Allow Install & Open APK"
                                        else "Install Downloaded APK"
                                    )
                                }
                            }
                            is ApkUpdateState.Error -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = PaisaTheme.colors.expenseContainer
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ErrorOutline,
                                            contentDescription = null,
                                            tint = PaisaTheme.colors.expense,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = apkUpdateState.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PaisaTheme.colors.expense
                                        )
                                    }
                                }
                            }
                            ApkUpdateState.Idle -> Unit
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onDownloadLatestApk,
                                enabled = apkUpdateState !is ApkUpdateState.Checking &&
                                    apkUpdateState !is ApkUpdateState.Downloading,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("download_latest_apk_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Outlined.Download, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Download Latest APK", maxLines = 1)
                            }
                        }

                        if (config.apkUpdateUrl.startsWith("https://")) {
                            OutlinedButton(
                                onClick = { onOpenReleasesPage(config.apkUpdateUrl) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Open Release URL in Browser")
                            }
                        }
                    }
                }
            }

            // App Information Group
            item {
                SettingsGroupCard(title = "About PaisaTrack") {
                    SettingsRow(
                        icon = Icons.Outlined.Info,
                        title = "App Version",
                        subtitle = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        onClick = null
                    )
                    HorizontalDivider(color = PaisaTheme.colors.cardBorder)
                    SettingsRow(
                        icon = Icons.Outlined.Lock,
                        title = "Privacy & Storage",
                        subtitle = "Offline Room SQLite database. No cloud, no ads, no login.",
                        onClick = null
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 6.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)?,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EditOpeningCapitalDialog(
    currentPaise: Long,
    currencySymbol: String,
    onSave: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf(MoneyFormatter.paiseToEditableString(currentPaise)) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Opening Capital") },
        text = {
            Column {
                Text(
                    text = "Updating your initial capital automatically recalculates current and future monthly balances.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' || ch == '-' }
                        error = null
                    },
                    label = { Text("Opening capital") },
                    prefix = { Text("$currencySymbol ") },
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dialog_capital_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val paise = if (input.isBlank()) 0L else MoneyFormatter.parseAmountToPaise(input)
                    if (paise == null) {
                        error = "Enter a valid number"
                    } else {
                        onSave(paise)
                    }
                },
                modifier = Modifier.testTag("dialog_capital_save")
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun EditMonthlyBudgetDialog(
    monthLabel: String,
    currentLimitPaise: Long,
    currencySymbol: String,
    onSave: (limitPaise: Long, applyAsDefault: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf(MoneyFormatter.paiseToEditableString(currentLimitPaise)) }
    var applyAsDefault by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Monthly Budget ($monthLabel)") },
        text = {
            Column {
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }
                        error = null
                    },
                    label = { Text("Spending limit") },
                    prefix = { Text("$currencySymbol ") },
                    placeholder = { Text("20000") },
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dialog_budget_input")
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { applyAsDefault = !applyAsDefault }
                ) {
                    Checkbox(
                        checked = applyAsDefault,
                        onCheckedChange = { applyAsDefault = it }
                    )
                    Text(
                        text = "Also set as default for future months",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val paise = if (input.isBlank()) 0L else MoneyFormatter.parseAmountToPaise(input)
                    if (paise == null || paise < 0L) {
                        error = "Enter a valid budget amount"
                    } else {
                        onSave(paise, applyAsDefault)
                    }
                },
                modifier = Modifier.testTag("dialog_budget_save")
            ) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (currentLimitPaise > 0L) {
                    TextButton(
                        onClick = { onSave(0L, false) },
                        colors = ButtonDefaults.textButtonColors(contentColor = PaisaTheme.colors.expense)
                    ) { Text("Reset") }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@Composable
private fun CurrencyPickerDialog(
    currentCode: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose Currency") },
        text = {
            Column {
                PaisaConstants.CURRENCIES.forEach { currency ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(currency.code) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currency.code == currentCode,
                            onClick = { onSelect(currency.code) }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = currency.label,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun ConfigureApkUrlDialog(
    currentUrl: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf(currentUrl) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("GitHub Releases URL") },
        text = {
            Column {
                Text(
                    text = "Enter your public GitHub Releases URL (e.g. https://github.com/<owner>/<repo>/releases) or a direct HTTPS .apk download link.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        error = null
                    },
                    label = { Text("HTTPS URL") },
                    placeholder = { Text("https://github.com/owner/repo/releases") },
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("dialog_apk_url_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = input.trim()
                    if (trimmed.isNotEmpty() && !trimmed.startsWith("https://", ignoreCase = true)) {
                        error = "URL must start with https://"
                    } else {
                        onSave(trimmed)
                    }
                },
                modifier = Modifier.testTag("dialog_apk_url_save")
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun RestoreBackupConfirmDialog(
    preview: BackupPreview,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val exportedDate = remember(preview.exportedAtMillis) {
        Instant.ofEpochMilli(preview.exportedAtMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restore Backup?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Restoring will replace current local records with this backup:",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(6.dp))
                Text("• Exported: $exportedDate", style = MaterialTheme.typography.bodyMedium)
                Text("• Transactions: ${preview.transactionCount}", style = MaterialTheme.typography.bodyMedium)
                Text("• Monthly budgets: ${preview.budgetCount}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "• Opening capital: ${MoneyFormatter.format(preview.openingCapitalPaise, preview.currencyCode)}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag("confirm_restore_button")) {
                Text("Restore Now")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes >= 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024 -> String.format(java.util.Locale.US, "%.0f KB", bytes / 1024.0)
        else -> "$bytes B"
    }
}

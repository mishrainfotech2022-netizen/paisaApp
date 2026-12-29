package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PaisaConstants
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.domain.MoneyFormatter
import com.example.ui.components.AmountInputField
import com.example.ui.components.CategoryStyle
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.theme.PaisaTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTransactionScreen(
    existingTransaction: TransactionItem?,
    initialType: TransactionType,
    initialDate: LocalDate,
    currencyCode: String,
    currencySymbol: String,
    onBack: () -> Unit,
    onSave: (
        id: Long,
        type: TransactionType,
        amountPaise: Long,
        title: String,
        category: String,
        date: LocalDate,
        paymentMethod: String,
        notes: String
    ) -> Unit,
    onDelete: ((Long, String) -> Unit)? = null
) {
    BackHandler(onBack = onBack)

    val isEditing = existingTransaction != null
    val formKey = "${existingTransaction?.id ?: 0L}_${initialType.value}"
    var type by rememberSaveable(formKey) {
        mutableStateOf(existingTransaction?.type ?: initialType)
    }
    var amountInput by rememberSaveable(formKey) {
        mutableStateOf(existingTransaction?.let { MoneyFormatter.paiseToEditableString(it.amountPaise) } ?: "")
    }
    var titleInput by rememberSaveable(formKey) {
        mutableStateOf(existingTransaction?.title ?: "")
    }
    var selectedCategory by rememberSaveable(formKey) {
        mutableStateOf(
            existingTransaction?.category
                ?: PaisaConstants.categoriesFor(existingTransaction?.type ?: initialType).first()
        )
    }
    var selectedDateEpochDay by rememberSaveable(formKey) {
        mutableStateOf((existingTransaction?.date ?: initialDate).toEpochDay())
    }
    var selectedPaymentMethod by rememberSaveable(formKey) {
        mutableStateOf(existingTransaction?.paymentMethod ?: PaisaConstants.PAYMENT_METHODS.first())
    }
    var notesInput by rememberSaveable(formKey) {
        mutableStateOf(existingTransaction?.notes ?: "")
    }
    var amountError by rememberSaveable(formKey) { mutableStateOf<String?>(null) }
    var titleError by rememberSaveable(formKey) { mutableStateOf<String?>(null) }
    var showInlineDatePicker by rememberSaveable(formKey) { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val selectedDate = LocalDate.ofEpochDay(selectedDateEpochDay)
    val categories = PaisaConstants.categoriesFor(type)
    if (selectedCategory !in categories) {
        selectedCategory = categories.first()
    }
    val accentColor = if (type == TransactionType.INCOME) PaisaTheme.colors.income else PaisaTheme.colors.expense
    val accentBg = if (type == TransactionType.INCOME) PaisaTheme.colors.incomeContainer else PaisaTheme.colors.expenseContainer

    if (showDeleteConfirm && existingTransaction != null && onDelete != null) {
        ConfirmDeleteDialog(
            title = "Delete ${existingTransaction.type.label}?",
            message = "Remove \"${existingTransaction.title}\" (${MoneyFormatter.format(existingTransaction.amountPaise, currencyCode, currencySymbol)})? Current and future balances will automatically recalculate.",
            onConfirm = {
                showDeleteConfirm = false
                onDelete(existingTransaction.id, existingTransaction.title)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) "Edit ${type.label}" else "Add ${type.label}",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("tx_form_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isEditing && onDelete != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("tx_form_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete transaction",
                                tint = PaisaTheme.colors.expense
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onBack,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("cancel_transaction_button"),
                            shape = RoundedCornerShape(15.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = "Cancel",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Button(
                            onClick = {
                                val paise = MoneyFormatter.parseAmountToPaise(amountInput)
                                if (paise == null || paise <= 0L) {
                                    amountError = "Enter an amount greater than 0"
                                    return@Button
                                }
                                if (titleInput.isBlank()) {
                                    titleError = "Enter a ${type.label.lowercase()} title"
                                    return@Button
                                }
                                onSave(
                                    existingTransaction?.id ?: 0L,
                                    type,
                                    paise,
                                    titleInput.trim(),
                                    selectedCategory,
                                    selectedDate,
                                    selectedPaymentMethod,
                                    notesInput.trim()
                                )
                            },
                            modifier = Modifier
                                .weight(1.4f)
                                .height(52.dp)
                                .testTag("save_transaction_button"),
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = if (isEditing) "Update ${type.label}" else "Save ${type.label}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Income / Expense Switcher
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TransactionType.entries.forEach { option ->
                            val selected = option == type
                            val pillColor = if (option == TransactionType.INCOME) {
                                PaisaTheme.colors.income
                            } else PaisaTheme.colors.expense
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("tx_type_${option.name.lowercase()}")
                                    .clickable {
                                        type = option
                                        selectedCategory = PaisaConstants.categoriesFor(option).first()
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) pillColor else Color.Transparent
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Prominent Amount Card (full-screen, no floating overlay)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AmountInputField(
                            value = amountInput,
                            onValueChange = {
                                amountInput = it
                                amountError = null
                            },
                            currencySymbol = currencySymbol,
                            label = "${type.label} Amount",
                            placeholder = "0.00",
                            errorMessage = amountError,
                            accentColor = accentColor,
                            textColor = MaterialTheme.colorScheme.onSurface,
                            fontSize = 26.sp,
                            minHeight = 68.dp,
                            testTag = "tx_amount_input"
                        )
                    }
                }

                // Title & Date Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = titleInput,
                            onValueChange = {
                                titleInput = it
                                titleError = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tx_title_input"),
                            label = { Text("${type.label} Title") },
                            placeholder = {
                                Text(
                                    if (type == TransactionType.INCOME) "e.g. Monthly Salary"
                                    else "e.g. Grocery Shopping"
                                )
                            },
                            singleLine = true,
                            isError = titleError != null,
                            supportingText = titleError?.let { msg -> { Text(msg) } },
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            shape = RoundedCornerShape(14.dp)
                        )

                        // Date Selector Row (expands inline instead of a popup dialog)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("tx_date_picker_button")
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showInlineDatePicker = !showInlineDatePicker },
                            shape = RoundedCornerShape(14.dp),
                            color = accentBg.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.CalendarMonth,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = MoneyFormatter.formatFullDate(selectedDate),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Text(
                                    text = if (showInlineDatePicker) "Hide" else "Change",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accentColor
                                )
                            }
                        }

                        if (showInlineDatePicker) {
                            val initialMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                            val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tx_inline_date_picker")
                            ) {
                                DatePicker(
                                    state = datePickerState,
                                    showModeToggle = false
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = { showInlineDatePicker = false },
                                        modifier = Modifier.testTag("tx_date_picker_cancel")
                                    ) { Text("Close") }
                                    TextButton(
                                        onClick = {
                                            datePickerState.selectedDateMillis?.let { millis ->
                                                selectedDateEpochDay = Instant.ofEpochMilli(millis)
                                                    .atZone(ZoneOffset.UTC)
                                                    .toLocalDate()
                                                    .toEpochDay()
                                            }
                                            showInlineDatePicker = false
                                        },
                                        modifier = Modifier.testTag("tx_date_picker_confirm")
                                    ) { Text("Apply Date") }
                                }
                            }
                        }
                    }
                }

                // Category Selection Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Category",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categories.forEach { category ->
                                val selected = category == selectedCategory
                                val visual = CategoryStyle.forCategory(category)
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedCategory = category },
                                    label = { Text(category) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (selected) Icons.Rounded.Check else visual.icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accentBg,
                                        selectedLabelColor = accentColor,
                                        selectedLeadingIconColor = accentColor
                                    ),
                                    modifier = Modifier.testTag("tx_category_${category.lowercase().replace(" ", "_")}")
                                )
                            }
                        }
                    }
                }

                // Payment Method & Notes Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, PaisaTheme.colors.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Payment Method",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PaisaConstants.PAYMENT_METHODS.forEach { method ->
                                val selected = method == selectedPaymentMethod
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedPaymentMethod = method },
                                    label = { Text(method) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = CategoryStyle.forPaymentMethod(method),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag("tx_payment_${method.lowercase().replace(" ", "_")}")
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        OutlinedTextField(
                            value = notesInput,
                            onValueChange = { notesInput = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tx_notes_input"),
                            label = { Text("Notes (Optional)") },
                            placeholder = { Text("Add a short memo or bill detail") },
                            minLines = 2,
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

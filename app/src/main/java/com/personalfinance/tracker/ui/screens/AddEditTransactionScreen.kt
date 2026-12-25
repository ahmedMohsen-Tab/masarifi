package com.personalfinance.tracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.util.MoneyFormatter
import com.personalfinance.tracker.ui.components.AppIcons
import com.personalfinance.tracker.ui.components.composeColor
import com.personalfinance.tracker.ui.components.icon
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FULL_DATE_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH)

private val QUICK_ADD_EGP_AMOUNTS: List<Long> = listOf(20L, 50L, 100L, 200L, 500L)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTransactionScreen(
    transactionId: Long,
    loadTransaction: suspend (Long) -> Transaction?,
    onSave: (
        id: Long,
        type: TransactionType,
        amountMinorUnits: Long,
        category: Category,
        note: String,
        date: LocalDate
    ) -> Unit,
    onDelete: (Transaction) -> Unit,
    onDuplicate: (Transaction) -> Unit,
    onNavigateBack: () -> Unit
) {
    val isEditing = transactionId > 0L
    var existingTransaction by remember { mutableStateOf<Transaction?>(null) }
    var hasLoadedExisting by rememberSaveable(transactionId) { mutableStateOf(false) }

    var selectedTypeName by rememberSaveable(transactionId) {
        mutableStateOf(TransactionType.EXPENSE.name)
    }
    var amountText by rememberSaveable(transactionId) { mutableStateOf("") }
    var amountError by rememberSaveable(transactionId) { mutableStateOf<String?>(null) }
    var selectedCategoryName by rememberSaveable(transactionId) {
        mutableStateOf(Category.FOOD.name)
    }
    var noteText by rememberSaveable(transactionId) { mutableStateOf("") }
    var selectedEpochDay by rememberSaveable(transactionId) {
        mutableLongStateOf(LocalDate.now().toEpochDay())
    }
    var showDatePicker by rememberSaveable(transactionId) { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    val selectedType = TransactionType.fromNameOrDefault(selectedTypeName)
    val selectedCategory = Category.fromNameOrDefault(selectedCategoryName)
    val selectedDate = LocalDate.ofEpochDay(selectedEpochDay)

    val availableCategories = remember(selectedType, selectedCategory) {
        val base = Category.forType(selectedType)
        if (selectedCategory in base) base else base + selectedCategory
    }

    LaunchedEffect(transactionId) {
        if (isEditing) {
            val loaded = loadTransaction(transactionId)
            if (loaded != null) {
                existingTransaction = loaded
                if (!hasLoadedExisting) {
                    selectedTypeName = loaded.type.name
                    amountText = MoneyFormatter.formatPlainDecimal(loaded.amountMinorUnits)
                    selectedCategoryName = loaded.category.name
                    noteText = loaded.note
                    selectedEpochDay = loaded.date.toEpochDay()
                    hasLoadedExisting = true
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) "Edit Transaction" else "Add Transaction",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        enabled = !isSubmitting,
                        onClick = {
                            if (!isSubmitting) {
                                isSubmitting = true
                                onNavigateBack()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    existingTransaction?.let { tx ->
                        IconButton(
                            enabled = !isSubmitting,
                            onClick = {
                                if (!isSubmitting) {
                                    isSubmitting = true
                                    onDuplicate(tx)
                                    onNavigateBack()
                                }
                            }
                        ) {
                            Icon(
                                imageVector = AppIcons.Copy,
                                contentDescription = "Duplicate transaction"
                            )
                        }
                        IconButton(
                            enabled = !isSubmitting,
                            onClick = {
                                if (!isSubmitting) {
                                    isSubmitting = true
                                    onDelete(tx)
                                    onNavigateBack()
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete transaction"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            val types = listOf(TransactionType.EXPENSE, TransactionType.INCOME)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                types.forEachIndexed { index, type ->
                    SegmentedButton(
                        selected = selectedType == type,
                        onClick = {
                            selectedTypeName = type.name
                            val allowed = Category.forType(type)
                            if (selectedCategory !in allowed) {
                                selectedCategoryName = Category.defaultForType(type).name
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = types.size
                        )
                    ) {
                        Text(type.label)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        amountText = MoneyFormatter.sanitizeAmountInput(raw)
                        amountError = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Amount") },
                    prefix = {
                        Text(
                            text = "${MoneyFormatter.CURRENCY_CODE} ",
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    placeholder = { Text("0.00") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = amountError != null,
                    supportingText = amountError?.let { msg -> { Text(msg) } }
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(QUICK_ADD_EGP_AMOUNTS) { addMajor ->
                        AssistChip(
                            onClick = {
                                val currentMinor = MoneyFormatter.parseToMinorUnits(amountText) ?: 0L
                                val addedMinor = addMajor * MoneyFormatter.MINOR_UNITS_PER_MAJOR
                                val nextMinor = try {
                                    Math.addExact(currentMinor, addedMinor)
                                } catch (_: ArithmeticException) {
                                    currentMinor
                                }
                                amountText = MoneyFormatter.formatPlainDecimal(nextMinor)
                                amountError = null
                            },
                            label = { Text("+$addMajor") }
                        )
                    }
                    if (amountText.isNotEmpty()) {
                        item(key = "clear_amount") {
                            AssistChip(
                                onClick = {
                                    amountText = ""
                                    amountError = null
                                },
                                label = { Text("Clear") }
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableCategories.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategoryName = category.name },
                            label = { Text(category.displayName) },
                            leadingIcon = {
                                Icon(
                                    imageVector = category.icon(),
                                    contentDescription = null,
                                    tint = category.composeColor(),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Date",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedCard(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DateRange,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        val prefix = if (selectedDate == LocalDate.now()) "Today • " else ""
                        Text(
                            text = prefix + selectedDate.format(FULL_DATE_FORMATTER),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { if (it.length <= 120) noteText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Note (optional)") },
                placeholder = { Text("e.g., Groceries, Uber, Monthly rent") },
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                enabled = !isSubmitting,
                onClick = {
                    if (isSubmitting) return@Button
                    val minorUnits = MoneyFormatter.parseToMinorUnits(amountText)
                    if (minorUnits == null || minorUnits <= 0L) {
                        amountError = "Enter a valid amount greater than 0 (max 2 decimals)"
                    } else {
                        isSubmitting = true
                        onSave(
                            if (isEditing) transactionId else 0L,
                            selectedType,
                            minorUnits,
                            selectedCategory,
                            noteText,
                            selectedDate
                        )
                        onNavigateBack()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = if (isEditing) "Update Transaction" else "Save Transaction",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedEpochDay = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toEpochDay()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

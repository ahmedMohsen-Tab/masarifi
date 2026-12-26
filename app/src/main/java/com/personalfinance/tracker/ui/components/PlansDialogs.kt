package com.personalfinance.tracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.DebtDirection
import com.personalfinance.tracker.domain.model.DebtRecord
import com.personalfinance.tracker.domain.model.SavingsGoal
import com.personalfinance.tracker.domain.model.Wallet
import com.personalfinance.tracker.domain.util.MoneyFormatter
import com.personalfinance.tracker.ui.i18n.LocalAppStrings
import com.personalfinance.tracker.ui.i18n.LocalCurrencyCode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SavingsGoalDialog(
    initialGoal: SavingsGoal?,
    onDismiss: () -> Unit,
    onSave: (SavingsGoal) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val currency = LocalCurrencyCode.current
    val dateFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("MMM d, yyyy", strings.locale)
    }
    val dialogKey = initialGoal?.id ?: 0L

    var name by rememberSaveable(dialogKey) { mutableStateOf(initialGoal?.name ?: "") }
    var targetText by rememberSaveable(dialogKey) {
        mutableStateOf(
            if (initialGoal != null && initialGoal.targetMinorUnits > 0L) {
                MoneyFormatter.formatPlainDecimal(initialGoal.targetMinorUnits)
            } else {
                ""
            }
        )
    }
    var savedText by rememberSaveable(dialogKey) {
        mutableStateOf(
            if (initialGoal != null && initialGoal.savedMinorUnits > 0L) {
                MoneyFormatter.formatPlainDecimal(initialGoal.savedMinorUnits)
            } else {
                "0"
            }
        )
    }
    var colorArgb by rememberSaveable(dialogKey) {
        mutableLongStateOf(initialGoal?.colorArgb ?: 0xFF0D6E6E)
    }
    var targetEpochDay by rememberSaveable(dialogKey) {
        mutableStateOf(initialGoal?.targetDate?.toEpochDay())
    }
    var showDatePicker by rememberSaveable(dialogKey) { mutableStateOf(false) }
    var errorMsg by rememberSaveable(dialogKey) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialGoal == null) {
                    if (strings.isArabic) "هدف ادخار جديد" else "New Savings Goal"
                } else {
                    if (strings.isArabic) "تعديل الهدف" else "Edit Savings Goal"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= 36) {
                            name = it
                            errorMsg = null
                        }
                    },
                    label = { Text(if (strings.isArabic) "اسم الهدف" else "Goal Name") },
                    placeholder = {
                        Text(if (strings.isArabic) "مثال: صندوق طوارئ، لابتوب" else "e.g., Emergency Fund, New Laptop")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = targetText,
                    onValueChange = {
                        targetText = MoneyFormatter.sanitizeAmountInput(it)
                        errorMsg = null
                    },
                    label = { Text(if (strings.isArabic) "المبلغ المستهدف" else "Target Amount") },
                    prefix = { Text("$currency ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = savedText,
                    onValueChange = {
                        savedText = MoneyFormatter.sanitizeAmountInput(it)
                        errorMsg = null
                    },
                    label = { Text(if (strings.isArabic) "المدخر حالياً" else "Already Saved") },
                    prefix = { Text("$currency ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedCard(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DateRange,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            val dateLabel = targetEpochDay?.let {
                                "${strings.targetPrefix}: ${LocalDate.ofEpochDay(it).format(dateFormatter)}"
                            } ?: if (strings.isArabic) "موعد الهدف (اختياري)" else "Target date (optional)"
                            Text(dateLabel, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (targetEpochDay != null) {
                            TextButton(onClick = { targetEpochDay = null }) {
                                Text(strings.clear)
                            }
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CategoryItem.PALETTE_COLORS.forEach { c ->
                        val isChosen = colorArgb == c
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .then(
                                    if (isChosen) {
                                        Modifier.border(
                                            width = 3.dp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            shape = CircleShape
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { colorArgb = c }
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    val targetMinor = MoneyFormatter.parseToMinorUnits(targetText)
                    val savedMinor = if (savedText.isBlank()) 0L else MoneyFormatter.parseToMinorUnits(savedText)
                    when {
                        trimmed.isEmpty() -> errorMsg = if (strings.isArabic) "أدخل اسم الهدف" else "Enter a goal name"
                        targetMinor == null || targetMinor <= 0L -> errorMsg = strings.invalidAmountError
                        savedMinor == null || savedMinor < 0L -> errorMsg = strings.invalidAmountError
                        else -> onSave(
                            SavingsGoal(
                                id = initialGoal?.id ?: 0L,
                                name = trimmed,
                                targetMinorUnits = targetMinor,
                                savedMinorUnits = savedMinor,
                                colorArgb = colorArgb,
                                targetDate = targetEpochDay?.let { LocalDate.ofEpochDay(it) }
                            )
                        )
                    }
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initialGoal != null && onDelete != null) {
                    TextButton(onClick = { onDelete(initialGoal.id) }) {
                        Text(strings.delete)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(strings.cancel)
                }
            }
        }
    )

    if (showDatePicker) {
        val initialMillis = (targetEpochDay?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now().plusMonths(3))
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            targetEpochDay = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toEpochDay()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(strings.ok)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancel)
                }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalDepositDialog(
    goal: SavingsGoal,
    wallets: List<Wallet>,
    onDismiss: () -> Unit,
    onConfirm: (amountMinorUnits: Long, walletId: Long, deductFromWallet: Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val currency = LocalCurrencyCode.current
    var amountText by rememberSaveable(goal.id) { mutableStateOf("") }
    var walletId by rememberSaveable(goal.id) {
        mutableLongStateOf(wallets.firstOrNull()?.id ?: Wallet.DEFAULT_WALLET_ID)
    }
    var deductFromWallet by rememberSaveable(goal.id) { mutableStateOf(true) }
    var errorMsg by rememberSaveable(goal.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.depositButton}: ${goal.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${strings.remainingPrefix} ${MoneyFormatter.format(goal.remainingMinorUnits, currencyCode = currency)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = MoneyFormatter.sanitizeAmountInput(it)
                        errorMsg = null
                    },
                    label = { Text(strings.amount) },
                    prefix = { Text("$currency ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth()
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(100L, 500L, 1000L).forEach { addMajor ->
                        AssistChip(
                            onClick = {
                                val cur = MoneyFormatter.parseToMinorUnits(amountText) ?: 0L
                                val next = cur + addMajor * MoneyFormatter.MINOR_UNITS_PER_MAJOR
                                amountText = MoneyFormatter.formatPlainDecimal(next)
                                errorMsg = null
                            },
                            label = { Text("+$addMajor") }
                        )
                    }
                    if (goal.remainingMinorUnits > 0L) {
                        AssistChip(
                            onClick = {
                                amountText = MoneyFormatter.formatPlainDecimal(goal.remainingMinorUnits)
                                errorMsg = null
                            },
                            label = { Text(if (strings.isArabic) "المتبقي" else "Full") }
                        )
                    }
                }

                if (wallets.isNotEmpty()) {
                    Text(text = strings.wallet, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        wallets.forEach { w ->
                            FilterChip(
                                selected = walletId == w.id,
                                onClick = { walletId = w.id },
                                label = { Text(strings.localizeWallet(w)) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { deductFromWallet = !deductFromWallet },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = deductFromWallet,
                        onCheckedChange = { deductFromWallet = it }
                    )
                    Text(
                        text = strings.deductFromWalletLabel,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val minor = MoneyFormatter.parseToMinorUnits(amountText)
                    if (minor == null || minor <= 0L) {
                        errorMsg = strings.invalidAmountError
                    } else {
                        onConfirm(minor, walletId, deductFromWallet)
                    }
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DebtDialog(
    initialDebt: DebtRecord?,
    wallets: List<Wallet>,
    onDismiss: () -> Unit,
    onSave: (DebtRecord) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val currency = LocalCurrencyCode.current
    val dateFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("MMM d, yyyy", strings.locale)
    }
    val dialogKey = initialDebt?.id ?: 0L

    var directionName by rememberSaveable(dialogKey) {
        mutableStateOf((initialDebt?.direction ?: DebtDirection.OWED_TO_ME).name)
    }
    var personName by rememberSaveable(dialogKey) { mutableStateOf(initialDebt?.personName ?: "") }
    var totalText by rememberSaveable(dialogKey) {
        mutableStateOf(
            if (initialDebt != null && initialDebt.totalMinorUnits > 0L) {
                MoneyFormatter.formatPlainDecimal(initialDebt.totalMinorUnits)
            } else {
                ""
            }
        )
    }
    var walletId by rememberSaveable(dialogKey) {
        mutableLongStateOf(initialDebt?.walletId ?: wallets.firstOrNull()?.id ?: Wallet.DEFAULT_WALLET_ID)
    }
    var dueEpochDay by rememberSaveable(dialogKey) {
        mutableStateOf(initialDebt?.dueDate?.toEpochDay())
    }
    var note by rememberSaveable(dialogKey) { mutableStateOf(initialDebt?.note ?: "") }
    var showDatePicker by rememberSaveable(dialogKey) { mutableStateOf(false) }
    var errorMsg by rememberSaveable(dialogKey) { mutableStateOf<String?>(null) }

    val direction = DebtDirection.fromNameOrDefault(directionName)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialDebt == null) {
                    if (strings.isArabic) "إضافة دين / سلفة" else "New Debt / Loan"
                } else {
                    if (strings.isArabic) "تعديل الدين" else "Edit Debt / Loan"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val dirs = listOf(DebtDirection.OWED_TO_ME, DebtDirection.I_OWE)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    dirs.forEachIndexed { idx, d ->
                        SegmentedButton(
                            selected = direction == d,
                            onClick = { directionName = d.name },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = dirs.size)
                        ) {
                            Text(if (d == DebtDirection.OWED_TO_ME) strings.owedToMe else strings.iOwe)
                        }
                    }
                }

                OutlinedTextField(
                    value = personName,
                    onValueChange = {
                        if (it.length <= 36) {
                            personName = it
                            errorMsg = null
                        }
                    },
                    label = { Text(if (strings.isArabic) "اسم الشخص" else "Person Name") },
                    placeholder = { Text(if (strings.isArabic) "مثال: أحمد، كريم" else "e.g., Ahmed, Karim") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = totalText,
                    onValueChange = {
                        totalText = MoneyFormatter.sanitizeAmountInput(it)
                        errorMsg = null
                    },
                    label = { Text(strings.amount) },
                    prefix = { Text("$currency ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (wallets.isNotEmpty()) {
                    Text(text = strings.wallet, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        wallets.forEach { w ->
                            FilterChip(
                                selected = walletId == w.id,
                                onClick = { walletId = w.id },
                                label = { Text(strings.localizeWallet(w)) }
                            )
                        }
                    }
                }

                OutlinedCard(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DateRange,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            val dateLabel = dueEpochDay?.let {
                                "${strings.duePrefix}: ${LocalDate.ofEpochDay(it).format(dateFormatter)}"
                            } ?: if (strings.isArabic) "تاريخ الاستحقاق (اختياري)" else "Due date (optional)"
                            Text(dateLabel, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (dueEpochDay != null) {
                            TextButton(onClick = { dueEpochDay = null }) {
                                Text(strings.clear)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 100) note = it },
                    label = { Text(strings.noteOptional) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = personName.trim()
                    val totalMinor = MoneyFormatter.parseToMinorUnits(totalText)
                    when {
                        trimmed.isEmpty() -> errorMsg = if (strings.isArabic) "أدخل اسم الشخص" else "Enter person's name"
                        totalMinor == null || totalMinor <= 0L -> errorMsg = strings.invalidAmountError
                        else -> onSave(
                            DebtRecord(
                                id = initialDebt?.id ?: 0L,
                                personName = trimmed,
                                direction = direction,
                                totalMinorUnits = totalMinor,
                                paidMinorUnits = (initialDebt?.paidMinorUnits ?: 0L).coerceAtMost(totalMinor),
                                walletId = walletId,
                                dueDate = dueEpochDay?.let { LocalDate.ofEpochDay(it) },
                                note = note.trim(),
                                isSettled = initialDebt?.isSettled == true && totalMinor <= (initialDebt.paidMinorUnits)
                            )
                        )
                    }
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initialDebt != null && onDelete != null) {
                    TextButton(onClick = { onDelete(initialDebt.id) }) {
                        Text(strings.delete)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(strings.cancel)
                }
            }
        }
    )

    if (showDatePicker) {
        val initialMillis = (dueEpochDay?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now().plusDays(14))
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            dueEpochDay = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toEpochDay()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(strings.ok)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancel)
                }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DebtPaymentDialog(
    debt: DebtRecord,
    wallets: List<Wallet>,
    onDismiss: () -> Unit,
    onConfirm: (paymentMinorUnits: Long, walletId: Long) -> Unit
) {
    val strings = LocalAppStrings.current
    val currency = LocalCurrencyCode.current
    var amountText by rememberSaveable(debt.id) {
        mutableStateOf(MoneyFormatter.formatPlainDecimal(debt.remainingMinorUnits))
    }
    var walletId by rememberSaveable(debt.id) {
        mutableLongStateOf(debt.walletId)
    }
    var errorMsg by rememberSaveable(debt.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.payPartial}: ${debt.personName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${strings.remainingPrefix} ${MoneyFormatter.format(debt.remainingMinorUnits, currencyCode = currency)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = MoneyFormatter.sanitizeAmountInput(it)
                        errorMsg = null
                    },
                    label = { Text(strings.amount) },
                    prefix = { Text("$currency ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth()
                )

                if (wallets.isNotEmpty()) {
                    Text(text = strings.wallet, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        wallets.forEach { w ->
                            FilterChip(
                                selected = walletId == w.id,
                                onClick = { walletId = w.id },
                                label = { Text(strings.localizeWallet(w)) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val minor = MoneyFormatter.parseToMinorUnits(amountText)
                    if (minor == null || minor <= 0L) {
                        errorMsg = strings.invalidAmountError
                    } else {
                        onConfirm(minor.coerceAtMost(debt.remainingMinorUnits), walletId)
                    }
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

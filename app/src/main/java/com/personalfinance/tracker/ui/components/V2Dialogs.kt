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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.CategoryScope
import com.personalfinance.tracker.domain.model.RecurringItem
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.model.Wallet
import com.personalfinance.tracker.domain.util.MoneyFormatter
import com.personalfinance.tracker.ui.i18n.LocalAppStrings
import com.personalfinance.tracker.ui.i18n.LocalCurrencyCode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomCategoryDialog(
    initialCategory: CategoryItem?,
    defaultScope: CategoryScope,
    onDismiss: () -> Unit,
    onSave: (existingKey: String?, displayName: String, colorArgb: Long, scope: CategoryScope) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val dialogKey = initialCategory?.key ?: "new_cat"
    var name by rememberSaveable(dialogKey) { mutableStateOf(initialCategory?.displayName ?: "") }
    var selectedColor by rememberSaveable(dialogKey) {
        mutableLongStateOf(initialCategory?.colorArgb ?: CategoryItem.PALETTE_COLORS.first())
    }
    var selectedScopeName by rememberSaveable(dialogKey) {
        mutableStateOf((initialCategory?.scope ?: defaultScope).name)
    }
    var errorMsg by rememberSaveable(dialogKey) { mutableStateOf<String?>(null) }

    val selectedScope = CategoryScope.fromNameOrDefault(selectedScopeName)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialCategory == null) "New Custom Category" else "Edit Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= 28) {
                            name = it
                            errorMsg = null
                        }
                    },
                    label = { Text("Category Name") },
                    placeholder = { Text("e.g., Gym, Coffee, Freelance") },
                    singleLine = true,
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Applies To",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryScope.entries.forEach { scope ->
                        FilterChip(
                            selected = selectedScope == scope,
                            onClick = { selectedScopeName = scope.name },
                            label = { Text(scope.label) }
                        )
                    }
                }

                Text(
                    text = "Color",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CategoryItem.PALETTE_COLORS.forEach { colorArgb ->
                        val isChosen = selectedColor == colorArgb
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(colorArgb))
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
                                .clickable { selectedColor = colorArgb }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        errorMsg = "Enter a category name"
                    } else {
                        onSave(initialCategory?.key, trimmed, selectedColor, selectedScope)
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initialCategory != null && initialCategory.isCustom && onDelete != null) {
                    TextButton(onClick = { onDelete(initialCategory.key) }) {
                        Text("Delete")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditWalletDialog(
    initialWallet: Wallet?,
    onDismiss: () -> Unit,
    onSave: (id: Long, name: String, iconKey: String, colorArgb: Long) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    val dialogKey = initialWallet?.id ?: 0L
    var name by rememberSaveable(dialogKey) { mutableStateOf(initialWallet?.name ?: "") }
    var iconKey by rememberSaveable(dialogKey) {
        mutableStateOf(initialWallet?.iconKey ?: Wallet.ICON_EWALLET)
    }
    var colorArgb by rememberSaveable(dialogKey) {
        mutableLongStateOf(initialWallet?.colorArgb ?: 0xFF1565C0)
    }
    var errorMsg by rememberSaveable(dialogKey) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialWallet == null) "New Wallet" else "Edit Wallet") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= 24) {
                            name = it
                            errorMsg = null
                        }
                    },
                    label = { Text("Wallet Name") },
                    placeholder = { Text("e.g., InstaPay, Vodafone Cash, Savings") },
                    singleLine = true,
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(text = "Icon", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val iconLabels = mapOf(
                        Wallet.ICON_CASH to "Cash",
                        Wallet.ICON_CARD to "Card",
                        Wallet.ICON_EWALLET to "E-Wallet",
                        Wallet.ICON_BANK to "Bank"
                    )
                    Wallet.ICON_KEYS.forEach { key ->
                        val previewWallet = Wallet(name = "", iconKey = key)
                        FilterChip(
                            selected = iconKey == key,
                            onClick = { iconKey = key },
                            label = { Text(iconLabels[key] ?: key) },
                            leadingIcon = {
                                Icon(
                                    imageVector = previewWallet.icon(),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }

                Text(text = "Color", style = MaterialTheme.typography.labelLarge)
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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        errorMsg = "Enter a wallet name"
                    } else {
                        onSave(initialWallet?.id ?: 0L, trimmed, iconKey, colorArgb)
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (
                    initialWallet != null &&
                    initialWallet.id != Wallet.DEFAULT_WALLET_ID &&
                    onDelete != null
                ) {
                    TextButton(onClick = { onDelete(initialWallet.id) }) {
                        Text("Delete")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecurringItemDialog(
    initialItem: RecurringItem?,
    allCategories: List<CategoryItem>,
    wallets: List<Wallet>,
    onDismiss: () -> Unit,
    onSave: (RecurringItem) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val currency = LocalCurrencyCode.current
    val dialogKey = initialItem?.id ?: 0L
    var title by rememberSaveable(dialogKey) { mutableStateOf(initialItem?.title ?: "") }
    var typeName by rememberSaveable(dialogKey) {
        mutableStateOf((initialItem?.type ?: TransactionType.EXPENSE).name)
    }
    var amountText by rememberSaveable(dialogKey) {
        mutableStateOf(
            if (initialItem != null && initialItem.amountMinorUnits > 0L) {
                MoneyFormatter.formatPlainDecimal(initialItem.amountMinorUnits)
            } else {
                ""
            }
        )
    }
    var categoryKey by rememberSaveable(dialogKey) {
        mutableStateOf(initialItem?.categoryKey ?: "BILLS")
    }
    var walletId by rememberSaveable(dialogKey) {
        mutableLongStateOf(initialItem?.walletId ?: wallets.firstOrNull()?.id ?: Wallet.DEFAULT_WALLET_ID)
    }
    var dayOfMonth by rememberSaveable(dialogKey) {
        mutableIntStateOf(initialItem?.dayOfMonth ?: 1)
    }
    var errorMsg by rememberSaveable(dialogKey) { mutableStateOf<String?>(null) }

    val selectedType = TransactionType.fromNameOrDefault(typeName)
    val matchingCategories = allCategories.filter { it.matchesType(selectedType) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialItem == null) "New Recurring Item" else "Edit Recurring Item") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val types = listOf(TransactionType.EXPENSE, TransactionType.INCOME)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    types.forEachIndexed { index, t ->
                        SegmentedButton(
                            selected = selectedType == t,
                            onClick = {
                                typeName = t.name
                                val allowed = allCategories.filter { it.matchesType(t) }
                                if (allowed.none { it.key == categoryKey }) {
                                    categoryKey = allowed.firstOrNull()?.key ?: "OTHER"
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = types.size)
                        ) {
                            Text(t.label)
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        if (it.length <= 40) {
                            title = it
                            errorMsg = null
                        }
                    },
                    label = { Text("Title") },
                    placeholder = { Text("e.g., Monthly Salary, Rent, Internet") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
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
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = dayOfMonth.toString(),
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(2)
                        val num = digits.toIntOrNull()
                        if (num != null) {
                            dayOfMonth = num.coerceIn(1, 28)
                        } else if (digits.isEmpty()) {
                            dayOfMonth = 1
                        }
                    },
                    label = { Text("Day of Month (1–28)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (wallets.isNotEmpty()) {
                    Text(text = "Wallet", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        wallets.forEach { w ->
                            FilterChip(
                                selected = walletId == w.id,
                                onClick = { walletId = w.id },
                                label = { Text(w.name) }
                            )
                        }
                    }
                }

                Text(text = "Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    matchingCategories.forEach { cat ->
                        FilterChip(
                            selected = categoryKey == cat.key,
                            onClick = { categoryKey = cat.key },
                            label = { Text(cat.displayName) }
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
                    val trimmedTitle = title.trim()
                    val minor = MoneyFormatter.parseToMinorUnits(amountText)
                    when {
                        trimmedTitle.isEmpty() -> errorMsg = "Enter a title"
                        minor == null || minor <= 0L -> errorMsg = "Enter a valid amount greater than 0"
                        else -> onSave(
                            RecurringItem(
                                id = initialItem?.id ?: 0L,
                                title = trimmedTitle,
                                type = selectedType,
                                amountMinorUnits = minor,
                                categoryKey = categoryKey,
                                walletId = walletId,
                                dayOfMonth = dayOfMonth.coerceIn(1, 28),
                                note = trimmedTitle,
                                lastLoggedYearMonth = initialItem?.lastLoggedYearMonth
                            )
                        )
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initialItem != null && onDelete != null) {
                    TextButton(onClick = { onDelete(initialItem.id) }) {
                        Text("Delete")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

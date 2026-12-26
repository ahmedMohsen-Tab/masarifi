package com.personalfinance.tracker.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.personalfinance.tracker.domain.model.BudgetProgress
import com.personalfinance.tracker.domain.model.BudgetStatus
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.CategoryScope
import com.personalfinance.tracker.domain.model.RecurringItem
import com.personalfinance.tracker.domain.util.MoneyFormatter
import com.personalfinance.tracker.ui.components.AppIcons
import com.personalfinance.tracker.ui.components.CustomCategoryDialog
import com.personalfinance.tracker.ui.components.RecurringItemDialog
import com.personalfinance.tracker.ui.components.composeColor
import com.personalfinance.tracker.ui.components.icon
import com.personalfinance.tracker.ui.components.statusColor
import com.personalfinance.tracker.ui.i18n.LocalAppStrings
import com.personalfinance.tracker.ui.i18n.LocalCurrencyCode
import com.personalfinance.tracker.ui.i18n.LocalHideBalances
import com.personalfinance.tracker.ui.theme.IncomeGreen
import com.personalfinance.tracker.ui.viewmodel.FinanceUiState

@Composable
fun BudgetScreen(
    uiState: FinanceUiState,
    onSaveBudgetLimit: (String, Long) -> Unit,
    onClearBudgetLimit: (String) -> Unit,
    onSaveCustomCategory: (existingKey: String?, displayName: String, colorArgb: Long, scope: CategoryScope) -> Unit,
    onDeleteCustomCategory: (String) -> Unit,
    onSaveRecurringItem: (RecurringItem) -> Unit,
    onDeleteRecurringItem: (Long) -> Unit,
    onLogRecurringItem: (RecurringItem) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState()
) {
    val strings = LocalAppStrings.current
    var editingBudgetKey by rememberSaveable { mutableStateOf<String?>(null) }
    val editingBudget = when (val key = editingBudgetKey) {
        null -> null
        BudgetProgress.OVERALL_KEY -> uiState.overallBudget
        else -> uiState.categoryBudgets.firstOrNull { it.budgetKey == key }
    }

    var showNewCategoryDialog by rememberSaveable { mutableStateOf(false) }
    var editingCategoryKey by rememberSaveable { mutableStateOf<String?>(null) }
    val editingCustomCategory = editingCategoryKey?.let { key ->
        uiState.customCategories.firstOrNull { it.key == key }
    }

    var showNewRecurringDialog by rememberSaveable { mutableStateOf(false) }
    var editingRecurringId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editingRecurring = editingRecurringId?.let { id ->
        uiState.recurringItems.firstOrNull { it.id == id }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "overall_budget") {
            BudgetCard(
                progress = uiState.overallBudget,
                isOverall = true,
                onEditClick = { editingBudgetKey = uiState.overallBudget.budgetKey },
                onEditCustomCategory = null
            )
        }

        item(key = "recurring_section") {
            RecurringSectionCard(
                uiState = uiState,
                onAddClick = { showNewRecurringDialog = true },
                onEditClick = { editingRecurringId = it.id },
                onLogClick = onLogRecurringItem
            )
        }

        item(key = "category_limits_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.categoryLimits,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = { showNewCategoryDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(strings.customCategory)
                }
            }
        }

        items(
            items = uiState.categoryBudgets,
            key = { it.budgetKey }
        ) { item ->
            BudgetCard(
                progress = item,
                isOverall = false,
                onEditClick = { editingBudgetKey = item.budgetKey },
                onEditCustomCategory = if (item.category?.isCustom == true) {
                    { editingCategoryKey = item.category.key }
                } else {
                    null
                }
            )
        }
    }

    editingBudget?.let { target ->
        EditBudgetDialog(
            progress = target,
            onDismiss = { editingBudgetKey = null },
            onSave = { limitMinor ->
                onSaveBudgetLimit(target.budgetKey, limitMinor)
                editingBudgetKey = null
            },
            onClear = {
                onClearBudgetLimit(target.budgetKey)
                editingBudgetKey = null
            }
        )
    }

    if (showNewCategoryDialog) {
        CustomCategoryDialog(
            initialCategory = null,
            defaultScope = CategoryScope.EXPENSE,
            onDismiss = { showNewCategoryDialog = false },
            onSave = { key, name, color, scope ->
                onSaveCustomCategory(key, name, color, scope)
                showNewCategoryDialog = false
            }
        )
    }

    editingCustomCategory?.let { cat ->
        CustomCategoryDialog(
            initialCategory = cat,
            defaultScope = cat.scope,
            onDismiss = { editingCategoryKey = null },
            onSave = { key, name, color, scope ->
                onSaveCustomCategory(key, name, color, scope)
                editingCategoryKey = null
            },
            onDelete = { key ->
                onDeleteCustomCategory(key)
                editingCategoryKey = null
            }
        )
    }

    if (showNewRecurringDialog) {
        RecurringItemDialog(
            initialItem = null,
            allCategories = uiState.allCategories,
            wallets = uiState.wallets,
            onDismiss = { showNewRecurringDialog = false },
            onSave = { item ->
                onSaveRecurringItem(item)
                showNewRecurringDialog = false
            }
        )
    }

    editingRecurring?.let { item ->
        RecurringItemDialog(
            initialItem = item,
            allCategories = uiState.allCategories,
            wallets = uiState.wallets,
            onDismiss = { editingRecurringId = null },
            onSave = { updated ->
                onSaveRecurringItem(updated)
                editingRecurringId = null
            },
            onDelete = { id ->
                onDeleteRecurringItem(id)
                editingRecurringId = null
            }
        )
    }
}

@Composable
private fun RecurringSectionCard(
    uiState: FinanceUiState,
    onAddClick: () -> Unit,
    onEditClick: (RecurringItem) -> Unit,
    onLogClick: (RecurringItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val currency = LocalCurrencyCode.current
    val masked = LocalHideBalances.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Repeat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = strings.recurringBillsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(onClick = onAddClick) {
                    Text("+ ${strings.add}")
                }
            }

            if (uiState.recurringItems.isEmpty()) {
                Text(
                    text = strings.recurringEmptyHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                uiState.recurringItems.forEachIndexed { index, item ->
                    val logged = item.isLoggedFor(uiState.selectedMonth)
                    val walletObj = uiState.wallets.firstOrNull { it.id == item.walletId }
                    val walletName = walletObj?.let { strings.localizeWallet(it) } ?: uiState.walletName(item.walletId)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditClick(item) }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${strings.localizeType(item.type)} • ${MoneyFormatter.format(item.amountMinorUnits, currencyCode = currency, masked = masked)} • ${strings.dayPrefix} ${item.dayOfMonth} • $walletName",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (logged) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = IncomeGreen.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = strings.loggedCheck,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = IncomeGreen,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        } else {
                            FilledTonalButton(
                                onClick = { onLogClick(item) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(strings.log)
                            }
                        }
                    }
                    if (index < uiState.recurringItems.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetCard(
    progress: BudgetProgress,
    isOverall: Boolean,
    onEditClick: () -> Unit,
    onEditCustomCategory: (() -> Unit)?
) {
    val strings = LocalAppStrings.current
    val currency = LocalCurrencyCode.current
    val masked = LocalHideBalances.current
    val statusColor = progress.status.statusColor()
    val displayLabel = when {
        isOverall -> strings.overallMonthlyBudget
        progress.category != null -> strings.localizeCategory(progress.category)
        else -> progress.label
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isOverall) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isOverall) 0.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    progress.category?.let { cat ->
                        Icon(
                            imageVector = cat.icon(),
                            contentDescription = null,
                            tint = cat.composeColor()
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = displayLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onEditCustomCategory != null) {
                        TextButton(onClick = onEditCustomCategory) {
                            Text(strings.rename)
                        }
                    }
                    TextButton(onClick = onEditClick) {
                        Text(if (progress.status == BudgetStatus.UNSET) strings.setLimit else strings.edit)
                    }
                }
            }

            if (progress.status == BudgetStatus.UNSET) {
                Text(
                    text = "${strings.spentPrefix}: ${MoneyFormatter.format(progress.spentMinorUnits, currencyCode = currency, masked = masked)} • ${strings.noLimitSet}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val fraction = (progress.spentMinorUnits.toFloat() / progress.limitMinorUnits.toFloat())
                    .coerceIn(0f, 1f)
                val animatedFraction by animateFloatAsState(
                    targetValue = fraction,
                    animationSpec = tween(durationMillis = 400),
                    label = "budget_progress_${progress.budgetKey}"
                )

                LinearProgressIndicator(
                    progress = { animatedFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = statusColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${MoneyFormatter.format(progress.spentMinorUnits, currencyCode = currency, masked = masked)} / ${MoneyFormatter.format(progress.limitMinorUnits, currencyCode = currency, masked = masked)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = statusColor.copy(alpha = 0.14f)
                    ) {
                        val badgeText = when (progress.status) {
                            BudgetStatus.NORMAL -> "${progress.percentUsed}% • ${strings.onTrack}"
                            BudgetStatus.WARNING -> "${progress.percentUsed}% • ${strings.warning}"
                            BudgetStatus.EXCEEDED -> "${progress.percentUsed}% • ${strings.overLimit}"
                            BudgetStatus.UNSET -> ""
                        }
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                val remainingText = if (progress.remainingMinorUnits >= 0L) {
                    "${strings.remainingPrefix} ${MoneyFormatter.format(progress.remainingMinorUnits, currencyCode = currency, masked = masked)}"
                } else {
                    "${strings.overBudgetByPrefix} ${MoneyFormatter.format(-progress.remainingMinorUnits, currencyCode = currency, masked = masked)}"
                }
                Text(
                    text = remainingText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (progress.remainingMinorUnits < 0L) statusColor else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EditBudgetDialog(
    progress: BudgetProgress,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit,
    onClear: () -> Unit
) {
    val strings = LocalAppStrings.current
    val currency = LocalCurrencyCode.current
    val displayLabel = if (progress.category != null) {
        strings.localizeCategory(progress.category)
    } else {
        strings.overallMonthlyBudget
    }

    var input by rememberSaveable(progress.budgetKey) {
        mutableStateOf(
            if (progress.limitMinorUnits > 0L) {
                MoneyFormatter.formatPlainDecimal(progress.limitMinorUnits)
            } else {
                ""
            }
        )
    }
    var errorMessage by rememberSaveable(progress.budgetKey) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.setLimit}: $displayLabel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { raw ->
                        input = MoneyFormatter.sanitizeAmountInput(raw)
                        errorMessage = null
                    },
                    label = { Text(strings.monthlyBudget) },
                    prefix = { Text("$currency ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { msg -> { Text(msg) } }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = MoneyFormatter.parseToMinorUnits(input)
                    if (parsed == null || parsed <= 0L) {
                        errorMessage = strings.invalidAmountError
                    } else {
                        onSave(parsed)
                    }
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (progress.limitMinorUnits > 0L) {
                    TextButton(onClick = onClear) {
                        Text(strings.remove)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(strings.cancel)
                }
            }
        }
    )
}

package com.personalfinance.tracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.unit.dp
import com.personalfinance.tracker.domain.model.BudgetProgress
import com.personalfinance.tracker.domain.model.BudgetStatus
import com.personalfinance.tracker.domain.util.MoneyFormatter
import com.personalfinance.tracker.ui.components.composeColor
import com.personalfinance.tracker.ui.components.icon
import com.personalfinance.tracker.ui.components.statusColor
import com.personalfinance.tracker.ui.viewmodel.FinanceUiState

@Composable
fun BudgetScreen(
    uiState: FinanceUiState,
    onSaveBudgetLimit: (String, Long) -> Unit,
    onClearBudgetLimit: (String) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState()
) {
    var editingBudgetKey by rememberSaveable { mutableStateOf<String?>(null) }
    val editingBudget = when (val key = editingBudgetKey) {
        null -> null
        BudgetProgress.OVERALL_KEY -> uiState.overallBudget
        else -> uiState.categoryBudgets.firstOrNull { it.budgetKey == key }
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
        item {
            BudgetCard(
                progress = uiState.overallBudget,
                isOverall = true,
                onEditClick = { editingBudgetKey = uiState.overallBudget.budgetKey }
            )
        }

        item {
            Text(
                text = "Category Limits (Optional)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(
            items = uiState.categoryBudgets,
            key = { it.budgetKey }
        ) { item ->
            BudgetCard(
                progress = item,
                isOverall = false,
                onEditClick = { editingBudgetKey = item.budgetKey }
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
}

@Composable
private fun BudgetCard(
    progress: BudgetProgress,
    isOverall: Boolean,
    onEditClick: () -> Unit
) {
    val statusColor = progress.status.statusColor()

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    progress.category?.let { cat ->
                        Icon(
                            imageVector = cat.icon(),
                            contentDescription = null,
                            tint = cat.composeColor()
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = progress.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                TextButton(onClick = onEditClick) {
                    Text(if (progress.status == BudgetStatus.UNSET) "Set limit" else "Edit")
                }
            }

            if (progress.status == BudgetStatus.UNSET) {
                Text(
                    text = "Spent this month: ${MoneyFormatter.format(progress.spentMinorUnits)} • No limit set",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val fraction = (progress.spentMinorUnits.toFloat() / progress.limitMinorUnits.toFloat())
                    .coerceIn(0f, 1f)

                LinearProgressIndicator(
                    progress = { fraction },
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
                        text = "${MoneyFormatter.format(progress.spentMinorUnits)} / ${MoneyFormatter.format(progress.limitMinorUnits)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = statusColor.copy(alpha = 0.14f)
                    ) {
                        val badgeText = when (progress.status) {
                            BudgetStatus.NORMAL -> "${progress.percentUsed}% • On track"
                            BudgetStatus.WARNING -> "${progress.percentUsed}% • Warning"
                            BudgetStatus.EXCEEDED -> "${progress.percentUsed}% • Over limit!"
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
                    "Remaining: ${MoneyFormatter.format(progress.remainingMinorUnits)}"
                } else {
                    "Over budget by ${MoneyFormatter.format(-progress.remainingMinorUnits)}"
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
        title = { Text("Set ${progress.label}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter your monthly spending limit in ${MoneyFormatter.CURRENCY_CODE}.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { raw ->
                        input = MoneyFormatter.sanitizeAmountInput(raw)
                        errorMessage = null
                    },
                    label = { Text("Monthly Limit") },
                    prefix = { Text("${MoneyFormatter.CURRENCY_CODE} ") },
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
                        errorMessage = "Enter a valid amount greater than 0"
                    } else {
                        onSave(parsed)
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (progress.limitMinorUnits > 0L) {
                    TextButton(onClick = onClear) {
                        Text("Remove")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

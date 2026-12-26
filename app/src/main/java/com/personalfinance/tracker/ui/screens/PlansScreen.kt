package com.personalfinance.tracker.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.personalfinance.tracker.domain.model.DebtDirection
import com.personalfinance.tracker.domain.model.DebtRecord
import com.personalfinance.tracker.domain.model.SavingsGoal
import com.personalfinance.tracker.domain.model.SplitBillBreakdown
import com.personalfinance.tracker.domain.util.MoneyFormatter
import com.personalfinance.tracker.ui.components.AppIcons
import com.personalfinance.tracker.ui.components.DebtDialog
import com.personalfinance.tracker.ui.components.DebtPaymentDialog
import com.personalfinance.tracker.ui.components.GoalDepositDialog
import com.personalfinance.tracker.ui.components.SavingsGoalDialog
import com.personalfinance.tracker.ui.components.SplitBillDialog
import com.personalfinance.tracker.ui.i18n.LocalAppStrings
import com.personalfinance.tracker.ui.i18n.LocalCurrencyCode
import com.personalfinance.tracker.ui.i18n.LocalHideBalances
import com.personalfinance.tracker.ui.theme.ExpenseRed
import com.personalfinance.tracker.ui.theme.IncomeGreen
import com.personalfinance.tracker.ui.viewmodel.FinanceUiState
import java.time.format.DateTimeFormatter

@Composable
fun PlansScreen(
    uiState: FinanceUiState,
    onSaveGoal: (SavingsGoal) -> Unit,
    onDeleteGoal: (Long) -> Unit,
    onContributeGoal: (goal: SavingsGoal, amountMinorUnits: Long, walletId: Long, deductFromWallet: Boolean) -> Unit,
    onSaveDebt: (DebtRecord) -> Unit,
    onDeleteDebt: (Long) -> Unit,
    onRecordDebtPayment: (debt: DebtRecord, paymentMinorUnits: Long, walletId: Long) -> Unit,
    onMarkDebtPaid: (DebtRecord) -> Unit,
    onSaveSplitBill: (
        title: String,
        breakdown: SplitBillBreakdown,
        categoryKey: String,
        walletId: Long,
        iPaidFullBill: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState()
) {
    val strings = LocalAppStrings.current
    val currency = LocalCurrencyCode.current
    val masked = LocalHideBalances.current
    val dateFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("MMM d, yyyy", strings.locale)
    }

    var showNewGoalDialog by rememberSaveable { mutableStateOf(false) }
    var editingGoalId by rememberSaveable { mutableStateOf<Long?>(null) }
    var depositGoalId by rememberSaveable { mutableStateOf<Long?>(null) }

    var showNewDebtDialog by rememberSaveable { mutableStateOf(false) }
    var showSplitBillDialog by rememberSaveable { mutableStateOf(false) }
    var editingDebtId by rememberSaveable { mutableStateOf<Long?>(null) }
    var payingDebtId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showSettledDebts by rememberSaveable { mutableStateOf(false) }

    val editingGoal = editingGoalId?.let { id -> uiState.savingsGoals.firstOrNull { it.id == id } }
    val depositGoal = depositGoalId?.let { id -> uiState.savingsGoals.firstOrNull { it.id == id } }
    val editingDebt = editingDebtId?.let { id -> uiState.debts.firstOrNull { it.id == id } }
    val payingDebt = payingDebtId?.let { id -> uiState.debts.firstOrNull { it.id == id } }

    val filteredDebts = remember(uiState.debts, showSettledDebts) {
        uiState.debts.filter { it.isFullyPaid == showSettledDebts }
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
        // Overview strip
        item(key = "plans_summary") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMiniCard(
                    label = strings.goalsSavedLabel,
                    amount = MoneyFormatter.format(uiState.totalGoalsSavedMinor, currencyCode = currency, masked = masked),
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                SummaryMiniCard(
                    label = strings.owedToMe,
                    amount = MoneyFormatter.format(uiState.totalOwedToMeMinor, currencyCode = currency, masked = masked),
                    accentColor = IncomeGreen,
                    modifier = Modifier.weight(1f)
                )
                SummaryMiniCard(
                    label = strings.iOwe,
                    amount = MoneyFormatter.format(uiState.totalIOweMinor, currencyCode = currency, masked = masked),
                    accentColor = ExpenseRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Savings Goals Header
        item(key = "goals_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Flag,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = strings.savingsGoalsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(onClick = { showNewGoalDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(strings.add)
                }
            }
        }

        if (uiState.savingsGoals.isEmpty()) {
            item(key = "goals_empty") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Text(
                        text = strings.goalsEmptyHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(uiState.savingsGoals, key = { "goal_${it.id}" }) { goal ->
                SavingsGoalCard(
                    goal = goal,
                    currency = currency,
                    dateFormatter = dateFormatter,
                    onEditClick = { editingGoalId = goal.id },
                    onDepositClick = { depositGoalId = goal.id }
                )
            }
        }

        // Debts Header
        item(key = "debts_header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.People,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.debtsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    TextButton(onClick = { showNewDebtDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(strings.add)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !showSettledDebts,
                            onClick = { showSettledDebts = false },
                            label = { Text(strings.openDebts) }
                        )
                        FilterChip(
                            selected = showSettledDebts,
                            onClick = { showSettledDebts = true },
                            label = { Text(strings.settledDebts) }
                        )
                    }
                    FilledTonalButton(
                        onClick = { showSplitBillDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(strings.splitBillButton)
                    }
                }
            }
        }

        if (filteredDebts.isEmpty()) {
            item(key = "debts_empty") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Text(
                        text = strings.debtsEmptyHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(filteredDebts, key = { "debt_${it.id}" }) { debt ->
                DebtCard(
                    debt = debt,
                    currency = currency,
                    dateFormatter = dateFormatter,
                    onEditClick = { editingDebtId = debt.id },
                    onPayPartialClick = { payingDebtId = debt.id },
                    onMarkPaidClick = { onMarkDebtPaid(debt) }
                )
            }
        }
    }

    if (showNewGoalDialog) {
        SavingsGoalDialog(
            initialGoal = null,
            onDismiss = { showNewGoalDialog = false },
            onSave = { goal ->
                onSaveGoal(goal)
                showNewGoalDialog = false
            }
        )
    }

    editingGoal?.let { goal ->
        SavingsGoalDialog(
            initialGoal = goal,
            onDismiss = { editingGoalId = null },
            onSave = { updated ->
                onSaveGoal(updated)
                editingGoalId = null
            },
            onDelete = { id ->
                onDeleteGoal(id)
                editingGoalId = null
            }
        )
    }

    depositGoal?.let { goal ->
        GoalDepositDialog(
            goal = goal,
            wallets = uiState.wallets,
            onDismiss = { depositGoalId = null },
            onConfirm = { amountMinor, walletId, deduct ->
                onContributeGoal(goal, amountMinor, walletId, deduct)
                depositGoalId = null
            }
        )
    }

    if (showNewDebtDialog) {
        DebtDialog(
            initialDebt = null,
            wallets = uiState.wallets,
            onDismiss = { showNewDebtDialog = false },
            onSave = { debt ->
                onSaveDebt(debt)
                showNewDebtDialog = false
            }
        )
    }

    editingDebt?.let { debt ->
        DebtDialog(
            initialDebt = debt,
            wallets = uiState.wallets,
            onDismiss = { editingDebtId = null },
            onSave = { updated ->
                onSaveDebt(updated)
                editingDebtId = null
            },
            onDelete = { id ->
                onDeleteDebt(id)
                editingDebtId = null
            }
        )
    }

    payingDebt?.let { debt ->
        DebtPaymentDialog(
            debt = debt,
            wallets = uiState.wallets,
            onDismiss = { payingDebtId = null },
            onConfirm = { amountMinor, walletId ->
                onRecordDebtPayment(debt, amountMinor, walletId)
                payingDebtId = null
            }
        )
    }

    if (showSplitBillDialog) {
        SplitBillDialog(
            wallets = uiState.wallets,
            categories = uiState.allCategories,
            onDismiss = { showSplitBillDialog = false },
            onConfirm = { title, breakdown, categoryKey, walletId, iPaidFullBill ->
                onSaveSplitBill(title, breakdown, categoryKey, walletId, iPaidFullBill)
                showSplitBillDialog = false
            }
        )
    }
}

@Composable
private fun SummaryMiniCard(
    label: String,
    amount: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SavingsGoalCard(
    goal: SavingsGoal,
    currency: String,
    dateFormatter: DateTimeFormatter,
    onEditClick: () -> Unit,
    onDepositClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val masked = LocalHideBalances.current
    val goalColor = Color(goal.colorArgb)
    val fraction = if (goal.targetMinorUnits > 0L) {
        (goal.savedMinorUnits.toFloat() / goal.targetMinorUnits.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEditClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(goalColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Flag,
                            contentDescription = null,
                            tint = goalColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = goal.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        goal.targetDate?.let { d ->
                            Text(
                                text = "${strings.targetPrefix}: ${d.format(dateFormatter)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (goal.isCompleted) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = IncomeGreen.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = strings.goalCompleted,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = IncomeGreen,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    FilledTonalButton(
                        onClick = onDepositClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(strings.depositButton)
                    }
                }
            }

            val animatedGoalProgress by animateFloatAsState(
                targetValue = fraction,
                animationSpec = tween(durationMillis = 400),
                label = "goal_progress_${goal.id}"
            )
            LinearProgressIndicator(
                progress = { animatedGoalProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = if (goal.isCompleted) IncomeGreen else goalColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${MoneyFormatter.format(goal.savedMinorUnits, currencyCode = currency, masked = masked)} / ${MoneyFormatter.format(goal.targetMinorUnits, currencyCode = currency, masked = masked)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "${goal.percentComplete}%",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (goal.isCompleted) IncomeGreen else goalColor
                )
            }
        }
    }
}

@Composable
private fun DebtCard(
    debt: DebtRecord,
    currency: String,
    dateFormatter: DateTimeFormatter,
    onEditClick: () -> Unit,
    onPayPartialClick: () -> Unit,
    onMarkPaidClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val masked = LocalHideBalances.current
    val isOwedToMe = debt.direction == DebtDirection.OWED_TO_ME
    val dirColor = if (isOwedToMe) IncomeGreen else ExpenseRed
    val fraction = if (debt.totalMinorUnits > 0L) {
        (debt.paidMinorUnits.toFloat() / debt.totalMinorUnits.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEditClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = debt.personName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = buildList {
                        if (debt.note.isNotBlank()) add(debt.note)
                        debt.dueDate?.let { add("${strings.duePrefix}: ${it.format(dateFormatter)}") }
                    }
                    if (meta.isNotEmpty()) {
                        Text(
                            text = meta.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = dirColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = if (isOwedToMe) strings.owedToMe else strings.iOwe,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = dirColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            val animatedDebtProgress by animateFloatAsState(
                targetValue = if (debt.isFullyPaid) 1f else fraction,
                animationSpec = tween(durationMillis = 400),
                label = "debt_progress_${debt.id}"
            )
            LinearProgressIndicator(
                progress = { animatedDebtProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = dirColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (debt.isFullyPaid) {
                            MoneyFormatter.format(debt.totalMinorUnits, currencyCode = currency, masked = masked)
                        } else {
                            "${strings.remainingPrefix} ${MoneyFormatter.format(debt.remainingMinorUnits, currencyCode = currency, masked = masked)}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (debt.isFullyPaid) IncomeGreen else dirColor
                    )
                    if (!debt.isFullyPaid && debt.paidMinorUnits > 0L) {
                        Text(
                            text = "${MoneyFormatter.format(debt.paidMinorUnits, currencyCode = currency, masked = masked)} / ${MoneyFormatter.format(debt.totalMinorUnits, currencyCode = currency, masked = masked)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (debt.isFullyPaid) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = IncomeGreen.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = strings.settledBadge,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = IncomeGreen,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onPayPartialClick,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(strings.payPartial)
                        }
                        FilledTonalButton(
                            onClick = onMarkPaidClick,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(strings.markPaid)
                        }
                    }
                }
            }
        }
    }
}

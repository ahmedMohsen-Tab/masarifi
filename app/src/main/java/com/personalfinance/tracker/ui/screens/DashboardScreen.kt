package com.personalfinance.tracker.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.personalfinance.tracker.domain.model.BudgetStatus
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.FavoriteTemplate
import com.personalfinance.tracker.domain.model.MonthComparison
import com.personalfinance.tracker.domain.model.RecurringItem
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.model.Wallet
import com.personalfinance.tracker.domain.model.WalletBalance
import com.personalfinance.tracker.domain.util.MoneyFormatter
import com.personalfinance.tracker.ui.components.AppIcons
import com.personalfinance.tracker.ui.components.CategorySpendingBreakdown
import com.personalfinance.tracker.ui.components.EditWalletDialog
import com.personalfinance.tracker.ui.components.FavoriteTemplateDialog
import com.personalfinance.tracker.ui.components.SixMonthTrendChart
import com.personalfinance.tracker.ui.components.TransactionRow
import com.personalfinance.tracker.ui.components.composeColor
import com.personalfinance.tracker.ui.components.icon
import com.personalfinance.tracker.ui.components.statusColor
import com.personalfinance.tracker.ui.i18n.LocalAppStrings
import com.personalfinance.tracker.ui.i18n.LocalCurrencyCode
import com.personalfinance.tracker.ui.i18n.LocalHideBalances
import com.personalfinance.tracker.ui.theme.ExpenseRed
import com.personalfinance.tracker.ui.theme.HeroGradientEnd
import com.personalfinance.tracker.ui.theme.HeroGradientStart
import com.personalfinance.tracker.ui.theme.IncomeGreen
import com.personalfinance.tracker.ui.viewmodel.FinanceUiState
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun DashboardScreen(
    uiState: FinanceUiState,
    onTransactionClick: (Transaction) -> Unit,
    onCategoryClick: (CategoryItem) -> Unit,
    onWalletClick: (Wallet) -> Unit,
    onQuickAddClick: (TransactionType) -> Unit,
    onTransferClick: () -> Unit,
    onSaveWallet: (id: Long, name: String, iconKey: String, colorArgb: Long) -> Unit,
    onDeleteWallet: (Long) -> Unit,
    onLogRecurring: (RecurringItem) -> Unit,
    onSaveFavoriteTemplate: (FavoriteTemplate) -> Unit,
    onDeleteFavoriteTemplate: (Long) -> Unit,
    onLogFavoriteTemplate: (FavoriteTemplate) -> Unit,
    onSelectMonth: (YearMonth) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onOpenBudget: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState()
) {
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    var showAddWalletDialog by rememberSaveable { mutableStateOf(false) }
    var editingWalletId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showAddTemplateDialog by rememberSaveable { mutableStateOf(false) }
    var editingTemplateId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editingWallet = editingWalletId?.let { id ->
        uiState.wallets.firstOrNull { it.id == id }
    }
    val editingTemplate = editingTemplateId?.let { id ->
        uiState.favoriteTemplates.firstOrNull { it.id == id }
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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "hero_balance") {
            BalanceSummaryCard(
                selectedMonth = uiState.selectedMonth,
                netBalanceMinor = uiState.summary.netBalanceMinor,
                allTimeNetBalanceMinor = uiState.allTimeNetBalanceMinor,
                totalIncomeMinor = uiState.summary.totalIncomeMinor,
                totalExpenseMinor = uiState.summary.totalExpenseMinor,
                monthComparison = uiState.monthComparison
            )
        }

        item(key = "quick_actions") {
            QuickActionsRow(
                showTransfer = uiState.wallets.size >= 2,
                onAddExpense = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onQuickAddClick(TransactionType.EXPENSE)
                },
                onAddIncome = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onQuickAddClick(TransactionType.INCOME)
                },
                onTransfer = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTransferClick()
                }
            )
        }

        item(key = "quick_templates") {
            QuickTemplatesCard(
                templates = uiState.favoriteTemplates,
                resolveCategory = uiState::resolveCategory,
                onTemplateTap = { tpl ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onLogFavoriteTemplate(tpl)
                },
                onEditTemplate = { tpl -> editingTemplateId = tpl.id },
                onAddTemplate = { showAddTemplateDialog = true }
            )
        }

        item(key = "wallets_overview") {
            WalletsOverviewCard(
                walletBalances = uiState.walletBalances,
                onWalletClick = onWalletClick,
                onEditWallet = { editingWalletId = it.id },
                onAddWallet = { showAddWalletDialog = true },
                onTransferClick = onTransferClick
            )
        }

        if (uiState.pendingRecurringItems.isNotEmpty()) {
            item(key = "pending_recurring") {
                PendingRecurringCard(
                    pendingItems = uiState.pendingRecurringItems,
                    onLogItem = onLogRecurring,
                    onManageClick = onOpenBudget
                )
            }
        }

        item(key = "budget_quick") {
            BudgetQuickCard(
                uiState = uiState,
                onClick = onOpenBudget
            )
        }

        item(key = "six_month_trend") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = strings.sixMonthTrend,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SixMonthTrendChart(
                        points = uiState.sixMonthTrend,
                        selectedMonth = uiState.selectedMonth,
                        onMonthClick = onSelectMonth
                    )
                }
            }
        }

        item(key = "spending_breakdown") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = strings.spendingBreakdown,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    CategorySpendingBreakdown(
                        breakdowns = uiState.summary.categoryBreakdowns,
                        totalExpenseMinor = uiState.summary.totalExpenseMinor,
                        onCategoryClick = onCategoryClick
                    )
                }
            }
        }

        item(key = "recent_transactions") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(vertical = 12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.recentTransactions,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(onClick = onSeeAllTransactions) {
                            Text(strings.seeAll)
                        }
                    }

                    if (uiState.recentTransactions.isEmpty()) {
                        Text(
                            text = strings.recentEmptyHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    } else {
                        uiState.recentTransactions.forEachIndexed { index, tx ->
                            val fromWalletObj = uiState.walletByIdOrNull(tx.walletId)
                            val toWalletObj = uiState.walletByIdOrNull(tx.toWalletId ?: tx.walletId)
                            val fromName = fromWalletObj?.let { strings.localizeWallet(it) } ?: uiState.walletName(tx.walletId)
                            val toName = toWalletObj?.let { strings.localizeWallet(it) } ?: uiState.walletName(tx.toWalletId ?: tx.walletId)
                            val walletLabel = if (tx.type == TransactionType.TRANSFER) {
                                "$fromName → $toName"
                            } else {
                                fromName
                            }
                            TransactionRow(
                                transaction = tx,
                                categoryItem = uiState.resolveCategory(tx.categoryKey),
                                walletLabel = walletLabel,
                                showDate = true,
                                onClick = { onTransactionClick(tx) }
                            )
                            if (index < uiState.recentTransactions.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddWalletDialog) {
        EditWalletDialog(
            initialWallet = null,
            onDismiss = { showAddWalletDialog = false },
            onSave = { id, name, iconKey, color ->
                onSaveWallet(id, name, iconKey, color)
                showAddWalletDialog = false
            }
        )
    }

    editingWallet?.let { wallet ->
        EditWalletDialog(
            initialWallet = wallet,
            onDismiss = { editingWalletId = null },
            onSave = { id, name, iconKey, color ->
                onSaveWallet(id, name, iconKey, color)
                editingWalletId = null
            },
            onDelete = { id ->
                onDeleteWallet(id)
                editingWalletId = null
            }
        )
    }

    if (showAddTemplateDialog) {
        FavoriteTemplateDialog(
            initialTemplate = null,
            allCategories = uiState.allCategories,
            wallets = uiState.wallets,
            onDismiss = { showAddTemplateDialog = false },
            onSave = { tpl ->
                onSaveFavoriteTemplate(tpl)
                showAddTemplateDialog = false
            }
        )
    }

    editingTemplate?.let { tpl ->
        FavoriteTemplateDialog(
            initialTemplate = tpl,
            allCategories = uiState.allCategories,
            wallets = uiState.wallets,
            onDismiss = { editingTemplateId = null },
            onSave = { updated ->
                onSaveFavoriteTemplate(updated)
                editingTemplateId = null
            },
            onDelete = { id ->
                onDeleteFavoriteTemplate(id)
                editingTemplateId = null
            }
        )
    }
}

@Composable
private fun QuickTemplatesCard(
    templates: List<FavoriteTemplate>,
    resolveCategory: (String) -> CategoryItem,
    onTemplateTap: (FavoriteTemplate) -> Unit,
    onEditTemplate: (FavoriteTemplate) -> Unit,
    onAddTemplate: () -> Unit
) {
    val strings = LocalAppStrings.current
    val currency = LocalCurrencyCode.current
    val masked = LocalHideBalances.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.quickTemplatesTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = onAddTemplate) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(strings.add)
                }
            }

            if (templates.isEmpty()) {
                Text(
                    text = strings.quickTemplatesEmptyHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(templates, key = { "tpl_${it.id}" }) { tpl ->
                        val cat = resolveCategory(tpl.categoryKey)
                        val accent = if (tpl.type == TransactionType.INCOME) IncomeGreen else cat.composeColor()
                        OutlinedCard(
                            onClick = { onTemplateTap(tpl) },
                            modifier = Modifier.width(146.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = cat.icon(),
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = strings.edit,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { onEditTemplate(tpl) }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = tpl.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = MoneyFormatter.format(
                                        if (tpl.type == TransactionType.EXPENSE) -tpl.amountMinorUnits else tpl.amountMinorUnits,
                                        showPlusSign = tpl.type == TransactionType.INCOME,
                                        currencyCode = currency,
                                        masked = masked
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (tpl.type == TransactionType.INCOME) IncomeGreen else ExpenseRed,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletsOverviewCard(
    walletBalances: List<WalletBalance>,
    onWalletClick: (Wallet) -> Unit,
    onEditWallet: (Wallet) -> Unit,
    onAddWallet: () -> Unit,
    onTransferClick: () -> Unit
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
            modifier = Modifier.padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.wallets,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (walletBalances.size >= 2) {
                        TextButton(onClick = onTransferClick) {
                            Icon(
                                imageVector = AppIcons.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.transfer)
                        }
                    }
                    TextButton(onClick = onAddWallet) {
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

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = walletBalances,
                    key = { it.wallet.id }
                ) { wb ->
                    val wColor = wb.wallet.composeColor()
                    OutlinedCard(
                        onClick = { onWalletClick(wb.wallet) },
                        modifier = Modifier.width(152.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(wColor.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = wb.wallet.icon(),
                                        contentDescription = wb.wallet.name,
                                        tint = wColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = strings.edit,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onEditWallet(wb.wallet) }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }

                            Text(
                                text = strings.localizeWallet(wb.wallet),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = MoneyFormatter.format(wb.balanceMinorUnits, currencyCode = currency, masked = masked),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (wb.balanceMinorUnits < 0L) ExpenseRed else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingRecurringCard(
    pendingItems: List<RecurringItem>,
    onLogItem: (RecurringItem) -> Unit,
    onManageClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val currency = LocalCurrencyCode.current
    val masked = LocalHideBalances.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        )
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
                        text = "${strings.recurringDue} (${pendingItems.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(onClick = onManageClick) {
                    Text(strings.manage)
                }
            }

            pendingItems.take(3).forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${strings.localizeType(item.type)} • ${MoneyFormatter.format(item.amountMinorUnits, currencyCode = currency, masked = masked)} • ${strings.dayPrefix} ${item.dayOfMonth}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = { onLogItem(item) },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        Text(strings.log)
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceSummaryCard(
    selectedMonth: YearMonth,
    netBalanceMinor: Long,
    allTimeNetBalanceMinor: Long,
    totalIncomeMinor: Long,
    totalExpenseMinor: Long,
    monthComparison: MonthComparison?
) {
    val strings = LocalAppStrings.current
    val currency = LocalCurrencyCode.current
    val masked = LocalHideBalances.current
    val shortMonthFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("MMM", strings.locale)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(HeroGradientStart, HeroGradientEnd)
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .align(Alignment.TopEnd)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.07f))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.currentNetBalance,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = MoneyFormatter.format(netBalanceMinor, currencyCode = currency, masked = masked),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "${strings.allTimeBalancePrefix} ${MoneyFormatter.format(allTimeNetBalanceMinor, currencyCode = currency, masked = masked)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.ArrowDownward,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.height(16.dp)
                                )
                                Text(
                                    text = strings.income,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Text(
                                text = MoneyFormatter.format(totalIncomeMinor, currencyCode = currency, masked = masked),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.ArrowUpward,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.height(16.dp)
                                )
                                Text(
                                    text = strings.expenses,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Text(
                                text = MoneyFormatter.format(totalExpenseMinor, currencyCode = currency, masked = masked),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                if (monthComparison != null) {
                    val prevMonthName = selectedMonth.minusMonths(1).format(shortMonthFormatter)
                    val comparisonText = when {
                        monthComparison.isSpendingLower ->
                            "↓ ${monthComparison.percentChange}% ${strings.lessSpentThan} $prevMonthName"
                        monthComparison.isSpendingHigher ->
                            "↑ ${monthComparison.percentChange}% ${strings.moreSpentThan} $prevMonthName"
                        else ->
                            "${strings.sameSpendingAs} $prevMonthName"
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = comparisonText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionsRow(
    showTransfer: Boolean,
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onTransfer: () -> Unit
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickActionPill(
            label = strings.expense,
            icon = AppIcons.ArrowUpward,
            accentColor = ExpenseRed,
            onClick = onAddExpense,
            modifier = Modifier.weight(1f)
        )
        QuickActionPill(
            label = strings.income,
            icon = AppIcons.ArrowDownward,
            accentColor = IncomeGreen,
            onClick = onAddIncome,
            modifier = Modifier.weight(1f)
        )
        if (showTransfer) {
            QuickActionPill(
                label = strings.transfer,
                icon = AppIcons.SwapHoriz,
                accentColor = MaterialTheme.colorScheme.primary,
                onClick = onTransfer,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BudgetQuickCard(
    uiState: FinanceUiState,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val currency = LocalCurrencyCode.current
    val masked = LocalHideBalances.current
    val budget = uiState.overallBudget
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.monthlyBudget,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (budget.status != BudgetStatus.UNSET) {
                    Text(
                        text = "${budget.percentUsed}${strings.percentUsedSuffix}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = budget.status.statusColor()
                    )
                } else {
                    Text(
                        text = strings.setLimit,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (budget.status == BudgetStatus.UNSET) {
                Text(
                    text = strings.budgetUnsetHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val progress = (budget.spentMinorUnits.toFloat() / budget.limitMinorUnits.toFloat())
                    .coerceIn(0f, 1f)
                val animatedProgress by animateFloatAsState(
                    targetValue = progress,
                    animationSpec = tween(durationMillis = 400),
                    label = "dashboard_budget_progress"
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = budget.status.statusColor(),
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${strings.spentPrefix} ${MoneyFormatter.format(budget.spentMinorUnits, currencyCode = currency, masked = masked)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ExpenseRed
                    )
                    Text(
                        text = "${strings.limitPrefix} ${MoneyFormatter.format(budget.limitMinorUnits, currencyCode = currency, masked = masked)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = IncomeGreen
                    )
                }
            }
        }
    }
}

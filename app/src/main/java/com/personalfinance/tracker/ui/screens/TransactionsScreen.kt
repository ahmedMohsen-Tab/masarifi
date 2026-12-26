package com.personalfinance.tracker.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.util.MoneyFormatter
import com.personalfinance.tracker.ui.components.MonthlySpendingCalendar
import com.personalfinance.tracker.ui.components.TransactionRow
import com.personalfinance.tracker.ui.i18n.LocalAppStrings
import com.personalfinance.tracker.ui.i18n.LocalCurrencyCode
import com.personalfinance.tracker.ui.i18n.LocalHideBalances
import com.personalfinance.tracker.ui.theme.ExpenseRed
import com.personalfinance.tracker.ui.viewmodel.DateTransactionGroup
import com.personalfinance.tracker.ui.viewmodel.FinanceUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    uiState: FinanceUiState,
    onSearchQueryChange: (String) -> Unit,
    onTypeFilterChange: (TransactionType?) -> Unit,
    onCategoryFilterChange: (String?) -> Unit,
    onWalletFilterChange: (Long?) -> Unit,
    onTagFilterChange: (String?) -> Unit,
    onClearFilters: () -> Unit,
    onTransactionClick: (Transaction) -> Unit,
    onDeleteTransaction: (Transaction) -> Unit,
    onDuplicateTransaction: (Transaction) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState()
) {
    val strings = LocalAppStrings.current
    val grouped = uiState.groupedFilteredTransactions
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    var showCalendarView by rememberSaveable { mutableStateOf(false) }
    var selectedCalendarEpochDay by rememberSaveable(uiState.selectedMonth.toString()) {
        val defaultDate = if (uiState.today.year == uiState.selectedMonth.year &&
            uiState.today.month == uiState.selectedMonth.month
        ) {
            uiState.today
        } else {
            uiState.selectedMonth.atDay(1)
        }
        mutableLongStateOf(defaultDate.toEpochDay())
    }
    val selectedCalendarDate = LocalDate.ofEpochDay(selectedCalendarEpochDay)

    val extraFilterCount = (if (uiState.walletFilterId != null) 1 else 0) +
        (if (uiState.categoryFilterKey != null) 1 else 0) +
        (if (uiState.tagFilter != null) 1 else 0)
    val hasAnyFilter = uiState.searchQuery.isNotBlank() ||
        uiState.typeFilter != null ||
        extraFilterCount > 0

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !showCalendarView,
                    onClick = { showCalendarView = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text(strings.historyListTab)
                }
                SegmentedButton(
                    selected = showCalendarView,
                    onClick = { showCalendarView = true },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text(strings.historyCalendarTab)
                }
            }

            if (!showCalendarView) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(strings.searchPlaceholder) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null
                    )
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Clear search"
                            )
                        }
                    }
                },
                singleLine = true
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "toggle_more_filters") {
                    val filterLabel = buildString {
                        append(strings.filtersLabel)
                        if (extraFilterCount > 0) append(" ($extraFilterCount)")
                        append(if (filtersExpanded) " ▲" else " ▼")
                    }
                    FilterChip(
                        selected = filtersExpanded || extraFilterCount > 0,
                        onClick = { filtersExpanded = !filtersExpanded },
                        label = { Text(filterLabel) }
                    )
                }
                item(key = "type_all") {
                    FilterChip(
                        selected = uiState.typeFilter == null,
                        onClick = { onTypeFilterChange(null) },
                        label = { Text(strings.all) }
                    )
                }
                items(TransactionType.entries, key = { it.name }) { type ->
                    FilterChip(
                        selected = uiState.typeFilter == type,
                        onClick = {
                            val next = if (uiState.typeFilter == type) null else type
                            onTypeFilterChange(next)
                        },
                        label = { Text(strings.localizeType(type)) }
                    )
                }
                if (hasAnyFilter) {
                    item(key = "clear_all_inline") {
                        AssistChip(
                            onClick = onClearFilters,
                            label = { Text(strings.clear) }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = filtersExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (uiState.wallets.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = uiState.walletFilterId == null,
                                    onClick = { onWalletFilterChange(null) },
                                    label = { Text(strings.allWallets) }
                                )
                            }
                            items(uiState.wallets, key = { it.id }) { wallet ->
                                FilterChip(
                                    selected = uiState.walletFilterId == wallet.id,
                                    onClick = {
                                        val next = if (uiState.walletFilterId == wallet.id) null else wallet.id
                                        onWalletFilterChange(next)
                                    },
                                    label = { Text(strings.localizeWallet(wallet)) }
                                )
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = uiState.categoryFilterKey == null,
                                onClick = { onCategoryFilterChange(null) },
                                label = { Text(strings.allCategories) }
                            )
                        }
                        items(uiState.allCategories, key = { it.key }) { cat ->
                            FilterChip(
                                selected = uiState.categoryFilterKey == cat.key,
                                onClick = {
                                    val next = if (uiState.categoryFilterKey == cat.key) null else cat.key
                                    onCategoryFilterChange(next)
                                },
                                label = { Text(strings.localizeCategory(cat)) }
                            )
                        }
                    }

                    if (uiState.availableTags.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = uiState.tagFilter == null,
                                    onClick = { onTagFilterChange(null) },
                                    label = { Text(strings.allTags) }
                                )
                            }
                            items(uiState.availableTags, key = { "tag_$it" }) { tag ->
                                FilterChip(
                                    selected = uiState.tagFilter == tag,
                                    onClick = {
                                        val next = if (uiState.tagFilter == tag) null else tag
                                        onTagFilterChange(next)
                                    },
                                    label = { Text("#$tag") }
                                )
                            }
                        }
                    }
                }
            }
            }
        }

        if (showCalendarView) {
            val dayTransactions = remember(uiState.monthlyTransactions, selectedCalendarDate) {
                uiState.monthlyTransactions.filter { it.date == selectedCalendarDate }
            }
            val dayNet = remember(dayTransactions) {
                dayTransactions.sumOf { tx ->
                    when (tx.type) {
                        TransactionType.INCOME -> tx.amountMinorUnits
                        TransactionType.EXPENSE -> -tx.amountMinorUnits
                        TransactionType.TRANSFER -> 0L
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "monthly_calendar_grid") {
                    MonthlySpendingCalendar(
                        selectedMonth = uiState.selectedMonth,
                        monthlyTransactions = uiState.monthlyTransactions,
                        selectedDate = selectedCalendarDate,
                        today = uiState.today,
                        onSelectDate = { date -> selectedCalendarEpochDay = date.toEpochDay() }
                    )
                }

                if (dayTransactions.isEmpty()) {
                    item(key = "calendar_day_empty") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Text(
                                text = strings.noTransactionsOnDay,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    item(key = "calendar_day_group") {
                        DateGroupCard(
                            group = DateTransactionGroup(
                                date = selectedCalendarDate,
                                dailyNetMinor = dayNet,
                                transactions = dayTransactions
                            ),
                            uiState = uiState,
                            onTransactionClick = onTransactionClick,
                            onDeleteTransaction = onDeleteTransaction,
                            onDuplicateTransaction = onDuplicateTransaction
                        )
                    }
                }
            }
        } else if (grouped.isEmpty()) {
            val hasActiveFilters = uiState.searchQuery.isNotBlank() ||
                uiState.typeFilter != null ||
                uiState.categoryFilterKey != null ||
                uiState.walletFilterId != null ||
                uiState.tagFilter != null

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = strings.noMatchingTransactions,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (hasActiveFilters) {
                        strings.noMatchingFiltersHint
                    } else {
                        strings.noMatchingEmptyHint
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
                if (hasActiveFilters) {
                    OutlinedButton(
                        onClick = onClearFilters,
                        modifier = Modifier.padding(top = 14.dp)
                    ) {
                        Text(strings.clearFilters)
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 10.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "swipe_hint") {
                    Text(
                        text = strings.swipeTip,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                items(
                    items = grouped,
                    key = { "group_${it.date.toEpochDay()}" }
                ) { group ->
                    DateGroupCard(
                        group = group,
                        uiState = uiState,
                        onTransactionClick = onTransactionClick,
                        onDeleteTransaction = onDeleteTransaction,
                        onDuplicateTransaction = onDuplicateTransaction
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateGroupCard(
    group: DateTransactionGroup,
    uiState: FinanceUiState,
    onTransactionClick: (Transaction) -> Unit,
    onDeleteTransaction: (Transaction) -> Unit,
    onDuplicateTransaction: (Transaction) -> Unit
) {
    val strings = LocalAppStrings.current
    val currency = LocalCurrencyCode.current
    val masked = LocalHideBalances.current
    val haptic = LocalHapticFeedback.current
    val dateFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", strings.locale)
    }
    val dateHeaderText = when (group.date) {
        uiState.today -> strings.today
        uiState.today.minusDays(1) -> strings.yesterday
        else -> group.date.format(dateFormatter)
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = dateHeaderText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = MoneyFormatter.format(group.dailyNetMinor, showPlusSign = true, currencyCode = currency, masked = masked),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column {
                group.transactions.forEachIndexed { index, tx ->
                    val fromWalletObj = uiState.walletByIdOrNull(tx.walletId)
                    val toWalletObj = uiState.walletByIdOrNull(tx.toWalletId ?: tx.walletId)
                    val fromName = fromWalletObj?.let { strings.localizeWallet(it) } ?: uiState.walletName(tx.walletId)
                    val toName = toWalletObj?.let { strings.localizeWallet(it) } ?: uiState.walletName(tx.toWalletId ?: tx.walletId)
                    val walletLabel = if (tx.type == TransactionType.TRANSFER) {
                        "$fromName → $toName"
                    } else {
                        fromName
                    }

                    key(tx.id) {
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDeleteTransaction(tx)
                                    true
                                } else {
                                    false
                                }
                            }
                        )

                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromStartToEnd = false,
                            enableDismissFromEndToStart = true,
                            backgroundContent = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(ExpenseRed)
                                        .padding(horizontal = 20.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete transaction",
                                        tint = Color.White
                                    )
                                }
                            }
                        ) {
                            Box(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                                TransactionRow(
                                    transaction = tx,
                                    categoryItem = uiState.resolveCategory(tx.categoryKey),
                                    walletLabel = walletLabel,
                                    showDate = false,
                                    onClick = { onTransactionClick(tx) },
                                    onDuplicate = { onDuplicateTransaction(tx) }
                                )
                            }
                        }
                    }

                    if (index < group.transactions.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }
        }
    }
}

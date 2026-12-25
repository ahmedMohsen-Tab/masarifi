package com.personalfinance.tracker.ui.screens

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
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.util.MoneyFormatter
import com.personalfinance.tracker.ui.components.TransactionRow
import com.personalfinance.tracker.ui.theme.ExpenseRed
import com.personalfinance.tracker.ui.viewmodel.DateTransactionGroup
import com.personalfinance.tracker.ui.viewmodel.FinanceUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val GROUP_DATE_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH)

@Composable
fun TransactionsScreen(
    uiState: FinanceUiState,
    onSearchQueryChange: (String) -> Unit,
    onTypeFilterChange: (TransactionType?) -> Unit,
    onCategoryFilterChange: (String?) -> Unit,
    onWalletFilterChange: (Long?) -> Unit,
    onClearFilters: () -> Unit,
    onTransactionClick: (Transaction) -> Unit,
    onDeleteTransaction: (Transaction) -> Unit,
    onDuplicateTransaction: (Transaction) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState()
) {
    val grouped = uiState.groupedFilteredTransactions

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search note, category, or wallet...") },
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
                item {
                    FilterChip(
                        selected = uiState.typeFilter == null,
                        onClick = { onTypeFilterChange(null) },
                        label = { Text("All") }
                    )
                }
                items(TransactionType.entries) { type ->
                    FilterChip(
                        selected = uiState.typeFilter == type,
                        onClick = {
                            val next = if (uiState.typeFilter == type) null else type
                            onTypeFilterChange(next)
                        },
                        label = { Text(type.label) }
                    )
                }
            }

            if (uiState.wallets.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = uiState.walletFilterId == null,
                            onClick = { onWalletFilterChange(null) },
                            label = { Text("All Wallets") }
                        )
                    }
                    items(uiState.wallets, key = { it.id }) { wallet ->
                        FilterChip(
                            selected = uiState.walletFilterId == wallet.id,
                            onClick = {
                                val next = if (uiState.walletFilterId == wallet.id) null else wallet.id
                                onWalletFilterChange(next)
                            },
                            label = { Text(wallet.name) }
                        )
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = uiState.categoryFilterKey == null,
                        onClick = { onCategoryFilterChange(null) },
                        label = { Text("All Categories") }
                    )
                }
                items(uiState.allCategories, key = { it.key }) { cat ->
                    FilterChip(
                        selected = uiState.categoryFilterKey == cat.key,
                        onClick = {
                            val next = if (uiState.categoryFilterKey == cat.key) null else cat.key
                            onCategoryFilterChange(next)
                        },
                        label = { Text(cat.displayName) }
                    )
                }
            }
        }

        if (grouped.isEmpty()) {
            val hasActiveFilters = uiState.searchQuery.isNotBlank() ||
                uiState.typeFilter != null ||
                uiState.categoryFilterKey != null ||
                uiState.walletFilterId != null

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "No matching transactions",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (hasActiveFilters) {
                        "No transactions match your current search or filter."
                    } else {
                        "Try switching months or tap + to add a transaction."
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
                        Text("Clear filters")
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
                        text = "Tip: Swipe a row left to delete, or tap copy to duplicate for today.",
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
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatGroupDate(group.date, uiState.today),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = MoneyFormatter.format(group.dailyNetMinor, showPlusSign = true),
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
                    val walletLabel = if (tx.type == TransactionType.TRANSFER) {
                        "${uiState.walletName(tx.walletId)} → ${uiState.walletName(tx.toWalletId ?: tx.walletId)}"
                    } else {
                        uiState.walletName(tx.walletId)
                    }

                    key(tx.id) {
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart) {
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

private fun formatGroupDate(date: LocalDate, today: LocalDate): String {
    return when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(GROUP_DATE_FORMATTER)
    }
}

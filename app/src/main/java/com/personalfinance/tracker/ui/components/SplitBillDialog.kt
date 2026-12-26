package com.personalfinance.tracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.SplitBillBreakdown
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.model.Wallet
import com.personalfinance.tracker.domain.util.FinanceCalculator
import com.personalfinance.tracker.domain.util.MoneyFormatter
import com.personalfinance.tracker.ui.i18n.LocalAppStrings
import com.personalfinance.tracker.ui.i18n.LocalCurrencyCode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SplitBillDialog(
    wallets: List<Wallet>,
    categories: List<CategoryItem>,
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        breakdown: SplitBillBreakdown,
        categoryKey: String,
        walletId: Long,
        iPaidFullBill: Boolean
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val currency = LocalCurrencyCode.current
    val expenseCategories = categories.filter { it.matchesType(TransactionType.EXPENSE) }
    val defaultWalletId = wallets.firstOrNull()?.id ?: Wallet.DEFAULT_WALLET_ID

    var titleText by rememberSaveable { mutableStateOf("") }
    var totalText by rememberSaveable { mutableStateOf("") }
    var friendInput by rememberSaveable { mutableStateOf("") }
    var friendsSerialized by rememberSaveable { mutableStateOf("") }
    var includeSelf by rememberSaveable { mutableStateOf(true) }
    var iPaidFullBill by rememberSaveable { mutableStateOf(true) }
    var selectedCategoryKey by rememberSaveable {
        mutableStateOf(expenseCategories.firstOrNull()?.key ?: Category.FOOD.name)
    }
    var selectedWalletId by rememberSaveable { mutableLongStateOf(defaultWalletId) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    val friends = friendsSerialized
        .split('\n')
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    val parsedTotalMinor = MoneyFormatter.parseToMinorUnits(totalText) ?: 0L
    val previewBreakdown = if (parsedTotalMinor > 0L && (includeSelf || friends.isNotEmpty())) {
        FinanceCalculator.calculateEqualSplit(
            totalMinorUnits = parsedTotalMinor,
            friendNames = friends,
            includeSelf = includeSelf
        )
    } else {
        null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.splitBillTitle,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { if (it.length <= 60) titleText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(strings.noteOptional) },
                    placeholder = { Text(strings.billTitleHint) },
                    singleLine = true
                )

                OutlinedTextField(
                    value = totalText,
                    onValueChange = { raw ->
                        totalText = MoneyFormatter.sanitizeAmountInput(raw)
                        errorMessage = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(strings.totalBillLabel) },
                    prefix = { Text("$currency ", fontWeight = FontWeight.SemiBold) },
                    placeholder = { Text("0.00") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = friendInput,
                        onValueChange = { if (it.length <= 32) friendInput = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text(strings.addFriendHint) },
                        singleLine = true
                    )
                    FilledTonalButton(
                        onClick = {
                            val trimmed = friendInput.trim()
                            if (trimmed.isNotEmpty()) {
                                val next = (friends + trimmed).distinctBy { it.lowercase() }
                                friendsSerialized = next.joinToString("\n")
                                friendInput = ""
                                errorMessage = null
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (friends.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        friends.forEach { friend ->
                            InputChip(
                                selected = true,
                                onClick = {
                                    friendsSerialized = friends
                                        .filterNot { it == friend }
                                        .joinToString("\n")
                                },
                                label = { Text(friend) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = strings.remove,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = includeSelf,
                        onCheckedChange = {
                            includeSelf = it
                            errorMessage = null
                        }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.includeMyself,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = iPaidFullBill,
                        onCheckedChange = {
                            iPaidFullBill = it
                            errorMessage = null
                        }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (iPaidFullBill) strings.iPaidFullBill else strings.onlyLogMyShare,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                if (wallets.isNotEmpty()) {
                    Text(
                        text = strings.wallet,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        wallets.forEach { wallet ->
                            FilterChip(
                                selected = selectedWalletId == wallet.id,
                                onClick = { selectedWalletId = wallet.id },
                                label = { Text(strings.localizeWallet(wallet)) }
                            )
                        }
                    }
                }

                if (expenseCategories.isNotEmpty()) {
                    Text(
                        text = strings.category,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        expenseCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategoryKey == cat.key,
                                onClick = { selectedCategoryKey = cat.key },
                                label = { Text(strings.localizeCategory(cat)) }
                            )
                        }
                    }
                }

                if (previewBreakdown != null) {
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (includeSelf) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = strings.yourShareLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = MoneyFormatter.format(
                                            previewBreakdown.myShareMinorUnits,
                                            currencyCode = currency
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (previewBreakdown.friendShares.isNotEmpty()) {
                                if (includeSelf) HorizontalDivider()
                                previewBreakdown.friendShares.forEach { share ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${share.personName} (${strings.eachFriendOwes})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = MoneyFormatter.format(
                                                share.amountMinorUnits,
                                                currencyCode = currency
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val totalMinor = MoneyFormatter.parseToMinorUnits(totalText)
                    if (totalMinor == null || totalMinor <= 0L) {
                        errorMessage = strings.invalidAmountError
                        return@Button
                    }
                    if (!includeSelf && friends.isEmpty()) {
                        errorMessage = strings.addAtLeastOneParticipantError
                        return@Button
                    }
                    if (iPaidFullBill && friends.isEmpty()) {
                        errorMessage = strings.addAtLeastOneFriendError
                        return@Button
                    }
                    val finalBreakdown = FinanceCalculator.calculateEqualSplit(
                        totalMinorUnits = totalMinor,
                        friendNames = friends,
                        includeSelf = includeSelf
                    )
                    if (finalBreakdown == null) {
                        errorMessage = strings.addAtLeastOneParticipantError
                        return@Button
                    }
                    onConfirm(
                        titleText.trim().ifEmpty { strings.splitBillTitle },
                        finalBreakdown,
                        selectedCategoryKey,
                        selectedWalletId,
                        iPaidFullBill
                    )
                }
            ) {
                Text(strings.logSplitButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

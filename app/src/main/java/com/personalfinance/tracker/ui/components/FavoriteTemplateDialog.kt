package com.personalfinance.tracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.FavoriteTemplate
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.model.Wallet
import com.personalfinance.tracker.domain.util.MoneyFormatter
import com.personalfinance.tracker.domain.util.TagCodec
import com.personalfinance.tracker.ui.i18n.LocalAppStrings
import com.personalfinance.tracker.ui.i18n.LocalCurrencyCode

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FavoriteTemplateDialog(
    initialTemplate: FavoriteTemplate?,
    allCategories: List<CategoryItem>,
    wallets: List<Wallet>,
    onDismiss: () -> Unit,
    onSave: (FavoriteTemplate) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val currency = LocalCurrencyCode.current
    val isEditing = initialTemplate != null
    val defaultWalletId = wallets.firstOrNull()?.id ?: Wallet.DEFAULT_WALLET_ID

    var titleText by rememberSaveable { mutableStateOf(initialTemplate?.title ?: "") }
    var typeName by rememberSaveable {
        mutableStateOf((initialTemplate?.type ?: TransactionType.EXPENSE).name)
    }
    var amountText by rememberSaveable {
        mutableStateOf(
            initialTemplate?.let { MoneyFormatter.formatPlainDecimal(it.amountMinorUnits) } ?: ""
        )
    }
    var categoryKey by rememberSaveable {
        mutableStateOf(initialTemplate?.categoryKey ?: Category.FOOD.name)
    }
    var walletId by rememberSaveable {
        mutableLongStateOf(initialTemplate?.walletId ?: defaultWalletId)
    }
    var tagsCsv by rememberSaveable {
        mutableStateOf(TagCodec.encode(initialTemplate?.tags ?: emptyList()))
    }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    val selectedType = TransactionType.fromNameOrDefault(typeName).let {
        if (it == TransactionType.TRANSFER) TransactionType.EXPENSE else it
    }
    val categories = allCategories.filter { it.matchesType(selectedType) }
    val selectedTags = TagCodec.decode(tagsCsv)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEditing) strings.editTemplateTitle else strings.newTemplateTitle,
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
                val types = listOf(TransactionType.EXPENSE, TransactionType.INCOME)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    types.forEachIndexed { idx, t ->
                        SegmentedButton(
                            selected = selectedType == t,
                            onClick = {
                                typeName = t.name
                                val allowed = allCategories.filter { it.matchesType(t) }
                                if (allowed.none { it.key == categoryKey }) {
                                    categoryKey = allowed.firstOrNull()?.key ?: Category.defaultForType(t).name
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = types.size)
                        ) {
                            Text(strings.localizeType(t))
                        }
                    }
                }

                OutlinedTextField(
                    value = titleText,
                    onValueChange = {
                        if (it.length <= 40) titleText = it
                        errorMessage = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(strings.templateNameHint) },
                    singleLine = true
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = MoneyFormatter.sanitizeAmountInput(it)
                        errorMessage = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(strings.amount) },
                    prefix = { Text("$currency ", fontWeight = FontWeight.SemiBold) },
                    placeholder = { Text("0.00") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )

                if (categories.isNotEmpty()) {
                    Text(
                        text = strings.category,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = categoryKey == cat.key,
                                onClick = { categoryKey = cat.key },
                                label = { Text(strings.localizeCategory(cat)) }
                            )
                        }
                    }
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
                        wallets.forEach { w ->
                            FilterChip(
                                selected = walletId == w.id,
                                onClick = { walletId = w.id },
                                label = { Text(strings.localizeWallet(w)) }
                            )
                        }
                    }
                }

                Text(
                    text = strings.tagsLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    (TagCodec.SUGGESTED_TAGS + selectedTags).distinct().forEach { tag ->
                        val active = tag in selectedTags
                        FilterChip(
                            selected = active,
                            onClick = {
                                val next = if (active) selectedTags - tag else selectedTags + tag
                                tagsCsv = TagCodec.encode(next)
                            },
                            label = { Text("#$tag") }
                        )
                    }
                }

                errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (isEditing && onDelete != null) {
                    TextButton(
                        onClick = { onDelete(initialTemplate!!.id) },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text(strings.delete)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedTitle = titleText.trim()
                    val minor = MoneyFormatter.parseToMinorUnits(amountText)
                    if (trimmedTitle.isEmpty()) {
                        errorMessage = strings.templateNameHint
                        return@Button
                    }
                    if (minor == null || minor <= 0L) {
                        errorMessage = strings.invalidAmountError
                        return@Button
                    }
                    onSave(
                        FavoriteTemplate(
                            id = initialTemplate?.id ?: 0L,
                            title = trimmedTitle,
                            type = selectedType,
                            amountMinorUnits = minor,
                            categoryKey = categoryKey,
                            walletId = walletId,
                            note = trimmedTitle,
                            tags = selectedTags
                        )
                    )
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

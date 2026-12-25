package com.personalfinance.tracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.util.MoneyFormatter
import com.personalfinance.tracker.ui.theme.ExpenseRed
import com.personalfinance.tracker.ui.theme.IncomeGreen
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SHORT_DATE_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)

@Composable
fun TransactionRow(
    transaction: Transaction,
    categoryItem: CategoryItem,
    walletLabel: String,
    showDate: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDuplicate: (() -> Unit)? = null
) {
    val effectiveCategory = if (transaction.type == TransactionType.TRANSFER) {
        CategoryItem.TRANSFER_CATEGORY
    } else {
        categoryItem
    }
    val categoryColor = effectiveCategory.composeColor()

    val amountColor = when (transaction.type) {
        TransactionType.INCOME -> IncomeGreen
        TransactionType.EXPENSE -> ExpenseRed
        TransactionType.TRANSFER -> MaterialTheme.colorScheme.primary
    }
    val signedAmount = when (transaction.type) {
        TransactionType.INCOME -> MoneyFormatter.format(transaction.amountMinorUnits, showPlusSign = true)
        TransactionType.EXPENSE -> MoneyFormatter.format(-transaction.amountMinorUnits)
        TransactionType.TRANSFER -> MoneyFormatter.format(transaction.amountMinorUnits)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(categoryColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = effectiveCategory.icon(),
                contentDescription = effectiveCategory.displayName,
                tint = categoryColor,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (transaction.type == TransactionType.TRANSFER) {
                    walletLabel
                } else {
                    effectiveCategory.displayName
                },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitleParts = buildList {
                if (transaction.note.isNotBlank()) add(transaction.note)
                if (transaction.type != TransactionType.TRANSFER && walletLabel.isNotBlank()) {
                    add(walletLabel)
                }
                if (showDate) add(transaction.date.format(SHORT_DATE_FORMATTER))
            }
            if (subtitleParts.isNotEmpty()) {
                Text(
                    text = subtitleParts.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = signedAmount,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = amountColor,
            maxLines = 1
        )

        if (onDuplicate != null) {
            IconButton(
                onClick = onDuplicate,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Copy,
                    contentDescription = "Duplicate transaction",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

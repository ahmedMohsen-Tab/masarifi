package com.personalfinance.tracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.util.MoneyFormatter
import com.personalfinance.tracker.ui.i18n.LocalAppStrings
import com.personalfinance.tracker.ui.i18n.LocalHideBalances
import com.personalfinance.tracker.ui.theme.BudgetWarningAmber
import com.personalfinance.tracker.ui.theme.ExpenseRed
import com.personalfinance.tracker.ui.theme.IncomeGreen
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle

@Composable
fun MonthlySpendingCalendar(
    selectedMonth: YearMonth,
    monthlyTransactions: List<Transaction>,
    selectedDate: LocalDate,
    today: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val masked = LocalHideBalances.current

    val (expenseByDay, incomeByDay, maxDayExpense) = remember(monthlyTransactions) {
        val expMap = HashMap<Int, Long>()
        val incMap = HashMap<Int, Long>()
        for (tx in monthlyTransactions) {
            val day = tx.date.dayOfMonth
            when (tx.type) {
                TransactionType.EXPENSE -> expMap[day] = (expMap[day] ?: 0L) + tx.amountMinorUnits
                TransactionType.INCOME -> incMap[day] = (incMap[day] ?: 0L) + tx.amountMinorUnits
                TransactionType.TRANSFER -> Unit
            }
        }
        val maxExp = expMap.values.maxOrNull()?.coerceAtLeast(1L) ?: 1L
        Triple(expMap, incMap, maxExp)
    }

    val weekdayHeaders = remember(strings.locale) {
        val days = listOf(
            DayOfWeek.SUNDAY,
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY
        )
        days.map { it.getDisplayName(TextStyle.NARROW, strings.locale) }
    }

    val firstDayOfMonth = selectedMonth.atDay(1)
    // Sunday = 0, Monday = 1, ..., Saturday = 6
    val leadingBlanks = firstDayOfMonth.dayOfWeek.value % 7
    val daysInMonth = selectedMonth.lengthOfMonth()
    val totalCells = leadingBlanks + daysInMonth
    val rowCount = (totalCells + 6) / 7

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdayHeaders.forEach { header ->
                    Text(
                        text = header,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            for (row in 0 until rowCount) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (col in 0..6) {
                        val cellIndex = row * 7 + col
                        val dayNum = cellIndex - leadingBlanks + 1
                        if (dayNum < 1 || dayNum > daysInMonth) {
                            Spacer(modifier = Modifier.weight(1f))
                        } else {
                            val cellDate = selectedMonth.atDay(dayNum)
                            val expMinor = expenseByDay[dayNum] ?: 0L
                            val incMinor = incomeByDay[dayNum] ?: 0L
                            val isSelected = cellDate == selectedDate
                            val isToday = cellDate == today

                            val heatColor = when {
                                expMinor <= 0L && incMinor > 0L -> IncomeGreen.copy(alpha = 0.14f)
                                expMinor <= 0L -> Color.Transparent
                                expMinor * 100L / maxDayExpense >= 65L -> ExpenseRed.copy(alpha = 0.24f)
                                expMinor * 100L / maxDayExpense >= 25L -> BudgetWarningAmber.copy(alpha = 0.20f)
                                else -> ExpenseRed.copy(alpha = 0.10f)
                            }

                            val borderColor = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                else -> Color.Transparent
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                        } else {
                                            heatColor
                                        }
                                    )
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = borderColor,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onSelectDate(cellDate) }
                                    .padding(vertical = 4.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )

                                if (expMinor > 0L) {
                                    Text(
                                        text = if (masked) "••" else compactMajorLabel(expMinor),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ExpenseRed,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else if (incMinor > 0L) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(IncomeGreen)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun compactMajorLabel(minorUnits: Long): String {
    val major = minorUnits / MoneyFormatter.MINOR_UNITS_PER_MAJOR
    return when {
        major >= 1_000_000L -> "${major / 1_000_000L}M"
        major >= 10_000L -> "${major / 1_000L}k"
        major >= 1_000L -> {
            val tenths = (major % 1_000L) / 100L
            if (tenths == 0L) "${major / 1_000L}k" else "${major / 1_000L}.${tenths}k"
        }
        else -> major.toString()
    }
}

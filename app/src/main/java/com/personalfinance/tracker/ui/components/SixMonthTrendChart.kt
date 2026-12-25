package com.personalfinance.tracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.personalfinance.tracker.domain.model.MonthlyTrendPoint
import com.personalfinance.tracker.ui.i18n.LocalAppStrings
import com.personalfinance.tracker.ui.theme.ExpenseRed
import com.personalfinance.tracker.ui.theme.IncomeGreen
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun SixMonthTrendChart(
    points: List<MonthlyTrendPoint>,
    selectedMonth: YearMonth,
    onMonthClick: (YearMonth) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val monthFormatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("MMM", strings.locale)
    }

    if (points.isEmpty() || points.all { it.incomeMinor == 0L && it.expenseMinor == 0L }) {
        Text(
            text = strings.trendEmptyHint,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
        return
    }

    val maxVal = points.maxOf { maxOf(it.incomeMinor, it.expenseMinor) }.coerceAtLeast(1L)
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val primaryHighlight = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(label = strings.income, color = IncomeGreen)
            LegendDot(label = strings.expenses, color = ExpenseRed)
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            val topPad = 8.dp.toPx()
            val bottomPad = 4.dp.toPx()
            val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            for (step in 0..2) {
                val y = topPad + chartHeight * (step / 2f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = if (step == 2) null else dashEffect
                )
            }

            val groupWidth = size.width / points.size
            val barWidth = (groupWidth * 0.24f).coerceAtMost(18.dp.toPx())
            val barGap = 4.dp.toPx()
            val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

            points.forEachIndexed { index, point ->
                val centerX = groupWidth * index + groupWidth / 2f

                if (point.yearMonth == selectedMonth) {
                    drawRoundRect(
                        color = primaryHighlight,
                        topLeft = Offset(groupWidth * index + 4.dp.toPx(), 0f),
                        size = Size(groupWidth - 8.dp.toPx(), size.height),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                }

                val incomeRatio = (point.incomeMinor.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val expenseRatio = (point.expenseMinor.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)

                if (point.incomeMinor > 0L) {
                    val h = (chartHeight * incomeRatio).coerceAtLeast(4.dp.toPx())
                    drawRoundRect(
                        color = IncomeGreen,
                        topLeft = Offset(centerX - barGap / 2f - barWidth, topPad + chartHeight - h),
                        size = Size(barWidth, h),
                        cornerRadius = corner
                    )
                }

                if (point.expenseMinor > 0L) {
                    val h = (chartHeight * expenseRatio).coerceAtLeast(4.dp.toPx())
                    drawRoundRect(
                        color = ExpenseRed,
                        topLeft = Offset(centerX + barGap / 2f, topPad + chartHeight - h),
                        size = Size(barWidth, h),
                        cornerRadius = corner
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { point ->
                val isSelected = point.yearMonth == selectedMonth
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onMonthClick(point.yearMonth) }
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = point.yearMonth.format(monthFormatter),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(
    label: String,
    color: androidx.compose.ui.graphics.Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

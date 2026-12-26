package com.personalfinance.tracker.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.CategorySpending
import com.personalfinance.tracker.domain.util.MoneyFormatter
import com.personalfinance.tracker.ui.i18n.LocalAppStrings
import com.personalfinance.tracker.ui.i18n.LocalCurrencyCode
import com.personalfinance.tracker.ui.i18n.LocalHideBalances

@Composable
fun CategorySpendingBreakdown(
    breakdowns: List<CategorySpending>,
    totalExpenseMinor: Long,
    modifier: Modifier = Modifier,
    onCategoryClick: ((CategoryItem) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val currency = LocalCurrencyCode.current
    val masked = LocalHideBalances.current

    if (breakdowns.isEmpty() || totalExpenseMinor <= 0L) {
        Text(
            text = strings.noExpensesYet,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
            contentAlignment = Alignment.Center
        ) {
            val trackColor = MaterialTheme.colorScheme.surfaceVariant
            Canvas(modifier = Modifier.size(164.dp)) {
                val strokeWidth = 24.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(inset, inset)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )

                var startAngle = -90f
                val gapDegrees = if (breakdowns.size > 1) 2.5f else 0f

                for (item in breakdowns) {
                    val fraction = item.totalMinorUnits.toFloat() / totalExpenseMinor.toFloat()
                    val sweep = (fraction * 360f - gapDegrees).coerceAtLeast(1f)
                    drawArc(
                        color = item.category.composeColor(),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                    startAngle += fraction * 360f
                }
            }

            val numberText = MoneyFormatter.formatNumberOnly(totalExpenseMinor, masked = masked)
            val amountFontSize = when {
                numberText.length > 13 -> 11.sp
                numberText.length > 10 -> 13.sp
                else -> 15.sp
            }

            Column(
                modifier = Modifier.width(104.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${strings.spentLabel} ($currency)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = numberText,
                    fontSize = amountFontSize,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (item in breakdowns) {
                val fraction = (item.totalMinorUnits.toFloat() / totalExpenseMinor.toFloat())
                    .coerceIn(0f, 1f)
                val catColor = item.category.composeColor()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .then(
                            if (onCategoryClick != null) {
                                Modifier.clickable { onCategoryClick(item.category) }
                            } else {
                                Modifier
                            }
                        )
                        .padding(vertical = 3.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(catColor)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.localizeCategory(item.category),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = "${MoneyFormatter.format(item.totalMinorUnits, currencyCode = currency, masked = masked)} (${item.percentageOfExpenses}%)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val animatedFraction by animateFloatAsState(
                        targetValue = fraction,
                        animationSpec = tween(durationMillis = 380),
                        label = "cat_progress_${item.category.key}"
                    )
                    LinearProgressIndicator(
                        progress = { animatedFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = catColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }
    }
}

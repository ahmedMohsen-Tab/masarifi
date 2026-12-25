package com.personalfinance.tracker.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.personalfinance.tracker.domain.model.BudgetStatus
import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.ui.theme.BudgetOverRed
import com.personalfinance.tracker.ui.theme.BudgetWarningAmber
import com.personalfinance.tracker.ui.theme.IncomeGreen

fun Category.icon(): ImageVector = when (this) {
    Category.FOOD -> AppIcons.Restaurant
    Category.TRANSPORT -> AppIcons.DirectionsCar
    Category.BILLS -> AppIcons.Receipt
    Category.SHOPPING -> AppIcons.ShoppingBag
    Category.HEALTH -> AppIcons.MedicalServices
    Category.SALARY -> AppIcons.Wallet
    Category.OTHER -> AppIcons.Category
}

fun Category.composeColor(): Color = Color(colorArgb)

@Composable
fun BudgetStatus.statusColor(): Color = when (this) {
    BudgetStatus.UNSET -> MaterialTheme.colorScheme.outline
    BudgetStatus.NORMAL -> IncomeGreen
    BudgetStatus.WARNING -> BudgetWarningAmber
    BudgetStatus.EXCEEDED -> BudgetOverRed
}

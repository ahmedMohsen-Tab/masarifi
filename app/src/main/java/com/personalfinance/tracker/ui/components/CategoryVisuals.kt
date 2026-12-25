package com.personalfinance.tracker.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.personalfinance.tracker.domain.model.BudgetStatus
import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.Wallet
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

fun CategoryItem.icon(): ImageVector = when (key) {
    CategoryItem.TRANSFER_CATEGORY.key -> AppIcons.SwapHoriz
    Category.FOOD.name -> AppIcons.Restaurant
    Category.TRANSPORT.name -> AppIcons.DirectionsCar
    Category.BILLS.name -> AppIcons.Receipt
    Category.SHOPPING.name -> AppIcons.ShoppingBag
    Category.HEALTH.name -> AppIcons.MedicalServices
    Category.SALARY.name -> AppIcons.Wallet
    Category.OTHER.name -> AppIcons.Category
    else -> AppIcons.Label
}

fun CategoryItem.composeColor(): Color = Color(colorArgb)

fun Wallet.icon(): ImageVector = when (iconKey) {
    Wallet.ICON_CARD -> AppIcons.CreditCard
    Wallet.ICON_EWALLET -> AppIcons.Smartphone
    Wallet.ICON_BANK -> AppIcons.AccountBalance
    else -> AppIcons.Wallet
}

fun Wallet.composeColor(): Color = Color(colorArgb)

@Composable
fun BudgetStatus.statusColor(): Color = when (this) {
    BudgetStatus.UNSET -> MaterialTheme.colorScheme.outline
    BudgetStatus.NORMAL -> IncomeGreen
    BudgetStatus.WARNING -> BudgetWarningAmber
    BudgetStatus.EXCEEDED -> BudgetOverRed
}

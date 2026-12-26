package com.personalfinance.tracker

import android.app.Application
import com.personalfinance.tracker.data.cloud.CloudAccountManager
import com.personalfinance.tracker.data.local.AppDatabase
import com.personalfinance.tracker.data.repository.FinanceRepository
import com.personalfinance.tracker.data.repository.SettingsRepository

class FinanceApp : Application() {
    val database: AppDatabase by lazy {
        AppDatabase.getInstance(this)
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(this)
    }

    val cloudAccountManager: CloudAccountManager by lazy {
        CloudAccountManager(this)
    }

    val repository: FinanceRepository by lazy {
        FinanceRepository(
            database = database,
            transactionDao = database.transactionDao(),
            budgetDao = database.budgetDao(),
            walletDao = database.walletDao(),
            customCategoryDao = database.customCategoryDao(),
            recurringItemDao = database.recurringItemDao(),
            savingsGoalDao = database.savingsGoalDao(),
            debtDao = database.debtDao(),
            favoriteTemplateDao = database.favoriteTemplateDao()
        )
    }
}

package com.personalfinance.tracker

import android.app.Application
import com.personalfinance.tracker.data.local.AppDatabase
import com.personalfinance.tracker.data.repository.FinanceRepository

class FinanceApp : Application() {
    val database: AppDatabase by lazy {
        AppDatabase.getInstance(this)
    }

    val repository: FinanceRepository by lazy {
        FinanceRepository(
            database = database,
            transactionDao = database.transactionDao(),
            budgetDao = database.budgetDao(),
            walletDao = database.walletDao(),
            customCategoryDao = database.customCategoryDao(),
            recurringItemDao = database.recurringItemDao()
        )
    }
}

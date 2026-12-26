package com.personalfinance.tracker.data.cloud

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.personalfinance.tracker.FinanceApp
import com.personalfinance.tracker.domain.model.BackupSnapshot
import com.personalfinance.tracker.domain.util.BackupJsonCodec
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * Quiet background worker that backs up a signed-in user's data once a day on Wi-Fi.
 */
class AutoCloudBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? FinanceApp ?: return Result.success()
        val settings = app.settingsRepository.current()
        if (!settings.autoCloudBackupEnabled) return Result.success()

        val cloudManager = app.cloudAccountManager
        if (cloudManager.state.value.user == null) return Result.success()

        return try {
            val repo = app.repository
            val snapshot = BackupSnapshot(
                exportedAtIso = Instant.now().toString(),
                currencyCode = settings.currency.code,
                transactions = repo.getAllTransactionsOnce(),
                budgets = repo.getBudgetsOnce(),
                wallets = repo.getWalletsOnce(),
                customCategories = repo.getCustomCategoriesOnce(),
                recurringItems = repo.getRecurringItemsOnce(),
                savingsGoals = repo.getSavingsGoalsOnce(),
                debts = repo.getDebtsOnce(),
                favoriteTemplates = repo.getFavoriteTemplatesOnce()
            )
            val jsonPayload = BackupJsonCodec.encode(snapshot)
            val uploadResult = cloudManager.uploadBackup(jsonPayload, snapshot)
            if (uploadResult.isSuccess) Result.success() else Result.retry()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

object AutoCloudBackupScheduler {
    private const val UNIQUE_WORK_NAME = "masarifi_daily_cloud_backup"

    fun scheduleDailyOnWifi(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.UNMETERED)
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<AutoCloudBackupWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK_NAME)
    }
}

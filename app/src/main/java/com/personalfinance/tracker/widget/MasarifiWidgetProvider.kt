package com.personalfinance.tracker.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.personalfinance.tracker.MainActivity
import com.personalfinance.tracker.R
import com.personalfinance.tracker.data.local.AppDatabase
import com.personalfinance.tracker.data.local.toDomain
import com.personalfinance.tracker.data.repository.SettingsRepository
import com.personalfinance.tracker.domain.model.AppLanguage
import com.personalfinance.tracker.domain.util.FinanceCalculator
import com.personalfinance.tracker.domain.util.MoneyFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class MasarifiWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val views = buildRemoteViews(context)
                for (widgetId in appWidgetIds) {
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun requestUpdate(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, MasarifiWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            CoroutineScope(Dispatchers.IO).launch {
                val views = buildRemoteViews(appContext)
                for (widgetId in ids) {
                    manager.updateAppWidget(widgetId, views)
                }
            }
        }

        private suspend fun buildRemoteViews(context: Context): RemoteViews {
            val settings = SettingsRepository(context).current()
            val isArabic = settings.language == AppLanguage.ARABIC
            val currency = settings.currency.code
            val masked = settings.hideBalances

            val nowMonth = YearMonth.now()
            val db = AppDatabase.getInstance(context)
            val txs = db.transactionDao()
                .getByDateRangeOnce(
                    nowMonth.atDay(1).toEpochDay(),
                    nowMonth.atEndOfMonth().toEpochDay()
                )
                .map { it.toDomain() }

            val summary = FinanceCalculator.calculateMonthlySummary(txs)
            val locale = if (isArabic) Locale("ar") else Locale.ENGLISH
            val monthName = nowMonth.format(DateTimeFormatter.ofPattern("MMMM", locale))
            val appLabel = if (isArabic) "مصاريفي" else "Masarifi"

            val balanceText = MoneyFormatter.format(
                minorUnits = summary.netBalanceMinor,
                currencyCode = currency,
                masked = masked
            )
            val incomeText = "↓ " + MoneyFormatter.format(
                minorUnits = summary.totalIncomeMinor,
                currencyCode = currency,
                masked = masked
            )
            val expenseText = "↑ " + MoneyFormatter.format(
                minorUnits = summary.totalExpenseMinor,
                currencyCode = currency,
                masked = masked
            )

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                3001,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val quickAddIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_ADD_TRANSACTION, true)
            }
            val quickAddPending = PendingIntent.getActivity(
                context,
                3002,
                quickAddIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            return RemoteViews(context.packageName, R.layout.widget_masarifi).apply {
                setTextViewText(R.id.widget_title, "$appLabel • $monthName")
                setTextViewText(R.id.widget_balance, balanceText)
                setTextViewText(R.id.widget_income, incomeText)
                setTextViewText(R.id.widget_expense, expenseText)
                setOnClickPendingIntent(R.id.widget_root, openAppPending)
                setOnClickPendingIntent(R.id.widget_add_button, quickAddPending)
            }
        }
    }
}

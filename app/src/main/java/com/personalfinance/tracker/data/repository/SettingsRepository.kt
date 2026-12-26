package com.personalfinance.tracker.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.personalfinance.tracker.domain.model.AppCurrency
import com.personalfinance.tracker.domain.model.AppLanguage
import com.personalfinance.tracker.domain.model.AppSettings
import com.personalfinance.tracker.domain.model.AppThemeMode
import com.personalfinance.tracker.widget.MasarifiWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {

    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readCurrent())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun current(): AppSettings = _settings.value

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
        _settings.value = _settings.value.copy(language = language)
        MasarifiWidgetProvider.requestUpdate(appContext)
    }

    fun setCurrency(currency: AppCurrency) {
        prefs.edit().putString(KEY_CURRENCY, currency.code).apply()
        _settings.value = _settings.value.copy(currency = currency)
        MasarifiWidgetProvider.requestUpdate(appContext)
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.code).apply()
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    fun setHideBalances(hide: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_BALANCES, hide).apply()
        _settings.value = _settings.value.copy(hideBalances = hide)
        MasarifiWidgetProvider.requestUpdate(appContext)
    }

    fun toggleHideBalances() {
        setHideBalances(!_settings.value.hideBalances)
    }

    fun setAppLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_APP_LOCK, enabled).apply()
        _settings.value = _settings.value.copy(appLockEnabled = enabled)
    }

    fun setAuthOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean(KEY_AUTH_ONBOARDING_COMPLETED, completed).apply()
        _settings.value = _settings.value.copy(authOnboardingCompleted = completed)
    }

    fun setAutoCloudBackupEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_CLOUD_BACKUP, enabled).apply()
        _settings.value = _settings.value.copy(autoCloudBackupEnabled = enabled)
    }

    fun setReminder(
        enabled: Boolean,
        hour: Int = _settings.value.reminderHour,
        minute: Int = _settings.value.reminderMinute
    ) {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        prefs.edit()
            .putBoolean(KEY_REMINDER_ENABLED, enabled)
            .putInt(KEY_REMINDER_HOUR, safeHour)
            .putInt(KEY_REMINDER_MINUTE, safeMinute)
            .apply()
        _settings.value = _settings.value.copy(
            reminderEnabled = enabled,
            reminderHour = safeHour,
            reminderMinute = safeMinute
        )
    }

    private fun readCurrent(): AppSettings = AppSettings(
        language = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.ENGLISH.code)),
        currency = AppCurrency.fromCode(prefs.getString(KEY_CURRENCY, AppCurrency.EGP.code)),
        themeMode = AppThemeMode.fromCode(prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.code)),
        hideBalances = prefs.getBoolean(KEY_HIDE_BALANCES, false),
        appLockEnabled = prefs.getBoolean(KEY_APP_LOCK, false),
        reminderEnabled = prefs.getBoolean(KEY_REMINDER_ENABLED, false),
        reminderHour = prefs.getInt(KEY_REMINDER_HOUR, 21).coerceIn(0, 23),
        reminderMinute = prefs.getInt(KEY_REMINDER_MINUTE, 0).coerceIn(0, 59),
        authOnboardingCompleted = prefs.getBoolean(KEY_AUTH_ONBOARDING_COMPLETED, false),
        autoCloudBackupEnabled = prefs.getBoolean(KEY_AUTO_CLOUD_BACKUP, false)
    )

    companion object {
        private const val PREFS_NAME = "masarifi_settings"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_CURRENCY = "currency"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_HIDE_BALANCES = "hide_balances"
        private const val KEY_APP_LOCK = "app_lock_enabled"
        private const val KEY_REMINDER_ENABLED = "reminder_enabled"
        private const val KEY_REMINDER_HOUR = "reminder_hour"
        private const val KEY_REMINDER_MINUTE = "reminder_minute"
        private const val KEY_AUTH_ONBOARDING_COMPLETED = "auth_onboarding_completed"
        private const val KEY_AUTO_CLOUD_BACKUP = "auto_cloud_backup_enabled"
    }
}

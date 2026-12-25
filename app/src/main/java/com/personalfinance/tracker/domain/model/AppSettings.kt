package com.personalfinance.tracker.domain.model

enum class AppLanguage(val code: String, val nativeLabel: String, val isRtl: Boolean) {
    ENGLISH("en", "English", false),
    ARABIC("ar", "العربية", true);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class AppCurrency(val code: String, val labelEn: String, val labelAr: String) {
    EGP("EGP", "EGP — Egyptian Pound", "ج.م (EGP) — جنيه مصري"),
    USD("USD", "USD — US Dollar", "دولار (USD) — دولار أمريكي"),
    EUR("EUR", "EUR — Euro", "يورو (EUR) — يورو"),
    SAR("SAR", "SAR — Saudi Riyal", "ر.س (SAR) — ريال سعودي");

    companion object {
        fun fromCode(code: String?): AppCurrency =
            entries.firstOrNull { it.code == code } ?: EGP
    }
}

data class AppSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val currency: AppCurrency = AppCurrency.EGP,
    val appLockEnabled: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 21,
    val reminderMinute: Int = 0
)

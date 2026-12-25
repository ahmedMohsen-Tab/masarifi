package com.personalfinance.tracker.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.personalfinance.tracker.data.repository.SettingsRepository

class BootReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val settings = SettingsRepository(context).current()
        if (settings.reminderEnabled) {
            ReminderScheduler.scheduleDaily(context, settings.reminderHour, settings.reminderMinute)
        }
    }
}

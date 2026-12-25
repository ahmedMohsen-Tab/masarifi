package com.personalfinance.tracker.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.personalfinance.tracker.data.repository.SettingsRepository

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val settings = SettingsRepository(context).current()
        if (!settings.reminderEnabled) return

        ReminderScheduler.showReminderNotification(context)
        ReminderScheduler.scheduleDaily(context, settings.reminderHour, settings.reminderMinute)
    }
}

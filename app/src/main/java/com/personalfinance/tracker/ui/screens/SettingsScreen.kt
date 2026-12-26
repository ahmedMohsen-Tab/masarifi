package com.personalfinance.tracker.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.size
import com.personalfinance.tracker.data.cloud.AutoCloudBackupScheduler
import com.personalfinance.tracker.data.cloud.CloudAccountState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.personalfinance.tracker.domain.model.AppCurrency
import com.personalfinance.tracker.domain.model.AppLanguage
import com.personalfinance.tracker.domain.model.AppSettings
import com.personalfinance.tracker.domain.model.AppThemeMode
import com.personalfinance.tracker.reminder.ReminderScheduler
import com.personalfinance.tracker.security.BiometricHelper
import com.personalfinance.tracker.ui.i18n.LocalAppStrings
import kotlinx.coroutines.launch

private val REMINDER_HOURS = listOf(19, 20, 21, 22)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    cloudState: CloudAccountState,
    hostActivity: FragmentActivity,
    onLanguageChange: (AppLanguage) -> Unit,
    onCurrencyChange: (AppCurrency) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onHideBalancesChange: (Boolean) -> Unit,
    onAppLockChange: (Boolean) -> Unit,
    onReminderChange: (Boolean, Int, Int) -> Unit,
    onAutoCloudBackupChange: (Boolean) -> Unit,
    onOpenAuth: () -> Unit,
    onBackupToCloud: suspend () -> Result<String>,
    onRestoreFromCloud: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: suspend () -> Result<Unit>,
    onNavigateBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showDeleteAccountDialog by rememberSaveable { mutableStateOf(false) }

    val requestNotificationPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onReminderChange(true, settings.reminderHour, settings.reminderMinute)
            ReminderScheduler.scheduleDaily(context, settings.reminderHour, settings.reminderMinute)
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    if (strings.isArabic) "تم تفعيل التذكير اليومي" else "Daily reminder enabled"
                )
            }
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    if (strings.isArabic) {
                        "يرجى السماح بالإشعارات لتفعيل التذكير"
                    } else {
                        "Allow notifications to enable daily reminders"
                    }
                )
            }
        }
    }

    val enableReminderWithPermission: () -> Unit = {
        val needsRuntimePermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED

        if (needsRuntimePermission) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onReminderChange(true, settings.reminderHour, settings.reminderMinute)
            ReminderScheduler.scheduleDaily(context, settings.reminderHour, settings.reminderMinute)
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    if (strings.isArabic) "تم تفعيل التذكير اليومي" else "Daily reminder enabled"
                )
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.titleSettings,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Account & Cloud Backup Card
            val backupDateFormatter = remember(strings.locale) {
                DateTimeFormatter.ofPattern("MMM d, yyyy • hh:mm a", strings.locale)
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.accountCloudTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    val user = cloudState.user
                    if (user != null) {
                        Text(
                            text = "${strings.signedInAsPrefix} ${user.displayName} (${user.email})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        val meta = cloudState.lastBackup
                        Text(
                            text = if (meta != null && meta.updatedAtMillis > 0L) {
                                val formatted = Instant.ofEpochMilli(meta.updatedAtMillis)
                                    .atZone(ZoneId.systemDefault())
                                    .format(backupDateFormatter)
                                "${strings.lastCloudBackupPrefix} $formatted (${meta.transactionCount} tx)"
                            } else {
                                strings.noCloudBackupYet
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            enabled = !cloudState.isBusy,
                            onClick = {
                                coroutineScope.launch {
                                    val res = onBackupToCloud()
                                    val msg = res.fold(
                                        onSuccess = { it },
                                        onFailure = { it.localizedMessage ?: "Cloud backup failed" }
                                    )
                                    snackbarHostState.showSnackbar(msg)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (cloudState.isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text(strings.backupToCloudButton)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.autoCloudBackupTitle,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = strings.autoCloudBackupSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.autoCloudBackupEnabled,
                                onCheckedChange = { enable ->
                                    onAutoCloudBackupChange(enable)
                                    if (enable) {
                                        AutoCloudBackupScheduler.scheduleDailyOnWifi(context)
                                    } else {
                                        AutoCloudBackupScheduler.cancel(context)
                                    }
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (enable) {
                                                if (strings.isArabic) "تم تفعيل النسخ السحابي اليومي عبر Wi-Fi" else "Daily Wi-Fi cloud backup enabled"
                                            } else {
                                                if (strings.isArabic) "تم إيقاف النسخ السحابي التلقائي" else "Auto cloud backup disabled"
                                            }
                                        )
                                    }
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                enabled = !cloudState.isBusy,
                                onClick = onRestoreFromCloud,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(strings.restoreFromCloudButton)
                            }
                            TextButton(
                                enabled = !cloudState.isBusy,
                                onClick = {
                                    onSignOut()
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (strings.isArabic) "تم تسجيل الخروج" else "Signed out"
                                        )
                                    }
                                }
                            ) {
                                Text(strings.signOutButton)
                            }
                        }

                        TextButton(
                            enabled = !cloudState.isBusy,
                            onClick = { showDeleteAccountDialog = true },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(strings.deleteAccountButton)
                        }
                    } else {
                        Text(
                            text = strings.guestModeLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenAuth,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.signInOrRegisterButton)
                        }
                    }
                }
            }

            // Language Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.settingsLanguageTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = settings.language == lang,
                                onClick = { onLanguageChange(lang) },
                                label = { Text(lang.nativeLabel) }
                            )
                        }
                    }
                }
            }

            // Appearance (Theme) Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.settingsThemeTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemeMode.entries.forEach { mode ->
                            val label = when (mode) {
                                AppThemeMode.SYSTEM -> strings.themeSystem
                                AppThemeMode.LIGHT -> strings.themeLight
                                AppThemeMode.DARK -> strings.themeDark
                            }
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            // Currency Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.settingsCurrencyTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppCurrency.entries.forEach { curr ->
                            FilterChip(
                                selected = settings.currency == curr,
                                onClick = { onCurrencyChange(curr) },
                                label = {
                                    Text(if (strings.isArabic) curr.labelAr else curr.labelEn)
                                }
                            )
                        }
                    }
                }
            }

            // Privacy & App Lock Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.settingsPrivacyTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.hideBalancesTitle,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = strings.hideBalancesSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.hideBalances,
                            onCheckedChange = onHideBalancesChange
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.appLockTitle,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = strings.appLockSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.appLockEnabled,
                            onCheckedChange = { enable ->
                                if (!enable) {
                                    onAppLockChange(false)
                                } else if (!BiometricHelper.isDeviceAuthAvailable(context)) {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (strings.isArabic) {
                                                "فعّل البصمة أو الرقم السري من إعدادات الهاتف أولاً"
                                            } else {
                                                "Set up a fingerprint or screen PIN in phone Settings first"
                                            }
                                        )
                                    }
                                } else {
                                    BiometricHelper.authenticate(
                                        activity = hostActivity,
                                        title = strings.appLockTitle,
                                        subtitle = strings.appLockSubtitle,
                                        onSuccess = { onAppLockChange(true) },
                                        onError = { err ->
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar(err)
                                            }
                                        }
                                    )
                                }
                            }
                        )
                    }
                }
            }

            // Daily Offline Reminder Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.settingsReminderTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.dailyReminderTitle,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = strings.dailyReminderSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.reminderEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    enableReminderWithPermission()
                                } else {
                                    onReminderChange(false, settings.reminderHour, settings.reminderMinute)
                                    ReminderScheduler.cancel(context)
                                }
                            }
                        )
                    }

                    Text(
                        text = strings.reminderTimeLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        REMINDER_HOURS.forEach { hour ->
                            val label = formatHourLabel(hour, strings.isArabic)
                            FilterChip(
                                selected = settings.reminderHour == hour,
                                onClick = {
                                    onReminderChange(settings.reminderEnabled, hour, 0)
                                    if (settings.reminderEnabled) {
                                        ReminderScheduler.scheduleDaily(context, hour, 0)
                                    }
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val sent = ReminderScheduler.showReminderNotification(context)
                            if (!sent) {
                                enableReminderWithPermission()
                            } else {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (strings.isArabic) "تم إرسال الإشعار التجريبي" else "Test notification sent"
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.sendTestNotification)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text(strings.deleteAccountConfirmTitle) },
            text = { Text(strings.deleteAccountConfirmMessage) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    onClick = {
                        showDeleteAccountDialog = false
                        coroutineScope.launch {
                            val result = onDeleteAccount()
                            val msg = result.fold(
                                onSuccess = {
                                    if (strings.isArabic) {
                                        "تم حذف الحساب والنسخ السحابية"
                                    } else {
                                        "Account and cloud backups deleted"
                                    }
                                },
                                onFailure = { err ->
                                    val raw = err.localizedMessage.orEmpty()
                                    if (raw.contains("recent", ignoreCase = true)) {
                                        if (strings.isArabic) {
                                            "للأمان، سجّل الخروج ثم ادخل مجدداً وأعد محاولة الحذف"
                                        } else {
                                            "For security, please sign out, sign back in, and try deleting again."
                                        }
                                    } else {
                                        raw.ifBlank { "Unable to delete account" }
                                    }
                                }
                            )
                            snackbarHostState.showSnackbar(msg)
                        }
                    }
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

private fun formatHourLabel(hour24: Int, isArabic: Boolean): String {
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    val suffix = if (hour24 >= 12) {
        if (isArabic) "م" else "PM"
    } else {
        if (isArabic) "ص" else "AM"
    }
    return "$hour12:00 $suffix"
}

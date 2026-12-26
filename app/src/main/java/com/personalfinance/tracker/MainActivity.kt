package com.personalfinance.tracker

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalfinance.tracker.domain.model.AppThemeMode
import com.personalfinance.tracker.security.BiometricHelper
import com.personalfinance.tracker.ui.components.AppIcons
import com.personalfinance.tracker.ui.i18n.LocalAppStrings
import com.personalfinance.tracker.ui.i18n.LocalCurrencyCode
import com.personalfinance.tracker.ui.i18n.LocalHideBalances
import com.personalfinance.tracker.ui.i18n.stringsFor
import com.personalfinance.tracker.ui.navigation.FinanceNavGraph
import com.personalfinance.tracker.ui.theme.PersonalFinanceTheme
import com.personalfinance.tracker.ui.viewmodel.FinanceViewModel

class MainActivity : FragmentActivity() {

    private var lockedState = mutableStateOf(false)
    private var openAddRequestToken = mutableIntStateOf(0)
    private var openAddInitialTypeName = mutableStateOf("EXPENSE")
    private var suppressNextRelock = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as FinanceApp
        val repository = app.repository
        val settingsRepository = app.settingsRepository
        val cloudAccountManager = app.cloudAccountManager

        if (savedInstanceState == null && settingsRepository.current().appLockEnabled) {
            lockedState.value = true
        }
        if (savedInstanceState == null) {
            handleLaunchIntent(intent)
        }

        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle()
            val strings = remember(settings.language) { stringsFor(settings.language) }
            val layoutDirection = if (settings.language.isRtl) {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }
            val darkTheme = when (settings.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            PersonalFinanceTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(
                    LocalAppStrings provides strings,
                    LocalCurrencyCode provides settings.currency.code,
                    LocalHideBalances provides settings.hideBalances,
                    LocalLayoutDirection provides layoutDirection
                ) {
                    val viewModel: FinanceViewModel = viewModel(
                        factory = FinanceViewModel.factory(repository, settingsRepository)
                    )

                    val isLocked = settings.appLockEnabled && lockedState.value
                    var lockError by remember { mutableStateOf<String?>(null) }

                    val triggerUnlock: () -> Unit = remember(strings) {
                        {
                            lockError = null
                            if (!BiometricHelper.isDeviceAuthAvailable(this@MainActivity)) {
                                lockedState.value = false
                            } else {
                                BiometricHelper.authenticate(
                                    activity = this@MainActivity,
                                    title = strings.lockedTitle,
                                    subtitle = strings.lockedSubtitle,
                                    onSuccess = { lockedState.value = false },
                                    onError = { err -> lockError = err }
                                )
                            }
                        }
                    }

                    LaunchedEffect(isLocked) {
                        if (isLocked) {
                            triggerUnlock()
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        FinanceNavGraph(
                            viewModel = viewModel,
                            settings = settings,
                            settingsRepository = settingsRepository,
                            cloudAccountManager = cloudAccountManager,
                            hostActivity = this@MainActivity,
                            openAddRequestToken = openAddRequestToken.intValue,
                            openAddInitialTypeName = openAddInitialTypeName.value,
                            onExternalActivityStarting = { suppressNextRelock = true }
                        )

                        if (isLocked) {
                            AppLockOverlay(
                                errorMessage = lockError,
                                onUnlockClick = triggerUnlock
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        val requestedType = intent.getStringExtra(EXTRA_INITIAL_TRANSACTION_TYPE)
        if (intent.getBooleanExtra(EXTRA_OPEN_ADD_TRANSACTION, false) || !requestedType.isNullOrBlank()) {
            openAddInitialTypeName.value = requestedType ?: "EXPENSE"
            openAddRequestToken.intValue++
        }
    }

    override fun onStop() {
        super.onStop()
        if (suppressNextRelock) {
            suppressNextRelock = false
            return
        }
        val settings = (application as FinanceApp).settingsRepository.current()
        if (settings.appLockEnabled && !isChangingConfigurations) {
            lockedState.value = true
        }
    }

    companion object {
        const val EXTRA_OPEN_ADD_TRANSACTION = "open_add_transaction"
        const val EXTRA_INITIAL_TRANSACTION_TYPE = "initial_transaction_type"
    }
}

@Composable
private fun AppLockOverlay(
    errorMessage: String?,
    onUnlockClick: () -> Unit
) {
    val strings = LocalAppStrings.current

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(38.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = strings.lockedTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = strings.lockedSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(onClick = onUnlockClick) {
                Text(strings.unlockButton)
            }
        }
    }
}

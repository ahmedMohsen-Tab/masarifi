package com.personalfinance.tracker.ui.navigation

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.personalfinance.tracker.data.cloud.CloudAccountManager
import com.personalfinance.tracker.data.cloud.CloudBackupMetadata
import com.personalfinance.tracker.data.cloud.GoogleSignInHelper
import com.personalfinance.tracker.data.local.ReceiptStorage
import com.personalfinance.tracker.data.repository.SettingsRepository
import com.personalfinance.tracker.domain.model.AppSettings
import com.personalfinance.tracker.domain.model.BackupSnapshot
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.FavoriteTemplate
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.model.Wallet
import com.personalfinance.tracker.domain.util.BackupJsonCodec
import com.personalfinance.tracker.domain.util.MoneyFormatter
import com.personalfinance.tracker.ui.components.AppIcons
import com.personalfinance.tracker.ui.components.MonthSwitcherBar
import com.personalfinance.tracker.ui.i18n.LocalAppStrings
import com.personalfinance.tracker.ui.i18n.LocalCurrencyCode
import com.personalfinance.tracker.ui.screens.AddEditTransactionScreen
import com.personalfinance.tracker.ui.screens.AuthScreen
import com.personalfinance.tracker.ui.screens.BudgetScreen
import com.personalfinance.tracker.ui.screens.DashboardScreen
import com.personalfinance.tracker.ui.screens.InsightsScreen
import com.personalfinance.tracker.ui.screens.PlansScreen
import com.personalfinance.tracker.ui.screens.SettingsScreen
import com.personalfinance.tracker.ui.screens.TransactionsScreen
import com.personalfinance.tracker.ui.viewmodel.FinanceViewModel
import com.personalfinance.tracker.widget.MasarifiWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class HomeTab(
    val label: String,
    val title: String,
    val icon: ImageVector
) {
    DASHBOARD("Dashboard", "Masarifi", AppIcons.Dashboard),
    HISTORY("History", "Transactions", AppIcons.Receipt),
    BUDGET("Budget", "Monthly Budget", AppIcons.Wallet),
    PLANS("Plans", "Goals & Debts", AppIcons.Flag)
}

private const val AUTH_ONBOARDING_ROUTE = "auth_onboarding"
private const val AUTH_SETTINGS_ROUTE = "auth_settings"
private const val HOME_ROUTE = "home"
private const val INSIGHTS_ROUTE = "insights"
private const val SETTINGS_ROUTE = "settings"
private const val ADD_EDIT_ROUTE = "add_edit/{transactionId}?type={initialType}"
private fun addEditRoute(
    transactionId: Long,
    initialType: TransactionType = TransactionType.EXPENSE
): String = "add_edit/$transactionId?type=${initialType.name}"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceNavGraph(
    viewModel: FinanceViewModel,
    settings: AppSettings,
    settingsRepository: SettingsRepository,
    cloudAccountManager: CloudAccountManager,
    hostActivity: FragmentActivity,
    openAddRequestToken: Int,
    openAddInitialTypeName: String,
    onExternalActivityStarting: () -> Unit
) {
    val strings = LocalAppStrings.current
    val currency = LocalCurrencyCode.current
    val haptic = LocalHapticFeedback.current
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val cloudState by cloudAccountManager.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val initialDestination = remember {
        if (settings.authOnboardingCompleted || cloudState.user != null) {
            HOME_ROUTE
        } else {
            AUTH_ONBOARDING_ROUTE
        }
    }

    LaunchedEffect(cloudState.user?.uid) {
        if (cloudState.user != null) {
            cloudAccountManager.refreshBackupMetadata()
        }
    }

    var showDataDialog by rememberSaveable { mutableStateOf(false) }
    var exportAllTime by rememberSaveable { mutableStateOf(false) }
    var pendingRestoreSnapshot by remember { mutableStateOf<BackupSnapshot?>(null) }
    var postLoginBackupPrompt by remember { mutableStateOf<CloudBackupMetadata?>(null) }

    // Clean up orphaned receipt images older than 5 minutes on startup so drafts/Undo stay safe.
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val referenced = viewModel.getReferencedReceiptPaths()
            ReceiptStorage.cleanupOrphanedFiles(context, referenced)
        }
    }

    val performCloudBackup: suspend () -> Result<String> = {
        val (jsonText, snapshot) = viewModel.buildJsonBackup()
        cloudAccountManager.uploadBackup(jsonText, snapshot).map { meta ->
            if (strings.isArabic) {
                "تم حفظ النسخة السحابية (${meta.transactionCount} معاملة)"
            } else {
                "Cloud backup saved (${meta.transactionCount} transactions, ${meta.walletCount} wallets)"
            }
        }
    }

    val triggerCloudRestore: () -> Unit = {
        coroutineScope.launch {
            cloudAccountManager.downloadBackup()
                .onSuccess { snapshot ->
                    pendingRestoreSnapshot = snapshot
                }
                .onFailure { err ->
                    snackbarHostState.showSnackbar(
                        err.localizedMessage ?: "Unable to fetch cloud backup"
                    )
                }
        }
    }

    val pagerState = rememberPagerState(
        initialPage = HomeTab.DASHBOARD.ordinal,
        pageCount = { HomeTab.entries.size }
    )

    val dashboardListState = rememberLazyListState()
    val historyListState = rememberLazyListState()
    val budgetListState = rememberLazyListState()
    val plansListState = rememberLazyListState()

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val resultMessage = try {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        viewModel.writeMonthlyPdfReport(stream)
                    } ?: error("Unable to open destination PDF file")
                }
                if (strings.isArabic) "تم تصدير تقرير PDF بنجاح" else "Monthly PDF report saved"
            } catch (e: Exception) {
                "PDF export failed: ${e.localizedMessage ?: "unknown error"}"
            }
            snackbarHostState.showSnackbar(resultMessage)
        }
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val resultMessage = try {
                val csvText = viewModel.buildCsvExport(allTime = exportAllTime)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(csvText.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open destination file")
                }
                "CSV exported successfully"
            } catch (e: Exception) {
                "Export failed: ${e.localizedMessage ?: "unknown error"}"
            }
            snackbarHostState.showSnackbar(resultMessage)
        }
    }

    val openCsvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val resultMessage = try {
                val rawCsv = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Unable to read selected file")
                }
                val importResult = viewModel.importCsvTransactions(rawCsv)
                when {
                    importResult.transactions.isEmpty() ->
                        "No valid transactions found in CSV"
                    importResult.skippedRows > 0 ->
                        "Imported ${importResult.transactions.size} transactions (${importResult.skippedRows} skipped)"
                    else ->
                        "Imported ${importResult.transactions.size} transactions from CSV"
                }
            } catch (e: Exception) {
                "CSV import failed: ${e.localizedMessage ?: "invalid file"}"
            }
            snackbarHostState.showSnackbar(resultMessage)
        }
    }

    val createJsonBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val resultMessage = try {
                val (jsonText, snapshot) = viewModel.buildJsonBackup()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(jsonText.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open backup file")
                }
                "Backup saved (${snapshot.transactions.size} transactions, ${snapshot.wallets.size} wallets)"
            } catch (e: Exception) {
                "Backup failed: ${e.localizedMessage ?: "unknown error"}"
            }
            snackbarHostState.showSnackbar(resultMessage)
        }
    }

    val openJsonRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            try {
                val rawJson = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Unable to read backup file")
                }
                pendingRestoreSnapshot = withContext(Dispatchers.Default) {
                    BackupJsonCodec.decode(rawJson)
                }
            } catch (e: Exception) {
                snackbarHostState.showSnackbar(
                    "Invalid backup file: ${e.localizedMessage ?: "unrecognized format"}"
                )
            }
        }
    }

    val handleDeleteWithUndo: (Transaction) -> Unit = remember(viewModel, snackbarHostState) {
        { tx ->
            viewModel.deleteTransaction(tx)
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = if (strings.isArabic) "تم حذف المعاملة" else "Deleted transaction",
                    actionLabel = strings.undo,
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.restoreTransaction(tx)
                }
            }
        }
    }

    val handleDuplicateWithUndo: (Transaction) -> Unit = remember(viewModel, snackbarHostState, currency, strings) {
        { tx ->
            coroutineScope.launch {
                val created = viewModel.duplicateTransactionForToday(tx)
                snackbarHostState.currentSnackbarData?.dismiss()
                val formatted = MoneyFormatter.format(created.amountMinorUnits, currencyCode = currency)
                val result = snackbarHostState.showSnackbar(
                    message = if (strings.isArabic) {
                        "تم تكرار ($formatted) لليوم"
                    } else {
                        "Duplicated ($formatted) for today"
                    },
                    actionLabel = strings.undo,
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.deleteTransaction(created)
                }
            }
        }
    }

    val handleLogTemplateWithUndo: (FavoriteTemplate) -> Unit = remember(viewModel, snackbarHostState, currency, strings) {
        { tpl ->
            coroutineScope.launch {
                val created = viewModel.logFavoriteTemplateForToday(tpl)
                snackbarHostState.currentSnackbarData?.dismiss()
                val formatted = MoneyFormatter.format(created.amountMinorUnits, currencyCode = currency)
                val result = snackbarHostState.showSnackbar(
                    message = if (strings.isArabic) {
                        "تم تسجيل ${tpl.title} ($formatted)"
                    } else {
                        "Logged ${tpl.title} ($formatted)"
                    },
                    actionLabel = strings.undo,
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.deleteTransaction(created)
                }
            }
        }
    }

    val performGoogleSignIn: suspend (Boolean) -> Result<Unit> = { popToHome ->
        onExternalActivityStarting()
        val tokenResult = GoogleSignInHelper.requestGoogleIdToken(hostActivity)
        val idToken = tokenResult.getOrNull()
        if (idToken == null) {
            Result.failure(tokenResult.exceptionOrNull() ?: IllegalStateException("Google Sign-In failed"))
        } else {
            cloudAccountManager.signInWithGoogleIdToken(idToken).map {
                settingsRepository.setAuthOnboardingCompleted(true)
                val foundBackup = cloudAccountManager.state.value.lastBackup
                if (foundBackup != null && foundBackup.transactionCount > 0) {
                    postLoginBackupPrompt = foundBackup
                }
                if (popToHome) {
                    navController.navigate(HOME_ROUTE) {
                        popUpTo(AUTH_ONBOARDING_ROUTE) { inclusive = true }
                    }
                } else {
                    navController.popBackStack()
                }
                Unit
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.alerts.collect { alertMessage ->
            snackbarHostState.showSnackbar(
                message = alertMessage,
                duration = SnackbarDuration.Long
            )
        }
    }

    LaunchedEffect(openAddRequestToken) {
        if (openAddRequestToken > 0) {
            val type = TransactionType.fromNameOrDefault(openAddInitialTypeName)
            navController.navigate(addEditRoute(0L, type)) {
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(
        uiState.summary.netBalanceMinor,
        uiState.summary.totalIncomeMinor,
        uiState.summary.totalExpenseMinor
    ) {
        MasarifiWidgetProvider.requestUpdate(context)
    }

    val openTransactionEditor: (Transaction) -> Unit = remember(navController) {
        { tx -> navController.navigate(addEditRoute(tx.id, tx.type)) }
    }

    val jumpToTab: (HomeTab) -> Unit = remember(pagerState, coroutineScope) {
        { tab ->
            coroutineScope.launch {
                pagerState.animateScrollToPage(
                    page = tab.ordinal,
                    animationSpec = tween(durationMillis = 220)
                )
            }
        }
    }

    val openCategoryInHistory: (CategoryItem) -> Unit = remember(viewModel, jumpToTab) {
        { category ->
            viewModel.clearFilters()
            viewModel.updateTypeFilter(TransactionType.EXPENSE)
            viewModel.updateCategoryFilter(category.key)
            jumpToTab(HomeTab.HISTORY)
        }
    }

    val openWalletInHistory: (Wallet) -> Unit = remember(viewModel, jumpToTab) {
        { wallet ->
            viewModel.clearFilters()
            viewModel.updateWalletFilter(wallet.id)
            jumpToTab(HomeTab.HISTORY)
        }
    }

    NavHost(
        navController = navController,
        startDestination = initialDestination,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None }
    ) {
        composable(AUTH_ONBOARDING_ROUTE) {
            AuthScreen(
                cloudState = cloudState,
                currentLanguage = settings.language,
                isFromSettings = false,
                onLanguageToggle = settingsRepository::setLanguage,
                onRegister = { name, email, password ->
                    cloudAccountManager.register(name, email, password).map {
                        settingsRepository.setAuthOnboardingCompleted(true)
                        navController.navigate(HOME_ROUTE) {
                            popUpTo(AUTH_ONBOARDING_ROUTE) { inclusive = true }
                        }
                    }
                },
                onLogin = { email, password ->
                    cloudAccountManager.login(email, password).map {
                        settingsRepository.setAuthOnboardingCompleted(true)
                        val foundBackup = cloudAccountManager.state.value.lastBackup
                        if (foundBackup != null && foundBackup.transactionCount > 0) {
                            postLoginBackupPrompt = foundBackup
                        }
                        navController.navigate(HOME_ROUTE) {
                            popUpTo(AUTH_ONBOARDING_ROUTE) { inclusive = true }
                        }
                    }
                },
                onGoogleSignIn = { performGoogleSignIn(true) },
                onForgotPassword = { email ->
                    cloudAccountManager.sendPasswordReset(email)
                },
                onContinueOffline = {
                    settingsRepository.setAuthOnboardingCompleted(true)
                    navController.navigate(HOME_ROUTE) {
                        popUpTo(AUTH_ONBOARDING_ROUTE) { inclusive = true }
                    }
                },
                onNavigateBack = {}
            )
        }

        composable(
            route = AUTH_SETTINGS_ROUTE,
            enterTransition = {
                slideInHorizontally(animationSpec = tween(180)) { it / 3 } +
                    fadeIn(animationSpec = tween(180))
            },
            exitTransition = {
                slideOutHorizontally(animationSpec = tween(150)) { it / 3 } +
                    fadeOut(animationSpec = tween(150))
            }
        ) {
            AuthScreen(
                cloudState = cloudState,
                currentLanguage = settings.language,
                isFromSettings = true,
                onLanguageToggle = settingsRepository::setLanguage,
                onRegister = { name, email, password ->
                    cloudAccountManager.register(name, email, password).map {
                        settingsRepository.setAuthOnboardingCompleted(true)
                        navController.popBackStack()
                    }
                },
                onLogin = { email, password ->
                    cloudAccountManager.login(email, password).map {
                        settingsRepository.setAuthOnboardingCompleted(true)
                        val foundBackup = cloudAccountManager.state.value.lastBackup
                        if (foundBackup != null && foundBackup.transactionCount > 0) {
                            postLoginBackupPrompt = foundBackup
                        }
                        navController.popBackStack()
                    }
                },
                onGoogleSignIn = { performGoogleSignIn(false) },
                onForgotPassword = { email ->
                    cloudAccountManager.sendPasswordReset(email)
                },
                onContinueOffline = { navController.popBackStack() },
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(HOME_ROUTE) {
            BackHandler(enabled = pagerState.currentPage != HomeTab.DASHBOARD.ordinal) {
                jumpToTab(HomeTab.DASHBOARD)
            }

            val currentTab = HomeTab.entries[pagerState.currentPage]
            val currentTitle = when (currentTab) {
                HomeTab.DASHBOARD -> strings.appTitle
                HomeTab.HISTORY -> strings.titleTransactions
                HomeTab.BUDGET -> strings.titleBudgetPlans
                HomeTab.PLANS -> strings.titleMoneyPlanning
            }

            Scaffold(
                topBar = {
                    Column {
                        TopAppBar(
                            title = {
                                AnimatedContent(
                                    targetState = currentTitle,
                                    transitionSpec = {
                                        fadeIn(tween(150)) togetherWith fadeOut(tween(100))
                                    },
                                    label = "top_bar_title"
                                ) { title ->
                                    Text(
                                        text = title,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            },
                            actions = {
                                IconButton(onClick = { navController.navigate(INSIGHTS_ROUTE) }) {
                                    Icon(
                                        imageVector = AppIcons.Insights,
                                        contentDescription = strings.titleInsights
                                    )
                                }
                                IconButton(onClick = settingsRepository::toggleHideBalances) {
                                    Icon(
                                        imageVector = if (settings.hideBalances) {
                                            AppIcons.VisibilityOff
                                        } else {
                                            AppIcons.Visibility
                                        },
                                        contentDescription = strings.toggleHideBalancesDesc
                                    )
                                }
                                IconButton(onClick = { showDataDialog = true }) {
                                    Icon(
                                        imageVector = AppIcons.Download,
                                        contentDescription = strings.dataAndBackup
                                    )
                                }
                                IconButton(onClick = { navController.navigate(SETTINGS_ROUTE) }) {
                                    Icon(
                                        imageVector = AppIcons.Settings,
                                        contentDescription = strings.titleSettings
                                    )
                                }
                            }
                        )
                        if (currentTab != HomeTab.PLANS) {
                            MonthSwitcherBar(
                                selectedMonth = uiState.selectedMonth,
                                onPreviousMonth = viewModel::previousMonth,
                                onNextMonth = viewModel::nextMonth,
                                onResetToCurrentMonth = viewModel::resetToCurrentMonth,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }
                    }
                },
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    NavigationBar {
                        HomeTab.entries.forEachIndexed { index, tab ->
                            val isSelected = pagerState.currentPage == index
                            val tabLabel = when (tab) {
                                HomeTab.DASHBOARD -> strings.tabDashboard
                                HomeTab.HISTORY -> strings.tabHistory
                                HomeTab.BUDGET -> strings.tabBudget
                                HomeTab.PLANS -> strings.tabPlans
                            }
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (isSelected) {
                                        coroutineScope.launch {
                                            when (tab) {
                                                HomeTab.DASHBOARD -> dashboardListState.animateScrollToItem(0)
                                                HomeTab.HISTORY -> historyListState.animateScrollToItem(0)
                                                HomeTab.BUDGET -> budgetListState.animateScrollToItem(0)
                                                HomeTab.PLANS -> plansListState.animateScrollToItem(0)
                                            }
                                        }
                                    } else {
                                        jumpToTab(tab)
                                    }
                                },
                                icon = { Icon(imageVector = tab.icon, contentDescription = tabLabel) },
                                label = { Text(tabLabel) }
                            )
                        }
                    }
                },
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = { navController.navigate(addEditRoute(0L)) }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add transaction"
                        )
                    }
                }
            ) { innerPadding ->
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) { page ->
                    when (HomeTab.entries[page]) {
                        HomeTab.DASHBOARD -> DashboardScreen(
                            uiState = uiState,
                            onTransactionClick = openTransactionEditor,
                            onCategoryClick = openCategoryInHistory,
                            onWalletClick = openWalletInHistory,
                            onQuickAddClick = { type ->
                                navController.navigate(addEditRoute(0L, type))
                            },
                            onTransferClick = {
                                navController.navigate(addEditRoute(0L, TransactionType.TRANSFER))
                            },
                            onSaveWallet = viewModel::saveWallet,
                            onDeleteWallet = viewModel::deleteWallet,
                            onLogRecurring = viewModel::logRecurringForSelectedMonth,
                            onSaveFavoriteTemplate = viewModel::saveFavoriteTemplate,
                            onDeleteFavoriteTemplate = viewModel::deleteFavoriteTemplate,
                            onLogFavoriteTemplate = handleLogTemplateWithUndo,
                            onSelectMonth = viewModel::selectMonth,
                            onSeeAllTransactions = { jumpToTab(HomeTab.HISTORY) },
                            onOpenBudget = { jumpToTab(HomeTab.BUDGET) },
                            listState = dashboardListState
                        )

                        HomeTab.HISTORY -> TransactionsScreen(
                            uiState = uiState,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onTypeFilterChange = viewModel::updateTypeFilter,
                            onCategoryFilterChange = viewModel::updateCategoryFilter,
                            onWalletFilterChange = viewModel::updateWalletFilter,
                            onTagFilterChange = viewModel::updateTagFilter,
                            onClearFilters = viewModel::clearFilters,
                            onTransactionClick = openTransactionEditor,
                            onDeleteTransaction = handleDeleteWithUndo,
                            onDuplicateTransaction = handleDuplicateWithUndo,
                            listState = historyListState
                        )

                        HomeTab.BUDGET -> BudgetScreen(
                            uiState = uiState,
                            onSaveBudgetLimit = viewModel::saveBudgetLimit,
                            onClearBudgetLimit = viewModel::clearBudgetLimit,
                            onSaveCustomCategory = { key, name, color, scope ->
                                viewModel.saveCustomCategory(key, name, color, scope)
                            },
                            onDeleteCustomCategory = viewModel::deleteCustomCategory,
                            onSaveRecurringItem = viewModel::saveRecurringItem,
                            onDeleteRecurringItem = viewModel::deleteRecurringItem,
                            onLogRecurringItem = viewModel::logRecurringForSelectedMonth,
                            listState = budgetListState
                        )

                        HomeTab.PLANS -> PlansScreen(
                            uiState = uiState,
                            onSaveGoal = viewModel::saveSavingsGoal,
                            onDeleteGoal = viewModel::deleteSavingsGoal,
                            onContributeGoal = viewModel::contributeToSavingsGoal,
                            onSaveDebt = viewModel::saveDebt,
                            onDeleteDebt = viewModel::deleteDebt,
                            onRecordDebtPayment = viewModel::recordDebtPayment,
                            onMarkDebtPaid = viewModel::markDebtPaid,
                            onSaveSplitBill = viewModel::saveSplitBill,
                            listState = plansListState
                        )
                    }
                }
            }
        }

        composable(
            route = INSIGHTS_ROUTE,
            enterTransition = {
                slideInHorizontally(animationSpec = tween(180)) { it / 3 } +
                    fadeIn(animationSpec = tween(180))
            },
            exitTransition = {
                slideOutHorizontally(animationSpec = tween(150)) { it / 3 } +
                    fadeOut(animationSpec = tween(150))
            }
        ) {
            InsightsScreen(
                uiState = uiState,
                onRangeChange = viewModel::updateInsightRange,
                onCustomDateRangeChange = viewModel::updateCustomInsightRange,
                onTagFilterChange = viewModel::updateInsightTagFilter,
                onExportPdfClick = {
                    onExternalActivityStarting()
                    createPdfLauncher.launch("masarifi_statement_${uiState.selectedMonth}.pdf")
                },
                onTransactionClick = openTransactionEditor,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = SETTINGS_ROUTE,
            enterTransition = {
                slideInHorizontally(animationSpec = tween(180)) { it / 3 } +
                    fadeIn(animationSpec = tween(180))
            },
            exitTransition = {
                slideOutHorizontally(animationSpec = tween(150)) { it / 3 } +
                    fadeOut(animationSpec = tween(150))
            }
        ) {
            SettingsScreen(
                settings = settings,
                cloudState = cloudState,
                hostActivity = hostActivity,
                onLanguageChange = settingsRepository::setLanguage,
                onCurrencyChange = settingsRepository::setCurrency,
                onThemeModeChange = settingsRepository::setThemeMode,
                onHideBalancesChange = settingsRepository::setHideBalances,
                onAppLockChange = settingsRepository::setAppLockEnabled,
                onReminderChange = settingsRepository::setReminder,
                onAutoCloudBackupChange = settingsRepository::setAutoCloudBackupEnabled,
                onOpenAuth = { navController.navigate(AUTH_SETTINGS_ROUTE) },
                onBackupToCloud = performCloudBackup,
                onRestoreFromCloud = {
                    navController.popBackStack()
                    triggerCloudRestore()
                },
                onSignOut = cloudAccountManager::signOut,
                onDeleteAccount = cloudAccountManager::deleteAccountAndCloudData,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = ADD_EDIT_ROUTE,
            arguments = listOf(
                navArgument("transactionId") {
                    type = NavType.LongType
                    defaultValue = 0L
                },
                navArgument("initialType") {
                    type = NavType.StringType
                    defaultValue = TransactionType.EXPENSE.name
                }
            ),
            enterTransition = {
                slideInHorizontally(animationSpec = tween(180)) { it / 3 } +
                    fadeIn(animationSpec = tween(180))
            },
            exitTransition = {
                slideOutHorizontally(animationSpec = tween(150)) { it / 3 } +
                    fadeOut(animationSpec = tween(150))
            }
        ) { backStackEntry ->
            val txId = backStackEntry.arguments?.getLong("transactionId") ?: 0L
            val initialTypeName = backStackEntry.arguments?.getString("initialType")
                ?: TransactionType.EXPENSE.name
            AddEditTransactionScreen(
                transactionId = txId,
                initialType = TransactionType.fromNameOrDefault(initialTypeName),
                allCategories = uiState.allCategories,
                wallets = uiState.wallets,
                availableTags = uiState.availableTags,
                loadTransaction = viewModel::getTransactionById,
                onCreateCustomCategory = { name, color, scope ->
                    viewModel.saveCustomCategory(null, name, color, scope)
                },
                onExternalActivityStarting = onExternalActivityStarting,
                onSave = viewModel::saveTransaction,
                onDelete = handleDeleteWithUndo,
                onDuplicate = handleDuplicateWithUndo,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }

    if (showDataDialog) {
        AlertDialog(
            onDismissRequest = { showDataDialog = false },
            title = { Text(strings.dataAndBackup) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.accountCloudTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (cloudState.user != null) {
                        Button(
                            enabled = !cloudState.isBusy,
                            onClick = {
                                showDataDialog = false
                                coroutineScope.launch {
                                    val msg = performCloudBackup().fold(
                                        onSuccess = { it },
                                        onFailure = { it.localizedMessage ?: "Cloud backup failed" }
                                    )
                                    snackbarHostState.showSnackbar(msg)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.backupToCloudButton)
                        }
                        OutlinedButton(
                            enabled = !cloudState.isBusy,
                            onClick = {
                                showDataDialog = false
                                triggerCloudRestore()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.restoreFromCloudButton)
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                showDataDialog = false
                                navController.navigate(AUTH_SETTINGS_ROUTE)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.signInOrRegisterButton)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                    Text(
                        text = strings.pdfReportSection,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Button(
                        onClick = {
                            showDataDialog = false
                            onExternalActivityStarting()
                            createPdfLauncher.launch("masarifi_statement_${uiState.selectedMonth}.pdf")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${strings.exportMonthlyPdf} (${uiState.selectedMonth})")
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                    Text(
                        text = strings.fullBackupJson,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedButton(
                        onClick = {
                            showDataDialog = false
                            onExternalActivityStarting()
                            createJsonBackupLauncher.launch("masarifi_backup_${LocalDate.now()}.json")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.exportFullBackup)
                    }
                    OutlinedButton(
                        onClick = {
                            showDataDialog = false
                            onExternalActivityStarting()
                            openJsonRestoreLauncher.launch(
                                arrayOf("application/json", "text/plain", "*/*")
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.restoreFromBackup)
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                    Text(
                        text = strings.csvSpreadsheet,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedButton(
                        onClick = {
                            exportAllTime = false
                            showDataDialog = false
                            onExternalActivityStarting()
                            createCsvLauncher.launch("masarifi_${uiState.selectedMonth}.csv")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${strings.exportSelectedMonth} (${uiState.selectedMonth})")
                    }
                    OutlinedButton(
                        onClick = {
                            exportAllTime = true
                            showDataDialog = false
                            onExternalActivityStarting()
                            createCsvLauncher.launch("masarifi_all_transactions.csv")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.exportAllCsv)
                    }
                    OutlinedButton(
                        onClick = {
                            showDataDialog = false
                            onExternalActivityStarting()
                            openCsvImportLauncher.launch(
                                arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.importCsv)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showDataDialog = false }) {
                    Text(strings.close)
                }
            }
        )
    }

    pendingRestoreSnapshot?.let { snapshot ->
        AlertDialog(
            onDismissRequest = { pendingRestoreSnapshot = null },
            title = { Text(strings.restoreBackupTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (strings.isArabic) {
                            "تحتوي النسخة الاحتياطية على ${snapshot.transactions.size} معاملة و ${snapshot.budgets.size} ميزانية و ${snapshot.wallets.size} محفظة."
                        } else {
                            "Backup contains ${snapshot.transactions.size} transactions, ${snapshot.budgets.size} budgets, ${snapshot.wallets.size} wallets, and ${snapshot.recurringItems.size} recurring items. How would you like to restore it?"
                        }
                    )
                    Button(
                        onClick = {
                            pendingRestoreSnapshot = null
                            coroutineScope.launch {
                                viewModel.restoreJsonBackup(snapshot, replaceExisting = false)
                                snackbarHostState.showSnackbar(
                                    if (strings.isArabic) {
                                        "تم دمج ${snapshot.transactions.size} معاملة من النسخة الاحتياطية"
                                    } else {
                                        "Merged ${snapshot.transactions.size} transactions from backup"
                                    }
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.mergeWithExisting)
                    }
                    Button(
                        onClick = {
                            pendingRestoreSnapshot = null
                            coroutineScope.launch {
                                viewModel.restoreJsonBackup(snapshot, replaceExisting = true)
                                withContext(Dispatchers.IO) {
                                    val referenced = viewModel.getReferencedReceiptPaths()
                                    ReceiptStorage.cleanupOrphanedFiles(
                                        context = context,
                                        referencedPaths = referenced,
                                        minAgeMillis = 0L
                                    )
                                }
                                snackbarHostState.showSnackbar(
                                    if (strings.isArabic) {
                                        "تمت استعادة ${snapshot.transactions.size} معاملة بنجاح"
                                    } else {
                                        "Restored ${snapshot.transactions.size} transactions and ${snapshot.budgets.size} budgets"
                                    }
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.replaceAllData)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { pendingRestoreSnapshot = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    postLoginBackupPrompt?.let { meta ->
        val promptDateFormatter = remember(strings.locale) {
            DateTimeFormatter.ofPattern("MMM d, yyyy • hh:mm a", strings.locale)
        }
        val formattedTime = if (meta.updatedAtMillis > 0L) {
            Instant.ofEpochMilli(meta.updatedAtMillis)
                .atZone(ZoneId.systemDefault())
                .format(promptDateFormatter)
        } else {
            ""
        }
        AlertDialog(
            onDismissRequest = { postLoginBackupPrompt = null },
            title = { Text(strings.cloudBackupFoundTitle) },
            text = {
                Text(
                    text = if (strings.isArabic) {
                        "تم العثور على نسخة احتياطية سحابية تحتوي على ${meta.transactionCount} معاملة${if (formattedTime.isNotEmpty()) " ($formattedTime)" else ""}. هل تريد استعادتها الآن؟"
                    } else {
                        "Found a cloud backup with ${meta.transactionCount} transactions${if (formattedTime.isNotEmpty()) " saved on $formattedTime" else ""}. Would you like to restore it now?"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        postLoginBackupPrompt = null
                        triggerCloudRestore()
                    }
                ) {
                    Text(strings.restoreNowButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { postLoginBackupPrompt = null }) {
                    Text(strings.notNowButton)
                }
            }
        )
    }
}

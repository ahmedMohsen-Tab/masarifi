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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.util.MoneyFormatter
import com.personalfinance.tracker.ui.components.AppIcons
import com.personalfinance.tracker.ui.components.MonthSwitcherBar
import com.personalfinance.tracker.ui.screens.AddEditTransactionScreen
import com.personalfinance.tracker.ui.screens.BudgetScreen
import com.personalfinance.tracker.ui.screens.DashboardScreen
import com.personalfinance.tracker.ui.screens.TransactionsScreen
import com.personalfinance.tracker.ui.viewmodel.FinanceViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class HomeTab(
    val label: String,
    val title: String,
    val icon: ImageVector
) {
    DASHBOARD("Dashboard", "Masarifi", AppIcons.Dashboard),
    HISTORY("History", "Transactions", AppIcons.Receipt),
    BUDGET("Budget", "Monthly Budget", AppIcons.Wallet)
}

private const val HOME_ROUTE = "home"
private const val ADD_EDIT_ROUTE = "add_edit/{transactionId}"
private fun addEditRoute(transactionId: Long): String = "add_edit/$transactionId"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceNavGraph(
    viewModel: FinanceViewModel
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val pagerState = rememberPagerState(
        initialPage = HomeTab.DASHBOARD.ordinal,
        pageCount = { HomeTab.entries.size }
    )

    var showExportDialog by rememberSaveable { mutableStateOf(false) }
    var exportAllTime by rememberSaveable { mutableStateOf(false) }

    val dashboardListState = rememberLazyListState()
    val historyListState = rememberLazyListState()
    val budgetListState = rememberLazyListState()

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

    val handleDeleteWithUndo: (Transaction) -> Unit = remember(viewModel, snackbarHostState) {
        { tx ->
            viewModel.deleteTransaction(tx)
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = "Deleted ${tx.category.displayName} transaction",
                    actionLabel = "Undo",
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.restoreTransaction(tx)
                }
            }
        }
    }

    val handleDuplicateWithUndo: (Transaction) -> Unit = remember(viewModel, snackbarHostState) {
        { tx ->
            coroutineScope.launch {
                val created = viewModel.duplicateTransactionForToday(tx)
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = "Duplicated ${created.category.displayName} (${MoneyFormatter.format(created.amountMinorUnits)}) for today",
                    actionLabel = "Undo",
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.deleteTransaction(created)
                }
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

    val openTransactionEditor: (Transaction) -> Unit = remember(navController) {
        { tx -> navController.navigate(addEditRoute(tx.id)) }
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

    val openCategoryInHistory: (Category) -> Unit = remember(viewModel, jumpToTab) {
        { category ->
            viewModel.updateSearchQuery("")
            viewModel.updateTypeFilter(TransactionType.EXPENSE)
            viewModel.updateCategoryFilter(category)
            jumpToTab(HomeTab.HISTORY)
        }
    }

    NavHost(
        navController = navController,
        startDestination = HOME_ROUTE,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None }
    ) {
        composable(HOME_ROUTE) {
            BackHandler(enabled = pagerState.currentPage != HomeTab.DASHBOARD.ordinal) {
                jumpToTab(HomeTab.DASHBOARD)
            }

            val currentTab = HomeTab.entries[pagerState.currentPage]

            Scaffold(
                topBar = {
                    Column {
                        TopAppBar(
                            title = {
                                AnimatedContent(
                                    targetState = currentTab.title,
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
                                IconButton(onClick = { showExportDialog = true }) {
                                    Icon(
                                        imageVector = AppIcons.Download,
                                        contentDescription = "Export CSV"
                                    )
                                }
                            }
                        )
                        MonthSwitcherBar(
                            selectedMonth = uiState.selectedMonth,
                            onPreviousMonth = viewModel::previousMonth,
                            onNextMonth = viewModel::nextMonth,
                            onResetToCurrentMonth = viewModel::resetToCurrentMonth,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                },
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    NavigationBar {
                        HomeTab.entries.forEachIndexed { index, tab ->
                            val isSelected = pagerState.currentPage == index
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    if (isSelected) {
                                        coroutineScope.launch {
                                            when (tab) {
                                                HomeTab.DASHBOARD -> dashboardListState.animateScrollToItem(0)
                                                HomeTab.HISTORY -> historyListState.animateScrollToItem(0)
                                                HomeTab.BUDGET -> budgetListState.animateScrollToItem(0)
                                            }
                                        }
                                    } else {
                                        jumpToTab(tab)
                                    }
                                },
                                icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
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
                    beyondViewportPageCount = 2,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) { page ->
                    when (HomeTab.entries[page]) {
                        HomeTab.DASHBOARD -> DashboardScreen(
                            uiState = uiState,
                            onTransactionClick = openTransactionEditor,
                            onCategoryClick = openCategoryInHistory,
                            onSeeAllTransactions = { jumpToTab(HomeTab.HISTORY) },
                            onOpenBudget = { jumpToTab(HomeTab.BUDGET) },
                            listState = dashboardListState
                        )

                        HomeTab.HISTORY -> TransactionsScreen(
                            uiState = uiState,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onTypeFilterChange = viewModel::updateTypeFilter,
                            onCategoryFilterChange = viewModel::updateCategoryFilter,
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
                            listState = budgetListState
                        )
                    }
                }
            }
        }

        composable(
            route = ADD_EDIT_ROUTE,
            arguments = listOf(
                navArgument("transactionId") {
                    type = NavType.LongType
                    defaultValue = 0L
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
            AddEditTransactionScreen(
                transactionId = txId,
                loadTransaction = viewModel::getTransactionById,
                onSave = viewModel::saveTransaction,
                onDelete = handleDeleteWithUndo,
                onDuplicate = handleDuplicateWithUndo,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Export Transactions to CSV") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Choose which transactions to save as a .csv file:")
                    Button(
                        onClick = {
                            exportAllTime = false
                            showExportDialog = false
                            val filename = "masarifi_${uiState.selectedMonth}.csv"
                            createCsvLauncher.launch(filename)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Selected Month (${uiState.selectedMonth})")
                    }
                    OutlinedButton(
                        onClick = {
                            exportAllTime = true
                            showExportDialog = false
                            createCsvLauncher.launch("masarifi_all_transactions.csv")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("All Transactions")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

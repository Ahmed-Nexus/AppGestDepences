package com.example.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.export.ExportFormat
import com.example.ui.screens.AddExpenseScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.CustomizeScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.theme.SpendPulseTheme

private data class NavTabItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val BottomNavTabs = listOf(
    NavTabItem(
        route = AppRoutes.DASHBOARD,
        labelRes = R.string.nav_dashboard,
        selectedIcon = Icons.Rounded.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_dashboard"
    ),
    NavTabItem(
        route = AppRoutes.ADD_EXPENSE,
        labelRes = R.string.nav_add_expense,
        selectedIcon = Icons.Rounded.AddCircle,
        unselectedIcon = Icons.Outlined.AddCircleOutline,
        testTag = "nav_add_expense"
    ),
    NavTabItem(
        route = AppRoutes.ANALYTICS,
        labelRes = R.string.nav_analytics,
        selectedIcon = Icons.Rounded.Insights,
        unselectedIcon = Icons.Outlined.Insights,
        testTag = "nav_analytics"
    ),
    NavTabItem(
        route = AppRoutes.CUSTOMIZE,
        labelRes = R.string.nav_customize,
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_customize"
    )
)

@Composable
fun SpendPulseApp(viewModel: SpendPulseViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.DASHBOARD

    var pendingSaveFormat by remember { mutableStateOf<ExportFormat?>(null) }
    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportToDocumentUri(ExportFormat.CSV, uri)
    }
    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportToDocumentUri(ExportFormat.JSON, uri)
    }
    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) viewModel.exportToDocumentUri(ExportFormat.PDF, uri)
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is UiEvent.NavigateToTab -> navigateToTab(event.route)
                is UiEvent.ShareExport -> {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = event.artifact.mimeType
                        putExtra(Intent.EXTRA_STREAM, event.artifact.contentUri)
                        putExtra(Intent.EXTRA_SUBJECT, "SpendPulse ${event.artifact.format.label} Report")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(
                        shareIntent,
                        context.getString(R.string.share_report_chooser)
                    )
                    context.startActivity(chooser)
                }
            }
        }
    }

    SpendPulseTheme(themeMode = uiState.preferences.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 840.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        BottomNavTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab.route == AppRoutes.ADD_EXPENSE && formState.editingId == 0L) {
                                        viewModel.startNewExpense()
                                    }
                                    navigateToTab(tab.route)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    floatingActionButton = {
                        if (currentRoute == AppRoutes.DASHBOARD || currentRoute == AppRoutes.ANALYTICS) {
                            ExtendedFloatingActionButton(
                                onClick = {
                                    viewModel.startNewExpense()
                                    navigateToTab(AppRoutes.ADD_EXPENSE)
                                },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.fab_quick_log)
                                    )
                                },
                                text = { Text("Log") },
                                modifier = Modifier.testTag("fab_quick_log_expense")
                            )
                        }
                    },
                    bottomBar = {
                        if (!useNavRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                BottomNavTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            if (tab.route == AppRoutes.ADD_EXPENSE && formState.editingId == 0L) {
                                                viewModel.startNewExpense()
                                            }
                                            navigateToTab(tab.route)
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = AppRoutes.DASHBOARD
                        ) {
                            composable(AppRoutes.DASHBOARD) {
                                DashboardScreen(
                                    state = uiState,
                                    onPreviousWeek = { viewModel.shiftDashboardWeek(-1) },
                                    onNextWeek = { viewModel.shiftDashboardWeek(1) },
                                    onResetCurrentWeek = { viewModel.resetDashboardToCurrentWeek() },
                                    onUpdateBudget = { viewModel.setWeeklyBudget(it) },
                                    onQuickAddClick = {
                                        viewModel.startNewExpense()
                                        navigateToTab(AppRoutes.ADD_EXPENSE)
                                    },
                                    onOpenAnalytics = { navigateToTab(AppRoutes.ANALYTICS) },
                                    onEditExpense = { viewModel.startEditingExpense(it) },
                                    onDeleteExpense = { viewModel.deleteExpense(it) }
                                )
                            }

                            composable(AppRoutes.ADD_EXPENSE) {
                                AddExpenseScreen(
                                    state = uiState,
                                    form = formState,
                                    onAmountChange = viewModel::updateAmountInput,
                                    onQuickAmountClick = viewModel::applyQuickAmount,
                                    onSelectCategory = viewModel::selectCategory,
                                    onSelectNecessity = viewModel::selectNecessity,
                                    onSelectPaymentMethod = viewModel::selectPaymentMethod,
                                    onDateChange = viewModel::updateExpenseTimestamp,
                                    onNotesChange = viewModel::updateNotes,
                                    onTagsChange = viewModel::updateTagsInput,
                                    onCustomFieldChange = viewModel::updateCustomFieldValue,
                                    onOpenCustomize = { navigateToTab(AppRoutes.CUSTOMIZE) },
                                    onCancelEdit = {
                                        viewModel.startNewExpense()
                                        navigateToTab(AppRoutes.DASHBOARD)
                                    },
                                    onSubmit = {
                                        viewModel.submitExpense {
                                            navigateToTab(AppRoutes.DASHBOARD)
                                        }
                                    }
                                )
                            }

                            composable(AppRoutes.ANALYTICS) {
                                AnalyticsScreen(
                                    state = uiState,
                                    onSelectPeriodType = viewModel::setAnalyticsPeriodType,
                                    onShiftPeriod = viewModel::shiftAnalyticsPeriod,
                                    onSetCustomRange = viewModel::setCustomDateRange,
                                    onSelectViewMode = viewModel::setAnalyticsViewMode,
                                    onSelectTableGroupBy = viewModel::setTableGroupBy,
                                    onToggleTableSort = viewModel::toggleTableSort,
                                    onShareExport = viewModel::exportAndShare,
                                    onSaveExportToDevice = { format ->
                                        pendingSaveFormat = format
                                        val fileName = viewModel.suggestedExportFileName(format)
                                        when (format) {
                                            ExportFormat.CSV -> createCsvLauncher.launch(fileName)
                                            ExportFormat.JSON -> createJsonLauncher.launch(fileName)
                                            ExportFormat.PDF -> createPdfLauncher.launch(fileName)
                                        }
                                    }
                                )
                            }

                            composable(AppRoutes.CUSTOMIZE) {
                                CustomizeScreen(
                                    state = uiState,
                                    onUpdateBudget = viewModel::setWeeklyBudget,
                                    onSelectCurrency = viewModel::setCurrencySymbol,
                                    onSelectTheme = viewModel::setThemeMode,
                                    onUpdateQuickAmounts = viewModel::updateQuickAmounts,
                                    onUpdatePaymentMethods = viewModel::updatePaymentMethods,
                                    onSaveCategory = viewModel::saveCategory,
                                    onToggleCategoryHidden = viewModel::toggleCategoryHidden,
                                    onDeleteCategory = viewModel::deleteCategory,
                                    onSaveCustomField = viewModel::saveCustomField,
                                    onToggleFieldVisible = viewModel::toggleCustomFieldVisible,
                                    onDeleteField = viewModel::deleteCustomField
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

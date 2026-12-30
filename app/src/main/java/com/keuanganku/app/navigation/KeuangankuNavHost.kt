package com.keuanganku.app.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.keuanganku.app.AppContainer
import com.keuanganku.app.ui.form.TransactionFormScreen
import com.keuanganku.app.ui.form.TransactionFormViewModel
import com.keuanganku.app.ui.home.HomeScreen
import com.keuanganku.app.ui.home.HomeViewModel
import com.keuanganku.app.ui.settings.CategoryManagementScreen
import com.keuanganku.app.ui.settings.CategoryManagementViewModel
import com.keuanganku.app.ui.settings.SettingsScreen
import com.keuanganku.app.ui.settings.SettingsViewModel
import com.keuanganku.app.ui.summary.SummaryScreen
import com.keuanganku.app.ui.summary.SummaryViewModel

sealed class Route(val pattern: String) {
    data object Home : Route("home")
    data object Summary : Route("summary")
    data object AddTransaction : Route("form")
    data object EditTransaction : Route("form/{transactionId}") {
        const val ARG_ID = "transactionId"
        fun create(id: Long): String = "form/$id"
    }
    data object Settings : Route("settings")
    data object Categories : Route("categories")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeuangankuNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelChrome = currentRoute == Route.Home.pattern || currentRoute == Route.Summary.pattern

    LaunchedEffect(Unit) {
        container.repository.ensureSeeded()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (showTopLevelChrome) {
                TopAppBar(
                    title = {
                        Text(
                            text = "Keuanganku",
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    actions = {
                        IconButton(onClick = { navController.navigate(Route.Settings.pattern) }) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Pengaturan",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        },
        bottomBar = {
            if (showTopLevelChrome) {
                val navItemColors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        NavigationBarItem(
                            selected = currentRoute == Route.Home.pattern,
                            onClick = {
                                navController.navigate(Route.Home.pattern) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            colors = navItemColors,
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null
                                )
                            },
                            label = { Text("Beranda") }
                        )
                        NavigationBarItem(
                            selected = currentRoute == Route.Summary.pattern,
                            onClick = {
                                navController.navigate(Route.Summary.pattern) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            colors = navItemColors,
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.DonutLarge,
                                    contentDescription = null
                                )
                            },
                            label = { Text("Ringkasan") }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Route.Home.pattern,
            modifier = if (showTopLevelChrome) Modifier.padding(innerPadding) else Modifier
        ) {
            composable(Route.Home.pattern) {
                val vm: HomeViewModel = viewModel(
                    factory = simpleFactory {
                        HomeViewModel(container.repository, container.selectedMonthFlow)
                    }
                )
                val uiState by vm.uiState.collectAsStateWithLifecycle()
                HomeScreen(
                    uiState = uiState,
                    onPreviousMonth = vm::previousMonth,
                    onNextMonth = vm::nextMonth,
                    onTransactionClick = { id ->
                        navController.navigate(Route.EditTransaction.create(id))
                    },
                    onAddClick = {
                        navController.navigate(Route.AddTransaction.pattern)
                    }
                )
            }

            composable(Route.Summary.pattern) {
                val vm: SummaryViewModel = viewModel(
                    factory = simpleFactory {
                        SummaryViewModel(container.repository, container.selectedMonthFlow)
                    }
                )
                val uiState by vm.uiState.collectAsStateWithLifecycle()
                SummaryScreen(
                    uiState = uiState,
                    onPreviousMonth = vm::previousMonth,
                    onNextMonth = vm::nextMonth,
                    onBreakdownTypeChange = vm::setBreakdownType
                )
            }

            composable(Route.AddTransaction.pattern) {
                val vm: TransactionFormViewModel = viewModel(
                    factory = simpleFactory {
                        TransactionFormViewModel(container.repository, editingTransactionId = null)
                    }
                )
                val uiState by vm.uiState.collectAsStateWithLifecycle()
                TransactionFormScreen(
                    uiState = uiState,
                    events = vm.events,
                    onTypeChange = vm::onTypeChange,
                    onAmountChange = vm::onAmountChange,
                    onCategorySelect = vm::onCategorySelect,
                    onNoteChange = vm::onNoteChange,
                    onDateSelect = vm::onDateSelect,
                    onSave = vm::save,
                    onDelete = vm::delete,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Route.EditTransaction.pattern,
                arguments = listOf(navArgument(Route.EditTransaction.ARG_ID) { type = NavType.LongType })
            ) { entry ->
                val transactionId = entry.arguments?.getLong(Route.EditTransaction.ARG_ID)
                val vm: TransactionFormViewModel = viewModel(
                    factory = simpleFactory {
                        TransactionFormViewModel(container.repository, editingTransactionId = transactionId)
                    }
                )
                val uiState by vm.uiState.collectAsStateWithLifecycle()
                TransactionFormScreen(
                    uiState = uiState,
                    events = vm.events,
                    onTypeChange = vm::onTypeChange,
                    onAmountChange = vm::onAmountChange,
                    onCategorySelect = vm::onCategorySelect,
                    onNoteChange = vm::onNoteChange,
                    onDateSelect = vm::onDateSelect,
                    onSave = vm::save,
                    onDelete = vm::delete,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Route.Settings.pattern) {
                val vm: SettingsViewModel = viewModel(
                    factory = simpleFactory {
                        SettingsViewModel(container.backupManager)
                    }
                )
                val uiState by vm.uiState.collectAsStateWithLifecycle()
                SettingsScreen(
                    uiState = uiState,
                    feedbackEvents = vm.feedbackEvents,
                    onExport = vm::exportBackup,
                    onPrepareImport = vm::prepareImport,
                    onConfirmRestore = vm::confirmRestore,
                    onDismissRestore = vm::dismissRestoreDialog,
                    onOpenCategories = { navController.navigate(Route.Categories.pattern) },
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Route.Categories.pattern) {
                val vm: CategoryManagementViewModel = viewModel(
                    factory = simpleFactory {
                        CategoryManagementViewModel(container.repository)
                    }
                )
                val uiState by vm.uiState.collectAsStateWithLifecycle()
                CategoryManagementScreen(
                    uiState = uiState,
                    feedbackEvents = vm.feedbackEvents,
                    onSelectType = vm::selectType,
                    onAddCategory = vm::addCategory,
                    onRenameCategory = vm::renameCategory,
                    onDeleteCategory = vm::deleteCategory,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}

private inline fun <reified T : ViewModel> simpleFactory(
    crossinline create: () -> T
): ViewModelProvider.Factory {
    return object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = create() as VM
    }
}

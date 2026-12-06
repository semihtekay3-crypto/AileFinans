package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.configureAppCheck
import com.example.data.local.FinanceDatabase
import com.example.data.model.SavingsGoal
import com.example.data.model.ThemeMode
import com.example.data.repository.AiFinanceRepository
import com.example.data.repository.FamilyFinanceRepository
import com.example.data.repository.MarketDataRepository
import com.example.data.repository.SettingsRepository
import com.example.ui.components.AddAssetDialog
import com.example.ui.components.AddExpenseDialog
import com.example.ui.components.AddGoalDialog
import com.example.ui.components.AddInstallmentDialog
import com.example.ui.components.EditPrimaryGoalBudgetDialog
import com.example.ui.components.FamilyProfileDialog
import com.example.ui.components.MacroOverridesDialog
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AssetsScreen
import com.example.ui.screens.BudgetScreen
import com.example.ui.screens.EconomyScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AileFinansTheme
import com.example.ui.viewmodel.FinanceUiState
import com.example.ui.viewmodel.FinanceViewModel

private enum class AppDestination(
    val routeId: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    BUDGET("budget", R.string.nav_budget, Icons.Rounded.PieChart, Icons.Outlined.PieChart),
    ECONOMY("economy", R.string.nav_economy, Icons.Rounded.ShowChart, Icons.Outlined.ShowChart),
    ASSETS("assets", R.string.nav_assets, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    GOALS("goals", R.string.nav_goals, Icons.Rounded.Flag, Icons.Outlined.Flag),
    AI("ai", R.string.nav_ai, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE any UI, ViewModels, or Firebase AI calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val settingsRepo = remember(context) { SettingsRepository(context.applicationContext) }
            val themeMode by settingsRepo.themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)

            AileFinansTheme(themeMode = themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FinanceAppShell(settingsRepository = settingsRepo)
                }
            }
        }
    }
}

@Composable
private fun FinanceAppShell(
    settingsRepository: SettingsRepository
) {
    val viewModel: FinanceViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val database = FinanceDatabase.getInstance(app)
                FinanceViewModel(
                    financeRepository = FamilyFinanceRepository(database.financeDao()),
                    settingsRepository = settingsRepository,
                    marketRepository = MarketDataRepository(),
                    aiRepository = AiFinanceRepository()
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val aiConfig by viewModel.aiProviderConfig.collectAsStateWithLifecycle()
    val macroOverrides by viewModel.macroOverrides.collectAsStateWithLifecycle()
    val isRefreshingMarket by viewModel.isRefreshingMarket.collectAsStateWithLifecycle()
    val chatState by viewModel.chatState.collectAsStateWithLifecycle()
    val macroBriefing by viewModel.macroBriefing.collectAsStateWithLifecycle()
    val apiTestState by viewModel.apiTestState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        if (!snackbarMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMessage!!)
            viewModel.clearSnackbar()
        }
    }

    var currentDestination by remember { mutableStateOf(AppDestination.HOME) }
    var showSettings by remember { mutableStateOf(false) }

    // Dialog states
    var showProfileDialog by remember { mutableStateOf(false) }
    var showPrimaryBudgetDialog by remember { mutableStateOf(false) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var showInstallmentDialog by remember { mutableStateOf(false) }
    var showAssetDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    var showMacroDialog by remember { mutableStateOf(false) }

    if (currentDestination != AppDestination.HOME && !showSettings) {
        BackHandler {
            currentDestination = AppDestination.HOME
        }
    }

    if (showSettings) {
        SettingsScreen(
            themeMode = themeMode,
            aiConfig = aiConfig,
            apiTestState = apiTestState,
            onSelectTheme = viewModel::setThemeMode,
            onSaveAiConfig = viewModel::saveAiProviderConfig,
            onResetAiConfig = viewModel::resetAiProviderToBuiltin,
            onTestAiConfig = viewModel::testAiProvider,
            onBack = { showSettings = false }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        val mainContent: @Composable (Modifier) -> Unit = { contentModifier ->
            when (val state = uiState) {
                is FinanceUiState.Loading -> {
                    Box(
                        modifier = contentModifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "Aile finans verileriniz hazırlanıyor...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is FinanceUiState.Error -> {
                    Box(
                        modifier = contentModifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Veriler yüklenemedi",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = { viewModel.refreshMarketData() }) {
                                Text(stringResource(R.string.retry))
                            }
                        }
                    }
                }

                is FinanceUiState.Ready -> {
                    when (currentDestination) {
                        AppDestination.HOME -> HomeScreen(
                            snapshot = state.snapshot,
                            themeMode = themeMode,
                            aiConfig = aiConfig,
                            onToggleTheme = {
                                val next = when (themeMode) {
                                    ThemeMode.DARK -> ThemeMode.LIGHT
                                    else -> ThemeMode.DARK
                                }
                                viewModel.setThemeMode(next)
                            },
                            onOpenSettings = { showSettings = true },
                            onEditProfile = { showProfileDialog = true },
                            onAddExpense = { showExpenseDialog = true },
                            onAddAsset = { showAssetDialog = true },
                            onOpenGoals = { currentDestination = AppDestination.GOALS },
                            onOpenAi = { currentDestination = AppDestination.AI },
                            modifier = contentModifier
                        )

                        AppDestination.BUDGET -> BudgetScreen(
                            snapshot = state.snapshot,
                            transactions = state.transactions,
                            installments = state.installments,
                            onEditIncome = { showProfileDialog = true },
                            onAddExpense = { showExpenseDialog = true },
                            onDeleteExpense = viewModel::deleteTransaction,
                            onAddInstallment = { showInstallmentDialog = true },
                            onMarkInstallmentPaid = viewModel::markInstallmentPaid,
                            onDeleteInstallment = viewModel::deleteInstallment,
                            modifier = contentModifier
                        )

                        AppDestination.ECONOMY -> EconomyScreen(
                            snapshot = state.snapshot,
                            isRefreshingMarket = isRefreshingMarket,
                            macroBriefing = macroBriefing,
                            onRefreshMarket = viewModel::refreshMarketData,
                            onEditMacroRates = { showMacroDialog = true },
                            onGenerateMacroBriefing = viewModel::requestMacroBriefing,
                            modifier = contentModifier
                        )

                        AppDestination.ASSETS -> AssetsScreen(
                            snapshot = state.snapshot,
                            onAddAsset = { showAssetDialog = true },
                            onDeleteAsset = viewModel::deleteAsset,
                            modifier = contentModifier
                        )

                        AppDestination.GOALS -> GoalsScreen(
                            snapshot = state.snapshot,
                            goals = state.goals,
                            onEditPrimaryBudget = { showPrimaryBudgetDialog = true },
                            onQuickUpdatePrimaryBudget = viewModel::updatePrimaryGoalBudget,
                            onAddGoal = {
                                editingGoal = null
                                showGoalDialog = true
                            },
                            onEditGoal = { goal ->
                                editingGoal = goal
                                showGoalDialog = true
                            },
                            onDeleteGoal = viewModel::deleteGoal,
                            modifier = contentModifier
                        )

                        AppDestination.AI -> AiAssistantScreen(
                            chatState = chatState,
                            aiConfig = aiConfig,
                            onSendPrompt = viewModel::sendChatPrompt,
                            onApplyPendingAction = viewModel::applyPendingAiAction,
                            onOpenSettings = { showSettings = true },
                            modifier = contentModifier
                        )
                    }

                    // Active Modal Dialogs
                    if (showProfileDialog) {
                        FamilyProfileDialog(
                            profile = state.snapshot.profile,
                            onDismiss = { showProfileDialog = false },
                            onSave = viewModel::saveFamilyProfile
                        )
                    }
                    if (showPrimaryBudgetDialog) {
                        EditPrimaryGoalBudgetDialog(
                            profile = state.snapshot.profile,
                            onDismiss = { showPrimaryBudgetDialog = false },
                            onSave = viewModel::updatePrimaryGoalBudget
                        )
                    }
                    if (showExpenseDialog) {
                        AddExpenseDialog(
                            onDismiss = { showExpenseDialog = false },
                            onSave = viewModel::addTransaction
                        )
                    }
                    if (showInstallmentDialog) {
                        AddInstallmentDialog(
                            onDismiss = { showInstallmentDialog = false },
                            onSave = viewModel::addInstallment
                        )
                    }
                    if (showAssetDialog) {
                        AddAssetDialog(
                            market = state.snapshot.market,
                            onDismiss = { showAssetDialog = false },
                            onSave = viewModel::addAsset
                        )
                    }
                    if (showGoalDialog) {
                        val targetEdit = editingGoal
                        AddGoalDialog(
                            initialGoal = targetEdit,
                            onDismiss = {
                                showGoalDialog = false
                                editingGoal = null
                            },
                            onSave = { title, category, targetTry, currentTry, inflationPct ->
                                if (targetEdit != null) {
                                    viewModel.updateGoal(
                                        goalId = targetEdit.id,
                                        title = title,
                                        category = category,
                                        targetAmountTry = targetTry,
                                        currentAmountTry = currentTry,
                                        annualPriceInflationPct = inflationPct
                                    )
                                } else {
                                    viewModel.addGoal(
                                        title = title,
                                        category = category,
                                        targetAmountTry = targetTry,
                                        currentAmountTry = currentTry,
                                        annualPriceInflationPct = inflationPct
                                    )
                                }
                            }
                        )
                    }
                    if (showMacroDialog) {
                        MacroOverridesDialog(
                            current = macroOverrides,
                            onDismiss = { showMacroDialog = false },
                            onSave = viewModel::updateMacroOverrides
                        )
                    }
                }
            }
        }

        if (useNavRail) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        AppDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${dest.routeId}")
                            )
                        }
                    }
                    mainContent(Modifier.weight(1f))
                }
            }
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${dest.routeId}")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                mainContent(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(innerPadding)
                )
            }
        }
    }
}

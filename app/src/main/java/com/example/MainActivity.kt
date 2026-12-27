package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ThemeMode
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.MainViewModel
import com.example.ui.components.QuickChatEntrySheet
import com.example.ui.components.TransactionEditorSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PocketsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.DoItAbieTheme
import com.example.ui.theme.DoItTheme

enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("Beranda", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    POCKETS("Kantong", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_pockets"),
    TRANSACTIONS("Transaksi", Icons.Rounded.SwapHoriz, Icons.Outlined.SwapHoriz, "nav_transactions"),
    REPORTS("Laporan", Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_reports"),
    SETTINGS("Lainnya", Icons.Rounded.MoreHoriz, Icons.Outlined.MoreHoriz, "nav_settings")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DoItAbieApp()
        }
    }
}

@Composable
fun DoItAbieApp(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()

    val isDark = when (state.preferences.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var editorInitialType by remember { mutableStateOf<TransactionType?>(null) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var openSheetsOnSettings by remember { mutableStateOf(false) }
    var showChatSheet by remember { mutableStateOf(false) }
    var chatInitialPrompt by remember { mutableStateOf("") }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMsg) {
        toastMsg?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    if (currentTab != AppTab.HOME) {
        BackHandler { currentTab = AppTab.HOME }
    }

    DoItAbieTheme(darkTheme = isDark) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = if (isDark) Color(0xFF232D3F) else Color(0xFF141923),
                        contentColor = Color.White,
                        shape = MaterialTheme.shapes.medium
                    )
                }
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = tab == currentTab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = DoItTheme.colors.amberAccent,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = DoItTheme.colors.amberAccent.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize()) {
                when (currentTab) {
                    AppTab.HOME -> HomeScreen(
                        state = state,
                        isDark = isDark,
                        onToggleDarkMode = { viewModel.toggleDarkModeQuick(isDark) },
                        onToggleHideBalances = { viewModel.toggleHideBalances() },
                        onQuickAdd = { type ->
                            editingTransaction = null
                            editorInitialType = type
                        },
                        onOpenChat = { prompt ->
                            chatInitialPrompt = prompt
                            showChatSheet = true
                        },
                        onEditTransaction = { tx ->
                            editingTransaction = tx
                            editorInitialType = TransactionType.fromRaw(tx.type)
                        },
                        onOpenReports = { currentTab = AppTab.REPORTS },
                        onOpenTransactions = { currentTab = AppTab.TRANSACTIONS },
                        onOpenPocketActivity = { pocketId ->
                            viewModel.filterTransactionsByPocket(pocketId)
                            currentTab = AppTab.TRANSACTIONS
                        },
                        onOpenSheetsSettings = {
                            openSheetsOnSettings = true
                            currentTab = AppTab.SETTINGS
                        },
                        onCopyToast = { viewModel.showToast(it) },
                        bottomBarPadding = innerPadding.calculateBottomPadding()
                    )

                    AppTab.POCKETS -> PocketsScreen(
                        state = state,
                        onSavePocket = { viewModel.savePocket(it) },
                        onDeletePocket = { viewModel.deletePocket(it) },
                        onOpenPocketActivity = { pocketId ->
                            viewModel.filterTransactionsByPocket(pocketId)
                            currentTab = AppTab.TRANSACTIONS
                        }
                    )

                    AppTab.TRANSACTIONS -> TransactionsScreen(
                        state = state,
                        onUpdateFilter = { viewModel.updateTxFilter(it) },
                        onAddTransaction = {
                            editingTransaction = null
                            editorInitialType = TransactionType.EXPENSE
                        },
                        onEditTransaction = { tx ->
                            editingTransaction = tx
                            editorInitialType = TransactionType.fromRaw(tx.type)
                        }
                    )

                    AppTab.REPORTS -> ReportsScreen(
                        state = state,
                        onUpdateFilter = { viewModel.updateReportFilter(it) },
                        onEditTransaction = { tx ->
                            editingTransaction = tx
                            editorInitialType = TransactionType.fromRaw(tx.type)
                        },
                        onShareText = { viewModel.buildShareReportText() },
                        onPushReportToSheets = { viewModel.refreshMonthlyReportSheet() },
                        onAddTransaction = {
                            editingTransaction = null
                            editorInitialType = TransactionType.EXPENSE
                        }
                    )

                    AppTab.SETTINGS -> SettingsScreen(
                        state = state,
                        openSheetsInitially = openSheetsOnSettings,
                        onClearOpenSheetsFlag = { openSheetsOnSettings = false },
                        onSetThemeMode = { viewModel.setThemeMode(it) },
                        onSetFamilyName = { viewModel.setFamilyName(it) },
                        onSetMonthlyBudget = { viewModel.setMonthlyBudget(it) },
                        onToggleHideBalances = { viewModel.toggleHideBalances() },
                        onSaveCategory = { viewModel.saveCategory(it) },
                        onDeleteCategory = { viewModel.deleteCategory(it) },
                        onSaveMember = { viewModel.saveMember(it) },
                        onDeleteMember = { viewModel.deleteMember(it) },
                        onSaveSheetsConfig = { url, token, auto -> viewModel.saveSheetsConfig(url, token, auto) },
                        onTestConnection = { url, token -> viewModel.testSheetsConnection(url, token) },
                        onPushAll = { viewModel.pushAllToSheets() },
                        onPullAll = { viewModel.pullAllFromSheets() },
                        onBuildCsv = { viewModel.buildCsvText() },
                        onCopyToast = { viewModel.showToast(it) }
                    )
                }
            }

            if (editorInitialType != null) {
                TransactionEditorSheet(
                    initialType = editorInitialType ?: TransactionType.EXPENSE,
                    existingTransaction = editingTransaction,
                    categories = state.categories,
                    pockets = state.pockets,
                    members = state.members,
                    onDismiss = {
                        editorInitialType = null
                        editingTransaction = null
                    },
                    onSave = { id, date, type, amt, cat, pocket, member, note ->
                        viewModel.saveTransaction(id, date, type, amt, cat, pocket, member, note)
                    },
                    onDelete = { id -> viewModel.deleteTransaction(id) }
                )
            }

            if (showChatSheet) {
                QuickChatEntrySheet(
                    initialPrompt = chatInitialPrompt,
                    categories = state.categories,
                    pockets = state.pockets,
                    members = state.members,
                    onDismiss = {
                        showChatSheet = false
                        chatInitialPrompt = ""
                    },
                    onSubmitTransaction = { date, type, amt, cat, pocket, member, note ->
                        viewModel.saveTransaction(null, date, type, amt, cat, pocket, member, note)
                    }
                )
            }
        }
    }
}

package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TaskAlt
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.EarnHubRepository
import com.example.data.EarningTask
import com.example.data.UiState
import com.example.ui.components.EarnHubBrandRow
import com.example.ui.components.PanelSwitcherPill
import com.example.ui.components.StatusPill
import com.example.ui.screens.AdminApprovalsScreen
import com.example.ui.screens.AdminOverviewScreen
import com.example.ui.screens.AdminTasksScreen
import com.example.ui.screens.AdminUsersScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.UserHomeScreen
import com.example.ui.screens.UserProfileScreen
import com.example.ui.screens.UserTasksScreen
import com.example.ui.screens.UserWalletScreen
import com.example.ui.theme.AdminSlateDeep
import com.example.ui.theme.EarnHubTheme
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMintSoft
import com.example.viewmodel.EarnHubViewModel
import com.example.viewmodel.PanelMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EarnHubTheme {
                AppContent()
            }
        }
    }
}

private enum class UserTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_user_home"),
    TASKS("Tasks", Icons.Rounded.TaskAlt, Icons.Outlined.TaskAlt, "nav_user_tasks"),
    WALLET("Wallet", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_user_wallet"),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_user_profile")
}

private enum class AdminTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    OVERVIEW("Overview", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_admin_overview"),
    TASKS("Tasks", Icons.Rounded.TaskAlt, Icons.Outlined.TaskAlt, "nav_admin_tasks"),
    APPROVALS("Approvals", Icons.Rounded.PendingActions, Icons.Outlined.PendingActions, "nav_admin_approvals"),
    USERS("Users", Icons.Rounded.Group, Icons.Outlined.Group, "nav_admin_users")
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            EarnHubAuthenticatedHost(currentUserId = user.uid)
        }
    }
}

@Composable
private fun EarnHubAuthenticatedHost(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: EarnHubViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                EarnHubViewModel(EarnHubRepository(db), currentUserId)
            }
        }
    )

    val panelMode by viewModel.panelMode.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val config by viewModel.appConfig.collectAsStateWithLifecycle()

    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val activeTasksState by viewModel.activeTasks.collectAsStateWithLifecycle()
    val myClaimsState by viewModel.myClaims.collectAsStateWithLifecycle()
    val myWithdrawalsState by viewModel.myWithdrawals.collectAsStateWithLifecycle()
    val myTxState by viewModel.myTransactions.collectAsStateWithLifecycle()

    val adminTasksState by viewModel.adminTasks.collectAsStateWithLifecycle()
    val adminUsersState by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminClaimsState by viewModel.adminClaims.collectAsStateWithLifecycle()
    val adminWithdrawalsState by viewModel.adminWithdrawals.collectAsStateWithLifecycle()
    val adminIds by viewModel.adminIds.collectAsStateWithLifecycle()

    var userTab by remember { mutableStateOf(UserTab.HOME) }
    var adminTab by remember { mutableStateOf(AdminTab.OVERVIEW) }
    var selectedTask by remember { mutableStateOf<EarningTask?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Handle system Back cleanly across sub-tabs and panel modes
    BackHandler(enabled = panelMode == PanelMode.ADMIN || userTab != UserTab.HOME) {
        if (panelMode == PanelMode.ADMIN) {
            if (adminTab != AdminTab.OVERVIEW) adminTab = AdminTab.OVERVIEW
            else viewModel.switchPanel(PanelMode.USER)
        } else {
            userTab = UserTab.HOME
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val activeTasks = (activeTasksState as? UiState.Success)?.data ?: emptyList()
    val myClaims = (myClaimsState as? UiState.Success)?.data ?: emptyList()
    val myWithdrawals = (myWithdrawalsState as? UiState.Success)?.data ?: emptyList()
    val myTransactions = (myTxState as? UiState.Success)?.data ?: emptyList()

    val adminTasks = (adminTasksState as? UiState.Success)?.data ?: emptyList()
    val adminUsers = (adminUsersState as? UiState.Success)?.data ?: emptyList()
    val adminClaims = (adminClaimsState as? UiState.Success)?.data ?: emptyList()
    val adminWithdrawals = (adminWithdrawalsState as? UiState.Success)?.data ?: emptyList()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EarnHubBrandRow()
                        if (isAdmin) {
                            PanelSwitcherPill(
                                panelMode = panelMode,
                                onSwitch = { mode -> viewModel.switchPanel(mode) }
                            )
                        } else {
                            StatusPill(
                                label = "USER",
                                containerColor = EmeraldMintSoft,
                                contentColor = EmeraldDeep
                            )
                        }
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        if (panelMode == PanelMode.USER) {
                            UserTab.entries.forEach { tab ->
                                val selected = userTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { userTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        } else {
                            AdminTab.entries.forEach { tab ->
                                val selected = adminTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { adminTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        if (panelMode == PanelMode.USER) {
                            UserTab.entries.forEach { tab ->
                                val selected = userTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { userTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) }
                                )
                            }
                        } else {
                            AdminTab.entries.forEach { tab ->
                                val selected = adminTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { adminTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                    ) {
                        if (profileState is UiState.Loading && panelMode == PanelMode.USER) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = if (isAdmin) AdminSlateDeep else EmeraldDeep
                                )
                            }
                        } else {
                            AnimatedContent(
                                targetState = Triple(panelMode, userTab, adminTab),
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "panel_content"
                            ) { (mode, uTab, aTab) ->
                                if (mode == PanelMode.USER) {
                                    when (uTab) {
                                        UserTab.HOME -> UserHomeScreen(
                                            profile = profile,
                                            config = config,
                                            tasks = activeTasks,
                                            claims = myClaims,
                                            transactions = myTransactions,
                                            todayDateKey = viewModel.todayDateKey,
                                            isBusy = isBusy,
                                            onClaimDailyBonus = { viewModel.claimDailyBonus() },
                                            onOpenTasks = { userTab = UserTab.TASKS },
                                            onOpenWallet = { userTab = UserTab.WALLET },
                                            onSelectTask = { task ->
                                                selectedTask = task
                                                userTab = UserTab.TASKS
                                            }
                                        )
                                        UserTab.TASKS -> UserTasksScreen(
                                            profile = profile,
                                            config = config,
                                            tasks = activeTasks,
                                            claims = myClaims,
                                            isBusy = isBusy,
                                            selectedTask = selectedTask,
                                            onSelectTask = { selectedTask = it },
                                            onSubmitClaim = { task, proof ->
                                                viewModel.submitTaskClaim(task, proof)
                                            }
                                        )
                                        UserTab.WALLET -> UserWalletScreen(
                                            profile = profile,
                                            config = config,
                                            withdrawals = myWithdrawals,
                                            transactions = myTransactions,
                                            isBusy = isBusy,
                                            onRequestWithdrawal = { coins, method, dest ->
                                                viewModel.requestWithdrawal(coins, method, dest)
                                            }
                                        )
                                        UserTab.PROFILE -> UserProfileScreen(
                                            profile = profile,
                                            config = config,
                                            isAdmin = isAdmin,
                                            isBusy = isBusy,
                                            onSaveProfile = { name, payout ->
                                                viewModel.updateProfile(name, payout)
                                            },
                                            onSwitchToAdmin = { viewModel.switchPanel(PanelMode.ADMIN) },
                                            onSignOut = {
                                                signOut(
                                                    credentialManager = credentialManager,
                                                    scope = scope
                                                )
                                            }
                                        )
                                    }
                                } else {
                                    when (aTab) {
                                        AdminTab.OVERVIEW -> AdminOverviewScreen(
                                            config = config,
                                            users = adminUsers,
                                            tasks = adminTasks,
                                            claims = adminClaims,
                                            withdrawals = adminWithdrawals,
                                            isBusy = isBusy,
                                            onSaveConfig = { viewModel.saveAppConfig(it) },
                                            onToggleMaintenance = { viewModel.toggleMaintenanceMode(it) },
                                            onSeedStarterTasks = { viewModel.seedStarterTasks() },
                                            onOpenApprovals = { adminTab = AdminTab.APPROVALS },
                                            onOpenTasks = { adminTab = AdminTab.TASKS }
                                        )
                                        AdminTab.TASKS -> AdminTasksScreen(
                                            tasks = adminTasks,
                                            isBusy = isBusy,
                                            onUpsertTask = { viewModel.upsertTask(it) },
                                            onToggleActive = { task, active ->
                                                viewModel.toggleTaskActive(task, active)
                                            },
                                            onDeleteTask = { viewModel.deleteTask(it) },
                                            onSeedStarterTasks = { viewModel.seedStarterTasks() }
                                        )
                                        AdminTab.APPROVALS -> AdminApprovalsScreen(
                                            config = config,
                                            claims = adminClaims,
                                            withdrawals = adminWithdrawals,
                                            isBusy = isBusy,
                                            onReviewClaim = { claim, approve, note ->
                                                viewModel.reviewClaim(claim, approve, note)
                                            },
                                            onReviewWithdrawal = { req, approve, note ->
                                                viewModel.reviewWithdrawal(req, approve, note)
                                            }
                                        )
                                        AdminTab.USERS -> AdminUsersScreen(
                                            currentUserId = currentUserId,
                                            config = config,
                                            users = adminUsers,
                                            adminIds = adminIds,
                                            isBusy = isBusy,
                                            onAdjustCoins = { user, delta, reason ->
                                                viewModel.adjustUserCoins(user, delta, reason)
                                            },
                                            onSetUserStatus = { user, status ->
                                                viewModel.setUserStatus(user, status)
                                            },
                                            onSetAdminRole = { user, grant ->
                                                viewModel.setAdminRole(user, grant)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

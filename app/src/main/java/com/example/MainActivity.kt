package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CredMitraRepository
import com.example.data.configureAppCheck
import com.example.ui.AuthScreen
import com.example.ui.DataUiState
import com.example.ui.MainViewModel
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AdvisorScreen
import com.example.ui.screens.DisputesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileSheet
import com.example.ui.signOutUser
import com.example.ui.theme.CredMitraTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

enum class CredMitraTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Score", Icons.Rounded.Home, Icons.Outlined.Home),
    ACCOUNTS("accounts", "Accounts", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    DISPUTES("disputes", "Disputes", Icons.Rounded.Gavel, Icons.Outlined.Gavel),
    ADVISOR("advisor", "AI Expert", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI, ViewModel, or Firebase call
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            CredMitraTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppContent()
                }
            }
        }
    }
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

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            CredMitraShell(
                currentUserId = uid,
                userEmail = currentUser?.email.orEmpty()
            )
        }
    }
}

@Composable
private fun CredMitraShell(
    currentUserId: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                MainViewModel(repository = CredMitraRepository(context.applicationContext))
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val accountsState by viewModel.accountsState.collectAsStateWithLifecycle()
    val disputesState by viewModel.disputesState.collectAsStateWithLifecycle()
    val historyState by viewModel.scoreHistoryState.collectAsStateWithLifecycle()
    val chatState by viewModel.chatMessagesState.collectAsStateWithLifecycle()
    val healthSummary by viewModel.healthSummary.collectAsStateWithLifecycle()
    val language by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val chatAiState by viewModel.chatAiState.collectAsStateWithLifecycle()
    val disputeDraftState by viewModel.disputeDraftState.collectAsStateWithLifecycle()
    val recoveryPlanState by viewModel.recoveryPlanState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val profile = (profileState as? DataUiState.Success)?.data
    val accounts = (accountsState as? DataUiState.Success)?.data.orEmpty()
    val disputes = (disputesState as? DataUiState.Success)?.data.orEmpty()
    val history = (historyState as? DataUiState.Success)?.data.orEmpty()
    val messages = (chatState as? DataUiState.Success)?.data.orEmpty()

    var currentTab by remember { mutableStateOf(CredMitraTab.HOME) }
    var pendingAdvisorPrompt by remember { mutableStateOf<String?>(null) }
    var showProfileSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val errorCount = healthSummary.detectedIssues.size

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        CredMitraTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (tab == CredMitraTab.DISPUTES && errorCount > 0) {
                                        BadgedBox(badge = { Badge { Text(errorCount.toString()) } }) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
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
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        CredMitraTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (tab == CredMitraTab.DISPUTES && errorCount > 0) {
                                        BadgedBox(badge = { Badge { Text(errorCount.toString()) } }) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        CredMitraTab.HOME -> HomeScreen(
                            profile = profile,
                            accounts = accounts,
                            summary = healthSummary,
                            scoreHistory = history,
                            language = language,
                            isBusy = isBusy,
                            onOpenProfile = { showProfileSheet = true },
                            onLoadSample = viewModel::loadSamplePortfolio,
                            onNavigateAccounts = { currentTab = CredMitraTab.ACCOUNTS },
                            onNavigateDisputes = { currentTab = CredMitraTab.DISPUTES },
                            onNavigateAdvisorWithPrompt = { prompt ->
                                pendingAdvisorPrompt = prompt
                                currentTab = CredMitraTab.ADVISOR
                            },
                            onMarkPaid = viewModel::markAccountPaid,
                            onSaveSnapshot = viewModel::recordCurrentScoreSnapshot
                        )

                        CredMitraTab.ACCOUNTS -> AccountsScreen(
                            accounts = accounts,
                            summary = healthSummary,
                            onSaveAccount = viewModel::saveAccount,
                            onMarkPaid = viewModel::markAccountPaid,
                            onDeleteAccount = viewModel::deleteAccount,
                            onLoadSample = viewModel::loadSamplePortfolio
                        )

                        CredMitraTab.DISPUTES -> DisputesScreen(
                            summary = healthSummary,
                            disputes = disputes,
                            draftState = disputeDraftState,
                            onGenerateLetter = viewModel::generateDisputeLetter,
                            onResetDraft = viewModel::resetDisputeDraft,
                            onSaveDispute = viewModel::saveDisputeCase,
                            onAdvanceStatus = viewModel::advanceDisputeStatus,
                            onDeleteDispute = viewModel::deleteDispute
                        )

                        CredMitraTab.ADVISOR -> AdvisorScreen(
                            messages = messages,
                            chatAiState = chatAiState,
                            recoveryPlanState = recoveryPlanState,
                            language = language,
                            pendingPrompt = pendingAdvisorPrompt,
                            onConsumePendingPrompt = { pendingAdvisorPrompt = null },
                            onSelectLanguage = viewModel::setLanguage,
                            onSendMessage = viewModel::sendAdvisorMessage,
                            onClearChat = viewModel::clearChat,
                            onGenerateRecoveryPlan = viewModel::generateRecoveryPlan,
                            onResetRecoveryPlan = viewModel::resetRecoveryPlan
                        )
                    }
                }
            }
        }
    }

    if (showProfileSheet) {
        ProfileSheet(
            profile = profile,
            userEmail = userEmail,
            currentLanguage = language,
            onSave = viewModel::updateProfileDetails,
            onSignOut = { signOutUser(credentialManager, scope) },
            onDismiss = { showProfileSheet = false }
        )
    }
}

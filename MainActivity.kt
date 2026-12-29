package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.AmbientBackdrop
import com.example.ui.components.PinPromptDialog
import com.example.ui.navigation.AppRoute
import com.example.ui.navigation.topLevelDestinations
import com.example.ui.screens.AboutPrivacyScreen
import com.example.ui.screens.CustomBlocklistScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DnsSetupScreen
import com.example.ui.screens.FocusModeScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PermissionExplanationScreen
import com.example.ui.screens.PinSetupScreen
import com.example.ui.screens.ProtectionStatusScreen
import com.example.ui.screens.SecurityCenterScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.TrustedAdultScreen
import com.example.firebase.configureAppCheck
import com.example.ui.screens.motiva.MotivaChatScreen
import com.example.ui.screens.motiva.MotivaFloatingButton
import com.example.ui.screens.motiva.MotivaSettingsScreen
import com.example.ui.screens.motiva.MotivaVoiceScreen
import com.example.ui.screens.streak.PersonalStreakScreen
import com.example.ui.theme.SaveYourselfTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MotivaViewModel
import com.example.ui.viewmodel.PersonalStreakViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before any UI or ViewModel creation
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val streakViewModel: PersonalStreakViewModel = viewModel()
            val motivaViewModel: MotivaViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            SaveYourselfTheme(themeMode = uiState.settings.themeMode) {
                SaveYourselfRoot(
                    viewModel = viewModel,
                    streakViewModel = streakViewModel,
                    motivaViewModel = motivaViewModel
                )
            }
        }
    }
}

@Composable
fun SaveYourselfRoot(
    viewModel: MainViewModel,
    streakViewModel: PersonalStreakViewModel,
    motivaViewModel: MotivaViewModel
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val streakState by streakViewModel.uiState.collectAsStateWithLifecycle()
    val motivaState by motivaViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showChrome = currentRoute in topLevelDestinations.map { it.route.route }

    // Optional PIN gate before opening Security-sensitive routes when PIN is active
    var pendingPinRoute by remember { mutableStateOf<String?>(null) }
    var pinDialogError by remember { mutableStateOf<String?>(null) }

    fun navigateProtected(route: String) {
        if (uiState.settings.pinEnabled &&
            (route == AppRoute.PinSetup.route || route == AppRoute.TrustedAdult.route)
        ) {
            pinDialogError = null
            pendingPinRoute = route
        } else {
            navController.navigate(route)
        }
    }

    LaunchedEffect(uiState.snackMessage) {
        uiState.snackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnack()
        }
    }

    LaunchedEffect(streakState.feedbackMessage) {
        streakState.feedbackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            streakViewModel.clearFeedback()
        }
    }

    LaunchedEffect(motivaState.feedbackMessage) {
        motivaState.feedbackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            motivaViewModel.clearFeedback()
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(AppRoute.Dashboard.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        AmbientBackdrop {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0f),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (currentRoute == AppRoute.Dashboard.route) {
                        MotivaFloatingButton(
                            onClick = { navController.navigate(AppRoute.MotivaChat.route) }
                        )
                    }
                },
                bottomBar = {
                    if (showChrome && !useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            topLevelDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag(dest.testTag)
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
                    if (showChrome && useRail) {
                        NavigationRail(
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets(0.dp)),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            topLevelDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = AppRoute.Splash.route,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(AppRoute.Splash.route) {
                            SplashScreen(
                                settingsLoaded = uiState.settingsLoaded,
                                onboardingCompleted = uiState.settings.onboardingCompleted,
                                permissionExplained = uiState.settings.permissionExplained,
                                onNavigateNext = { isDashboard, needsPermissions ->
                                    val target = when {
                                        isDashboard -> AppRoute.Dashboard.route
                                        needsPermissions -> AppRoute.Permissions.route
                                        else -> AppRoute.Onboarding.route
                                    }
                                    navController.navigate(target) {
                                        popUpTo(AppRoute.Splash.route) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(AppRoute.Onboarding.route) {
                            OnboardingScreen(
                                onComplete = {
                                    viewModel.completeOnboarding()
                                    navController.navigate(AppRoute.Permissions.route) {
                                        popUpTo(AppRoute.Onboarding.route) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(AppRoute.Permissions.route) {
                            PermissionExplanationScreen(
                                onContinue = {
                                    viewModel.markPermissionExplained()
                                    navController.navigate(AppRoute.Dashboard.route) {
                                        popUpTo(AppRoute.Permissions.route) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(AppRoute.Dashboard.route) {
                            DashboardScreen(
                                uiState = uiState,
                                streakState = streakState,
                                onRunCheck = viewModel::runDnsVerification,
                                onOpenDnsSetup = { navigateTopLevel(AppRoute.DnsSetup.route) },
                                onOpenProtectionStatus = { navController.navigate(AppRoute.ProtectionStatus.route) },
                                onOpenCustomBlocklist = { navController.navigate(AppRoute.CustomBlocklist.route) },
                                onOpenSecurityCenter = { navController.navigate(AppRoute.SecurityCenter.route) },
                                onOpenTrustedAdult = { navigateProtected(AppRoute.TrustedAdult.route) },
                                onOpenPersonalStreak = { navController.navigate(AppRoute.PersonalStreak.route) },
                                onOpenFocusMode = { navigateTopLevel(AppRoute.FocusMode.route) },
                                onOpenStatistics = { navigateTopLevel(AppRoute.Statistics.route) },
                                onOpenNotifications = { navController.navigate(AppRoute.Notifications.route) },
                                onOpenSettings = { navigateTopLevel(AppRoute.Settings.route) },
                                onOpenMotivaChat = { navController.navigate(AppRoute.MotivaChat.route) }
                            )
                        }

                        composable(AppRoute.DnsSetup.route) {
                            DnsSetupScreen(
                                uiState = uiState,
                                onSelectProvider = viewModel::selectDnsProvider,
                                onToggleMonitoring = viewModel::setProtectionIntent,
                                onVerifyNow = viewModel::runDnsVerification,
                                onOpenProtectionStatus = { navController.navigate(AppRoute.ProtectionStatus.route) },
                                onShowMessage = viewModel::showMessage,
                                onBack = null
                            )
                        }

                        composable(AppRoute.ProtectionStatus.route) {
                            ProtectionStatusScreen(
                                uiState = uiState,
                                onRunCheck = viewModel::runDnsVerification,
                                onOpenDnsSetup = { navigateTopLevel(AppRoute.DnsSetup.route) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppRoute.CustomBlocklist.route) {
                            CustomBlocklistScreen(
                                uiState = uiState,
                                onAddRule = viewModel::addDomainRule,
                                onApproveRule = viewModel::approveDomainRule,
                                onDeleteRule = viewModel::deleteDomainRule,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppRoute.SecurityCenter.route) {
                            SecurityCenterScreen(
                                uiState = uiState,
                                onOpenPinSetup = { navigateProtected(AppRoute.PinSetup.route) },
                                onOpenTrustedAdult = { navigateProtected(AppRoute.TrustedAdult.route) },
                                onOpenNotifications = { navController.navigate(AppRoute.Notifications.route) },
                                onOpenProtectionStatus = { navController.navigate(AppRoute.ProtectionStatus.route) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppRoute.PinSetup.route) {
                            PinSetupScreen(
                                uiState = uiState,
                                onSetupPin = viewModel::setupUserPin,
                                onVerifyPin = viewModel::verifyUserPin,
                                onVerifyGuardianPin = viewModel::verifyGuardianPin,
                                onRemovePin = viewModel::removeUserPin,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppRoute.TrustedAdult.route) {
                            TrustedAdultScreen(
                                uiState = uiState,
                                onSetupGuardian = viewModel::setupGuardian,
                                onUpdateRules = viewModel::updateGuardianPermissions,
                                onVerifyGuardianPin = viewModel::verifyGuardianPin,
                                onRemoveGuardian = viewModel::removeGuardian,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppRoute.FocusMode.route) {
                            FocusModeScreen(
                                uiState = uiState,
                                onSelectDuration = viewModel::selectFocusDuration,
                                onStartTimer = viewModel::startFocusTimer,
                                onStopTimer = viewModel::stopFocusTimer,
                                onSaveWellbeingPrefs = viewModel::updateWellbeingPrefs,
                                onBack = null
                            )
                        }

                        composable(AppRoute.PersonalStreak.route) {
                            PersonalStreakScreen(
                                state = streakState,
                                onStartTracking = streakViewModel::startTracking,
                                onUpdateGoalDays = streakViewModel::updateGoalDays,
                                onUpdateLastResetDate = streakViewModel::updateLastResetDate,
                                onFreshStartReset = streakViewModel::performFreshStartReset,
                                onToggleTodayCheckIn = streakViewModel::toggleTodayCheckIn,
                                onPrevMonth = { streakViewModel.shiftCalendarMonth(-1) },
                                onNextMonth = { streakViewModel.shiftCalendarMonth(1) },
                                onCycleMotivation = streakViewModel::cycleMotivation,
                                onDeletePeriod = streakViewModel::deletePeriod,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppRoute.Statistics.route) {
                            StatisticsScreen(
                                uiState = uiState,
                                onOpenProtectionStatus = { navController.navigate(AppRoute.ProtectionStatus.route) },
                                onBack = null
                            )
                        }

                        composable(AppRoute.Notifications.route) {
                            NotificationsScreen(
                                uiState = uiState,
                                onUpdateNotificationPrefs = viewModel::setNotificationPrefs,
                                onSendTestNotification = { viewModel.sendTestProtectionNotification(context) },
                                onMarkAllRead = viewModel::markAllEventsRead,
                                onClearAll = viewModel::clearAllEvents,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppRoute.Settings.route) {
                            SettingsScreen(
                                uiState = uiState,
                                onSetThemeMode = viewModel::setThemeMode,
                                onOpenDnsSetup = { navigateTopLevel(AppRoute.DnsSetup.route) },
                                onOpenCustomBlocklist = { navController.navigate(AppRoute.CustomBlocklist.route) },
                                onOpenSecurityCenter = { navController.navigate(AppRoute.SecurityCenter.route) },
                                onOpenPinSetup = { navigateProtected(AppRoute.PinSetup.route) },
                                onOpenTrustedAdult = { navigateProtected(AppRoute.TrustedAdult.route) },
                                onOpenNotifications = { navController.navigate(AppRoute.Notifications.route) },
                                onOpenMotivaSettings = { navController.navigate(AppRoute.MotivaSettings.route) },
                                onOpenAboutPrivacy = { navController.navigate(AppRoute.AboutPrivacy.route) },
                                onBack = null
                            )
                        }

                        composable(AppRoute.AboutPrivacy.route) {
                            AboutPrivacyScreen(
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppRoute.MotivaChat.route) {
                            MotivaChatScreen(
                                state = motivaState,
                                onDraftChange = motivaViewModel::updateDraft,
                                onSend = { text -> motivaViewModel.sendMessage(text, speakReplyWhenDone = false) },
                                onRegenerate = motivaViewModel::regenerateLastReply,
                                onSelectMode = motivaViewModel::selectCoachingMode,
                                onNewChat = motivaViewModel::startNewChat,
                                onSelectConversation = motivaViewModel::selectConversation,
                                onDeleteConversation = motivaViewModel::deleteConversation,
                                onClearAllHistory = motivaViewModel::clearAllHistory,
                                onSearchQueryChange = motivaViewModel::updateSearchQuery,
                                onStartVoiceCapture = { motivaViewModel.startVoiceCapture(autoSend = false) },
                                onStopVoiceCapture = motivaViewModel::stopVoiceCapture,
                                onSpeakMessage = motivaViewModel::speakMessage,
                                onPauseResumeSpeech = motivaViewModel::pauseOrResumeSpeech,
                                onStopSpeech = motivaViewModel::stopSpeech,
                                onOpenVoiceMode = { navController.navigate(AppRoute.MotivaVoice.route) },
                                onOpenSettings = { navController.navigate(AppRoute.MotivaSettings.route) },
                                onShowFeedback = motivaViewModel::showFeedback,
                                onDismissError = motivaViewModel::clearError,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppRoute.MotivaVoice.route) {
                            MotivaVoiceScreen(
                                state = motivaState,
                                onStartSpeakingTurn = { motivaViewModel.startVoiceCapture(autoSend = true) },
                                onStopListening = motivaViewModel::stopVoiceCapture,
                                onToggleMute = motivaViewModel::toggleMuteVoiceOutput,
                                onStopSpeech = motivaViewModel::stopSpeech,
                                onSwitchToText = { navController.popBackStack() },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppRoute.MotivaSettings.route) {
                            MotivaSettingsScreen(
                                state = motivaState,
                                onUpdateLanguage = motivaViewModel::updateLanguage,
                                onUpdateMode = motivaViewModel::selectCoachingMode,
                                onUpdateResponseLength = motivaViewModel::updateResponseLength,
                                onUpdateEmojiFrequency = motivaViewModel::updateEmojiFrequency,
                                onUpdateVoiceSpeed = motivaViewModel::updateVoiceSpeed,
                                onUpdateVoiceName = motivaViewModel::updateVoiceName,
                                onUpdateContextualEnabled = motivaViewModel::updateContextualEnabled,
                                onSaveOptionalGoal = motivaViewModel::updateOptionalGoal,
                                onClearAllHistory = motivaViewModel::clearAllHistory,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    pendingPinRoute?.let { targetRoute ->
        PinPromptDialog(
            title = "PIN Required",
            description = "Enter your Save Yourself PIN to access protected security settings.",
            errorMessage = pinDialogError,
            onDismiss = { pendingPinRoute = null },
            onSubmit = { pin ->
                val (ok, err) = viewModel.verifyUserPin(pin)
                if (ok) {
                    pendingPinRoute = null
                    pinDialogError = null
                    navController.navigate(targetRoute)
                } else {
                    pinDialogError = err
                }
            }
        )
    }
}

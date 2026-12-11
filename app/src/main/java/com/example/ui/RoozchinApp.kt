package com.example.ui

import android.app.Activity
import android.content.Intent
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.cloud.CloudAuthManager
import com.example.core.cloud.CloudSyncUiState
import com.example.core.cloud.CloudSyncViewModel
import com.example.core.cloud.DriveAuthOutcome
import com.example.core.cloud.FirestoreSyncRepository
import com.example.core.cloud.GoogleDriveBackupManager
import com.example.core.cloud.RemoteAppConfig
import com.example.core.cloud.RemoteAppConfigRepository
import com.example.core.cloud.RemoteConfigState
import com.example.core.cloud.SmsIrOtpManager
import com.example.core.cloud.authStateFlow
import com.example.core.date.CivilDate
import com.example.core.l10n.LocalAppLanguage
import com.example.core.l10n.LocalAppStrings
import com.example.core.l10n.stringsFor
import com.example.core.network.NetworkMonitor
import com.example.data.db.TaskEntity
import com.example.data.db.TaskStatus
import com.example.ui.components.AboutUsDialog
import com.example.ui.components.AccountAuthDialog
import com.example.ui.components.FocusTimerSheet
import com.example.ui.components.ProfileEditorSheet
import com.example.ui.components.RoozchinDatePickerDialog
import com.example.ui.components.TaskEditorSheet
import com.example.ui.screens.AppLockOverlay
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.RestorePreviewDialog
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.RoozchinTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable object TodayRoute
@Serializable object CalendarRoute
@Serializable object GoalsRoute
@Serializable object SettingsRoute

private data class EditorTarget(
    val existingTask: TaskEntity? = null,
    val occurrenceEpochDay: Long? = null,
    val initialDateEpochDay: Long? = CivilDate.today().epochDay,
)

@Composable
fun RoozchinApp(viewModel: RoozchinViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusState by viewModel.focusState.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val strings = remember(prefs.language) { stringsFor(prefs.language) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // Apply FLAG_SECURE when Hide In Recents is enabled
    DisposableEffect(prefs.hideInRecents) {
        val window = (context as? Activity)?.window
        if (prefs.hideInRecents) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose { }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is UiEvent.ShowUndoTaskStatus -> {
                    val res = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = strings.undo,
                        duration = SnackbarDuration.Short,
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        viewModel.restoreTaskStatus(event.task, event.previousStatus)
                    }
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalAppLanguage provides prefs.language,
        LocalAppStrings provides strings,
    ) {
        RoozchinTheme(
            language = prefs.language,
            themeMode = prefs.themeMode,
            accentPalette = prefs.accentPalette,
            density = prefs.density,
            reduceMotion = prefs.reduceMotion,
        ) {
            if (!state.isPrefsLoaded) {
                Box(Modifier.fillMaxSize())
                return@RoozchinTheme
            }

            // App Lock MUST block all screens & notification deep-links before revealing any task details
            if (state.isAppLocked) {
                AppLockOverlay(
                    lockMethod = prefs.lockMethod,
                    appLockManager = viewModel.appLockManager,
                    onSuppressNextAutoLock = viewModel::suppressNextAutoLock,
                    onVerifyCredential = viewModel::verifyLockCredential,
                    onUnlocked = viewModel::unlockApp,
                )
                return@RoozchinTheme
            }

            if (!prefs.onboardingCompleted) {
                OnboardingScreen(
                    onSelectLanguage = viewModel::setLanguage,
                    onFinish = { viewModel.setOnboardingCompleted(true) },
                )
                return@RoozchinTheme
            }

            val navController = rememberNavController()
            val navBackStack by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStack?.destination?.route
            val appScope = rememberCoroutineScope()
            val authUser by remember { Firebase.auth.authStateFlow() }
                .collectAsStateWithLifecycle(initialValue = CloudAuthManager.currentUser())
            val isAnySignedIn = authUser != null || prefs.verifiedPhoneNumber.isNotBlank()
            val signedInLabel = remember(authUser, prefs.verifiedPhoneNumber) {
                authUser?.let { u ->
                    u.email?.takeIf { it.isNotBlank() }
                        ?: u.phoneNumber?.takeIf { it.isNotBlank() }
                        ?: u.displayName?.takeIf { it.isNotBlank() }
                        ?: u.uid.take(8)
                } ?: prefs.verifiedPhoneNumber.takeIf { it.isNotBlank() }
            }

            val networkMonitor = remember(context) { NetworkMonitor(context) }
            val isOnline by remember(networkMonitor) { networkMonitor.observeOnline() }
                .collectAsStateWithLifecycle(initialValue = remember(networkMonitor) { networkMonitor.isOnline() })
            var wasEverOffline by remember { mutableStateOf(false) }

            val smsIrOtpManager = remember { SmsIrOtpManager() }
            val remoteConfigRepo = remember(context) { RemoteAppConfigRepository(context) }
            val remoteConfigState by remember(remoteConfigRepo) { remoteConfigRepo.observeConfigState() }
                .collectAsStateWithLifecycle(initialValue = RemoteConfigState())
            val remoteConfig = remoteConfigState.config

            LaunchedEffect(isOnline) {
                if (!isOnline) {
                    wasEverOffline = true
                    viewModel.showMessage("${strings.noInternetBannerTitle}: ${strings.noInternetBannerBody}")
                } else {
                    val res = remoteConfigRepo.fetchLatestFromServer()
                    if (wasEverOffline) {
                        wasEverOffline = false
                        if (res.isSuccess) {
                            viewModel.showMessage(strings.internetRestoredMsg)
                        }
                    }
                }
            }

            // Silent background Credential Manager auto sign-in on startup when online
            LaunchedEffect(remoteConfig.googleSignInEnabled, isOnline) {
                if (!remoteConfig.googleSignInEnabled || !isOnline) return@LaunchedEffect
                val cm = CredentialManager.create(context)
                CloudAuthManager.attemptAutoSignIn(
                    context = context,
                    credentialManager = cm,
                    onAuthSuccess = { user ->
                        viewModel.syncAuthIdentityToLocalProfileIfEmpty(user.displayName, user.email)
                    },
                    onUnauthenticated = {},
                    scope = appScope,
                )
            }

            var editorTarget by remember { mutableStateOf<EditorTarget?>(null) }
            var rescheduleTarget by remember { mutableStateOf<TaskEntity?>(null) }
            var showFocusSheet by remember { mutableStateOf(false) }
            var showProfileSheet by remember { mutableStateOf(false) }
            var showAccountDialog by remember { mutableStateOf(false) }
            var showAboutDialog by remember { mutableStateOf(false) }
            var goalCreateSignal by remember { mutableIntStateOf(0) }

            val driveManager = remember { GoogleDriveBackupManager() }
            var isDriveBusy by remember { mutableStateOf(false) }
            var drivePromptMode by remember { mutableStateOf<String?>(null) }
            var drivePassphrase by remember { mutableStateOf("") }
            var pendingDriveConsent by remember { mutableStateOf<Pair<String, String>?>(null) }

            fun executeDriveWithToken(mode: String, pass: String, accessToken: String) {
                appScope.launch {
                    isDriveBusy = true
                    try {
                        if (mode == "DRIVE_UPLOAD") {
                            val bytes = viewModel.createEncryptedBackupBytesForCloud(pass)
                            if (bytes == null) {
                                viewModel.showMessage(strings.restoreWrongPasswordOrCorrupt)
                            } else {
                                val res = driveManager.uploadEncryptedBackup(accessToken, bytes)
                                if (res.isSuccess) {
                                    viewModel.markBackupTimestampNow()
                                    viewModel.showMessage(strings.driveUploadSuccessMsg)
                                } else {
                                    viewModel.showMessage(strings.driveActionFailedMsg)
                                }
                            }
                        } else {
                            val res = driveManager.downloadLatestEncryptedBackup(accessToken)
                            if (res.isFailure) {
                                viewModel.showMessage(strings.driveActionFailedMsg)
                            } else {
                                val downloaded = res.getOrNull()
                                if (downloaded == null) {
                                    viewModel.showMessage(strings.driveRestoreNoFileMsg)
                                } else {
                                    viewModel.inspectBackupBytesForRestore(
                                        bytes = downloaded,
                                        passphrase = pass,
                                        errorMsg = strings.restoreWrongPasswordOrCorrupt,
                                    )
                                    showAccountDialog = false
                                }
                            }
                        }
                    } finally {
                        isDriveBusy = false
                    }
                }
            }

            val driveResolutionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartIntentSenderForResult(),
            ) { result ->
                val pending = pendingDriveConsent
                pendingDriveConsent = null
                val activity = context as? Activity
                if (result.resultCode == Activity.RESULT_OK && pending != null && activity != null) {
                    val token = driveManager.extractTokenFromResolutionIntent(activity, result.data)
                    if (!token.isNullOrBlank()) {
                        executeDriveWithToken(pending.first, pending.second, token)
                        return@rememberLauncherForActivityResult
                    }
                }
                isDriveBusy = false
                if (result.resultCode != Activity.RESULT_CANCELED) {
                    viewModel.showMessage(strings.driveActionFailedMsg)
                }
            }

            fun startDriveFlow(mode: String, pass: String) {
                if (!networkMonitor.isOnline()) {
                    viewModel.showMessage(strings.noInternetActionError)
                    return
                }
                val activity = context as? Activity
                if (activity == null) {
                    viewModel.showMessage(strings.driveActionFailedMsg)
                    return
                }
                if (pass.length < 4) {
                    viewModel.showMessage(strings.backupPasswordHint)
                    return
                }
                appScope.launch {
                    isDriveBusy = true
                    when (val outcome = driveManager.authorizeDriveAccess(activity)) {
                        is DriveAuthOutcome.Authorized -> {
                            executeDriveWithToken(mode, pass, outcome.accessToken)
                        }
                        is DriveAuthOutcome.NeedsResolution -> {
                            pendingDriveConsent = mode to pass
                            viewModel.suppressNextAutoLock()
                            runCatching {
                                driveResolutionLauncher.launch(
                                    IntentSenderRequest.Builder(outcome.pendingIntent.intentSender).build()
                                )
                            }.onFailure {
                                pendingDriveConsent = null
                                isDriveBusy = false
                                viewModel.showMessage(strings.driveActionFailedMsg)
                            }
                        }
                        is DriveAuthOutcome.Failed -> {
                            isDriveBusy = false
                            viewModel.showMessage(strings.driveActionFailedMsg)
                        }
                    }
                }
            }

            // Strictly auth-gated, UID-keyed CloudSyncViewModel
            val activeCloudVm: CloudSyncViewModel? = if (authUser != null) {
                val uid = authUser!!.uid
                key(uid) {
                    viewModel<CloudSyncViewModel>(
                        key = uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val dbId = app.getString(com.example.R.string.firestore_database_id)
                                val db = FirebaseFirestore.getInstance(dbId)
                                CloudSyncViewModel(FirestoreSyncRepository(db), uid)
                            }
                        }
                    )
                }
            } else null

            val cloudState: CloudSyncUiState? = activeCloudVm?.cloudState?.collectAsStateWithLifecycle()?.value
            val isCloudBusy = activeCloudVm?.isBusy?.collectAsStateWithLifecycle()?.value ?: false

            // Open deep-linked task from notification ONLY after unlocked & onboarded
            LaunchedEffect(state.pendingDeepLinkTaskId, state.tasks, state.isAppLocked) {
                val deepId = state.pendingDeepLinkTaskId
                if (!state.isAppLocked && deepId != null) {
                    val matched = state.tasks.firstOrNull { it.id == deepId }
                    if (matched != null) {
                        editorTarget = EditorTarget(existingTask = matched)
                        viewModel.setPendingDeepLinkTask(null)
                    }
                }
            }

            val isOnGoals = currentRoute?.contains("GoalsRoute") == true
            val quickAddDescription = if (isOnGoals) strings.addGoal else strings.addTask

            val openQuickAdd: () -> Unit = {
                if (isOnGoals) {
                    goalCreateSignal++
                } else {
                    val prefillDay = if (currentRoute?.contains("CalendarRoute") == true) {
                        state.selectedCalendarDay.epochDay
                    } else {
                        CivilDate.today().epochDay
                    }
                    editorTarget = EditorTarget(initialDateEpochDay = prefillDay)
                }
            }

            val navigateToRoute: (Any) -> Unit = { routeObj ->
                navController.navigate(routeObj) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            val destinations = listOf(
                Triple(TodayRoute, strings.navToday, Icons.Filled.Today to Icons.Outlined.Today),
                Triple(CalendarRoute, strings.navCalendar, Icons.Filled.CalendarMonth to Icons.Outlined.CalendarMonth),
                Triple(GoalsRoute, strings.navGoals, Icons.Filled.Flag to Icons.Outlined.Flag),
                Triple(SettingsRoute, strings.navSettings, Icons.Filled.Settings to Icons.Outlined.Settings),
            )

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    floatingActionButton = {
                        if (isWideScreen) {
                            FloatingActionButton(
                                onClick = openQuickAdd,
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("fab_quick_add"),
                            ) {
                                Icon(Icons.Default.Add, contentDescription = quickAddDescription)
                            }
                        }
                    },
                    bottomBar = {
                        if (!isWideScreen) {
                            // Image 1 Screen 2 Bottom Navigation Bar with Centered Elevated Mint '+' FAB
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 10.dp,
                                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bottom_nav_bar"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                ) {
                                    // First 2 items: Today, Calendar
                                    destinations.take(2).forEach { (routeObj, label, icons) ->
                                        val routeName = routeObj::class.qualifiedName.orEmpty()
                                        val selected = currentRoute == routeName
                                        BottomBarNavButton(
                                            selected = selected,
                                            label = label,
                                            icon = if (selected) icons.first else icons.second,
                                            onClick = { navigateToRoute(routeObj) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("nav_${routeObj::class.simpleName}"),
                                        )
                                    }

                                    // Center Floating Mint '+' Button (creates Goal when on Goals tab, Task otherwise)
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        FloatingActionButton(
                                            onClick = openQuickAdd,
                                            shape = CircleShape,
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                                            modifier = Modifier
                                                .size(54.dp)
                                                .testTag("fab_quick_add"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = quickAddDescription,
                                                modifier = Modifier.size(26.dp),
                                            )
                                        }
                                    }

                                    // Last 2 items: Goals, Settings
                                    destinations.drop(2).forEach { (routeObj, label, icons) ->
                                        val routeName = routeObj::class.qualifiedName.orEmpty()
                                        val selected = currentRoute == routeName
                                        BottomBarNavButton(
                                            selected = selected,
                                            label = label,
                                            icon = if (selected) icons.first else icons.second,
                                            onClick = { navigateToRoute(routeObj) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("nav_${routeObj::class.simpleName}"),
                                        )
                                    }
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        if (isWideScreen) {
                            NavigationRail {
                                destinations.forEach { (routeObj, label, icons) ->
                                    val routeName = routeObj::class.qualifiedName.orEmpty()
                                    val selected = currentRoute == routeName
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateToRoute(routeObj) },
                                        icon = {
                                            Icon(
                                                if (selected) icons.first else icons.second,
                                                contentDescription = label,
                                            )
                                        },
                                        label = { Text(label) },
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = TodayRoute,
                            modifier = Modifier.weight(1f),
                        ) {
                            composable<TodayRoute> {
                                val filtered = remember(state.tasks, state.filter) {
                                    viewModel.filteredTasks(state)
                                }
                                TodayScreen(
                                    state = state,
                                    filteredTasks = filtered,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onPriorityFilter = viewModel::updatePriorityFilter,
                                    onStatusFilter = viewModel::updateStatusFilter,
                                    onGoalFilter = viewModel::updateGoalFilter,
                                    onSortChange = viewModel::updateSortOption,
                                    onClearFilters = viewModel::clearFilters,
                                    onToggleTask = { viewModel.toggleTaskOrOccurrence(it) },
                                    onEditTask = { editorTarget = EditorTarget(existingTask = it) },
                                    onRescheduleTask = { rescheduleTarget = it },
                                    onArchiveTask = { viewModel.archiveTask(it, strings.taskArchivedUndo) },
                                    onTrashTask = { viewModel.moveTaskToTrash(it, strings.taskDeletedUndo) },
                                    onRestoreTask = { viewModel.restoreTaskStatus(it, TaskStatus.ACTIVE) },
                                    onDeleteForever = viewModel::deleteTaskForever,
                                    onOpenFocusTimer = { showFocusSheet = true },
                                    onStartFocusOnTask = { task ->
                                        viewModel.selectFocusTask(task.id)
                                        showFocusSheet = true
                                    },
                                    onSetTaskStatus = viewModel::setTaskStatus,
                                    onOpenProfile = { showProfileSheet = true },
                                    isCloudSignedIn = isAnySignedIn,
                                    isOnline = isOnline,
                                    remoteConfig = remoteConfig,
                                    onOpenCloudAccount = { showAccountDialog = true },
                                    onOpenAbout = { showAboutDialog = true },
                                    onRetryConnection = {
                                        if (!networkMonitor.isOnline()) {
                                            viewModel.showMessage(strings.noInternetActionError)
                                        } else {
                                            appScope.launch {
                                                val res = remoteConfigRepo.fetchLatestFromServer()
                                                if (res.isSuccess) {
                                                    viewModel.showMessage(strings.internetRestoredMsg)
                                                } else {
                                                    viewModel.showMessage(strings.noInternetActionError)
                                                }
                                            }
                                        }
                                    },
                                )
                            }

                            composable<CalendarRoute> {
                                CalendarScreen(
                                    state = state,
                                    occurrencesInRange = { s, e -> viewModel.occurrencesForRange(state, s, e) },
                                    onSelectDay = viewModel::selectCalendarDay,
                                    onChangeMode = viewModel::setCalendarViewMode,
                                    onAddTaskForDay = { day ->
                                        editorTarget = EditorTarget(initialDateEpochDay = day.epochDay)
                                    },
                                    onToggleOccurrence = { occ ->
                                        viewModel.toggleTaskOrOccurrence(
                                            task = occ.task,
                                            occurrenceEpochDay = occ.epochDay,
                                            isRecurringInstance = occ.isRecurringInstance,
                                        )
                                    },
                                    onEditOccurrence = { occ ->
                                        editorTarget = EditorTarget(
                                            existingTask = occ.task,
                                            occurrenceEpochDay = if (occ.isRecurringInstance) occ.epochDay else null,
                                        )
                                    },
                                    onRescheduleTask = { rescheduleTarget = it },
                                    onArchiveTask = { viewModel.archiveTask(it, strings.taskArchivedUndo) },
                                    onTrashTask = { viewModel.moveTaskToTrash(it, strings.taskDeletedUndo) },
                                    onStartFocusOnTask = { task ->
                                        viewModel.selectFocusTask(task.id)
                                        showFocusSheet = true
                                    },
                                )
                            }

                            composable<GoalsRoute> {
                                val repo = (context.applicationContext as com.example.RoozchinApplication).roozchinRepository
                                GoalsScreen(
                                    state = state,
                                    createGoalSignal = goalCreateSignal,
                                    computeProgress = { g -> repo.computeGoalProgress(g, state.milestones, state.tasks) },
                                    onSaveGoal = viewModel::saveGoal,
                                    onDeleteGoal = viewModel::deleteGoal,
                                    onAddMilestone = viewModel::addMilestone,
                                    onToggleMilestone = viewModel::toggleMilestone,
                                    onDeleteMilestone = viewModel::deleteMilestone,
                                    onCreateFromTemplate = viewModel::createGoalFromTemplate,
                                )
                            }

                            composable<SettingsRoute> {
                                val secCaps = remember { viewModel.appLockManager.inspectSecurityCapabilities() }
                                val hasFallback = remember(prefs.lockMethod) { viewModel.appLockManager.hasCustomCredential() }
                                SettingsScreen(
                                    state = state,
                                    securityCapabilities = secCaps,
                                    hasFallbackCredential = hasFallback,
                                    pendingBackupPassphrase = viewModel.pendingBackupPassphrase,
                                    onSetPendingBackupPassphrase = { viewModel.pendingBackupPassphrase = it },
                                    onSuppressNextAutoLock = viewModel::suppressNextAutoLock,
                                    onShowMessage = viewModel::showMessage,
                                    onLanguageChange = viewModel::setLanguage,
                                    onThemeModeChange = viewModel::setThemeMode,
                                    onAccentChange = viewModel::setAccentPalette,
                                    onDensityChange = viewModel::setDensity,
                                    onReduceMotionChange = viewModel::setReduceMotion,
                                    onWeekStartChange = viewModel::setWeekStartDay,
                                    onUse24HourChange = viewModel::setUse24HourTime,
                                    onHideNotificationContentChange = viewModel::setHideNotificationContent,
                                    onHideInRecentsChange = viewModel::setHideInRecents,
                                    onConfigureLock = viewModel::configureLock,
                                    onConfigureFallbackCredential = viewModel::configureFallbackCredential,
                                    onAutoLockDelayChange = viewModel::setAutoLockDelaySeconds,
                                    onBackupReminderDaysChange = viewModel::setBackupReminderDays,
                                    onExportBackupUri = { uri, pass ->
                                        viewModel.exportBackup(uri, pass, strings.backupExportedSuccess, strings.restoreWrongPasswordOrCorrupt)
                                    },
                                    onExportBackupFallback = { pass ->
                                        viewModel.exportBackupLocalFallback(pass, strings.backupSavedLocalFallback, strings.restoreWrongPasswordOrCorrupt)
                                    },
                                    onShareBackup = { pass ->
                                        viewModel.exportBackupForShare(pass, strings.restoreWrongPasswordOrCorrupt) { uri, fileName ->
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "application/octet-stream"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                putExtra(Intent.EXTRA_SUBJECT, fileName)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            runCatching {
                                                context.startActivity(
                                                    Intent.createChooser(shareIntent, strings.backupShareSystem)
                                                )
                                            }.onFailure {
                                                viewModel.exportBackupLocalFallback(
                                                    passphrase = pass,
                                                    successMsg = strings.backupSavedLocalFallback,
                                                    failMsg = strings.restoreWrongPasswordOrCorrupt,
                                                )
                                            }
                                        }
                                    },
                                    onInspectBackupUri = { uri, pass ->
                                        viewModel.inspectBackupForRestore(uri, pass, strings.restoreWrongPasswordOrCorrupt)
                                    },
                                    onConfirmRestore = {
                                        viewModel.confirmRestore(strings.restoreSuccessMsg, strings.restoreWrongPasswordOrCorrupt)
                                    },
                                    onCancelRestorePreview = viewModel::cancelRestorePreview,
                                    onCleanupOrphans = {
                                        viewModel.cleanupOrphans { count -> "${strings.cleanupOrphansAction}: $count" }
                                    },
                                    onLoadSampleData = viewModel::loadSampleData,
                                    onClearSampleData = viewModel::clearSampleData,
                                    onReplayOnboarding = { viewModel.setOnboardingCompleted(false) },
                                    onOpenProfile = { showProfileSheet = true },
                                    onSelectSystemReminderSound = { uri, title ->
                                        viewModel.setSystemReminderSound(uri, title, strings.reminderSoundSaved)
                                    },
                                    onPickCustomReminderSound = { uri ->
                                        viewModel.copyAndSetCustomReminderSound(
                                            uri = uri,
                                            savedMsg = strings.reminderSoundSaved,
                                            errorMsg = strings.reminderSoundError,
                                        )
                                    },
                                    signedInAccountLabel = signedInLabel,
                                    onOpenCloudAccount = { showAccountDialog = true },
                                    onPromptDriveBackup = { mode ->
                                        if (!networkMonitor.isOnline()) {
                                            viewModel.showMessage(strings.noInternetActionError)
                                        } else if (!remoteConfig.driveBackupEnabled) {
                                            viewModel.showMessage(strings.cloudFeatureDisabledByAdmin)
                                        } else if (authUser == null) {
                                            showAccountDialog = true
                                            viewModel.showMessage(strings.driveSignInRequiredMsg)
                                        } else {
                                            drivePromptMode = mode
                                        }
                                    },
                                    onOpenAbout = { showAboutDialog = true },
                                )
                            }
                        }
                    }
                }
            }

            if (showFocusSheet) {
                FocusTimerSheet(
                    focusState = focusState,
                    customPresets = prefs.customFocusPresets,
                    activeTasks = state.tasks.filter {
                        it.status == TaskStatus.ACTIVE || it.status == TaskStatus.IN_PROGRESS
                    },
                    completedSessionsCount = prefs.focusSessionsCount,
                    completedMinutesTotal = prefs.focusMinutesTotal,
                    onSelectPreset = viewModel::selectFocusPreset,
                    onSelectCustomPreset = viewModel::selectCustomFocusPreset,
                    onSetManualMinutes = viewModel::setCustomFocusMinutes,
                    onSaveCustomPreset = viewModel::saveCustomFocusPreset,
                    onDeleteCustomPreset = viewModel::deleteCustomFocusPreset,
                    onSelectTask = viewModel::selectFocusTask,
                    onToggleRunning = viewModel::toggleFocusRunning,
                    onStopAndReset = viewModel::stopAndResetFocusTimer,
                    onDismiss = { showFocusSheet = false },
                )
            }

            if (showProfileSheet) {
                ProfileEditorSheet(
                    prefs = prefs,
                    completedCount = state.tasks.count { it.status == TaskStatus.COMPLETED },
                    streakDays = state.reportSummary.currentStreakDays,
                    onSuppressNextAutoLock = viewModel::suppressNextAutoLock,
                    onPickAvatarUri = { uri ->
                        viewModel.updateProfileAvatar(uri, strings.profilePhotoErrorMsg)
                    },
                    onRemoveAvatar = viewModel::removeProfileAvatar,
                    onSaveProfile = { name, role, email, bio, colorIdx ->
                        viewModel.updateUserProfile(
                            name = name,
                            role = role,
                            email = email,
                            bio = bio,
                            avatarColorIndex = colorIdx,
                            savedMsg = strings.profileSavedMsg,
                        )
                    },
                    onShowMessage = viewModel::showMessage,
                    onDismiss = { showProfileSheet = false },
                )
            }

            editorTarget?.let { target ->
                val taskId = target.existingTask?.id
                TaskEditorSheet(
                    existingTask = target.existingTask,
                    occurrenceEpochDay = target.occurrenceEpochDay,
                    initialDateEpochDay = target.initialDateEpochDay,
                    goals = state.goals,
                    existingChecklist = if (taskId != null) state.checklistItems.filter { it.taskId == taskId } else emptyList(),
                    existingAttachments = state.attachments,
                    weekStartDay = prefs.weekStartDay,
                    use24HourTime = prefs.use24HourTime,
                    reminderPermissionAsked = prefs.reminderPermissionAsked,
                    reminderSoundTitle = prefs.reminderSoundTitle,
                    attachmentManager = viewModel.attachmentManager,
                    onSuppressNextAutoLock = viewModel::suppressNextAutoLock,
                    onDismiss = { editorTarget = null },
                    onSave = viewModel::saveTask,
                    onSaveRecurringChoice = viewModel::editRecurringOccurrence,
                    onToggleChecklist = viewModel::toggleChecklistItem,
                    onAddChecklist = viewModel::addChecklistItem,
                    onDeleteChecklist = viewModel::deleteChecklistItem,
                    onAttachUri = { uri, tid, pendingTask, pendingChecklists ->
                        viewModel.attachFileFromUri(
                            uri = uri,
                            taskId = tid,
                            tooLargeMsg = strings.attachmentTooLarge,
                            noSpaceMsg = strings.attachmentInsufficientSpace,
                            failedMsg = strings.attachmentCopyFailed,
                            pendingTaskToSave = pendingTask,
                            pendingChecklists = pendingChecklists,
                        )
                    },
                    onDeleteAttachment = viewModel::removeAttachment,
                    onReminderPermissionAsked = viewModel::setReminderPermissionAsked,
                    onShowMessage = viewModel::showMessage,
                )
            }

            rescheduleTarget?.let { task ->
                RoozchinDatePickerDialog(
                    initialDate = task.dueEpochDay?.let { CivilDate(it) } ?: CivilDate.today(),
                    weekStartDay = prefs.weekStartDay,
                    onDismiss = { rescheduleTarget = null },
                    onConfirmDate = { picked ->
                        viewModel.rescheduleTask(task, picked.epochDay)
                        rescheduleTarget = null
                    },
                )
            }

            if (showAccountDialog) {
                AccountAuthDialog(
                    currentUser = authUser,
                    verifiedPhone = prefs.verifiedPhoneNumber,
                    smsIrOtpManager = smsIrOtpManager,
                    remoteConfig = remoteConfig,
                    isOnline = isOnline,
                    isConfigSyncedFromServer = remoteConfigState.isSyncedFromServer,
                    onRefreshRemoteConfig = {
                        if (!networkMonitor.isOnline()) {
                            viewModel.showMessage(strings.noInternetActionError)
                        } else {
                            appScope.launch {
                                remoteConfigRepo.fetchLatestFromServer()
                            }
                        }
                    },
                    cloudState = cloudState,
                    isCloudBusy = isCloudBusy,
                    isDriveBusy = isDriveBusy,
                    onSuppressNextAutoLock = viewModel::suppressNextAutoLock,
                    onShowMessage = viewModel::showMessage,
                    onSignedIn = { user ->
                        viewModel.syncAuthIdentityToLocalProfileIfEmpty(user.displayName, user.email)
                    },
                    onPhoneSignedIn = { mobile ->
                        viewModel.setVerifiedPhoneNumber(mobile)
                    },
                    onSyncToCloud = {
                        val user = authUser
                        val cvm = activeCloudVm
                        if (!networkMonitor.isOnline()) {
                            viewModel.showMessage(strings.noInternetActionError)
                        } else if (user == null || cvm == null) {
                            viewModel.showMessage(strings.driveSignInRequiredMsg)
                        } else {
                            val profile = viewModel.buildCurrentCloudProfile(
                                uid = user.uid,
                                authEmail = user.email,
                                authPhone = user.phoneNumber ?: prefs.verifiedPhoneNumber.takeIf { it.isNotBlank() },
                                authDisplayName = user.displayName,
                            )
                            cvm.syncToCloud(profile, state.tasks, state.goals) { result ->
                                result.onSuccess { count ->
                                    viewModel.showMessage(String.format(strings.cloudSyncSuccessFormat, count))
                                }.onFailure {
                                    viewModel.showMessage(strings.cloudSyncFailedMsg)
                                }
                            }
                        }
                    },
                    onPullFromCloud = {
                        val cvm = activeCloudVm
                        if (!networkMonitor.isOnline()) {
                            viewModel.showMessage(strings.noInternetActionError)
                        } else if (cvm == null) {
                            viewModel.showMessage(strings.driveSignInRequiredMsg)
                        } else {
                            cvm.pullFromCloud { result ->
                                result.onSuccess { snap ->
                                    viewModel.mergeCloudWorkspaceSnapshot(snap, strings.cloudRestoreSuccessFormat)
                                }.onFailure {
                                    viewModel.showMessage(strings.cloudSyncFailedMsg)
                                }
                            }
                        }
                    },
                    onDriveUpload = {
                        if (!networkMonitor.isOnline()) {
                            viewModel.showMessage(strings.noInternetActionError)
                        } else if (authUser == null) {
                            viewModel.showMessage(strings.driveSignInRequiredMsg)
                        } else {
                            drivePromptMode = "DRIVE_UPLOAD"
                        }
                    },
                    onDriveRestore = {
                        if (!networkMonitor.isOnline()) {
                            viewModel.showMessage(strings.noInternetActionError)
                        } else if (authUser == null) {
                            viewModel.showMessage(strings.driveSignInRequiredMsg)
                        } else {
                            drivePromptMode = "DRIVE_RESTORE"
                        }
                    },
                    onSignOut = {
                        viewModel.setVerifiedPhoneNumber("")
                        CloudAuthManager.signOut(
                            context = context,
                            scope = appScope,
                            onSignOutComplete = {
                                showAccountDialog = false
                            },
                        )
                    },
                    onDismiss = { showAccountDialog = false },
                )
            }

            if (showAboutDialog) {
                AboutUsDialog(
                    onSuppressNextAutoLock = viewModel::suppressNextAutoLock,
                    onShowMessage = viewModel::showMessage,
                    onDismiss = { showAboutDialog = false },
                )
            }

            drivePromptMode?.let { mode ->
                AlertDialog(
                    onDismissRequest = {
                        drivePromptMode = null
                        drivePassphrase = ""
                    },
                    title = {
                        Text(
                            if (mode == "DRIVE_RESTORE") strings.driveRestoreBackup
                            else strings.driveUploadBackup
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.driveBackupTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = drivePassphrase,
                                onValueChange = { drivePassphrase = it },
                                label = { Text(strings.backupPasswordLabel) },
                                placeholder = { Text(strings.backupPasswordHint) },
                                leadingIcon = { Icon(Icons.Default.VpnKey, contentDescription = null) },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("drive_passphrase_input"),
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val pass = drivePassphrase
                                val selectedMode = mode
                                drivePromptMode = null
                                drivePassphrase = ""
                                startDriveFlow(selectedMode, pass)
                            },
                            enabled = drivePassphrase.length >= 4 && !isDriveBusy,
                            modifier = Modifier.testTag("drive_passphrase_confirm_btn"),
                        ) { Text(strings.confirm) }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                drivePromptMode = null
                                drivePassphrase = ""
                            },
                        ) { Text(strings.cancel) }
                    },
                )
            }

            // Show RestorePreviewDialog from root when initiated outside SettingsScreen (e.g. TodayScreen -> Account dialog)
            if (currentRoute?.contains("SettingsRoute") != true) {
                state.restorePreview?.let { preview ->
                    RestorePreviewDialog(
                        preview = preview,
                        onConfirmRestore = {
                            viewModel.confirmRestore(strings.restoreSuccessMsg, strings.restoreWrongPasswordOrCorrupt)
                        },
                        onDismiss = viewModel::cancelRestorePreview,
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomBarNavButton(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.GoogleAuthHelper
import com.example.auth.GoogleSignInOutcome
import com.example.auth.authStateFlow
import com.example.data.AgentSheetTab
import com.example.data.FirestoreSyncRepository
import com.example.data.MagpieDatabase
import com.example.data.MagpieNetworkClient
import com.example.data.MagpieRepository
import com.example.security.KeystoreSecretVault
import com.example.ui.AccountSyncSheet
import com.example.ui.HealthSweepScreen
import com.example.ui.HistoryScreen
import com.example.ui.LiveBenchmarkScreen
import com.example.ui.LivePulseDot
import com.example.ui.MagpieAgentSheet
import com.example.ui.MagpiePulseViewModel
import com.example.ui.MainTab
import com.example.ui.RoutingGroupsScreen
import com.example.ui.ScoreboardScreen
import com.example.ui.ServerProfileDialog
import com.example.ui.TelemetryExportSheet
import com.example.ui.studioCarbonBackdrop
import com.example.ui.theme.CarbonHairline
import com.example.ui.theme.CarbonHairlineStrong
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SignalMint
import com.example.ui.theme.SignalSky
import com.example.ui.theme.VoltContainer
import com.example.ui.theme.VoltInk
import com.example.ui.theme.VoltPrimary
import com.example.watchdog.WatchdogPreferencesStore
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            MyApplicationTheme {
                MagpiePulseRoot()
            }
        }
    }
}

/**
 * Local-first entry point: launches immediately with zero sign-in wall.
 * Google Sign-In + Firestore Cloud Sync remain strictly optional inside Account & Sync.
 * Also safely guards Firebase availability so open-source builds without google-services.json work cleanly.
 */
@Composable
fun MagpiePulseRoot() {
    val context = LocalContext.current
    val isFirebaseAvailable = remember(context) {
        runCatching { FirebaseApp.getApps(context.applicationContext).isNotEmpty() }.getOrDefault(false)
    }

    val authFlow = remember(isFirebaseAvailable) {
        if (isFirebaseAvailable) {
            runCatching { Firebase.auth.authStateFlow() }.getOrElse { flowOf(null) }
        } else {
            flowOf(null)
        }
    }
    val initialUser = remember(isFirebaseAvailable) {
        if (isFirebaseAvailable) runCatching { Firebase.auth.currentUser }.getOrNull() else null
    }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = initialUser)

    MagpiePulseApp(
        currentUser = currentUser,
        isFirebaseAvailable = isFirebaseAvailable
    )
}

@Composable
fun MagpiePulseApp(
    currentUser: FirebaseUser?,
    isFirebaseAvailable: Boolean
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()

    var isSigningIn by remember { mutableStateOf(false) }
    var authErrorMessage by remember { mutableStateOf<String?>(null) }

    val viewModel: MagpiePulseViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val database = MagpieDatabase.getInstance(appContext)
                val secretVault = KeystoreSecretVault(appContext)
                val networkClient = MagpieNetworkClient(secretVault = secretVault)
                val repository = MagpieRepository(
                    dao = database.magpieDao(),
                    networkClient = networkClient,
                    secretVault = secretVault
                )
                val cloudSync = if (isFirebaseAvailable) {
                    runCatching {
                        val firestoreDb = FirebaseFirestore.getInstance(
                            appContext.getString(R.string.firestore_database_id)
                        )
                        FirestoreSyncRepository(db = firestoreDb)
                    }.getOrNull()
                } else {
                    null
                }
                val watchdogStore = WatchdogPreferencesStore(appContext)
                MagpiePulseViewModel(
                    repository = repository,
                    cloudSync = cloudSync,
                    watchdogStore = watchdogStore,
                    initialUserId = currentUser?.uid,
                    initialUserEmail = currentUser?.email,
                    initialUserDisplayName = currentUser?.displayName
                )
            }
        }
    )

    LaunchedEffect(currentUser?.uid, currentUser?.email, currentUser?.displayName) {
        viewModel.onAuthUserChanged(
            userId = currentUser?.uid,
            email = currentUser?.email,
            displayName = currentUser?.displayName
        )
    }

    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
    val showAccountSheet by viewModel.showAccountSheet.collectAsStateWithLifecycle()
    val watchdogSettings by viewModel.watchdogSettings.collectAsStateWithLifecycle()

    val serverProfiles by viewModel.serverProfiles.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val helloStatus by viewModel.helloStatus.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.statusBannerMessage.collectAsStateWithLifecycle()

    val liveThroughputTps by viewModel.liveThroughputTps.collectAsStateWithLifecycle()
    val activeConnections by viewModel.activeConnections.collectAsStateWithLifecycle()
    val totalTokensObserved by viewModel.totalTokensObserved.collectAsStateWithLifecycle()
    val liveTelemetryWindow by viewModel.liveTelemetryWindow.collectAsStateWithLifecycle()

    val quotaUsageState by viewModel.quotaUsageState.collectAsStateWithLifecycle()
    val protocolResults by viewModel.protocolResults.collectAsStateWithLifecycle()
    val probingProtocols by viewModel.probingProtocols.collectAsStateWithLifecycle()
    val isDiscoveringLan by viewModel.isDiscoveringLan.collectAsStateWithLifecycle()
    val discoveredLanNodes by viewModel.discoveredLanNodes.collectAsStateWithLifecycle()

    val visibleCatalogModels by viewModel.visibleCatalogModels.collectAsStateWithLifecycle()
    val activeEnabledModels by viewModel.activeEnabledModels.collectAsStateWithLifecycle()
    val modelPreferences by viewModel.modelPreferences.collectAsStateWithLifecycle()
    val showManageModelsSheet by viewModel.showManageModelsSheet.collectAsStateWithLifecycle()

    val filteredHealthModels by viewModel.filteredHealthModels.collectAsStateWithLifecycle()
    val providers by viewModel.availableProviders.collectAsStateWithLifecycle()
    val selectedProvider by viewModel.selectedProviderFilter.collectAsStateWithLifecycle()
    val healthStatusFilter by viewModel.healthStatusFilter.collectAsStateWithLifecycle()
    val healthSortMode by viewModel.healthSortMode.collectAsStateWithLifecycle()
    val healthSearchQuery by viewModel.healthSearchQuery.collectAsStateWithLifecycle()
    val isSweepRunning by viewModel.isSweepRunning.collectAsStateWithLifecycle()

    val filteredBenchModels by viewModel.filteredBenchModels.collectAsStateWithLifecycle()
    val benchSearchQuery by viewModel.benchSearchQuery.collectAsStateWithLifecycle()
    val benchProviderFilter by viewModel.benchProviderFilter.collectAsStateWithLifecycle()
    val benchSortMode by viewModel.benchSortMode.collectAsStateWithLifecycle()
    val benchmarkLayoutMode by viewModel.benchmarkLayoutMode.collectAsStateWithLifecycle()
    val sideBySideModelA by viewModel.sideBySideModelA.collectAsStateWithLifecycle()
    val sideBySideModelB by viewModel.sideBySideModelB.collectAsStateWithLifecycle()
    val selectedBenchmarkModels by viewModel.selectedBenchmarkModels.collectAsStateWithLifecycle()
    val selectedPreset by viewModel.selectedPreset.collectAsStateWithLifecycle()
    val benchmarkPrompt by viewModel.benchmarkPrompt.collectAsStateWithLifecycle()
    val isBenchmarkRacing by viewModel.isBenchmarkRacing.collectAsStateWithLifecycle()
    val liveStreams by viewModel.liveStreams.collectAsStateWithLifecycle()

    val allScoreboardEntries by viewModel.scoreboardEntries.collectAsStateWithLifecycle()
    val filteredScoreboardEntries by viewModel.filteredScoreboardEntries.collectAsStateWithLifecycle()
    val ranksProviders by viewModel.ranksAvailableProviders.collectAsStateWithLifecycle()
    val ranksProviderFilter by viewModel.ranksProviderFilter.collectAsStateWithLifecycle()
    val ranksStatusFilter by viewModel.ranksStatusFilter.collectAsStateWithLifecycle()
    val ranksSearchQuery by viewModel.ranksSearchQuery.collectAsStateWithLifecycle()
    val leaderboardSort by viewModel.leaderboardSort.collectAsStateWithLifecycle()
    val scoreboardSelectedModels by viewModel.scoreboardSelectedModels.collectAsStateWithLifecycle()
    val trendSeries24h by viewModel.trendSeries24h.collectAsStateWithLifecycle()
    val analyticsMetricMode by viewModel.analyticsMetricMode.collectAsStateWithLifecycle()

    val showExportSheet by viewModel.showExportSheet.collectAsStateWithLifecycle()
    val selectedExportFormat by viewModel.selectedExportFormat.collectAsStateWithLifecycle()
    val selectedExportScope by viewModel.selectedExportScope.collectAsStateWithLifecycle()
    val exportPreviewPayload by viewModel.exportPreviewPayload.collectAsStateWithLifecycle()

    val filteredRoutingGroups by viewModel.filteredRoutingGroups.collectAsStateWithLifecycle()
    val providerTagGroups by viewModel.providerTagGroups.collectAsStateWithLifecycle()
    val groupsSearchQuery by viewModel.groupsSearchQuery.collectAsStateWithLifecycle()
    val groupsModeFilter by viewModel.groupsModeFilter.collectAsStateWithLifecycle()
    val groupsSortMode by viewModel.groupsSortMode.collectAsStateWithLifecycle()
    val groupEditorDraft by viewModel.groupEditorDraft.collectAsStateWithLifecycle()
    val testingGroupIds by viewModel.testingGroupIds.collectAsStateWithLifecycle()
    val showProfileDialog by viewModel.showProfileDialog.collectAsStateWithLifecycle()

    val historyTabMode by viewModel.historyTabMode.collectAsStateWithLifecycle()
    val historySearchQuery by viewModel.historySearchQuery.collectAsStateWithLifecycle()
    val historyProviders by viewModel.historyAvailableProviders.collectAsStateWithLifecycle()
    val historyProviderFilter by viewModel.historyProviderFilter.collectAsStateWithLifecycle()
    val historySortMode by viewModel.historySortMode.collectAsStateWithLifecycle()
    val filteredBenchmarkHistory by viewModel.filteredBenchmarkHistory.collectAsStateWithLifecycle()
    val filteredHealthHistory by viewModel.filteredHealthHistory.collectAsStateWithLifecycle()

    val showAgentSheet by viewModel.showAgentSheet.collectAsStateWithLifecycle()
    val agentSelectedTab by viewModel.agentSelectedTab.collectAsStateWithLifecycle()
    val selectedAgentModelId by viewModel.selectedAgentModelId.collectAsStateWithLifecycle()
    val isAgentThinking by viewModel.isAgentThinking.collectAsStateWithLifecycle()
    val agentErrorMessage by viewModel.agentErrorMessage.collectAsStateWithLifecycle()
    val agentTaskPromptInput by viewModel.agentTaskPromptInput.collectAsStateWithLifecycle()
    val agentTaskSuggestedGroup by viewModel.agentTaskSuggestedGroup.collectAsStateWithLifecycle()
    val agentSmartSuggestions by viewModel.agentSmartSuggestions.collectAsStateWithLifecycle()
    val agentChatMessages by viewModel.agentChatMessages.collectAsStateWithLifecycle()

    val isBenchAiLoading by viewModel.isBenchAiLoading.collectAsStateWithLifecycle()
    val benchAiVerdict by viewModel.benchAiVerdict.collectAsStateWithLifecycle()
    val benchAiSetupMessage by viewModel.benchAiSetupMessage.collectAsStateWithLifecycle()
    val benchAiError by viewModel.benchAiError.collectAsStateWithLifecycle()

    if (currentTab != MainTab.HEALTH) {
        BackHandler {
            viewModel.selectTab(MainTab.HEALTH)
        }
    }

    val isConnected = helloStatus?.connected == true
    val isConnecting = helloStatus == null

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .studioCarbonBackdrop(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            StudioMinimalTopHeader(
                hostLabel = activeProfile?.gatewayBaseUrl?.removePrefix("http://")?.removePrefix("https://")
                    ?: "127.0.0.1:3425",
                isHttps = activeProfile?.useHttps == true,
                isConnecting = isConnecting,
                isConnected = isConnected,
                isSignedIn = currentUser != null,
                isCloudSyncing = cloudSyncStatus.isSyncing,
                onOpenAiAgent = { viewModel.openAgentSheet(AgentSheetTab.ASK_CHAT) },
                onOpenServerDialog = { viewModel.setProfileDialogVisible(true) },
                onOpenExportSheet = { viewModel.setExportSheetVisible(true) },
                onOpenAccountSheet = {
                    authErrorMessage = null
                    viewModel.setAccountSheetVisible(true)
                }
            )
        },
        floatingActionButton = {
            if (currentTab == MainTab.HEALTH && activeEnabledModels.isNotEmpty()) {
                Surface(
                    onClick = { viewModel.runConcurrentHealthSweep() },
                    shape = RoundedCornerShape(16.dp),
                    color = VoltPrimary,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .padding(bottom = 4.dp)
                        .testTag("run_health_test_fab")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isSweepRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = VoltInk
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Radar,
                                contentDescription = "Run Health Test",
                                tint = VoltInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = if (isSweepRunning) "Sweeping (4x)..." else "Run Health Test",
                            style = MaterialTheme.typography.labelLarge,
                            color = VoltInk,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        bottomBar = {
            StudioFloatingDockNavBar(
                currentTab = currentTab,
                onSelectTab = viewModel::selectTab
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedVisibility(
                visible = bannerMessage != null,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut()
            ) {
                bannerMessage?.let { msg ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        color = VoltContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelMedium,
                                color = VoltPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.dismissBannerMessage() },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss notification",
                                    tint = VoltPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                Crossfade(
                    targetState = currentTab,
                    animationSpec = tween(durationMillis = 180),
                    label = "tab_crossfade"
                ) { tab ->
                    when (tab) {
                        MainTab.HEALTH -> HealthSweepScreen(
                            models = filteredHealthModels,
                            allModelsCount = visibleCatalogModels.size,
                            managedPreferences = modelPreferences,
                            showManageModelsSheet = showManageModelsSheet,
                            providers = providers,
                            selectedProvider = selectedProvider,
                            selectedStatusFilter = healthStatusFilter,
                            selectedSortMode = healthSortMode,
                            searchQuery = healthSearchQuery,
                            isSweepRunning = isSweepRunning,
                            activeProfile = activeProfile,
                            helloStatus = helloStatus,
                            liveThroughputTps = liveThroughputTps,
                            activeConnections = activeConnections,
                            totalTokensObserved = totalTokensObserved,
                            telemetryWindow = liveTelemetryWindow,
                            onSearchChange = viewModel::updateHealthSearch,
                            onProviderSelect = viewModel::selectProviderFilter,
                            onStatusFilterSelect = viewModel::selectHealthStatusFilter,
                            onSortModeSelect = viewModel::selectHealthSortMode,
                            onProbeSingleModel = viewModel::runSingleHealthProbe,
                            onToggleDisableModel = viewModel::toggleModelDisabled,
                            onRemoveModel = viewModel::removeModel,
                            onRestoreModel = viewModel::restoreModel,
                            onRestoreAllModels = viewModel::restoreAllManagedModels,
                            onSetManageModelsSheetVisible = viewModel::setManageModelsSheetVisible,
                            onRefreshCatalog = { viewModel.refreshGatewayAndModels() },
                            onOpenServerSettings = { viewModel.setProfileDialogVisible(true) },
                            onRaceModelInBench = { modelId ->
                                viewModel.selectSideBySideModelA(modelId)
                                if (!selectedBenchmarkModels.contains(modelId)) {
                                    viewModel.toggleBenchmarkModelSelection(modelId)
                                }
                                viewModel.selectTab(MainTab.BENCH)
                            },
                            quotaUsageState = quotaUsageState,
                            currencyCode = watchdogSettings.currencyCode,
                            onRefreshQuotasUsage = viewModel::refreshQuotasAndUsage,
                            onSelectCurrency = { code -> viewModel.setCurrencyCode(appContext, code) }
                        )

                        MainTab.BENCH -> LiveBenchmarkScreen(
                            allModels = filteredBenchModels,
                            totalActiveModelsCount = activeEnabledModels.size,
                            providers = providers,
                            selectedProvider = benchProviderFilter,
                            selectedSortMode = benchSortMode,
                            searchQuery = benchSearchQuery,
                            layoutMode = benchmarkLayoutMode,
                            sideBySideModelA = sideBySideModelA,
                            sideBySideModelB = sideBySideModelB,
                            selectedModels = selectedBenchmarkModels,
                            selectedPreset = selectedPreset,
                            promptText = benchmarkPrompt,
                            isRacing = isBenchmarkRacing,
                            liveStreams = liveStreams,
                            onSearchChange = viewModel::updateBenchSearch,
                            onSelectProvider = viewModel::selectBenchProviderFilter,
                            onSelectSortMode = viewModel::selectBenchSortMode,
                            onSelectLayoutMode = viewModel::setBenchmarkLayoutMode,
                            onSelectModelA = viewModel::selectSideBySideModelA,
                            onSelectModelB = viewModel::selectSideBySideModelB,
                            onSwapModels = viewModel::swapSideBySideModels,
                            onToggleModel = viewModel::toggleBenchmarkModelSelection,
                            onSelectPreset = viewModel::selectBenchmarkPreset,
                            onPromptChange = viewModel::updateBenchmarkPrompt,
                            onStartRace = viewModel::startLiveBenchmarkRace,
                            onStopRace = viewModel::stopBenchmarkRace,
                            onOpenServerSettings = { viewModel.setProfileDialogVisible(true) },
                            isAiBenchLoading = isBenchAiLoading,
                            aiBenchVerdict = benchAiVerdict,
                            aiBenchSetupMessage = benchAiSetupMessage,
                            aiBenchError = benchAiError,
                            onAiRecommendBenchSetup = viewModel::requestBenchAiSetup,
                            onAiExplainBenchResults = viewModel::requestBenchAiExplanation,
                            onApplyAiGroupDirect = viewModel::applyAiSuggestedGroupDirectly,
                            onOpenAiAgent = { viewModel.openAgentSheet(AgentSheetTab.ASK_CHAT) },
                            protocolResults = protocolResults,
                            probingProtocols = probingProtocols,
                            onProbeSingleProtocol = viewModel::probeSingleProtocol,
                            onProbeAllProtocols = viewModel::probeAllProtocols
                        )

                        MainTab.RANKS -> ScoreboardScreen(
                            entries = filteredScoreboardEntries,
                            allEntriesCount = allScoreboardEntries.size,
                            providers = ranksProviders,
                            selectedProvider = ranksProviderFilter,
                            selectedStatusFilter = ranksStatusFilter,
                            searchQuery = ranksSearchQuery,
                            selectedSort = leaderboardSort,
                            selectedModelsForGroup = scoreboardSelectedModels,
                            trendSeries24h = trendSeries24h,
                            analyticsMetricMode = analyticsMetricMode,
                            onSearchChange = viewModel::updateRanksSearch,
                            onSelectProvider = viewModel::selectRanksProviderFilter,
                            onSelectStatusFilter = viewModel::selectRanksStatusFilter,
                            onSelectSort = viewModel::setLeaderboardSort,
                            onClearFilters = viewModel::clearRanksFilters,
                            onToggleModelForGroup = viewModel::toggleScoreboardModelSelection,
                            onSelectAnalyticsMetricMode = viewModel::setAnalyticsMetricMode,
                            onCreateGroupFromTopModels = viewModel::createRoutingGroupFromTopModels,
                            onOpenExportSheet = { viewModel.setExportSheetVisible(true) },
                            onOpenAiAgent = { viewModel.openAgentSheet(AgentSheetTab.SMART_INSIGHTS) }
                        )

                        MainTab.GROUPS -> RoutingGroupsScreen(
                            groups = filteredRoutingGroups,
                            providerTagGroups = providerTagGroups,
                            searchQuery = groupsSearchQuery,
                            selectedModeFilter = groupsModeFilter,
                            selectedSortMode = groupsSortMode,
                            allCatalogModels = activeEnabledModels,
                            activeProfile = activeProfile,
                            testingGroupIds = testingGroupIds,
                            editorDraft = groupEditorDraft,
                            onSearchChange = viewModel::updateGroupsSearch,
                            onSelectModeFilter = viewModel::selectGroupsModeFilter,
                            onSelectSortMode = viewModel::selectGroupsSortMode,
                            onGroupByProviderTag = viewModel::createGroupForProviderTag,
                            onGroupAllProviders = viewModel::createGroupsForAllProviders,
                            onOpenAiGroupBuilder = { viewModel.openAgentSheet(AgentSheetTab.TASK_BUILDER) },
                            onOpenCreateGroup = viewModel::openCreateGroupSheet,
                            onOpenEditGroup = viewModel::openEditGroupSheet,
                            onCloseEditor = viewModel::closeGroupSheet,
                            onSaveGroupDraft = viewModel::saveRoutingGroupDraft,
                            onDeleteGroup = viewModel::deleteRoutingGroup,
                            onTestGroupFailover = viewModel::testGroupFailover,
                            onOpenServerProfileDialog = { viewModel.setProfileDialogVisible(true) }
                        )

                        MainTab.HISTORY -> HistoryScreen(
                            userEmail = currentUser?.email,
                            syncStatus = cloudSyncStatus,
                            tabMode = historyTabMode,
                            searchQuery = historySearchQuery,
                            providers = historyProviders,
                            selectedProvider = historyProviderFilter,
                            sortMode = historySortMode,
                            benchmarks = filteredBenchmarkHistory,
                            healthChecks = filteredHealthHistory,
                            onSelectTabMode = viewModel::selectHistoryTabMode,
                            onSearchChange = viewModel::updateHistorySearch,
                            onSelectProvider = viewModel::selectHistoryProviderFilter,
                            onSelectSort = viewModel::selectHistorySortMode,
                            onSyncNow = viewModel::triggerManualCloudSync,
                            onOpenAccountSheet = { viewModel.setAccountSheetVisible(true) },
                            onDeleteBenchmark = viewModel::deleteBenchmarkHistoryItem,
                            onDeleteHealthCheck = viewModel::deleteHealthHistoryItem,
                            onRerunBenchmark = viewModel::rerunBenchmarkFromHistory
                        )
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        ServerProfileDialog(
            profiles = serverProfiles,
            activeProfile = activeProfile,
            discoveredLanNodes = discoveredLanNodes,
            isDiscoveringLan = isDiscoveringLan,
            resolveSecrets = viewModel::getProfileSecrets,
            onScanLan = { viewModel.scanLocalNetworkGateways(appContext) },
            onQrError = viewModel::showBannerMessage,
            onSelectProfile = viewModel::switchActiveProfile,
            onSaveProfile = viewModel::saveServerProfile,
            onDismiss = { viewModel.setProfileDialogVisible(false) }
        )
    }

    if (showExportSheet) {
        TelemetryExportSheet(
            selectedFormat = selectedExportFormat,
            selectedScope = selectedExportScope,
            previewPayload = exportPreviewPayload,
            onSelectFormat = viewModel::setExportFormat,
            onSelectScope = viewModel::setExportScope,
            onExportSuccess = viewModel::notifyExportSuccess,
            onDismiss = { viewModel.setExportSheetVisible(false) }
        )
    }

    if (showAccountSheet) {
        AccountSyncSheet(
            isSignedIn = currentUser != null,
            isFirebaseAvailable = isFirebaseAvailable,
            displayName = currentUser?.displayName,
            email = currentUser?.email,
            syncStatus = cloudSyncStatus,
            watchdogSettings = watchdogSettings,
            isSigningIn = isSigningIn,
            authErrorMessage = authErrorMessage,
            onSignInWithGoogle = {
                if (isSigningIn) return@AccountSyncSheet
                isSigningIn = true
                authErrorMessage = null
                scope.launch {
                    when (val outcome = GoogleAuthHelper.signInWithGoogle(context)) {
                        is GoogleSignInOutcome.Error -> authErrorMessage = outcome.message
                        is GoogleSignInOutcome.Success -> authErrorMessage = null
                        GoogleSignInOutcome.Cancelled -> Unit
                    }
                    isSigningIn = false
                }
            },
            onSyncNow = viewModel::triggerManualCloudSync,
            onSignOut = {
                scope.launch {
                    GoogleAuthHelper.signOutFromGoogle(context)
                }
            },
            onUpdateWatchdog = { transform ->
                viewModel.updateWatchdogSettings(appContext, transform)
            },
            onDismiss = { viewModel.setAccountSheetVisible(false) }
        )
    }

    if (showAgentSheet) {
        MagpieAgentSheet(
            selectedTab = agentSelectedTab,
            agentModelId = selectedAgentModelId,
            availableModels = activeEnabledModels,
            isThinking = isAgentThinking,
            errorMessage = agentErrorMessage,
            taskPromptInput = agentTaskPromptInput,
            taskSuggestedGroup = agentTaskSuggestedGroup,
            smartSuggestions = agentSmartSuggestions,
            chatMessages = agentChatMessages,
            onSelectTab = viewModel::selectAgentTab,
            onSelectAgentModel = viewModel::selectAgentModel,
            onTaskPromptChange = viewModel::updateAgentTaskPrompt,
            onRunTaskGroupBuilder = viewModel::runAgentTaskGroupBuilder,
            onRefreshSmartSuggestions = viewModel::refreshAgentSmartSuggestions,
            onExecuteSmartSuggestion = viewModel::executeAgentSmartSuggestion,
            onApplySuggestedGroupDirect = viewModel::applyAiSuggestedGroupDirectly,
            onCustomizeSuggestedGroup = viewModel::customizeAiSuggestedGroupInEditor,
            onSendChatQuestion = viewModel::sendAgentChatQuestion,
            onClearChat = viewModel::clearAgentChat,
            onOpenServerSettings = { viewModel.setProfileDialogVisible(true) },
            onDismiss = viewModel::closeAgentSheet
        )
    }
}

@Composable
internal fun StudioMinimalTopHeader(
    hostLabel: String,
    isHttps: Boolean,
    isConnecting: Boolean,
    isConnected: Boolean,
    isSignedIn: Boolean,
    isCloudSyncing: Boolean,
    onOpenAiAgent: () -> Unit,
    onOpenServerDialog: () -> Unit,
    onOpenExportSheet: () -> Unit,
    onOpenAccountSheet: () -> Unit
) {
    val statusColor = when {
        isConnected -> SignalMint
        isConnecting -> SignalAmber
        else -> SignalCoral
    }
    val statusPrefix = when {
        isConnected -> if (isHttps) "TLS ONLINE" else "ONLINE"
        isConnecting -> "CONNECTING"
        else -> "OFFLINE"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                LivePulseDot(
                    color = statusColor,
                    isPulsing = isConnected || isConnecting,
                    size = 7.dp
                )
                Column {
                    Text(
                        text = "MAGPIE PULSE",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = "$statusPrefix • $hostLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clickable(onClick = onOpenServerDialog)
                            .testTag("top_connection_status")
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = onOpenAiAgent,
                    shape = CircleShape,
                    color = VoltContainer,
                    border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("top_ai_agent_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Open Magpie AI Guide",
                            tint = VoltPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Surface(
                    onClick = onOpenAccountSheet,
                    shape = CircleShape,
                    color = CarbonSurface,
                    border = BorderStroke(
                        1.dp,
                        if (isCloudSyncing) VoltPrimary else CarbonHairline
                    ),
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("top_account_sync_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isCloudSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = VoltPrimary
                            )
                        } else {
                            Icon(
                                imageVector = if (isSignedIn) Icons.Default.AccountCircle else Icons.Default.CloudOff,
                                contentDescription = "Sync, Alerts and Privacy",
                                tint = if (isSignedIn) SignalMint else SignalSky,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Surface(
                    onClick = onOpenExportSheet,
                    shape = CircleShape,
                    color = CarbonSurface,
                    border = BorderStroke(1.dp, CarbonHairline),
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("top_export_share_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Export and share telemetry report",
                            tint = InkPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                Surface(
                    onClick = onOpenServerDialog,
                    shape = RoundedCornerShape(20.dp),
                    color = CarbonSurface,
                    border = BorderStroke(1.dp, CarbonHairlineStrong),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("server_profile_switcher_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Dns,
                            contentDescription = "Server Profile Switcher",
                            tint = VoltPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Node",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun StudioFloatingDockNavBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = CarbonSurface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, CarbonHairlineStrong),
            shadowElevation = 12.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    val icon = when (tab) {
                        MainTab.HEALTH -> if (selected) Icons.Filled.MonitorHeart else Icons.Outlined.MonitorHeart
                        MainTab.BENCH -> if (selected) Icons.Filled.Speed else Icons.Outlined.Speed
                        MainTab.RANKS -> if (selected) Icons.Filled.EmojiEvents else Icons.Outlined.EmojiEvents
                        MainTab.GROUPS -> if (selected) Icons.Filled.Hub else Icons.Outlined.Hub
                        MainTab.HISTORY -> if (selected) Icons.Filled.History else Icons.Outlined.History
                    }
                    val pillBg by animateColorAsState(
                        targetValue = if (selected) VoltPrimary else Color.Transparent,
                        animationSpec = tween(180),
                        label = "dock_bg"
                    )
                    val contentTint by animateColorAsState(
                        targetValue = if (selected) VoltInk else InkSecondary,
                        animationSpec = tween(180),
                        label = "dock_tint"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(pillBg)
                            .clickable { onSelectTab(tab) }
                            .testTag("bottom_nav_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = contentTint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = contentTint,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AgentActionType
import com.example.data.AgentChatMessage
import com.example.data.AgentSheetTab
import com.example.data.AiBenchVerdict
import com.example.data.AiSmartSuggestion
import com.example.data.AiSuggestedGroup
import com.example.data.AnalyticsMetricMode
import com.example.data.BenchModelSortMode
import com.example.data.BenchmarkLayoutMode
import com.example.data.BenchmarkPreset
import com.example.data.BenchmarkRecordEntity
import com.example.data.CloudSyncStatus
import com.example.data.CurrencyCode
import com.example.data.DiscoveredGatewayNode
import com.example.data.ExportFormat
import com.example.data.ExportScope
import com.example.data.FirestoreSyncRepository
import com.example.data.GatewayHelloResponse
import com.example.data.GatewayProtocol
import com.example.data.GatewayTelemetrySample
import com.example.data.GroupSortMode
import com.example.data.HealthCheckRecordEntity
import com.example.data.HealthSortMode
import com.example.data.HealthStatus
import com.example.data.HealthStatusFilter
import com.example.data.HistorySortMode
import com.example.data.HistoryTabMode
import com.example.data.LeaderboardSort
import com.example.data.LiveStreamState
import com.example.data.MagpieAgentService
import com.example.data.MagpieModelItem
import com.example.data.MagpieNetworkClient
import com.example.data.MagpieRepository
import com.example.data.ModelPreferenceEntity
import com.example.data.ModelScoreboardEntry
import com.example.data.ModelTrendSeries
import com.example.data.ProtocolProbeResult
import com.example.data.ProviderTagGroupSummary
import com.example.data.QuotaUsageUiState
import com.example.data.RanksStatusFilter
import com.example.data.RoutingGroupEntity
import com.example.data.RoutingMode
import com.example.data.ServerProfileEntity
import com.example.data.TelemetryExportFormatter
import com.example.data.WatchdogSettings
import com.example.domain.AgentCoordinator
import com.example.domain.CloudSyncCoordinator
import com.example.domain.QuotaProtocolCoordinator
import com.example.domain.ScoreboardCalculator
import com.example.security.NetworkSecurityValidator
import com.example.security.ParsedMagpieQrConfig
import com.example.watchdog.WatchdogPreferencesStore
import com.example.watchdog.WatchdogScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class MainTab(val route: String, val label: String) {
    HEALTH("health_sweep", "Health"),
    BENCH("live_benchmark", "Bench"),
    RANKS("scoreboard_ranks", "Ranks"),
    GROUPS("routing_groups", "Groups"),
    HISTORY("telemetry_history", "History")
}

data class RoutingGroupDraft(
    val isEditingExisting: Boolean = false,
    val groupId: String = "group/",
    val mode: RoutingMode = RoutingMode.SMART,
    val members: List<String> = emptyList(),
    val description: String = ""
)

class MagpiePulseViewModel(
    private val repository: MagpieRepository,
    private val cloudSync: FirestoreSyncRepository?,
    private val watchdogStore: WatchdogPreferencesStore?,
    initialUserId: String? = null,
    initialUserEmail: String? = null,
    initialUserDisplayName: String? = null
) : ViewModel() {

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    // Modular Domain Coordinators
    private val cloudCoordinator = CloudSyncCoordinator(
        scope = viewModelScope,
        repository = repository,
        cloudSync = cloudSync,
        onBanner = { _statusBannerMessage.value = it }
    )
    private val agentCoordinator = AgentCoordinator(
        scope = viewModelScope,
        agentService = MagpieAgentService(repository.networkClient)
    )
    private val quotaProtocolCoordinator = QuotaProtocolCoordinator(
        scope = viewModelScope,
        networkClient = repository.networkClient,
        onBanner = { _statusBannerMessage.value = it }
    )

    // Optional Google Auth state (null = Local-First Mode)
    private val _signedInUserId = MutableStateFlow(initialUserId)
    val signedInUserId: StateFlow<String?> = _signedInUserId.asStateFlow()

    private val _signedInEmail = MutableStateFlow(initialUserEmail)
    val signedInEmail: StateFlow<String?> = _signedInEmail.asStateFlow()

    private val _signedInDisplayName = MutableStateFlow(initialUserDisplayName)
    val signedInDisplayName: StateFlow<String?> = _signedInDisplayName.asStateFlow()

    val isCloudSyncEnabled: Boolean
        get() = cloudCoordinator.isCloudActive

    val cloudSyncStatus: StateFlow<CloudSyncStatus> = cloudCoordinator.cloudSyncStatus

    // Background Watchdog & Currency Preferences
    private val _watchdogSettings = MutableStateFlow(WatchdogSettings())
    val watchdogSettings: StateFlow<WatchdogSettings> = _watchdogSettings.asStateFlow()

    // Navigation & Global Sheets
    private val _currentTab = MutableStateFlow(MainTab.HEALTH)
    val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

    private val _showAccountSheet = MutableStateFlow(false)
    val showAccountSheet: StateFlow<Boolean> = _showAccountSheet.asStateFlow()

    private val _showProfileDialog = MutableStateFlow(false)
    val showProfileDialog: StateFlow<Boolean> = _showProfileDialog.asStateFlow()

    private val _showManageModelsSheet = MutableStateFlow(false)
    val showManageModelsSheet: StateFlow<Boolean> = _showManageModelsSheet.asStateFlow()

    // Core Local Room Flows
    val serverProfiles: StateFlow<List<ServerProfileEntity>> = repository.serverProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProfile: StateFlow<ServerProfileEntity?> = repository.activeProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val routingGroups: StateFlow<List<RoutingGroupEntity>> = repository.routingGroups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val modelPreferences: StateFlow<List<ModelPreferenceEntity>> = repository.modelPreferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Gateway Connection & Real-Time OkHttp Telemetry
    private val _helloStatus = MutableStateFlow<GatewayHelloResponse?>(null)
    val helloStatus: StateFlow<GatewayHelloResponse?> = _helloStatus.asStateFlow()

    val activeConnections: StateFlow<Int> = repository.networkClient.activeConnections
    val totalTokensObserved: StateFlow<Long> = repository.networkClient.totalTokensObserved

    private val _liveThroughputTps = MutableStateFlow(0f)
    val liveThroughputTps: StateFlow<Float> = _liveThroughputTps.asStateFlow()

    private val _liveTelemetryWindow = MutableStateFlow<List<GatewayTelemetrySample>>(emptyList())
    val liveTelemetryWindow: StateFlow<List<GatewayTelemetrySample>> = _liveTelemetryWindow.asStateFlow()

    // Live Quotas, Usage Analytics, Multi-Protocol & LAN Discovery (from coordinator)
    val quotaUsageState: StateFlow<QuotaUsageUiState> = quotaProtocolCoordinator.quotaUsageState
    val protocolResults: StateFlow<Map<GatewayProtocol, ProtocolProbeResult>> = quotaProtocolCoordinator.protocolResults
    val probingProtocols: StateFlow<Set<GatewayProtocol>> = quotaProtocolCoordinator.probingProtocols
    val isDiscoveringLan: StateFlow<Boolean> = quotaProtocolCoordinator.isDiscoveringLan
    val discoveredLanNodes: StateFlow<List<DiscoveredGatewayNode>> = quotaProtocolCoordinator.discoveredLanNodes

    // Discovered Gateway Catalog & Health Sweep
    private val _discoveredModelIds = MutableStateFlow<List<String>>(emptyList())
    private val _probingModelIds = MutableStateFlow<Set<String>>(emptySet())
    private val _isSweepRunning = MutableStateFlow(false)
    val isSweepRunning: StateFlow<Boolean> = _isSweepRunning.asStateFlow()

    private val _healthSearchQuery = MutableStateFlow("")
    val healthSearchQuery: StateFlow<String> = _healthSearchQuery.asStateFlow()

    private val _selectedProviderFilter = MutableStateFlow("ALL")
    val selectedProviderFilter: StateFlow<String> = _selectedProviderFilter.asStateFlow()

    private val _healthStatusFilter = MutableStateFlow(HealthStatusFilter.ALL)
    val healthStatusFilter: StateFlow<HealthStatusFilter> = _healthStatusFilter.asStateFlow()

    private val _healthSortMode = MutableStateFlow(HealthSortMode.NAME_ASC)
    val healthSortMode: StateFlow<HealthSortMode> = _healthSortMode.asStateFlow()

    // Live Benchmark Race & Comparison State
    private val _benchSearchQuery = MutableStateFlow("")
    val benchSearchQuery: StateFlow<String> = _benchSearchQuery.asStateFlow()

    private val _benchProviderFilter = MutableStateFlow("ALL")
    val benchProviderFilter: StateFlow<String> = _benchProviderFilter.asStateFlow()

    private val _benchSortMode = MutableStateFlow(BenchModelSortMode.NAME_ASC)
    val benchSortMode: StateFlow<BenchModelSortMode> = _benchSortMode.asStateFlow()

    private val _benchmarkLayoutMode = MutableStateFlow(BenchmarkLayoutMode.SIDE_BY_SIDE)
    val benchmarkLayoutMode: StateFlow<BenchmarkLayoutMode> = _benchmarkLayoutMode.asStateFlow()

    private val _sideBySideModelA = MutableStateFlow("")
    val sideBySideModelA: StateFlow<String> = _sideBySideModelA.asStateFlow()

    private val _sideBySideModelB = MutableStateFlow("")
    val sideBySideModelB: StateFlow<String> = _sideBySideModelB.asStateFlow()

    private val _selectedBenchmarkModels = MutableStateFlow<Set<String>>(emptySet())
    val selectedBenchmarkModels: StateFlow<Set<String>> = _selectedBenchmarkModels.asStateFlow()

    private val _selectedPreset = MutableStateFlow(BenchmarkPreset.SPEED_TEST)
    val selectedPreset: StateFlow<BenchmarkPreset> = _selectedPreset.asStateFlow()

    private val _benchmarkPrompt = MutableStateFlow(BenchmarkPreset.SPEED_TEST.prompt)
    val benchmarkPrompt: StateFlow<String> = _benchmarkPrompt.asStateFlow()

    private val _isBenchmarkRacing = MutableStateFlow(false)
    val isBenchmarkRacing: StateFlow<Boolean> = _isBenchmarkRacing.asStateFlow()

    private val _liveStreams = MutableStateFlow<Map<String, LiveStreamState>>(emptyMap())
    val liveStreams: StateFlow<Map<String, LiveStreamState>> = _liveStreams.asStateFlow()

    private var activeBenchmarkJob: Job? = null

    // Scoreboard & Export State
    private val _leaderboardSort = MutableStateFlow(LeaderboardSort.COMPOSITE)
    val leaderboardSort: StateFlow<LeaderboardSort> = _leaderboardSort.asStateFlow()

    private val _ranksSearchQuery = MutableStateFlow("")
    val ranksSearchQuery: StateFlow<String> = _ranksSearchQuery.asStateFlow()

    private val _ranksProviderFilter = MutableStateFlow("ALL")
    val ranksProviderFilter: StateFlow<String> = _ranksProviderFilter.asStateFlow()

    private val _ranksStatusFilter = MutableStateFlow(RanksStatusFilter.ALL)
    val ranksStatusFilter: StateFlow<RanksStatusFilter> = _ranksStatusFilter.asStateFlow()

    private val _scoreboardSelectedModels = MutableStateFlow<Set<String>>(emptySet())
    val scoreboardSelectedModels: StateFlow<Set<String>> = _scoreboardSelectedModels.asStateFlow()

    private val _analyticsMetricMode = MutableStateFlow(AnalyticsMetricMode.BOTH)
    val analyticsMetricMode: StateFlow<AnalyticsMetricMode> = _analyticsMetricMode.asStateFlow()

    private val _showExportSheet = MutableStateFlow(false)
    val showExportSheet: StateFlow<Boolean> = _showExportSheet.asStateFlow()

    private val _selectedExportFormat = MutableStateFlow(ExportFormat.MARKDOWN)
    val selectedExportFormat: StateFlow<ExportFormat> = _selectedExportFormat.asStateFlow()

    private val _selectedExportScope = MutableStateFlow(ExportScope.FULL_REPORT)
    val selectedExportScope: StateFlow<ExportScope> = _selectedExportScope.asStateFlow()

    // Routing Groups Filter & Editor State
    private val _groupsSearchQuery = MutableStateFlow("")
    val groupsSearchQuery: StateFlow<String> = _groupsSearchQuery.asStateFlow()

    private val _groupsModeFilter = MutableStateFlow("ALL")
    val groupsModeFilter: StateFlow<String> = _groupsModeFilter.asStateFlow()

    private val _groupsSortMode = MutableStateFlow(GroupSortMode.RECENT)
    val groupsSortMode: StateFlow<GroupSortMode> = _groupsSortMode.asStateFlow()

    private val _groupEditorDraft = MutableStateFlow<RoutingGroupDraft?>(null)
    val groupEditorDraft: StateFlow<RoutingGroupDraft?> = _groupEditorDraft.asStateFlow()

    private val _testingGroupIds = MutableStateFlow<Set<String>>(emptySet())
    val testingGroupIds: StateFlow<Set<String>> = _testingGroupIds.asStateFlow()

    // History Filter State
    private val _historyTabMode = MutableStateFlow(HistoryTabMode.BENCHMARKS)
    val historyTabMode: StateFlow<HistoryTabMode> = _historyTabMode.asStateFlow()

    private val _historySearchQuery = MutableStateFlow("")
    val historySearchQuery: StateFlow<String> = _historySearchQuery.asStateFlow()

    private val _historyProviderFilter = MutableStateFlow("ALL")
    val historyProviderFilter: StateFlow<String> = _historyProviderFilter.asStateFlow()

    private val _historySortMode = MutableStateFlow(HistorySortMode.NEWEST)
    val historySortMode: StateFlow<HistorySortMode> = _historySortMode.asStateFlow()

    // Magpie AI Agent State (delegated to AgentCoordinator)
    val showAgentSheet: StateFlow<Boolean> = agentCoordinator.showAgentSheet
    val agentSelectedTab: StateFlow<AgentSheetTab> = agentCoordinator.agentSelectedTab
    val selectedAgentModelId: StateFlow<String> = agentCoordinator.selectedAgentModelId
    val isAgentThinking: StateFlow<Boolean> = agentCoordinator.isAgentThinking
    val agentErrorMessage: StateFlow<String?> = agentCoordinator.agentErrorMessage
    val agentTaskPromptInput: StateFlow<String> = agentCoordinator.agentTaskPromptInput
    val agentTaskSuggestedGroup: StateFlow<AiSuggestedGroup?> = agentCoordinator.agentTaskSuggestedGroup
    val agentSmartSuggestions: StateFlow<List<AiSmartSuggestion>> = agentCoordinator.agentSmartSuggestions
    val agentChatMessages: StateFlow<List<AgentChatMessage>> = agentCoordinator.agentChatMessages
    val isBenchAiLoading: StateFlow<Boolean> = agentCoordinator.isBenchAiLoading
    val benchAiVerdict: StateFlow<AiBenchVerdict?> = agentCoordinator.benchAiVerdict
    val benchAiSetupMessage: StateFlow<String?> = agentCoordinator.benchAiSetupMessage
    val benchAiError: StateFlow<String?> = agentCoordinator.benchAiError

    // Derived Catalog & Scoreboard Flows
    val allCatalogModels: StateFlow<List<MagpieModelItem>> = combine(
        _discoveredModelIds,
        routingGroups,
        repository.healthHistory,
        _probingModelIds,
        modelPreferences
    ) { modelIds, groups, healthRecords, probingIds, prefs ->
        val prefByModel = prefs.associateBy { it.modelId }
        val allIds = (modelIds + groups.map { it.groupId }).distinct()
        val latestRecordByModel = healthRecords.groupBy { it.modelId }
            .mapValues { (_, list) -> list.maxByOrNull { it.timestamp } }

        allIds.map { id ->
            val provider = MagpieNetworkClient.extractProvider(id)
            val latest = latestRecordByModel[id]
            val pref = prefByModel[id]
            val status = latest?.status?.let {
                runCatching { HealthStatus.valueOf(it) }.getOrNull()
            } ?: HealthStatus.UNTESTED

            MagpieModelItem(
                id = id,
                provider = provider,
                isGroup = id.startsWith("group/"),
                latestStatus = status,
                latestHttpCode = latest?.httpCode ?: 0,
                latestLatencyMs = latest?.latencyMs ?: 0L,
                rawErrorPayload = latest?.rawErrorPayload,
                latestSnippet = latest?.responseSnippet,
                isProbing = probingIds.contains(id),
                isDisabled = pref?.disabled == true,
                isRemoved = pref?.removed == true
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val visibleCatalogModels: StateFlow<List<MagpieModelItem>> = combine(allCatalogModels) { (models) ->
        models.filterNot { it.isRemoved }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeEnabledModels: StateFlow<List<MagpieModelItem>> = combine(allCatalogModels) { (models) ->
        models.filter { !it.isRemoved && !it.isDisabled }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredHealthModels: StateFlow<List<MagpieModelItem>> = combine(
        visibleCatalogModels,
        _healthSearchQuery,
        _selectedProviderFilter,
        _healthStatusFilter,
        _healthSortMode
    ) { models, query, providerFilter, statusFilter, sortMode ->
        val filtered = models.filter { item ->
            val matchesQuery = query.isBlank() ||
                item.id.contains(query, ignoreCase = true) ||
                item.provider.contains(query, ignoreCase = true)
            val matchesProvider = providerFilter == "ALL" ||
                item.provider.equals(providerFilter, ignoreCase = true)
            val matchesStatus = when (statusFilter) {
                HealthStatusFilter.ALL -> true
                HealthStatusFilter.HEALTHY -> !item.isDisabled && item.latestStatus == HealthStatus.HEALTHY
                HealthStatusFilter.ISSUES -> !item.isDisabled && (
                    item.latestStatus == HealthStatus.QUOTA_EXHAUSTED ||
                        item.latestStatus == HealthStatus.AUTH_ERROR ||
                        item.latestStatus == HealthStatus.DOWN_TIMEOUT
                    )
                HealthStatusFilter.UNTESTED -> !item.isDisabled && item.latestStatus == HealthStatus.UNTESTED
                HealthStatusFilter.DISABLED -> item.isDisabled
            }
            matchesQuery && matchesProvider && matchesStatus
        }

        when (sortMode) {
            HealthSortMode.NAME_ASC -> filtered.sortedWith(
                compareBy<MagpieModelItem> { it.isDisabled }.thenBy { it.id.lowercase() }
            )
            HealthSortMode.FASTEST_LATENCY -> filtered.sortedWith(
                compareBy<MagpieModelItem> { it.isDisabled }
                    .thenBy { if (it.latestLatencyMs > 0) it.latestLatencyMs else Long.MAX_VALUE }
                    .thenBy { it.id.lowercase() }
            )
            HealthSortMode.STATUS -> filtered.sortedWith(
                compareBy<MagpieModelItem> { it.isDisabled }
                    .thenBy { statusPriority(it.latestStatus) }
                    .thenBy { it.id.lowercase() }
            )
            HealthSortMode.PROVIDER -> filtered.sortedWith(
                compareBy<MagpieModelItem> { it.isDisabled }
                    .thenBy { it.provider.lowercase() }
                    .thenBy { it.id.lowercase() }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredBenchModels: StateFlow<List<MagpieModelItem>> = combine(
        activeEnabledModels,
        _benchSearchQuery,
        _benchProviderFilter,
        _benchSortMode
    ) { models, query, providerFilter, sortMode ->
        val filtered = models.filter { item ->
            val matchesQuery = query.isBlank() ||
                item.id.contains(query, ignoreCase = true) ||
                item.provider.contains(query, ignoreCase = true)
            val matchesProvider = providerFilter == "ALL" ||
                item.provider.equals(providerFilter, ignoreCase = true)
            matchesQuery && matchesProvider
        }
        when (sortMode) {
            BenchModelSortMode.NAME_ASC -> filtered.sortedBy { it.id.lowercase() }
            BenchModelSortMode.FASTEST_LATENCY -> filtered.sortedWith(
                compareBy<MagpieModelItem> { if (it.latestLatencyMs > 0) it.latestLatencyMs else Long.MAX_VALUE }
                    .thenBy { it.id.lowercase() }
            )
            BenchModelSortMode.PROVIDER -> filtered.sortedWith(
                compareBy<MagpieModelItem> { it.provider.lowercase() }.thenBy { it.id.lowercase() }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val availableProviders: StateFlow<List<String>> = combine(visibleCatalogModels) { (models) ->
        listOf("ALL") + models.map { it.provider }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("ALL"))

    val scoreboardEntries: StateFlow<List<ModelScoreboardEntry>> = combine(
        repository.benchmarkHistory,
        repository.healthHistory,
        _leaderboardSort,
        modelPreferences
    ) { benchmarks, healthChecks, sortMode, prefs ->
        ScoreboardCalculator.computeScoreboardEntries(benchmarks, healthChecks, sortMode, prefs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ranksAvailableProviders: StateFlow<List<String>> = combine(scoreboardEntries) { (entries) ->
        listOf("ALL") + entries.map { it.provider }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("ALL"))

    val filteredScoreboardEntries: StateFlow<List<ModelScoreboardEntry>> = combine(
        scoreboardEntries,
        _ranksSearchQuery,
        _ranksProviderFilter,
        _ranksStatusFilter
    ) { entries, query, providerFilter, statusFilter ->
        entries.filter { entry ->
            val matchesQuery = query.isBlank() ||
                entry.modelId.contains(query, ignoreCase = true) ||
                entry.provider.contains(query, ignoreCase = true)
            val matchesProvider = providerFilter == "ALL" ||
                entry.provider.equals(providerFilter, ignoreCase = true)
            val matchesStatus = when (statusFilter) {
                RanksStatusFilter.ALL -> true
                RanksStatusFilter.HEALTHY -> entry.latestStatus == HealthStatus.HEALTHY
                RanksStatusFilter.QUOTA_EXHAUSTED -> entry.latestStatus == HealthStatus.QUOTA_EXHAUSTED
                RanksStatusFilter.ERRORS -> entry.latestStatus == HealthStatus.AUTH_ERROR ||
                    entry.latestStatus == HealthStatus.DOWN_TIMEOUT
                RanksStatusFilter.UNTESTED -> entry.latestStatus == HealthStatus.UNTESTED
            }
            matchesQuery && matchesProvider && matchesStatus
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredRoutingGroups: StateFlow<List<RoutingGroupEntity>> = combine(
        routingGroups,
        _groupsSearchQuery,
        _groupsModeFilter,
        _groupsSortMode
    ) { groups, query, modeFilter, sortMode ->
        val filtered = groups.filter { group ->
            val matchesQuery = query.isBlank() ||
                group.groupId.contains(query, ignoreCase = true) ||
                group.description.contains(query, ignoreCase = true) ||
                group.membersCsv.contains(query, ignoreCase = true)
            val matchesMode = modeFilter == "ALL" ||
                group.mode.equals(modeFilter, ignoreCase = true)
            matchesQuery && matchesMode
        }
        when (sortMode) {
            GroupSortMode.RECENT -> filtered.sortedByDescending { it.updatedAt }
            GroupSortMode.NAME_ASC -> filtered.sortedBy { it.groupId.lowercase() }
            GroupSortMode.MOST_MEMBERS -> filtered.sortedWith(
                compareByDescending<RoutingGroupEntity> { it.members.size }
                    .thenBy { it.groupId.lowercase() }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val providerTagGroups: StateFlow<List<ProviderTagGroupSummary>> = combine(
        activeEnabledModels,
        routingGroups
    ) { models, groups ->
        ScoreboardCalculator.buildProviderTagGroups(models, groups)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val historyAvailableProviders: StateFlow<List<String>> = combine(
        repository.benchmarkHistory,
        repository.healthHistory
    ) { benchmarks, health ->
        listOf("ALL") + (benchmarks.map { it.provider } + health.map { it.provider }).distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("ALL"))

    val filteredBenchmarkHistory: StateFlow<List<BenchmarkRecordEntity>> = combine(
        repository.benchmarkHistory,
        _historySearchQuery,
        _historyProviderFilter,
        _historySortMode
    ) { items, query, providerFilter, sortMode ->
        val filtered = items.filter { rec ->
            val matchesQuery = query.isBlank() ||
                rec.modelId.contains(query, ignoreCase = true) ||
                rec.presetName.contains(query, ignoreCase = true) ||
                rec.promptText.contains(query, ignoreCase = true)
            val matchesProvider = providerFilter == "ALL" ||
                rec.provider.equals(providerFilter, ignoreCase = true)
            matchesQuery && matchesProvider
        }
        when (sortMode) {
            HistorySortMode.NEWEST -> filtered.sortedByDescending { it.timestamp }
            HistorySortMode.OLDEST -> filtered.sortedBy { it.timestamp }
            HistorySortMode.FASTEST -> filtered.sortedBy { it.ttftMs }
            HistorySortMode.HIGHEST_TPS -> filtered.sortedByDescending { it.tps }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredHealthHistory: StateFlow<List<HealthCheckRecordEntity>> = combine(
        repository.healthHistory,
        _historySearchQuery,
        _historyProviderFilter,
        _historySortMode
    ) { items, query, providerFilter, sortMode ->
        val filtered = items.filter { rec ->
            val matchesQuery = query.isBlank() ||
                rec.modelId.contains(query, ignoreCase = true) ||
                rec.status.contains(query, ignoreCase = true)
            val matchesProvider = providerFilter == "ALL" ||
                rec.provider.equals(providerFilter, ignoreCase = true)
            matchesQuery && matchesProvider
        }
        when (sortMode) {
            HistorySortMode.NEWEST -> filtered.sortedByDescending { it.timestamp }
            HistorySortMode.OLDEST -> filtered.sortedBy { it.timestamp }
            HistorySortMode.FASTEST, HistorySortMode.HIGHEST_TPS -> filtered.sortedBy { it.latencyMs }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trendSeries24h: StateFlow<List<ModelTrendSeries>> = combine(
        scoreboardEntries,
        repository.benchmarkHistory,
        _scoreboardSelectedModels
    ) { entries, allBenchmarks, selectedIds ->
        ScoreboardCalculator.computeTrendSeries24h(entries, allBenchmarks, selectedIds)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exportPreviewPayload: StateFlow<String> = combine(
        _selectedExportFormat,
        _selectedExportScope,
        activeProfile,
        scoreboardEntries,
        repository.benchmarkHistory
    ) { format, scope, profile, scoreboard, benchmarks ->
        val now = System.currentTimeMillis()
        val last24hBenchmarks = benchmarks.filter { it.timestamp >= now - 24 * 3_600_000L }
        TelemetryExportFormatter.generateExportPayload(
            format = format,
            scope = scope,
            activeProfile = profile,
            scoreboard = scoreboard,
            benchmarks24h = last24hBenchmarks,
            trendSeries = trendSeries24h.value
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    init {
        viewModelScope.launch {
            repository.ensureDefaultProfile()
            activeProfile.collect { profile ->
                if (profile != null) {
                    refreshGatewayAndModels(profile)
                }
            }
        }
        viewModelScope.launch {
            watchdogStore?.settingsFlow?.collect { settings ->
                _watchdogSettings.value = settings
            }
        }
        startLiveTelemetrySampler()
        if (!initialUserId.isNullOrBlank()) {
            cloudCoordinator.bindUser(initialUserId, initialUserEmail, initialUserDisplayName)
        }
    }

    fun onAuthUserChanged(userId: String?, email: String?, displayName: String?) {
        _signedInUserId.value = userId
        _signedInEmail.value = email
        _signedInDisplayName.value = displayName
        cloudCoordinator.bindUser(userId, email, displayName)
    }

    private fun startLiveTelemetrySampler() {
        viewModelScope.launch {
            val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)
            var tick = 0
            while (isActive) {
                val tps = repository.networkClient.sampleLiveThroughputTps()
                val conns = repository.networkClient.activeConnections.value
                _liveThroughputTps.value = tps
                val sample = GatewayTelemetrySample(
                    sampleIndex = tick++,
                    timeLabel = timeFmt.format(Date()),
                    throughputTps = tps,
                    activeConnections = conns
                )
                _liveTelemetryWindow.update { current ->
                    (current + sample).takeLast(16)
                }
                delay(1000L)
            }
        }
    }

    fun triggerManualCloudSync() = cloudCoordinator.triggerManualCloudSync()

    fun setAccountSheetVisible(visible: Boolean) { _showAccountSheet.value = visible }
    fun selectTab(tab: MainTab) { _currentTab.value = tab }
    fun setProfileDialogVisible(visible: Boolean) { _showProfileDialog.value = visible }
    fun setManageModelsSheetVisible(visible: Boolean) { _showManageModelsSheet.value = visible }
    fun dismissBannerMessage() { _statusBannerMessage.value = null }
    fun showBannerMessage(message: String) { _statusBannerMessage.value = message }

    // Watchdog & Currency Settings
    fun updateWatchdogSettings(
        context: Context,
        transform: (WatchdogSettings) -> WatchdogSettings
    ) {
        viewModelScope.launch {
            val updated = watchdogStore?.updateSettings(transform) ?: transform(_watchdogSettings.value)
            _watchdogSettings.value = updated
            WatchdogScheduler.syncSchedule(context, updated)
        }
    }

    fun setCurrencyCode(context: Context, currency: CurrencyCode) {
        updateWatchdogSettings(context) { it.copy(currencyCode = currency) }
    }

    // Health Filter & Sort Controls
    fun updateHealthSearch(query: String) { _healthSearchQuery.value = query }
    fun selectProviderFilter(provider: String) { _selectedProviderFilter.value = provider }
    fun selectHealthStatusFilter(filter: HealthStatusFilter) { _healthStatusFilter.value = filter }
    fun selectHealthSortMode(sort: HealthSortMode) { _healthSortMode.value = sort }

    // Model Management: Disable, Remove, Restore
    fun toggleModelDisabled(modelId: String) {
        viewModelScope.launch {
            val existing = modelPreferences.value.firstOrNull { it.modelId == modelId }
            val nextDisabled = !(existing?.disabled ?: false)
            val updated = ModelPreferenceEntity(
                modelId = modelId,
                disabled = nextDisabled,
                removed = false,
                updatedAt = System.currentTimeMillis()
            )
            repository.saveModelPreference(updated)
            if (nextDisabled) _selectedBenchmarkModels.update { it - modelId }
            cloudCoordinator.syncModelPreference(updated)
            _statusBannerMessage.value = if (nextDisabled) {
                "Disabled $modelId (excluded from sweeps & benchmarks)"
            } else {
                "Re-enabled $modelId"
            }
        }
    }

    fun removeModel(modelId: String) {
        viewModelScope.launch {
            val updated = ModelPreferenceEntity(
                modelId = modelId,
                disabled = true,
                removed = true,
                updatedAt = System.currentTimeMillis()
            )
            repository.saveModelPreference(updated)
            _selectedBenchmarkModels.update { it - modelId }
            _scoreboardSelectedModels.update { it - modelId }
            if (_sideBySideModelA.value == modelId) _sideBySideModelA.value = ""
            if (_sideBySideModelB.value == modelId) _sideBySideModelB.value = ""
            cloudCoordinator.syncModelPreference(updated)
            _statusBannerMessage.value = "Removed $modelId from catalog (restore anytime in Manage Models)"
        }
    }

    fun restoreModel(modelId: String) {
        viewModelScope.launch {
            repository.removeModelPreference(modelId)
            cloudCoordinator.deleteModelPreference(modelId)
            _statusBannerMessage.value = "Restored $modelId to active catalog"
        }
    }

    fun restoreAllManagedModels() {
        viewModelScope.launch {
            modelPreferences.value.forEach { pref ->
                repository.removeModelPreference(pref.modelId)
                cloudCoordinator.deleteModelPreference(pref.modelId)
            }
            _statusBannerMessage.value = "Restored all disabled and removed models"
        }
    }

    // Bench, Ranks, Groups & History Filters
    fun updateBenchSearch(query: String) { _benchSearchQuery.value = query }
    fun selectBenchProviderFilter(provider: String) { _benchProviderFilter.value = provider }
    fun selectBenchSortMode(sort: BenchModelSortMode) { _benchSortMode.value = sort }
    fun updateRanksSearch(query: String) { _ranksSearchQuery.value = query }
    fun selectRanksProviderFilter(provider: String) { _ranksProviderFilter.value = provider }
    fun selectRanksStatusFilter(status: RanksStatusFilter) { _ranksStatusFilter.value = status }
    fun clearRanksFilters() {
        _ranksSearchQuery.value = ""
        _ranksProviderFilter.value = "ALL"
        _ranksStatusFilter.value = RanksStatusFilter.ALL
        _leaderboardSort.value = LeaderboardSort.COMPOSITE
    }
    fun updateGroupsSearch(query: String) { _groupsSearchQuery.value = query }
    fun selectGroupsModeFilter(mode: String) { _groupsModeFilter.value = mode }
    fun selectGroupsSortMode(sort: GroupSortMode) { _groupsSortMode.value = sort }
    fun selectHistoryTabMode(mode: HistoryTabMode) { _historyTabMode.value = mode }
    fun updateHistorySearch(query: String) { _historySearchQuery.value = query }
    fun selectHistoryProviderFilter(provider: String) { _historyProviderFilter.value = provider }
    fun selectHistorySortMode(sort: HistorySortMode) { _historySortMode.value = sort }

    fun deleteBenchmarkHistoryItem(record: BenchmarkRecordEntity) {
        viewModelScope.launch {
            repository.deleteBenchmarkRecord(record.id)
            cloudCoordinator.deleteBenchmarkRun(record.modelId, record.timestamp)
        }
    }

    fun deleteHealthHistoryItem(record: HealthCheckRecordEntity) {
        viewModelScope.launch {
            repository.deleteHealthRecord(record.id)
            cloudCoordinator.deleteHealthCheckRun(record.modelId, record.timestamp)
        }
    }

    fun rerunBenchmarkFromHistory(record: BenchmarkRecordEntity) {
        _sideBySideModelA.value = record.modelId
        _selectedBenchmarkModels.update { it + record.modelId }
        _benchmarkPrompt.value = record.promptText
        val matchedPreset = BenchmarkPreset.entries.firstOrNull { it.title == record.presetName }
        _selectedPreset.value = matchedPreset ?: BenchmarkPreset.CUSTOM
        _currentTab.value = MainTab.BENCH
    }

    // Gateway Refresh + Quotas & Usage Refresh
    fun refreshGatewayAndModels(profileOverride: ServerProfileEntity? = null) {
        val profile = profileOverride ?: activeProfile.value ?: return
        viewModelScope.launch {
            val hello = repository.networkClient.verifyGatewayHello(profile)
            _helloStatus.value = hello

            repository.networkClient.fetchModels(profile).onSuccess { ids ->
                _discoveredModelIds.value = ids
                val blockedIds = modelPreferences.value
                    .filter { it.disabled || it.removed }
                    .map { it.modelId }
                    .toSet()
                val usableIds = ids.filterNot { blockedIds.contains(it) }
                if (usableIds.isNotEmpty()) {
                    if (_sideBySideModelA.value.isBlank() || !usableIds.contains(_sideBySideModelA.value)) {
                        _sideBySideModelA.value = usableIds.first()
                    }
                    if (_sideBySideModelB.value.isBlank() || !usableIds.contains(_sideBySideModelB.value)) {
                        _sideBySideModelB.value = usableIds.getOrElse(1) { usableIds.first() }
                    }
                    if (_selectedBenchmarkModels.value.isEmpty()) {
                        _selectedBenchmarkModels.value = usableIds.take(2).toSet()
                    }
                }
            }.onFailure { err ->
                _discoveredModelIds.value = emptyList()
                _statusBannerMessage.value = err.localizedMessage
                    ?: "Could not reach ${profile.gatewayBaseUrl}/v1/models"
            }

            if (hello.connected) {
                quotaProtocolCoordinator.refreshQuotasAndUsage(profile)
            }

            repository.networkClient.fetchRemoteGroups(profile).onSuccess { remoteGroups ->
                remoteGroups.forEach {
                    repository.saveRoutingGroup(it)
                    cloudCoordinator.syncRoutingGroup(it)
                }
            }
        }
    }

    fun refreshQuotasAndUsage() {
        val profile = activeProfile.value ?: return
        quotaProtocolCoordinator.refreshQuotasAndUsage(profile)
    }

    fun probeSingleProtocol(protocol: GatewayProtocol) {
        val profile = activeProfile.value ?: return
        val targetModel = resolveProtocolTestModel()
        quotaProtocolCoordinator.probeSingleProtocol(profile, targetModel, protocol)
    }

    fun probeAllProtocols() {
        val profile = activeProfile.value ?: return
        val targetModel = resolveProtocolTestModel()
        quotaProtocolCoordinator.probeAllProtocols(profile, targetModel)
    }

    private fun resolveProtocolTestModel(): String {
        return _sideBySideModelA.value.takeIf { it.isNotBlank() }
            ?: _selectedBenchmarkModels.value.firstOrNull().orEmpty()
            ?: activeEnabledModels.value.firstOrNull()?.id.orEmpty()
    }

    fun scanLocalNetworkGateways(context: Context, port: Int = 3425) {
        quotaProtocolCoordinator.scanLocalNetworkGateways(context, port)
    }

    fun runConcurrentHealthSweep() {
        val profile = activeProfile.value ?: return
        if (_isSweepRunning.value) return
        val targets = filteredHealthModels.value
            .filter { !it.isDisabled && !it.isRemoved }
            .map { it.id }
        if (targets.isEmpty()) {
            _statusBannerMessage.value = "No active models available to sweep. Check filters or connect to a live Magpie gateway."
            return
        }

        viewModelScope.launch {
            _isSweepRunning.value = true
            _probingModelIds.value = targets.toSet()

            val semaphore = Semaphore(4)
            val results = targets.map { modelId ->
                async {
                    semaphore.withPermit {
                        val record = repository.networkClient.runHealthProbe(profile, modelId)
                        repository.recordHealthCheck(record)
                        cloudCoordinator.syncHealthCheckRun(record)
                        _probingModelIds.update { it - modelId }
                        record
                    }
                }
            }.awaitAll()
            _probingModelIds.value = emptySet()
            _isSweepRunning.value = false

            val healthyCount = results.count { it.status == HealthStatus.HEALTHY.name }
            val avgMs = results.map { it.latencyMs }.average().roundToInt()
            _statusBannerMessage.value =
                "Health sweep finished: $healthyCount/${results.size} HEALTHY (avg ${avgMs}ms)"
        }
    }

    fun runSingleHealthProbe(modelId: String) {
        val profile = activeProfile.value ?: return
        viewModelScope.launch {
            _probingModelIds.update { it + modelId }
            val record = repository.networkClient.runHealthProbe(profile, modelId)
            repository.recordHealthCheck(record)
            cloudCoordinator.syncHealthCheckRun(record)
            _probingModelIds.update { it - modelId }
        }
    }

    // Live Benchmark Controls
    fun setBenchmarkLayoutMode(mode: BenchmarkLayoutMode) { _benchmarkLayoutMode.value = mode }
    fun selectSideBySideModelA(modelId: String) {
        if (modelId == _sideBySideModelB.value && _sideBySideModelA.value.isNotBlank()) {
            _sideBySideModelB.value = _sideBySideModelA.value
        }
        _sideBySideModelA.value = modelId
    }
    fun selectSideBySideModelB(modelId: String) {
        if (modelId == _sideBySideModelA.value && _sideBySideModelB.value.isNotBlank()) {
            _sideBySideModelA.value = _sideBySideModelB.value
        }
        _sideBySideModelB.value = modelId
    }
    fun swapSideBySideModels() {
        val currentA = _sideBySideModelA.value
        _sideBySideModelA.value = _sideBySideModelB.value
        _sideBySideModelB.value = currentA
    }
    fun toggleBenchmarkModelSelection(modelId: String) {
        _selectedBenchmarkModels.update { current ->
            if (current.contains(modelId)) current - modelId else current + modelId
        }
    }
    fun selectBenchmarkPreset(preset: BenchmarkPreset) {
        _selectedPreset.value = preset
        if (preset != BenchmarkPreset.CUSTOM) _benchmarkPrompt.value = preset.prompt
    }
    fun updateBenchmarkPrompt(prompt: String) {
        _benchmarkPrompt.value = prompt
        if (_selectedPreset.value != BenchmarkPreset.CUSTOM && prompt != _selectedPreset.value.prompt) {
            _selectedPreset.value = BenchmarkPreset.CUSTOM
        }
    }

    fun startLiveBenchmarkRace() {
        val profile = activeProfile.value ?: return
        val selectedModels = if (_benchmarkLayoutMode.value == BenchmarkLayoutMode.SIDE_BY_SIDE) {
            listOf(_sideBySideModelA.value, _sideBySideModelB.value).filter { it.isNotBlank() }.distinct()
        } else {
            _selectedBenchmarkModels.value.toList().filter { it.isNotBlank() }
        }
        val prompt = _benchmarkPrompt.value.trim()
        if (selectedModels.isEmpty() || prompt.isEmpty()) {
            _statusBannerMessage.value = "Select active gateway models and enter a prompt to start benchmarking."
            return
        }

        activeBenchmarkJob?.cancel()
        val preset = _selectedPreset.value
        agentCoordinator.clearBenchVerdict()

        activeBenchmarkJob = viewModelScope.launch {
            _isBenchmarkRacing.value = true
            _liveStreams.value = selectedModels.associateWith { LiveStreamState(modelId = it, isRunning = true) }

            val completed = selectedModels.map { modelId ->
                async {
                    val finalState = repository.networkClient.streamBenchmark(
                        profile = profile,
                        modelId = modelId,
                        prompt = prompt,
                        maxTokens = preset.maxTokens
                    ) { updatedState ->
                        _liveStreams.update { map -> map + (modelId to updatedState) }
                    }

                    if (finalState.errorMessage == null && finalState.ttftMs != null) {
                        val record = BenchmarkRecordEntity(
                            modelId = modelId,
                            provider = MagpieNetworkClient.extractProvider(modelId),
                            presetName = preset.title,
                            promptText = prompt,
                            ttftMs = finalState.ttftMs,
                            tps = finalState.currentTps,
                            totalTimeMs = finalState.totalTimeMs,
                            tokenCount = finalState.tokenCount,
                            reasoningText = finalState.reasoningContent,
                            outputText = finalState.outputContent,
                            success = true
                        )
                        repository.recordBenchmark(record)
                        cloudCoordinator.syncBenchmarkRun(record)
                    }
                    finalState
                }
            }.awaitAll()

            _isBenchmarkRacing.value = false
            val winner = completed
                .filter { it.errorMessage == null && it.ttftMs != null }
                .minByOrNull { it.ttftMs ?: Long.MAX_VALUE }
            if (winner != null) {
                _statusBannerMessage.value =
                    "Race complete! Fastest TTFT: ${winner.modelId} (${winner.ttftMs}ms, ${winner.currentTps} tok/s)"
            }
        }
    }

    fun stopBenchmarkRace() {
        activeBenchmarkJob?.cancel()
        _isBenchmarkRacing.value = false
        _liveStreams.update { current ->
            current.mapValues { (_, state) ->
                if (state.isRunning) state.copy(isRunning = false, isCompleted = true) else state
            }
        }
    }

    // Scoreboard & Export Controls
    fun setLeaderboardSort(sort: LeaderboardSort) { _leaderboardSort.value = sort }
    fun toggleScoreboardModelSelection(modelId: String) {
        _scoreboardSelectedModels.update { current ->
            if (current.contains(modelId)) current - modelId else current + modelId
        }
    }
    fun setAnalyticsMetricMode(mode: AnalyticsMetricMode) { _analyticsMetricMode.value = mode }
    fun setExportSheetVisible(visible: Boolean) { _showExportSheet.value = visible }
    fun setExportFormat(format: ExportFormat) { _selectedExportFormat.value = format }
    fun setExportScope(scope: ExportScope) { _selectedExportScope.value = scope }
    fun notifyExportSuccess(message: String) { _statusBannerMessage.value = message }

    fun createRoutingGroupFromTopModels() {
        val checked = _scoreboardSelectedModels.value.toList()
        val topModels = checked.ifEmpty {
            filteredScoreboardEntries.value.filter { !it.isGroup }.take(3).map { it.modelId }
        }
        _groupEditorDraft.value = RoutingGroupDraft(
            isEditingExisting = false,
            groupId = "group/top-ranked-pool",
            mode = RoutingMode.SMART,
            members = topModels,
            description = "Generated from live Scoreboard (${_leaderboardSort.value.label})"
        )
        _currentTab.value = MainTab.GROUPS
    }

    // Routing Groups Management
    fun openCreateGroupSheet() {
        _groupEditorDraft.value = RoutingGroupDraft()
    }
    fun openEditGroupSheet(group: RoutingGroupEntity) {
        _groupEditorDraft.value = RoutingGroupDraft(
            isEditingExisting = true,
            groupId = group.groupId,
            mode = group.routingMode,
            members = group.members,
            description = group.description
        )
    }
    fun closeGroupSheet() { _groupEditorDraft.value = null }

    fun saveRoutingGroupDraft(draft: RoutingGroupDraft) {
        val profile = activeProfile.value ?: return
        val normalizedId = if (draft.groupId.trim().startsWith("group/")) {
            draft.groupId.trim()
        } else {
            "group/${draft.groupId.trim()}"
        }
        val entity = RoutingGroupEntity(
            groupId = normalizedId,
            mode = draft.mode.cliName,
            membersCsv = draft.members.joinToString(","),
            description = draft.description.ifBlank { "Magpie ${draft.mode.title} pool" },
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.saveRoutingGroup(entity)
            cloudCoordinator.syncRoutingGroup(entity)
            val remoteResult = repository.networkClient.saveRemoteGroup(profile, entity)
            _statusBannerMessage.value = remoteResult.getOrElse {
                "Saved $normalizedId locally (Port ${profile.webUiPort} unreachable — copy CLI command to apply)"
            }
            _groupEditorDraft.value = null
        }
    }

    fun deleteRoutingGroup(groupId: String) {
        viewModelScope.launch {
            repository.deleteRoutingGroup(groupId)
            cloudCoordinator.deleteRoutingGroup(groupId)
            _statusBannerMessage.value = "Removed routing group $groupId"
        }
    }

    fun testGroupFailover(group: RoutingGroupEntity) {
        val profile = activeProfile.value ?: return
        viewModelScope.launch {
            _testingGroupIds.update { it + group.groupId }
            val record = repository.networkClient.runHealthProbe(profile, group.groupId)
            repository.recordHealthCheck(record)
            cloudCoordinator.syncHealthCheckRun(record)

            val statusSummary = if (record.status == HealthStatus.HEALTHY.name) {
                "HTTP ${record.httpCode} OK (${group.routingMode.cliName})"
            } else {
                "HTTP ${record.httpCode} ${record.status}"
            }
            val updatedGroup = group.copy(
                lastTestedLatencyMs = record.latencyMs,
                lastTestedStatus = statusSummary,
                lastTestedOutput = record.responseSnippet
                    ?: record.rawErrorPayload?.take(120)
                    ?: "Probe completed",
                updatedAt = System.currentTimeMillis()
            )
            repository.saveRoutingGroup(updatedGroup)
            cloudCoordinator.syncRoutingGroup(updatedGroup)
            _testingGroupIds.update { it - group.groupId }
            _statusBannerMessage.value =
                "Failover probe on ${group.groupId}: ${record.latencyMs}ms ($statusSummary)"
        }
    }

    // Server Profile & Keystore Secret Management
    fun getProfileSecrets(profile: ServerProfileEntity): Pair<String, String> =
        repository.getProfileSecrets(profile)

    fun hasStoredSecrets(profile: ServerProfileEntity): Boolean =
        repository.hasStoredSecrets(profile)

    fun switchActiveProfile(profileId: Long) {
        viewModelScope.launch { repository.selectActiveProfile(profileId) }
    }

    fun saveServerProfile(
        profile: ServerProfileEntity,
        gatewayBearerKey: String = "",
        webUiToken: String = ""
    ) {
        viewModelScope.launch {
            repository.saveProfileWithSecrets(profile, gatewayBearerKey, webUiToken)
            cloudCoordinator.syncServerProfile(profile)
            val lockNote = if (gatewayBearerKey.isNotBlank() || webUiToken.isNotBlank()) " • Keys encrypted in Android Keystore" else ""
            _statusBannerMessage.value = "Saved '${profile.name}' (${profile.gatewayBaseUrl})$lockNote"
        }
    }

    fun applyQrPairingConfig(config: ParsedMagpieQrConfig) {
        val entity = ServerProfileEntity(
            name = config.name,
            host = config.host,
            gatewayPort = config.gatewayPort,
            webUiPort = config.webUiPort,
            useHttps = config.useHttps,
            secretRef = NetworkSecurityValidator.generateSecretRef(),
            isActive = true
        )
        saveServerProfile(entity, config.gatewayBearerKey, config.webUiToken)
    }

    fun deleteServerProfile(profileId: Long) {
        if (serverProfiles.value.size <= 1) return
        viewModelScope.launch { repository.deleteProfile(profileId) }
    }

    // One-Tap Provider Tag Grouping
    fun createGroupForProviderTag(provider: String) {
        val profile = activeProfile.value ?: return
        val summary = providerTagGroups.value.firstOrNull {
            it.provider.equals(provider, ignoreCase = true)
        } ?: return
        if (summary.modelIds.isEmpty()) return

        val entity = RoutingGroupEntity(
            groupId = summary.targetGroupId,
            mode = RoutingMode.SMART.cliName,
            membersCsv = summary.modelIds.joinToString(","),
            description = "Auto-grouped ${summary.provider.uppercase()} models (${summary.modelIds.size} targets)",
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.saveRoutingGroup(entity)
            cloudCoordinator.syncRoutingGroup(entity)
            val remoteResult = repository.networkClient.saveRemoteGroup(profile, entity)
            _statusBannerMessage.value = remoteResult.getOrElse {
                "Grouped ${summary.modelIds.size} ${summary.provider.uppercase()} models into ${summary.targetGroupId}"
            }
        }
    }

    fun createGroupsForAllProviders() {
        val profile = activeProfile.value ?: return
        val summaries = providerTagGroups.value.filter { it.modelIds.isNotEmpty() }
        if (summaries.isEmpty()) {
            _statusBannerMessage.value = "No active provider tags found to group yet."
            return
        }
        viewModelScope.launch {
            var syncedRemoteCount = 0
            summaries.forEach { summary ->
                val entity = RoutingGroupEntity(
                    groupId = summary.targetGroupId,
                    mode = RoutingMode.SMART.cliName,
                    membersCsv = summary.modelIds.joinToString(","),
                    description = "Auto-grouped ${summary.provider.uppercase()} models (${summary.modelIds.size} targets)",
                    updatedAt = System.currentTimeMillis()
                )
                repository.saveRoutingGroup(entity)
                cloudCoordinator.syncRoutingGroup(entity)
                if (repository.networkClient.saveRemoteGroup(profile, entity).isSuccess) {
                    syncedRemoteCount++
                }
            }
            _statusBannerMessage.value = if (syncedRemoteCount == summaries.size) {
                "Created ${summaries.size} provider pools and synced to Magpie :${profile.webUiPort}"
            } else {
                "Created ${summaries.size} provider pools locally ($syncedRemoteCount synced to :${profile.webUiPort})"
            }
        }
    }

    // Magpie AI Agent Actions (delegating to AgentCoordinator)
    fun openAgentSheet(tab: AgentSheetTab = AgentSheetTab.ASK_CHAT) {
        agentCoordinator.openAgentSheet(tab, activeProfile.value, activeEnabledModels.value, scoreboardEntries.value, routingGroups.value)
    }
    fun closeAgentSheet() = agentCoordinator.closeAgentSheet()
    fun clearAgentChat() = agentCoordinator.clearAgentChat()
    fun selectAgentTab(tab: AgentSheetTab) {
        agentCoordinator.selectAgentTab(tab, activeProfile.value, activeEnabledModels.value, scoreboardEntries.value, routingGroups.value)
    }
    fun selectAgentModel(modelId: String) = agentCoordinator.selectAgentModel(modelId)
    fun updateAgentTaskPrompt(text: String) = agentCoordinator.updateTaskPrompt(text)
    fun runAgentTaskGroupBuilder(taskDescription: String) {
        agentCoordinator.runTaskGroupBuilder(activeProfile.value, taskDescription, activeEnabledModels.value, scoreboardEntries.value, routingGroups.value)
    }
    fun refreshAgentSmartSuggestions() {
        agentCoordinator.refreshSmartSuggestions(activeProfile.value, activeEnabledModels.value, scoreboardEntries.value, routingGroups.value)
    }
    fun sendAgentChatQuestion(question: String) {
        agentCoordinator.sendChatQuestion(activeProfile.value, question, activeEnabledModels.value, scoreboardEntries.value, routingGroups.value)
    }

    fun executeAgentSmartSuggestion(suggestion: AiSmartSuggestion) {
        when (suggestion.actionType) {
            AgentActionType.CREATE_GROUP -> suggestion.suggestedGroup?.let { applyAiSuggestedGroupDirectly(it) }
            AgentActionType.OPEN_BENCH -> {
                if (suggestion.benchModels.isNotEmpty()) {
                    _benchmarkLayoutMode.value = BenchmarkLayoutMode.SIDE_BY_SIDE
                    _sideBySideModelA.value = suggestion.benchModels.first()
                    _sideBySideModelB.value = suggestion.benchModels.getOrElse(1) { suggestion.benchModels.first() }
                    _selectedBenchmarkModels.value = suggestion.benchModels.toSet()
                }
                if (!suggestion.benchPrompt.isNullOrBlank()) {
                    _selectedPreset.value = BenchmarkPreset.CUSTOM
                    _benchmarkPrompt.value = suggestion.benchPrompt
                }
                agentCoordinator.closeAgentSheet()
                _currentTab.value = MainTab.BENCH
                _statusBannerMessage.value = "Loaded AI-recommended matchup in Bench — tap Compare to run!"
            }
            AgentActionType.RUN_HEALTH_SWEEP -> {
                agentCoordinator.closeAgentSheet()
                _currentTab.value = MainTab.HEALTH
                runConcurrentHealthSweep()
            }
            AgentActionType.INFO_ONLY -> _statusBannerMessage.value = suggestion.title
        }
    }

    fun applyAiSuggestedGroupDirectly(suggestion: AiSuggestedGroup) {
        saveRoutingGroupDraft(
            RoutingGroupDraft(
                isEditingExisting = false,
                groupId = suggestion.groupId,
                mode = suggestion.mode,
                members = suggestion.members,
                description = "${suggestion.title}: ${suggestion.plainEnglishWhy}"
            )
        )
        agentCoordinator.closeAgentSheet()
        _currentTab.value = MainTab.GROUPS
    }

    fun customizeAiSuggestedGroupInEditor(suggestion: AiSuggestedGroup) {
        _groupEditorDraft.value = RoutingGroupDraft(
            isEditingExisting = false,
            groupId = suggestion.groupId,
            mode = suggestion.mode,
            members = suggestion.members,
            description = "${suggestion.title}: ${suggestion.plainEnglishWhy}"
        )
        agentCoordinator.closeAgentSheet()
        _currentTab.value = MainTab.GROUPS
    }

    fun requestBenchAiSetup(taskGoal: String) {
        agentCoordinator.requestBenchSetup(
            profile = activeProfile.value,
            taskGoal = taskGoal,
            enabledModels = activeEnabledModels.value,
            scoreboard = scoreboardEntries.value
        ) { setup ->
            _benchmarkLayoutMode.value = BenchmarkLayoutMode.SIDE_BY_SIDE
            _sideBySideModelA.value = setup.modelA
            _sideBySideModelB.value = setup.modelB
            _selectedBenchmarkModels.value = setOf(setup.modelA, setup.modelB)
            _selectedPreset.value = BenchmarkPreset.CUSTOM
            _benchmarkPrompt.value = setup.prompt
        }
    }

    fun requestBenchAiExplanation() {
        agentCoordinator.requestBenchExplanation(
            profile = activeProfile.value,
            prompt = _benchmarkPrompt.value,
            streams = _liveStreams.value.values.toList(),
            enabledModels = activeEnabledModels.value
        )
    }

    private fun statusPriority(status: HealthStatus): Int = when (status) {
        HealthStatus.HEALTHY -> 0
        HealthStatus.QUOTA_EXHAUSTED -> 1
        HealthStatus.AUTH_ERROR -> 2
        HealthStatus.DOWN_TIMEOUT -> 3
        HealthStatus.UNTESTED -> 4
    }
}

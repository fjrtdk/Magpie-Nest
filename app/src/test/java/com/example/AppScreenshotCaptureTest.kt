package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.example.data.AgentChatMessage
import com.example.data.AgentSheetTab
import com.example.data.AiBenchVerdict
import com.example.data.AiSuggestedGroup
import com.example.data.AnalyticsMetricMode
import com.example.data.BenchModelSortMode
import com.example.data.BenchmarkLayoutMode
import com.example.data.BenchmarkPreset
import com.example.data.BenchmarkRecordEntity
import com.example.data.CloudSyncStatus
import com.example.data.CurrencyCode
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
import com.example.data.MagpieModelItem
import com.example.data.ModelScoreboardEntry
import com.example.data.ModelTrendSeries
import com.example.data.ProtocolProbeResult
import com.example.data.ProviderTagGroupSummary
import com.example.data.QuotaUsageUiState
import com.example.data.QuotaWindowItem
import com.example.data.RanksStatusFilter
import com.example.data.RoutingGroupEntity
import com.example.data.RoutingMode
import com.example.data.ServerProfileEntity
import com.example.data.TrendPoint24h
import com.example.data.UsageAnalyticsSummary
import com.example.data.UsageModelBreakdown
import com.example.ui.HealthSweepScreen
import com.example.ui.HistoryScreen
import com.example.ui.LiveBenchmarkScreen
import com.example.ui.MagpieAgentSheetContent
import com.example.ui.MainTab
import com.example.ui.RoutingGroupsScreen
import com.example.ui.ScoreboardScreen
import com.example.ui.studioCarbonBackdrop
import com.example.ui.theme.CarbonHairlineStrong
import com.example.ui.theme.CarbonSurfaceModal
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * JVM Screenshot Capture Suite powered by Robolectric Native Graphics (Skia).
 * Renders the real Jetpack Compose UI screens at phone resolution (412x915dp @ 2x xhdpi)
 * into docs/screenshots/ for repository documentation and Google Stitch UI/UX redesign workflows.
 *
 * Note: Sample fixtures live strictly inside this test harness; zero mock data exists in runtime code.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class AppScreenshotCaptureTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val screenshotDir: File by lazy {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        val projectRoot = if (cwd.name == "app") cwd.parentFile ?: cwd else cwd
        File(projectRoot, "docs/screenshots").apply { mkdirs() }
    }

    private val sampleProfile = ServerProfileEntity(
        id = 1L,
        name = "Studio LAN Gateway",
        host = "192.168.1.42",
        gatewayPort = 3425,
        webUiPort = 3430,
        useHttps = false,
        isActive = true
    )

    private val sampleHello = GatewayHelloResponse(
        connected = true,
        name = "magpie",
        version = "0.9.4",
        latencyMs = 14L,
        message = "OK"
    )

    private val sampleModels = listOf(
        MagpieModelItem(
            id = "anthropic/claude-sonnet-4",
            provider = "anthropic",
            isGroup = false,
            latestStatus = HealthStatus.HEALTHY,
            latestHttpCode = 200,
            latestLatencyMs = 148L,
            latestSnippet = "READY"
        ),
        MagpieModelItem(
            id = "openai/gpt-4.1",
            provider = "openai",
            isGroup = false,
            latestStatus = HealthStatus.HEALTHY,
            latestHttpCode = 200,
            latestLatencyMs = 122L,
            latestSnippet = "READY"
        ),
        MagpieModelItem(
            id = "google/gemini-2.5-pro",
            provider = "google",
            isGroup = false,
            latestStatus = HealthStatus.HEALTHY,
            latestHttpCode = 200,
            latestLatencyMs = 164L,
            latestSnippet = "READY"
        ),
        MagpieModelItem(
            id = "deepseek/deepseek-r1",
            provider = "deepseek",
            isGroup = false,
            latestStatus = HealthStatus.QUOTA_EXHAUSTED,
            latestHttpCode = 429,
            latestLatencyMs = 210L,
            rawErrorPayload = """{"error":{"type":"rate_limit_error","message":"429 rolling window reached"}}"""
        ),
        MagpieModelItem(
            id = "group/daily-coding",
            provider = "group",
            isGroup = true,
            latestStatus = HealthStatus.HEALTHY,
            latestHttpCode = 200,
            latestLatencyMs = 131L,
            latestSnippet = "ROUTED -> anthropic/claude-sonnet-4"
        ),
        MagpieModelItem(
            id = "openai/o3-mini",
            provider = "openai",
            isGroup = false,
            latestStatus = HealthStatus.DOWN_TIMEOUT,
            latestHttpCode = 504,
            latestLatencyMs = 3012L,
            rawErrorPayload = """{"error":"Upstream gateway timeout after 3000ms"}"""
        )
    )

    private val sampleTelemetryWindow = listOf(
        GatewayTelemetrySample(0, "14:00", 42.5f, 2),
        GatewayTelemetrySample(1, "14:05", 68.2f, 3),
        GatewayTelemetrySample(2, "14:10", 95.4f, 4),
        GatewayTelemetrySample(3, "14:15", 84.1f, 3),
        GatewayTelemetrySample(4, "14:20", 128.6f, 5),
        GatewayTelemetrySample(5, "14:25", 112.0f, 4),
        GatewayTelemetrySample(6, "14:30", 146.8f, 6)
    )

    private val sampleQuotaUsage = QuotaUsageUiState(
        quotas = listOf(
            QuotaWindowItem(
                id = "q_claude_5h",
                provider = "anthropic",
                label = "Claude Pro 5h Window",
                accountLabel = "studio-primary",
                windowName = "5h",
                usedPercent = 28f,
                remainingPercent = 72f,
                resetAtEpochMs = System.currentTimeMillis() + 145 * 60_000L
            ),
            QuotaWindowItem(
                id = "q_openai_wk",
                provider = "openai",
                label = "Codex Weekly Allowance",
                accountLabel = "team-pool",
                windowName = "7d",
                usedPercent = 76f,
                remainingPercent = 24f,
                resetAtEpochMs = System.currentTimeMillis() + 18 * 3_600_000L
            ),
            QuotaWindowItem(
                id = "q_gemini_day",
                provider = "google",
                label = "Gemini 2.5 Daily Quota",
                accountLabel = "vertex-key",
                windowName = "24h",
                usedPercent = 14f,
                remainingPercent = 86f,
                resetAtEpochMs = System.currentTimeMillis() + 9 * 3_600_000L
            )
        ),
        usageSummary = UsageAnalyticsSummary(
            totalRequests = 184,
            inputTokens = 412_500L,
            outputTokens = 128_900L,
            cachedTokens = 196_400L,
            cacheHitPercent = 47.6f,
            totalCostUsd = 3.842,
            totalCostCny = 27.85,
            modelBreakdowns = listOf(
                UsageModelBreakdown("anthropic/claude-sonnet-4", 185_000L, 62_000L, 112_000L, 1.92, 74),
                UsageModelBreakdown("openai/gpt-4.1", 132_500L, 41_900L, 54_400L, 1.18, 63),
                UsageModelBreakdown("google/gemini-2.5-pro", 95_000L, 25_000L, 30_000L, 0.74, 47)
            )
        ),
        lastRefreshedMs = System.currentTimeMillis()
    )

    private val sampleScoreboardEntries = listOf(
        ModelScoreboardEntry(
            modelId = "openai/gpt-4.1",
            provider = "openai",
            isGroup = false,
            avgTtftMs = 122L,
            bestTtftMs = 98L,
            avgTps = 94.6,
            peakTps = 112.3,
            uptimePercent = 100.0,
            runCount = 12,
            healthCheckCount = 18,
            compositeScore = 96,
            recentTtftHistory = listOf(134L, 128L, 119L, 110L, 122L),
            latestStatus = HealthStatus.HEALTHY
        ),
        ModelScoreboardEntry(
            modelId = "anthropic/claude-sonnet-4",
            provider = "anthropic",
            isGroup = false,
            avgTtftMs = 148L,
            bestTtftMs = 131L,
            avgTps = 78.2,
            peakTps = 88.5,
            uptimePercent = 99.2,
            runCount = 10,
            healthCheckCount = 16,
            compositeScore = 91,
            recentTtftHistory = listOf(162L, 155L, 149L, 142L, 148L),
            latestStatus = HealthStatus.HEALTHY
        ),
        ModelScoreboardEntry(
            modelId = "google/gemini-2.5-pro",
            provider = "google",
            isGroup = false,
            avgTtftMs = 164L,
            bestTtftMs = 140L,
            avgTps = 86.4,
            peakTps = 102.0,
            uptimePercent = 98.5,
            runCount = 8,
            healthCheckCount = 14,
            compositeScore = 88,
            recentTtftHistory = listOf(180L, 172L, 165L, 159L, 164L),
            latestStatus = HealthStatus.HEALTHY
        ),
        ModelScoreboardEntry(
            modelId = "group/daily-coding",
            provider = "group",
            isGroup = true,
            avgTtftMs = 135L,
            bestTtftMs = 115L,
            avgTps = 84.0,
            peakTps = 95.2,
            uptimePercent = 100.0,
            runCount = 7,
            healthCheckCount = 12,
            compositeScore = 92,
            recentTtftHistory = listOf(140L, 138L, 132L, 129L, 135L),
            latestStatus = HealthStatus.HEALTHY
        ),
        ModelScoreboardEntry(
            modelId = "deepseek/deepseek-r1",
            provider = "deepseek",
            isGroup = false,
            avgTtftMs = 285L,
            bestTtftMs = 240L,
            avgTps = 54.1,
            peakTps = 62.8,
            uptimePercent = 82.0,
            runCount = 5,
            healthCheckCount = 10,
            compositeScore = 71,
            recentTtftHistory = listOf(310L, 295L, 275L, 260L, 285L),
            latestStatus = HealthStatus.QUOTA_EXHAUSTED
        )
    )

    private val sampleTrendSeries = listOf(
        ModelTrendSeries(
            modelId = "openai/gpt-4.1",
            isGroup = false,
            colorIndex = 0,
            points = listOf(
                TrendPoint24h(0, "04:00", 1L, 142f, 88f),
                TrendPoint24h(1, "08:00", 2L, 130f, 92f),
                TrendPoint24h(2, "12:00", 3L, 125f, 96f),
                TrendPoint24h(3, "16:00", 4L, 118f, 101f),
                TrendPoint24h(4, "20:00", 5L, 122f, 95f)
            ),
            avg24hTtftMs = 127L,
            min24hTtftMs = 118L,
            avg24hTps = 94.4,
            peak24hTps = 101.0,
            ttftDeltaPct = -14.1,
            tpsDeltaPct = 8.0
        ),
        ModelTrendSeries(
            modelId = "anthropic/claude-sonnet-4",
            isGroup = false,
            colorIndex = 1,
            points = listOf(
                TrendPoint24h(0, "04:00", 1L, 168f, 72f),
                TrendPoint24h(1, "08:00", 2L, 155f, 76f),
                TrendPoint24h(2, "12:00", 3L, 148f, 80f),
                TrendPoint24h(3, "16:00", 4L, 144f, 82f),
                TrendPoint24h(4, "20:00", 5L, 148f, 78f)
            ),
            avg24hTtftMs = 152L,
            min24hTtftMs = 144L,
            avg24hTps = 77.6,
            peak24hTps = 82.0,
            ttftDeltaPct = -11.9,
            tpsDeltaPct = 8.3
        ),
        ModelTrendSeries(
            modelId = "google/gemini-2.5-pro",
            isGroup = false,
            colorIndex = 2,
            points = listOf(
                TrendPoint24h(0, "04:00", 1L, 175f, 81f),
                TrendPoint24h(1, "08:00", 2L, 169f, 84f),
                TrendPoint24h(2, "12:00", 3L, 160f, 89f),
                TrendPoint24h(3, "16:00", 4L, 158f, 92f),
                TrendPoint24h(4, "20:00", 5L, 164f, 86f)
            ),
            avg24hTtftMs = 165L,
            min24hTtftMs = 158L,
            avg24hTps = 86.4,
            peak24hTps = 92.0,
            ttftDeltaPct = -6.3,
            tpsDeltaPct = 6.2
        )
    )

    private val sampleGroups = listOf(
        RoutingGroupEntity(
            groupId = "group/daily-coding",
            mode = "smart",
            membersCsv = "anthropic/claude-sonnet-4,openai/gpt-4.1,google/gemini-2.5-pro",
            description = "Smart quota-aware failover for daily IDE coding and refactoring",
            lastTestedLatencyMs = 131L,
            lastTestedStatus = "200 OK",
            lastTestedOutput = "Routed cleanly via anthropic/claude-sonnet-4"
        ),
        RoutingGroupEntity(
            groupId = "group/fast-chat",
            mode = "rotate",
            membersCsv = "openai/gpt-4.1,google/gemini-2.5-pro",
            description = "Low-latency round-robin pool for quick Q&A and drafting",
            lastTestedLatencyMs = 114L,
            lastTestedStatus = "200 OK"
        ),
        RoutingGroupEntity(
            groupId = "group/zero-downtime-backup",
            mode = "order",
            membersCsv = "anthropic/claude-sonnet-4,openai/gpt-4.1,deepseek/deepseek-r1",
            description = "Strict priority failover when primary provider hits 429"
        )
    )

    @Composable
    private fun AppChromeShell(
        currentTab: MainTab,
        content: @Composable () -> Unit
    ) {
        MyApplicationTheme {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .studioCarbonBackdrop(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    StudioMinimalTopHeader(
                        hostLabel = "${sampleProfile.host}:${sampleProfile.gatewayPort}",
                        isHttps = false,
                        isConnecting = false,
                        isConnected = true,
                        isSignedIn = true,
                        isCloudSyncing = false,
                        onOpenAiAgent = {},
                        onOpenServerDialog = {},
                        onOpenExportSheet = {},
                        onOpenAccountSheet = {}
                    )
                },
                bottomBar = {
                    StudioFloatingDockNavBar(
                        currentTab = currentTab,
                        onSelectTab = {}
                    )
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        content()
                    }
                }
            }
        }
    }

    private fun saveScreenPng(fileName: String, fromDialog: Boolean = false) {
        composeRule.waitForIdle()
        val bitmap: Bitmap = runCatching {
            if (fromDialog) {
                composeRule.onNode(isDialog()).captureToImage().asAndroidBitmap()
            } else {
                composeRule.onRoot().captureToImage().asAndroidBitmap()
            }
        }.getOrElse {
            val view = composeRule.activity.window.decorView.rootView
            val w = view.width.coerceAtLeast(824)
            val h = view.height.coerceAtLeast(1830)
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { bmp ->
                val canvas = Canvas(bmp)
                view.draw(canvas)
            }
        }
        val outFile = File(screenshotDir, fileName)
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
        }
        assertTrue("Screenshot $fileName should be non-empty", outFile.exists() && outFile.length() > 1_000L)
    }

    @Test
    fun capture_01_healthEndpoints() {
        composeRule.setContent {
            AppChromeShell(MainTab.HEALTH) {
                HealthSweepScreen(
                    models = sampleModels,
                    allModelsCount = sampleModels.size,
                    managedPreferences = emptyList(),
                    showManageModelsSheet = false,
                    providers = listOf("ALL", "anthropic", "deepseek", "google", "group", "openai"),
                    selectedProvider = "ALL",
                    selectedStatusFilter = HealthStatusFilter.ALL,
                    selectedSortMode = HealthSortMode.STATUS,
                    searchQuery = "",
                    isSweepRunning = false,
                    activeProfile = sampleProfile,
                    helloStatus = sampleHello,
                    liveThroughputTps = 146.8f,
                    activeConnections = 6,
                    totalTokensObserved = 541_400L,
                    telemetryWindow = sampleTelemetryWindow,
                    onSearchChange = {},
                    onProviderSelect = {},
                    onStatusFilterSelect = {},
                    onSortModeSelect = {},
                    onProbeSingleModel = {},
                    onToggleDisableModel = {},
                    onRemoveModel = {},
                    onRestoreModel = {},
                    onRestoreAllModels = {},
                    onSetManageModelsSheetVisible = {},
                    onRefreshCatalog = {},
                    onOpenServerSettings = {},
                    onRaceModelInBench = {},
                    quotaUsageState = sampleQuotaUsage,
                    currencyCode = CurrencyCode.USD
                )
            }
        }
        saveScreenPng("01_health_endpoints.png")
    }

    @Test
    fun capture_02_healthTelemetryAndQuotas() {
        composeRule.setContent {
            AppChromeShell(MainTab.HEALTH) {
                HealthSweepScreen(
                    models = sampleModels,
                    allModelsCount = sampleModels.size,
                    managedPreferences = emptyList(),
                    showManageModelsSheet = false,
                    providers = listOf("ALL", "anthropic", "deepseek", "google", "group", "openai"),
                    selectedProvider = "ALL",
                    selectedStatusFilter = HealthStatusFilter.ALL,
                    selectedSortMode = HealthSortMode.STATUS,
                    searchQuery = "",
                    isSweepRunning = false,
                    activeProfile = sampleProfile,
                    helloStatus = sampleHello,
                    liveThroughputTps = 146.8f,
                    activeConnections = 6,
                    totalTokensObserved = 541_400L,
                    telemetryWindow = sampleTelemetryWindow,
                    onSearchChange = {},
                    onProviderSelect = {},
                    onStatusFilterSelect = {},
                    onSortModeSelect = {},
                    onProbeSingleModel = {},
                    onToggleDisableModel = {},
                    onRemoveModel = {},
                    onRestoreModel = {},
                    onRestoreAllModels = {},
                    onSetManageModelsSheetVisible = {},
                    onRefreshCatalog = {},
                    onOpenServerSettings = {},
                    onRaceModelInBench = {},
                    quotaUsageState = sampleQuotaUsage,
                    currencyCode = CurrencyCode.USD
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("health_section_tab_telemetry_quotas").performClick()
        composeRule.waitForIdle()
        saveScreenPng("02_health_telemetry_quotas.png")
    }

    @Test
    fun capture_03_benchLiveArena() {
        val liveStreams = mapOf(
            "openai/gpt-4.1" to LiveStreamState(
                modelId = "openai/gpt-4.1",
                isRunning = false,
                isCompleted = true,
                ttftMs = 118L,
                currentTps = 96.4,
                totalTimeMs = 1420L,
                tokenCount = 136,
                reasoningContent = "",
                outputContent = "• Rotations preserve BST ordering while restoring height balance.\n• AVL tracks strict balance factors (-1, 0, +1).\n• Red-Black trees amortize rotations for faster inserts."
            ),
            "anthropic/claude-sonnet-4" to LiveStreamState(
                modelId = "anthropic/claude-sonnet-4",
                isRunning = false,
                isCompleted = true,
                ttftMs = 146L,
                currentTps = 79.8,
                totalTimeMs = 1850L,
                tokenCount = 148,
                reasoningContent = "Comparing AVL strict height bounds vs Red-Black color invariants...",
                outputContent = "• Left and right tree rotations rebalance skewed branches in O(1).\n• Height stays O(log n), keeping lookup/insert predictable.\n• AVL favors read-heavy workloads; Red-Black favors writes."
            )
        )
        val aiVerdict = AiBenchVerdict(
            headline = "gpt-4.1 wins on raw burst speed; claude-sonnet-4 offers richer structure",
            winnerModelId = "openai/gpt-4.1",
            plainEnglishSummary = "gpt-4.1 started replying 28ms faster and streamed 21% quicker, while Claude included clear AVL vs Red-Black trade-offs.",
            speedExplanation = "Both finished under 2 seconds—well within real-time interactive feel.",
            recommendation = "Pair both in a smart routing pool so Magpie switches automatically if either quota runs low."
        )

        composeRule.setContent {
            AppChromeShell(MainTab.BENCH) {
                LiveBenchmarkScreen(
                    allModels = sampleModels,
                    totalActiveModelsCount = sampleModels.size,
                    providers = listOf("ALL", "anthropic", "deepseek", "google", "group", "openai"),
                    selectedProvider = "ALL",
                    selectedSortMode = BenchModelSortMode.FASTEST_LATENCY,
                    searchQuery = "",
                    layoutMode = BenchmarkLayoutMode.SIDE_BY_SIDE,
                    sideBySideModelA = "openai/gpt-4.1",
                    sideBySideModelB = "anthropic/claude-sonnet-4",
                    selectedModels = setOf("openai/gpt-4.1", "anthropic/claude-sonnet-4"),
                    selectedPreset = BenchmarkPreset.SPEED_TEST,
                    promptText = BenchmarkPreset.SPEED_TEST.prompt,
                    isRacing = false,
                    liveStreams = liveStreams,
                    onSearchChange = {},
                    onSelectProvider = {},
                    onSelectSortMode = {},
                    onSelectLayoutMode = {},
                    onSelectModelA = {},
                    onSelectModelB = {},
                    onSwapModels = {},
                    onToggleModel = {},
                    onSelectPreset = {},
                    onPromptChange = {},
                    onStartRace = {},
                    onStopRace = {},
                    onOpenServerSettings = {},
                    isAiBenchLoading = false,
                    aiBenchVerdict = aiVerdict,
                    aiBenchSetupMessage = null,
                    aiBenchError = null,
                    onAiRecommendBenchSetup = {},
                    onAiExplainBenchResults = {},
                    onApplyAiGroupDirect = {},
                    onOpenAiAgent = {}
                )
            }
        }
        saveScreenPng("03_bench_live_arena.png")
    }

    @Test
    fun capture_04_benchProtocolLab() {
        val protocolResults = mapOf(
            GatewayProtocol.OPENAI_CHAT to ProtocolProbeResult(
                protocol = GatewayProtocol.OPENAI_CHAT,
                modelId = "anthropic/claude-sonnet-4",
                endpointPath = "/v1/chat/completions",
                success = true,
                httpCode = 200,
                latencyMs = 132L,
                responsePreview = "OK",
                rawPayloadPreview = """{"choices":[{"message":{"content":"OK"}}]}"""
            ),
            GatewayProtocol.OPENAI_RESPONSES to ProtocolProbeResult(
                protocol = GatewayProtocol.OPENAI_RESPONSES,
                modelId = "anthropic/claude-sonnet-4",
                endpointPath = "/v1/responses",
                success = true,
                httpCode = 200,
                latencyMs = 145L,
                responsePreview = "OK",
                rawPayloadPreview = """{"output_text":"OK"}"""
            ),
            GatewayProtocol.ANTHROPIC_MESSAGES to ProtocolProbeResult(
                protocol = GatewayProtocol.ANTHROPIC_MESSAGES,
                modelId = "anthropic/claude-sonnet-4",
                endpointPath = "/v1/messages",
                success = true,
                httpCode = 200,
                latencyMs = 128L,
                responsePreview = "OK",
                rawPayloadPreview = """{"content":[{"type":"text","text":"OK"}]}"""
            ),
            GatewayProtocol.GEMINI_GENERATE to ProtocolProbeResult(
                protocol = GatewayProtocol.GEMINI_GENERATE,
                modelId = "anthropic/claude-sonnet-4",
                endpointPath = "/v1beta/models/claude-sonnet-4:generateContent",
                success = true,
                httpCode = 200,
                latencyMs = 159L,
                responsePreview = "OK",
                rawPayloadPreview = """{"candidates":[{"content":{"parts":[{"text":"OK"}]}}]}"""
            )
        )

        composeRule.setContent {
            AppChromeShell(MainTab.BENCH) {
                LiveBenchmarkScreen(
                    allModels = sampleModels,
                    totalActiveModelsCount = sampleModels.size,
                    providers = listOf("ALL", "anthropic", "deepseek", "google", "group", "openai"),
                    selectedProvider = "ALL",
                    selectedSortMode = BenchModelSortMode.FASTEST_LATENCY,
                    searchQuery = "",
                    layoutMode = BenchmarkLayoutMode.SIDE_BY_SIDE,
                    sideBySideModelA = "anthropic/claude-sonnet-4",
                    sideBySideModelB = "openai/gpt-4.1",
                    selectedModels = setOf("anthropic/claude-sonnet-4", "openai/gpt-4.1"),
                    selectedPreset = BenchmarkPreset.SPEED_TEST,
                    promptText = BenchmarkPreset.SPEED_TEST.prompt,
                    isRacing = false,
                    liveStreams = emptyMap(),
                    onSearchChange = {},
                    onSelectProvider = {},
                    onSelectSortMode = {},
                    onSelectLayoutMode = {},
                    onSelectModelA = {},
                    onSelectModelB = {},
                    onSwapModels = {},
                    onToggleModel = {},
                    onSelectPreset = {},
                    onPromptChange = {},
                    onStartRace = {},
                    onStopRace = {},
                    onOpenServerSettings = {},
                    isAiBenchLoading = false,
                    aiBenchVerdict = null,
                    aiBenchSetupMessage = null,
                    aiBenchError = null,
                    onAiRecommendBenchSetup = {},
                    onAiExplainBenchResults = {},
                    onApplyAiGroupDirect = {},
                    onOpenAiAgent = {},
                    protocolResults = protocolResults
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bench_layout_mode_protocol_lab").performClick()
        composeRule.waitForIdle()
        saveScreenPng("04_bench_protocol_lab.png")
    }

    @Test
    fun capture_05_ranksLeaderboard() {
        composeRule.setContent {
            AppChromeShell(MainTab.RANKS) {
                ScoreboardScreen(
                    entries = sampleScoreboardEntries,
                    allEntriesCount = sampleScoreboardEntries.size,
                    providers = listOf("ALL", "openai", "anthropic", "google", "group", "deepseek"),
                    selectedProvider = "ALL",
                    selectedStatusFilter = RanksStatusFilter.ALL,
                    searchQuery = "",
                    selectedSort = LeaderboardSort.COMPOSITE,
                    selectedModelsForGroup = setOf("openai/gpt-4.1", "anthropic/claude-sonnet-4"),
                    trendSeries24h = sampleTrendSeries,
                    analyticsMetricMode = AnalyticsMetricMode.BOTH,
                    onSearchChange = {},
                    onSelectProvider = {},
                    onSelectStatusFilter = {},
                    onClearFilters = {},
                    onSelectSort = {},
                    onToggleModelForGroup = {},
                    onSelectAnalyticsMetricMode = {},
                    onCreateGroupFromTopModels = {},
                    onOpenExportSheet = {},
                    onOpenAiAgent = {}
                )
            }
        }
        saveScreenPng("05_ranks_leaderboard.png")
    }

    @Test
    fun capture_06_ranksTrends24h() {
        composeRule.setContent {
            AppChromeShell(MainTab.RANKS) {
                ScoreboardScreen(
                    entries = sampleScoreboardEntries,
                    allEntriesCount = sampleScoreboardEntries.size,
                    providers = listOf("ALL", "openai", "anthropic", "google", "group", "deepseek"),
                    selectedProvider = "ALL",
                    selectedStatusFilter = RanksStatusFilter.ALL,
                    searchQuery = "",
                    selectedSort = LeaderboardSort.COMPOSITE,
                    selectedModelsForGroup = emptySet(),
                    trendSeries24h = sampleTrendSeries,
                    analyticsMetricMode = AnalyticsMetricMode.BOTH,
                    onSearchChange = {},
                    onSelectProvider = {},
                    onSelectStatusFilter = {},
                    onClearFilters = {},
                    onSelectSort = {},
                    onToggleModelForGroup = {},
                    onSelectAnalyticsMetricMode = {},
                    onCreateGroupFromTopModels = {},
                    onOpenExportSheet = {},
                    onOpenAiAgent = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("scoreboard_section_tab_trends_24h").performClick()
        composeRule.waitForIdle()
        saveScreenPng("06_ranks_trends_24h.png")
    }

    @Test
    fun capture_07_groupsPools() {
        val providerTags = listOf(
            ProviderTagGroupSummary("openai", listOf("openai/gpt-4.1", "openai/o3-mini"), "group/openai", true),
            ProviderTagGroupSummary("anthropic", listOf("anthropic/claude-sonnet-4"), "group/anthropic", false),
            ProviderTagGroupSummary("google", listOf("google/gemini-2.5-pro"), "group/google", false)
        )
        composeRule.setContent {
            AppChromeShell(MainTab.GROUPS) {
                RoutingGroupsScreen(
                    groups = sampleGroups,
                    providerTagGroups = providerTags,
                    searchQuery = "",
                    selectedModeFilter = "ALL",
                    selectedSortMode = GroupSortMode.RECENT,
                    allCatalogModels = sampleModels,
                    activeProfile = sampleProfile,
                    testingGroupIds = emptySet(),
                    editorDraft = null,
                    onSearchChange = {},
                    onSelectModeFilter = {},
                    onSelectSortMode = {},
                    onGroupByProviderTag = {},
                    onGroupAllProviders = {},
                    onOpenAiGroupBuilder = {},
                    onOpenCreateGroup = {},
                    onOpenEditGroup = {},
                    onCloseEditor = {},
                    onSaveGroupDraft = {},
                    onDeleteGroup = {},
                    onTestGroupFailover = {},
                    onOpenServerProfileDialog = {}
                )
            }
        }
        saveScreenPng("07_groups_pools.png")
    }

    @Test
    fun capture_08_groupsQuickBuilder() {
        val providerTags = listOf(
            ProviderTagGroupSummary("openai", listOf("openai/gpt-4.1", "openai/o3-mini"), "group/openai", true),
            ProviderTagGroupSummary("anthropic", listOf("anthropic/claude-sonnet-4"), "group/anthropic", false),
            ProviderTagGroupSummary("google", listOf("google/gemini-2.5-pro"), "group/google", false),
            ProviderTagGroupSummary("deepseek", listOf("deepseek/deepseek-r1"), "group/deepseek", false)
        )
        composeRule.setContent {
            AppChromeShell(MainTab.GROUPS) {
                RoutingGroupsScreen(
                    groups = sampleGroups,
                    providerTagGroups = providerTags,
                    searchQuery = "",
                    selectedModeFilter = "ALL",
                    selectedSortMode = GroupSortMode.RECENT,
                    allCatalogModels = sampleModels,
                    activeProfile = sampleProfile,
                    testingGroupIds = emptySet(),
                    editorDraft = null,
                    onSearchChange = {},
                    onSelectModeFilter = {},
                    onSelectSortMode = {},
                    onGroupByProviderTag = {},
                    onGroupAllProviders = {},
                    onOpenAiGroupBuilder = {},
                    onOpenCreateGroup = {},
                    onOpenEditGroup = {},
                    onCloseEditor = {},
                    onSaveGroupDraft = {},
                    onDeleteGroup = {},
                    onTestGroupFailover = {},
                    onOpenServerProfileDialog = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("groups_section_tab_quick_builder").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dual_port_schematic_accordion_toggle").performClick()
        composeRule.waitForIdle()
        saveScreenPng("08_groups_quick_builder.png")
    }

    @Test
    fun capture_09_historyArchive() {
        val now = System.currentTimeMillis()
        val benchmarks = listOf(
            BenchmarkRecordEntity(
                id = 1L,
                modelId = "openai/gpt-4.1",
                provider = "openai",
                presetName = "Speed Test",
                promptText = BenchmarkPreset.SPEED_TEST.prompt,
                ttftMs = 118L,
                tps = 96.4,
                totalTimeMs = 1420L,
                tokenCount = 136,
                reasoningText = "",
                outputText = "Rotations preserve BST ordering while restoring height balance.",
                success = true,
                timestamp = now - 120_000L
            ),
            BenchmarkRecordEntity(
                id = 2L,
                modelId = "anthropic/claude-sonnet-4",
                provider = "anthropic",
                presetName = "Kotlin Coroutines",
                promptText = BenchmarkPreset.KOTLIN_CODING.prompt,
                ttftMs = 148L,
                tps = 79.8,
                totalTimeMs = 2850L,
                tokenCount = 227,
                reasoningText = "Checking Flow.debounce + retryWhen exponential backoff...",
                outputText = "fun <T> Flow<T>.debounceWithRetry(...) = ...",
                success = true,
                timestamp = now - 900_000L
            ),
            BenchmarkRecordEntity(
                id = 3L,
                modelId = "google/gemini-2.5-pro",
                provider = "google",
                presetName = "SQL Query Tuning",
                promptText = BenchmarkPreset.SQL_OPTIMIZATION.prompt,
                ttftMs = 164L,
                tps = 86.4,
                totalTimeMs = 2410L,
                tokenCount = 208,
                reasoningText = "",
                outputText = "CREATE INDEX idx_events_user_created ON events(user_id, created_at DESC);",
                success = true,
                timestamp = now - 3_600_000L
            )
        )
        val healthChecks = listOf(
            HealthCheckRecordEntity(
                id = 1L,
                modelId = "anthropic/claude-sonnet-4",
                provider = "anthropic",
                status = HealthStatus.HEALTHY.name,
                httpCode = 200,
                latencyMs = 148L,
                responseSnippet = "READY",
                timestamp = now - 60_000L
            )
        )

        composeRule.setContent {
            AppChromeShell(MainTab.HISTORY) {
                HistoryScreen(
                    userEmail = "dev@magpie-studio.io",
                    syncStatus = CloudSyncStatus(
                        isSyncing = false,
                        lastSyncedAtMs = now - 30_000L,
                        syncedBenchmarksCount = 14,
                        syncedHealthCount = 42,
                        syncedGroupsCount = 3
                    ),
                    tabMode = HistoryTabMode.BENCHMARKS,
                    searchQuery = "",
                    providers = listOf("ALL", "openai", "anthropic", "google"),
                    selectedProvider = "ALL",
                    sortMode = HistorySortMode.NEWEST,
                    benchmarks = benchmarks,
                    healthChecks = healthChecks,
                    onSelectTabMode = {},
                    onSearchChange = {},
                    onSelectProvider = {},
                    onSelectSort = {},
                    onSyncNow = {},
                    onOpenAccountSheet = {},
                    onDeleteBenchmark = {},
                    onDeleteHealthCheck = {},
                    onRerunBenchmark = {}
                )
            }
        }
        saveScreenPng("09_history_archive.png")
    }

    @Test
    fun capture_10_magpieAiAssistantSheet() {
        val suggestedGroup = AiSuggestedGroup(
            groupId = "group/daily-coding",
            title = "Daily Coding Smart Pool",
            mode = RoutingMode.SMART,
            members = listOf("anthropic/claude-sonnet-4", "openai/gpt-4.1", "google/gemini-2.5-pro"),
            plainEnglishWhy = "Pairs Claude for deep code edits with GPT-4.1 and Gemini 2.5 Pro as instant quota-aware fallbacks.",
            routingModeExplanation = "Smart mode picks whichever model has the earliest renewing quota left."
        )
        val messages = listOf(
            AgentChatMessage(
                id = "m1",
                isUser = true,
                text = "Configure an optimal routing group for daily coding and explain TTFT vs TPS in plain English."
            ),
            AgentChatMessage(
                id = "m2",
                isUser = false,
                text = "TTFT (Time to First Token) is how quickly a model starts replying—under 200ms feels instant. TPS (Tokens Per Second) is reading speed once it starts typing—above 70 t/s feels smooth.\n\nBased on your live gateway benchmarks, here is a balanced Smart Quota coding pool:",
                suggestedGroup = suggestedGroup
            )
        )

        composeRule.setContent {
            Box(modifier = Modifier.fillMaxSize()) {
                AppChromeShell(MainTab.RANKS) {
                    ScoreboardScreen(
                        entries = sampleScoreboardEntries,
                        allEntriesCount = sampleScoreboardEntries.size,
                        providers = listOf("ALL", "openai", "anthropic", "google", "group", "deepseek"),
                        selectedProvider = "ALL",
                        selectedStatusFilter = RanksStatusFilter.ALL,
                        searchQuery = "",
                        selectedSort = LeaderboardSort.COMPOSITE,
                        selectedModelsForGroup = emptySet(),
                        trendSeries24h = sampleTrendSeries,
                        analyticsMetricMode = AnalyticsMetricMode.BOTH,
                        onSearchChange = {},
                        onSelectProvider = {},
                        onSelectStatusFilter = {},
                        onClearFilters = {},
                        onSelectSort = {},
                        onToggleModelForGroup = {},
                        onSelectAnalyticsMetricMode = {},
                        onCreateGroupFromTopModels = {},
                        onOpenExportSheet = {},
                        onOpenAiAgent = {}
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.62f)),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                        color = CarbonSurfaceModal,
                        contentColor = InkPrimary
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .padding(vertical = 12.dp)
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(CarbonHairlineStrong)
                            )
                            MagpieAgentSheetContent(
                                selectedTab = AgentSheetTab.ASK_CHAT,
                                agentModelId = "openai/gpt-4.1",
                                availableModels = sampleModels,
                                isThinking = false,
                                errorMessage = null,
                                taskPromptInput = "",
                                taskSuggestedGroup = suggestedGroup,
                                smartSuggestions = emptyList(),
                                chatMessages = messages,
                                onSelectTab = {},
                                onSelectAgentModel = {},
                                onTaskPromptChange = {},
                                onRunTaskGroupBuilder = {},
                                onRefreshSmartSuggestions = {},
                                onExecuteSmartSuggestion = {},
                                onApplySuggestedGroupDirect = {},
                                onCustomizeSuggestedGroup = {},
                                onSendChatQuestion = {},
                                onClearChat = {},
                                onOpenServerSettings = {},
                                onDismiss = {}
                            )
                        }
                    }
                }
            }
        }
        saveScreenPng("10_magpie_ai_assistant.png")
    }

    @Test
    fun capture_11_healthQuotasAndUsage() {
        composeRule.setContent {
            AppChromeShell(MainTab.HEALTH) {
                HealthSweepScreen(
                    models = sampleModels,
                    allModelsCount = sampleModels.size,
                    managedPreferences = emptyList(),
                    showManageModelsSheet = false,
                    providers = listOf("ALL", "anthropic", "deepseek", "google", "group", "openai"),
                    selectedProvider = "ALL",
                    selectedStatusFilter = HealthStatusFilter.ALL,
                    selectedSortMode = HealthSortMode.STATUS,
                    searchQuery = "",
                    isSweepRunning = false,
                    activeProfile = sampleProfile,
                    helloStatus = sampleHello,
                    liveThroughputTps = 146.8f,
                    activeConnections = 6,
                    totalTokensObserved = 541_400L,
                    telemetryWindow = sampleTelemetryWindow,
                    onSearchChange = {},
                    onProviderSelect = {},
                    onStatusFilterSelect = {},
                    onSortModeSelect = {},
                    onProbeSingleModel = {},
                    onToggleDisableModel = {},
                    onRemoveModel = {},
                    onRestoreModel = {},
                    onRestoreAllModels = {},
                    onSetManageModelsSheetVisible = {},
                    onRefreshCatalog = {},
                    onOpenServerSettings = {},
                    onRaceModelInBench = {},
                    quotaUsageState = sampleQuotaUsage,
                    currencyCode = CurrencyCode.USD
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("health_section_tab_telemetry_quotas").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("health_pulse_accordion_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("live_gateway_telemetry_accordion_toggle").performClick()
        composeRule.waitForIdle()
        saveScreenPng("11_health_quotas_usage.png")
    }
}

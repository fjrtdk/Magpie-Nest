package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.AnalyticsMetricMode
import com.example.data.CloudSyncStatus
import com.example.data.CurrencyCode
import com.example.data.GatewayProtocol
import com.example.data.HealthStatus
import com.example.data.LeaderboardSort
import com.example.data.MagpieProtocolParsers
import com.example.data.ModelScoreboardEntry
import com.example.data.ProtocolProbeResult
import com.example.data.QuotaUsageUiState
import com.example.data.QuotaWindowItem
import com.example.data.RanksStatusFilter
import com.example.data.ServerProfileEntity
import com.example.data.UsageAnalyticsSummary
import com.example.data.UsageModelBreakdown
import com.example.data.WatchdogSettings
import com.example.security.KeystoreSecretVault
import com.example.ui.AccountSyncSheet
import com.example.ui.ProtocolMatrixPanel
import com.example.ui.QuotaUsagePanel
import com.example.ui.ScoreboardScreen
import com.example.ui.ServerProfileDialog
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun appNameMatchesMagpiePulse() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Magpie Pulse", context.getString(R.string.app_name))
    }

    @Test
    fun protocolParsers_parseQuotasUsageAndAllFourProtocolResponses() {
        val nowMs = 1_750_000_000_000L
        val quotasJson = """
            {
              "quotas": [
                {
                  "provider": "anthropic",
                  "label": "Claude Pro 5h",
                  "used_percent": 35.0,
                  "reset_in_seconds": 3600,
                  "window_type": "5h"
                }
              ]
            }
        """.trimIndent()
        val quotas = MagpieProtocolParsers.parseQuotasJson(quotasJson, nowMs)
        assertEquals(1, quotas.size)
        assertEquals("anthropic", quotas[0].provider)
        assertEquals(65f, quotas[0].remainingPercent, 0.01f)
        assertEquals(60L, quotas[0].minutesUntilReset(nowMs))

        val usageJson = """
            {
              "summary": {
                "requests": 42,
                "input_tokens": 80000,
                "output_tokens": 20000,
                "cached_tokens": 20000,
                "cost_usd": 1.25
              },
              "models": [
                {
                  "model": "anthropic/claude-sonnet-4",
                  "input_tokens": 80000,
                  "output_tokens": 20000,
                  "cached_tokens": 20000,
                  "cost_usd": 1.25,
                  "requests": 42
                }
              ]
            }
        """.trimIndent()
        val usage = MagpieProtocolParsers.parseUsageJson(usageJson)
        assertEquals(42, usage.totalRequests)
        assertEquals(100_000L, usage.totalTokens)
        assertEquals(20f, usage.cacheHitPercent, 0.5f)
        assertEquals(1.25, usage.totalCostUsd, 0.001)
        assertEquals(1, usage.modelBreakdowns.size)

        // Verify all 4 upstream yetone/magpie protocol endpoints & response extractors
        assertEquals(
            "/v1/chat/completions",
            MagpieProtocolParsers.buildProtocolEndpointPath(GatewayProtocol.OPENAI_CHAT, "openai/gpt-4.1")
        )
        assertEquals(
            "/v1/responses",
            MagpieProtocolParsers.buildProtocolEndpointPath(GatewayProtocol.OPENAI_RESPONSES, "openai/gpt-4.1")
        )
        assertEquals(
            "/v1/messages",
            MagpieProtocolParsers.buildProtocolEndpointPath(GatewayProtocol.ANTHROPIC_MESSAGES, "anthropic/claude-sonnet-4")
        )
        assertEquals(
            "/v1beta/models/gemini-2.5-pro:generateContent",
            MagpieProtocolParsers.buildProtocolEndpointPath(GatewayProtocol.GEMINI_GENERATE, "gemini-2.5-pro")
        )

        assertEquals(
            "OK_CHAT",
            MagpieProtocolParsers.extractProtocolResponseText(
                GatewayProtocol.OPENAI_CHAT,
                """{"choices":[{"message":{"content":"OK_CHAT"}}]}"""
            )
        )
        assertEquals(
            "OK_RESP",
            MagpieProtocolParsers.extractProtocolResponseText(
                GatewayProtocol.OPENAI_RESPONSES,
                """{"output_text":"OK_RESP"}"""
            )
        )
        assertEquals(
            "OK_CLAUDE",
            MagpieProtocolParsers.extractProtocolResponseText(
                GatewayProtocol.ANTHROPIC_MESSAGES,
                """{"content":[{"type":"text","text":"OK_CLAUDE"}]}"""
            )
        )
        assertEquals(
            "OK_GEMINI",
            MagpieProtocolParsers.extractProtocolResponseText(
                GatewayProtocol.GEMINI_GENERATE,
                """{"candidates":[{"content":{"parts":[{"text":"OK_GEMINI"}]}}]}"""
            )
        )
    }

    @Test
    fun keystoreSecretVault_roundTripsSecretsSafelyInRobolectric() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vault = KeystoreSecretVault(context)
        vault.saveProfileSecrets("test_ref_1", "sk-gateway-999", "ui-token-888")
        assertEquals("sk-gateway-999", vault.getGatewayBearerKey("test_ref_1"))
        assertEquals("ui-token-888", vault.getWebUiToken("test_ref_1"))
        vault.deleteProfileSecrets("test_ref_1")
        assertEquals("", vault.getGatewayBearerKey("test_ref_1"))
    }

    @Test
    fun quotaUsagePanel_displaysLiveQuotasAndSwitchesCurrency() {
        var selectedCurrency = CurrencyCode.USD
        val state = QuotaUsageUiState(
            quotas = listOf(
                QuotaWindowItem(
                    id = "claude_5h",
                    provider = "anthropic",
                    label = "Claude Pro 5h",
                    usedPercent = 25f,
                    remainingPercent = 75f
                )
            ),
            usageSummary = UsageAnalyticsSummary(
                totalRequests = 12,
                inputTokens = 12_000,
                outputTokens = 4_000,
                cachedTokens = 3_000,
                cacheHitPercent = 20f,
                totalCostUsd = 0.42,
                totalCostCny = 3.05,
                modelBreakdowns = listOf(
                    UsageModelBreakdown("openai/gpt-4.1", 12_000, 4_000, 3_000, 0.42, 12)
                )
            )
        )

        composeRule.setContent {
            MyApplicationTheme {
                QuotaUsagePanel(
                    state = state,
                    currencyCode = CurrencyCode.USD,
                    isGatewayConnected = true,
                    onRefresh = {},
                    onSelectCurrency = { selectedCurrency = it },
                    onConfigurePaths = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Claude Pro 5h").assertIsDisplayed()
        composeRule.onNodeWithText("75% left").assertIsDisplayed()
        composeRule.onNodeWithTag("currency_chip_cny").performClick()
        composeRule.waitForIdle()
        assertEquals(CurrencyCode.CNY, selectedCurrency)
    }

    @Test
    fun protocolMatrixPanel_expandsAndTriggersProbeAll() {
        var probeAllTriggered = false
        composeRule.setContent {
            MyApplicationTheme {
                ProtocolMatrixPanel(
                    targetModelId = "openai/gpt-4.1",
                    results = mapOf(
                        GatewayProtocol.ANTHROPIC_MESSAGES to ProtocolProbeResult(
                            protocol = GatewayProtocol.ANTHROPIC_MESSAGES,
                            modelId = "openai/gpt-4.1",
                            endpointPath = "/v1/messages",
                            success = true,
                            httpCode = 200,
                            latencyMs = 145L,
                            responsePreview = "OK",
                            rawPayloadPreview = "{}"
                        )
                    ),
                    probingProtocols = emptySet(),
                    onProbeSingle = {},
                    onProbeAll = { probeAllTriggered = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("protocol_matrix_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("probe_all_protocols_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(probeAllTriggered)
    }

    @Test
    fun accountSyncSheet_rendersLocalFirstModeAndWatchdogControls() {
        var signInClicked = false
        composeRule.setContent {
            MyApplicationTheme {
                AccountSyncSheet(
                    isSignedIn = false,
                    isFirebaseAvailable = true,
                    displayName = null,
                    email = null,
                    syncStatus = CloudSyncStatus(),
                    watchdogSettings = WatchdogSettings(intervalMinutes = 30L),
                    onSignInWithGoogle = { signInClicked = true },
                    onSyncNow = {},
                    onSignOut = {},
                    onUpdateWatchdog = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Local-Only Mode").assertIsDisplayed()
        composeRule.onNodeWithTag("optional_google_sign_in_button").performClick()
        composeRule.waitForIdle()
        assertTrue(signInClicked)
    }

    @Test
    fun serverProfileDialog_rendersQrAndLanDiscoveryAndHttpsToggle() {
        var scanLanClicked = false
        composeRule.setContent {
            MyApplicationTheme {
                ServerProfileDialog(
                    profiles = listOf(
                        ServerProfileEntity(
                            id = 1L,
                            name = "Local Gateway",
                            host = "127.0.0.1",
                            isActive = true
                        )
                    ),
                    activeProfile = ServerProfileEntity(
                        id = 1L,
                        name = "Local Gateway",
                        host = "127.0.0.1",
                        isActive = true
                    ),
                    onScanLan = { scanLanClicked = true },
                    onSelectProfile = {},
                    onSaveProfile = { _, _, _ -> },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("scan_qr_pair_button").assertIsDisplayed()
        composeRule.onNodeWithTag("scan_lan_gateways_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(scanLanClicked)
    }

    @Test
    fun scoreboardScreen_switchesBetweenLeaderboardAndTrendsWithoutEndlessScrolling() {
        val manyModels = (1..25).map { idx ->
            ModelScoreboardEntry(
                modelId = "openai/model-$idx",
                provider = "openai",
                isGroup = false,
                avgTtftMs = 120L + idx * 5L,
                bestTtftMs = 100L + idx * 5L,
                avgTps = 80.0 - idx,
                peakTps = 95.0 - idx,
                uptimePercent = 99.5,
                compositeScore = 95 - idx,
                latestStatus = HealthStatus.HEALTHY,
                runCount = 4,
                healthCheckCount = 4,
                recentTtftHistory = listOf(120L, 130L, 125L)
            )
        }

        composeRule.setContent {
            MyApplicationTheme {
                ScoreboardScreen(
                    entries = manyModels,
                    providers = listOf("ALL", "openai"),
                    selectedProvider = "ALL",
                    searchQuery = "",
                    selectedSort = LeaderboardSort.COMPOSITE,
                    selectedModelsForGroup = emptySet(),
                    trendSeries24h = emptyList(),
                    analyticsMetricMode = AnalyticsMetricMode.BOTH,
                    onSearchChange = {},
                    onSelectProvider = {},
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

        // Leaderboard is visible immediately without scrolling past analytics
        composeRule.onNodeWithTag("scoreboard_list").assertIsDisplayed()
        // 1 tap on pinned 24h Trends tab shows analytics immediately without scrolling past 25 models
        composeRule.onNodeWithTag("scoreboard_section_tab_trends_24h").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("scoreboard_analytics_24h_card").assertIsDisplayed()
        composeRule.onNodeWithTag("chart_models_horizontal_row").assertIsDisplayed()
    }

    @Test
    fun scoreboardScreen_fastPinnedFiltersAndProviderAccordionsWork() {
        val sampleModels = listOf(
            ModelScoreboardEntry(
                modelId = "openai/gpt-4.1",
                provider = "openai",
                isGroup = false,
                avgTtftMs = 135L,
                bestTtftMs = 110L,
                avgTps = 82.4,
                peakTps = 96.0,
                uptimePercent = 100.0,
                compositeScore = 94,
                latestStatus = HealthStatus.HEALTHY,
                runCount = 4,
                healthCheckCount = 4,
                recentTtftHistory = listOf(120L, 140L)
            ),
            ModelScoreboardEntry(
                modelId = "anthropic/claude-sonnet-4",
                provider = "anthropic",
                isGroup = false,
                avgTtftMs = 210L,
                bestTtftMs = 190L,
                avgTps = 64.1,
                peakTps = 72.0,
                uptimePercent = 50.0,
                compositeScore = 62,
                latestStatus = HealthStatus.DOWN_TIMEOUT,
                runCount = 2,
                healthCheckCount = 2,
                recentTtftHistory = listOf(210L)
            )
        )

        composeRule.setContent {
            var searchQuery by remember { mutableStateOf("") }
            var selectedProvider by remember { mutableStateOf("ALL") }
            var selectedStatus by remember { mutableStateOf(RanksStatusFilter.ALL) }

            val filtered = sampleModels.filter { entry ->
                val matchesProvider = selectedProvider == "ALL" || entry.provider.equals(selectedProvider, ignoreCase = true)
                val matchesSearch = searchQuery.isBlank() ||
                    entry.modelId.contains(searchQuery, ignoreCase = true) ||
                    entry.provider.contains(searchQuery, ignoreCase = true)
                val matchesStatus = when (selectedStatus) {
                    RanksStatusFilter.ALL -> true
                    RanksStatusFilter.HEALTHY -> entry.latestStatus == HealthStatus.HEALTHY
                    RanksStatusFilter.QUOTA_EXHAUSTED -> entry.latestStatus == HealthStatus.QUOTA_EXHAUSTED
                    RanksStatusFilter.ERRORS -> entry.latestStatus == HealthStatus.AUTH_ERROR ||
                        entry.latestStatus == HealthStatus.DOWN_TIMEOUT
                    RanksStatusFilter.UNTESTED -> entry.latestStatus == HealthStatus.UNTESTED
                }
                matchesProvider && matchesSearch && matchesStatus
            }

            MyApplicationTheme {
                ScoreboardScreen(
                    entries = filtered,
                    allEntriesCount = sampleModels.size,
                    providers = listOf("ALL", "anthropic", "openai"),
                    selectedProvider = selectedProvider,
                    selectedStatusFilter = selectedStatus,
                    searchQuery = searchQuery,
                    selectedSort = LeaderboardSort.COMPOSITE,
                    selectedModelsForGroup = emptySet(),
                    trendSeries24h = emptyList(),
                    analyticsMetricMode = AnalyticsMetricMode.BOTH,
                    onSearchChange = { searchQuery = it },
                    onSelectProvider = { selectedProvider = it },
                    onSelectStatusFilter = { selectedStatus = it },
                    onClearFilters = {
                        searchQuery = ""
                        selectedProvider = "ALL"
                        selectedStatus = RanksStatusFilter.ALL
                    },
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

        // Pinned fast filter bar with search, status chips, and provider chips is immediately displayed
        composeRule.onNodeWithTag("ranks_pinned_filter_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("ranks_status_filter_row").assertIsDisplayed()
        composeRule.onNodeWithTag("ranks_provider_filter_row").assertIsDisplayed()

        // Filter by Errors status chip -> shows only anthropic error model
        composeRule.onNodeWithTag("ranks_status_chip_errors").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("scoreboard_card_anthropic/claude-sonnet-4").assertIsDisplayed()
        composeRule.onNodeWithTag("scoreboard_card_openai/gpt-4.1").assertDoesNotExist()

        // Tap Reset chip to restore all models
        composeRule.onNodeWithTag("ranks_clear_filters_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("scoreboard_card_openai/gpt-4.1").assertIsDisplayed()

        // Filter via instant search input
        composeRule.onNodeWithTag("ranks_search_input").performTextInput("gpt-4.1")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("scoreboard_card_openai/gpt-4.1").assertIsDisplayed()
        composeRule.onNodeWithTag("scoreboard_card_anthropic/claude-sonnet-4").assertDoesNotExist()

        // Reset and switch into collapsible provider accordions mode
        composeRule.onNodeWithTag("ranks_clear_filters_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ranks_toggle_filters_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ranks_group_by_provider_toggle").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ranks_toggle_filters_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ranks_provider_accordion_openai").assertIsDisplayed()

        // Collapsible Podium & Actions accordion starts compact and expands on tap
        composeRule.onNodeWithText("#1 OVERALL").assertDoesNotExist()
        composeRule.onNodeWithTag("scoreboard_podium_accordion_toggle").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("#1 OVERALL").assertIsDisplayed()
        composeRule.onNodeWithTag("scoreboard_ask_ai_button").assertExists()
    }
}

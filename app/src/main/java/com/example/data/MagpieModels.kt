package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class HealthStatus(val label: String, val httpCodeDefault: Int) {
    HEALTHY("HEALTHY", 200),
    QUOTA_EXHAUSTED("QUOTA EXHAUSTED", 429),
    AUTH_ERROR("AUTH ERROR", 401),
    DOWN_TIMEOUT("DOWN/TIMEOUT", 504),
    UNTESTED("UNTESTED", 0)
}

enum class RoutingMode(
    val cliName: String,
    val title: String,
    val description: String
) {
    SMART("smart", "Smart Quota", "Renews soonest with remaining quota left"),
    ORDER("order", "Order Failover", "Strict sequential failover in priority order"),
    ROTATE("rotate", "Rotate (Round-Robin)", "Distributes requests evenly across members"),
    USAGE("usage", "Least Usage", "Routes to member with lowest token consumption"),
    PACE("pace", "Pace (Weekly Pacing)", "Balances burn rate against weekly reset windows");

    companion object {
        fun fromCli(value: String): RoutingMode =
            entries.find { it.cliName.equals(value, ignoreCase = true) } ?: SMART
    }
}

enum class BenchmarkPreset(
    val title: String,
    val badge: String,
    val prompt: String,
    val maxTokens: Int
) {
    SPEED_TEST(
        title = "Speed Test",
        badge = "TTFT / Burst",
        prompt = "Explain how a binary search tree balances itself in 3 concise bullet points.",
        maxTokens = 160
    ),
    KOTLIN_CODING(
        title = "Kotlin Coroutines",
        badge = "Flow + Retry",
        prompt = "Write an idiomatic Kotlin Coroutine Flow operator that debounces rapid emissions and retries with exponential backoff.",
        maxTokens = 280
    ),
    JSON_REASONING(
        title = "JSON / Reasoning",
        badge = "<think> + JSON",
        prompt = "Analyze the trade-offs between round-robin and quota-aware LLM gateway routing, then output a strict JSON schema summarizing latency, resilience, and cost efficiency.",
        maxTokens = 260
    ),
    SQL_OPTIMIZATION(
        title = "SQL Query Tuning",
        badge = "Postgres / Index",
        prompt = "Given a 50M-row Postgres events table (id, user_id, event_type, created_at, payload_jsonb), write a composite index strategy and rewritten SQL query to fetch the latest 20 events per user in under 15ms.",
        maxTokens = 300
    ),
    SYSTEM_DESIGN(
        title = "Distributed Rate Limiter",
        badge = "Architecture",
        prompt = "Design a multi-region token-bucket rate limiter for an LLM API gateway with Redis Lua scripts, graceful failover when Redis is partitioned, and p99 latency under 5ms.",
        maxTokens = 340
    ),
    REGEX_DEBUG(
        title = "Regex & Edge Cases",
        badge = "Parsing / Tests",
        prompt = "Write a safe, ReDoS-resistant regex to parse Server-Sent Events (SSE) data frames containing nested JSON, explain 3 tricky edge cases, and provide 4 unit test inputs.",
        maxTokens = 260
    ),
    SECURITY_AUDIT(
        title = "Security Audit",
        badge = "Zero-Trust Review",
        prompt = "Review a typical reverse-proxy Bearer token forwarding middleware for SSRF, header injection, and credential leakage risks. Provide a concise prioritized checklist of fixes.",
        maxTokens = 280
    ),
    MULTILINGUAL_TECH(
        title = "Tech Localization",
        badge = "EN -> JP / DE / ES",
        prompt = "Translate the release note 'Streaming failover completed in 140ms with zero dropped tokens after upstream HTTP 429 quota exhaustion' into natural developer Japanese, German, and Spanish.",
        maxTokens = 220
    ),
    LONG_CONTEXT_SUMMARY(
        title = "Structured Synthesis",
        badge = "Throughput / 450t",
        prompt = "Create a comprehensive engineering runbook for diagnosing elevated Time-To-First-Token (TTFT) spikes across multi-provider LLM gateways: include TCP/TLS checks, upstream queuing, SSE buffering pitfalls, and mitigation actions.",
        maxTokens = 450
    ),
    CUSTOM(
        title = "Custom Prompt",
        badge = "User Defined",
        prompt = "",
        maxTokens = 240
    )
}

enum class HealthSortMode(val label: String) {
    NAME_ASC("Name A-Z"),
    FASTEST_LATENCY("Latency"),
    STATUS("Status"),
    PROVIDER("Provider")
}

enum class HealthStatusFilter(val label: String) {
    ALL("All"),
    HEALTHY("Healthy"),
    ISSUES("Issues"),
    UNTESTED("Untested"),
    DISABLED("Disabled")
}

enum class BenchModelSortMode(val label: String) {
    NAME_ASC("Name A-Z"),
    FASTEST_LATENCY("Latency"),
    PROVIDER("Provider")
}

enum class GroupSortMode(val label: String) {
    RECENT("Recent"),
    NAME_ASC("Name A-Z"),
    MOST_MEMBERS("Members")
}

enum class LeaderboardSort(val label: String) {
    COMPOSITE("Composite Score"),
    FASTEST_TTFT("Fastest TTFT"),
    HIGHEST_TPS("Highest TPS"),
    UPTIME("Uptime %")
}

enum class RanksStatusFilter(val label: String) {
    ALL("All Status"),
    HEALTHY("200 OK"),
    QUOTA_EXHAUSTED("429 Quota"),
    ERRORS("Errors"),
    UNTESTED("Idle")
}

enum class HistoryTabMode(val label: String) {
    BENCHMARKS("Benchmarks"),
    HEALTH_PROBES("Health Probes")
}

enum class HistorySortMode(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    FASTEST("Fastest"),
    HIGHEST_TPS("Peak TPS")
}

enum class BenchmarkLayoutMode(val label: String) {
    SIDE_BY_SIDE("Side-by-Side (1v1)"),
    MULTI_STACK("Multi-Model Stack")
}

@Entity(tableName = "server_profiles")
data class ServerProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val host: String,
    val gatewayPort: Int = 3425,
    val webUiPort: Int = 3430,
    val useHttps: Boolean = false,
    val secretRef: String = "",
    val groupsListPath: String = "/api/groups",
    val groupsSavePath: String = "/api/groups/save",
    val quotasPath: String = "/v1/magpie/quotas",
    val usagePath: String = "/api/usage",
    val isActive: Boolean = false
) {
    val scheme: String
        get() = if (useHttps) "https" else "http"

    val gatewayBaseUrl: String
        get() {
            val cleanHost = host.trim()
            val omitPort = (useHttps && gatewayPort == 443) || (!useHttps && gatewayPort == 80)
            return if (omitPort) "$scheme://$cleanHost" else "$scheme://$cleanHost:$gatewayPort"
        }

    val webUiBaseUrl: String
        get() {
            val cleanHost = host.trim()
            val omitPort = (useHttps && webUiPort == 443) || (!useHttps && webUiPort == 80)
            return if (omitPort) "$scheme://$cleanHost" else "$scheme://$cleanHost:$webUiPort"
        }
}

@Entity(tableName = "model_preferences")
data class ModelPreferenceEntity(
    @PrimaryKey val modelId: String,
    val disabled: Boolean = false,
    val removed: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "routing_groups")
data class RoutingGroupEntity(
    @PrimaryKey val groupId: String,
    val mode: String,
    val membersCsv: String,
    val description: String = "",
    val lastTestedLatencyMs: Long? = null,
    val lastTestedStatus: String? = null,
    val lastTestedOutput: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val members: List<String>
        get() = membersCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    val routingMode: RoutingMode
        get() = RoutingMode.fromCli(mode)

    fun toMagpieCliCommand(): String {
        val cleanName = groupId.removePrefix("group/")
        val membersArgs = members.joinToString(" ")
        return "magpie group add $cleanName --mode ${routingMode.cliName} $membersArgs".trim()
    }
}

@Entity(tableName = "health_check_records")
data class HealthCheckRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val modelId: String,
    val provider: String,
    val status: String,
    val httpCode: Int,
    val latencyMs: Long,
    val rawErrorPayload: String? = null,
    val responseSnippet: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "benchmark_records")
data class BenchmarkRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val modelId: String,
    val provider: String,
    val presetName: String,
    val promptText: String,
    val ttftMs: Long,
    val tps: Double,
    val totalTimeMs: Long,
    val tokenCount: Int,
    val reasoningText: String,
    val outputText: String,
    val success: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

data class MagpieModelItem(
    val id: String,
    val provider: String,
    val isGroup: Boolean,
    val latestStatus: HealthStatus = HealthStatus.UNTESTED,
    val latestHttpCode: Int = 0,
    val latestLatencyMs: Long = 0L,
    val rawErrorPayload: String? = null,
    val latestSnippet: String? = null,
    val isProbing: Boolean = false,
    val isDisabled: Boolean = false,
    val isRemoved: Boolean = false
)

data class GatewayTelemetrySample(
    val sampleIndex: Int,
    val timeLabel: String,
    val throughputTps: Float,
    val activeConnections: Int
)

data class CloudSyncStatus(
    val isSyncing: Boolean = false,
    val lastSyncedAtMs: Long? = null,
    val syncedBenchmarksCount: Int = 0,
    val syncedHealthCount: Int = 0,
    val syncedGroupsCount: Int = 0,
    val syncedModelPrefsCount: Int = 0,
    val errorMessage: String? = null
)

data class LiveStreamState(
    val modelId: String,
    val isRunning: Boolean = false,
    val isCompleted: Boolean = false,
    val ttftMs: Long? = null,
    val currentTps: Double = 0.0,
    val totalTimeMs: Long = 0L,
    val tokenCount: Int = 0,
    val reasoningContent: String = "",
    val outputContent: String = "",
    val errorMessage: String? = null,
    val httpCode: Int = 200
)

data class ModelScoreboardEntry(
    val modelId: String,
    val provider: String,
    val isGroup: Boolean,
    val avgTtftMs: Long,
    val bestTtftMs: Long,
    val avgTps: Double,
    val peakTps: Double,
    val uptimePercent: Double,
    val runCount: Int,
    val healthCheckCount: Int,
    val compositeScore: Int,
    val recentTtftHistory: List<Long>,
    val latestStatus: HealthStatus
)

data class GatewayHelloResponse(
    val connected: Boolean,
    val name: String,
    val version: String,
    val latencyMs: Long,
    val message: String
)

enum class AnalyticsMetricMode(val label: String, val unit: String) {
    TTFT("TTFT Latency", "ms"),
    TPS("Token Throughput", "tok/s"),
    BOTH("Dual TTFT + TPS", "ms & tok/s")
}

data class TrendPoint24h(
    val bucketIndex: Int,
    val timeLabel: String,
    val timestampMs: Long,
    val ttftMs: Float,
    val tps: Float
)

data class ModelTrendSeries(
    val modelId: String,
    val isGroup: Boolean,
    val colorIndex: Int,
    val points: List<TrendPoint24h>,
    val avg24hTtftMs: Long,
    val min24hTtftMs: Long,
    val avg24hTps: Double,
    val peak24hTps: Double,
    val ttftDeltaPct: Double,
    val tpsDeltaPct: Double
)

enum class ExportFormat(
    val label: String,
    val badge: String,
    val extension: String,
    val mimeType: String
) {
    MARKDOWN("Markdown Summary", "Team Report (.md)", "md", "text/markdown"),
    JSON("JSON Telemetry", "Structured (.json)", "json", "application/json"),
    CSV("CSV Spreadsheet", "Table (.csv)", "csv", "text/csv")
}

enum class ExportScope(val label: String) {
    FULL_REPORT("Scoreboard + 24h Benchmark History"),
    SCOREBOARD_ONLY("Scoreboard Rankings Only"),
    BENCHMARK_HISTORY_ONLY("24h Benchmark Runs Only")
}

enum class GatewayProtocol(
    val shortLabel: String,
    val title: String,
    val defaultPath: String,
    val description: String
) {
    OPENAI_CHAT(
        shortLabel = "OpenAI Chat",
        title = "OpenAI Chat Completions",
        defaultPath = "/v1/chat/completions",
        description = "Standard chat streaming & tool calling endpoint"
    ),
    OPENAI_RESPONSES(
        shortLabel = "OpenAI Resp",
        title = "OpenAI Responses API",
        defaultPath = "/v1/responses",
        description = "Next-gen stateful Responses API translation"
    ),
    ANTHROPIC_MESSAGES(
        shortLabel = "Anthropic",
        title = "Anthropic Messages API",
        defaultPath = "/v1/messages",
        description = "Claude Code / Anthropic SDK translation layer"
    ),
    GEMINI_GENERATE(
        shortLabel = "Gemini",
        title = "Google Gemini API",
        defaultPath = "/v1beta/models/{model}:generateContent",
        description = "Google AI SDK generateContent translation"
    )
}

data class ProtocolProbeResult(
    val protocol: GatewayProtocol,
    val modelId: String,
    val endpointPath: String,
    val success: Boolean,
    val httpCode: Int,
    val latencyMs: Long,
    val responsePreview: String,
    val rawPayloadPreview: String,
    val errorMessage: String? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

data class QuotaWindowItem(
    val id: String,
    val provider: String,
    val label: String,
    val accountLabel: String = "",
    val windowName: String = "rolling",
    val usedPercent: Float,
    val remainingPercent: Float,
    val resetAtEpochMs: Long? = null,
    val statusLabel: String = "Active"
) {
    fun minutesUntilReset(nowMs: Long = System.currentTimeMillis()): Long? {
        val reset = resetAtEpochMs ?: return null
        return ((reset - nowMs) / 60_000L).coerceAtLeast(0L)
    }

    fun formattedResetCountdown(nowMs: Long = System.currentTimeMillis()): String {
        val mins = minutesUntilReset(nowMs) ?: return "Rolling"
        return when {
            mins < 60 -> "Resets in ${mins}m"
            mins < 1440 -> "Resets in ${mins / 60}h ${mins % 60}m"
            else -> "Resets in ${mins / 1440}d ${(mins % 1440) / 60}h"
        }
    }
}

data class QuotaUsageUiState(
    val isLoadingQuotas: Boolean = false,
    val quotas: List<QuotaWindowItem> = emptyList(),
    val quotasError: String? = null,
    val isLoadingUsage: Boolean = false,
    val usageSummary: UsageAnalyticsSummary? = null,
    val usageError: String? = null,
    val lastRefreshedMs: Long? = null
)

data class UsageModelBreakdown(
    val modelId: String,
    val inputTokens: Long,
    val outputTokens: Long,
    val cachedTokens: Long,
    val costUsd: Double,
    val requestCount: Int
)

data class UsageAnalyticsSummary(
    val totalRequests: Int = 0,
    val inputTokens: Long = 0L,
    val outputTokens: Long = 0L,
    val cachedTokens: Long = 0L,
    val cacheHitPercent: Float = 0f,
    val totalCostUsd: Double = 0.0,
    val totalCostCny: Double = 0.0,
    val modelBreakdowns: List<UsageModelBreakdown> = emptyList()
) {
    val totalTokens: Long
        get() = inputTokens + outputTokens
}

enum class CurrencyCode(val symbol: String, val label: String) {
    USD("$", "USD"),
    CNY("¥", "CNY");

    companion object {
        fun fromName(name: String?): CurrencyCode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: USD
    }
}

data class DiscoveredGatewayNode(
    val host: String,
    val port: Int,
    val name: String,
    val version: String,
    val latencyMs: Long,
    val source: String
)

data class WatchdogSettings(
    val outageAlertsEnabled: Boolean = false,
    val quotaRenewalAlertsEnabled: Boolean = false,
    val intervalMinutes: Long = 30L,
    val renewalUnusedThresholdPct: Int = 35,
    val currencyCode: CurrencyCode = CurrencyCode.USD
) {
    val anyBackgroundAlertEnabled: Boolean
        get() = outageAlertsEnabled || quotaRenewalAlertsEnabled
}


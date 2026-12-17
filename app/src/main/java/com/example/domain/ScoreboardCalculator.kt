package com.example.domain

import com.example.data.BenchmarkRecordEntity
import com.example.data.HealthCheckRecordEntity
import com.example.data.HealthStatus
import com.example.data.LeaderboardSort
import com.example.data.MagpieModelItem
import com.example.data.MagpieNetworkClient
import com.example.data.ModelPreferenceEntity
import com.example.data.ModelScoreboardEntry
import com.example.data.ModelTrendSeries
import com.example.data.ProviderTagGroupSummary
import com.example.data.RoutingGroupEntity
import com.example.data.TrendPoint24h
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure domain calculations for Scoreboard Rankings, 24h Trend Series, and Provider Tag Grouping.
 */
object ScoreboardCalculator {

    fun computeScoreboardEntries(
        benchmarks: List<BenchmarkRecordEntity>,
        healthChecks: List<HealthCheckRecordEntity>,
        sortMode: LeaderboardSort,
        prefs: List<ModelPreferenceEntity>
    ): List<ModelScoreboardEntry> {
        val removedIds = prefs.filter { it.removed }.map { it.modelId }.toSet()
        val benchByModel = benchmarks.groupBy { it.modelId }
        val healthByModel = healthChecks.groupBy { it.modelId }
        val measuredModelIds = (benchByModel.keys + healthByModel.keys)
            .distinct()
            .filterNot { removedIds.contains(it) }

        val entries = measuredModelIds.mapNotNull { modelId ->
            val modelBenchmarks = benchByModel[modelId].orEmpty()
            val modelHealth = healthByModel[modelId].orEmpty()
            if (modelBenchmarks.isEmpty() && modelHealth.isEmpty()) return@mapNotNull null

            val avgTtft = if (modelBenchmarks.isNotEmpty()) {
                modelBenchmarks.map { it.ttftMs }.average().toLong()
            } else {
                modelHealth.map { it.latencyMs }.average().toLong()
            }

            val bestTtft = if (modelBenchmarks.isNotEmpty()) {
                modelBenchmarks.minOf { it.ttftMs }
            } else {
                modelHealth.minOfOrNull { it.latencyMs } ?: avgTtft
            }

            val avgTps = if (modelBenchmarks.isNotEmpty()) {
                (modelBenchmarks.map { it.tps }.average() * 10.0).roundToInt() / 10.0
            } else {
                0.0
            }

            val peakTps = if (modelBenchmarks.isNotEmpty()) {
                (modelBenchmarks.maxOf { it.tps } * 10.0).roundToInt() / 10.0
            } else {
                0.0
            }

            val totalChecks = modelHealth.size + modelBenchmarks.size
            val healthyChecks = modelHealth.count { it.status == HealthStatus.HEALTHY.name } +
                modelBenchmarks.count { it.success }
            val uptimePct = if (totalChecks > 0) {
                ((healthyChecks * 1000.0) / totalChecks).roundToInt() / 10.0
            } else {
                0.0
            }

            val ttftScore = (100.0 - ((avgTtft - 110L).coerceAtLeast(0L) / 3.5)).coerceIn(20.0, 100.0)
            val tpsScore = if (avgTps > 0.0) {
                ((avgTps / 75.0) * 100.0).coerceIn(15.0, 100.0)
            } else {
                0.0
            }
            val composite = if (modelBenchmarks.isNotEmpty()) {
                ((ttftScore * 0.40) + (tpsScore * 0.35) + (uptimePct * 0.25))
                    .roundToInt()
                    .coerceIn(1, 99)
            } else {
                ((ttftScore * 0.55) + (uptimePct * 0.45))
                    .roundToInt()
                    .coerceIn(1, 99)
            }

            val historyBars = (modelBenchmarks.map { it.ttftMs } + modelHealth.map { it.latencyMs })
                .take(8)
                .reversed()
                .ifEmpty { listOf(avgTtft) }

            val latestHealthStatus = modelHealth.maxByOrNull { it.timestamp }?.status?.let {
                runCatching { HealthStatus.valueOf(it) }.getOrNull()
            } ?: HealthStatus.UNTESTED

            ModelScoreboardEntry(
                modelId = modelId,
                provider = MagpieNetworkClient.extractProvider(modelId),
                isGroup = modelId.startsWith("group/"),
                avgTtftMs = max(1L, avgTtft),
                bestTtftMs = max(1L, bestTtft),
                avgTps = avgTps,
                peakTps = peakTps,
                uptimePercent = uptimePct,
                runCount = modelBenchmarks.size,
                healthCheckCount = modelHealth.size,
                compositeScore = composite,
                recentTtftHistory = historyBars,
                latestStatus = latestHealthStatus
            )
        }

        return when (sortMode) {
            LeaderboardSort.COMPOSITE -> entries.sortedByDescending { it.compositeScore }
            LeaderboardSort.FASTEST_TTFT -> entries.sortedBy { it.avgTtftMs }
            LeaderboardSort.HIGHEST_TPS -> entries.sortedByDescending { it.avgTps }
            LeaderboardSort.UPTIME -> entries.sortedWith(
                compareByDescending<ModelScoreboardEntry> { it.uptimePercent }
                    .thenByDescending { it.compositeScore }
            )
        }
    }

    fun computeTrendSeries24h(
        entries: List<ModelScoreboardEntry>,
        allBenchmarks: List<BenchmarkRecordEntity>,
        selectedIds: Set<String>,
        nowMs: Long = System.currentTimeMillis()
    ): List<ModelTrendSeries> {
        val window24hStart = nowMs - 24 * 3_600_000L
        val timeFmt = SimpleDateFormat("HH:mm", Locale.US)

        val targetModels = if (selectedIds.isNotEmpty()) {
            selectedIds.toList()
        } else {
            entries.filter { it.runCount > 0 }.take(3).map { it.modelId }
        }

        return targetModels.mapIndexedNotNull { colorIdx, modelId ->
            val modelRuns = allBenchmarks
                .filter { it.modelId == modelId && it.timestamp >= window24hStart }
                .sortedBy { it.timestamp }
                .takeLast(12)

            if (modelRuns.isEmpty()) return@mapIndexedNotNull null

            val points = modelRuns.mapIndexed { idx, run ->
                TrendPoint24h(
                    bucketIndex = idx,
                    timeLabel = timeFmt.format(Date(run.timestamp)),
                    timestampMs = run.timestamp,
                    ttftMs = run.ttftMs.toFloat(),
                    tps = run.tps.toFloat()
                )
            }

            val firstPt = points.first()
            val lastPt = points.last()
            val ttftDelta = if (points.size >= 2 && firstPt.ttftMs > 0f) {
                (((lastPt.ttftMs - firstPt.ttftMs) / firstPt.ttftMs) * 1000.0).roundToInt() / 10.0
            } else 0.0
            val tpsDelta = if (points.size >= 2 && firstPt.tps > 0f) {
                (((lastPt.tps - firstPt.tps) / firstPt.tps) * 1000.0).roundToInt() / 10.0
            } else 0.0

            ModelTrendSeries(
                modelId = modelId,
                isGroup = modelId.startsWith("group/"),
                colorIndex = colorIdx,
                points = points,
                avg24hTtftMs = points.map { it.ttftMs.toDouble() }.average().roundToInt().toLong(),
                min24hTtftMs = points.minOf { it.ttftMs.toLong() },
                avg24hTps = (points.map { it.tps.toDouble() }.average() * 10.0).roundToInt() / 10.0,
                peak24hTps = (points.maxOf { it.tps.toDouble() } * 10.0).roundToInt() / 10.0,
                ttftDeltaPct = ttftDelta,
                tpsDeltaPct = tpsDelta
            )
        }
    }

    fun buildProviderTagGroups(
        models: List<MagpieModelItem>,
        groups: List<RoutingGroupEntity>
    ): List<ProviderTagGroupSummary> {
        val existingIds = groups.map { it.groupId.lowercase() }.toSet()
        return models
            .filter { !it.isGroup && it.provider.isNotBlank() && !it.provider.equals("group", ignoreCase = true) }
            .groupBy { it.provider.lowercase() }
            .map { (provider, list) ->
                val slug = provider.replace(Regex("[^a-z0-9_-]"), "-").trim('-').ifBlank { "provider" }
                val targetId = "group/$slug-pool"
                ProviderTagGroupSummary(
                    provider = provider,
                    modelIds = list.map { it.id }.sorted(),
                    targetGroupId = targetId,
                    alreadyExists = existingIds.contains(targetId)
                )
            }
            .sortedWith(
                compareByDescending<ProviderTagGroupSummary> { it.modelIds.size }
                    .thenBy { it.provider }
            )
    }
}

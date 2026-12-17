package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object TelemetryExportFormatter {

    private fun formatIsoTimestamp(epochMs: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(epochMs))
    }

    private fun formatReadableTimestamp(epochMs: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        return sdf.format(Date(epochMs))
    }

    fun generateExportPayload(
        format: ExportFormat,
        scope: ExportScope,
        activeProfile: ServerProfileEntity?,
        scoreboard: List<ModelScoreboardEntry>,
        benchmarks24h: List<BenchmarkRecordEntity>,
        trendSeries: List<ModelTrendSeries>
    ): String {
        return when (format) {
            ExportFormat.JSON -> generateJson(scope, activeProfile, scoreboard, benchmarks24h, trendSeries)
            ExportFormat.CSV -> generateCsv(scope, scoreboard, benchmarks24h)
            ExportFormat.MARKDOWN -> generateMarkdown(scope, activeProfile, scoreboard, benchmarks24h, trendSeries)
        }
    }

    private fun generateJson(
        scope: ExportScope,
        activeProfile: ServerProfileEntity?,
        scoreboard: List<ModelScoreboardEntry>,
        benchmarks24h: List<BenchmarkRecordEntity>,
        trendSeries: List<ModelTrendSeries>
    ): String {
        val root = JSONObject()
        root.put("app", "Magpie Pulse")
        root.put("exported_at", formatIsoTimestamp(System.currentTimeMillis()))
        root.put("export_scope", scope.name)

        val profileObj = JSONObject().apply {
            put("name", activeProfile?.name ?: "Unconfigured")
            put("host", activeProfile?.host ?: "")
            put("gateway_port", activeProfile?.gatewayPort ?: 3425)
            put("web_ui_port", activeProfile?.webUiPort ?: 3430)
        }
        root.put("gateway_profile", profileObj)

        if (scope == ExportScope.FULL_REPORT || scope == ExportScope.SCOREBOARD_ONLY) {
            val boardArray = JSONArray()
            scoreboard.forEachIndexed { index, entry ->
                boardArray.put(
                    JSONObject().apply {
                        put("rank", index + 1)
                        put("model_id", entry.modelId)
                        put("provider", entry.provider)
                        put("is_routing_group", entry.isGroup)
                        put("composite_score", entry.compositeScore)
                        put("avg_ttft_ms", entry.avgTtftMs)
                        put("best_ttft_ms", entry.bestTtftMs)
                        put("avg_tps", entry.avgTps)
                        put("peak_tps", entry.peakTps)
                        put("uptime_percent", entry.uptimePercent)
                        put("benchmark_runs", entry.runCount)
                        put("health_probes", entry.healthCheckCount)
                        put("latest_status", entry.latestStatus.name)
                    }
                )
            }
            root.put("scoreboard_rankings", boardArray)

            val trendsArray = JSONArray()
            trendSeries.forEach { series ->
                val pointsArr = JSONArray()
                series.points.forEach { pt ->
                    pointsArr.put(
                        JSONObject().apply {
                            put("time_label", pt.timeLabel)
                            put("timestamp", formatIsoTimestamp(pt.timestampMs))
                            put("ttft_ms", pt.ttftMs.toDouble())
                            put("tps", pt.tps.toDouble())
                        }
                    )
                }
                trendsArray.put(
                    JSONObject().apply {
                        put("model_id", series.modelId)
                        put("avg_24h_ttft_ms", series.avg24hTtftMs)
                        put("avg_24h_tps", series.avg24hTps)
                        put("points_24h", pointsArr)
                    }
                )
            }
            root.put("trends_24h", trendsArray)
        }

        if (scope == ExportScope.FULL_REPORT || scope == ExportScope.BENCHMARK_HISTORY_ONLY) {
            val historyArray = JSONArray()
            benchmarks24h.forEach { run ->
                historyArray.put(
                    JSONObject().apply {
                        put("id", run.id)
                        put("timestamp", formatIsoTimestamp(run.timestamp))
                        put("model_id", run.modelId)
                        put("provider", run.provider)
                        put("preset", run.presetName)
                        put("ttft_ms", run.ttftMs)
                        put("tps", run.tps)
                        put("total_time_ms", run.totalTimeMs)
                        put("token_count", run.tokenCount)
                        put("success", run.success)
                    }
                )
            }
            root.put("benchmark_history_24h", historyArray)
        }

        return root.toString(2)
    }

    private fun generateCsv(
        scope: ExportScope,
        scoreboard: List<ModelScoreboardEntry>,
        benchmarks24h: List<BenchmarkRecordEntity>
    ): String {
        val sb = StringBuilder()

        when (scope) {
            ExportScope.SCOREBOARD_ONLY -> {
                sb.appendLine("rank,model_id,provider,is_group,composite_score,avg_ttft_ms,best_ttft_ms,avg_tps,peak_tps,uptime_percent,benchmark_runs,health_probes,latest_status")
                scoreboard.forEachIndexed { index, e ->
                    sb.appendLine(
                        "${index + 1},${escapeCsv(e.modelId)},${escapeCsv(e.provider)},${e.isGroup},${e.compositeScore},${e.avgTtftMs},${e.bestTtftMs},${e.avgTps},${e.peakTps},${e.uptimePercent},${e.runCount},${e.healthCheckCount},${e.latestStatus.name}"
                    )
                }
            }

            ExportScope.BENCHMARK_HISTORY_ONLY -> {
                sb.appendLine("run_id,timestamp_utc,model_id,provider,preset,ttft_ms,tps,total_time_ms,token_count,success")
                benchmarks24h.forEach { r ->
                    sb.appendLine(
                        "${r.id},${formatIsoTimestamp(r.timestamp)},${escapeCsv(r.modelId)},${escapeCsv(r.provider)},${escapeCsv(r.presetName)},${r.ttftMs},${r.tps},${r.totalTimeMs},${r.tokenCount},${r.success}"
                    )
                }
            }

            ExportScope.FULL_REPORT -> {
                sb.appendLine("record_type,rank_or_run_id,model_id,provider,is_group,composite_score,ttft_ms,best_ttft_ms,tps,peak_tps,uptime_percent,total_time_ms,token_count,preset,timestamp_utc")
                scoreboard.forEachIndexed { index, e ->
                    sb.appendLine(
                        "SCOREBOARD,${index + 1},${escapeCsv(e.modelId)},${escapeCsv(e.provider)},${e.isGroup},${e.compositeScore},${e.avgTtftMs},${e.bestTtftMs},${e.avgTps},${e.peakTps},${e.uptimePercent},,,SUMMARY,${formatIsoTimestamp(System.currentTimeMillis())}"
                    )
                }
                benchmarks24h.forEach { r ->
                    val isGroup = r.modelId.startsWith("group/")
                    sb.appendLine(
                        "BENCHMARK_RUN,${r.id},${escapeCsv(r.modelId)},${escapeCsv(r.provider)},$isGroup,,${r.ttftMs},,${r.tps},,,${r.totalTimeMs},${r.tokenCount},${escapeCsv(r.presetName)},${formatIsoTimestamp(r.timestamp)}"
                    )
                }
            }
        }

        return sb.toString()
    }

    private fun generateMarkdown(
        scope: ExportScope,
        activeProfile: ServerProfileEntity?,
        scoreboard: List<ModelScoreboardEntry>,
        benchmarks24h: List<BenchmarkRecordEntity>,
        trendSeries: List<ModelTrendSeries>
    ): String {
        val nowStr = formatReadableTimestamp(System.currentTimeMillis())
        val hostStr = activeProfile?.let { "${it.host}:${it.gatewayPort}" } ?: "Not configured"

        val fastestTtft = scoreboard.minByOrNull { it.avgTtftMs }
        val highestTps = scoreboard.maxByOrNull { it.avgTps }
        val topOverall = scoreboard.maxByOrNull { it.compositeScore }

        val sb = StringBuilder()
        sb.appendLine("# Magpie Pulse — Gateway Telemetry Report")
        sb.appendLine()
        sb.appendLine("- **Generated:** `$nowStr`")
        sb.appendLine("- **Gateway Profile:** `${activeProfile?.name ?: "Unconfigured"}` (`$hostStr`)")
        sb.appendLine("- **Window:** Last 24 Hours (${benchmarks24h.size} benchmark runs across ${scoreboard.size} measured targets)")
        sb.appendLine()

        if (scoreboard.isEmpty() && benchmarks24h.isEmpty()) {
            sb.appendLine("_No telemetry recorded yet. Connect to a live Magpie gateway and run Health Probes or SSE Benchmarks to populate this report._")
            return sb.toString().trim()
        }

        if (topOverall != null || fastestTtft != null || highestTps != null) {
            sb.appendLine("## Executive Highlights")
            topOverall?.let {
                sb.appendLine("- **Top Composite Performer:** `${it.modelId}` (**Score ${it.compositeScore}/100**, ${it.avgTtftMs}ms TTFT, ${it.avgTps} tok/s, ${it.uptimePercent}% uptime)")
            }
            fastestTtft?.let {
                sb.appendLine("- **Fastest First-Token (TTFT):** `${it.modelId}` (**${it.avgTtftMs} ms** avg / ${it.bestTtftMs} ms best)")
            }
            highestTps?.let {
                sb.appendLine("- **Highest Stream Throughput (TPS):** `${it.modelId}` (**${it.avgTps} tok/s** avg / ${it.peakTps} tok/s peak)")
            }
            sb.appendLine()
        }

        if (scope == ExportScope.FULL_REPORT || scope == ExportScope.SCOREBOARD_ONLY) {
            sb.appendLine("## Scoreboard Leaderboard")
            sb.appendLine()
            if (scoreboard.isEmpty()) {
                sb.appendLine("_No scoreboard entries recorded._")
            } else {
                sb.appendLine("| Rank | Model / Group ID | Score | Avg TTFT | Best TTFT | Avg TPS | Peak TPS | Uptime % |")
                sb.appendLine("|:---:|:---|:---:|---:|---:|---:|---:|---:|")
                scoreboard.forEachIndexed { idx, e ->
                    sb.appendLine(
                        "| **#${idx + 1}** | `${e.modelId}` | **${e.compositeScore}** | ${e.avgTtftMs} ms | ${e.bestTtftMs} ms | ${e.avgTps} t/s | ${e.peakTps} t/s | ${e.uptimePercent}% |"
                    )
                }
            }
            sb.appendLine()

            if (trendSeries.isNotEmpty()) {
                sb.appendLine("## 24-Hour Trend Analytics")
                sb.appendLine()
                trendSeries.forEach { series ->
                    val ttftTrendStr = series.points.joinToString(" → ") { "${it.ttftMs.toInt()}ms" }
                    val tpsTrendStr = series.points.joinToString(" → ") { "${(it.tps * 10).toInt() / 10.0}" }
                    sb.appendLine("### `${series.modelId}`")
                    sb.appendLine("- **24h TTFT:** `$ttftTrendStr` (Avg: **${series.avg24hTtftMs} ms**)")
                    sb.appendLine("- **24h TPS:** `$tpsTrendStr` tok/s (Avg: **${series.avg24hTps} tok/s**)")
                    sb.appendLine()
                }
            }

            val topModels = scoreboard.filter { !it.isGroup }.take(3).map { it.modelId }
            if (topModels.isNotEmpty()) {
                sb.appendLine("## Recommended Magpie Routing Group CLI")
                sb.appendLine("```bash")
                sb.appendLine("magpie group add top-ranked-pool --mode smart ${topModels.joinToString(" ")}")
                sb.appendLine("```")
                sb.appendLine()
            }
        }

        if (scope == ExportScope.FULL_REPORT || scope == ExportScope.BENCHMARK_HISTORY_ONLY) {
            sb.appendLine("## Recent 24-Hour Benchmark Runs")
            sb.appendLine()
            if (benchmarks24h.isEmpty()) {
                sb.appendLine("_No benchmark runs recorded in the last 24 hours._")
            } else {
                sb.appendLine("| Timestamp | Model / Group | Preset | TTFT | TPS | Total Time | Tokens |")
                sb.appendLine("|:---|:---|:---|---:|---:|---:|---:|")
                benchmarks24h.take(20).forEach { r ->
                    sb.appendLine(
                        "| ${formatReadableTimestamp(r.timestamp)} | `${r.modelId}` | ${r.presetName} | ${r.ttftMs} ms | ${r.tps} t/s | ${r.totalTimeMs} ms | ${r.tokenCount} |"
                    )
                }
            }
            sb.appendLine()
        }

        return sb.toString().trim()
    }

    private fun escapeCsv(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return if (clean.contains(",") || clean.contains("\n") || clean.contains("\"")) {
            "\"$clean\""
        } else {
            clean
        }
    }
}

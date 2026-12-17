package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import kotlin.math.max

/**
 * Pure Kotlin parsers and payload builders for upstream yetone/magpie endpoints:
 * - OpenAI Chat Completions (/v1/chat/completions)
 * - OpenAI Responses API (/v1/responses)
 * - Anthropic Messages API (/v1/messages)
 * - Google Gemini API (/v1beta/models/{model}:generateContent)
 * - Magpie Quotas (/v1/magpie/quotas)
 * - Magpie Usage Analytics (/api/usage)
 * - Magpie Routing Groups (/api/groups)
 */
object MagpieProtocolParsers {

    fun parseSseDeltaToken(jsonStr: String): String {
        val pair = parseSseDeltaWithReasoning(jsonStr)
        return pair.second.ifEmpty { pair.first }
    }

    fun parseSseDeltaWithReasoning(jsonStr: String): Pair<String, String> {
        return try {
            val obj = JSONObject(jsonStr)
            val choices = obj.optJSONArray("choices") ?: return "" to ""
            if (choices.length() == 0) return "" to ""
            val firstChoice = choices.optJSONObject(0) ?: return "" to ""
            val delta = firstChoice.optJSONObject("delta") ?: firstChoice.optJSONObject("message") ?: return "" to ""
            val reasoning = delta.optString("reasoning_content", "")
            val content = delta.optString("content", "")
            reasoning to content
        } catch (_: Exception) {
            "" to ""
        }
    }

    fun parseGroupsJson(raw: String): List<RoutingGroupEntity> {
        val result = mutableListOf<RoutingGroupEntity>()
        val trimmed = raw.trim()
        val array = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val obj = JSONObject(trimmed)
                obj.optJSONArray("groups") ?: obj.optJSONArray("data") ?: JSONArray()
            }
            else -> JSONArray()
        }
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val rawId = item.optString("id").ifBlank { item.optString("group_id") }
            if (rawId.isBlank()) continue
            val normalizedId = if (rawId.startsWith("group/")) rawId else "group/$rawId"
            val mode = item.optString("mode", "smart")
            val membersArray = item.optJSONArray("members") ?: item.optJSONArray("models") ?: JSONArray()
            val members = mutableListOf<String>()
            for (j in 0 until membersArray.length()) {
                val m = membersArray.optString(j)
                if (m.isNotBlank()) members.add(m)
            }
            result.add(
                RoutingGroupEntity(
                    groupId = normalizedId,
                    mode = mode,
                    membersCsv = members.joinToString(","),
                    description = "Synced from Magpie Web UI"
                )
            )
        }
        return result
    }

    fun parseQuotasJson(raw: String, nowMs: Long = System.currentTimeMillis()): List<QuotaWindowItem> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        val items = mutableListOf<QuotaWindowItem>()

        fun parseQuotaObject(obj: JSONObject, fallbackName: String = "") {
            val provider = obj.optString("provider")
                .ifBlank { obj.optString("vendor") }
                .ifBlank { obj.optString("account_type") }
                .ifBlank { fallbackName.substringBefore("/") }
                .ifBlank { "magpie" }
            val label = obj.optString("label")
                .ifBlank { obj.optString("name") }
                .ifBlank { obj.optString("window") }
                .ifBlank { obj.optString("model") }
                .ifBlank { fallbackName }
                .ifBlank { "$provider quota" }

            val usedPercentRaw = when {
                obj.has("used_percent") -> obj.optDouble("used_percent", Double.NaN)
                obj.has("usedPercent") -> obj.optDouble("usedPercent", Double.NaN)
                obj.has("utilization") -> {
                    val u = obj.optDouble("utilization", Double.NaN)
                    if (!u.isNaN() && u <= 1.0) u * 100.0 else u
                }
                obj.has("remaining_percent") -> {
                    val rem = obj.optDouble("remaining_percent", Double.NaN)
                    if (!rem.isNaN()) (100.0 - rem) else Double.NaN
                }
                obj.has("remainingPercent") -> {
                    val rem = obj.optDouble("remainingPercent", Double.NaN)
                    if (!rem.isNaN()) (100.0 - rem) else Double.NaN
                }
                obj.has("used") && obj.has("limit") -> {
                    val used = obj.optDouble("used", 0.0)
                    val limit = obj.optDouble("limit", 0.0)
                    if (limit > 0.0) (used / limit) * 100.0 else Double.NaN
                }
                else -> Double.NaN
            }

            val usedPercent = if (usedPercentRaw.isNaN()) 0f else usedPercentRaw.toFloat().coerceIn(0f, 100f)
            val remainingPercent = (100f - usedPercent).coerceIn(0f, 100f)

            val resetAtMs = parseResetEpochMs(obj, nowMs)
            val windowName = obj.optString("window_type")
                .ifBlank { obj.optString("period") }
                .ifBlank { obj.optString("tier") }
                .ifBlank { "rolling" }
            val accountLabel = obj.optString("account")
                .ifBlank { obj.optString("account_id") }
                .ifBlank { obj.optString("email") }
            val statusLabel = obj.optString("status")
                .ifBlank {
                    when {
                        remainingPercent <= 5f -> "Exhausted"
                        remainingPercent <= 20f -> "Low"
                        else -> "Active"
                    }
                }

            items.add(
                QuotaWindowItem(
                    id = "${provider}_${label}_${windowName}".lowercase().replace(" ", "_"),
                    provider = provider.lowercase(),
                    label = label,
                    accountLabel = accountLabel,
                    windowName = windowName,
                    usedPercent = usedPercent,
                    remainingPercent = remainingPercent,
                    resetAtEpochMs = resetAtMs,
                    statusLabel = statusLabel
                )
            )
        }

        if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val windows = obj.optJSONArray("windows")
                if (windows != null && windows.length() > 0) {
                    val prov = obj.optString("provider").ifBlank { obj.optString("name", "magpie") }
                    for (j in 0 until windows.length()) {
                        val wObj = windows.optJSONObject(j) ?: continue
                        if (!wObj.has("provider")) wObj.put("provider", prov)
                        parseQuotaObject(wObj, prov)
                    }
                } else {
                    parseQuotaObject(obj)
                }
            }
        } else if (trimmed.startsWith("{")) {
            val root = JSONObject(trimmed)
            val arr = root.optJSONArray("quotas")
                ?: root.optJSONArray("data")
                ?: root.optJSONArray("windows")
                ?: root.optJSONArray("providers")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val nestedWindows = obj.optJSONArray("windows")
                    if (nestedWindows != null && nestedWindows.length() > 0) {
                        val prov = obj.optString("provider").ifBlank { obj.optString("name", "magpie") }
                        for (j in 0 until nestedWindows.length()) {
                            val wObj = nestedWindows.optJSONObject(j) ?: continue
                            if (!wObj.has("provider")) wObj.put("provider", prov)
                            parseQuotaObject(wObj, prov)
                        }
                    } else {
                        parseQuotaObject(obj)
                    }
                }
            } else {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = root.opt(key)
                    if (value is JSONObject) {
                        parseQuotaObject(value, key)
                    } else if (value is JSONArray) {
                        for (i in 0 until value.length()) {
                            val child = value.optJSONObject(i) ?: continue
                            parseQuotaObject(child, key)
                        }
                    }
                }
            }
        }
        return items
    }

    private fun parseResetEpochMs(obj: JSONObject, nowMs: Long): Long? {
        val numericKeys = listOf("reset_at_ms", "resets_at_ms", "resetAtMs", "reset_at", "resets_at", "reset_timestamp")
        for (key in numericKeys) {
            if (!obj.has(key)) continue
            val raw = obj.opt(key)
            if (raw is Number) {
                val v = raw.toLong()
                if (v > 0L) return if (v < 10_000_000_000L) v * 1000L else v
            } else if (raw is String && raw.isNotBlank()) {
                raw.toLongOrNull()?.let { v ->
                    return if (v < 10_000_000_000L) v * 1000L else v
                }
                runCatching { Instant.parse(raw).toEpochMilli() }.getOrNull()?.let { return it }
            }
        }
        val secondsKeys = listOf("reset_in_seconds", "resets_in_seconds", "ttl_seconds", "retry_after")
        for (key in secondsKeys) {
            if (!obj.has(key)) continue
            val secs = obj.optLong(key, -1L)
            if (secs > 0L) return nowMs + secs * 1000L
        }
        return null
    }

    fun parseUsageJson(raw: String): UsageAnalyticsSummary {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return UsageAnalyticsSummary()
        val root = if (trimmed.startsWith("{")) JSONObject(trimmed) else JSONObject().put("models", JSONArray(trimmed))
        val summaryObj = root.optJSONObject("summary") ?: root.optJSONObject("totals") ?: root

        var totalInput = summaryObj.optLong("input_tokens", summaryObj.optLong("prompt_tokens", 0L))
        var totalOutput = summaryObj.optLong("output_tokens", summaryObj.optLong("completion_tokens", 0L))
        var totalCached = summaryObj.optLong(
            "cached_tokens",
            summaryObj.optLong("cache_read_tokens", summaryObj.optLong("cache_read_input_tokens", 0L))
        )
        var totalCostUsd = summaryObj.optDouble("cost_usd", summaryObj.optDouble("total_cost_usd", summaryObj.optDouble("cost", 0.0)))
        var totalCostCny = summaryObj.optDouble("cost_cny", summaryObj.optDouble("total_cost_cny", 0.0))
        var totalRequests = summaryObj.optInt("requests", summaryObj.optInt("request_count", 0))

        val modelsArr = root.optJSONArray("models")
            ?: root.optJSONArray("by_model")
            ?: root.optJSONArray("breakdown")
            ?: root.optJSONArray("data")
            ?: JSONArray()

        val breakdowns = mutableListOf<UsageModelBreakdown>()
        for (i in 0 until modelsArr.length()) {
            val m = modelsArr.optJSONObject(i) ?: continue
            val modelId = m.optString("model").ifBlank { m.optString("model_id").ifBlank { m.optString("id") } }
            if (modelId.isBlank()) continue
            val inTok = m.optLong("input_tokens", m.optLong("prompt_tokens", 0L))
            val outTok = m.optLong("output_tokens", m.optLong("completion_tokens", 0L))
            val cacheTok = m.optLong("cached_tokens", m.optLong("cache_read_tokens", 0L))
            val costUsd = m.optDouble("cost_usd", m.optDouble("cost", 0.0))
            val reqs = m.optInt("requests", m.optInt("request_count", 0))
            breakdowns.add(
                UsageModelBreakdown(
                    modelId = modelId,
                    inputTokens = inTok,
                    outputTokens = outTok,
                    cachedTokens = cacheTok,
                    costUsd = costUsd,
                    requestCount = reqs
                )
            )
        }

        if (totalInput == 0L && breakdowns.isNotEmpty()) {
            totalInput = breakdowns.sumOf { it.inputTokens }
        }
        if (totalOutput == 0L && breakdowns.isNotEmpty()) {
            totalOutput = breakdowns.sumOf { it.outputTokens }
        }
        if (totalCached == 0L && breakdowns.isNotEmpty()) {
            totalCached = breakdowns.sumOf { it.cachedTokens }
        }
        if (totalCostUsd == 0.0 && breakdowns.isNotEmpty()) {
            totalCostUsd = breakdowns.sumOf { it.costUsd }
        }
        if (totalRequests == 0 && breakdowns.isNotEmpty()) {
            totalRequests = breakdowns.sumOf { it.requestCount }
        }
        if (totalCostCny == 0.0 && totalCostUsd > 0.0) {
            totalCostCny = totalCostUsd * USD_TO_CNY_RATE
        }

        val denominator = max(1L, totalInput + totalCached)
        val cacheHitPct = if (totalCached > 0L) {
            ((totalCached.toDouble() / denominator.toDouble()) * 100.0).toFloat().coerceIn(0f, 100f)
        } else {
            summaryObj.optDouble("cache_hit_rate", 0.0).let { rate ->
                if (rate <= 1.0 && rate > 0.0) (rate * 100.0).toFloat() else rate.toFloat()
            }.coerceIn(0f, 100f)
        }

        return UsageAnalyticsSummary(
            totalRequests = totalRequests,
            inputTokens = totalInput,
            outputTokens = totalOutput,
            cachedTokens = totalCached,
            cacheHitPercent = cacheHitPct,
            totalCostUsd = totalCostUsd,
            totalCostCny = totalCostCny,
            modelBreakdowns = breakdowns.sortedByDescending { it.inputTokens + it.outputTokens }.take(8)
        )
    }

    fun buildProtocolEndpointPath(protocol: GatewayProtocol, modelId: String): String {
        return when (protocol) {
            GatewayProtocol.OPENAI_CHAT -> "/v1/chat/completions"
            GatewayProtocol.OPENAI_RESPONSES -> "/v1/responses"
            GatewayProtocol.ANTHROPIC_MESSAGES -> "/v1/messages"
            GatewayProtocol.GEMINI_GENERATE -> {
                val safeModel = modelId.trim().removePrefix("models/")
                "/v1beta/models/$safeModel:generateContent"
            }
        }
    }

    fun buildProtocolPayload(protocol: GatewayProtocol, modelId: String, prompt: String): JSONObject {
        return when (protocol) {
            GatewayProtocol.OPENAI_CHAT -> JSONObject().apply {
                put("model", modelId)
                put("stream", false)
                put("max_tokens", 24)
                put(
                    "messages",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put("content", prompt)
                        }
                    )
                )
            }
            GatewayProtocol.OPENAI_RESPONSES -> JSONObject().apply {
                put("model", modelId)
                put("input", prompt)
                put("max_output_tokens", 24)
            }
            GatewayProtocol.ANTHROPIC_MESSAGES -> JSONObject().apply {
                put("model", modelId)
                put("max_tokens", 24)
                put(
                    "messages",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put("content", prompt)
                        }
                    )
                )
            }
            GatewayProtocol.GEMINI_GENERATE -> JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put(
                                "parts",
                                JSONArray().put(JSONObject().put("text", prompt))
                            )
                        }
                    )
                )
                put(
                    "generationConfig",
                    JSONObject().put("maxOutputTokens", 24)
                )
            }
        }
    }

    fun extractProtocolResponseText(protocol: GatewayProtocol, bodyStr: String): String {
        return runCatching {
            val root = JSONObject(bodyStr)
            when (protocol) {
                GatewayProtocol.OPENAI_CHAT -> {
                    root.optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("message")
                        ?.optString("content", "")
                        .orEmpty()
                }
                GatewayProtocol.OPENAI_RESPONSES -> {
                    val direct = root.optString("output_text", "")
                    if (direct.isNotBlank()) direct
                    else {
                        root.optJSONArray("output")
                            ?.optJSONObject(0)
                            ?.optJSONArray("content")
                            ?.optJSONObject(0)
                            ?.optString("text", "")
                            .orEmpty()
                    }
                }
                GatewayProtocol.ANTHROPIC_MESSAGES -> {
                    root.optJSONArray("content")
                        ?.optJSONObject(0)
                        ?.optString("text", "")
                        .orEmpty()
                }
                GatewayProtocol.GEMINI_GENERATE -> {
                    root.optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text", "")
                        .orEmpty()
                }
            }
        }.getOrDefault("").trim()
    }

    private const val USD_TO_CNY_RATE = 7.25
}

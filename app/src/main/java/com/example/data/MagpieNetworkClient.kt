package com.example.data

import com.example.security.InMemorySecretVault
import com.example.security.NetworkSecurityValidator
import com.example.security.SecretVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.max
import kotlin.math.roundToInt

class MagpieNetworkClient(
    private val secretVault: SecretVault = InMemorySecretVault(),
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val activeConnectionsCounter = AtomicInteger(0)
    private val totalTokensStreamedCounter = AtomicLong(0L)
    private val recentTokenTimestamps = ConcurrentLinkedQueue<Long>()

    private val _activeConnections = MutableStateFlow(0)
    val activeConnections: StateFlow<Int> = _activeConnections.asStateFlow()

    private val _totalTokensObserved = MutableStateFlow(0L)
    val totalTokensObserved: StateFlow<Long> = _totalTokensObserved.asStateFlow()

    private inline fun <T> trackActiveConnection(block: () -> T): T {
        _activeConnections.value = activeConnectionsCounter.incrementAndGet()
        return try {
            block()
        } finally {
            _activeConnections.value = activeConnectionsCounter.decrementAndGet().coerceAtLeast(0)
        }
    }

    private fun recordLiveTokenEvent() {
        val now = System.currentTimeMillis()
        recentTokenTimestamps.add(now)
        _totalTokensObserved.value = totalTokensStreamedCounter.incrementAndGet()
        pruneOldTokenEvents(now)
    }

    private fun pruneOldTokenEvents(nowMs: Long) {
        val cutoff = nowMs - THROUGHPUT_WINDOW_MS
        while (true) {
            val head = recentTokenTimestamps.peek() ?: break
            if (head < cutoff) {
                recentTokenTimestamps.poll()
            } else {
                break
            }
        }
    }

    fun sampleLiveThroughputTps(): Float {
        val now = System.currentTimeMillis()
        pruneOldTokenEvents(now)
        val count = recentTokenTimestamps.size
        if (count == 0) return 0f
        val windowSeconds = THROUGHPUT_WINDOW_MS / 1000f
        return ((count / windowSeconds) * 10f).roundToInt() / 10f
    }

    private fun resolveGatewayBearerKey(profile: ServerProfileEntity): String {
        val key = secretVault.getGatewayBearerKey(profile.secretRef).trim()
        if (key.isNotEmpty() && NetworkSecurityValidator.isInsecurePublicCleartext(profile.host, profile.useHttps)) {
            throw SecurityException(
                "Blocked sending Gateway Bearer Key over unencrypted HTTP to public host '${profile.host}'. Enable HTTPS in Server Profile."
            )
        }
        return key
    }

    private fun resolveWebUiToken(profile: ServerProfileEntity): String {
        val token = secretVault.getWebUiToken(profile.secretRef).trim()
        if (token.isNotEmpty() && NetworkSecurityValidator.isInsecurePublicCleartext(profile.host, profile.useHttps)) {
            throw SecurityException(
                "Blocked sending Web UI Token over unencrypted HTTP to public host '${profile.host}'. Enable HTTPS in Server Profile."
            )
        }
        return token
    }

    companion object {
        const val USER_AGENT = "MagpiePulse/2.0 (Android)"
        private const val THROUGHPUT_WINDOW_MS = 3_000L

        fun extractProvider(modelId: String): String {
            return if (modelId.contains("/")) {
                modelId.substringBefore("/").lowercase()
            } else {
                "custom"
            }
        }
    }

    /**
     * Port 3425: GET /api/hello
     */
    suspend fun verifyGatewayHello(profile: ServerProfileEntity): GatewayHelloResponse =
        withContext(Dispatchers.IO) {
            trackActiveConnection {
                val startNs = System.nanoTime()
                val url = "${profile.gatewayBaseUrl}/api/hello"
                try {
                    val bearerKey = resolveGatewayBearerKey(profile)
                    val requestBuilder = Request.Builder()
                        .url(url)
                        .get()
                        .header("User-Agent", USER_AGENT)
                    if (bearerKey.isNotEmpty()) {
                        requestBuilder.header("Authorization", "Bearer $bearerKey")
                    }

                    httpClient.newCall(requestBuilder.build()).execute().use { response ->
                        val latency = max(1L, (System.nanoTime() - startNs) / 1_000_000)
                        val bodyStr = response.body?.string().orEmpty()
                        if (response.isSuccessful) {
                            val json = runCatching { JSONObject(bodyStr) }.getOrNull()
                            val name = json?.optString("name", "magpie") ?: "magpie"
                            val version = json?.optString("version", "live") ?: "live"
                            GatewayHelloResponse(
                                connected = true,
                                name = name,
                                version = version,
                                latencyMs = latency,
                                message = bodyStr.ifBlank { "HTTP ${response.code} OK" }
                            )
                        } else {
                            GatewayHelloResponse(
                                connected = false,
                                name = "magpie",
                                version = "HTTP ${response.code}",
                                latencyMs = latency,
                                message = bodyStr.ifBlank { "HTTP ${response.code} ${response.message}" }
                            )
                        }
                    }
                } catch (e: Exception) {
                    val latency = max(1L, (System.nanoTime() - startNs) / 1_000_000)
                    GatewayHelloResponse(
                        connected = false,
                        name = "offline",
                        version = "unreachable",
                        latencyMs = latency,
                        message = "${e.javaClass.simpleName}: ${e.localizedMessage ?: "Unable to connect to ${profile.gatewayBaseUrl}"}"
                    )
                }
            }
        }

    /**
     * Port 3425: GET /v1/models
     */
    suspend fun fetchModels(profile: ServerProfileEntity): Result<List<String>> =
        withContext(Dispatchers.IO) {
            trackActiveConnection {
                try {
                    val bearerKey = resolveGatewayBearerKey(profile)
                    val url = "${profile.gatewayBaseUrl}/v1/models"
                    val requestBuilder = Request.Builder()
                        .url(url)
                        .get()
                        .header("User-Agent", USER_AGENT)
                    if (bearerKey.isNotEmpty()) {
                        requestBuilder.header("Authorization", "Bearer $bearerKey")
                    }

                    httpClient.newCall(requestBuilder.build()).execute().use { response ->
                        val bodyStr = response.body?.string().orEmpty()
                        if (!response.isSuccessful) {
                            return@trackActiveConnection Result.failure(
                                IllegalStateException("GET /v1/models failed (HTTP ${response.code}): ${bodyStr.ifBlank { response.message }}")
                            )
                        }
                        val root = JSONObject(bodyStr)
                        val dataArr = root.optJSONArray("data") ?: JSONArray()
                        val ids = mutableListOf<String>()
                        for (i in 0 until dataArr.length()) {
                            val item = dataArr.optJSONObject(i)
                            val id = item?.optString("id").orEmpty()
                            if (id.isNotBlank()) ids.add(id)
                        }
                        Result.success(ids.distinct())
                    }
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
        }

    /**
     * Port 3425: GET /v1/magpie/quotas (customizable path)
     */
    suspend fun fetchQuotaWindows(profile: ServerProfileEntity): Result<List<QuotaWindowItem>> =
        withContext(Dispatchers.IO) {
            trackActiveConnection {
                try {
                    val bearerKey = resolveGatewayBearerKey(profile)
                    val path = profile.quotasPath.trim().ifEmpty { "/v1/magpie/quotas" }
                        .let { if (it.startsWith("/")) it else "/$it" }
                    val url = "${profile.gatewayBaseUrl}$path"
                    val requestBuilder = Request.Builder()
                        .url(url)
                        .get()
                        .header("User-Agent", USER_AGENT)
                    if (bearerKey.isNotEmpty()) {
                        requestBuilder.header("Authorization", "Bearer $bearerKey")
                    }

                    httpClient.newCall(requestBuilder.build()).execute().use { response ->
                        val bodyStr = response.body?.string().orEmpty()
                        if (!response.isSuccessful) {
                            return@trackActiveConnection Result.failure(
                                IllegalStateException("GET $path returned HTTP ${response.code}: ${bodyStr.take(160).ifBlank { response.message }}")
                            )
                        }
                        Result.success(MagpieProtocolParsers.parseQuotasJson(bodyStr))
                    }
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
        }

    /**
     * Port 3430 (or Gateway fallback): GET /api/usage (customizable path)
     */
    suspend fun fetchUsageAnalytics(profile: ServerProfileEntity): Result<UsageAnalyticsSummary> =
        withContext(Dispatchers.IO) {
            trackActiveConnection {
                try {
                    val webToken = resolveWebUiToken(profile)
                    val gwKey = resolveGatewayBearerKey(profile)
                    val path = profile.usagePath.trim().ifEmpty { "/api/usage" }
                        .let { if (it.startsWith("/")) it else "/$it" }
                    val primaryUrl = "${profile.webUiBaseUrl}$path"

                    fun executeUsageRequest(url: String, token: String): Pair<Int, String> {
                        val req = Request.Builder()
                            .url(url)
                            .get()
                            .header("User-Agent", USER_AGENT)
                            .apply {
                                if (token.isNotEmpty()) header("Authorization", "Bearer $token")
                            }
                            .build()
                        httpClient.newCall(req).execute().use { resp ->
                            return resp.code to resp.body?.string().orEmpty()
                        }
                    }

                    val (code, body) = runCatching {
                        executeUsageRequest(primaryUrl, webToken.ifEmpty { gwKey })
                    }.getOrElse {
                        // Fallback to gateway port if Web UI port isn't running
                        executeUsageRequest("${profile.gatewayBaseUrl}$path", gwKey)
                    }

                    if (code !in 200..299) {
                        return@trackActiveConnection Result.failure(
                            IllegalStateException("GET $path returned HTTP $code: ${body.take(160)}")
                        )
                    }
                    Result.success(MagpieProtocolParsers.parseUsageJson(body))
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
        }

    /**
     * Port 3425: Multi-Protocol Translation Verification across OpenAI Chat, OpenAI Responses,
     * Anthropic Messages, and Google Gemini GenerateContent.
     */
    suspend fun runProtocolProbe(
        profile: ServerProfileEntity,
        modelId: String,
        protocol: GatewayProtocol,
        prompt: String = "Reply with OK"
    ): ProtocolProbeResult = withContext(Dispatchers.IO) {
        trackActiveConnection {
            val startNs = System.nanoTime()
            val path = MagpieProtocolParsers.buildProtocolEndpointPath(protocol, modelId)
            val url = "${profile.gatewayBaseUrl}$path"
            try {
                val bearerKey = resolveGatewayBearerKey(profile)
                val payload = MagpieProtocolParsers.buildProtocolPayload(protocol, modelId, prompt)
                val requestBuilder = Request.Builder()
                    .url(url)
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .header("User-Agent", USER_AGENT)

                if (bearerKey.isNotEmpty()) {
                    when (protocol) {
                        GatewayProtocol.ANTHROPIC_MESSAGES -> {
                            requestBuilder.header("x-api-key", bearerKey)
                            requestBuilder.header("Authorization", "Bearer $bearerKey")
                        }
                        GatewayProtocol.GEMINI_GENERATE -> {
                            requestBuilder.header("x-goog-api-key", bearerKey)
                            requestBuilder.header("Authorization", "Bearer $bearerKey")
                        }
                        else -> requestBuilder.header("Authorization", "Bearer $bearerKey")
                    }
                }
                if (protocol == GatewayProtocol.ANTHROPIC_MESSAGES) {
                    requestBuilder.header("anthropic-version", "2023-06-01")
                }

                httpClient.newCall(requestBuilder.build()).execute().use { response ->
                    val latencyMs = max(1L, (System.nanoTime() - startNs) / 1_000_000)
                    val bodyStr = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        val text = MagpieProtocolParsers.extractProtocolResponseText(protocol, bodyStr)
                            .ifBlank { "HTTP ${response.code} OK" }
                        ProtocolProbeResult(
                            protocol = protocol,
                            modelId = modelId,
                            endpointPath = path,
                            success = true,
                            httpCode = response.code,
                            latencyMs = latencyMs,
                            responsePreview = text.take(180),
                            rawPayloadPreview = bodyStr.take(600),
                            errorMessage = null
                        )
                    } else {
                        ProtocolProbeResult(
                            protocol = protocol,
                            modelId = modelId,
                            endpointPath = path,
                            success = false,
                            httpCode = response.code,
                            latencyMs = latencyMs,
                            responsePreview = "",
                            rawPayloadPreview = bodyStr.take(600),
                            errorMessage = "HTTP ${response.code}: ${bodyStr.take(180).ifBlank { response.message }}"
                        )
                    }
                }
            } catch (e: Exception) {
                val latencyMs = max(1L, (System.nanoTime() - startNs) / 1_000_000)
                ProtocolProbeResult(
                    protocol = protocol,
                    modelId = modelId,
                    endpointPath = path,
                    success = false,
                    httpCode = 0,
                    latencyMs = latencyMs,
                    responsePreview = "",
                    rawPayloadPreview = "",
                    errorMessage = "${e.javaClass.simpleName}: ${e.localizedMessage ?: "Protocol probe failed"}"
                )
            }
        }
    }

    /**
     * Port 3425: Lightweight Streaming Health Probe
     */
    suspend fun runHealthProbe(
        profile: ServerProfileEntity,
        modelId: String
    ): HealthCheckRecordEntity = withContext(Dispatchers.IO) {
        trackActiveConnection {
            val provider = extractProvider(modelId)
            val startNs = System.nanoTime()
            val url = "${profile.gatewayBaseUrl}/v1/chat/completions"
            val payload = JSONObject().apply {
                put("model", modelId)
                put("stream", true)
                put("max_tokens", 5)
                put(
                    "messages",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put("content", "Reply with OK")
                        }
                    )
                )
            }

            try {
                val bearerKey = resolveGatewayBearerKey(profile)
                val requestBuilder = Request.Builder()
                    .url(url)
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "text/event-stream")

                if (bearerKey.isNotEmpty()) {
                    requestBuilder.header("Authorization", "Bearer $bearerKey")
                }

                httpClient.newCall(requestBuilder.build()).execute().use { response ->
                    val code = response.code
                    if (!response.isSuccessful) {
                        val latency = max(1L, (System.nanoTime() - startNs) / 1_000_000)
                        val errPayload = response.body?.string().orEmpty().ifBlank {
                            "{\"error\":{\"code\":$code,\"message\":\"${response.message}\"}}"
                        }
                        val status = when (code) {
                            429 -> HealthStatus.QUOTA_EXHAUSTED
                            401, 403 -> HealthStatus.AUTH_ERROR
                            else -> HealthStatus.DOWN_TIMEOUT
                        }
                        return@trackActiveConnection HealthCheckRecordEntity(
                            modelId = modelId,
                            provider = provider,
                            status = status.name,
                            httpCode = code,
                            latencyMs = latency,
                            rawErrorPayload = errPayload,
                            responseSnippet = null
                        )
                    }

                    var firstTokenLatency: Long? = null
                    val snippetBuilder = StringBuilder()
                    val stream = response.body?.byteStream()
                    if (stream != null) {
                        BufferedReader(InputStreamReader(stream)).use { reader ->
                            var line: String?
                            while (reader.readLine().also { line = it } != null) {
                                val trimmed = line?.trim().orEmpty()
                                if (!trimmed.startsWith("data:")) continue
                                val dataPart = trimmed.removePrefix("data:").trim()
                                if (dataPart == "[DONE]") break
                                val token = MagpieProtocolParsers.parseSseDeltaToken(dataPart)
                                if (token.isNotEmpty()) {
                                    recordLiveTokenEvent()
                                    if (firstTokenLatency == null) {
                                        firstTokenLatency = max(1L, (System.nanoTime() - startNs) / 1_000_000)
                                    }
                                    snippetBuilder.append(token)
                                    if (snippetBuilder.length >= 16) break
                                }
                            }
                        }
                    }
                    val finalLatency = firstTokenLatency ?: max(1L, (System.nanoTime() - startNs) / 1_000_000)
                    HealthCheckRecordEntity(
                        modelId = modelId,
                        provider = provider,
                        status = HealthStatus.HEALTHY.name,
                        httpCode = code,
                        latencyMs = finalLatency,
                        rawErrorPayload = null,
                        responseSnippet = snippetBuilder.toString().ifBlank { "OK" }
                    )
                }
            } catch (e: Exception) {
                val latency = max(1L, (System.nanoTime() - startNs) / 1_000_000)
                val errJson = JSONObject().apply {
                    put(
                        "error",
                        JSONObject().apply {
                            put("type", e.javaClass.simpleName)
                            put("message", e.localizedMessage ?: "Connection failed to ${profile.gatewayBaseUrl}")
                            put("endpoint", url)
                        }
                    )
                }.toString(2)
                HealthCheckRecordEntity(
                    modelId = modelId,
                    provider = provider,
                    status = HealthStatus.DOWN_TIMEOUT.name,
                    httpCode = 504,
                    latencyMs = latency,
                    rawErrorPayload = errJson,
                    responseSnippet = null
                )
            }
        }
    }

    /**
     * Port 3425: Real-Time SSE Streaming Benchmark Parser
     */
    suspend fun streamBenchmark(
        profile: ServerProfileEntity,
        modelId: String,
        prompt: String,
        maxTokens: Int,
        onUpdate: (LiveStreamState) -> Unit
    ): LiveStreamState = withContext(Dispatchers.IO) {
        trackActiveConnection {
            val url = "${profile.gatewayBaseUrl}/v1/chat/completions"
            val payload = JSONObject().apply {
                put("model", modelId)
                put("stream", true)
                put("max_tokens", maxTokens)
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

            val startNs = System.nanoTime()
            var firstTokenNs: Long? = null
            var tokenCount = 0
            val reasoningBuilder = StringBuilder()
            val contentBuilder = StringBuilder()
            var insideThinkTag = false

            var currentState = LiveStreamState(modelId = modelId, isRunning = true)
            onUpdate(currentState)

            try {
                val bearerKey = resolveGatewayBearerKey(profile)
                val requestBuilder = Request.Builder()
                    .url(url)
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "text/event-stream")

                if (bearerKey.isNotEmpty()) {
                    requestBuilder.header("Authorization", "Bearer $bearerKey")
                }

                httpClient.newCall(requestBuilder.build()).execute().use { response ->
                    val code = response.code
                    if (!response.isSuccessful) {
                        val errBody = response.body?.string().orEmpty()
                        val elapsedMs = max(1L, (System.nanoTime() - startNs) / 1_000_000)
                        val failedState = currentState.copy(
                            isRunning = false,
                            isCompleted = true,
                            totalTimeMs = elapsedMs,
                            httpCode = code,
                            errorMessage = "HTTP $code: ${errBody.ifBlank { response.message }}"
                        )
                        onUpdate(failedState)
                        return@trackActiveConnection failedState
                    }

                    val stream = response.body?.byteStream()
                        ?: throw IllegalStateException("Empty SSE response stream")

                    BufferedReader(InputStreamReader(stream)).use { reader ->
                        var line: String?
                        while (reader.readLine().also { line = it } != null) {
                            val trimmed = line?.trim().orEmpty()
                            if (!trimmed.startsWith("data:")) continue
                            val dataPayload = trimmed.removePrefix("data:").trim()
                            if (dataPayload == "[DONE]") break

                            val (reasoningDelta, contentDelta) = MagpieProtocolParsers.parseSseDeltaWithReasoning(dataPayload)

                            if (reasoningDelta.isNotEmpty() || contentDelta.isNotEmpty()) {
                                recordLiveTokenEvent()
                                val nowNs = System.nanoTime()
                                if (firstTokenNs == null) {
                                    firstTokenNs = nowNs
                                }
                                tokenCount++

                                if (reasoningDelta.isNotEmpty()) {
                                    reasoningBuilder.append(reasoningDelta)
                                }

                                if (contentDelta.isNotEmpty()) {
                                    var chunk = contentDelta
                                    if (chunk.contains("<think>")) {
                                        insideThinkTag = true
                                        chunk = chunk.replace("<think>", "")
                                    }
                                    if (chunk.contains("</think>")) {
                                        val beforeClose = chunk.substringBefore("</think>")
                                        val afterClose = chunk.substringAfter("</think>")
                                        reasoningBuilder.append(beforeClose)
                                        insideThinkTag = false
                                        contentBuilder.append(afterClose)
                                    } else if (insideThinkTag) {
                                        reasoningBuilder.append(chunk)
                                    } else {
                                        contentBuilder.append(chunk)
                                    }
                                }

                                val ttftMs = ((firstTokenNs ?: nowNs) - startNs) / 1_000_000
                                val totalElapsedMs = max(1L, (nowNs - startNs) / 1_000_000)
                                val decodeWindowMs = max(1L, (nowNs - (firstTokenNs ?: nowNs)) / 1_000_000)
                                val tps = if (tokenCount <= 1) {
                                    1000.0 / max(1L, totalElapsedMs)
                                } else {
                                    ((tokenCount - 1) * 1000.0) / decodeWindowMs
                                }

                                currentState = currentState.copy(
                                    isRunning = true,
                                    ttftMs = max(1L, ttftMs),
                                    currentTps = (tps * 10.0).roundToInt() / 10.0,
                                    totalTimeMs = totalElapsedMs,
                                    tokenCount = tokenCount,
                                    reasoningContent = reasoningBuilder.toString().trim(),
                                    outputContent = contentBuilder.toString().trimStart()
                                )
                                onUpdate(currentState)
                            }
                        }
                    }

                    val endNs = System.nanoTime()
                    val totalMs = max(1L, (endNs - startNs) / 1_000_000)
                    val finalTtft = firstTokenNs?.let { max(1L, (it - startNs) / 1_000_000) } ?: totalMs
                    val generationWindowMs = max(1L, totalMs - finalTtft)
                    val finalTps = if (tokenCount > 1) {
                        (((tokenCount - 1) * 1000.0) / generationWindowMs * 10.0).roundToInt() / 10.0
                    } else {
                        currentState.currentTps
                    }

                    val completedState = currentState.copy(
                        isRunning = false,
                        isCompleted = true,
                        ttftMs = finalTtft,
                        currentTps = finalTps,
                        totalTimeMs = totalMs
                    )
                    onUpdate(completedState)
                    completedState
                }
            } catch (e: Exception) {
                val elapsedMs = max(1L, (System.nanoTime() - startNs) / 1_000_000)
                val errState = currentState.copy(
                    isRunning = false,
                    isCompleted = true,
                    totalTimeMs = elapsedMs,
                    httpCode = 504,
                    errorMessage = "${e.javaClass.simpleName}: ${e.localizedMessage ?: "SSE stream failed"}"
                )
                onUpdate(errState)
                errState
            }
        }
    }

    /**
     * Port 3425: Magpie AI Agent chat completion (non-streaming JSON response)
     */
    suspend fun completeAgentChat(
        profile: ServerProfileEntity,
        modelId: String,
        systemPrompt: String,
        messages: List<Pair<String, String>>,
        maxTokens: Int = 700,
        temperature: Double = 0.3
    ): Result<String> = withContext(Dispatchers.IO) {
        trackActiveConnection {
            val url = "${profile.gatewayBaseUrl}/v1/chat/completions"
            val messagesArray = JSONArray().apply {
                put(
                    JSONObject().apply {
                        put("role", "system")
                        put("content", systemPrompt)
                    }
                )
                messages.forEach { (role, content) ->
                    put(
                        JSONObject().apply {
                            put("role", role)
                            put("content", content)
                        }
                    )
                }
            }
            val payload = JSONObject().apply {
                put("model", modelId)
                put("stream", false)
                put("max_tokens", maxTokens)
                put("temperature", temperature)
                put("messages", messagesArray)
            }

            try {
                val bearerKey = resolveGatewayBearerKey(profile)
                val requestBuilder = Request.Builder()
                    .url(url)
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .header("User-Agent", USER_AGENT)

                if (bearerKey.isNotEmpty()) {
                    requestBuilder.header("Authorization", "Bearer $bearerKey")
                }

                httpClient.newCall(requestBuilder.build()).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@trackActiveConnection Result.failure(
                            IllegalStateException("Magpie Agent HTTP ${response.code}: ${bodyStr.take(240).ifBlank { response.message }}")
                        )
                    }
                    val root = JSONObject(bodyStr)
                    val choices = root.optJSONArray("choices")
                    val first = choices?.optJSONObject(0)
                    val messageObj = first?.optJSONObject("message")
                    val rawContent = messageObj?.optString("content", "").orEmpty()
                    val cleaned = rawContent
                        .replace(Regex("(?s)<think>.*?</think>"), "")
                        .trim()
                    if (cleaned.isBlank()) {
                        Result.failure(IllegalStateException("Magpie model '$modelId' returned an empty response."))
                    } else {
                        Result.success(cleaned)
                    }
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    /**
     * Port 3430: GET /api/groups (via magpie web)
     */
    suspend fun fetchRemoteGroups(profile: ServerProfileEntity): Result<List<RoutingGroupEntity>> =
        withContext(Dispatchers.IO) {
            trackActiveConnection {
                val path = if (profile.groupsListPath.startsWith("/")) {
                    profile.groupsListPath
                } else {
                    "/${profile.groupsListPath}"
                }
                val url = "${profile.webUiBaseUrl}$path"
                try {
                    val webToken = resolveWebUiToken(profile)
                    val requestBuilder = Request.Builder()
                        .url(url)
                        .get()
                        .header("User-Agent", USER_AGENT)

                    if (webToken.isNotEmpty()) {
                        requestBuilder.header("Authorization", "Bearer $webToken")
                    }

                    httpClient.newCall(requestBuilder.build()).execute().use { response ->
                        val bodyStr = response.body?.string().orEmpty()
                        if (!response.isSuccessful) {
                            return@trackActiveConnection Result.failure(
                                IllegalStateException("GET $path returned HTTP ${response.code}: ${bodyStr.ifBlank { response.message }}")
                            )
                        }
                        Result.success(MagpieProtocolParsers.parseGroupsJson(bodyStr))
                    }
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
        }

    /**
     * Port 3430: POST /api/groups/save (via magpie web)
     */
    suspend fun saveRemoteGroup(
        profile: ServerProfileEntity,
        group: RoutingGroupEntity
    ): Result<String> = withContext(Dispatchers.IO) {
        trackActiveConnection {
            val path = if (profile.groupsSavePath.startsWith("/")) {
                profile.groupsSavePath
            } else {
                "/${profile.groupsSavePath}"
            }
            val url = "${profile.webUiBaseUrl}$path"
            val cleanId = group.groupId.removePrefix("group/")
            val payload = JSONObject().apply {
                put("id", cleanId)
                put("group_id", group.groupId)
                put("mode", group.routingMode.cliName)
                put("members", JSONArray(group.members))
            }

            try {
                val webToken = resolveWebUiToken(profile)
                val requestBuilder = Request.Builder()
                    .url(url)
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .header("User-Agent", USER_AGENT)

                if (webToken.isNotEmpty()) {
                    requestBuilder.header("Authorization", "Bearer $webToken")
                }

                httpClient.newCall(requestBuilder.build()).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        Result.success("Synced ${group.groupId} to ${profile.webUiBaseUrl}$path")
                    } else {
                        Result.failure(
                            IllegalStateException("POST $path HTTP ${response.code}: ${bodyStr.ifBlank { response.message }}")
                        )
                    }
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}

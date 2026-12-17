package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class MagpieAgentService(
    private val networkClient: MagpieNetworkClient
) {
    companion object {
        private const val BASE_PERSONA = """
You are Magpie Pulse Assistant, a friendly AI guide built directly on top of the user's Magpie LLM gateway.
Your audience includes complete beginners who may NOT know what AI model names, gateways, TTFT, TPS, or routing modes mean.
Rules:
1. Always speak in warm, clear, plain English. Whenever you mention TTFT, explain it as "response start time"; whenever you mention TPS, explain it as "typing speed".
2. Only ever recommend model IDs from the user's AVAILABLE MODELS list provided below. Never invent model IDs.
3. For routing modes, only use one of: smart, order, rotate, usage, pace.
   - smart = automatically picks whichever backup still has quota and resets soonest
   - order = tries your #1 favorite first, then falls back down the list
   - rotate = shares work evenly across models
   - usage = picks the least-used model first
   - pace = spreads usage steadily across the week
"""
    }

    private fun buildGatewayContext(
        models: List<MagpieModelItem>,
        scoreboard: List<ModelScoreboardEntry>,
        existingGroups: List<RoutingGroupEntity>
    ): String {
        val activeModels = models.filter { !it.isDisabled && !it.isRemoved && !it.isGroup }
        val activeGroups = models.filter { !it.isDisabled && !it.isRemoved && it.isGroup }
        val sb = StringBuilder()
        sb.appendLine("AVAILABLE MODELS (${activeModels.size}):")
        activeModels.take(40).forEach { m ->
            val latencyStr = if (m.latestLatencyMs > 0) "${m.latestLatencyMs}ms" else "untested"
            sb.appendLine("- ${m.id} [provider=${m.provider}, health=${m.latestStatus.label}, latency=$latencyStr]")
        }
        if (activeGroups.isNotEmpty() || existingGroups.isNotEmpty()) {
            sb.appendLine("EXISTING ROUTING GROUPS:")
            existingGroups.take(20).forEach { g ->
                sb.appendLine("- ${g.groupId} (mode=${g.routingMode.cliName}, members=${g.members.joinToString(", ")})")
            }
        }
        if (scoreboard.isNotEmpty()) {
            sb.appendLine("RECORDED BENCHMARK SCOREBOARD:")
            scoreboard.take(15).forEach { e ->
                sb.appendLine("- ${e.modelId}: score=${e.compositeScore}/100, startTime(TTFT)=${e.avgTtftMs}ms, typingSpeed(TPS)=${e.avgTps} tok/s, reliability=${e.uptimePercent}% (${e.runCount} runs)")
            }
        }
        return sb.toString()
    }

    suspend fun suggestGroupForTask(
        profile: ServerProfileEntity,
        agentModelId: String,
        taskDescription: String,
        models: List<MagpieModelItem>,
        scoreboard: List<ModelScoreboardEntry>,
        existingGroups: List<RoutingGroupEntity>
    ): Result<AiSuggestedGroup> {
        val validIds = models.filter { !it.isDisabled && !it.isRemoved && !it.isGroup }.map { it.id }
        if (validIds.isEmpty()) {
            return Result.failure(IllegalStateException("Connect your Magpie gateway to load available models first."))
        }

        val context = buildGatewayContext(models, scoreboard, existingGroups)
        val systemPrompt = """
$BASE_PERSONA
$context

Respond with ONLY a single valid JSON object (no markdown fences, no extra prose) using this exact schema:
{
  "groupId": "group/<short-lowercase-slug>",
  "title": "<friendly 2-5 word name>",
  "mode": "smart|order|rotate|usage|pace",
  "members": ["<exact model id from AVAILABLE MODELS>", "..."],
  "plainEnglishWhy": "<2 short beginner-friendly sentences explaining why these models fit the user's task>",
  "routingModeExplanation": "<1 short plain-English sentence explaining how the chosen routing mode protects their workflow>"
}
Pick 2 to 4 best models from AVAILABLE MODELS (or 1 if only 1 exists).
""".trimIndent()

        return networkClient.completeAgentChat(
            profile = profile,
            modelId = agentModelId,
            systemPrompt = systemPrompt,
            messages = listOf("user" to "Build the best AI model group for this task or project: $taskDescription"),
            maxTokens = 550,
            temperature = 0.25
        ).mapCatching { raw ->
            val obj = extractJsonObject(raw)
                ?: throw IllegalStateException("Could not read group suggestion from $agentModelId. Try again or pick another agent model.")
            parseSuggestedGroup(obj, validIds)
        }
    }

    suspend fun generateSmartSuggestions(
        profile: ServerProfileEntity,
        agentModelId: String,
        models: List<MagpieModelItem>,
        scoreboard: List<ModelScoreboardEntry>,
        existingGroups: List<RoutingGroupEntity>
    ): Result<List<AiSmartSuggestion>> {
        val validIds = models.filter { !it.isDisabled && !it.isRemoved && !it.isGroup }.map { it.id }
        if (validIds.isEmpty()) {
            return Result.failure(IllegalStateException("No active Magpie models available to analyze."))
        }

        val context = buildGatewayContext(models, scoreboard, existingGroups)
        val systemPrompt = """
$BASE_PERSONA
$context

Analyze the user's live models, health statuses, scoreboard, and existing groups. Return ONLY a JSON object (no markdown fences) with 2 to 3 beginner-friendly, high-impact suggestions:
{
  "suggestions": [
    {
      "title": "<short friendly title>",
      "plainEnglishSummary": "<1-2 clear sentences without technical jargon>",
      "actionType": "CREATE_GROUP|OPEN_BENCH|RUN_HEALTH_SWEEP|INFO_ONLY",
      "actionLabel": "<short button label like 'Create Coding Pool' or 'Compare Top 2'>",
      "suggestedGroup": {
        "groupId": "group/<slug>",
        "title": "<name>",
        "mode": "smart|order|rotate|usage|pace",
        "members": ["<exact model id>"],
        "plainEnglishWhy": "<why>",
        "routingModeExplanation": "<mode explanation>"
      },
      "benchModels": ["<exact model id 1>", "<exact model id 2>"],
      "benchPrompt": "<optional starter prompt if actionType is OPEN_BENCH>"
    }
  ]
}
Include suggestedGroup ONLY when actionType is CREATE_GROUP, and benchModels ONLY when actionType is OPEN_BENCH.
""".trimIndent()

        return networkClient.completeAgentChat(
            profile = profile,
            modelId = agentModelId,
            systemPrompt = systemPrompt,
            messages = listOf("user" to "Give me smart suggestions to get the most out of my Magpie AI models."),
            maxTokens = 800,
            temperature = 0.3
        ).mapCatching { raw ->
            val obj = extractJsonObject(raw)
                ?: throw IllegalStateException("Magpie Agent returned unexpected format. Try refreshing suggestions.")
            val arr = obj.optJSONArray("suggestions") ?: JSONArray()
            val list = mutableListOf<AiSmartSuggestion>()
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val title = item.optString("title").trim()
                val summary = item.optString("plainEnglishSummary").trim()
                if (title.isBlank() || summary.isBlank()) continue

                val rawType = item.optString("actionType", "INFO_ONLY").uppercase()
                var actionType = runCatching { AgentActionType.valueOf(rawType) }
                    .getOrDefault(AgentActionType.INFO_ONLY)
                val actionLabel = item.optString("actionLabel").ifBlank { "Apply" }

                val groupObj = item.optJSONObject("suggestedGroup")
                val parsedGroup = if (groupObj != null) {
                    runCatching { parseSuggestedGroup(groupObj, validIds) }.getOrNull()
                } else null

                val benchArr = item.optJSONArray("benchModels") ?: JSONArray()
                val benchModels = mutableListOf<String>()
                for (j in 0 until benchArr.length()) {
                    val m = benchArr.optString(j).trim()
                    if (validIds.contains(m)) benchModels.add(m)
                }
                val benchPrompt = item.optString("benchPrompt").trim().takeIf { it.isNotBlank() }

                if (actionType == AgentActionType.CREATE_GROUP && parsedGroup == null) {
                    actionType = AgentActionType.INFO_ONLY
                }
                if (actionType == AgentActionType.OPEN_BENCH && benchModels.isEmpty()) {
                    actionType = AgentActionType.INFO_ONLY
                }

                list.add(
                    AiSmartSuggestion(
                        id = UUID.randomUUID().toString(),
                        title = title,
                        plainEnglishSummary = summary,
                        actionType = actionType,
                        actionLabel = actionLabel,
                        suggestedGroup = parsedGroup,
                        benchModels = benchModels.distinct().take(2),
                        benchPrompt = benchPrompt
                    )
                )
            }
            if (list.isEmpty()) {
                throw IllegalStateException("No actionable suggestions returned. Try again.")
            }
            list
        }
    }

    suspend fun explainBenchResults(
        profile: ServerProfileEntity,
        agentModelId: String,
        prompt: String,
        streams: List<LiveStreamState>,
        allActiveModelIds: List<String>
    ): Result<AiBenchVerdict> {
        val completed = streams.filter { it.isCompleted || it.ttftMs != null || it.errorMessage != null }
        if (completed.isEmpty()) {
            return Result.failure(IllegalStateException("Run a benchmark first so Magpie AI can explain the results."))
        }

        val summaryBuilder = StringBuilder()
        summaryBuilder.appendLine("TEST PROMPT: ${prompt.take(500)}")
        summaryBuilder.appendLine("BENCHMARK RESULTS:")
        completed.forEach { s ->
            if (s.errorMessage != null) {
                summaryBuilder.appendLine("- ${s.modelId}: FAILED (${s.errorMessage.take(160)})")
            } else {
                summaryBuilder.appendLine(
                    "- ${s.modelId}: startTime(TTFT)=${s.ttftMs ?: 0}ms, typingSpeed(TPS)=${s.currentTps} tok/s, totalTime=${s.totalTimeMs}ms, tokens=${s.tokenCount}, answerSnippet=\"${s.outputContent.take(260).replace("\n", " ")}\""
                )
            }
        }

        val systemPrompt = """
$BASE_PERSONA
You are explaining live benchmark results to someone who has NO technical background with AI metrics.
Translate TTFT (how quickly the AI started responding) and TPS (how fast it wrote words) plus answer quality into friendly, crystal-clear takeaways.

Return ONLY a valid JSON object (no markdown fences):
{
  "headline": "<short punchy verdict, e.g. 'Model A is noticeably snappier for everyday chat'>",
  "winnerModelId": "<exact winning modelId from BENCHMARK RESULTS, or empty string if tie/failed>",
  "plainEnglishSummary": "<2-3 clear sentences explaining who won on speed and answer quality without jargon>",
  "speedExplanation": "<1-2 plain sentences translating the start time and typing speed numbers into real-world feel>",
  "recommendation": "<1 practical sentence telling the user when to pick each model>",
  "suggestedGroup": {
    "groupId": "group/<short-slug>",
    "title": "<friendly pool name>",
    "mode": "order",
    "members": ["<winner modelId>", "<runner-up modelId>"],
    "plainEnglishWhy": "<1 short sentence why combining them into a backup group helps>",
    "routingModeExplanation": "<1 short sentence explaining failover>"
  }
}
""".trimIndent()

        val validIds = (allActiveModelIds + completed.map { it.modelId }).distinct()

        return networkClient.completeAgentChat(
            profile = profile,
            modelId = agentModelId,
            systemPrompt = systemPrompt,
            messages = listOf("user" to summaryBuilder.toString()),
            maxTokens = 650,
            temperature = 0.25
        ).mapCatching { raw ->
            val obj = extractJsonObject(raw)
                ?: return@mapCatching AiBenchVerdict(
                    headline = "Magpie AI Benchmark Summary",
                    winnerModelId = completed.filter { it.errorMessage == null && it.ttftMs != null }
                        .minByOrNull { it.ttftMs ?: Long.MAX_VALUE }?.modelId,
                    plainEnglishSummary = raw.take(600),
                    speedExplanation = "Lower start time (TTFT) means less waiting before the first word appears, and higher typing speed (TPS) means long answers finish sooner.",
                    recommendation = "Use the faster-starting model for quick chat and the more thorough model for complex work."
                )

            val suggestedGroupObj = obj.optJSONObject("suggestedGroup")
            val parsedGroup = if (suggestedGroupObj != null) {
                runCatching { parseSuggestedGroup(suggestedGroupObj, validIds) }.getOrNull()
            } else null

            val rawWinner = obj.optString("winnerModelId").trim().takeIf { it.isNotBlank() }

            AiBenchVerdict(
                headline = obj.optString("headline").ifBlank { "Benchmark Comparison Summary" },
                winnerModelId = rawWinner,
                plainEnglishSummary = obj.optString("plainEnglishSummary").ifBlank { raw.take(400) },
                speedExplanation = obj.optString("speedExplanation").ifBlank {
                    "Start time (TTFT) measures how quickly a model begins replying, and typing speed (TPS) measures how fast words stream in."
                },
                recommendation = obj.optString("recommendation").ifBlank {
                    "Create a backup group with your top models so Magpie automatically switches if one gets busy."
                },
                suggestedGroup = parsedGroup
            )
        }
    }

    suspend fun recommendBenchSetup(
        profile: ServerProfileEntity,
        agentModelId: String,
        taskGoal: String,
        models: List<MagpieModelItem>,
        scoreboard: List<ModelScoreboardEntry>
    ): Result<AiBenchSetupSuggestion> {
        val validIds = models.filter { !it.isDisabled && !it.isRemoved }.map { it.id }
        if (validIds.isEmpty()) {
            return Result.failure(IllegalStateException("Connect your Magpie gateway to load models first."))
        }

        val context = buildGatewayContext(models, scoreboard, emptyList())
        val systemPrompt = """
$BASE_PERSONA
$context

The user wants to test which AI model on their gateway is best for a specific task.
Pick the 2 most interesting models from AVAILABLE MODELS to compare side-by-side AND write a great short test prompt tailored to their task.
Return ONLY a valid JSON object (no markdown fences):
{
  "modelA": "<exact modelId from AVAILABLE MODELS>",
  "modelB": "<exact second modelId from AVAILABLE MODELS>",
  "prompt": "<a realistic, concise test prompt under 240 chars tailored to the user's task>",
  "plainEnglishWhy": "<1-2 friendly sentences explaining why we're comparing these two models>"
}
""".trimIndent()

        return networkClient.completeAgentChat(
            profile = profile,
            modelId = agentModelId,
            systemPrompt = systemPrompt,
            messages = listOf("user" to "What two models and test prompt should I race for: $taskGoal"),
            maxTokens = 450,
            temperature = 0.3
        ).mapCatching { raw ->
            val obj = extractJsonObject(raw)
                ?: throw IllegalStateException("Could not parse benchmark recommendation from $agentModelId.")
            val rawA = obj.optString("modelA").trim()
            val rawB = obj.optString("modelB").trim()
            val modelA = if (validIds.contains(rawA)) rawA else validIds.first()
            val modelB = if (validIds.contains(rawB) && rawB != modelA) {
                rawB
            } else {
                validIds.firstOrNull { it != modelA } ?: modelA
            }
            val prompt = obj.optString("prompt").trim().ifBlank {
                "Help me with: $taskGoal. Keep your response concise, practical, and easy to follow."
            }
            val why = obj.optString("plainEnglishWhy").trim().ifBlank {
                "Comparing $modelA and $modelB side-by-side on your exact task so you can see which feels faster and gives clearer answers."
            }
            AiBenchSetupSuggestion(
                modelA = modelA,
                modelB = modelB,
                prompt = prompt,
                plainEnglishWhy = why
            )
        }
    }

    suspend fun askAgentQuestion(
        profile: ServerProfileEntity,
        agentModelId: String,
        question: String,
        priorHistory: List<AgentChatMessage>,
        models: List<MagpieModelItem>,
        scoreboard: List<ModelScoreboardEntry>,
        existingGroups: List<RoutingGroupEntity>
    ): Result<AgentChatMessage> {
        val validIds = models.filter { !it.isDisabled && !it.isRemoved && !it.isGroup }.map { it.id }
        val context = buildGatewayContext(models, scoreboard, existingGroups)
        val systemPrompt = """
$BASE_PERSONA
$context

Answer the user's question clearly in friendly, jargon-free English (3-5 concise sentences max).
If the user asks to create or recommend a model group for a project, also include an optional "suggestedGroup" object.
Return ONLY a valid JSON object (no markdown fences):
{
  "reply": "<friendly plain-English answer>",
  "suggestedGroup": null
}
When including a group, replace null with:
{
  "groupId": "group/<slug>",
  "title": "<friendly name>",
  "mode": "smart|order|rotate|usage|pace",
  "members": ["<exact model id>"],
  "plainEnglishWhy": "<why>",
  "routingModeExplanation": "<mode explanation>"
}
""".trimIndent()

        val messagePairs = priorHistory.takeLast(6).map { msg ->
            (if (msg.isUser) "user" else "assistant") to msg.text
        } + ("user" to question)

        return networkClient.completeAgentChat(
            profile = profile,
            modelId = agentModelId,
            systemPrompt = systemPrompt,
            messages = messagePairs,
            maxTokens = 650,
            temperature = 0.35
        ).map { raw ->
            val obj = extractJsonObject(raw)
            if (obj == null) {
                AgentChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = raw
                )
            } else {
                val reply = obj.optString("reply").trim().ifBlank { raw }
                val groupObj = obj.optJSONObject("suggestedGroup")
                val parsedGroup = if (groupObj != null && validIds.isNotEmpty()) {
                    runCatching { parseSuggestedGroup(groupObj, validIds) }.getOrNull()
                } else null
                AgentChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = reply,
                    suggestedGroup = parsedGroup
                )
            }
        }
    }

    private fun parseSuggestedGroup(obj: JSONObject, validIds: List<String>): AiSuggestedGroup {
        val rawId = obj.optString("groupId").trim()
            .lowercase()
            .replace(Regex("[^a-z0-9/_-]"), "-")
            .trim('-')
        val cleanSlug = rawId.removePrefix("group/").ifBlank { "ai-recommended" }
        val groupId = "group/$cleanSlug"
        val title = obj.optString("title").trim().ifBlank { cleanSlug.replace('-', ' ').replaceFirstChar { it.uppercase() } }
        val mode = RoutingMode.fromCli(obj.optString("mode", "smart"))

        val membersArr = obj.optJSONArray("members") ?: JSONArray()
        val chosen = mutableListOf<String>()
        for (i in 0 until membersArr.length()) {
            val candidate = membersArr.optString(i).trim()
            val exactMatch = validIds.firstOrNull { it.equals(candidate, ignoreCase = true) }
            if (exactMatch != null && !chosen.contains(exactMatch)) {
                chosen.add(exactMatch)
            }
        }
        if (chosen.isEmpty()) {
            chosen.addAll(validIds.take(2))
        }

        val why = obj.optString("plainEnglishWhy").trim().ifBlank {
            "Selected from your active Magpie models for a balance of responsiveness and reliability."
        }
        val modeExpl = obj.optString("routingModeExplanation").trim().ifBlank {
            mode.description
        }

        return AiSuggestedGroup(
            groupId = groupId,
            title = title,
            mode = mode,
            members = chosen,
            plainEnglishWhy = why,
            routingModeExplanation = modeExpl
        )
    }

    private fun extractJsonObject(raw: String): JSONObject? {
        val stripped = raw
            .replace(Regex("(?s)```json\\s*"), "")
            .replace(Regex("(?s)```\\s*"), "")
            .trim()
        runCatching { return JSONObject(stripped) }
        val firstBrace = stripped.indexOf('{')
        val lastBrace = stripped.lastIndexOf('}')
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            val sub = stripped.substring(firstBrace, lastBrace + 1)
            runCatching { return JSONObject(sub) }
        }
        return null
    }
}

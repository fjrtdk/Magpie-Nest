package com.example.data

enum class AgentSheetTab(val label: String) {
    ASK_CHAT("AI Chat"),
    TASK_BUILDER("Group Builder"),
    SMART_INSIGHTS("Suggestions")
}

enum class AgentActionType {
    CREATE_GROUP,
    OPEN_BENCH,
    RUN_HEALTH_SWEEP,
    INFO_ONLY
}

data class AiSuggestedGroup(
    val groupId: String,
    val title: String,
    val mode: RoutingMode,
    val members: List<String>,
    val plainEnglishWhy: String,
    val routingModeExplanation: String
)

data class AiSmartSuggestion(
    val id: String,
    val title: String,
    val plainEnglishSummary: String,
    val actionType: AgentActionType,
    val actionLabel: String,
    val suggestedGroup: AiSuggestedGroup? = null,
    val benchModels: List<String> = emptyList(),
    val benchPrompt: String? = null
)

data class AiBenchVerdict(
    val headline: String,
    val winnerModelId: String?,
    val plainEnglishSummary: String,
    val speedExplanation: String,
    val recommendation: String,
    val suggestedGroup: AiSuggestedGroup? = null
)

data class AiBenchSetupSuggestion(
    val modelA: String,
    val modelB: String,
    val prompt: String,
    val plainEnglishWhy: String
)

data class AgentChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val suggestedGroup: AiSuggestedGroup? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

data class ProviderTagGroupSummary(
    val provider: String,
    val modelIds: List<String>,
    val targetGroupId: String,
    val alreadyExists: Boolean
)

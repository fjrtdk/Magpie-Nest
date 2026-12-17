package com.example.domain

import com.example.data.AgentChatMessage
import com.example.data.AgentSheetTab
import com.example.data.AiBenchSetupSuggestion
import com.example.data.AiBenchVerdict
import com.example.data.AiSmartSuggestion
import com.example.data.AiSuggestedGroup
import com.example.data.HealthStatus
import com.example.data.LiveStreamState
import com.example.data.MagpieAgentService
import com.example.data.MagpieModelItem
import com.example.data.ModelScoreboardEntry
import com.example.data.RoutingGroupEntity
import com.example.data.ServerProfileEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Encapsulates Magpie AI Agent chat, task-to-group builder, smart suggestions,
 * and in-Bench AI helper / results explainer state.
 */
class AgentCoordinator(
    private val scope: CoroutineScope,
    private val agentService: MagpieAgentService
) {
    // Closed by default on cold start — opens cleanly when the user taps the AI button
    private val _showAgentSheet = MutableStateFlow(false)
    val showAgentSheet: StateFlow<Boolean> = _showAgentSheet.asStateFlow()

    private val _agentSelectedTab = MutableStateFlow(AgentSheetTab.ASK_CHAT)
    val agentSelectedTab: StateFlow<AgentSheetTab> = _agentSelectedTab.asStateFlow()

    private val _selectedAgentModelId = MutableStateFlow("")
    val selectedAgentModelId: StateFlow<String> = _selectedAgentModelId.asStateFlow()

    private val _isAgentThinking = MutableStateFlow(false)
    val isAgentThinking: StateFlow<Boolean> = _isAgentThinking.asStateFlow()

    private val _agentErrorMessage = MutableStateFlow<String?>(null)
    val agentErrorMessage: StateFlow<String?> = _agentErrorMessage.asStateFlow()

    private val _agentTaskPromptInput = MutableStateFlow("")
    val agentTaskPromptInput: StateFlow<String> = _agentTaskPromptInput.asStateFlow()

    private val _agentTaskSuggestedGroup = MutableStateFlow<AiSuggestedGroup?>(null)
    val agentTaskSuggestedGroup: StateFlow<AiSuggestedGroup?> = _agentTaskSuggestedGroup.asStateFlow()

    private val _agentSmartSuggestions = MutableStateFlow<List<AiSmartSuggestion>>(emptyList())
    val agentSmartSuggestions: StateFlow<List<AiSmartSuggestion>> = _agentSmartSuggestions.asStateFlow()

    private val _agentChatMessages = MutableStateFlow<List<AgentChatMessage>>(emptyList())
    val agentChatMessages: StateFlow<List<AgentChatMessage>> = _agentChatMessages.asStateFlow()

    private val _isBenchAiLoading = MutableStateFlow(false)
    val isBenchAiLoading: StateFlow<Boolean> = _isBenchAiLoading.asStateFlow()

    private val _benchAiVerdict = MutableStateFlow<AiBenchVerdict?>(null)
    val benchAiVerdict: StateFlow<AiBenchVerdict?> = _benchAiVerdict.asStateFlow()

    private val _benchAiSetupMessage = MutableStateFlow<String?>(null)
    val benchAiSetupMessage: StateFlow<String?> = _benchAiSetupMessage.asStateFlow()

    private val _benchAiError = MutableStateFlow<String?>(null)
    val benchAiError: StateFlow<String?> = _benchAiError.asStateFlow()

    fun clearBenchVerdict() {
        _benchAiVerdict.value = null
        _benchAiError.value = null
    }

    private fun resolveAgentModelId(enabledModels: List<MagpieModelItem>): String? {
        if (enabledModels.isEmpty()) return null
        val chosen = _selectedAgentModelId.value
        if (chosen.isNotBlank() && enabledModels.any { it.id == chosen }) {
            return chosen
        }
        val preferred = enabledModels.firstOrNull { !it.isGroup && it.latestStatus == HealthStatus.HEALTHY }?.id
            ?: enabledModels.firstOrNull { !it.isGroup }?.id
            ?: enabledModels.first().id
        _selectedAgentModelId.value = preferred
        return preferred
    }

    fun openAgentSheet(
        tab: AgentSheetTab,
        profile: ServerProfileEntity?,
        enabledModels: List<MagpieModelItem>,
        scoreboard: List<ModelScoreboardEntry>,
        existingGroups: List<RoutingGroupEntity>
    ) {
        _agentSelectedTab.value = tab
        _agentErrorMessage.value = null
        resolveAgentModelId(enabledModels)
        _showAgentSheet.value = true
        if (tab == AgentSheetTab.SMART_INSIGHTS && _agentSmartSuggestions.value.isEmpty() && enabledModels.isNotEmpty() && profile != null) {
            refreshSmartSuggestions(profile, enabledModels, scoreboard, existingGroups)
        }
    }

    fun closeAgentSheet() {
        _showAgentSheet.value = false
    }

    fun clearAgentChat() {
        _agentChatMessages.value = emptyList()
        _agentErrorMessage.value = null
    }

    fun selectAgentTab(
        tab: AgentSheetTab,
        profile: ServerProfileEntity?,
        enabledModels: List<MagpieModelItem>,
        scoreboard: List<ModelScoreboardEntry>,
        existingGroups: List<RoutingGroupEntity>
    ) {
        _agentSelectedTab.value = tab
        _agentErrorMessage.value = null
        if (tab == AgentSheetTab.SMART_INSIGHTS && _agentSmartSuggestions.value.isEmpty() && enabledModels.isNotEmpty() && profile != null) {
            refreshSmartSuggestions(profile, enabledModels, scoreboard, existingGroups)
        }
    }

    fun selectAgentModel(modelId: String) {
        _selectedAgentModelId.value = modelId
        _agentErrorMessage.value = null
    }

    fun updateTaskPrompt(text: String) {
        _agentTaskPromptInput.value = text
    }

    fun runTaskGroupBuilder(
        profile: ServerProfileEntity?,
        taskDescription: String,
        enabledModels: List<MagpieModelItem>,
        scoreboard: List<ModelScoreboardEntry>,
        existingGroups: List<RoutingGroupEntity>
    ) {
        if (profile == null) return
        val modelId = resolveAgentModelId(enabledModels)
        if (modelId == null) {
            _agentErrorMessage.value = "Connect your Magpie gateway first so the AI can see your models."
            return
        }
        val cleanTask = taskDescription.trim()
        if (cleanTask.isEmpty()) return

        scope.launch {
            _isAgentThinking.value = true
            _agentErrorMessage.value = null
            agentService.suggestGroupForTask(
                profile = profile,
                agentModelId = modelId,
                taskDescription = cleanTask,
                models = enabledModels,
                scoreboard = scoreboard,
                existingGroups = existingGroups
            ).onSuccess { suggestion ->
                _agentTaskSuggestedGroup.value = suggestion
            }.onFailure { err ->
                _agentErrorMessage.value = err.localizedMessage ?: "Magpie AI request failed."
            }
            _isAgentThinking.value = false
        }
    }

    fun refreshSmartSuggestions(
        profile: ServerProfileEntity?,
        enabledModels: List<MagpieModelItem>,
        scoreboard: List<ModelScoreboardEntry>,
        existingGroups: List<RoutingGroupEntity>
    ) {
        if (profile == null) return
        val modelId = resolveAgentModelId(enabledModels)
        if (modelId == null) {
            _agentErrorMessage.value = "Connect your Magpie gateway first so the AI can analyze your models."
            return
        }
        if (_isAgentThinking.value) return

        scope.launch {
            _isAgentThinking.value = true
            _agentErrorMessage.value = null
            agentService.generateSmartSuggestions(
                profile = profile,
                agentModelId = modelId,
                models = enabledModels,
                scoreboard = scoreboard,
                existingGroups = existingGroups
            ).onSuccess { list ->
                _agentSmartSuggestions.value = list
            }.onFailure { err ->
                _agentErrorMessage.value = err.localizedMessage ?: "Could not generate smart suggestions."
            }
            _isAgentThinking.value = false
        }
    }

    fun sendChatQuestion(
        profile: ServerProfileEntity?,
        question: String,
        enabledModels: List<MagpieModelItem>,
        scoreboard: List<ModelScoreboardEntry>,
        existingGroups: List<RoutingGroupEntity>
    ) {
        if (profile == null) return
        val modelId = resolveAgentModelId(enabledModels)
        if (modelId == null) {
            _agentErrorMessage.value = "Connect your Magpie gateway first to chat with Magpie AI."
            return
        }
        val cleanQ = question.trim()
        if (cleanQ.isEmpty() || _isAgentThinking.value) return

        val userMsg = AgentChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = cleanQ
        )
        val priorHistory = _agentChatMessages.value
        _agentChatMessages.value = priorHistory + userMsg

        scope.launch {
            _isAgentThinking.value = true
            _agentErrorMessage.value = null
            agentService.askAgentQuestion(
                profile = profile,
                agentModelId = modelId,
                question = cleanQ,
                priorHistory = priorHistory,
                models = enabledModels,
                scoreboard = scoreboard,
                existingGroups = existingGroups
            ).onSuccess { replyMsg ->
                _agentChatMessages.update { it + replyMsg }
            }.onFailure { err ->
                _agentErrorMessage.value = err.localizedMessage ?: "Magpie AI could not reply."
            }
            _isAgentThinking.value = false
        }
    }

    fun requestBenchSetup(
        profile: ServerProfileEntity?,
        taskGoal: String,
        enabledModels: List<MagpieModelItem>,
        scoreboard: List<ModelScoreboardEntry>,
        onSetupReady: (AiBenchSetupSuggestion) -> Unit
    ) {
        if (profile == null) return
        val modelId = resolveAgentModelId(enabledModels)
        if (modelId == null) {
            _benchAiError.value = "Connect your Magpie gateway to use the AI Bench Helper."
            return
        }
        if (_isBenchAiLoading.value) return

        scope.launch {
            _isBenchAiLoading.value = true
            _benchAiError.value = null
            agentService.recommendBenchSetup(
                profile = profile,
                agentModelId = modelId,
                taskGoal = taskGoal,
                models = enabledModels,
                scoreboard = scoreboard
            ).onSuccess { setup ->
                onSetupReady(setup)
                _benchAiSetupMessage.value =
                    "AI picked ${setup.modelA.substringAfter("/")} vs ${setup.modelB.substringAfter("/")}: ${setup.plainEnglishWhy}"
            }.onFailure { err ->
                _benchAiError.value = err.localizedMessage ?: "Could not pick models via Magpie AI."
            }
            _isBenchAiLoading.value = false
        }
    }

    fun requestBenchExplanation(
        profile: ServerProfileEntity?,
        prompt: String,
        streams: List<LiveStreamState>,
        enabledModels: List<MagpieModelItem>
    ) {
        if (profile == null) return
        val modelId = resolveAgentModelId(enabledModels)
        if (modelId == null) {
            _benchAiError.value = "Connect your Magpie gateway to explain results."
            return
        }
        if (_isBenchAiLoading.value) return

        scope.launch {
            _isBenchAiLoading.value = true
            _benchAiError.value = null
            agentService.explainBenchResults(
                profile = profile,
                agentModelId = modelId,
                prompt = prompt,
                streams = streams,
                allActiveModelIds = enabledModels.map { it.id }
            ).onSuccess { verdict ->
                _benchAiVerdict.value = verdict
            }.onFailure { err ->
                _benchAiError.value = err.localizedMessage ?: "Could not explain benchmark results."
            }
            _isBenchAiLoading.value = false
        }
    }
}

package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AgentChatMessage
import com.example.data.AgentSheetTab
import com.example.data.AiSmartSuggestion
import com.example.data.AiSuggestedGroup
import com.example.data.MagpieModelItem
import com.example.ui.theme.CarbonBg
import com.example.ui.theme.CarbonHairline
import com.example.ui.theme.CarbonHairlineStrong
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonSurfaceModal
import com.example.ui.theme.CarbonSurfaceRaised
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SignalCoralContainer
import com.example.ui.theme.SignalMint
import com.example.ui.theme.SignalMintContainer
import com.example.ui.theme.SignalSky
import com.example.ui.theme.SignalSkyContainer
import com.example.ui.theme.SignalViolet
import com.example.ui.theme.SignalVioletContainer
import com.example.ui.theme.VoltContainer
import com.example.ui.theme.VoltInk
import com.example.ui.theme.VoltPrimary

private val QuickTaskStarters = listOf(
    "Daily coding & debugging",
    "Fast everyday chat & emails",
    "Deep research & long documents",
    "Reliable zero-downtime backup"
)

private val BeginnerStarterQuestions = listOf(
    "Configure an optimal routing group for my models",
    "Explain TTFT, TPS, and Composite Score in plain English",
    "Compare smart, order, rotate, usage, and pace modes",
    "Which of my models should be primary vs backup?"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MagpieAgentSheet(
    selectedTab: AgentSheetTab,
    agentModelId: String,
    availableModels: List<MagpieModelItem>,
    isThinking: Boolean,
    errorMessage: String?,
    taskPromptInput: String,
    taskSuggestedGroup: AiSuggestedGroup?,
    smartSuggestions: List<AiSmartSuggestion>,
    chatMessages: List<AgentChatMessage>,
    onSelectTab: (AgentSheetTab) -> Unit,
    onSelectAgentModel: (String) -> Unit,
    onTaskPromptChange: (String) -> Unit,
    onRunTaskGroupBuilder: (String) -> Unit,
    onRefreshSmartSuggestions: () -> Unit,
    onExecuteSmartSuggestion: (AiSmartSuggestion) -> Unit,
    onApplySuggestedGroupDirect: (AiSuggestedGroup) -> Unit,
    onCustomizeSuggestedGroup: (AiSuggestedGroup) -> Unit,
    onSendChatQuestion: (String) -> Unit,
    onClearChat: () -> Unit,
    onOpenServerSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CarbonSurfaceModal,
        contentColor = InkPrimary
    ) {
        MagpieAgentSheetContent(
            selectedTab = selectedTab,
            agentModelId = agentModelId,
            availableModels = availableModels,
            isThinking = isThinking,
            errorMessage = errorMessage,
            taskPromptInput = taskPromptInput,
            taskSuggestedGroup = taskSuggestedGroup,
            smartSuggestions = smartSuggestions,
            chatMessages = chatMessages,
            onSelectTab = onSelectTab,
            onSelectAgentModel = onSelectAgentModel,
            onTaskPromptChange = onTaskPromptChange,
            onRunTaskGroupBuilder = onRunTaskGroupBuilder,
            onRefreshSmartSuggestions = onRefreshSmartSuggestions,
            onExecuteSmartSuggestion = onExecuteSmartSuggestion,
            onApplySuggestedGroupDirect = onApplySuggestedGroupDirect,
            onCustomizeSuggestedGroup = onCustomizeSuggestedGroup,
            onSendChatQuestion = onSendChatQuestion,
            onClearChat = onClearChat,
            onOpenServerSettings = onOpenServerSettings,
            onDismiss = onDismiss
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MagpieAgentSheetContent(
    selectedTab: AgentSheetTab,
    agentModelId: String,
    availableModels: List<MagpieModelItem>,
    isThinking: Boolean,
    errorMessage: String?,
    taskPromptInput: String,
    taskSuggestedGroup: AiSuggestedGroup?,
    smartSuggestions: List<AiSmartSuggestion>,
    chatMessages: List<AgentChatMessage>,
    onSelectTab: (AgentSheetTab) -> Unit,
    onSelectAgentModel: (String) -> Unit,
    onTaskPromptChange: (String) -> Unit,
    onRunTaskGroupBuilder: (String) -> Unit,
    onRefreshSmartSuggestions: () -> Unit,
    onExecuteSmartSuggestion: (AiSmartSuggestion) -> Unit,
    onApplySuggestedGroupDirect: (AiSuggestedGroup) -> Unit,
    onCustomizeSuggestedGroup: (AiSuggestedGroup) -> Unit,
    onSendChatQuestion: (String) -> Unit,
    onClearChat: () -> Unit,
    onOpenServerSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    var modelPickerExpanded by remember { mutableStateOf(false) }
    var chatInput by remember { mutableStateOf("") }
    var metricsGuideExpanded by remember { mutableStateOf(chatMessages.isEmpty()) }
    val listState = rememberLazyListState()
    val hasGatewayModels = availableModels.isNotEmpty()

    LaunchedEffect(chatMessages.size, selectedTab) {
        if (selectedTab == AgentSheetTab.ASK_CHAT && chatMessages.isNotEmpty()) {
            val lastIndex = listState.layoutInfo.totalItemsCount - 1
            if (lastIndex >= 0) {
                listState.animateScrollToItem(lastIndex)
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 680.dp)
            .padding(horizontal = 20.dp)
            .testTag("magpie_agent_sheet"),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = VoltContainer,
                            border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.45f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Magpie AI Agent",
                                tint = VoltPrimary,
                                modifier = Modifier
                                    .padding(9.dp)
                                    .size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Magpie AI Assistant",
                                style = MaterialTheme.typography.titleLarge,
                                color = InkPrimary
                            )
                            Text(
                                text = "Optimal routing groups & plain-English metrics",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Magpie AI Assistant",
                            tint = InkSecondary
                        )
                    }
                }
            }

            // Agent Model Selector Pill or Compact Gateway Connect Strip
            item {
                if (!hasGatewayModels) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("agent_offline_gateway_banner"),
                        shape = RoundedCornerShape(14.dp),
                        color = CarbonBg,
                        border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Connect Magpie Gateway (:3425)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = InkPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Live AI chat runs through your own Magpie models. Connect a node to send prompts.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary
                                )
                            }
                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenServerSettings()
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VoltPrimary,
                                    contentColor = VoltInk
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("agent_configure_node_button")
                            ) {
                                Text("Connect", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    Box {
                        Surface(
                            onClick = { modelPickerExpanded = true },
                            shape = RoundedCornerShape(12.dp),
                            color = CarbonBg,
                            border = BorderStroke(1.dp, CarbonHairlineStrong),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("agent_model_selector")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "POWERED BY MAGPIE MODEL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkMuted
                                    )
                                    Text(
                                        text = agentModelId.ifBlank { availableModels.first().id },
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                        color = VoltPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Choose agent model",
                                    tint = InkSecondary
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = modelPickerExpanded,
                            onDismissRequest = { modelPickerExpanded = false },
                            modifier = Modifier.background(CarbonSurfaceRaised)
                        ) {
                            availableModels.forEach { model ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = model.id,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (model.id == agentModelId) VoltPrimary else InkPrimary,
                                            fontWeight = if (model.id == agentModelId) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        onSelectAgentModel(model.id)
                                        modelPickerExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Segmented Tabs (Always visible so users can browse AI Chat, Group Builder, and Suggestions)
            item {
                StudioSegmentedControl(
                    options = AgentSheetTab.entries,
                    selectedOption = selectedTab,
                    labelProvider = { it.label },
                    onSelect = onSelectTab,
                    testTagPrefix = "agent_tab"
                )
            }

            if (!errorMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = SignalCoralContainer,
                            border = BorderStroke(1.dp, SignalCoral.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = SignalCoral,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                when (selectedTab) {
                    AgentSheetTab.TASK_BUILDER -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Describe what you want to build or accomplish — no AI knowledge needed. Magpie AI will pick the right models and failover policy for you.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    QuickTaskStarters.forEach { starter ->
                                        Surface(
                                            onClick = {
                                                onTaskPromptChange(starter)
                                                onRunTaskGroupBuilder(starter)
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = CarbonSurfaceRaised,
                                            border = BorderStroke(1.dp, CarbonHairline),
                                            modifier = Modifier.testTag("agent_task_starter_${starter.take(10).lowercase().replace(" ", "_")}")
                                        ) {
                                            Text(
                                                text = starter,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InkPrimary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = taskPromptInput,
                                    onValueChange = onTaskPromptChange,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("agent_task_input"),
                                    placeholder = { Text("e.g., Help me write Python scripts and never hit rate limits") },
                                    minLines = 2,
                                    maxLines = 4,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = VoltPrimary,
                                        unfocusedBorderColor = CarbonHairline,
                                        focusedContainerColor = CarbonBg,
                                        unfocusedContainerColor = CarbonBg,
                                        cursorColor = VoltPrimary
                                    )
                                )

                                Button(
                                    onClick = { onRunTaskGroupBuilder(taskPromptInput) },
                                    enabled = hasGatewayModels && !isThinking && taskPromptInput.isNotBlank(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("agent_build_group_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VoltPrimary,
                                        contentColor = VoltInk
                                    )
                                ) {
                                    if (isThinking) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = VoltInk
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Asking Magpie AI...", fontWeight = FontWeight.Bold)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = "Build AI group",
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Suggest Model Group", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        if (taskSuggestedGroup != null) {
                            item {
                                SuggestedGroupRecommendationCard(
                                    suggestion = taskSuggestedGroup,
                                    onSaveDirectly = { onApplySuggestedGroupDirect(taskSuggestedGroup) },
                                    onCustomize = { onCustomizeSuggestedGroup(taskSuggestedGroup) }
                                )
                            }
                        }
                    }

                    AgentSheetTab.SMART_INSIGHTS -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Smart Suggestions for Your Setup",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = InkPrimary
                                )
                                OutlinedButton(
                                    onClick = onRefreshSmartSuggestions,
                                    enabled = hasGatewayModels && !isThinking,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.6f)),
                                    modifier = Modifier.testTag("agent_refresh_suggestions_button")
                                ) {
                                    if (isThinking) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = VoltPrimary
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Analyze setup",
                                            tint = VoltPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (smartSuggestions.isEmpty()) "Analyze Now" else "Refresh",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VoltPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (smartSuggestions.isEmpty() && !isThinking) {
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = CarbonBg,
                                    border = BorderStroke(1.dp, CarbonHairline)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Ready to Inspect Your Gateway",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = InkPrimary
                                        )
                                        Text(
                                            text = "Tap 'Analyze Now' and Magpie AI will review your live models, health checks, and benchmark results to suggest backup groups and comparisons in plain English.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                    }
                                }
                            }
                        } else {
                            items(smartSuggestions, key = { it.id }) { item ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("smart_suggestion_card_${item.id}"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = CarbonBg,
                                    border = BorderStroke(1.dp, CarbonHairline)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Lightbulb,
                                                contentDescription = "Suggestion",
                                                tint = VoltPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = InkPrimary
                                            )
                                        }

                                        Text(
                                            text = item.plainEnglishSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )

                                        if (item.suggestedGroup != null) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                TelemetryPill(
                                                    text = item.suggestedGroup.groupId,
                                                    textColor = SignalSky,
                                                    backgroundColor = SignalSkyContainer
                                                )
                                                TelemetryPill(
                                                    text = "Mode: ${item.suggestedGroup.mode.cliName}",
                                                    textColor = SignalMint,
                                                    backgroundColor = SignalMintContainer
                                                )
                                            }
                                        }

                                        Button(
                                            onClick = { onExecuteSmartSuggestion(item) },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = VoltContainer,
                                                contentColor = VoltPrimary
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp)
                                        ) {
                                            Text(
                                                text = item.actionLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AgentSheetTab.ASK_CHAT -> {
                        item {
                            PlainEnglishMetricsReferenceCard(
                                expanded = metricsGuideExpanded,
                                onToggle = { metricsGuideExpanded = !metricsGuideExpanded }
                            )
                        }

                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Quick Prompts (Routing & Metrics)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (chatMessages.isNotEmpty()) {
                                        Surface(
                                            onClick = onClearChat,
                                            shape = RoundedCornerShape(8.dp),
                                            color = CarbonSurfaceRaised,
                                            border = BorderStroke(1.dp, CarbonHairline),
                                            modifier = Modifier.testTag("agent_clear_chat_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "Clear chat",
                                                    tint = InkSecondary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "Clear",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = InkSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BeginnerStarterQuestions.forEach { q ->
                                        Surface(
                                            onClick = {
                                                if (hasGatewayModels && !isThinking) {
                                                    onSendChatQuestion(q)
                                                }
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (hasGatewayModels) CarbonSurfaceRaised else CarbonBg,
                                            border = BorderStroke(
                                                1.dp,
                                                if (hasGatewayModels) CarbonHairlineStrong else CarbonHairline
                                            ),
                                            modifier = Modifier.testTag("agent_starter_q_${q.take(12).lowercase().replace(" ", "_")}")
                                        ) {
                                            Text(
                                                text = q,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (hasGatewayModels) InkPrimary else InkMuted,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        items(chatMessages, key = { it.id }) { message ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (message.isUser) VoltContainer else CarbonBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (message.isUser) VoltPrimary.copy(alpha = 0.4f) else CarbonHairline
                                    ),
                                    modifier = Modifier.fillMaxWidth(0.92f)
                                ) {
                                    Text(
                                        text = message.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (message.isUser) VoltPrimary else InkPrimary,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }

                                if (message.suggestedGroup != null) {
                                    SuggestedGroupRecommendationCard(
                                        suggestion = message.suggestedGroup,
                                        onSaveDirectly = { onApplySuggestedGroupDirect(message.suggestedGroup) },
                                        onCustomize = { onCustomizeSuggestedGroup(message.suggestedGroup) }
                                    )
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = chatInput,
                                    onValueChange = { chatInput = it },
                                    enabled = hasGatewayModels,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("agent_chat_input"),
                                    placeholder = {
                                        Text(
                                            if (hasGatewayModels) "Ask about routing groups or benchmark metrics..."
                                            else "Connect your Magpie gateway to chat..."
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = VoltPrimary,
                                        unfocusedBorderColor = CarbonHairline,
                                        focusedContainerColor = CarbonBg,
                                        unfocusedContainerColor = CarbonBg,
                                        cursorColor = VoltPrimary
                                    )
                                )
                                Button(
                                    onClick = {
                                        val q = chatInput.trim()
                                        if (q.isNotEmpty() && !isThinking && hasGatewayModels) {
                                            chatInput = ""
                                            onSendChatQuestion(q)
                                        }
                                    },
                                    enabled = hasGatewayModels && !isThinking && chatInput.isNotBlank(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VoltPrimary,
                                        contentColor = VoltInk
                                    ),
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("agent_chat_send_button")
                                ) {
                                    if (isThinking) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = VoltInk
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "Send question",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
        }
}

@Composable
private fun PlainEnglishMetricsReferenceCard(
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("plain_english_metrics_guide_card"),
        shape = RoundedCornerShape(14.dp),
        color = CarbonBg,
        border = BorderStroke(1.dp, CarbonHairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = "Plain-English Metrics Guide",
                        tint = SignalSky,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Plain-English Metrics & Routing Guide",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Toggle metrics guide",
                    tint = InkSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider(color = CarbonHairline, thickness = 1.dp)
                    MetricGuideBullet(
                        label = "TTFT (Start Time)",
                        explanation = "Milliseconds before the first word appears. Lower means the AI feels instant."
                    )
                    MetricGuideBullet(
                        label = "TPS (Typing Speed)",
                        explanation = "Tokens generated per second. Higher means long code or essays finish faster."
                    )
                    MetricGuideBullet(
                        label = "Composite Score",
                        explanation = "Overall 1-99 grade combining start speed (40%), typing speed (35%), and uptime reliability (25%)."
                    )
                    MetricGuideBullet(
                        label = "Routing Modes",
                        explanation = "smart = soonest-resetting quota; order = strict failover sequence; rotate = even round-robin; usage = least-used first; pace = steady weekly pacing."
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricGuideBullet(
    label: String,
    explanation: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = VoltPrimary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = explanation,
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuggestedGroupRecommendationCard(
    suggestion: AiSuggestedGroup,
    onSaveDirectly: () -> Unit,
    onCustomize: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_suggested_group_card"),
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Hub,
                        contentDescription = "AI Suggested Group",
                        tint = VoltPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = suggestion.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary
                        )
                        Text(
                            text = suggestion.groupId,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = SignalSky
                        )
                    }
                }
                TelemetryPill(
                    text = suggestion.mode.cliName.uppercase(),
                    textColor = SignalViolet,
                    backgroundColor = SignalVioletContainer
                )
            }

            Text(
                text = suggestion.plainEnglishWhy,
                style = MaterialTheme.typography.bodySmall,
                color = InkPrimary
            )

            Surface(
                color = CarbonBg,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CarbonHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "How '${suggestion.mode.title}' works: ${suggestion.routingModeExplanation}",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary,
                    modifier = Modifier.padding(10.dp)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                suggestion.members.forEachIndexed { idx, m ->
                    Surface(
                        color = CarbonSurfaceRaised,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CarbonHairline)
                    ) {
                        Text(
                            text = "0${idx + 1} $m",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = InkPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = CarbonHairline, thickness = 1.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSaveDirectly,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("ai_apply_group_direct_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VoltPrimary,
                        contentColor = VoltInk
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Save pool now",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Save Pool Now", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onCustomize,
                    modifier = Modifier
                        .height(46.dp)
                        .testTag("ai_customize_group_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CarbonHairlineStrong)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Customize group",
                        tint = InkPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Edit", color = InkPrimary)
                }
            }
        }
    }
}

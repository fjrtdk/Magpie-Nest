package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AiBenchVerdict
import com.example.data.AiSuggestedGroup
import com.example.data.BenchModelSortMode
import com.example.data.BenchmarkLayoutMode
import com.example.data.BenchmarkPreset
import com.example.data.GatewayProtocol
import com.example.data.LiveStreamState
import com.example.data.MagpieModelItem
import com.example.data.ProtocolProbeResult
import com.example.ui.theme.CarbonBg
import com.example.ui.theme.CarbonHairline
import com.example.ui.theme.CarbonHairlineStrong
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonSurfaceRaised
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberContainer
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
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private enum class BenchSectionTab(val label: String) {
    SIDE_BY_SIDE("1v1 Compare"),
    MULTI_STACK("Multi Race"),
    PROTOCOL_LAB("4-API Lab")
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LiveBenchmarkScreen(
    allModels: List<MagpieModelItem>,
    totalActiveModelsCount: Int,
    providers: List<String>,
    selectedProvider: String,
    selectedSortMode: BenchModelSortMode,
    searchQuery: String,
    layoutMode: BenchmarkLayoutMode,
    sideBySideModelA: String,
    sideBySideModelB: String,
    selectedModels: Set<String>,
    selectedPreset: BenchmarkPreset,
    promptText: String,
    isRacing: Boolean,
    liveStreams: Map<String, LiveStreamState>,
    onSearchChange: (String) -> Unit,
    onSelectProvider: (String) -> Unit,
    onSelectSortMode: (BenchModelSortMode) -> Unit,
    onSelectLayoutMode: (BenchmarkLayoutMode) -> Unit,
    onSelectModelA: (String) -> Unit,
    onSelectModelB: (String) -> Unit,
    onSwapModels: () -> Unit,
    onToggleModel: (String) -> Unit,
    onSelectPreset: (BenchmarkPreset) -> Unit,
    onPromptChange: (String) -> Unit,
    onStartRace: () -> Unit,
    onStopRace: () -> Unit,
    onOpenServerSettings: () -> Unit,
    isAiBenchLoading: Boolean,
    aiBenchVerdict: AiBenchVerdict?,
    aiBenchSetupMessage: String?,
    aiBenchError: String?,
    onAiRecommendBenchSetup: (String) -> Unit,
    onAiExplainBenchResults: () -> Unit,
    onApplyAiGroupDirect: (AiSuggestedGroup) -> Unit,
    onOpenAiAgent: () -> Unit,
    protocolResults: Map<GatewayProtocol, ProtocolProbeResult> = emptyMap(),
    probingProtocols: Set<GatewayProtocol> = emptySet(),
    onProbeSingleProtocol: (GatewayProtocol) -> Unit = {},
    onProbeAllProtocols: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var promptDrawerExpanded by remember { mutableStateOf(false) }
    var presetsAccordionExpanded by remember { mutableStateOf(false) }
    var showProtocolLab by remember { mutableStateOf(false) }
    var filtersExpanded by remember { mutableStateOf(false) }
    var showMultiPickerSheet by remember { mutableStateOf(false) }

    LaunchedEffect(isRacing) {
        if (isRacing) {
            presetsAccordionExpanded = false
            promptDrawerExpanded = false
            filtersExpanded = false
        }
    }

    val activeSection = when {
        showProtocolLab -> BenchSectionTab.PROTOCOL_LAB
        layoutMode == BenchmarkLayoutMode.SIDE_BY_SIDE -> BenchSectionTab.SIDE_BY_SIDE
        else -> BenchSectionTab.MULTI_STACK
    }

    val activeStreamList = remember(selectedModels, liveStreams) {
        selectedModels.map { modelId ->
            liveStreams[modelId] ?: LiveStreamState(modelId = modelId)
        }
    }

    val streamA = liveStreams[sideBySideModelA] ?: LiveStreamState(modelId = sideBySideModelA)
    val streamB = liveStreams[sideBySideModelB] ?: LiveStreamState(modelId = sideBySideModelB)
    val canLaunch = if (layoutMode == BenchmarkLayoutMode.SIDE_BY_SIDE) {
        sideBySideModelA.isNotBlank() && sideBySideModelB.isNotBlank()
    } else {
        selectedModels.isNotEmpty()
    }
    val hasCompletedStreams = remember(liveStreams, isRacing) {
        !isRacing && liveStreams.values.any { it.isCompleted || it.ttftMs != null || it.errorMessage != null }
    }
    val activeFilterCount = remember(selectedProvider, selectedSortMode, searchQuery) {
        var count = 0
        if (searchQuery.isNotBlank()) count++
        if (!selectedProvider.equals("ALL", ignoreCase = true)) count++
        if (selectedSortMode != BenchModelSortMode.NAME_ASC) count++
        count
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Pinned 3-way Section Switcher: 1v1 Compare | Multi Race | 4-API Lab
        StudioSegmentedControl(
            options = BenchSectionTab.entries,
            selectedOption = activeSection,
            labelProvider = { it.label },
            onSelect = { tab ->
                when (tab) {
                    BenchSectionTab.SIDE_BY_SIDE -> {
                        showProtocolLab = false
                        onSelectLayoutMode(BenchmarkLayoutMode.SIDE_BY_SIDE)
                    }
                    BenchSectionTab.MULTI_STACK -> {
                        showProtocolLab = false
                        onSelectLayoutMode(BenchmarkLayoutMode.MULTI_STACK)
                    }
                    BenchSectionTab.PROTOCOL_LAB -> {
                        showProtocolLab = true
                    }
                }
            },
            testTagPrefix = "bench_layout_mode",
            modifier = Modifier.padding(top = 4.dp)
        )

        if (totalActiveModelsCount == 0) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("live_benchmark_list"),
                contentPadding = PaddingValues(top = 2.dp, bottom = 104.dp)
            ) {
                item {
                    BenchEmptyCatalogCard(onConfigureNode = onOpenServerSettings)
                }
            }
        } else {
            Crossfade(
                targetState = activeSection,
                animationSpec = tween(180),
                label = "bench_section_crossfade",
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { section ->
                when (section) {
                    BenchSectionTab.PROTOCOL_LAB -> {
                        val targetProtocolModel = sideBySideModelA.ifBlank {
                            selectedModels.firstOrNull().orEmpty()
                        }.ifBlank {
                            allModels.firstOrNull()?.id.orEmpty()
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("bench_protocol_lab_list"),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 104.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item(key = "protocol_target_model_bar") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = CarbonSurface,
                                    border = BorderStroke(1.dp, CarbonHairline)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "TARGET MODEL",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkMuted,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        ContenderSelectorSlot(
                                            badge = "M",
                                            selectedModelId = targetProtocolModel,
                                            allModelIds = allModels.map { it.id },
                                            accent = SignalSky,
                                            badgeBg = SignalSkyContainer,
                                            onSelect = onSelectModelA,
                                            testTag = "protocol_target_model_selector",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            item(key = "protocol_matrix_card") {
                                ProtocolMatrixPanel(
                                    targetModelId = targetProtocolModel,
                                    results = protocolResults,
                                    probingProtocols = probingProtocols,
                                    onProbeSingle = onProbeSingleProtocol,
                                    onProbeAll = onProbeAllProtocols,
                                    initiallyExpanded = true
                                )
                            }
                        }
                    }

                    BenchSectionTab.SIDE_BY_SIDE, BenchSectionTab.MULTI_STACK -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("live_benchmark_list"),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 104.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // 1. Compact Contender Selector + Preset Strip + Launch CTA (immediately above the fold!)
                            item(key = "bench_control_deck") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = CarbonSurface,
                                    border = BorderStroke(1.dp, CarbonHairline)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(13.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (layoutMode == BenchmarkLayoutMode.SIDE_BY_SIDE) {
                                            SideBySideMatchupBar(
                                                allModels = allModels,
                                                modelA = sideBySideModelA,
                                                modelB = sideBySideModelB,
                                                onSelectA = onSelectModelA,
                                                onSelectB = onSelectModelB,
                                                onSwap = onSwapModels
                                            )
                                        } else {
                                            // Compact single-row horizontal selector + searchable multi-picker sheet
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "RACING TARGETS (${selectedModels.size})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = InkMuted,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Surface(
                                                        onClick = { showMultiPickerSheet = true },
                                                        shape = RoundedCornerShape(9.dp),
                                                        color = VoltContainer,
                                                        border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.55f)),
                                                        modifier = Modifier.testTag("open_multi_model_picker_button")
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Tune,
                                                                contentDescription = "Pick models",
                                                                tint = VoltPrimary,
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                            Text(
                                                                text = "Pick Models (${allModels.size})",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = VoltPrimary,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                }

                                                val orderedBenchModels = remember(allModels, selectedModels) {
                                                    allModels.sortedByDescending { selectedModels.contains(it.id) }
                                                }
                                                LazyRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.testTag("bench_multi_horizontal_chips")
                                                ) {
                                                    items(orderedBenchModels, key = { it.id }) { model ->
                                                        val isSelected = selectedModels.contains(model.id)
                                                        Surface(
                                                            onClick = { onToggleModel(model.id) },
                                                            shape = RoundedCornerShape(10.dp),
                                                            color = if (isSelected) VoltContainer else CarbonSurfaceRaised,
                                                            border = BorderStroke(
                                                                1.dp,
                                                                if (isSelected) VoltPrimary else CarbonHairline
                                                            ),
                                                            modifier = Modifier.testTag("bench_model_chip_${model.id}")
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                            ) {
                                                                if (isSelected) {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Check,
                                                                        contentDescription = "Selected",
                                                                        tint = VoltPrimary,
                                                                        modifier = Modifier.size(13.dp)
                                                                    )
                                                                }
                                                                Text(
                                                                    text = model.id.substringAfter("/"),
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    color = if (isSelected) VoltPrimary else InkSecondary,
                                                                    maxLines = 1
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Collapsible Prompt & Presets Accordion + Compact Filter Toggle Row
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                onClick = {
                                                    val next = !(presetsAccordionExpanded || promptDrawerExpanded)
                                                    presetsAccordionExpanded = next
                                                    if (!next) promptDrawerExpanded = false
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = CarbonSurfaceRaised,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (presetsAccordionExpanded || promptDrawerExpanded) {
                                                        SignalMint.copy(alpha = 0.55f)
                                                    } else CarbonHairline
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("toggle_prompt_drawer_button")
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        modifier = Modifier.weight(1f),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.EditNote,
                                                            contentDescription = "Prompt & presets",
                                                            tint = SignalMint,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = "Preset: ${selectedPreset.title}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = SignalMint,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = promptText.ifBlank { "Tap to pick preset or edit prompt..." },
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (promptText.isBlank()) InkMuted else InkSecondary,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                    Icon(
                                                        imageVector = if (presetsAccordionExpanded || promptDrawerExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                        contentDescription = "Toggle presets and prompt",
                                                        tint = InkSecondary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }

                                            Surface(
                                                onClick = { filtersExpanded = !filtersExpanded },
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (filtersExpanded || activeFilterCount > 0) VoltContainer else CarbonSurfaceRaised,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (filtersExpanded || activeFilterCount > 0) VoltPrimary.copy(alpha = 0.6f) else CarbonHairline
                                                ),
                                                modifier = Modifier.testTag("bench_toggle_filters_button")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Search,
                                                        contentDescription = "Filter models",
                                                        tint = if (filtersExpanded || activeFilterCount > 0) VoltPrimary else InkSecondary,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = if (activeFilterCount > 0) "Filter ($activeFilterCount)" else "Filter",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (filtersExpanded || activeFilterCount > 0) VoltPrimary else InkPrimary,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }

                                        AnimatedVisibility(
                                            visible = presetsAccordionExpanded || promptDrawerExpanded,
                                            enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                                            exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                LazyRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.testTag("benchmark_preset_row")
                                                ) {
                                                    items(BenchmarkPreset.entries) { preset ->
                                                        val selected = preset == selectedPreset
                                                        Surface(
                                                            onClick = {
                                                                onSelectPreset(preset)
                                                                if (preset == BenchmarkPreset.CUSTOM) {
                                                                    promptDrawerExpanded = true
                                                                }
                                                            },
                                                            shape = RoundedCornerShape(10.dp),
                                                            color = if (selected) SignalMintContainer else CarbonBg,
                                                            border = BorderStroke(
                                                                1.dp,
                                                                if (selected) SignalMint else CarbonHairline
                                                            ),
                                                            modifier = Modifier.testTag("preset_chip_${preset.name.lowercase()}")
                                                        ) {
                                                            Column(
                                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                                                verticalArrangement = Arrangement.spacedBy(1.dp)
                                                            ) {
                                                                Text(
                                                                    text = preset.title,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = if (selected) SignalMint else InkPrimary,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                                Text(
                                                                    text = preset.badge,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = if (selected) SignalMint.copy(alpha = 0.8f) else InkMuted
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                OutlinedTextField(
                                                    value = promptText,
                                                    onValueChange = onPromptChange,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("benchmark_prompt_input"),
                                                    placeholder = { Text("Enter custom prompt for simultaneous SSE test...") },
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
                                            }
                                        }

                                        AnimatedVisibility(visible = filtersExpanded) {
                                            BenchInlineFilterDrawer(
                                                searchQuery = searchQuery,
                                                providers = providers,
                                                selectedProvider = selectedProvider,
                                                selectedSortMode = selectedSortMode,
                                                totalActiveModelsCount = totalActiveModelsCount,
                                                onSearchChange = onSearchChange,
                                                onSelectProvider = onSelectProvider,
                                                onSelectSortMode = onSelectSortMode
                                            )
                                        }

                                        // High-Contrast Primary Launch / Abort Button
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = onStartRace,
                                                enabled = !isRacing && promptText.isNotBlank() && canLaunch,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(46.dp)
                                                    .testTag("start_benchmark_race_button"),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = VoltPrimary,
                                                    contentColor = VoltInk,
                                                    disabledContainerColor = VoltContainer,
                                                    disabledContentColor = VoltPrimary.copy(alpha = 0.6f)
                                                )
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = "Launch Comparison",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = when {
                                                        isRacing -> "STREAMING LIVE..."
                                                        layoutMode == BenchmarkLayoutMode.SIDE_BY_SIDE -> "COMPARE A vs B LIVE"
                                                        else -> "RACE ${selectedModels.size} MODELS"
                                                    },
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }

                                            if (isRacing) {
                                                OutlinedButton(
                                                    onClick = onStopRace,
                                                    modifier = Modifier
                                                        .height(46.dp)
                                                        .testTag("stop_benchmark_race_button"),
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(1.dp, SignalCoral),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SignalCoral)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Stop,
                                                        contentDescription = "Abort",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("STOP", style = MaterialTheme.typography.labelLarge)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 2. Live Arena Output Section (immediately visible below launch deck!)
                            if (layoutMode == BenchmarkLayoutMode.SIDE_BY_SIDE) {
                                item(key = "tug_of_war_delta") {
                                    TugOfWarDeltaStrip(
                                        streamA = streamA,
                                        streamB = streamB
                                    )
                                }

                                item(key = "split_arena_panes") {
                                    SplitArenaTerminalPanes(
                                        streamA = streamA,
                                        streamB = streamB
                                    )
                                }
                            } else {
                                items(activeStreamList, key = { it.modelId }) { streamState ->
                                    MultiStackStreamCard(stream = streamState)
                                }
                            }

                            // 3. Plain-English AI Benchmark Explainer & Verdict Card
                            if (hasCompletedStreams || aiBenchVerdict != null) {
                                item(key = "bench_ai_verdict") {
                                    BenchAiResultsExplainerSection(
                                        isLoading = isAiBenchLoading,
                                        verdict = aiBenchVerdict,
                                        errorMessage = aiBenchError,
                                        onExplainResults = onAiExplainBenchResults,
                                        onApplySuggestedGroup = onApplyAiGroupDirect
                                    )
                                }
                            }

                            // 4. Compact Collapsible Magpie AI Bench Picker (tucked below arena so arena stays top-of-screen)
                            item(key = "bench_ai_helper") {
                                BenchAiSetupAssistantCard(
                                    isLoading = isAiBenchLoading,
                                    setupMessage = aiBenchSetupMessage,
                                    errorMessage = aiBenchError,
                                    onRecommendSetup = onAiRecommendBenchSetup,
                                    onOpenFullAgent = onOpenAiAgent
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMultiPickerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMultiPickerSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CarbonSurface,
            contentColor = InkPrimary
        ) {
            MultiModelPickerSheetContent(
                allModels = allModels,
                selectedModels = selectedModels,
                searchQuery = searchQuery,
                providers = providers,
                selectedProvider = selectedProvider,
                selectedSortMode = selectedSortMode,
                totalActiveModelsCount = totalActiveModelsCount,
                onSearchChange = onSearchChange,
                onSelectProvider = onSelectProvider,
                onSelectSortMode = onSelectSortMode,
                onToggleModel = onToggleModel,
                onDone = { showMultiPickerSheet = false }
            )
        }
    }
}

@Composable
private fun BenchInlineFilterDrawer(
    searchQuery: String,
    providers: List<String>,
    selectedProvider: String,
    selectedSortMode: BenchModelSortMode,
    totalActiveModelsCount: Int,
    onSearchChange: (String) -> Unit,
    onSelectProvider: (String) -> Unit,
    onSelectSortMode: (BenchModelSortMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .testTag("bench_search_input"),
            color = CarbonBg,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, CarbonHairline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Filter benchmark models",
                    tint = InkMuted,
                    modifier = Modifier.size(15.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search models...",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            color = InkPrimary,
                            fontFamily = MonoFontFamily
                        ),
                        cursorBrush = SolidColor(VoltPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchChange("") },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear filter",
                            tint = InkSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.testTag("bench_provider_filter_row")
        ) {
            items(providers) { provider ->
                val isSelected = provider.equals(selectedProvider, ignoreCase = true)
                Surface(
                    onClick = { onSelectProvider(provider) },
                    shape = RoundedCornerShape(9.dp),
                    color = if (isSelected) VoltPrimary else CarbonBg,
                    border = BorderStroke(1.dp, if (isSelected) VoltPrimary else CarbonHairline),
                    modifier = Modifier.testTag("bench_provider_chip_${provider.lowercase()}")
                ) {
                    Text(
                        text = if (provider == "ALL") "All ($totalActiveModelsCount)" else provider.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) VoltInk else InkSecondary,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.testTag("bench_sort_row")
        ) {
            items(BenchModelSortMode.entries) { sort ->
                val isSelected = sort == selectedSortMode
                Surface(
                    onClick = { onSelectSortMode(sort) },
                    shape = RoundedCornerShape(9.dp),
                    color = if (isSelected) VoltContainer else CarbonBg,
                    border = BorderStroke(1.dp, if (isSelected) VoltPrimary else CarbonHairline),
                    modifier = Modifier.testTag("bench_sort_chip_${sort.name.lowercase()}")
                ) {
                    Text(
                        text = "Sort: ${sort.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) VoltPrimary else InkSecondary,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MultiModelPickerSheetContent(
    allModels: List<MagpieModelItem>,
    selectedModels: Set<String>,
    searchQuery: String,
    providers: List<String>,
    selectedProvider: String,
    selectedSortMode: BenchModelSortMode,
    totalActiveModelsCount: Int,
    onSearchChange: (String) -> Unit,
    onSelectProvider: (String) -> Unit,
    onSelectSortMode: (BenchModelSortMode) -> Unit,
    onToggleModel: (String) -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Pick Race Models",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
                Text(
                    text = "${selectedModels.size} selected • ${allModels.size} matching",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary
                )
            }
            IconButton(onClick = onDone) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close model picker",
                    tint = InkSecondary
                )
            }
        }

        BenchInlineFilterDrawer(
            searchQuery = searchQuery,
            providers = providers,
            selectedProvider = selectedProvider,
            selectedSortMode = selectedSortMode,
            totalActiveModelsCount = totalActiveModelsCount,
            onSearchChange = onSearchChange,
            onSelectProvider = onSelectProvider,
            onSelectSortMode = onSelectSortMode
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 340.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(allModels, key = { it.id }) { model ->
                val isSelected = selectedModels.contains(model.id)
                Surface(
                    onClick = { onToggleModel(model.id) },
                    shape = RoundedCornerShape(11.dp),
                    color = if (isSelected) VoltContainer else CarbonBg,
                    border = BorderStroke(1.dp, if (isSelected) VoltPrimary else CarbonHairline),
                    modifier = Modifier.fillMaxWidth()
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
                                text = model.id,
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                color = if (isSelected) VoltPrimary else InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = model.provider.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = VoltPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = onDone,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = VoltPrimary,
                contentColor = VoltInk
            )
        ) {
            Text(
                text = "Done (${selectedModels.size} Selected)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private val BenchQuickGoals = listOf(
    "Coding & debugging",
    "Everyday writing & email",
    "Fast Q&A chat",
    "Deep analysis"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BenchAiSetupAssistantCard(
    isLoading: Boolean,
    setupMessage: String?,
    errorMessage: String?,
    onRecommendSetup: (String) -> Unit,
    onOpenFullAgent: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var customGoal by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bench_ai_helper_card"),
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = VoltContainer
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Magpie AI Bench Helper",
                            tint = VoltPrimary,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(16.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Not sure what to test? Let Magpie AI pick",
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary
                        )
                        Text(
                            text = "Auto-selects 2 models & a tailored test prompt for your task",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Toggle AI Bench Helper",
                    tint = VoltPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (!setupMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SignalMintContainer,
                    border = BorderStroke(1.dp, SignalMint.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = setupMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = SignalMint,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BenchQuickGoals.forEach { goal ->
                            Surface(
                                onClick = {
                                    customGoal = goal
                                    onRecommendSetup(goal)
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = CarbonSurfaceRaised,
                                border = BorderStroke(1.dp, CarbonHairline),
                                modifier = Modifier.testTag("bench_ai_goal_${goal.take(8).lowercase().replace(" ", "_")}")
                            ) {
                                Text(
                                    text = goal,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customGoal,
                            onValueChange = { customGoal = it },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bench_ai_goal_input"),
                            placeholder = { Text("Describe your task...") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = VoltPrimary,
                                unfocusedBorderColor = CarbonHairline,
                                focusedContainerColor = CarbonBg,
                                unfocusedContainerColor = CarbonBg,
                                cursorColor = VoltPrimary
                            )
                        )
                        Button(
                            onClick = { onRecommendSetup(customGoal.ifBlank { "everyday productivity" }) },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VoltPrimary,
                                contentColor = VoltInk
                            ),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("bench_ai_pick_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp,
                                    color = VoltInk
                                )
                            } else {
                                Text("Pick", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = SignalCoral
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Surface(
                            onClick = onOpenFullAgent,
                            shape = RoundedCornerShape(8.dp),
                            color = CarbonSurfaceRaised,
                            border = BorderStroke(1.dp, CarbonHairline)
                        ) {
                            Text(
                                text = "Open Full Magpie AI Guide",
                                style = MaterialTheme.typography.labelSmall,
                                color = VoltPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BenchAiResultsExplainerSection(
    isLoading: Boolean,
    verdict: AiBenchVerdict?,
    errorMessage: String?,
    onExplainResults: () -> Unit,
    onApplySuggestedGroup: (AiSuggestedGroup) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
            onClick = onExplainResults,
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("bench_explain_results_ai_button"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.7f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = VoltContainer.copy(alpha = 0.55f),
                contentColor = VoltPrimary
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = VoltPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Magpie AI is analyzing results...",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "Explain benchmark results",
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = if (verdict == null) "Explain Results in Plain English" else "Re-Analyze Results with AI",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (!errorMessage.isNullOrBlank() && verdict == null) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.labelSmall,
                color = SignalCoral
            )
        }

        if (verdict != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bench_ai_verdict_card"),
                shape = RoundedCornerShape(18.dp),
                color = CarbonSurface,
                border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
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
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "AI Verdict",
                                tint = VoltPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = verdict.headline,
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPrimary
                            )
                        }
                        if (!verdict.winnerModelId.isNullOrBlank()) {
                            TelemetryPill(
                                text = "Winner: ${verdict.winnerModelId.substringAfter("/")}",
                                textColor = SignalMint,
                                backgroundColor = SignalMintContainer
                            )
                        }
                    }

                    Text(
                        text = verdict.plainEnglishSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPrimary
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CarbonBg,
                        border = BorderStroke(1.dp, CarbonHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "SPEED TRANSLATED (NO JARGON)",
                                style = MaterialTheme.typography.labelSmall,
                                color = SignalSky,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = verdict.speedExplanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }

                    Text(
                        text = "Tip: ${verdict.recommendation}",
                        style = MaterialTheme.typography.bodySmall,
                        color = VoltPrimary
                    )

                    if (verdict.suggestedGroup != null) {
                        val group = verdict.suggestedGroup
                        HorizontalDivider(color = CarbonHairline, thickness = 1.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Hub,
                                    contentDescription = "Recommended backup pool",
                                    tint = SignalSky,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Suggested Pool: ${group.groupId}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = group.plainEnglishWhy,
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary
                            )
                            Button(
                                onClick = { onApplySuggestedGroup(group) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VoltPrimary,
                                    contentColor = VoltInk
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("bench_save_ai_winner_pool_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Save winner pool",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Save ${group.groupId} Backup Pool",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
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
private fun BenchEmptyCatalogCard(
    onConfigureNode: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bench_empty_catalog_card"),
        shape = RoundedCornerShape(20.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, CarbonHairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = VoltContainer
                ) {
                    Icon(
                        imageVector = Icons.Default.Dns,
                        contentDescription = "Gateway required",
                        tint = VoltPrimary,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "Connect Gateway to Benchmark",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary
                    )
                    Text(
                        text = "SSE streaming requires live /v1/models",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
            }

            Text(
                text = "Configure your Magpie server profile to load available models and routing groups for side-by-side 1v1 or multi-model SSE benchmarks.",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )

            Button(
                onClick = onConfigureNode,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("bench_empty_configure_node_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VoltPrimary,
                    contentColor = VoltInk
                )
            ) {
                Text(
                    text = "Configure Gateway Node",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SideBySideMatchupBar(
    allModels: List<MagpieModelItem>,
    modelA: String,
    modelB: String,
    onSelectA: (String) -> Unit,
    onSelectB: (String) -> Unit,
    onSwap: () -> Unit
) {
    val modelIds = remember(allModels) { allModels.map { it.id } }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("side_by_side_selector_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ContenderSelectorSlot(
            badge = "A",
            selectedModelId = modelA,
            allModelIds = modelIds,
            accent = VoltPrimary,
            badgeBg = VoltContainer,
            onSelect = onSelectA,
            testTag = "select_contender_a_button",
            modifier = Modifier.weight(1f)
        )

        Surface(
            onClick = onSwap,
            shape = CircleShape,
            color = CarbonSurfaceRaised,
            border = BorderStroke(1.dp, CarbonHairlineStrong),
            modifier = Modifier
                .size(38.dp)
                .testTag("swap_side_by_side_models_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = "Swap models",
                    tint = InkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        ContenderSelectorSlot(
            badge = "B",
            selectedModelId = modelB,
            allModelIds = modelIds,
            accent = SignalAmber,
            badgeBg = SignalAmberContainer,
            onSelect = onSelectB,
            testTag = "select_contender_b_button",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ContenderSelectorSlot(
    badge: String,
    selectedModelId: String,
    allModelIds: List<String>,
    accent: Color,
    badgeBg: Color,
    onSelect: (String) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(12.dp),
            color = CarbonSurfaceRaised,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = selectedModelId.ifBlank { "Select model..." }.substringAfter("/"),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selectedModelId.isBlank()) InkMuted else InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Pick model",
                    tint = InkSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(CarbonSurfaceRaised)
        ) {
            allModelIds.forEach { id ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = id,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (id == selectedModelId) accent else InkPrimary,
                            fontWeight = if (id == selectedModelId) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        onSelect(id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun TugOfWarDeltaStrip(
    streamA: LiveStreamState,
    streamB: LiveStreamState
) {
    val ttftA = streamA.ttftMs
    val ttftB = streamB.ttftMs
    val tpsA = streamA.currentTps
    val tpsB = streamB.currentTps

    val ttftHeadline = when {
        ttftA != null && ttftB != null -> {
            val diff = abs(ttftA - ttftB)
            when {
                ttftA < ttftB -> {
                    val ratio = ((ttftB.toDouble() / max(1L, ttftA)) * 100.0).roundToInt() / 100.0
                    "A leads TTFT by ${diff}ms (${ratio}x)"
                }
                ttftB < ttftA -> {
                    val ratio = ((ttftA.toDouble() / max(1L, ttftB)) * 100.0).roundToInt() / 100.0
                    "B leads TTFT by ${diff}ms (${ratio}x)"
                }
                else -> "Equal TTFT (${ttftA}ms)"
            }
        }
        streamA.isRunning || streamB.isRunning -> "Measuring live SSE telemetry delta..."
        else -> "Simultaneous 1v1 SSE Benchmark Arena"
    }

    val tpsHeadline = when {
        tpsA > 0.0 && tpsB > 0.0 -> {
            val diff = ((abs(tpsA - tpsB)) * 10.0).roundToInt() / 10.0
            when {
                tpsA > tpsB -> "A +$diff tok/s"
                tpsB > tpsA -> "B +$diff tok/s"
                else -> "Equal TPS"
            }
        }
        else -> "Idle"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("side_by_side_delta_card"),
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, CarbonHairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ttftHeadline,
                    style = MaterialTheme.typography.labelMedium,
                    color = InkPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                TelemetryPill(
                    text = tpsHeadline,
                    textColor = if (tpsA >= tpsB && tpsA > 0) VoltPrimary else SignalAmber,
                    backgroundColor = CarbonSurfaceRaised
                )
            }

            // Dual Tug-of-War Bar (Volt A vs Amber B)
            val shareA = if (ttftA != null && ttftB != null && (ttftA + ttftB) > 0) {
                (ttftB.toFloat() / (ttftA + ttftB).toFloat()).coerceIn(0.18f, 0.82f)
            } else 0.5f

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            ) {
                Box(
                    modifier = Modifier
                        .weight(shareA)
                        .fillMaxHeight()
                        .background(VoltPrimary)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Box(
                    modifier = Modifier
                        .weight(1f - shareA)
                        .fillMaxHeight()
                        .background(SignalAmber)
                )
            }
        }
    }
}

@Composable
private fun SplitArenaTerminalPanes(
    streamA: LiveStreamState,
    streamB: LiveStreamState
) {
    var sharedReasoningExpanded by remember { mutableStateOf(false) }

    val aWonTtft = streamA.ttftMs != null && streamB.ttftMs != null && streamA.ttftMs <= streamB.ttftMs
    val bWonTtft = streamA.ttftMs != null && streamB.ttftMs != null && streamB.ttftMs < streamA.ttftMs

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("side_by_side_comparison_panes"),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        ArenaTerminalColumn(
            slot = "A",
            stream = streamA,
            accent = VoltPrimary,
            accentContainer = VoltContainer,
            isWinner = aWonTtft,
            reasoningExpanded = sharedReasoningExpanded,
            onToggleReasoning = { sharedReasoningExpanded = !sharedReasoningExpanded },
            modifier = Modifier
                .weight(1f)
                .testTag("side_by_side_pane_a")
        )

        ArenaTerminalColumn(
            slot = "B",
            stream = streamB,
            accent = SignalAmber,
            accentContainer = SignalAmberContainer,
            isWinner = bWonTtft,
            reasoningExpanded = sharedReasoningExpanded,
            onToggleReasoning = { sharedReasoningExpanded = !sharedReasoningExpanded },
            modifier = Modifier
                .weight(1f)
                .testTag("side_by_side_pane_b")
        )
    }
}

@Composable
private fun ArenaTerminalColumn(
    slot: String,
    stream: LiveStreamState,
    accent: Color,
    accentContainer: Color,
    isWinner: Boolean,
    reasoningExpanded: Boolean,
    onToggleReasoning: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurface,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                stream.isRunning -> accent
                isWinner -> accent.copy(alpha = 0.7f)
                stream.errorMessage != null -> SignalCoral
                else -> CarbonHairline
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Header: Slot LED + Model Short Name + Trophy
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(accentContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = slot,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = stream.modelId.ifBlank { "Unselected" }.substringAfter("/"),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (stream.modelId.isBlank()) InkMuted else InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isWinner) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "Winner",
                        tint = accent,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            if (stream.isRunning) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = accent,
                    trackColor = CarbonSurfaceRaised
                )
            }

            // Tabular Metrics Strip (TTFT & TPS)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "TTFT",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                    Text(
                        text = stream.ttftMs?.let { "${it}ms" } ?: "--",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                        color = SignalMint,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "TPS",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                    Text(
                        text = if (stream.currentTps > 0) "${stream.currentTps}" else "--",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            HorizontalDivider(color = CarbonHairline, thickness = 1.dp)

            // Compact Collapsible <think> Trace
            if (stream.reasoningContent.isNotEmpty()) {
                Surface(
                    onClick = onToggleReasoning,
                    shape = RoundedCornerShape(8.dp),
                    color = SignalVioletContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, SignalViolet.copy(alpha = 0.25f))
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Psychology,
                                    contentDescription = "Reasoning",
                                    tint = SignalViolet,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "<think>",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SignalViolet,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Icon(
                                imageVector = if (reasoningExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = "Toggle trace",
                                tint = SignalViolet,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        AnimatedVisibility(visible = reasoningExpanded) {
                            Text(
                                text = stream.reasoningContent,
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary,
                                modifier = Modifier.padding(top = 5.dp)
                            )
                        }
                    }
                }
            }

            // Clean Matte Terminal Output Box
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp),
                shape = RoundedCornerShape(10.dp),
                color = CarbonBg,
                border = BorderStroke(1.dp, CarbonHairline)
            ) {
                Text(
                    text = when {
                        stream.errorMessage != null -> stream.errorMessage
                        stream.outputContent.isNotEmpty() -> stream.outputContent + if (stream.isRunning) " ▍" else ""
                        stream.isRunning -> "Awaiting SSE tokens... ▍"
                        else -> "Ready. Launch comparison to stream side-by-side tokens."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                    color = if (stream.errorMessage != null) SignalCoral else InkPrimary,
                    modifier = Modifier.padding(10.dp)
                )
            }

            // Footer Token Count & Total Elapsed
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${stream.tokenCount} tok",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
                Text(
                    text = if (stream.totalTimeMs > 0) "${stream.totalTimeMs}ms" else "--",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
            }
        }
    }
}

@Composable
private fun MultiStackStreamCard(stream: LiveStreamState) {
    var cardExpanded by remember(stream.modelId) { mutableStateOf(true) }
    var reasoningExpanded by remember { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (cardExpanded) 180f else 0f,
        animationSpec = tween(180),
        label = "stream_card_chevron"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stream_card_${stream.modelId}"),
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurface,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                stream.isRunning -> VoltPrimary
                stream.errorMessage != null -> SignalCoral
                stream.isCompleted -> SignalMint.copy(alpha = 0.45f)
                else -> CarbonHairline
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { cardExpanded = !cardExpanded }
                    .testTag("stream_accordion_${stream.modelId}"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stream.modelId,
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!cardExpanded) {
                        Text(
                            text = "TTFT ${stream.ttftMs?.let { "${it}ms" } ?: "--"} • ${if (stream.currentTps > 0) "${stream.currentTps} t/s" else "--"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = InkSecondary,
                            maxLines = 1
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TelemetryPill(
                        text = when {
                            stream.isRunning -> "LIVE • ${stream.tokenCount} tok"
                            stream.errorMessage != null -> "FAILED"
                            stream.isCompleted -> "DONE • ${stream.tokenCount} tok"
                            else -> "READY"
                        },
                        textColor = when {
                            stream.isRunning -> VoltPrimary
                            stream.errorMessage != null -> SignalCoral
                            stream.isCompleted -> SignalMint
                            else -> InkMuted
                        },
                        backgroundColor = when {
                            stream.isRunning -> VoltContainer
                            stream.errorMessage != null -> SignalCoralContainer
                            stream.isCompleted -> SignalMintContainer
                            else -> CarbonSurfaceRaised
                        }
                    )
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = if (cardExpanded) "Collapse stream output" else "Expand stream output",
                        tint = InkSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(chevronRotation)
                    )
                }
            }

            if (stream.isRunning) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = VoltPrimary,
                    trackColor = CarbonSurfaceRaised
                )
            }

            AnimatedVisibility(
                visible = cardExpanded,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Tabular Metrics Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetricReadout(label = "TTFT", value = stream.ttftMs?.let { "${it}ms" } ?: "--", color = SignalMint)
                        MetricReadout(label = "THROUGHPUT", value = if (stream.currentTps > 0) "${stream.currentTps} t/s" else "--", color = VoltPrimary)
                        MetricReadout(label = "TOTAL TIME", value = if (stream.totalTimeMs > 0) "${stream.totalTimeMs}ms" else "--", color = InkPrimary)
                    }

                    if (stream.reasoningContent.isNotEmpty()) {
                        Surface(
                            onClick = { reasoningExpanded = !reasoningExpanded },
                            shape = RoundedCornerShape(10.dp),
                            color = SignalVioletContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, SignalViolet.copy(alpha = 0.25f)),
                            modifier = Modifier.testTag("toggle_think_${stream.modelId}")
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "<think> Reasoning Trace (${stream.reasoningContent.length} chars)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SignalViolet,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = if (reasoningExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = "Toggle trace",
                                        tint = SignalViolet,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                AnimatedVisibility(visible = reasoningExpanded) {
                                    Text(
                                        text = stream.reasoningContent,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = CarbonBg,
                        border = BorderStroke(1.dp, CarbonHairline)
                    ) {
                        Text(
                            text = when {
                                stream.errorMessage != null -> stream.errorMessage
                                stream.outputContent.isNotEmpty() -> stream.outputContent + if (stream.isRunning) " ▍" else ""
                                stream.isRunning -> "Streaming first tokens... ▍"
                                else -> "Tap launch above to measure SSE TTFT and TPS."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                            color = if (stream.errorMessage != null) SignalCoral else InkPrimary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricReadout(label: String, value: String, color: Color) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InkMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

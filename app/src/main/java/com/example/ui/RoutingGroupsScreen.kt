package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.ui.draw.rotate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GroupSortMode
import com.example.data.MagpieModelItem
import com.example.data.ProviderTagGroupSummary
import com.example.data.RoutingGroupEntity
import com.example.data.RoutingMode
import com.example.data.ServerProfileEntity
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
import com.example.ui.theme.SignalMint
import com.example.ui.theme.SignalMintContainer
import com.example.ui.theme.SignalSky
import com.example.ui.theme.SignalSkyContainer
import com.example.ui.theme.VoltContainer
import com.example.ui.theme.VoltInk
import com.example.ui.theme.VoltPrimary

private enum class GroupsSectionTab {
    POOLS,
    QUICK_BUILDER
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutingGroupsScreen(
    groups: List<RoutingGroupEntity>,
    providerTagGroups: List<ProviderTagGroupSummary>,
    searchQuery: String,
    selectedModeFilter: String,
    selectedSortMode: GroupSortMode,
    allCatalogModels: List<MagpieModelItem>,
    activeProfile: ServerProfileEntity?,
    testingGroupIds: Set<String>,
    editorDraft: RoutingGroupDraft?,
    onSearchChange: (String) -> Unit,
    onSelectModeFilter: (String) -> Unit,
    onSelectSortMode: (GroupSortMode) -> Unit,
    onGroupByProviderTag: (String) -> Unit,
    onGroupAllProviders: () -> Unit,
    onOpenAiGroupBuilder: () -> Unit,
    onOpenCreateGroup: () -> Unit,
    onOpenEditGroup: (RoutingGroupEntity) -> Unit,
    onCloseEditor: () -> Unit,
    onSaveGroupDraft: (RoutingGroupDraft) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onTestGroupFailover: (RoutingGroupEntity) -> Unit,
    onOpenServerProfileDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val modeOptions = remember { listOf("ALL") + RoutingMode.entries.map { it.cliName } }
    var activeSection by remember { mutableStateOf(GroupsSectionTab.POOLS) }
    var filtersExpanded by remember { mutableStateOf(false) }
    var oneTapAccordionExpanded by remember { mutableStateOf(true) }
    var dualPortAccordionExpanded by remember { mutableStateOf(false) }

    val poolsListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf {
            activeSection == GroupsSectionTab.POOLS &&
                poolsListState.firstVisibleItemIndex >= 3
        }
    }
    val activeFilterCount = remember(selectedSortMode) {
        if (selectedSortMode != GroupSortMode.RECENT) 1 else 0
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Pinned Section Switcher: Pools list vs One-Tap Provider & Node Quick Builder
        StudioSegmentedControl(
            options = GroupsSectionTab.entries,
            selectedOption = activeSection,
            labelProvider = {
                when (it) {
                    GroupsSectionTab.POOLS -> "Pools (${groups.size})"
                    GroupsSectionTab.QUICK_BUILDER -> "Quick Builder"
                }
            },
            onSelect = { activeSection = it },
            testTagPrefix = "groups_section_tab",
            modifier = Modifier.padding(top = 4.dp)
        )

        // Pinned Fast Search & Mode Filter Bar on Pools tab
        AnimatedVisibility(visible = activeSection == GroupsSectionTab.POOLS) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("groups_pinned_filter_bar"),
                shape = RoundedCornerShape(15.dp),
                color = CarbonSurface,
                border = BorderStroke(1.dp, CarbonHairline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    CompactSearchFilterRow(
                        query = searchQuery,
                        placeholder = "Search group/<id> or member model...",
                        onQueryChange = {
                            onSearchChange(it)
                            scope.launch { poolsListState.scrollToItem(0) }
                        },
                        filtersExpanded = filtersExpanded,
                        activeFilterCount = activeFilterCount,
                        onToggleFilters = { filtersExpanded = !filtersExpanded },
                        searchTestTag = "groups_search_input",
                        filterButtonTestTag = "groups_toggle_filters_button"
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("groups_mode_filter_row")
                    ) {
                        items(modeOptions) { mode ->
                            val isSelected = mode.equals(selectedModeFilter, ignoreCase = true)
                            Surface(
                                onClick = {
                                    onSelectModeFilter(mode)
                                    scope.launch { poolsListState.scrollToItem(0) }
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = if (isSelected) SignalSkyContainer else CarbonBg,
                                border = BorderStroke(1.dp, if (isSelected) SignalSky else CarbonHairline),
                                modifier = Modifier.testTag("groups_mode_chip_${mode.lowercase()}")
                            ) {
                                Text(
                                    text = if (mode == "ALL") "All Modes" else mode.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) SignalSky else InkSecondary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = filtersExpanded) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.testTag("groups_sort_row")
                        ) {
                            items(GroupSortMode.entries) { sort ->
                                val isSelected = sort == selectedSortMode
                                Surface(
                                    onClick = { onSelectSortMode(sort) },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isSelected) VoltContainer else CarbonBg,
                                    border = BorderStroke(1.dp, if (isSelected) VoltPrimary else CarbonHairline),
                                    modifier = Modifier.testTag("groups_sort_chip_${sort.name.lowercase()}")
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
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Crossfade(
                targetState = activeSection,
                animationSpec = tween(180),
                label = "groups_section_crossfade"
            ) { section ->
                when (section) {
                    GroupsSectionTab.POOLS -> {
                        LazyColumn(
                            state = poolsListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("routing_groups_list"),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 104.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            // 1. Compact Header + AI + New Pool Actions
                            item(key = "groups_header_bar") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Routing Pools",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = InkPrimary
                                        )
                                        Text(
                                            text = ":${activeProfile?.gatewayPort ?: 3425} -> :${activeProfile?.webUiPort ?: 3430} • Tap pool to expand",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = InkMuted
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = onOpenAiGroupBuilder,
                                            shape = RoundedCornerShape(11.dp),
                                            border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.65f)),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = VoltContainer.copy(alpha = 0.4f),
                                                contentColor = VoltPrimary
                                            ),
                                            contentPadding = PaddingValues(horizontal = 11.dp),
                                            modifier = Modifier
                                                .height(40.dp)
                                                .testTag("groups_ai_suggest_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = "Ask AI to build group",
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "AI",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        Button(
                                            onClick = onOpenCreateGroup,
                                            shape = RoundedCornerShape(11.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = VoltPrimary,
                                                contentColor = VoltInk
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            modifier = Modifier
                                                .height(40.dp)
                                                .testTag("new_routing_group_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "New Group",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "New Pool",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            // 2. Collapsible Routing Group Pipeline Accordion Cards or Empty State
                            if (groups.isEmpty()) {
                                item(key = "groups_empty_state") {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("routing_groups_empty_card"),
                                        shape = RoundedCornerShape(18.dp),
                                        color = CarbonSurface,
                                        border = BorderStroke(1.dp, CarbonHairline)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(18.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = "No Routing Pools Synced",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = InkPrimary
                                            )
                                            Text(
                                                text = "Switch to Quick Builder to auto-group models by provider in one tap, or configure your Magpie Web UI port (:3430) to sync existing pools.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkSecondary
                                            )
                                            OutlinedButton(
                                                onClick = { activeSection = GroupsSectionTab.QUICK_BUILDER },
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.6f))
                                            ) {
                                                Text(
                                                    text = "Open Quick Builder",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = VoltPrimary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                itemsIndexed(groups, key = { _, it -> it.groupId }) { index, group ->
                                    StudioRoutingPoolCard(
                                        group = group,
                                        isTesting = testingGroupIds.contains(group.groupId),
                                        initiallyExpanded = index == 0,
                                        onEdit = { onOpenEditGroup(group) },
                                        onDelete = { onDeleteGroup(group.groupId) },
                                        onTestFailover = { onTestGroupFailover(group) },
                                        onCopyCli = {
                                            copyCliToClipboard(context, group.toMagpieCliCommand())
                                        }
                                    )
                                }
                            }
                        }
                    }

                    GroupsSectionTab.QUICK_BUILDER -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("routing_groups_builder_list"),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 104.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item(key = "one_tap_provider_pools") {
                                StudioAccordionCard(
                                    eyebrow = "AUTO-GROUPING",
                                    title = "One-Tap Group by Provider",
                                    subtitle = if (providerTagGroups.isNotEmpty()) {
                                        "${providerTagGroups.size} provider tags ready to bundle"
                                    } else {
                                        "Connect gateway to discover provider tags"
                                    },
                                    expanded = oneTapAccordionExpanded,
                                    onToggle = { oneTapAccordionExpanded = !oneTapAccordionExpanded },
                                    leadingIcon = Icons.Default.AutoAwesome,
                                    accentColor = VoltPrimary,
                                    accentContainer = VoltContainer,
                                    headerTestTag = "one_tap_provider_accordion_toggle",
                                    cardTestTag = "one_tap_provider_pools_card"
                                ) {
                                    OneTapProviderPoolsCard(
                                        providerTagGroups = providerTagGroups,
                                        onGroupByProviderTag = onGroupByProviderTag,
                                        onGroupAllProviders = onGroupAllProviders,
                                        onOpenAiGroupBuilder = onOpenAiGroupBuilder
                                    )
                                }
                            }

                            item(key = "dual_port_schematic") {
                                StudioAccordionCard(
                                    eyebrow = "DUAL-PORT ARCHITECTURE",
                                    title = activeProfile?.name ?: "Gateway Node",
                                    subtitle = ":${activeProfile?.gatewayPort ?: 3425} Inference • :${activeProfile?.webUiPort ?: 3430} Web UI",
                                    expanded = dualPortAccordionExpanded,
                                    onToggle = { dualPortAccordionExpanded = !dualPortAccordionExpanded },
                                    leadingIcon = Icons.Default.SettingsEthernet,
                                    accentColor = SignalSky,
                                    accentContainer = SignalSkyContainer,
                                    headerTestTag = "dual_port_schematic_accordion_toggle",
                                    cardTestTag = "dual_port_server_card"
                                ) {
                                    DualPortSchematicCard(
                                        activeProfile = activeProfile,
                                        onOpenServerSettings = onOpenServerProfileDialog
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ScrollToTopFloatingChip(
                visible = showScrollToTop,
                onClick = { scope.launch { poolsListState.animateScrollToItem(0) } },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 16.dp)
            )
        }
    }

    if (editorDraft != null) {
        ModalBottomSheet(
            onDismissRequest = onCloseEditor,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CarbonSurfaceModal,
            contentColor = InkPrimary
        ) {
            StudioRoutingGroupEditorSheet(
                initialDraft = editorDraft,
                allAvailableModels = allCatalogModels.map { it.id },
                onSave = onSaveGroupDraft,
                onCancel = onCloseEditor,
                onCopyCli = { cliCommand ->
                    copyCliToClipboard(context, cliCommand)
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OneTapProviderPoolsCard(
    providerTagGroups: List<ProviderTagGroupSummary>,
    onGroupByProviderTag: (String) -> Unit,
    onGroupAllProviders: () -> Unit,
    onOpenAiGroupBuilder: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tap any provider tag to bundle its models into a smart pool",
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary,
                modifier = Modifier.weight(1f)
            )

            if (providerTagGroups.size > 1) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = onGroupAllProviders,
                    shape = RoundedCornerShape(10.dp),
                    color = VoltContainer,
                    border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("group_all_providers_button")
                ) {
                    Text(
                        text = "Group All",
                        style = MaterialTheme.typography.labelSmall,
                        color = VoltPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }

        if (providerTagGroups.isEmpty()) {
            Text(
                text = "Connect your Magpie gateway to discover provider tags (such as claude, deepseek, or openai) for instant one-tap grouping, or let Magpie AI design a group for any task.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("provider_tag_chips_row")
            ) {
                providerTagGroups.forEach { summary ->
                    Surface(
                        onClick = { onGroupByProviderTag(summary.provider) },
                        shape = RoundedCornerShape(11.dp),
                        color = if (summary.alreadyExists) SignalMintContainer else CarbonSurfaceRaised,
                        border = BorderStroke(
                            1.dp,
                            if (summary.alreadyExists) SignalMint.copy(alpha = 0.6f) else CarbonHairlineStrong
                        ),
                        modifier = Modifier.testTag("one_tap_provider_chip_${summary.provider.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (summary.alreadyExists) Icons.Default.Check else Icons.Default.Add,
                                contentDescription = if (summary.alreadyExists) "Update ${summary.provider} pool" else "Create ${summary.provider} pool",
                                tint = if (summary.alreadyExists) SignalMint else VoltPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${summary.provider.uppercase()} (${summary.modelIds.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (summary.alreadyExists) SignalMint else InkPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = CarbonHairline, thickness = 1.dp)

        Surface(
            onClick = onOpenAiGroupBuilder,
            shape = RoundedCornerShape(12.dp),
            color = CarbonBg,
            border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("groups_card_open_ai_builder")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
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
                        contentDescription = "Magpie AI Group Builder",
                        tint = VoltPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Need a group for a specific project? Ask Magpie AI",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkPrimary
                    )
                }
                Text(
                    text = "Open",
                    style = MaterialTheme.typography.labelSmall,
                    color = VoltPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DualPortSchematicCard(
    activeProfile: ServerProfileEntity?,
    onOpenServerSettings: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                color = CarbonBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CarbonHairline)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "INFERENCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalMint
                    )
                    Text(
                        text = "${activeProfile?.host ?: "127.0.0.1"}:${activeProfile?.gatewayPort ?: 3425}",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary
                    )
                    Text(
                        text = "/api/hello • /v1/models",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                modifier = Modifier.weight(1f),
                color = CarbonBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CarbonHairline)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "WEB UI MGMT",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalSky
                    )
                    Text(
                        text = "${activeProfile?.host ?: "127.0.0.1"}:${activeProfile?.webUiPort ?: 3430}",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary
                    )
                    Text(
                        text = activeProfile?.groupsListPath ?: "/api/groups",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onOpenServerSettings,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, CarbonHairlineStrong),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("configure_server_profile_button")
        ) {
            Text(
                text = "Configure Gateway Node & Ports",
                style = MaterialTheme.typography.labelMedium,
                color = InkPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudioRoutingPoolCard(
    group: RoutingGroupEntity,
    isTesting: Boolean,
    initiallyExpanded: Boolean = false,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTestFailover: () -> Unit,
    onCopyCli: () -> Unit
) {
    val routingMode = group.routingMode
    var expanded by remember(group.groupId) { mutableStateOf(initiallyExpanded) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(180),
        label = "pool_chevron_rot"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("routing_group_card_${group.groupId}"),
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurface,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                isTesting -> VoltPrimary
                expanded -> SignalSky.copy(alpha = 0.4f)
                else -> CarbonHairline
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Compact Always-Visible Accordion Header Row: Group ID + Member Count + Mode Pill + Quick Test + Chevron
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .testTag("routing_group_accordion_${group.groupId}"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Hub,
                        contentDescription = "Routing Group",
                        tint = SignalSky,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = group.groupId,
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val latencyText = group.lastTestedLatencyMs?.let { " • ${it}ms" } ?: ""
                        Text(
                            text = "${group.members.size} models$latencyText • ${routingMode.title}",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TelemetryPill(
                        text = routingMode.cliName.uppercase(),
                        textColor = SignalSky,
                        backgroundColor = SignalSkyContainer,
                        borderColor = SignalSky.copy(alpha = 0.35f)
                    )
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse routing group" else "Expand routing group",
                        tint = InkSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(chevronRotation)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = CarbonHairline, thickness = 1.dp)

                    // Priority Failover Member Pipeline
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        group.members.forEachIndexed { index, memberId ->
                            Surface(
                                color = CarbonSurfaceRaised,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, CarbonHairline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "0${index + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VoltPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = memberId,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Matte Terminal CLI Strip with Copy Button
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = CarbonBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CarbonHairline)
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
                                    imageVector = Icons.Default.Terminal,
                                    contentDescription = "CLI command",
                                    tint = SignalMint,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = group.toMagpieCliCommand(),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                    color = SignalMint,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = onCopyCli,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("copy_cli_${group.groupId}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy CLI command",
                                    tint = InkSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    // Failover Latency Readout (if tested)
                    if (group.lastTestedLatencyMs != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = group.lastTestedStatus ?: "200 OK",
                                style = MaterialTheme.typography.labelSmall,
                                color = SignalMint,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            TelemetryPill(
                                text = "${group.lastTestedLatencyMs}ms",
                                textColor = SignalMint,
                                backgroundColor = SignalMintContainer,
                                borderColor = SignalMint.copy(alpha = 0.25f)
                            )
                        }
                    }

                    // Action Buttons Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onTestFailover,
                            enabled = !isTesting,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("test_failover_${group.groupId}"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VoltContainer,
                                contentColor = VoltPrimary
                            )
                        ) {
                            if (isTesting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = VoltPrimary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.NetworkPing,
                                    contentDescription = "Test Group Failover",
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isTesting) "Probing :3425..." else "Test Failover",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = onEdit,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CarbonHairlineStrong),
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("edit_group_${group.groupId}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit group",
                                tint = InkPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit", style = MaterialTheme.typography.labelMedium, color = InkPrimary)
                        }

                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("delete_group_${group.groupId}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete routing group",
                                tint = SignalCoral,
                                modifier = Modifier.size(18.dp)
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
private fun StudioRoutingGroupEditorSheet(
    initialDraft: RoutingGroupDraft,
    allAvailableModels: List<String>,
    onSave: (RoutingGroupDraft) -> Unit,
    onCancel: () -> Unit,
    onCopyCli: (String) -> Unit
) {
    var groupId by remember(initialDraft) { mutableStateOf(initialDraft.groupId) }
    var selectedMode by remember(initialDraft) { mutableStateOf(initialDraft.mode) }
    var orderedMembers by remember(initialDraft) { mutableStateOf(initialDraft.members) }
    var description by remember(initialDraft) { mutableStateOf(initialDraft.description) }
    var customMemberInput by remember { mutableStateOf("") }

    val previewEntity = remember(groupId, selectedMode, orderedMembers) {
        val normId = if (groupId.trim().startsWith("group/")) groupId.trim() else "group/${groupId.trim()}"
        RoutingGroupEntity(
            groupId = normId,
            mode = selectedMode.cliName,
            membersCsv = orderedMembers.joinToString(",")
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialDraft.isEditingExisting) "Edit Routing Pool" else "New Routing Pool",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
                IconButton(onClick = onCancel) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close editor",
                        tint = InkSecondary
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = groupId,
                onValueChange = { groupId = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("group_id_input"),
                label = { Text("Routing Group ID (e.g. group/daily-coding)") },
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
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionEyebrow(title = "Routing Mode Policy")

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RoutingMode.entries.forEach { mode ->
                        val selected = mode == selectedMode
                        Surface(
                            onClick = { selectedMode = mode },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) VoltPrimary else CarbonSurfaceRaised,
                            border = BorderStroke(
                                1.dp,
                                if (selected) VoltPrimary else CarbonHairline
                            ),
                            modifier = Modifier.testTag("routing_mode_chip_${mode.cliName}")
                        ) {
                            Text(
                                text = "${mode.cliName} • ${mode.title}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) VoltInk else InkSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Text(
                    text = selectedMode.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = SignalSky
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionEyebrow(
                    title = "Priority Failover Order",
                    trailing = "${orderedMembers.size} targets"
                )

                orderedMembers.forEachIndexed { idx, memberId ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = CarbonBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CarbonHairline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "0${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VoltPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = memberId,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val mut = orderedMembers.toMutableList()
                                            val tmp = mut[idx - 1]
                                            mut[idx - 1] = mut[idx]
                                            mut[idx] = tmp
                                            orderedMembers = mut
                                        }
                                    },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowUpward,
                                        contentDescription = "Move priority up",
                                        tint = if (idx > 0) VoltPrimary else InkMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        if (idx < orderedMembers.lastIndex) {
                                            val mut = orderedMembers.toMutableList()
                                            val tmp = mut[idx + 1]
                                            mut[idx + 1] = mut[idx]
                                            mut[idx] = tmp
                                            orderedMembers = mut
                                        }
                                    },
                                    enabled = idx < orderedMembers.lastIndex,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDownward,
                                        contentDescription = "Move priority down",
                                        tint = if (idx < orderedMembers.lastIndex) VoltPrimary else InkMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        orderedMembers = orderedMembers.filterNot { it == memberId }
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove member",
                                        tint = SignalCoral,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionEyebrow(title = "Add Models or Nested Groups")

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customMemberInput,
                        onValueChange = { customMemberInput = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_member_input"),
                        placeholder = { Text("provider/model or group/<id>") },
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
                        onClick = {
                            val candidate = customMemberInput.trim()
                            if (candidate.isNotEmpty() && !orderedMembers.contains(candidate)) {
                                orderedMembers = orderedMembers + candidate
                                customMemberInput = ""
                            }
                        },
                        enabled = customMemberInput.isNotBlank(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VoltContainer,
                            contentColor = VoltPrimary
                        ),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("add_custom_member_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add member",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (allAvailableModels.isNotEmpty()) {
                    var pickerFilter by remember { mutableStateOf("") }
                    val filteredCandidates = remember(allAvailableModels, groupId, pickerFilter) {
                        allAvailableModels
                            .filterNot { it == groupId.trim() }
                            .filter {
                                pickerFilter.isBlank() || it.contains(pickerFilter, ignoreCase = true)
                            }
                            .sortedBy { it.lowercase() }
                    }
                    OutlinedTextField(
                        value = pickerFilter,
                        onValueChange = { pickerFilter = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Filter discovered models...") },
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
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filteredCandidates.forEach { candidateId ->
                            val isAdded = orderedMembers.contains(candidateId)
                            Surface(
                                onClick = {
                                    orderedMembers = if (isAdded) {
                                        orderedMembers - candidateId
                                    } else {
                                        orderedMembers + candidateId
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isAdded) VoltContainer else CarbonSurfaceRaised,
                                border = BorderStroke(
                                    1.dp,
                                    if (isAdded) VoltPrimary else CarbonHairline
                                )
                            ) {
                                Text(
                                    text = candidateId,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isAdded) VoltPrimary else InkSecondary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { onCopyCli(previewEntity.toMagpieCliCommand()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("sheet_copy_cli_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SignalMint)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy CLI Command",
                    tint = SignalMint,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Copy `magpie group add` CLI Command",
                    style = MaterialTheme.typography.labelLarge,
                    color = SignalMint
                )
            }
        }

        item {
            Button(
                onClick = {
                    if (groupId.isNotBlank() && orderedMembers.isNotEmpty()) {
                        onSave(
                            RoutingGroupDraft(
                                isEditingExisting = initialDraft.isEditingExisting,
                                groupId = groupId,
                                mode = selectedMode,
                                members = orderedMembers,
                                description = description
                            )
                        )
                    }
                },
                enabled = groupId.isNotBlank() && orderedMembers.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_routing_group_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VoltPrimary,
                    contentColor = VoltInk
                )
            ) {
                Text(
                    text = "Save Routing Pool (POST :3430 + Room DB)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun copyCliToClipboard(context: Context, command: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Magpie CLI Command", command))
    Toast.makeText(context, "Copied: $command", Toast.LENGTH_SHORT).show()
}

package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AnalyticsMetricMode
import com.example.data.HealthStatus
import com.example.data.LeaderboardSort
import com.example.data.ModelScoreboardEntry
import com.example.data.ModelTrendSeries
import com.example.data.RanksStatusFilter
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
import com.example.ui.theme.VoltContainer
import com.example.ui.theme.VoltInk
import com.example.ui.theme.VoltPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class ScoreboardSectionTab {
    LEADERBOARD,
    TRENDS_24H
}

@Composable
fun ScoreboardScreen(
    entries: List<ModelScoreboardEntry>,
    providers: List<String>,
    selectedProvider: String,
    searchQuery: String,
    selectedSort: LeaderboardSort,
    selectedModelsForGroup: Set<String>,
    trendSeries24h: List<ModelTrendSeries>,
    analyticsMetricMode: AnalyticsMetricMode,
    onSearchChange: (String) -> Unit,
    onSelectProvider: (String) -> Unit,
    onSelectSort: (LeaderboardSort) -> Unit,
    onToggleModelForGroup: (String) -> Unit,
    onSelectAnalyticsMetricMode: (AnalyticsMetricMode) -> Unit,
    onCreateGroupFromTopModels: () -> Unit,
    onOpenExportSheet: () -> Unit,
    onOpenAiAgent: () -> Unit,
    allEntriesCount: Int = entries.size,
    selectedStatusFilter: RanksStatusFilter = RanksStatusFilter.ALL,
    onSelectStatusFilter: (RanksStatusFilter) -> Unit = {},
    onClearFilters: () -> Unit = {
        onSearchChange("")
        onSelectProvider("ALL")
        onSelectStatusFilter(RanksStatusFilter.ALL)
        onSelectSort(LeaderboardSort.COMPOSITE)
    },
    modifier: Modifier = Modifier
) {
    var activeSection by remember { mutableStateOf(ScoreboardSectionTab.LEADERBOARD) }
    var sortDrawerExpanded by remember { mutableStateOf(false) }
    var podiumExpanded by remember { mutableStateOf(false) }
    var groupByProvider by remember { mutableStateOf(false) }
    val collapsedProviders = remember { mutableStateMapOf<String, Boolean>() }

    val topOverall = remember(entries) { entries.maxByOrNull { it.compositeScore } }
    val fastestTtft = remember(entries) { entries.minByOrNull { it.avgTtftMs } }
    val highestTps = remember(entries) { entries.maxByOrNull { it.avgTps } }

    var podiumEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        podiumEntered = true
    }

    val leaderboardListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf {
            activeSection == ScoreboardSectionTab.LEADERBOARD &&
                leaderboardListState.firstVisibleItemIndex >= 3
        }
    }

    val hasAnyFilterActive = searchQuery.isNotBlank() ||
        !selectedProvider.equals("ALL", ignoreCase = true) ||
        selectedStatusFilter != RanksStatusFilter.ALL ||
        selectedSort != LeaderboardSort.COMPOSITE

    val sortDrawerBadgeCount = remember(selectedSort, groupByProvider) {
        var count = 0
        if (selectedSort != LeaderboardSort.COMPOSITE) count++
        if (groupByProvider) count++
        count
    }

    val groupedByProvider = remember(entries, groupByProvider) {
        if (!groupByProvider) emptyList()
        else entries.groupBy { it.provider.ifBlank { "other" } }
            .entries
            .sortedByDescending { (_, list) -> list.maxOfOrNull { it.compositeScore } ?: 0 }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Pinned Section Switcher: instant 1-tap toggle between Model Leaderboard & 24h Trends
        StudioSegmentedControl(
            options = ScoreboardSectionTab.entries,
            selectedOption = activeSection,
            labelProvider = {
                when (it) {
                    ScoreboardSectionTab.LEADERBOARD -> {
                        if (allEntriesCount > 0 && entries.size != allEntriesCount) {
                            "Leaderboard (${entries.size}/$allEntriesCount)"
                        } else {
                            "Leaderboard (${entries.size})"
                        }
                    }
                    ScoreboardSectionTab.TRENDS_24H -> "24h Trends"
                }
            },
            onSelect = { activeSection = it },
            testTagPrefix = "scoreboard_section_tab",
            modifier = Modifier.padding(top = 4.dp)
        )

        // 2. Pinned Fast Search & Filtering Bar (always anchored at top of Leaderboard — zero scrolling needed!)
        AnimatedVisibility(visible = activeSection == ScoreboardSectionTab.LEADERBOARD) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ranks_pinned_filter_bar"),
                shape = RoundedCornerShape(16.dp),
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
                        placeholder = "Fast search ranked models, provider...",
                        onQueryChange = {
                            onSearchChange(it)
                            scope.launch { leaderboardListState.scrollToItem(0) }
                        },
                        filtersExpanded = sortDrawerExpanded,
                        activeFilterCount = sortDrawerBadgeCount,
                        onToggleFilters = { sortDrawerExpanded = !sortDrawerExpanded },
                        searchTestTag = "ranks_search_input",
                        filterButtonTestTag = "ranks_toggle_filters_button"
                    )

                    // Instant 1-tap Status Filter Strip (always visible without scrolling or expanding)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("ranks_status_filter_row")
                    ) {
                        if (hasAnyFilterActive) {
                            item(key = "ranks_reset_chip") {
                                Surface(
                                    onClick = onClearFilters,
                                    shape = RoundedCornerShape(9.dp),
                                    color = SignalCoralContainer,
                                    border = BorderStroke(1.dp, SignalCoral.copy(alpha = 0.55f)),
                                    modifier = Modifier.testTag("ranks_clear_filters_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.RestartAlt,
                                            contentDescription = "Reset filters",
                                            tint = SignalCoral,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Reset",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SignalCoral,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        items(RanksStatusFilter.entries) { statusFilter ->
                            val isSelected = statusFilter == selectedStatusFilter
                            val (accent, container) = when (statusFilter) {
                                RanksStatusFilter.ALL -> VoltPrimary to VoltContainer
                                RanksStatusFilter.HEALTHY -> SignalMint to SignalMintContainer
                                RanksStatusFilter.QUOTA_EXHAUSTED -> SignalAmber to SignalAmberContainer
                                RanksStatusFilter.ERRORS -> SignalCoral to SignalCoralContainer
                                RanksStatusFilter.UNTESTED -> SignalSky to SignalSkyContainer
                            }
                            Surface(
                                onClick = {
                                    onSelectStatusFilter(statusFilter)
                                    scope.launch { leaderboardListState.scrollToItem(0) }
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = if (isSelected) container else CarbonBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) accent else CarbonHairline
                                ),
                                modifier = Modifier.testTag("ranks_status_chip_${statusFilter.name.lowercase()}")
                            ) {
                                Text(
                                    text = statusFilter.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) accent else InkSecondary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // Instant 1-tap Provider Filter Strip (always visible when > 1 provider)
                    if (providers.size > 1) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.testTag("ranks_provider_filter_row")
                        ) {
                            items(providers) { provider ->
                                val isSelected = provider.equals(selectedProvider, ignoreCase = true)
                                Surface(
                                    onClick = {
                                        onSelectProvider(provider)
                                        scope.launch { leaderboardListState.scrollToItem(0) }
                                    },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isSelected) SignalMintContainer else CarbonBg,
                                    border = BorderStroke(1.dp, if (isSelected) SignalMint else CarbonHairline),
                                    modifier = Modifier.testTag("ranks_provider_chip_${provider.lowercase()}")
                                ) {
                                    Text(
                                        text = if (provider == "ALL") "All Providers" else provider.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) SignalMint else InkSecondary,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Collapsible Sort & Provider Accordion Grouping Drawer
                    AnimatedVisibility(visible = sortDrawerExpanded) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            HorizontalDivider(color = CarbonHairline, thickness = 1.dp)
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.testTag("scoreboard_sort_row")
                            ) {
                                items(LeaderboardSort.entries.size) { index ->
                                    val sortOption = LeaderboardSort.entries[index]
                                    val isSelected = sortOption == selectedSort
                                    val bgColor by animateColorAsState(
                                        targetValue = if (isSelected) VoltPrimary else CarbonBg,
                                        animationSpec = tween(180),
                                        label = "sort_chip_bg"
                                    )
                                    val textColor by animateColorAsState(
                                        targetValue = if (isSelected) VoltInk else InkSecondary,
                                        animationSpec = tween(180),
                                        label = "sort_chip_txt"
                                    )
                                    Surface(
                                        onClick = { onSelectSort(sortOption) },
                                        shape = RoundedCornerShape(9.dp),
                                        color = bgColor,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) VoltPrimary else CarbonHairline
                                        ),
                                        modifier = Modifier.testTag("sort_chip_${sortOption.name.lowercase()}")
                                    ) {
                                        Text(
                                            text = "Sort: ${sortOption.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = textColor,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = { groupByProvider = !groupByProvider },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (groupByProvider) SignalSkyContainer else CarbonBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (groupByProvider) SignalSky else CarbonHairline
                                    ),
                                    modifier = Modifier.testTag("ranks_group_by_provider_toggle")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Layers,
                                            contentDescription = "Group by provider accordions",
                                            tint = if (groupByProvider) SignalSky else InkSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (groupByProvider) "Provider Accordions: ON" else "Group by Provider",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (groupByProvider) SignalSky else InkSecondary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Text(
                                    text = "${entries.size} matching",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = InkMuted
                                )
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
                label = "scoreboard_section_crossfade"
            ) { section ->
                when (section) {
                    ScoreboardSectionTab.LEADERBOARD -> {
                        LazyColumn(
                            state = leaderboardListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("scoreboard_list"),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 104.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // 1. Collapsible Top Performers & Quick Actions Accordion
                            if (entries.isNotEmpty()) {
                                item(key = "scoreboard_podium_accordion") {
                                    val summarySubtitle = buildString {
                                        topOverall?.let {
                                            append("#1 ${it.modelId.substringAfter("/")} (${it.compositeScore})")
                                        }
                                        fastestTtft?.let {
                                            append(" • ${it.avgTtftMs}ms")
                                        }
                                        highestTps?.let {
                                            append(" • ${it.avgTps} t/s")
                                        }
                                    }
                                    StudioAccordionCard(
                                        title = "Top Performers & Actions",
                                        subtitle = summarySubtitle,
                                        expanded = podiumExpanded,
                                        onToggle = { podiumExpanded = !podiumExpanded },
                                        leadingIcon = Icons.Default.EmojiEvents,
                                        accentColor = VoltPrimary,
                                        accentContainer = VoltContainer,
                                        badgeText = if (selectedModelsForGroup.isNotEmpty()) {
                                            "${selectedModelsForGroup.size} sel"
                                        } else null,
                                        headerTestTag = "scoreboard_podium_accordion_toggle",
                                        cardTestTag = "scoreboard_podium_accordion_card"
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            AnimatedPodiumStatTile(
                                                visible = podiumEntered,
                                                delayMs = 0L,
                                                eyebrow = "#1 OVERALL",
                                                metric = "${topOverall?.compositeScore ?: 0}",
                                                modelName = topOverall?.modelId?.substringAfter("/") ?: "--",
                                                accent = VoltPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            AnimatedPodiumStatTile(
                                                visible = podiumEntered,
                                                delayMs = 60L,
                                                eyebrow = "FASTEST START",
                                                metric = "${fastestTtft?.avgTtftMs ?: 0}ms",
                                                modelName = fastestTtft?.modelId?.substringAfter("/") ?: "--",
                                                accent = SignalMint,
                                                modifier = Modifier.weight(1f)
                                            )
                                            AnimatedPodiumStatTile(
                                                visible = podiumEntered,
                                                delayMs = 120L,
                                                eyebrow = "PEAK SPEED",
                                                metric = "${highestTps?.avgTps ?: 0.0}",
                                                modelName = highestTps?.modelId?.substringAfter("/") ?: "--",
                                                accent = SignalAmber,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = onCreateGroupFromTopModels,
                                                enabled = entries.isNotEmpty(),
                                                modifier = Modifier
                                                    .weight(1.25f)
                                                    .height(44.dp)
                                                    .testTag("select_top_models_create_group_button"),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = VoltPrimary,
                                                    contentColor = VoltInk
                                                )
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Hub,
                                                    contentDescription = "Build Routing Group",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = if (selectedModelsForGroup.isEmpty()) "Top -> Pool" else "Pool (${selectedModelsForGroup.size})",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }

                                            OutlinedButton(
                                                onClick = onOpenAiAgent,
                                                modifier = Modifier
                                                    .height(44.dp)
                                                    .testTag("scoreboard_ask_ai_button"),
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.55f))
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.AutoAwesome,
                                                    contentDescription = "Ask Magpie AI",
                                                    tint = VoltPrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = "AI",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = VoltPrimary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }

                                            OutlinedButton(
                                                onClick = onOpenExportSheet,
                                                modifier = Modifier
                                                    .weight(0.85f)
                                                    .height(44.dp)
                                                    .testTag("open_export_telemetry_button"),
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, CarbonHairlineStrong)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Share,
                                                    contentDescription = "Export & Share",
                                                    tint = InkPrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = "Export",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = InkPrimary,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "scoreboard_eyebrow") {
                                SectionEyebrow(
                                    title = if (groupByProvider) "Provider Accordions" else "Model Scoreboard",
                                    trailing = "Sorted by ${selectedSort.label} • Tap row to inspect"
                                )
                            }

                            if (entries.isEmpty()) {
                                item(key = "scoreboard_empty_state") {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("scoreboard_empty_state_card"),
                                        shape = RoundedCornerShape(18.dp),
                                        color = CarbonSurface,
                                        border = BorderStroke(1.dp, CarbonHairline)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(18.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = if (hasAnyFilterActive && allEntriesCount > 0) {
                                                    "No Models Match Current Filters"
                                                } else {
                                                    "No Recorded Telemetry Yet"
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = InkPrimary
                                            )
                                            Text(
                                                text = if (hasAnyFilterActive && allEntriesCount > 0) {
                                                    "Clear search, provider, or status filters to view all $allEntriesCount ranked models."
                                                } else {
                                                    "Run live Health Probes or SSE Benchmarks against your Magpie gateway to populate model rankings, uptime percentages, and 24-hour performance analytics."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkSecondary
                                            )
                                            if (hasAnyFilterActive && allEntriesCount > 0) {
                                                OutlinedButton(
                                                    onClick = onClearFilters,
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.6f))
                                                ) {
                                                    Text("Clear All Filters", color = VoltPrimary, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            } else if (groupByProvider) {
                                groupedByProvider.forEach { (provider, providerEntries) ->
                                    val isExpanded = collapsedProviders[provider] != true
                                    val bestScore = providerEntries.maxOfOrNull { it.compositeScore } ?: 0
                                    val healthyCount = providerEntries.count { it.latestStatus == HealthStatus.HEALTHY }

                                    item(key = "provider_hdr_$provider") {
                                        StudioAccordionGroupHeader(
                                            title = provider,
                                            count = providerEntries.size,
                                            summaryText = "$healthyCount OK • Top $bestScore",
                                            expanded = isExpanded,
                                            onToggle = { collapsedProviders[provider] = isExpanded },
                                            accentColor = if (healthyCount > 0) SignalMint else SignalAmber,
                                            testTagName = "ranks_provider_accordion_${provider.lowercase()}"
                                        )
                                    }

                                    if (isExpanded) {
                                        itemsIndexed(
                                            items = providerEntries,
                                            key = { _, item -> "grp_${provider}_${item.modelId}" }
                                        ) { idx, entry ->
                                            val globalRank = entries.indexOfFirst { it.modelId == entry.modelId }
                                                .takeIf { it >= 0 } ?: idx
                                            AnimatedRankedModelRow(
                                                index = globalRank,
                                                entry = entry,
                                                isSelected = selectedModelsForGroup.contains(entry.modelId),
                                                onToggleSelect = { onToggleModelForGroup(entry.modelId) },
                                                modifier = Modifier.animateItem(
                                                    fadeInSpec = tween(220),
                                                    fadeOutSpec = tween(160)
                                                )
                                            )
                                        }
                                    }
                                }
                            } else {
                                itemsIndexed(entries, key = { _, item -> item.modelId }) { index, entry ->
                                    AnimatedRankedModelRow(
                                        index = index,
                                        entry = entry,
                                        isSelected = selectedModelsForGroup.contains(entry.modelId),
                                        onToggleSelect = { onToggleModelForGroup(entry.modelId) },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = tween(260),
                                            fadeOutSpec = tween(180),
                                            placementSpec = spring(
                                                dampingRatio = Spring.DampingRatioLowBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                    )
                                }
                            }
                        }
                    }

                    ScoreboardSectionTab.TRENDS_24H -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("scoreboard_trends_list"),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 104.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item(key = "scoreboard_analytics_card") {
                                PerformanceAnalytics24hCard(
                                    allEntries = entries,
                                    selectedModels = selectedModelsForGroup,
                                    trendSeries = trendSeries24h,
                                    metricMode = analyticsMetricMode,
                                    onSelectMetricMode = onSelectAnalyticsMetricMode,
                                    onToggleModelSelection = onToggleModelForGroup
                                )
                            }

                            item(key = "scoreboard_trends_actions") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onOpenAiAgent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.55f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = "Ask Magpie AI",
                                            tint = VoltPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "AI Insights",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = VoltPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = onOpenExportSheet,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, CarbonHairlineStrong)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = "Export Report",
                                            tint = InkPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Export Report",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = InkPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ScrollToTopFloatingChip(
                visible = showScrollToTop,
                onClick = { scope.launch { leaderboardListState.animateScrollToItem(0) } },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 16.dp)
            )
        }
    }
}

@Composable
private fun AnimatedPodiumStatTile(
    visible: Boolean,
    delayMs: Long,
    eyebrow: String,
    metric: String,
    modelName: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) {
            if (delayMs > 0L) delay(delayMs)
            revealed = true
        }
    }

    Box(modifier = modifier) {
        AnimatedVisibility(
            visible = revealed,
            enter = fadeIn(animationSpec = tween(240)) +
                slideInVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    initialOffsetY = { it / 3 }
                ) +
                scaleIn(
                    initialScale = 0.94f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CarbonBg,
                border = BorderStroke(1.dp, CarbonHairline)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = eyebrow,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                        maxLines = 1
                    )
                    AnimatedContent(
                        targetState = metric,
                        transitionSpec = {
                            (fadeIn(tween(200)) + scaleIn(initialScale = 0.92f)) togetherWith
                                fadeOut(tween(140))
                        },
                        label = "podium_metric_change"
                    ) { currentMetric ->
                        Text(
                            text = currentMetric,
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                            color = accent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = modelName,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedRankedModelRow(
    index: Int,
    entry: ModelScoreboardEntry,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    var entered by remember(entry.modelId) { mutableStateOf(false) }
    LaunchedEffect(entry.modelId) {
        delay((index * 35L).coerceAtMost(210L))
        entered = true
    }

    AnimatedVisibility(
        visible = entered,
        modifier = modifier,
        enter = fadeIn(animationSpec = tween(240)) +
            slideInVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                initialOffsetY = { it / 4 }
            ) +
            scaleIn(
                initialScale = 0.96f,
                animationSpec = tween(220)
            )
    ) {
        StudioRankedModelCard(
            rank = index + 1,
            entry = entry,
            isSelected = isSelected,
            onToggleSelect = onToggleSelect
        )
    }
}

@Composable
private fun StudioRankedModelCard(
    rank: Int,
    entry: ModelScoreboardEntry,
    isSelected: Boolean,
    onToggleSelect: () -> Unit
) {
    var expanded by remember(entry.modelId) { mutableStateOf(rank <= 2) }

    val targetRankAccent = when (rank) {
        1 -> VoltPrimary
        2 -> SignalMint
        3 -> SignalAmber
        else -> InkSecondary
    }
    val rankAccent by animateColorAsState(
        targetValue = targetRankAccent,
        animationSpec = tween(240),
        label = "rank_accent_color"
    )
    val cardBorderColor by animateColorAsState(
        targetValue = when {
            isSelected -> VoltPrimary.copy(alpha = 0.75f)
            expanded -> rankAccent.copy(alpha = 0.35f)
            else -> CarbonHairline
        },
        animationSpec = tween(200),
        label = "rank_card_border"
    )
    val animatedRank by animateIntAsState(
        targetValue = rank,
        animationSpec = tween(220),
        label = "rank_number_anim"
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(180),
        label = "rank_chevron_rot"
    )
    val rankText = animatedRank.toString().padStart(2, '0')

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .testTag("scoreboard_card_${entry.modelId}"),
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurface,
        border = BorderStroke(width = 1.dp, color = cardBorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Compact Always-Visible Header Row: Checkbox + Rank + Model + Status + Compact Metrics + Score + Chevron
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onToggleSelect,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("scoreboard_select_${entry.modelId}")
                    ) {
                        Icon(
                            imageVector = if (isSelected) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                            contentDescription = if (isSelected) "Selected for pool" else "Select for pool",
                            tint = if (isSelected) VoltPrimary else InkMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Text(
                        text = rankText,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                        color = rankAccent,
                        fontWeight = FontWeight.Bold
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = entry.modelId,
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AnimatedScoreboardStatusBadge(status = entry.latestStatus)
                            if (!expanded) {
                                Text(
                                    text = "${entry.avgTtftMs}ms • ${entry.avgTps} t/s",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    text = "${entry.runCount} runs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ScoreArcBadge(
                        score = entry.compositeScore,
                        accentColor = rankAccent
                    )
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse model telemetry" else "Expand model telemetry",
                        tint = InkSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(chevronRotation)
                    )
                }
            }

            // Smooth Collapsible Telemetry Detail Breakdown
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(170)) + fadeOut(tween(130))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = CarbonHairline, thickness = 1.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column {
                                Text("START (TTFT)", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                Text(
                                    text = "${entry.avgTtftMs}ms",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                    color = SignalMint
                                )
                            }
                            Column {
                                Text("SPEED (TPS)", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                Text(
                                    text = "${entry.avgTps}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                    color = VoltPrimary
                                )
                            }
                            Column {
                                Text("UPTIME", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                Text(
                                    text = "${entry.uptimePercent}%",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                    color = if (entry.uptimePercent >= 95.0) InkPrimary else SignalAmber
                                )
                            }
                        }

                        InlineLatencySparkline(
                            samples = entry.recentTtftHistory,
                            modifier = Modifier
                                .width(84.dp)
                                .height(26.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedScoreboardStatusBadge(
    status: HealthStatus,
    modifier: Modifier = Modifier
) {
    val targetForeground = when (status) {
        HealthStatus.HEALTHY -> SignalMint
        HealthStatus.QUOTA_EXHAUSTED -> SignalAmber
        HealthStatus.AUTH_ERROR, HealthStatus.DOWN_TIMEOUT -> SignalCoral
        HealthStatus.UNTESTED -> InkMuted
    }
    val targetBackground = when (status) {
        HealthStatus.HEALTHY -> SignalMintContainer
        HealthStatus.QUOTA_EXHAUSTED -> SignalAmberContainer
        HealthStatus.AUTH_ERROR, HealthStatus.DOWN_TIMEOUT -> SignalCoralContainer
        HealthStatus.UNTESTED -> CarbonSurfaceRaised
    }
    val animatedFg by animateColorAsState(
        targetValue = targetForeground,
        animationSpec = tween(260),
        label = "badge_fg"
    )
    val animatedBg by animateColorAsState(
        targetValue = targetBackground,
        animationSpec = tween(260),
        label = "badge_bg"
    )
    val animatedBorder by animateColorAsState(
        targetValue = targetForeground.copy(alpha = if (status == HealthStatus.UNTESTED) 0.2f else 0.42f),
        animationSpec = tween(260),
        label = "badge_border"
    )

    Surface(
        modifier = modifier.testTag("scoreboard_status_badge_${status.name.lowercase()}"),
        shape = RoundedCornerShape(7.dp),
        color = animatedBg,
        border = BorderStroke(1.dp, animatedBorder)
    ) {
        AnimatedContent(
            targetState = status,
            transitionSpec = {
                (fadeIn(tween(200)) + scaleIn(initialScale = 0.88f, animationSpec = tween(200)))
                    .togetherWith(fadeOut(tween(140)) + scaleOut(targetScale = 0.92f, animationSpec = tween(140)))
                    .using(SizeTransform(clip = false))
            },
            label = "scoreboard_status_transition"
        ) { targetStatus ->
            val labelText = when (targetStatus) {
                HealthStatus.HEALTHY -> "200 OK"
                HealthStatus.QUOTA_EXHAUSTED -> "429 QUOTA"
                HealthStatus.AUTH_ERROR -> "401 AUTH"
                HealthStatus.DOWN_TIMEOUT -> "TIMEOUT"
                HealthStatus.UNTESTED -> "IDLE"
            }
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (targetStatus == HealthStatus.HEALTHY) {
                    LivePulseDot(color = animatedFg, isPulsing = true, size = 5.dp)
                } else {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(animatedFg)
                    )
                }
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.labelSmall,
                    color = animatedFg,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun InlineLatencySparkline(
    samples: List<Long>,
    modifier: Modifier = Modifier
) {
    if (samples.isEmpty()) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.BottomEnd
        ) {
            Text(
                text = "No TTFT runs",
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted
            )
        }
        return
    }
    val maxVal = (samples.maxOrNull() ?: 300L).coerceAtLeast(220L)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        samples.forEachIndexed { idx, ms ->
            val targetRatio = (ms.toFloat() / maxVal.toFloat()).coerceIn(0.2f, 1.0f)
            val animatedRatio by animateFloatAsState(
                targetValue = targetRatio,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "spark_bar_$idx"
            )
            val barColor = when {
                ms <= 185L -> VoltPrimary
                ms <= 265L -> SignalSky
                else -> SignalAmber
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height((26 * animatedRatio).dp)
                    .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                    .background(barColor)
            )
        }
    }
}

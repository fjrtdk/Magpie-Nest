package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CurrencyCode
import com.example.data.GatewayHelloResponse
import com.example.data.GatewayTelemetrySample
import com.example.data.HealthSortMode
import com.example.data.HealthStatus
import com.example.data.HealthStatusFilter
import com.example.data.MagpieModelItem
import com.example.data.ModelPreferenceEntity
import com.example.data.QuotaUsageUiState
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
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberContainer
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SignalCoralContainer
import com.example.ui.theme.SignalMint
import com.example.ui.theme.SignalMintContainer
import com.example.ui.theme.SignalSky
import com.example.ui.theme.VoltContainer
import com.example.ui.theme.VoltInk
import com.example.ui.theme.VoltPrimary
import kotlin.math.roundToInt

private enum class HealthSectionTab {
    ENDPOINTS,
    TELEMETRY_QUOTAS
}

@Composable
private fun CompactGatewayStatusStrip(
    helloStatus: GatewayHelloResponse?,
    totalModels: Int,
    healthyCount: Int,
    errorCount: Int,
    avgLatencyMs: Int,
    liveThroughputTps: Float,
    isSweepRunning: Boolean,
    onRefreshCatalog: () -> Unit,
    onOpenTelemetryTab: () -> Unit
) {
    val isConnected = helloStatus?.connected == true
    val isConnecting = helloStatus == null
    val ledColor = when {
        isConnecting -> SignalAmber
        isConnected -> SignalMint
        else -> SignalCoral
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("compact_gateway_status_strip"),
        shape = RoundedCornerShape(14.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, CarbonHairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenTelemetryTab)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                LivePulseDot(color = ledColor, isPulsing = isConnected, size = 6.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "$healthyCount/$totalModels OK",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                            color = if (healthyCount > 0) VoltPrimary else InkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        if (errorCount > 0) {
                            Text(
                                text = "• $errorCount err",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = SignalCoral,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (avgLatencyMs > 0) {
                            Text(
                                text = "• ${avgLatencyMs}ms",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = InkSecondary
                            )
                        }
                    }
                    Text(
                        text = when {
                            isConnecting -> "Connecting to Magpie..."
                            isConnected -> {
                                val tpsPart = if (liveThroughputTps > 0.1f) " • ${liveThroughputTps.roundToInt()} t/s" else ""
                                "${helloStatus?.latencyMs ?: 0}ms ping$tpsPart • Tap for live charts & quotas"
                            }
                            else -> "Offline • Tap for diagnostics"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                onClick = onRefreshCatalog,
                shape = CircleShape,
                color = CarbonSurfaceRaised,
                border = BorderStroke(1.dp, CarbonHairlineStrong),
                modifier = Modifier
                    .size(34.dp)
                    .testTag("refresh_models_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isSweepRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = VoltPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh /v1/models",
                            tint = InkPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthSweepScreen(
    models: List<MagpieModelItem>,
    allModelsCount: Int,
    managedPreferences: List<ModelPreferenceEntity>,
    showManageModelsSheet: Boolean,
    providers: List<String>,
    selectedProvider: String,
    selectedStatusFilter: HealthStatusFilter,
    selectedSortMode: HealthSortMode,
    searchQuery: String,
    isSweepRunning: Boolean,
    activeProfile: ServerProfileEntity?,
    helloStatus: GatewayHelloResponse?,
    liveThroughputTps: Float,
    activeConnections: Int,
    totalTokensObserved: Long,
    telemetryWindow: List<GatewayTelemetrySample>,
    onSearchChange: (String) -> Unit,
    onProviderSelect: (String) -> Unit,
    onStatusFilterSelect: (HealthStatusFilter) -> Unit,
    onSortModeSelect: (HealthSortMode) -> Unit,
    onProbeSingleModel: (String) -> Unit,
    onToggleDisableModel: (String) -> Unit,
    onRemoveModel: (String) -> Unit,
    onRestoreModel: (String) -> Unit,
    onRestoreAllModels: () -> Unit,
    onSetManageModelsSheetVisible: (Boolean) -> Unit,
    onRefreshCatalog: () -> Unit,
    onOpenServerSettings: () -> Unit,
    onRaceModelInBench: (String) -> Unit,
    quotaUsageState: QuotaUsageUiState = QuotaUsageUiState(),
    currencyCode: CurrencyCode = CurrencyCode.USD,
    onRefreshQuotasUsage: () -> Unit = {},
    onSelectCurrency: (CurrencyCode) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val healthyCount = remember(models) {
        models.count { !it.isDisabled && it.latestStatus == HealthStatus.HEALTHY }
    }
    val quotaCount = remember(models) {
        models.count { !it.isDisabled && it.latestStatus == HealthStatus.QUOTA_EXHAUSTED }
    }
    val errorCount = remember(models) {
        models.count {
            !it.isDisabled && (it.latestStatus == HealthStatus.AUTH_ERROR || it.latestStatus == HealthStatus.DOWN_TIMEOUT)
        }
    }
    val avgLatencyMs = remember(models) {
        val valid = models.filter { !it.isDisabled && it.latestLatencyMs > 0 }
        if (valid.isNotEmpty()) valid.map { it.latestLatencyMs }.average().roundToInt() else 0
    }
    val disabledCount = remember(managedPreferences) {
        managedPreferences.count { it.disabled && !it.removed }
    }
    val removedCount = remember(managedPreferences) {
        managedPreferences.count { it.removed }
    }
    val managedTotal = disabledCount + removedCount

    var activeSection by remember { mutableStateOf(HealthSectionTab.ENDPOINTS) }
    var filtersExpanded by remember { mutableStateOf(false) }
    var groupByProvider by remember { mutableStateOf(false) }
    val collapsedProviders = remember { mutableStateMapOf<String, Boolean>() }
    var pulseAccordionExpanded by remember { mutableStateOf(true) }

    val endpointsListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf {
            activeSection == HealthSectionTab.ENDPOINTS &&
                endpointsListState.firstVisibleItemIndex >= 3
        }
    }
    val activeFilterCount = remember(selectedProvider, selectedSortMode, groupByProvider) {
        var count = 0
        if (!selectedProvider.equals("ALL", ignoreCase = true)) count++
        if (selectedSortMode != HealthSortMode.NAME_ASC) count++
        if (groupByProvider) count++
        count
    }

    val groupedModels = remember(models, groupByProvider) {
        if (!groupByProvider) emptyList()
        else models.groupBy { it.provider.ifBlank { "other" } }
            .entries
            .sortedBy { it.key.lowercase() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Pinned Section Switcher: instant 1-tap toggle between Endpoints list & Live Telemetry/Quotas
        StudioSegmentedControl(
            options = HealthSectionTab.entries,
            selectedOption = activeSection,
            labelProvider = {
                when (it) {
                    HealthSectionTab.ENDPOINTS -> "Endpoints ($allModelsCount)"
                    HealthSectionTab.TELEMETRY_QUOTAS -> "Telemetry & Quotas"
                }
            },
            onSelect = { activeSection = it },
            testTagPrefix = "health_section_tab",
            modifier = Modifier.padding(top = 4.dp)
        )

        // Pinned Fast Search & Status Filter Bar on Endpoints tab (always reachable without scrolling)
        AnimatedVisibility(visible = activeSection == HealthSectionTab.ENDPOINTS && (allModelsCount > 0 || removedCount > 0)) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("health_pinned_filter_bar"),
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
                        placeholder = "Search provider/model or group/<id>...",
                        onQueryChange = {
                            onSearchChange(it)
                            scope.launch { endpointsListState.scrollToItem(0) }
                        },
                        filtersExpanded = filtersExpanded,
                        activeFilterCount = activeFilterCount,
                        onToggleFilters = { filtersExpanded = !filtersExpanded },
                        searchTestTag = "health_search_input",
                        filterButtonTestTag = "health_toggle_filters_button"
                    )

                    // Instant 1-tap Status Filter Strip
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("health_status_filter_row")
                    ) {
                        items(HealthStatusFilter.entries) { filter ->
                            val isSelected = filter == selectedStatusFilter
                            val labelText = if (filter == HealthStatusFilter.DISABLED && disabledCount > 0) {
                                "${filter.label} ($disabledCount)"
                            } else {
                                filter.label
                            }
                            Surface(
                                onClick = {
                                    onStatusFilterSelect(filter)
                                    scope.launch { endpointsListState.scrollToItem(0) }
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = if (isSelected) SignalMintContainer else CarbonBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) SignalMint else CarbonHairline
                                ),
                                modifier = Modifier.testTag("health_status_chip_${filter.name.lowercase()}")
                            ) {
                                Text(
                                    text = labelText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) SignalMint else InkSecondary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = filtersExpanded) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            HorizontalDivider(color = CarbonHairline, thickness = 1.dp)
                            // Provider Filter Row
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.testTag("provider_filter_row")
                            ) {
                                items(providers) { provider ->
                                    val isSelected = provider.equals(selectedProvider, ignoreCase = true)
                                    Surface(
                                        onClick = { onProviderSelect(provider) },
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (isSelected) VoltPrimary else CarbonBg,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) VoltPrimary else CarbonHairline
                                        ),
                                        modifier = Modifier.testTag("provider_chip_${provider.lowercase()}")
                                    ) {
                                        Text(
                                            text = if (provider == "ALL") "All ($allModelsCount)" else provider.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) VoltInk else InkSecondary,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            // Sort Row
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.testTag("health_sort_row")
                            ) {
                                items(HealthSortMode.entries) { sort ->
                                    val isSelected = sort == selectedSortMode
                                    Surface(
                                        onClick = { onSortModeSelect(sort) },
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (isSelected) VoltContainer else CarbonBg,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) VoltPrimary else CarbonHairline
                                        ),
                                        modifier = Modifier.testTag("health_sort_chip_${sort.name.lowercase()}")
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

                            // Provider Accordion Toggle
                            Surface(
                                onClick = { groupByProvider = !groupByProvider },
                                shape = RoundedCornerShape(9.dp),
                                color = if (groupByProvider) VoltContainer else CarbonBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (groupByProvider) VoltPrimary else CarbonHairline
                                ),
                                modifier = Modifier.testTag("health_group_by_provider_toggle")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Layers,
                                        contentDescription = "Group endpoints by provider",
                                        tint = if (groupByProvider) VoltPrimary else InkSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (groupByProvider) "Provider Accordions: ON" else "Group by Provider Accordions",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (groupByProvider) VoltPrimary else InkSecondary,
                                        fontWeight = FontWeight.SemiBold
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
                label = "health_section_crossfade"
            ) { section ->
                when (section) {
                    HealthSectionTab.ENDPOINTS -> {
                        LazyColumn(
                            state = endpointsListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("health_sweep_list"),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 104.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            // 1. Sleek Compact Gateway Status Bar (1-line summary; tap stats for Telemetry & Quotas)
                            item(key = "health_compact_status_bar") {
                                CompactGatewayStatusStrip(
                                    helloStatus = helloStatus,
                                    totalModels = allModelsCount,
                                    healthyCount = healthyCount,
                                    errorCount = errorCount + quotaCount,
                                    avgLatencyMs = avgLatencyMs,
                                    liveThroughputTps = liveThroughputTps,
                                    isSweepRunning = isSweepRunning,
                                    onRefreshCatalog = onRefreshCatalog,
                                    onOpenTelemetryTab = { activeSection = HealthSectionTab.TELEMETRY_QUOTAS }
                                )
                            }

                            if (allModelsCount == 0 && removedCount == 0) {
                                item(key = "health_empty_catalog") {
                                    GatewayEmptyCatalogCard(
                                        activeProfile = activeProfile,
                                        helloStatus = helloStatus,
                                        onConfigureNode = onOpenServerSettings,
                                        onRetry = onRefreshCatalog
                                    )
                                }
                            } else {
                                item(key = "health_visible_manage_strip") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "GATEWAY ENDPOINTS • ${models.size} visible",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkMuted,
                                            fontWeight = FontWeight.SemiBold
                                        )

                                        Surface(
                                            onClick = { onSetManageModelsSheetVisible(true) },
                                            shape = RoundedCornerShape(9.dp),
                                            color = if (managedTotal > 0) SignalAmberContainer else CarbonSurface,
                                            border = BorderStroke(
                                                1.dp,
                                                if (managedTotal > 0) SignalAmber.copy(alpha = 0.45f) else CarbonHairlineStrong
                                            ),
                                            modifier = Modifier.testTag("manage_models_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Tune,
                                                    contentDescription = "Manage models",
                                                    tint = if (managedTotal > 0) SignalAmber else InkPrimary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = if (managedTotal > 0) "Managed ($managedTotal)" else "Manage",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (managedTotal > 0) SignalAmber else InkPrimary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }

                                if (models.isEmpty()) {
                                    item(key = "health_no_match_empty") {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(16.dp),
                                            color = CarbonSurface,
                                            border = BorderStroke(1.dp, CarbonHairline)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "No endpoints match the current search, provider, or status filter.",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = InkSecondary
                                                )
                                                if (removedCount > 0) {
                                                    OutlinedButton(
                                                        onClick = { onSetManageModelsSheetVisible(true) },
                                                        shape = RoundedCornerShape(10.dp),
                                                        border = BorderStroke(1.dp, SignalAmber)
                                                    ) {
                                                        Text("View $removedCount Removed Models", color = SignalAmber)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else if (groupByProvider) {
                                    groupedModels.forEach { (provider, providerModels) ->
                                        val isExpanded = collapsedProviders[provider] != true
                                        val okCount = providerModels.count { !it.isDisabled && it.latestStatus == HealthStatus.HEALTHY }
                                        item(key = "health_provider_hdr_$provider") {
                                            StudioAccordionGroupHeader(
                                                title = provider,
                                                count = providerModels.size,
                                                summaryText = "$okCount/${providerModels.size} OK",
                                                expanded = isExpanded,
                                                onToggle = { collapsedProviders[provider] = isExpanded },
                                                accentColor = if (okCount > 0) SignalMint else SignalAmber,
                                                testTagName = "health_provider_accordion_${provider.lowercase()}"
                                            )
                                        }
                                        if (isExpanded) {
                                            items(providerModels, key = { "grp_${provider}_${it.id}" }) { model ->
                                                InstrumentHealthRow(
                                                    model = model,
                                                    onProbe = { onProbeSingleModel(model.id) },
                                                    onSendToBench = { onRaceModelInBench(model.id) },
                                                    onToggleDisable = { onToggleDisableModel(model.id) },
                                                    onRemoveModel = { onRemoveModel(model.id) }
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    items(models, key = { it.id }) { model ->
                                        InstrumentHealthRow(
                                            model = model,
                                            onProbe = { onProbeSingleModel(model.id) },
                                            onSendToBench = { onRaceModelInBench(model.id) },
                                            onToggleDisable = { onToggleDisableModel(model.id) },
                                            onRemoveModel = { onRemoveModel(model.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HealthSectionTab.TELEMETRY_QUOTAS -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("health_telemetry_list"),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 104.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item(key = "telemetry_pulse_hero") {
                                StudioAccordionCard(
                                    eyebrow = "GATEWAY PULSE TELEMETRY",
                                    title = if (helloStatus?.connected == true) {
                                        "${helloStatus.name} (${helloStatus.latencyMs}ms)"
                                    } else if (helloStatus == null) {
                                        "Connecting to Magpie..."
                                    } else {
                                        "Gateway Offline"
                                    },
                                    subtitle = "$healthyCount/$allModelsCount OK • ${if (avgLatencyMs > 0) "${avgLatencyMs}ms avg" else "No probes"} • ${errorCount + quotaCount} alerts",
                                    expanded = pulseAccordionExpanded,
                                    onToggle = { pulseAccordionExpanded = !pulseAccordionExpanded },
                                    leadingIcon = Icons.Default.MonitorHeart,
                                    accentColor = if (helloStatus?.connected == true) SignalMint else SignalCoral,
                                    accentContainer = if (helloStatus?.connected == true) SignalMintContainer else SignalCoralContainer,
                                    headerTestTag = "health_pulse_accordion_toggle",
                                    cardTestTag = "gateway_telemetry_hero_accordion"
                                ) {
                                    TelemetryPulseDashboardCard(
                                        activeProfile = activeProfile,
                                        helloStatus = helloStatus,
                                        totalModels = allModelsCount,
                                        healthyCount = healthyCount,
                                        quotaCount = quotaCount,
                                        errorCount = errorCount,
                                        avgLatencyMs = avgLatencyMs,
                                        isSweepRunning = isSweepRunning,
                                        onRefreshCatalog = onRefreshCatalog
                                    )
                                }
                            }

                            item(key = "live_gateway_telemetry") {
                                LiveGatewayTelemetryCard(
                                    liveThroughputTps = liveThroughputTps,
                                    activeConnections = activeConnections,
                                    totalTokensObserved = totalTokensObserved,
                                    telemetryWindow = telemetryWindow,
                                    isGatewayConnected = helloStatus?.connected == true
                                )
                            }

                            item(key = "quota_usage_analytics") {
                                QuotaUsagePanel(
                                    state = quotaUsageState,
                                    currencyCode = currencyCode,
                                    isGatewayConnected = helloStatus?.connected == true,
                                    onRefresh = onRefreshQuotasUsage,
                                    onSelectCurrency = onSelectCurrency,
                                    onConfigurePaths = onOpenServerSettings
                                )
                            }
                        }
                    }
                }
            }

            ScrollToTopFloatingChip(
                visible = showScrollToTop,
                onClick = { scope.launch { endpointsListState.animateScrollToItem(0) } },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 16.dp)
            )
        }
    }

    if (showManageModelsSheet) {
        ModalBottomSheet(
            onDismissRequest = { onSetManageModelsSheetVisible(false) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CarbonSurfaceModal,
            contentColor = InkPrimary
        ) {
            ManageModelsBottomSheetContent(
                preferences = managedPreferences,
                onRestoreModel = onRestoreModel,
                onToggleDisable = onToggleDisableModel,
                onRestoreAll = onRestoreAllModels,
                onClose = { onSetManageModelsSheetVisible(false) }
            )
        }
    }
}

@Composable
private fun ManageModelsBottomSheetContent(
    preferences: List<ModelPreferenceEntity>,
    onRestoreModel: (String) -> Unit,
    onToggleDisable: (String) -> Unit,
    onRestoreAll: () -> Unit,
    onClose: () -> Unit
) {
    val activeRules = remember(preferences) {
        preferences.filter { it.disabled || it.removed }.sortedBy { it.modelId.lowercase() }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Manage Models",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
                Text(
                    text = "Disabled models are skipped in sweeps & benchmarks; removed models are hidden from all views.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close manage models sheet",
                    tint = InkSecondary
                )
            }
        }

        if (activeRules.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CarbonBg,
                border = BorderStroke(1.dp, CarbonHairline)
            ) {
                Text(
                    text = "All discovered models are currently enabled. Tap the menu icon on any model row to disable or remove it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                activeRules.forEach { pref ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("managed_model_row_${pref.modelId}"),
                        shape = RoundedCornerShape(12.dp),
                        color = CarbonBg,
                        border = BorderStroke(1.dp, CarbonHairline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = pref.modelId,
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TelemetryPill(
                                    text = if (pref.removed) "REMOVED" else "DISABLED",
                                    textColor = if (pref.removed) SignalCoral else SignalAmber,
                                    backgroundColor = if (pref.removed) SignalCoralContainer else SignalAmberContainer
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    if (pref.removed) onRestoreModel(pref.modelId)
                                    else onToggleDisable(pref.modelId)
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, SignalMint),
                                modifier = Modifier.testTag("restore_model_${pref.modelId}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Restore,
                                    contentDescription = "Restore model",
                                    tint = SignalMint,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (pref.removed) "Restore" else "Enable",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SignalMint,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onRestoreAll,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("restore_all_models_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VoltPrimary,
                    contentColor = VoltInk
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Restore,
                    contentDescription = "Restore all",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Restore All (${activeRules.size}) Models",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun GatewayEmptyCatalogCard(
    activeProfile: ServerProfileEntity?,
    helloStatus: GatewayHelloResponse?,
    onConfigureNode: () -> Unit,
    onRetry: () -> Unit
) {
    val baseUrl = activeProfile?.gatewayBaseUrl ?: "http://127.0.0.1:3425"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("health_empty_catalog_card"),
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
                        contentDescription = "Gateway node",
                        tint = VoltPrimary,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "No Live Models Loaded",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary
                    )
                    Text(
                        text = "Target: $baseUrl/v1/models",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = InkMuted
                    )
                }
            }

            Text(
                text = if (helloStatus?.connected == true) {
                    "Connected to Magpie gateway, but /v1/models returned an empty list. Configure providers on your Magpie server and refresh."
                } else {
                    "Connect to a running Magpie gateway over LAN, Tailscale, or local Termux to fetch live models and run concurrent health sweeps."
                },
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onConfigureNode,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("empty_configure_node_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VoltPrimary,
                        contentColor = VoltInk
                    )
                ) {
                    Text(
                        text = "Configure Node",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onRetry,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("empty_retry_connect_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CarbonHairlineStrong)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Retry",
                        tint = InkPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Retry",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryPulseDashboardCard(
    activeProfile: ServerProfileEntity?,
    helloStatus: GatewayHelloResponse?,
    totalModels: Int,
    healthyCount: Int,
    quotaCount: Int,
    errorCount: Int,
    avgLatencyMs: Int,
    isSweepRunning: Boolean,
    onRefreshCatalog: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gateway_telemetry_hero_card"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        val isConnected = helloStatus?.connected == true
        val isConnecting = helloStatus == null
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = when {
                            isConnecting -> "Connecting..."
                            isConnected -> {
                                val versionSuffix = helloStatus?.version?.takeIf { it.isNotBlank() && it != "unknown" }
                                    ?.let { " v$it" } ?: ""
                                "${helloStatus?.name ?: "magpie"}$versionSuffix"
                            }
                            else -> "Gateway Offline"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (!isConnecting && !isConnected) SignalCoral else InkPrimary
                    )
                    TelemetryPill(
                        text = when {
                            isConnecting -> "HANDSHAKE"
                            isConnected -> "${helloStatus?.latencyMs ?: 0}ms ping"
                            else -> "OFFLINE"
                        },
                        textColor = when {
                            isConnecting -> SignalAmber
                            isConnected -> SignalMint
                            else -> SignalCoral
                        },
                        backgroundColor = when {
                            isConnecting -> SignalAmberContainer
                            isConnected -> SignalMintContainer
                            else -> SignalCoralContainer
                        },
                        borderColor = when {
                            isConnecting -> SignalAmber.copy(alpha = 0.25f)
                            isConnected -> SignalMint.copy(alpha = 0.25f)
                            else -> SignalCoral.copy(alpha = 0.25f)
                        }
                    )
                }
                if (!isConnecting && !isConnected && !helloStatus?.message.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = helloStatus?.message.orEmpty(),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = SignalCoral,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                onClick = onRefreshCatalog,
                shape = CircleShape,
                color = CarbonSurfaceRaised,
                border = BorderStroke(1.dp, CarbonHairlineStrong),
                modifier = Modifier
                    .size(40.dp)
                    .testTag("refresh_models_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isSweepRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = VoltPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh /v1/models",
                            tint = InkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "$healthyCount",
                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = MonoFontFamily),
                        color = if (healthyCount > 0) VoltPrimary else InkMuted
                    )
                    Text(
                        text = "/$totalModels",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                        color = InkMuted,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
                Text(
                    text = "ENDPOINTS HEALTHY",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary
                )
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .padding(horizontal = 16.dp)
            ) {
                val midY = size.height * 0.55f
                val w = size.width
                drawLine(
                    color = CarbonHairline,
                    start = Offset(0f, midY),
                    end = Offset(w, midY),
                    strokeWidth = 1.dp.toPx()
                )
                if (isConnected) {
                    val path = Path().apply {
                        moveTo(0f, midY)
                        lineTo(w * 0.22f, midY)
                        lineTo(w * 0.30f, midY - size.height * 0.22f)
                        lineTo(w * 0.38f, midY + size.height * 0.30f)
                        lineTo(w * 0.48f, midY - size.height * 0.48f)
                        lineTo(w * 0.58f, midY + size.height * 0.22f)
                        lineTo(w * 0.66f, midY)
                        lineTo(w, midY)
                    }
                    drawPath(
                        path = path,
                        color = VoltPrimary,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                } else {
                    drawLine(
                        color = if (isConnecting) SignalAmber else SignalCoral.copy(alpha = 0.6f),
                        start = Offset(0f, midY),
                        end = Offset(w, midY),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (avgLatencyMs > 0) "${avgLatencyMs}ms" else "--",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily),
                    color = InkPrimary
                )
                Text(
                    text = "MEAN TTFT",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary
                )
            }
        }

        HorizontalDivider(color = CarbonHairline, thickness = 1.dp)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusCountLabel(label = "429 QUOTA", count = quotaCount, color = SignalAmber)
                StatusCountLabel(label = "ERR/DOWN", count = errorCount, color = SignalCoral)
            }
            Text(
                text = "PORT :${activeProfile?.gatewayPort ?: 3425} • 4x PARALLEL",
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted
            )
        }
    }
}

@Composable
private fun StatusCountLabel(label: String, count: Int, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (count > 0) color else InkMuted)
        )
        Text(
            text = "$count $label",
            style = MaterialTheme.typography.labelSmall,
            color = if (count > 0) color else InkMuted,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun InstrumentHealthRow(
    model: MagpieModelItem,
    onProbe: () -> Unit,
    onSendToBench: () -> Unit,
    onToggleDisable: () -> Unit,
    onRemoveModel: () -> Unit
) {
    var errorExpanded by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }

    val (statusColor, statusBg, shortStatus) = if (model.isDisabled) {
        Triple(SignalAmber, SignalAmberContainer, "DISABLED")
    } else {
        when (model.latestStatus) {
            HealthStatus.HEALTHY -> Triple(SignalMint, SignalMintContainer, "200 OK")
            HealthStatus.QUOTA_EXHAUSTED -> Triple(SignalAmber, SignalAmberContainer, "429 QUOTA")
            HealthStatus.AUTH_ERROR -> Triple(SignalCoral, SignalCoralContainer, "401 AUTH")
            HealthStatus.DOWN_TIMEOUT -> Triple(SignalCoral, SignalCoralContainer, "TIMEOUT")
            HealthStatus.UNTESTED -> Triple(InkMuted, CarbonSurfaceRaised, "IDLE")
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (model.isDisabled) 0.68f else 1f)
            .testTag("health_model_card_${model.id}"),
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurface,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                model.isProbing -> VoltPrimary
                model.isDisabled -> SignalAmber.copy(alpha = 0.35f)
                else -> CarbonHairline
            }
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .height(42.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (model.isProbing) VoltPrimary else statusColor)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (model.isGroup) {
                            Icon(
                                imageVector = Icons.Default.Hub,
                                contentDescription = "Routing Group",
                                tint = SignalSky,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = model.id,
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = model.provider.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (model.isGroup) SignalSky else InkMuted
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                        Surface(
                            color = statusBg,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (model.isProbing) "PROBING" else shortStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (model.isProbing) VoltPrimary else statusColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (model.latestLatencyMs > 0) "${model.latestLatencyMs}ms" else "--",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                        color = if (!model.isDisabled && model.latestStatus == HealthStatus.HEALTHY) InkPrimary else statusColor,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!model.isDisabled) {
                            Surface(
                                onClick = onSendToBench,
                                shape = RoundedCornerShape(8.dp),
                                color = CarbonSurfaceRaised,
                                border = BorderStroke(1.dp, CarbonHairline),
                                modifier = Modifier.testTag("bench_shortcut_${model.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Speed,
                                    contentDescription = "Open in Arena Benchmark",
                                    tint = InkSecondary,
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .size(15.dp)
                                )
                            }

                            Surface(
                                onClick = onProbe,
                                enabled = !model.isProbing,
                                shape = RoundedCornerShape(8.dp),
                                color = VoltContainer,
                                border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("probe_button_${model.id}")
                            ) {
                                Box(modifier = Modifier.padding(6.dp)) {
                                    if (model.isProbing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(15.dp),
                                            strokeWidth = 1.8.dp,
                                            color = VoltPrimary
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "Probe model",
                                            tint = VoltPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Box {
                            Surface(
                                onClick = { menuExpanded = true },
                                shape = RoundedCornerShape(8.dp),
                                color = CarbonSurfaceRaised,
                                border = BorderStroke(1.dp, CarbonHairline),
                                modifier = Modifier.testTag("model_actions_menu_${model.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Manage model actions",
                                    tint = InkSecondary,
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .size(15.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                modifier = Modifier.background(CarbonSurfaceRaised)
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (model.isDisabled) "Enable Model" else "Disable Model",
                                            color = if (model.isDisabled) SignalMint else SignalAmber
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (model.isDisabled) Icons.Default.CheckCircle else Icons.Default.Block,
                                            contentDescription = null,
                                            tint = if (model.isDisabled) SignalMint else SignalAmber,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onToggleDisable()
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Remove Model",
                                            color = SignalCoral
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = null,
                                            tint = SignalCoral,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onRemoveModel()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (!model.rawErrorPayload.isNullOrBlank()) {
                HorizontalDivider(color = CarbonHairline, thickness = 1.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CarbonBg.copy(alpha = 0.55f))
                        .clickable { errorExpanded = !errorExpanded }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                        .testTag("expand_error_${model.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (errorExpanded) "HIDE RAW DIAGNOSTIC JSON" else "INSPECT RAW ERROR PAYLOAD (${model.latestHttpCode})",
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = if (errorExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle raw payload",
                            tint = statusColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    AnimatedVisibility(visible = errorExpanded) {
                        Text(
                            text = model.rawErrorPayload,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

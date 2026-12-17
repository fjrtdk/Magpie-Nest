package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.rotate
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BenchmarkRecordEntity
import com.example.data.CloudSyncStatus
import com.example.data.HealthCheckRecordEntity
import com.example.data.HealthStatus
import com.example.data.HistorySortMode
import com.example.data.HistoryTabMode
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
import com.example.ui.theme.VoltContainer
import com.example.ui.theme.VoltInk
import com.example.ui.theme.VoltPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    userEmail: String?,
    syncStatus: CloudSyncStatus,
    tabMode: HistoryTabMode,
    searchQuery: String,
    providers: List<String>,
    selectedProvider: String,
    sortMode: HistorySortMode,
    benchmarks: List<BenchmarkRecordEntity>,
    healthChecks: List<HealthCheckRecordEntity>,
    onSelectTabMode: (HistoryTabMode) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectProvider: (String) -> Unit,
    onSelectSort: (HistorySortMode) -> Unit,
    onSyncNow: () -> Unit,
    onOpenAccountSheet: () -> Unit,
    onDeleteBenchmark: (BenchmarkRecordEntity) -> Unit,
    onDeleteHealthCheck: (HealthCheckRecordEntity) -> Unit,
    onRerunBenchmark: (BenchmarkRecordEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormatter = remember { SimpleDateFormat("MMM dd • HH:mm:ss", Locale.US) }
    var filtersExpanded by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 3 }
    }
    val activeFilterCount = remember(selectedProvider, sortMode) {
        var count = 0
        if (!selectedProvider.equals("ALL", ignoreCase = true)) count++
        if (sortMode != HistorySortMode.NEWEST) count++
        count
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Pinned Benchmarks vs Health Probes Segmented Toggle (always 1 tap away)
        StudioSegmentedControl(
            options = HistoryTabMode.entries,
            selectedOption = tabMode,
            labelProvider = {
                when (it) {
                    HistoryTabMode.BENCHMARKS -> "Benchmarks (${benchmarks.size})"
                    HistoryTabMode.HEALTH_PROBES -> "Health Probes (${healthChecks.size})"
                }
            },
            onSelect = {
                onSelectTabMode(it)
                scope.launch { listState.scrollToItem(0) }
            },
            testTagPrefix = "history_tab_mode",
            modifier = Modifier.padding(top = 4.dp)
        )

        // Pinned Fast Search + Collapsible Provider/Sort Drawer (never scrolls away)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("history_pinned_filter_bar"),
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
                    placeholder = "Filter by model, preset, or prompt...",
                    onQueryChange = {
                        onSearchChange(it)
                        scope.launch { listState.scrollToItem(0) }
                    },
                    filtersExpanded = filtersExpanded,
                    activeFilterCount = activeFilterCount,
                    onToggleFilters = { filtersExpanded = !filtersExpanded },
                    searchTestTag = "history_search_input",
                    filterButtonTestTag = "history_toggle_filters_button"
                )

                AnimatedVisibility(visible = filtersExpanded) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        HorizontalDivider(color = CarbonHairline, thickness = 1.dp)
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.testTag("history_provider_filter_row")
                        ) {
                            items(providers) { provider ->
                                val isSelected = provider.equals(selectedProvider, ignoreCase = true)
                                Surface(
                                    onClick = { onSelectProvider(provider) },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isSelected) VoltPrimary else CarbonBg,
                                    border = BorderStroke(1.dp, if (isSelected) VoltPrimary else CarbonHairline),
                                    modifier = Modifier.testTag("history_provider_chip_${provider.lowercase()}")
                                ) {
                                    Text(
                                        text = if (provider == "ALL") "All Providers" else provider.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) VoltInk else InkSecondary,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        val availableSorts = remember(tabMode) {
                            if (tabMode == HistoryTabMode.BENCHMARKS) {
                                HistorySortMode.entries
                            } else {
                                listOf(HistorySortMode.NEWEST, HistorySortMode.OLDEST, HistorySortMode.FASTEST)
                            }
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.testTag("history_sort_row")
                        ) {
                            items(availableSorts) { option ->
                                val isSelected = option == sortMode
                                Surface(
                                    onClick = { onSelectSort(option) },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isSelected) SignalMintContainer else CarbonBg,
                                    border = BorderStroke(1.dp, if (isSelected) SignalMint else CarbonHairline),
                                    modifier = Modifier.testTag("history_sort_chip_${option.name.lowercase()}")
                                ) {
                                    Text(
                                        text = "Sort: ${option.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) SignalMint else InkSecondary,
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
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("history_screen_list"),
                contentPadding = PaddingValues(top = 2.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                // 1. Compact Cloud Sync Strip
                item(key = "history_cloud_sync") {
                    CloudSyncHistoryBanner(
                        userEmail = userEmail,
                        syncStatus = syncStatus,
                        onSyncNow = onSyncNow,
                        onOpenAccountSheet = onOpenAccountSheet
                    )
                }

                // 2. Records List or Empty State
                if (tabMode == HistoryTabMode.BENCHMARKS) {
                    if (benchmarks.isEmpty()) {
                        item(key = "history_empty_bm") {
                            HistoryEmptyCard(
                                title = "No Benchmark Runs Logged",
                                subtitle = "Run live SSE comparisons in the Bench tab. Every completed run is recorded locally and optionally synced to your Google account."
                            )
                        }
                    } else {
                        items(benchmarks, key = { "bm_${it.id}_${it.timestamp}" }) { record ->
                            BenchmarkHistoryItemCard(
                                record = record,
                                formattedTime = dateFormatter.format(Date(record.timestamp)),
                                onRerun = { onRerunBenchmark(record) },
                                onDelete = { onDeleteBenchmark(record) }
                            )
                        }
                    }
                } else {
                    if (healthChecks.isEmpty()) {
                        item(key = "history_empty_hc") {
                            HistoryEmptyCard(
                                title = "No Health Probes Logged",
                                subtitle = "Run a Health Sweep or single endpoint probe from the Health tab to build an availability log."
                            )
                        }
                    } else {
                        items(healthChecks, key = { "hc_${it.id}_${it.timestamp}" }) { record ->
                            HealthHistoryItemCard(
                                record = record,
                                formattedTime = dateFormatter.format(Date(record.timestamp)),
                                onDelete = { onDeleteHealthCheck(record) }
                            )
                        }
                    }
                }
            }

            ScrollToTopFloatingChip(
                visible = showScrollToTop,
                onClick = { scope.launch { listState.animateScrollToItem(0) } },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 16.dp)
            )
        }
    }
}

@Composable
private fun CloudSyncHistoryBanner(
    userEmail: String?,
    syncStatus: CloudSyncStatus,
    onSyncNow: () -> Unit,
    onOpenAccountSheet: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_cloud_sync_card"),
        shape = RoundedCornerShape(18.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, CarbonHairline)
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = VoltContainer
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = "Google Cloud Sync",
                            tint = VoltPrimary,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (userEmail != null) "Cloud Telemetry History" else "Local Telemetry History",
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary
                        )
                        Text(
                            text = userEmail ?: "Local-only • Tap Account for optional Google Sync",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = SignalSky,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = if (userEmail != null) onSyncNow else onOpenAccountSheet,
                        enabled = !syncStatus.isSyncing,
                        shape = RoundedCornerShape(10.dp),
                        color = VoltContainer,
                        border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("history_sync_now_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (syncStatus.isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(13.dp),
                                    strokeWidth = 1.8.dp,
                                    color = VoltPrimary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.CloudSync,
                                    contentDescription = "Sync now",
                                    tint = VoltPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = if (syncStatus.isSyncing) "Syncing" else "Sync",
                                style = MaterialTheme.typography.labelSmall,
                                color = VoltPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenAccountSheet,
                        shape = RoundedCornerShape(10.dp),
                        color = CarbonSurfaceRaised,
                        border = BorderStroke(1.dp, CarbonHairlineStrong),
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("history_open_account_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = "Account settings",
                                tint = InkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BenchmarkHistoryItemCard(
    record: BenchmarkRecordEntity,
    formattedTime: String,
    onRerun: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .testTag("history_benchmark_card_${record.id}"),
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, CarbonHairline)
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.modelId,
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${record.presetName} • $formattedTime",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TelemetryPill(
                        text = record.provider.uppercase(),
                        textColor = SignalSky,
                        backgroundColor = CarbonSurfaceRaised
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Toggle details",
                        tint = InkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HistoryMetricCol("TTFT", "${record.ttftMs}ms", SignalMint)
                HistoryMetricCol("TPS", "${record.tps} t/s", VoltPrimary)
                HistoryMetricCol("TOKENS", "${record.tokenCount}", InkPrimary)
                HistoryMetricCol("TOTAL", "${record.totalTimeMs}ms", InkSecondary)
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = CarbonHairline, thickness = 1.dp)

                    Surface(
                        color = CarbonBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CarbonHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "PROMPT",
                                style = MaterialTheme.typography.labelSmall,
                                color = VoltPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = record.promptText,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                            if (record.outputText.isNotBlank()) {
                                HorizontalDivider(color = CarbonHairline, thickness = 1.dp)
                                Text(
                                    text = "OUTPUT PREVIEW",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SignalMint,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = record.outputText.take(360),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                    color = InkPrimary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRerun,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("rerun_benchmark_${record.id}"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.6f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Re-run in Bench",
                                tint = VoltPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Load in Bench",
                                style = MaterialTheme.typography.labelMedium,
                                color = VoltPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("delete_benchmark_${record.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete benchmark record",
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

@Composable
private fun HealthHistoryItemCard(
    record: HealthCheckRecordEntity,
    formattedTime: String,
    onDelete: () -> Unit
) {
    var expanded by remember(record.id) { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(180),
        label = "health_history_chevron"
    )
    val status = runCatching { HealthStatus.valueOf(record.status) }.getOrDefault(HealthStatus.UNTESTED)
    val (statusColor, statusBg) = when (status) {
        HealthStatus.HEALTHY -> SignalMint to SignalMintContainer
        HealthStatus.QUOTA_EXHAUSTED -> SignalAmber to SignalAmberContainer
        HealthStatus.AUTH_ERROR, HealthStatus.DOWN_TIMEOUT -> SignalCoral to SignalCoralContainer
        HealthStatus.UNTESTED -> InkMuted to CarbonSurfaceRaised
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .testTag("history_health_card_${record.id}"),
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, if (expanded) statusColor.copy(alpha = 0.35f) else CarbonHairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .height(36.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(statusColor)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = record.modelId,
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TelemetryPill(
                            text = "${record.httpCode} ${status.label}",
                            textColor = statusColor,
                            backgroundColor = statusBg
                        )
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Text(
                    text = "${record.latencyMs}ms",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold
                )

                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse probe details" else "Expand probe details",
                    tint = InkSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(chevronRotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                exit = shrinkVertically(tween(150)) + fadeOut(tween(120))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = CarbonHairline, thickness = 1.dp)
                    val detailPayload = record.rawErrorPayload?.takeIf { it.isNotBlank() }
                        ?: record.responseSnippet?.takeIf { it.isNotBlank() }
                        ?: "HTTP ${record.httpCode} • Provider: ${record.provider.uppercase()} • Measured ${record.latencyMs}ms"
                    Surface(
                        color = CarbonBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CarbonHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = detailPayload.take(360),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                            color = if (!record.rawErrorPayload.isNullOrBlank()) SignalCoral else InkSecondary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = onDelete,
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(1.dp, SignalCoral.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("delete_health_${record.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete probe record",
                                tint = SignalCoral,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Delete Log",
                                style = MaterialTheme.typography.labelSmall,
                                color = SignalCoral,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryMetricCol(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = InkMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun HistoryEmptyCard(
    title: String,
    subtitle: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_empty_card"),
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = "Empty history",
                    tint = VoltPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
        }
    }
}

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AnalyticsMetricMode
import com.example.data.ModelScoreboardEntry
import com.example.data.ModelTrendSeries
import com.example.ui.theme.CarbonBg
import com.example.ui.theme.CarbonHairline
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonSurfaceRaised
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SignalMint
import com.example.ui.theme.SignalMintContainer
import com.example.ui.theme.SignalSky
import com.example.ui.theme.SignalViolet
import com.example.ui.theme.VoltContainer
import com.example.ui.theme.VoltPrimary
import com.patrykandpatrick.vico.compose.axis.horizontal.rememberBottomAxis
import com.patrykandpatrick.vico.compose.axis.vertical.rememberStartAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.line.lineChart
import com.patrykandpatrick.vico.compose.chart.line.lineSpec
import com.patrykandpatrick.vico.compose.m3.style.m3ChartStyle
import com.patrykandpatrick.vico.compose.style.ProvideChartStyle
import com.patrykandpatrick.vico.core.axis.AxisPosition
import com.patrykandpatrick.vico.core.axis.formatter.AxisValueFormatter
import com.patrykandpatrick.vico.core.entry.ChartEntryModelProducer
import com.patrykandpatrick.vico.core.entry.FloatEntry
import com.patrykandpatrick.vico.core.entry.entryOf

private val StudioChartPalette = listOf(
    VoltPrimary,
    SignalAmber,
    SignalSky,
    SignalMint,
    SignalViolet,
    SignalCoral,
    Color(0xFF2DD4BF),
    Color(0xFFF472B6)
)

fun seriesColorForIndex(index: Int): Color =
    StudioChartPalette[index % StudioChartPalette.size]

@Composable
fun PerformanceAnalytics24hCard(
    allEntries: List<ModelScoreboardEntry>,
    selectedModels: Set<String>,
    trendSeries: List<ModelTrendSeries>,
    metricMode: AnalyticsMetricMode,
    onSelectMetricMode: (AnalyticsMetricMode) -> Unit,
    onToggleModelSelection: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val plottableSeries = remember(trendSeries) {
        trendSeries.filter { it.points.size >= 2 }
    }
    val timeLabels = remember(plottableSeries) {
        plottableSeries.maxByOrNull { it.points.size }?.points?.map { it.timeLabel }.orEmpty()
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("scoreboard_analytics_24h_card"),
        shape = RoundedCornerShape(20.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, CarbonHairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Minimalist Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "24-Hour Telemetry Trends",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
                    )
                    Text(
                        text = "Recorded TTFT & TPS curves from live benchmark runs",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }

                TelemetryPill(
                    text = "24H WINDOW",
                    textColor = VoltPrimary,
                    backgroundColor = VoltContainer,
                    borderColor = VoltPrimary.copy(alpha = 0.35f)
                )
            }

            // Segmented Control for TTFT / TPS / Dual
            StudioSegmentedControl(
                options = AnalyticsMetricMode.entries,
                selectedOption = metricMode,
                labelProvider = {
                    when (it) {
                        AnalyticsMetricMode.TTFT -> "TTFT (ms)"
                        AnalyticsMetricMode.TPS -> "TPS (t/s)"
                        AnalyticsMetricMode.BOTH -> "Dual View"
                    }
                },
                onSelect = onSelectMetricMode,
                testTagPrefix = "analytics_mode_chip"
            )

            // Single-row horizontally scrollable series toggle pills (never pushes charts off-screen)
            if (allEntries.isNotEmpty()) {
                val orderedEntries = remember(allEntries, selectedModels, trendSeries) {
                    allEntries.sortedByDescending { entry ->
                        val plotted = trendSeries.any { it.modelId == entry.modelId }
                        val selected = selectedModels.contains(entry.modelId)
                        when {
                            selected && plotted -> 3
                            selected -> 2
                            plotted -> 1
                            else -> 0
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionEyebrow(
                        title = "Plotted Models",
                        trailing = "${trendSeries.size} active • Swipe ->"
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("chart_models_horizontal_row")
                    ) {
                        items(orderedEntries, key = { it.modelId }) { entry ->
                            val seriesIndex = trendSeries.indexOfFirst { it.modelId == entry.modelId }
                            val isSelected = selectedModels.contains(entry.modelId) || seriesIndex >= 0
                            val dotColor = if (seriesIndex >= 0) seriesColorForIndex(seriesIndex) else InkMuted

                            Surface(
                                onClick = { onToggleModelSelection(entry.modelId) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) dotColor.copy(alpha = 0.14f) else CarbonSurfaceRaised,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) dotColor.copy(alpha = 0.65f) else CarbonHairline
                                ),
                                modifier = Modifier.testTag("chart_model_chip_${entry.modelId}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) dotColor else InkMuted)
                                    )
                                    Text(
                                        text = entry.modelId.substringAfter("/"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) InkPrimary else InkSecondary,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (plottableSeries.isNotEmpty()) {
                if (metricMode == AnalyticsMetricMode.TTFT || metricMode == AnalyticsMetricMode.BOTH) {
                    VicoStudioChartPanel(
                        title = "TTFT Latency",
                        subtitle = "Lower is faster • milliseconds",
                        unitSuffix = "ms",
                        trendSeries = plottableSeries,
                        timeLabels = timeLabels,
                        valueSelector = { it.ttftMs },
                        testTagName = "vico_ttft_24h_chart"
                    )
                }

                if (metricMode == AnalyticsMetricMode.TPS || metricMode == AnalyticsMetricMode.BOTH) {
                    VicoStudioChartPanel(
                        title = "Token Throughput",
                        subtitle = "Higher is faster • tokens/sec",
                        unitSuffix = "t/s",
                        trendSeries = plottableSeries,
                        timeLabels = timeLabels,
                        valueSelector = { it.tps },
                        testTagName = "vico_tps_24h_chart"
                    )
                }
            } else {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("analytics_empty_state_card"),
                    color = CarbonBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CarbonHairline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (trendSeries.isEmpty()) {
                                "No 24-Hour Benchmark Data Yet"
                            } else {
                                "Need 2+ Runs to Plot Trend Curves"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary
                        )
                        Text(
                            text = if (trendSeries.isEmpty()) {
                                "Run live SSE benchmarks in the Bench tab to record real TTFT and TPS history."
                            } else {
                                "At least 2 completed benchmark runs per model within 24 hours are required to render line curves."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
            }

            if (trendSeries.isNotEmpty()) {
                var summaryExpanded by remember { mutableStateOf(trendSeries.size <= 3) }
                StudioAccordionGroupHeader(
                    title = "24h Series Summary",
                    count = trendSeries.size,
                    summaryText = "AVG TTFT / TPS",
                    expanded = summaryExpanded,
                    onToggle = { summaryExpanded = !summaryExpanded },
                    accentColor = VoltPrimary,
                    testTagName = "analytics_summary_accordion_toggle"
                )
                AnimatedVisibility(
                    visible = summaryExpanded,
                    enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CarbonBg,
                        border = BorderStroke(1.dp, CarbonHairline)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            trendSeries.forEachIndexed { idx, series ->
                                if (idx > 0) {
                                    HorizontalDivider(color = CarbonHairline, thickness = 1.dp)
                                }
                                SeriesDeltaTableRow(
                                    series = series,
                                    color = seriesColorForIndex(idx)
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
private fun VicoStudioChartPanel(
    title: String,
    subtitle: String,
    unitSuffix: String,
    trendSeries: List<ModelTrendSeries>,
    timeLabels: List<String>,
    valueSelector: (com.example.data.TrendPoint24h) -> Float,
    testTagName: String
) {
    val lineSpecs = remember(trendSeries) {
        trendSeries.mapIndexed { idx, _ ->
            lineSpec(
                lineColor = seriesColorForIndex(idx),
                lineThickness = 2.75.dp
            )
        }
    }

    val modelProducer = remember(trendSeries, unitSuffix) {
        val entriesList: List<List<FloatEntry>> = trendSeries.map { series ->
            series.points.mapIndexed { ptIdx, pt ->
                entryOf(ptIdx.toFloat(), valueSelector(pt))
            }
        }
        ChartEntryModelProducer(entriesList)
    }

    val bottomAxisFormatter = remember(timeLabels) {
        AxisValueFormatter<AxisPosition.Horizontal.Bottom> { value, _ ->
            val index = value.toInt().coerceIn(0, timeLabels.lastIndex.coerceAtLeast(0))
            timeLabels.getOrElse(index) { "" }
        }
    }

    val startAxisFormatter = remember(unitSuffix) {
        AxisValueFormatter<AxisPosition.Vertical.Start> { value, _ ->
            "${value.toInt()}$unitSuffix"
        }
    }

    var chartExpanded by remember { mutableStateOf(true) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (chartExpanded) 180f else 0f,
        animationSpec = tween(180),
        label = "chart_chevron_rot"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTagName),
        color = CarbonBg,
        shape = RoundedCornerShape(14.dp),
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
                    .clickable { chartExpanded = !chartExpanded }
                    .testTag("${testTagName}_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = if (chartExpanded) "Collapse $title chart" else "Expand $title chart",
                    tint = InkSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(chevronRotation)
                )
            }

            AnimatedVisibility(
                visible = chartExpanded,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
            ) {
                ProvideChartStyle(
                    chartStyle = m3ChartStyle(
                        axisLabelColor = InkMuted,
                        axisGuidelineColor = CarbonHairline,
                        axisLineColor = CarbonHairline
                    )
                ) {
                    Chart(
                        chart = lineChart(lines = lineSpecs),
                        chartModelProducer = modelProducer,
                        startAxis = rememberStartAxis(valueFormatter = startAxisFormatter),
                        bottomAxis = rememberBottomAxis(
                            valueFormatter = bottomAxisFormatter,
                            guideline = null
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SeriesDeltaTableRow(
    series: ModelTrendSeries,
    color: Color
) {
    val ttftImproved = series.ttftDeltaPct <= 0.0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = series.modelId,
                style = MaterialTheme.typography.labelMedium,
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = if (ttftImproved) Icons.Default.TrendingDown else Icons.Default.TrendingUp,
                    contentDescription = "TTFT trend",
                    tint = if (ttftImproved) SignalMint else SignalAmber,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "${series.avg24hTtftMs}ms",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = SignalMint,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "${series.avg24hTps} t/s",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

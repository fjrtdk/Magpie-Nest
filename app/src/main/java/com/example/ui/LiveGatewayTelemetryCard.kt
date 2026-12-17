package com.example.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GatewayTelemetrySample
import com.example.ui.theme.CarbonBg
import com.example.ui.theme.CarbonHairline
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonSurfaceRaised
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalMint
import com.example.ui.theme.SignalMintContainer
import com.example.ui.theme.SignalSky
import com.example.ui.theme.SignalSkyContainer
import com.example.ui.theme.VoltContainer
import com.example.ui.theme.VoltPrimary
import com.patrykandpatrick.vico.compose.axis.horizontal.rememberBottomAxis
import com.patrykandpatrick.vico.compose.axis.vertical.rememberStartAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.column.columnChart
import com.patrykandpatrick.vico.compose.chart.line.lineChart
import com.patrykandpatrick.vico.compose.chart.line.lineSpec
import com.patrykandpatrick.vico.compose.component.lineComponent
import com.patrykandpatrick.vico.compose.m3.style.m3ChartStyle
import com.patrykandpatrick.vico.compose.style.ProvideChartStyle
import com.patrykandpatrick.vico.core.axis.AxisPosition
import com.patrykandpatrick.vico.core.axis.formatter.AxisValueFormatter
import com.patrykandpatrick.vico.core.component.shape.Shapes
import com.patrykandpatrick.vico.core.entry.ChartEntryModelProducer
import com.patrykandpatrick.vico.core.entry.entryOf
import kotlin.math.max
import kotlin.math.roundToInt

private enum class LiveTelemetryChartTab(val label: String) {
    THROUGHPUT("Throughput (tok/s)"),
    CONNECTIONS("Active Sockets")
}

@Composable
fun LiveGatewayTelemetryCard(
    liveThroughputTps: Float,
    activeConnections: Int,
    totalTokensObserved: Long,
    telemetryWindow: List<GatewayTelemetrySample>,
    isGatewayConnected: Boolean,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(true) }
    var selectedChartTab by remember { mutableStateOf(LiveTelemetryChartTab.THROUGHPUT) }

    val peakTps = remember(telemetryWindow) {
        telemetryWindow.maxOfOrNull { it.throughputTps } ?: 0f
    }
    val peakConns = remember(telemetryWindow) {
        telemetryWindow.maxOfOrNull { it.activeConnections } ?: 0
    }
    val hasLiveTraffic = remember(telemetryWindow, liveThroughputTps, activeConnections, totalTokensObserved) {
        liveThroughputTps > 0f ||
            activeConnections > 0 ||
            totalTokensObserved > 0L ||
            telemetryWindow.any { it.throughputTps > 0f || it.activeConnections > 0 }
    }
    val statusBadgeText = when {
        activeConnections > 0 -> "$activeConnections IN-FLIGHT"
        isGatewayConnected -> "LISTENING"
        else -> "IDLE"
    }
    val statusAccent = when {
        activeConnections > 0 -> VoltPrimary
        isGatewayConnected -> SignalMint
        else -> InkMuted
    }
    val statusContainer = when {
        activeConnections > 0 -> VoltContainer
        isGatewayConnected -> SignalMintContainer
        else -> CarbonSurfaceRaised
    }
    val roundedTps = (liveThroughputTps * 10f).roundToInt() / 10f

    StudioAccordionCard(
        eyebrow = "LIVE THROUGHPUT & CONNECTIONS",
        title = "Real-Time Gateway Load",
        subtitle = "$roundedTps tok/s • $activeConnections sockets • $totalTokensObserved tok",
        expanded = expanded,
        onToggle = { expanded = !expanded },
        leadingIcon = Icons.Default.Speed,
        accentColor = statusAccent,
        accentContainer = statusContainer,
        badgeText = statusBadgeText,
        headerTestTag = "live_gateway_telemetry_accordion_toggle",
        cardTestTag = "live_gateway_telemetry_card",
        modifier = modifier
    ) {

            // Middle Row: Semicircular Active Connection Gauge + Live Throughput KPI Column
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActiveConnectionsArcGauge(
                    activeConnections = activeConnections,
                    maxCapacity = max(4, peakConns),
                    modifier = Modifier.testTag("active_connections_gauge")
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = CarbonBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CarbonHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = "LIVE THROUGHPUT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                                Text(
                                    text = "${((liveThroughputTps * 10f).roundToInt() / 10f)} tok/s",
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                                    color = if (liveThroughputTps > 0f) VoltPrimary else InkPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Peak ${((peakTps * 10f).roundToInt() / 10f)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = InkSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = CarbonBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CarbonHairline)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(
                                    text = "SESSION TOKENS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                                Text(
                                    text = "$totalTokensObserved",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                    color = SignalSky,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            color = CarbonBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CarbonHairline)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(
                                    text = "PEAK SOCKETS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                                Text(
                                    text = "$peakConns / 4x",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                    color = SignalMint,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = CarbonHairline, thickness = 1.dp)

            // Segmented Chart Selector: Throughput vs Active Connections
            StudioSegmentedControl(
                options = LiveTelemetryChartTab.entries,
                selectedOption = selectedChartTab,
                labelProvider = { it.label },
                onSelect = { selectedChartTab = it },
                testTagPrefix = "live_telemetry_chart_tab"
            )

            // Vico Live Chart Surface
            if (telemetryWindow.size >= 2 && hasLiveTraffic) {
                when (selectedChartTab) {
                    LiveTelemetryChartTab.THROUGHPUT -> {
                        LiveThroughputVicoLineChart(
                            samples = telemetryWindow,
                            modifier = Modifier.testTag("vico_live_throughput_chart")
                        )
                    }
                    LiveTelemetryChartTab.CONNECTIONS -> {
                        LiveConnectionsVicoColumnChart(
                            samples = telemetryWindow,
                            modifier = Modifier.testTag("vico_live_connections_chart")
                        )
                    }
                }
            } else {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("live_telemetry_awaiting_traffic_box"),
                    shape = RoundedCornerShape(14.dp),
                    color = CarbonBg,
                    border = BorderStroke(1.dp, CarbonHairline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Awaiting Live Gateway Traffic",
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary
                        )
                        Text(
                            text = "Real-time Vico throughput curves and active connection bars populate automatically as health probes or SSE benchmarks stream through your Magpie gateway.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
            }
        }
}

@Composable
private fun ActiveConnectionsArcGauge(
    activeConnections: Int,
    maxCapacity: Int,
    modifier: Modifier = Modifier
) {
    val fraction = (activeConnections.toFloat() / max(1, maxCapacity).toFloat()).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 320),
        label = "conn_gauge_sweep"
    )
    val gaugeColor = when {
        activeConnections >= maxCapacity && activeConnections > 0 -> SignalAmber
        activeConnections > 0 -> VoltPrimary
        else -> SignalSky
    }

    Surface(
        modifier = modifier.width(116.dp),
        shape = RoundedCornerShape(14.dp),
        color = CarbonBg,
        border = BorderStroke(1.dp, CarbonHairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 92.dp, height = 58.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Canvas(modifier = Modifier.size(width = 92.dp, height = 92.dp)) {
                    val strokePx = 9.dp.toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)

                    // Background track (180-degree semicircle)
                    drawArc(
                        color = CarbonHairline,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    // Active gauge sweep
                    if (animatedFraction > 0f) {
                        drawArc(
                            color = gaugeColor,
                            startAngle = 180f,
                            sweepAngle = 180f * animatedFraction,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }

                Text(
                    text = "$activeConnections",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily),
                    color = if (activeConnections > 0) gaugeColor else InkPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "ACTIVE CONNS",
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted,
                fontWeight = FontWeight.SemiBold
            )
            TelemetryPill(
                text = "CAP $maxCapacity",
                textColor = SignalSky,
                backgroundColor = SignalSkyContainer,
                borderColor = SignalSky.copy(alpha = 0.25f)
            )
        }
    }
}

@Composable
private fun LiveThroughputVicoLineChart(
    samples: List<GatewayTelemetrySample>,
    modifier: Modifier = Modifier
) {
    val timeLabels = remember(samples) { samples.map { it.timeLabel } }
    val modelProducer = remember(samples) {
        val entries = samples.mapIndexed { idx, s ->
            entryOf(idx.toFloat(), s.throughputTps.coerceAtLeast(0f))
        }
        ChartEntryModelProducer(listOf(entries))
    }

    val bottomFormatter = remember(timeLabels) {
        AxisValueFormatter<AxisPosition.Horizontal.Bottom> { value, _ ->
            val idx = value.toInt()
            if (idx == 0 || idx == timeLabels.lastIndex || idx == timeLabels.size / 2) {
                timeLabels.getOrElse(idx) { "" }
            } else {
                ""
            }
        }
    }
    val startFormatter = remember {
        AxisValueFormatter<AxisPosition.Vertical.Start> { value, _ ->
            "${value.roundToInt()} t/s"
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = CarbonBg,
        border = BorderStroke(1.dp, CarbonHairline)
    ) {
        ProvideChartStyle(
            chartStyle = m3ChartStyle(
                axisLabelColor = InkMuted,
                axisGuidelineColor = CarbonHairline,
                axisLineColor = CarbonHairline
            )
        ) {
            Chart(
                chart = lineChart(
                    lines = listOf(
                        lineSpec(
                            lineColor = VoltPrimary,
                            lineThickness = 2.75.dp
                        )
                    )
                ),
                chartModelProducer = modelProducer,
                startAxis = rememberStartAxis(valueFormatter = startFormatter),
                bottomAxis = rememberBottomAxis(
                    valueFormatter = bottomFormatter,
                    guideline = null
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
                    .padding(10.dp)
            )
        }
    }
}

@Composable
private fun LiveConnectionsVicoColumnChart(
    samples: List<GatewayTelemetrySample>,
    modifier: Modifier = Modifier
) {
    val timeLabels = remember(samples) { samples.map { it.timeLabel } }
    val modelProducer = remember(samples) {
        val entries = samples.mapIndexed { idx, s ->
            entryOf(idx.toFloat(), s.activeConnections.toFloat().coerceAtLeast(0f))
        }
        ChartEntryModelProducer(listOf(entries))
    }

    val bottomFormatter = remember(timeLabels) {
        AxisValueFormatter<AxisPosition.Horizontal.Bottom> { value, _ ->
            val idx = value.toInt()
            if (idx == 0 || idx == timeLabels.lastIndex || idx == timeLabels.size / 2) {
                timeLabels.getOrElse(idx) { "" }
            } else {
                ""
            }
        }
    }
    val startFormatter = remember {
        AxisValueFormatter<AxisPosition.Vertical.Start> { value, _ ->
            "${value.roundToInt()}"
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = CarbonBg,
        border = BorderStroke(1.dp, CarbonHairline)
    ) {
        ProvideChartStyle(
            chartStyle = m3ChartStyle(
                axisLabelColor = InkMuted,
                axisGuidelineColor = CarbonHairline,
                axisLineColor = CarbonHairline
            )
        ) {
            Chart(
                chart = columnChart(
                    columns = listOf(
                        lineComponent(
                            color = SignalSky,
                            thickness = 10.dp,
                            shape = Shapes.roundedCornerShape(
                                topLeftPercent = 35,
                                topRightPercent = 35
                            )
                        )
                    )
                ),
                chartModelProducer = modelProducer,
                startAxis = rememberStartAxis(valueFormatter = startFormatter),
                bottomAxis = rememberBottomAxis(
                    valueFormatter = bottomFormatter,
                    guideline = null
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
                    .padding(10.dp)
            )
        }
    }
}

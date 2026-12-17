package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GatewayProtocol
import com.example.data.ProtocolProbeResult
import com.example.ui.theme.CarbonBg
import com.example.ui.theme.CarbonHairline
import com.example.ui.theme.CarbonSurface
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
import com.example.ui.theme.VoltContainer
import com.example.ui.theme.VoltInk
import com.example.ui.theme.VoltPrimary

@Composable
fun ProtocolMatrixPanel(
    targetModelId: String,
    results: Map<GatewayProtocol, ProtocolProbeResult>,
    probingProtocols: Set<GatewayProtocol>,
    onProbeSingle: (GatewayProtocol) -> Unit,
    onProbeAll: () -> Unit,
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier
) {
    var expanded by remember(initiallyExpanded) { mutableStateOf(initiallyExpanded) }
    val isAnyProbing = probingProtocols.isNotEmpty()
    val passedCount = results.values.count { it.success }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("protocol_matrix_panel"),
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, SignalSky.copy(alpha = 0.35f))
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
                    .clickable { expanded = !expanded }
                    .testTag("protocol_matrix_toggle"),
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
                        color = SignalSkyContainer
                    ) {
                        Icon(
                            imageVector = Icons.Default.Api,
                            contentDescription = "Multi-protocol compatibility lab",
                            tint = SignalSky,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(16.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Multi-Protocol Translation Lab (4 APIs)",
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary
                        )
                        Text(
                            text = if (results.isNotEmpty()) {
                                "$passedCount/${results.size} passed on ${targetModelId.ifBlank { "selected model" }}"
                            } else {
                                "Test OpenAI Chat, Responses, Anthropic & Gemini translation"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Toggle multi-protocol lab",
                    tint = SignalSky,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onProbeAll,
                        enabled = !isAnyProbing && targetModelId.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("probe_all_protocols_button"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VoltPrimary,
                            contentColor = VoltInk,
                            disabledContainerColor = VoltContainer,
                            disabledContentColor = VoltPrimary
                        )
                    ) {
                        if (isAnyProbing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = VoltPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Verifying 4 Magpie Endpoints...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Verify all 4 protocols",
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Verify All 4 Protocols on ${targetModelId.substringAfter("/").ifBlank { "Model" }}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    GatewayProtocol.entries.forEach { protocol ->
                        val result = results[protocol]
                        val isProbing = probingProtocols.contains(protocol)
                        ProtocolRowCard(
                            protocol = protocol,
                            result = result,
                            isProbing = isProbing,
                            onProbe = { onProbeSingle(protocol) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProtocolRowCard(
    protocol: GatewayProtocol,
    result: ProtocolProbeResult?,
    isProbing: Boolean,
    onProbe: () -> Unit
) {
    var showRaw by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("protocol_row_${protocol.name.lowercase()}"),
        shape = RoundedCornerShape(12.dp),
        color = CarbonBg,
        border = BorderStroke(
            1.dp,
            when {
                isProbing -> VoltPrimary
                result?.success == true -> SignalMint.copy(alpha = 0.4f)
                result != null -> SignalCoral.copy(alpha = 0.4f)
                else -> CarbonHairline
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = protocol.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPrimary
                    )
                    Text(
                        text = result?.endpointPath ?: protocol.defaultPath,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (result != null) {
                        TelemetryPill(
                            text = if (result.success) "${result.httpCode} • ${result.latencyMs}ms" else "ERR ${result.httpCode}",
                            textColor = if (result.success) SignalMint else SignalCoral,
                            backgroundColor = if (result.success) SignalMintContainer else SignalCoralContainer
                        )
                    }

                    IconButton(
                        onClick = onProbe,
                        enabled = !isProbing,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("probe_protocol_${protocol.name.lowercase()}")
                    ) {
                        if (isProbing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = VoltPrimary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Test ${protocol.shortLabel}",
                                tint = VoltPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (result != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showRaw = !showRaw },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (result.success) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = if (result.success) SignalMint else SignalCoral,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (result.success) result.responsePreview else (result.errorMessage ?: "Failed"),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (result.success) InkSecondary else SignalCoral,
                        maxLines = if (showRaw) 6 else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (showRaw && result.rawPayloadPreview.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CarbonSurfaceRaised,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = result.rawPayloadPreview,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = InkMuted,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}

package com.example.domain

import android.content.Context
import com.example.data.DiscoveredGatewayNode
import com.example.data.GatewayProtocol
import com.example.data.MagpieNetworkClient
import com.example.data.ProtocolProbeResult
import com.example.data.QuotaUsageUiState
import com.example.data.ServerProfileEntity
import com.example.discovery.GatewayDiscoveryService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Coordinates upstream yetone/magpie live Quotas (/v1/magpie/quotas),
 * Usage & Cost Analytics (/api/usage), 4-Protocol Compatibility Probing,
 * and Local/LAN Gateway Discovery.
 */
class QuotaProtocolCoordinator(
    private val scope: CoroutineScope,
    private val networkClient: MagpieNetworkClient,
    private val onBanner: (String) -> Unit
) {
    private val _quotaUsageState = MutableStateFlow(QuotaUsageUiState())
    val quotaUsageState: StateFlow<QuotaUsageUiState> = _quotaUsageState.asStateFlow()

    private val _protocolResults = MutableStateFlow<Map<GatewayProtocol, ProtocolProbeResult>>(emptyMap())
    val protocolResults: StateFlow<Map<GatewayProtocol, ProtocolProbeResult>> = _protocolResults.asStateFlow()

    private val _probingProtocols = MutableStateFlow<Set<GatewayProtocol>>(emptySet())
    val probingProtocols: StateFlow<Set<GatewayProtocol>> = _probingProtocols.asStateFlow()

    private val _isDiscoveringLan = MutableStateFlow(false)
    val isDiscoveringLan: StateFlow<Boolean> = _isDiscoveringLan.asStateFlow()

    private val _discoveredLanNodes = MutableStateFlow<List<DiscoveredGatewayNode>>(emptyList())
    val discoveredLanNodes: StateFlow<List<DiscoveredGatewayNode>> = _discoveredLanNodes.asStateFlow()

    fun refreshQuotasAndUsage(profile: ServerProfileEntity) {
        scope.launch {
            _quotaUsageState.update {
                it.copy(
                    isLoadingQuotas = true,
                    isLoadingUsage = true,
                    quotasError = null,
                    usageError = null
                )
            }
            val quotasDeferred = async { networkClient.fetchQuotaWindows(profile) }
            val usageDeferred = async { networkClient.fetchUsageAnalytics(profile) }

            val quotasResult = quotasDeferred.await()
            val usageResult = usageDeferred.await()

            _quotaUsageState.update {
                it.copy(
                    isLoadingQuotas = false,
                    quotas = quotasResult.getOrDefault(emptyList()),
                    quotasError = quotasResult.exceptionOrNull()?.localizedMessage,
                    isLoadingUsage = false,
                    usageSummary = usageResult.getOrNull(),
                    usageError = usageResult.exceptionOrNull()?.localizedMessage,
                    lastRefreshedMs = System.currentTimeMillis()
                )
            }
        }
    }

    fun probeSingleProtocol(
        profile: ServerProfileEntity,
        modelId: String,
        protocol: GatewayProtocol
    ) {
        if (modelId.isBlank()) {
            onBanner("Select a model first to run a protocol compatibility check.")
            return
        }
        scope.launch {
            _probingProtocols.update { it + protocol }
            val result = networkClient.runProtocolProbe(
                profile = profile,
                modelId = modelId,
                protocol = protocol
            )
            _protocolResults.update { it + (protocol to result) }
            _probingProtocols.update { it - protocol }
        }
    }

    fun probeAllProtocols(
        profile: ServerProfileEntity,
        modelId: String
    ) {
        if (modelId.isBlank()) {
            onBanner("Select a model first to verify all 4 Magpie protocol endpoints.")
            return
        }
        scope.launch {
            val allProtocols = GatewayProtocol.entries
            _probingProtocols.value = allProtocols.toSet()
            val results = allProtocols.map { proto ->
                async {
                    val res = networkClient.runProtocolProbe(
                        profile = profile,
                        modelId = modelId,
                        protocol = proto
                    )
                    _protocolResults.update { it + (proto to res) }
                    _probingProtocols.update { it - proto }
                    res
                }
            }.awaitAll()
            _probingProtocols.value = emptySet()
            val passed = results.count { it.success }
            onBanner("Protocol compatibility on $modelId: $passed/${results.size} endpoints passed")
        }
    }

    fun scanLocalNetworkGateways(context: Context, port: Int = 3425) {
        if (_isDiscoveringLan.value) return
        scope.launch {
            _isDiscoveringLan.value = true
            val found = GatewayDiscoveryService.discoverLocalGateways(context, port)
            _discoveredLanNodes.value = found
            _isDiscoveringLan.value = false
            onBanner(
                if (found.isEmpty()) {
                    "No Magpie gateways found on local network (port $port)."
                } else {
                    "Discovered ${found.size} reachable Magpie node(s) on your local network."
                }
            )
        }
    }
}

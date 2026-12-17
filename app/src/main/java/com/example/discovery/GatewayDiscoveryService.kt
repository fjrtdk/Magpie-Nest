package com.example.discovery

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.example.data.DiscoveredGatewayNode
import com.example.security.NetworkSecurityValidator
import com.example.security.ParsedMagpieQrConfig
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.max

/**
 * Zero-permission gateway pairing & local discovery:
 * 1. Google Play Services Code Scanner (no CAMERA permission required!)
 * 2. Local mDNS (NsdManager) + fast bounded /api/hello probes on localhost, emulator host,
 *    and active private LAN /24 gateway addresses (no LOCATION permission required!).
 */
object GatewayDiscoveryService {

    private val probeClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(650, TimeUnit.MILLISECONDS)
            .readTimeout(900, TimeUnit.MILLISECONDS)
            .writeTimeout(650, TimeUnit.MILLISECONDS)
            .build()
    }

    /**
     * Launches the privacy-preserving Google Code Scanner modal without declaring CAMERA permission.
     */
    suspend fun scanQrCode(context: Context): Result<ParsedMagpieQrConfig> =
        suspendCancellableCoroutine { continuation ->
            try {
                val options = GmsBarcodeScannerOptions.Builder()
                    .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                    .enableAutoZoom()
                    .build()
                val scanner = GmsBarcodeScanning.getClient(context, options)
                scanner.startScan()
                    .addOnSuccessListener { barcode ->
                        val raw = barcode.rawValue.orEmpty()
                        val parsed = NetworkSecurityValidator.parsePairingPayload(raw)
                        if (parsed != null) {
                            if (continuation.isActive) continuation.resume(Result.success(parsed))
                        } else {
                            if (continuation.isActive) {
                                continuation.resume(
                                    Result.failure(
                                        IllegalArgumentException(
                                            "QR code is not a valid Magpie URL (expected magpie://host:3425 or https://...)"
                                        )
                                    )
                                )
                            }
                        }
                    }
                    .addOnCanceledListener {
                        if (continuation.isActive) {
                            continuation.resume(Result.failure(IllegalStateException("QR scan canceled.")))
                        }
                    }
                    .addOnFailureListener { e ->
                        if (continuation.isActive) {
                            continuation.resume(
                                Result.failure(
                                    IllegalStateException(
                                        "QR scanner unavailable on this device: ${e.localizedMessage ?: e.javaClass.simpleName}"
                                    )
                                )
                            )
                        }
                    }
            } catch (e: Exception) {
                if (continuation.isActive) {
                    continuation.resume(Result.failure(e))
                }
            }
        }

    /**
     * Discovers reachable Magpie gateways on localhost, Android emulator host, mDNS, and local LAN.
     */
    suspend fun discoverLocalGateways(
        context: Context,
        defaultPort: Int = 3425
    ): List<DiscoveredGatewayNode> = withContext(Dispatchers.IO) {
        val candidates = linkedSetOf<Pair<String, Int>>()
        // Always check local loopback (Termux / local device) and Android emulator host
        candidates.add("127.0.0.1" to defaultPort)
        candidates.add("10.0.2.2" to defaultPort)

        // Inspect local IPv4 interfaces to find current private subnet without needing Location/Wi-Fi permissions
        val localIps = collectLocalPrivateIpv4Addresses()
        localIps.forEach { ip ->
            candidates.add(ip to defaultPort)
            val prefix = ip.substringBeforeLast(".")
            // Probe common gateway / workstation / server host endings in the local /24 subnet
            val commonOctets = listOf(1, 2, 10, 20, 50, 100, 101, 102, 150, 200, 254)
            commonOctets.forEach { last ->
                val candidateIp = "$prefix.$last"
                if (candidateIp != ip) candidates.add(candidateIp to defaultPort)
            }
        }

        // Also run a quick 1.4s mDNS discovery pass for `_http._tcp.` services advertising magpie
        val mdnsCandidates = discoverMdnsCandidates(context)
        candidates.addAll(mdnsCandidates)

        val discovered = coroutineScope {
            candidates.map { (host, port) ->
                async {
                    probeGatewayHello(host = host, port = port)
                }
            }.awaitAll().filterNotNull()
        }

        discovered
            .distinctBy { "${it.host}:${it.port}" }
            .sortedBy { it.latencyMs }
    }

    private fun collectLocalPrivateIpv4Addresses(): List<String> {
        val result = mutableListOf<String>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress.orEmpty()
                        if (NetworkSecurityValidator.isPrivateOrLocalHost(ip)) {
                            result.add(ip)
                        }
                    }
                }
            }
        }
        return result.distinct()
    }

    private suspend fun discoverMdnsCandidates(context: Context): List<Pair<String, Int>> {
        val found = mutableListOf<Pair<String, Int>>()
        val nsdManager = runCatching {
            context.applicationContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
        }.getOrNull() ?: return emptyList()

        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) = Unit
            override fun onServiceFound(service: NsdServiceInfo) {
                val name = service.serviceName.orEmpty().lowercase()
                if (name.contains("magpie") || name.contains("llm") || name.contains("gateway")) {
                    @Suppress("DEPRECATION")
                    runCatching {
                        nsdManager.resolveService(
                            service,
                            object : NsdManager.ResolveListener {
                                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                                override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                                    @Suppress("DEPRECATION")
                                    val hostAddr = serviceInfo.host?.hostAddress
                                    val port = serviceInfo.port
                                    if (!hostAddr.isNullOrBlank() && port in 1..65535) {
                                        synchronized(found) {
                                            found.add(hostAddr to port)
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }

            override fun onServiceLost(service: NsdServiceInfo) = Unit
            override fun onDiscoveryStopped(serviceType: String) = Unit
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        }

        return try {
            nsdManager.discoverServices("_http._tcp.", NsdManager.PROTOCOL_DNS_SD, listener)
            delay(1_200L)
            synchronized(found) { found.toList() }
        } catch (_: Exception) {
            emptyList()
        } finally {
            runCatching { nsdManager.stopServiceDiscovery(listener) }
        }
    }

    private fun probeGatewayHello(host: String, port: Int): DiscoveredGatewayNode? {
        val url = "http://$host:$port/api/hello"
        val startNs = System.nanoTime()
        return runCatching {
            val request = Request.Builder()
                .url(url)
                .get()
                .header("User-Agent", "MagpiePulse/2.0 (Discovery)")
                .build()
            probeClient.newCall(request).execute().use { response ->
                val latency = max(1L, (System.nanoTime() - startNs) / 1_000_000)
                if (!response.isSuccessful && response.code != 401) return null
                val body = response.body?.string().orEmpty()
                val json = runCatching { JSONObject(body) }.getOrNull()
                val name = json?.optString("name", "magpie")?.ifBlank { "magpie" } ?: "magpie"
                val version = json?.optString("version", if (response.code == 401) "auth-required" else "live")
                    ?.ifBlank { "live" } ?: "live"
                val source = when (host) {
                    "127.0.0.1" -> "On-Device / Termux"
                    "10.0.2.2" -> "Host Loopback"
                    else -> "Local Network"
                }
                DiscoveredGatewayNode(
                    host = host,
                    port = port,
                    name = name,
                    version = version,
                    latencyMs = latency,
                    source = source
                )
            }
        }.getOrNull()
    }
}

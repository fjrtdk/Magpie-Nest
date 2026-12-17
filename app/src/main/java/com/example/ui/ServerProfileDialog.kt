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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.DiscoveredGatewayNode
import com.example.data.ServerProfileEntity
import com.example.discovery.GatewayDiscoveryService
import com.example.security.NetworkSecurityValidator
import com.example.ui.theme.CarbonBg
import com.example.ui.theme.CarbonHairline
import com.example.ui.theme.CarbonHairlineStrong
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
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerProfileDialog(
    profiles: List<ServerProfileEntity>,
    activeProfile: ServerProfileEntity?,
    discoveredLanNodes: List<DiscoveredGatewayNode> = emptyList(),
    isDiscoveringLan: Boolean = false,
    resolveSecrets: (ServerProfileEntity) -> Pair<String, String> = { "" to "" },
    onScanLan: () -> Unit = {},
    onQrError: (String) -> Unit = {},
    onSelectProfile: (Long) -> Unit,
    onSaveProfile: (profile: ServerProfileEntity, gatewayBearerKey: String, webUiToken: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val initial = activeProfile ?: profiles.firstOrNull() ?: ServerProfileEntity(
        name = "Local Gateway",
        host = "127.0.0.1"
    )
    val initialSecrets = remember(initial.id, initial.secretRef) { resolveSecrets(initial) }

    var editingProfileId by remember(initial) { mutableStateOf(initial.id) }
    var editingSecretRef by remember(initial) { mutableStateOf(initial.secretRef) }
    var name by remember(initial) { mutableStateOf(initial.name) }
    var host by remember(initial) { mutableStateOf(initial.host) }
    var gatewayPortText by remember(initial) { mutableStateOf(initial.gatewayPort.toString()) }
    var webUiPortText by remember(initial) { mutableStateOf(initial.webUiPort.toString()) }
    var useHttps by remember(initial) { mutableStateOf(initial.useHttps) }
    var gatewayKey by remember(initial) { mutableStateOf(initialSecrets.first) }
    var webUiToken by remember(initial) { mutableStateOf(initialSecrets.second) }
    var groupsListPath by remember(initial) { mutableStateOf(initial.groupsListPath) }
    var groupsSavePath by remember(initial) { mutableStateOf(initial.groupsSavePath) }
    var quotasPath by remember(initial) { mutableStateOf(initial.quotasPath) }
    var usagePath by remember(initial) { mutableStateOf(initial.usagePath) }
    var showAdvancedRoutes by remember { mutableStateOf(false) }

    val insecurePublicWarning = remember(host, useHttps, gatewayKey, webUiToken) {
        val cleanHost = NetworkSecurityValidator.normalizeHostOnly(host)
        cleanHost.isNotBlank() &&
            (gatewayKey.isNotBlank() || webUiToken.isNotBlank()) &&
            NetworkSecurityValidator.isInsecurePublicCleartext(cleanHost, useHttps)
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = VoltPrimary,
        unfocusedBorderColor = CarbonHairline,
        focusedContainerColor = CarbonBg,
        unfocusedContainerColor = CarbonBg,
        cursorColor = VoltPrimary
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CarbonSurfaceModal,
        contentColor = InkPrimary,
        modifier = Modifier.testTag("server_profile_dialog")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gateway Nodes & Pairing",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
                    )
                    Text(
                        text = "LAN, Tailscale, Termux, or HTTPS public reverse proxy",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close profiles sheet",
                        tint = InkSecondary
                    )
                }
            }

            // Quick Pairing Actions: Zero-Permission QR Code Scanner + LAN Discovery
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            GatewayDiscoveryService.scanQrCode(context)
                                .onSuccess { parsed ->
                                    editingProfileId = 0L
                                    editingSecretRef = NetworkSecurityValidator.generateSecretRef()
                                    name = parsed.name
                                    host = parsed.host
                                    gatewayPortText = parsed.gatewayPort.toString()
                                    webUiPortText = parsed.webUiPort.toString()
                                    useHttps = parsed.useHttps
                                    gatewayKey = parsed.gatewayBearerKey
                                    webUiToken = parsed.webUiToken
                                }
                                .onFailure { err ->
                                    onQrError(err.localizedMessage ?: "QR scan could not complete.")
                                }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("scan_qr_pair_button"),
                    shape = RoundedCornerShape(11.dp),
                    border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.65f)),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = "Scan Magpie QR code",
                        tint = VoltPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Scan QR", style = MaterialTheme.typography.labelMedium, color = InkPrimary)
                }

                OutlinedButton(
                    onClick = onScanLan,
                    enabled = !isDiscoveringLan,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("scan_lan_gateways_button"),
                    shape = RoundedCornerShape(11.dp),
                    border = BorderStroke(1.dp, SignalSky.copy(alpha = 0.65f)),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    if (isDiscoveringLan) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = SignalSky
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Radar,
                            contentDescription = "Scan local network for Magpie",
                            tint = SignalSky,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isDiscoveringLan) "Scanning..." else "Scan LAN",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkPrimary
                    )
                }
            }

            if (discoveredLanNodes.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "DISCOVERED LOCAL NODES",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalSky,
                        fontWeight = FontWeight.Bold
                    )
                    discoveredLanNodes.forEach { node ->
                        Surface(
                            onClick = {
                                editingProfileId = 0L
                                editingSecretRef = NetworkSecurityValidator.generateSecretRef()
                                name = "${node.name} (${node.source})"
                                host = node.host
                                gatewayPortText = node.port.toString()
                                webUiPortText = "3430"
                                useHttps = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = CarbonBg,
                            border = BorderStroke(1.dp, SignalSky.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("discovered_node_${node.host}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${node.host}:${node.port}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "${node.source} • ${node.name} ${node.version}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary
                                    )
                                }
                                TelemetryPill(
                                    text = "${node.latencyMs}ms",
                                    textColor = SignalMint,
                                    backgroundColor = SignalMintContainer
                                )
                            }
                        }
                    }
                }
            }

            // Saved Profiles List
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SAVED SERVER PROFILES",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                    OutlinedButton(
                        onClick = {
                            editingProfileId = 0L
                            editingSecretRef = NetworkSecurityValidator.generateSecretRef()
                            name = ""
                            host = ""
                            gatewayPortText = "3425"
                            webUiPortText = "3430"
                            useHttps = false
                            gatewayKey = ""
                            webUiToken = ""
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CarbonHairlineStrong),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "New Profile",
                            tint = VoltPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New Node", style = MaterialTheme.typography.labelSmall, color = InkPrimary)
                    }
                }

                profiles.forEach { profile ->
                    val isSelected = profile.id == editingProfileId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val secrets = resolveSecrets(profile)
                                editingProfileId = profile.id
                                editingSecretRef = profile.secretRef
                                name = profile.name
                                host = profile.host
                                gatewayPortText = profile.gatewayPort.toString()
                                webUiPortText = profile.webUiPort.toString()
                                useHttps = profile.useHttps
                                gatewayKey = secrets.first
                                webUiToken = secrets.second
                                groupsListPath = profile.groupsListPath
                                groupsSavePath = profile.groupsSavePath
                                quotasPath = profile.quotasPath
                                usagePath = profile.usagePath
                                onSelectProfile(profile.id)
                            }
                            .testTag("profile_item_${profile.id}"),
                        color = if (isSelected) VoltContainer else CarbonBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) VoltPrimary else CarbonHairline
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected) {
                                    Icons.Default.RadioButtonChecked
                                } else {
                                    Icons.Default.RadioButtonUnchecked
                                },
                                contentDescription = "Select profile",
                                tint = if (isSelected) VoltPrimary else InkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = InkPrimary
                                )
                                Text(
                                    text = "${profile.gatewayBaseUrl}  •  Web UI :${profile.webUiPort}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary
                                )
                            }
                            if (profile.useHttps) {
                                TelemetryPill(
                                    text = "TLS",
                                    textColor = SignalMint,
                                    backgroundColor = SignalMintContainer
                                )
                            }
                        }
                    }
                }
            }

            // Profile Fields
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Profile Label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors
            )

            OutlinedTextField(
                value = host,
                onValueChange = { raw ->
                    if (raw.startsWith("https://", ignoreCase = true)) {
                        useHttps = true
                    }
                    host = raw
                },
                label = { Text("Host / IP (e.g. 192.168.1.42, magpie.example.com)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_host_input"),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors
            )

            // HTTPS / TLS Toggle
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = CarbonBg,
                border = BorderStroke(1.dp, if (useHttps) SignalMint.copy(alpha = 0.45f) else CarbonHairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Use HTTPS / TLS",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkPrimary
                        )
                        Text(
                            text = if (useHttps) {
                                "Encrypted TLS transport (recommended for MAGPIE_PUBLIC_URL)"
                            } else {
                                "Cleartext HTTP (recommended only for LAN, Tailscale, or localhost)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary
                        )
                    }
                    Switch(
                        checked = useHttps,
                        onCheckedChange = { checked ->
                            useHttps = checked
                            if (checked && gatewayPortText == "3425") {
                                gatewayPortText = "443"
                            } else if (!checked && gatewayPortText == "443") {
                                gatewayPortText = "3425"
                            }
                        },
                        modifier = Modifier.testTag("profile_https_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = VoltInk,
                            checkedTrackColor = SignalMint
                        )
                    )
                }
            }

            if (insecurePublicWarning) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("insecure_cleartext_warning"),
                    shape = RoundedCornerShape(12.dp),
                    color = SignalCoralContainer,
                    border = BorderStroke(1.dp, SignalCoral.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(11.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = "HTTPS required warning",
                            tint = SignalCoral,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Public host detected with API keys over HTTP. Enable HTTPS / TLS above to protect your bearer token.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SignalCoral
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = gatewayPortText,
                    onValueChange = { gatewayPortText = it },
                    label = { Text("Gateway Port") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors
                )
                OutlinedTextField(
                    value = webUiPortText,
                    onValueChange = { webUiPortText = it },
                    label = { Text("Web UI Port") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors
                )
            }

            // Hardware-Backed Keystore Encryption Note
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Android Keystore encrypted",
                    tint = SignalMint,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Encrypted on-device with Android Keystore (AES-256-GCM) • Never synced to cloud",
                    style = MaterialTheme.typography.labelSmall,
                    color = SignalMint
                )
            }

            OutlinedTextField(
                value = gatewayKey,
                onValueChange = { gatewayKey = it },
                label = { Text("Gateway Bearer Key (Port 3425)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors
            )

            OutlinedTextField(
                value = webUiToken,
                onValueChange = { webUiToken = it },
                label = { Text("Web UI Management Token (Port 3430)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors
            )

            // Editable Endpoint Routes (Groups + Quotas + Usage)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showAdvancedRoutes = !showAdvancedRoutes },
                color = CarbonSurfaceRaised,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CarbonHairline)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Advanced Magpie Endpoint Paths",
                            style = MaterialTheme.typography.labelMedium,
                            color = VoltPrimary
                        )
                        Icon(
                            imageVector = if (showAdvancedRoutes) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle advanced routes",
                            tint = VoltPrimary
                        )
                    }

                    AnimatedVisibility(visible = showAdvancedRoutes) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = groupsListPath,
                                onValueChange = { groupsListPath = it },
                                label = { Text("GET Groups Path") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors
                            )
                            OutlinedTextField(
                                value = groupsSavePath,
                                onValueChange = { groupsSavePath = it },
                                label = { Text("POST Save Group Path") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors
                            )
                            OutlinedTextField(
                                value = quotasPath,
                                onValueChange = { quotasPath = it },
                                label = { Text("GET Quotas Path") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors
                            )
                            OutlinedTextField(
                                value = usagePath,
                                onValueChange = { usagePath = it },
                                label = { Text("GET Usage Analytics Path") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val cleanHost = NetworkSecurityValidator.normalizeHostOnly(host)
                    if (cleanHost.isEmpty()) return@Button
                    val updated = ServerProfileEntity(
                        id = editingProfileId,
                        name = name.trim().ifBlank { cleanHost },
                        host = cleanHost,
                        gatewayPort = (gatewayPortText.toIntOrNull() ?: if (useHttps) 443 else 3425).coerceIn(1, 65535),
                        webUiPort = (webUiPortText.toIntOrNull() ?: if (useHttps) 443 else 3430).coerceIn(1, 65535),
                        useHttps = useHttps,
                        secretRef = editingSecretRef.ifBlank { NetworkSecurityValidator.generateSecretRef() },
                        groupsListPath = groupsListPath.trim().ifBlank { "/api/groups" },
                        groupsSavePath = groupsSavePath.trim().ifBlank { "/api/groups/save" },
                        quotasPath = quotasPath.trim().ifBlank { "/v1/magpie/quotas" },
                        usagePath = usagePath.trim().ifBlank { "/api/usage" },
                        isActive = true
                    )
                    onSaveProfile(updated, gatewayKey.trim(), webUiToken.trim())
                    onDismiss()
                },
                enabled = host.isNotBlank() && !insecurePublicWarning,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_server_profile_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VoltPrimary,
                    contentColor = VoltInk,
                    disabledContainerColor = SignalAmberContainer,
                    disabledContentColor = SignalAmber
                )
            ) {
                Text(
                    text = if (insecurePublicWarning) "Enable HTTPS for Public Host" else "Save & Activate Gateway Profile",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

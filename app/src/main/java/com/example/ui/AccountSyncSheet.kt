package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CloudSyncStatus
import com.example.data.CurrencyCode
import com.example.data.WatchdogSettings
import com.example.ui.theme.CarbonBg
import com.example.ui.theme.CarbonHairline
import com.example.ui.theme.CarbonSurfaceModal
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
import com.example.ui.theme.VoltContainer
import com.example.ui.theme.VoltInk
import com.example.ui.theme.VoltPrimary
import com.example.watchdog.WatchdogNotificationHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val WatchdogIntervalOptions = listOf(15L to "15m", 30L to "30m", 60L to "1h", 240L to "4h")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSyncSheet(
    isSignedIn: Boolean,
    isFirebaseAvailable: Boolean,
    displayName: String?,
    email: String?,
    syncStatus: CloudSyncStatus,
    watchdogSettings: WatchdogSettings,
    isSigningIn: Boolean = false,
    authErrorMessage: String? = null,
    onSignInWithGoogle: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onUpdateWatchdog: ((WatchdogSettings) -> WatchdogSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
    var pendingAlertTransform by remember { mutableStateOf<((WatchdogSettings) -> WatchdogSettings)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingAlertTransform
        pendingAlertTransform = null
        if (granted && pending != null) {
            onUpdateWatchdog(pending)
        }
    }

    fun requestToggleWithPermission(transform: (WatchdogSettings) -> WatchdogSettings) {
        val next = transform(watchdogSettings)
        if (next.anyBackgroundAlertEnabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !WatchdogNotificationHelper.hasNotificationPermission(context)
        ) {
            pendingAlertTransform = transform
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onUpdateWatchdog(transform)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CarbonSurfaceModal,
        contentColor = InkPrimary,
        modifier = Modifier.testTag("account_sync_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sync, Alerts & Privacy",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
                    )
                    Text(
                        text = if (isSignedIn) "Optional Google Cloud Sync active" else "Local-first mode • Zero account required",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close account and settings sheet",
                        tint = InkSecondary
                    )
                }
            }

            // 1. Account / Local-First Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = CarbonBg,
                border = BorderStroke(1.dp, CarbonHairline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isSignedIn) VoltContainer else CarbonSurfaceRaised,
                            border = BorderStroke(
                                1.dp,
                                if (isSignedIn) VoltPrimary.copy(alpha = 0.4f) else CarbonHairline
                            ),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isSignedIn) Icons.Default.AccountCircle else Icons.Default.CloudOff,
                                    contentDescription = if (isSignedIn) "Signed in account" else "Local-first mode",
                                    tint = if (isSignedIn) VoltPrimary else InkSecondary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isSignedIn) {
                                    displayName?.takeIf { it.isNotBlank() } ?: "Google Account"
                                } else {
                                    "Local-Only Mode"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isSignedIn) {
                                    email?.takeIf { it.isNotBlank() } ?: "Private Firestore mirror active"
                                } else {
                                    "All data stays strictly on this device"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        TelemetryPill(
                            text = when {
                                !isSignedIn -> "LOCAL"
                                syncStatus.isSyncing -> "SYNCING"
                                else -> "SYNCED"
                            },
                            textColor = when {
                                !isSignedIn -> SignalSky
                                syncStatus.isSyncing -> VoltPrimary
                                else -> SignalMint
                            },
                            backgroundColor = when {
                                !isSignedIn -> CarbonSurfaceRaised
                                syncStatus.isSyncing -> VoltContainer
                                else -> SignalMintContainer
                            }
                        )
                    }

                    if (isSignedIn) {
                        HorizontalDivider(color = CarbonHairline, thickness = 1.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudDone,
                                    contentDescription = null,
                                    tint = SignalSky,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "FIRESTORE MIRROR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = syncStatus.lastSyncedAtMs?.let {
                                    "Updated ${timeFormatter.format(Date(it))}"
                                } ?: "Live listener active",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = InkSecondary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SyncMetricColumn("BENCHMARKS", "${syncStatus.syncedBenchmarksCount}", VoltPrimary)
                            SyncMetricColumn("PROBES", "${syncStatus.syncedHealthCount}", SignalMint)
                            SyncMetricColumn("POOLS", "${syncStatus.syncedGroupsCount}", SignalSky)
                            SyncMetricColumn("RULES", "${syncStatus.syncedModelPrefsCount}", InkPrimary)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onSyncNow,
                                enabled = !syncStatus.isSyncing,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("cloud_sync_now_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VoltPrimary,
                                    contentColor = VoltInk,
                                    disabledContainerColor = CarbonSurfaceRaised,
                                    disabledContentColor = InkMuted
                                )
                            ) {
                                if (syncStatus.isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(15.dp),
                                        strokeWidth = 2.dp,
                                        color = VoltPrimary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.CloudSync,
                                        contentDescription = "Sync now",
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (syncStatus.isSyncing) "Syncing..." else "Sync Now",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .height(46.dp)
                                    .testTag("google_sign_out_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SignalCoral.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SignalCoral)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "Sign out",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Sign Out", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    } else {
                        Text(
                            text = "Optionally sign in with Google to sync benchmarks, health history, and routing pools privately across your Android devices.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                        Button(
                            onClick = onSignInWithGoogle,
                            enabled = isFirebaseAvailable && !isSigningIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("optional_google_sign_in_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VoltPrimary,
                                contentColor = VoltInk,
                                disabledContainerColor = CarbonSurfaceRaised,
                                disabledContentColor = InkMuted
                            )
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = VoltInk
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Login,
                                    contentDescription = "Sign in with Google",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when {
                                    !isFirebaseAvailable -> "Cloud Sync Unavailable (OSS Local Build)"
                                    isSigningIn -> "Connecting Google Account..."
                                    else -> "Sign in with Google for Cloud Sync"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    val combinedError = authErrorMessage ?: syncStatus.errorMessage
                    if (!combinedError.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = SignalCoralContainer,
                            border = BorderStroke(1.dp, SignalCoral.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = combinedError,
                                style = MaterialTheme.typography.bodySmall,
                                color = SignalCoral,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            // 2. Background Health Watchdog & Quota Renewal Alerts (WorkManager)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("watchdog_settings_card"),
                shape = RoundedCornerShape(16.dp),
                color = CarbonBg,
                border = BorderStroke(1.dp, CarbonHairline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = "Background Watchdog Alerts",
                            tint = VoltPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "BACKGROUND WATCHDOG (WORKMANAGER)",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gateway Outage Alerts",
                                style = MaterialTheme.typography.labelLarge,
                                color = InkPrimary
                            )
                            Text(
                                text = "Notify if /api/hello fails on your active Magpie node",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary
                            )
                        }
                        Switch(
                            checked = watchdogSettings.outageAlertsEnabled,
                            onCheckedChange = { checked ->
                                requestToggleWithPermission { it.copy(outageAlertsEnabled = checked) }
                            },
                            modifier = Modifier.testTag("watchdog_outage_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = VoltInk,
                                checkedTrackColor = VoltPrimary
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Quota Renewal Reminders",
                                style = MaterialTheme.typography.labelLarge,
                                color = InkPrimary
                            )
                            Text(
                                text = "Alert when >=${watchdogSettings.renewalUnusedThresholdPct}% quota remains within 2h of reset",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary
                            )
                        }
                        Switch(
                            checked = watchdogSettings.quotaRenewalAlertsEnabled,
                            onCheckedChange = { checked ->
                                requestToggleWithPermission { it.copy(quotaRenewalAlertsEnabled = checked) }
                            },
                            modifier = Modifier.testTag("watchdog_quota_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = VoltInk,
                                checkedTrackColor = SignalMint
                            )
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "CHECK INTERVAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WatchdogIntervalOptions.forEach { (mins, label) ->
                                val selected = watchdogSettings.intervalMinutes == mins
                                Surface(
                                    onClick = { onUpdateWatchdog { it.copy(intervalMinutes = mins) } },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (selected) VoltContainer else CarbonSurfaceRaised,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) VoltPrimary else CarbonHairline
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("watchdog_interval_$label")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) VoltPrimary else InkSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Usage Cost Currency",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CurrencyCode.entries.forEach { code ->
                                val selected = watchdogSettings.currencyCode == code
                                Surface(
                                    onClick = { onUpdateWatchdog { it.copy(currencyCode = code) } },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) VoltPrimary else CarbonSurfaceRaised,
                                    border = BorderStroke(1.dp, if (selected) VoltPrimary else CarbonHairline)
                                ) {
                                    Text(
                                        text = "${code.symbol} ${code.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) VoltInk else InkSecondary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Privacy & Security Guarantee Footer
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CarbonSurfaceRaised,
                border = BorderStroke(1.dp, SignalMint.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Privacy and security",
                        tint = SignalMint,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Gateway bearer keys & Web UI tokens are AES-256-GCM encrypted in Android Keystore, excluded from backups, and never uploaded to Firestore.",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncMetricColumn(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color
) {
    Column(horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
            color = color,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InkMuted
        )
    }
}

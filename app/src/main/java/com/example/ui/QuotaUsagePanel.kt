package com.example.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CurrencyCode
import com.example.data.QuotaUsageUiState
import com.example.data.QuotaWindowItem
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
import java.util.Locale

@Composable
fun QuotaUsagePanel(
    state: QuotaUsageUiState,
    currencyCode: CurrencyCode,
    isGatewayConnected: Boolean,
    onRefresh: () -> Unit,
    onSelectCurrency: (CurrencyCode) -> Unit,
    onConfigurePaths: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(true) }
    var quotasSectionExpanded by remember { mutableStateOf(true) }
    var usageSectionExpanded by remember { mutableStateOf(true) }
    val hasData = state.quotas.isNotEmpty() || state.usageSummary != null

    StudioAccordionCard(
        eyebrow = "QUOTAS & USAGE ANALYTICS",
        title = when {
            state.quotas.isNotEmpty() -> "${state.quotas.size} active quota windows"
            state.usageSummary != null -> "${formatCompactTokens(state.usageSummary.totalTokens)} tokens logged"
            isGatewayConnected -> "Tap refresh to query /v1/magpie/quotas"
            else -> "Connect gateway for live quotas & spend"
        },
        subtitle = state.usageSummary?.let { usage ->
            val cost = if (currencyCode == CurrencyCode.USD) {
                String.format(Locale.US, "$%.3f", usage.totalCostUsd)
            } else {
                String.format(Locale.US, "¥%.2f", usage.totalCostCny)
            }
            "Est. $cost • ${usage.cacheHitPercent.toInt()}% cache hit"
        } ?: if (isGatewayConnected) "Live rolling limits & token spend" else "Offline",
        expanded = expanded,
        onToggle = { expanded = !expanded },
        leadingIcon = Icons.Default.HourglassTop,
        accentColor = VoltPrimary,
        accentContainer = VoltContainer,
        headerTestTag = "quota_usage_accordion_toggle",
        cardTestTag = "quota_usage_panel",
        trailingAction = {
            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("refresh_quotas_usage_button")
            ) {
                if (state.isLoadingQuotas || state.isLoadingUsage) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = VoltPrimary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh quotas and usage",
                        tint = InkPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        },
        modifier = modifier
    ) {
        // Quota Windows Collapsible Sub-Accordion
        if (state.quotas.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioAccordionGroupHeader(
                    title = "Provider Quota Windows",
                    count = state.quotas.size,
                    summaryText = "${state.quotas.size} live",
                    expanded = quotasSectionExpanded,
                    onToggle = { quotasSectionExpanded = !quotasSectionExpanded },
                    accentColor = SignalMint,
                    testTagName = "quota_windows_sub_accordion_toggle"
                )
                AnimatedVisibility(
                    visible = quotasSectionExpanded,
                    enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                    exit = shrinkVertically(tween(150)) + fadeOut(tween(120))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.quotas.forEach { quota ->
                            QuotaWindowCard(quota = quota)
                        }
                    }
                }
            }
        }

        // Usage & Spend Collapsible Sub-Accordion
        state.usageSummary?.let { usage ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val costSummary = if (currencyCode == CurrencyCode.USD) {
                    String.format(Locale.US, "$%.3f", usage.totalCostUsd)
                } else {
                    String.format(Locale.US, "¥%.2f", usage.totalCostCny)
                }
                StudioAccordionGroupHeader(
                    title = "Token Spend & Cache Hit",
                    count = usage.totalRequests,
                    summaryText = "$costSummary • ${usage.cacheHitPercent.toInt()}%",
                    expanded = usageSectionExpanded,
                    onToggle = { usageSectionExpanded = !usageSectionExpanded },
                    accentColor = VoltPrimary,
                    testTagName = "usage_spend_sub_accordion_toggle"
                )

                AnimatedVisibility(
                    visible = usageSectionExpanded,
                    enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                    exit = shrinkVertically(tween(150)) + fadeOut(tween(120))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountBalanceWallet,
                                        contentDescription = "Usage cost",
                                        tint = SignalMint,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "TOKEN SPEND & CACHE HIT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkMuted,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    CurrencyCode.entries.forEach { code ->
                                        val selected = code == currencyCode
                                        Surface(
                                            onClick = { onSelectCurrency(code) },
                                            shape = RoundedCornerShape(7.dp),
                                            color = if (selected) VoltPrimary else CarbonSurfaceRaised,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) VoltPrimary else CarbonHairline
                                            ),
                                            modifier = Modifier.testTag("currency_chip_${code.name.lowercase()}")
                                        ) {
                                            Text(
                                                text = code.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) VoltInk else InkSecondary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            val costValue = if (currencyCode == CurrencyCode.USD) {
                                String.format(Locale.US, "$%.3f", usage.totalCostUsd)
                            } else {
                                String.format(Locale.US, "¥%.2f", usage.totalCostCny)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                UsageStatColumn("EST. SPEND", costValue, VoltPrimary)
                                UsageStatColumn("CACHE HIT", "${usage.cacheHitPercent.toInt()}%", SignalMint)
                                UsageStatColumn("INPUT", formatCompactTokens(usage.inputTokens), SignalSky)
                                UsageStatColumn("OUTPUT", formatCompactTokens(usage.outputTokens), InkPrimary)
                            }

                            LinearProgressIndicator(
                                progress = { (usage.cacheHitPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = SignalMint,
                                trackColor = CarbonBg
                            )

                            if (usage.modelBreakdowns.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    usage.modelBreakdowns.take(4).forEach { m ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = m.modelId,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                                color = InkSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "${formatCompactTokens(m.inputTokens + m.outputTokens)} tok",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                                color = InkPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Graceful empty / endpoint-not-exposed hint
            if (!hasData && !state.isLoadingQuotas && !state.isLoadingUsage) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = CarbonBg,
                            border = BorderStroke(1.dp, CarbonHairline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = if (isGatewayConnected) {
                                            "Quota / usage endpoints not enabled on this Magpie build"
                                        } else {
                                            "Waiting for live Magpie gateway connection"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = state.quotasError ?: state.usageError
                                            ?: "Customize /v1/magpie/quotas and /api/usage in Node Settings.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    onClick = onConfigurePaths,
                                    shape = RoundedCornerShape(8.dp),
                                    color = CarbonSurfaceRaised,
                                    border = BorderStroke(1.dp, CarbonHairlineStrong)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Tune,
                                            contentDescription = "Edit endpoint paths",
                                            tint = VoltPrimary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Paths",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
    }
}

@Composable
private fun QuotaWindowCard(quota: QuotaWindowItem) {
    val (barColor, pillBg) = when {
        quota.remainingPercent <= 10f -> SignalCoral to SignalCoralContainer
        quota.remainingPercent <= 30f -> SignalAmber to SignalAmberContainer
        else -> SignalMint to SignalMintContainer
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quota_window_card_${quota.id}"),
        shape = RoundedCornerShape(12.dp),
        color = CarbonBg,
        border = BorderStroke(1.dp, CarbonHairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = quota.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOf(quota.provider.uppercase(), quota.windowName, quota.accountLabel)
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TelemetryPill(
                    text = quota.formattedResetCountdown(),
                    textColor = barColor,
                    backgroundColor = pillBg
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LinearProgressIndicator(
                    progress = { (quota.remainingPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = barColor,
                    trackColor = CarbonSurfaceRaised
                )
                Text(
                    text = "${quota.remainingPercent.toInt()}% left",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = barColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun UsageStatColumn(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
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

private fun formatCompactTokens(tokens: Long): String {
    return when {
        tokens >= 1_000_000L -> String.format(Locale.US, "%.1fM", tokens / 1_000_000.0)
        tokens >= 1_000L -> String.format(Locale.US, "%.1fK", tokens / 1_000.0)
        else -> "$tokens"
    }
}

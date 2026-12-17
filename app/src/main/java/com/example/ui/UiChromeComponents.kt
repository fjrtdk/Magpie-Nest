package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CarbonBg
import com.example.ui.theme.CarbonHairline
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonSurfaceRaised
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.VoltInk
import com.example.ui.theme.VoltPrimary

/**
 * Subtle atmospheric studio background: ultra-faint top spotlight + precision dot matrix grid.
 */
fun Modifier.studioCarbonBackdrop(): Modifier = this.drawBehind {
    drawRect(color = CarbonBg)

    // Subtle radial ambient glow near top-left instrument bezel
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                VoltPrimary.copy(alpha = 0.055f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.18f, 0f),
            radius = size.width * 0.85f
        )
    )

    // Ultra-subtle dot-matrix grid along the top 240dp
    val spacing = 22.dp.toPx()
    val maxY = (240.dp.toPx()).coerceAtMost(size.height)
    var y = spacing
    while (y < maxY) {
        val alphaFactor = 1f - (y / maxY)
        var x = spacing
        while (x < size.width) {
            drawCircle(
                color = Color.White.copy(alpha = 0.04f * alphaFactor),
                radius = 1.dp.toPx(),
                center = Offset(x, y)
            )
            x += spacing
        }
        y += spacing
    }
}

/**
 * Live breathing status LED indicator.
 */
@Composable
fun LivePulseDot(
    color: Color,
    isPulsing: Boolean = true,
    size: Dp = 8.dp
) {
    val transition = rememberInfiniteTransition(label = "pulse_led")
    val pulseAlpha by transition.animateFloat(
        initialValue = if (isPulsing) 0.25f else 0f,
        targetValue = if (isPulsing) 0.75f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "led_alpha"
    )

    Box(
        modifier = Modifier.size(size * 2),
        contentAlignment = Alignment.Center
    ) {
        if (isPulsing) {
            Box(
                modifier = Modifier
                    .size(size * 1.85f)
                    .clip(CircleShape)
                    .background(color.copy(alpha = pulseAlpha * 0.45f))
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color)
        )
    }
}

/**
 * Sleek carbon segmented pill selector for mode toggles.
 */
@Composable
fun <T> StudioSegmentedControl(
    options: List<T>,
    selectedOption: T,
    labelProvider: (T) -> String,
    onSelect: (T) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CarbonSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CarbonHairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { option ->
                val isSelected = option == selectedOption
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) VoltPrimary else Color.Transparent,
                    animationSpec = tween(180),
                    label = "seg_bg"
                )
                val txtColor by animateColorAsState(
                    targetValue = if (isSelected) VoltInk else InkSecondary,
                    animationSpec = tween(180),
                    label = "seg_txt"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bgColor)
                        .clickable { onSelect(option) }
                        .testTag("${testTagPrefix}_${option.toString().lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = labelProvider(option),
                        style = MaterialTheme.typography.labelLarge,
                        color = txtColor,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Circular radial telemetry gauge for Composite Score on Scoreboard.
 */
@Composable
fun ScoreArcBadge(
    score: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val animatedScore by androidx.compose.animation.core.animateFloatAsState(
        targetValue = score.coerceIn(0, 100).toFloat(),
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioLowBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessLow
        ),
        label = "score_arc_sweep"
    )
    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(260),
        label = "score_arc_color"
    )

    Box(
        modifier = modifier.size(46.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(46.dp)) {
            val strokePx = 3.5.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = CarbonHairline,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = animatedAccent,
                startAngle = -90f,
                sweepAngle = (animatedScore / 100f) * 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "${animatedScore.toInt()}",
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
            color = InkPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Clean hairline section eyebrow label.
 */
@Composable
fun SectionEyebrow(
    title: String,
    trailing: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = InkMuted,
            fontWeight = FontWeight.SemiBold
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary
            )
        }
    }
}

/**
 * Minimalist pill tag with crisp hairline border.
 */
@Composable
fun TelemetryPill(
    text: String,
    textColor: Color,
    backgroundColor: Color = CarbonSurfaceRaised,
    borderColor: Color = CarbonHairline,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = backgroundColor,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

/**
 * Floating "Top" jump pill that fades in when a LazyColumn is scrolled past the first few rows.
 */
@Composable
fun ScrollToTopFloatingChip(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = androidx.compose.animation.fadeIn(tween(180)) +
            androidx.compose.animation.scaleIn(initialScale = 0.88f, animationSpec = tween(180)),
        exit = androidx.compose.animation.fadeOut(tween(150)) +
            androidx.compose.animation.scaleOut(targetScale = 0.88f, animationSpec = tween(150)),
        modifier = modifier
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(999.dp),
            color = CarbonSurfaceRaised,
            border = BorderStroke(1.dp, VoltPrimary.copy(alpha = 0.65f)),
            shadowElevation = 6.dp,
            modifier = Modifier.testTag("scroll_to_top_chip")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                androidx.compose.material3.Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.KeyboardArrowUp,
                    contentDescription = "Jump to top",
                    tint = VoltPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Top",
                    style = MaterialTheme.typography.labelSmall,
                    color = VoltPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Compact 1-row search field + collapsible Filter & Sort toggle button with active count badge.
 */
@Composable
fun CompactSearchFilterRow(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    filtersExpanded: Boolean,
    activeFilterCount: Int,
    onToggleFilters: () -> Unit,
    searchTestTag: String,
    filterButtonTestTag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(44.dp),
            color = CarbonSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, CarbonHairline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.material3.Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.Search,
                    contentDescription = "Search",
                    tint = InkMuted,
                    modifier = Modifier.size(16.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted,
                            maxLines = 1
                        )
                    }
                    androidx.compose.foundation.text.BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            color = InkPrimary,
                            fontFamily = MonoFontFamily
                        ),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(VoltPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(searchTestTag)
                    )
                }
                if (query.isNotEmpty()) {
                    androidx.compose.material3.IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.size(26.dp)
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Clear,
                            contentDescription = "Clear search",
                            tint = InkSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        val highlighted = filtersExpanded || activeFilterCount > 0
        Surface(
            onClick = onToggleFilters,
            shape = RoundedCornerShape(12.dp),
            color = if (highlighted) com.example.ui.theme.VoltContainer else CarbonSurface,
            border = BorderStroke(
                1.dp,
                if (highlighted) VoltPrimary.copy(alpha = 0.65f) else CarbonHairline
            ),
            modifier = Modifier
                .height(44.dp)
                .testTag(filterButtonTestTag)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                androidx.compose.material3.Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.FilterList,
                    contentDescription = "Toggle filters and sort",
                    tint = if (highlighted) VoltPrimary else InkSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (activeFilterCount > 0) "Filter ($activeFilterCount)" else "Filter",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (highlighted) VoltPrimary else InkPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * Reusable matte-carbon collapsible accordion card with animated chevron, summary KPIs,
 * and smooth spring expand/collapse so downstream sections remain immediately reachable.
 */
@Composable
fun StudioAccordionCard(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    leadingIcon: ImageVector? = null,
    accentColor: Color = VoltPrimary,
    accentContainer: Color = com.example.ui.theme.VoltContainer,
    badgeText: String? = null,
    headerTestTag: String? = null,
    cardTestTag: String? = null,
    trailingAction: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "accordion_chevron_rot"
    )
    val borderColor by animateColorAsState(
        targetValue = if (expanded) accentColor.copy(alpha = 0.35f) else CarbonHairline,
        animationSpec = tween(180),
        label = "accordion_border"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .let { if (cardTestTag != null) it.testTag(cardTestTag) else it },
        shape = RoundedCornerShape(18.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .clickable(onClick = onToggle)
                    .let { if (headerTestTag != null) it.testTag(headerTestTag) else it }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (leadingIcon != null) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = accentContainer
                        ) {
                            Icon(
                                imageVector = leadingIcon,
                                contentDescription = title,
                                tint = accentColor,
                                modifier = Modifier
                                    .padding(7.dp)
                                    .size(16.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        if (!eyebrow.isNullOrBlank()) {
                            Text(
                                text = eyebrow.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!badgeText.isNullOrBlank()) {
                        TelemetryPill(
                            text = badgeText,
                            textColor = accentColor,
                            backgroundColor = accentContainer,
                            borderColor = accentColor.copy(alpha = 0.3f)
                        )
                    }
                    if (trailingAction != null) {
                        trailingAction()
                    }
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                        tint = if (expanded) accentColor else InkSecondary,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(chevronRotation)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(tween(180)),
                exit = shrinkVertically(animationSpec = tween(170)) + fadeOut(tween(130))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = CarbonHairline, thickness = 1.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        content = content
                    )
                }
            }
        }
    }
}

/**
 * Compact accordion header bar for collapsing/expanding grouped sections inside a LazyColumn
 * (e.g., grouping models by provider so users can skip past large provider lists in one tap).
 */
@Composable
fun StudioAccordionGroupHeader(
    title: String,
    count: Int,
    summaryText: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    accentColor: Color = VoltPrimary,
    testTagName: String? = null,
    modifier: Modifier = Modifier
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(180),
        label = "group_header_rot"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .let { if (testTagName != null) it.testTag(testTagName) else it },
        onClick = onToggle,
        shape = RoundedCornerShape(12.dp),
        color = if (expanded) CarbonSurfaceRaised else CarbonSurface,
        border = BorderStroke(
            1.dp,
            if (expanded) accentColor.copy(alpha = 0.4f) else CarbonHairline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                TelemetryPill(
                    text = "$count",
                    textColor = accentColor,
                    backgroundColor = CarbonBg,
                    borderColor = accentColor.copy(alpha = 0.3f)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (summaryText.isNotBlank()) {
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = InkSecondary,
                        maxLines = 1
                    )
                }
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title group" else "Expand $title group",
                    tint = if (expanded) accentColor else InkSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(chevronRotation)
                )
            }
        }
    }
}



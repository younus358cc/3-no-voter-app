package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Gender
import com.example.model.SupportStatus
import com.example.model.toBanglaDigits
import com.example.ui.theme.StatusAwayBg
import com.example.ui.theme.StatusAwayFg
import com.example.ui.theme.StatusConfirmedBg
import com.example.ui.theme.StatusConfirmedFg
import com.example.ui.theme.StatusLikelyBg
import com.example.ui.theme.StatusLikelyFg
import com.example.ui.theme.StatusUndecidedBg
import com.example.ui.theme.StatusUndecidedFg
import com.example.ui.viewmodel.AgeGroupBreakdown
import com.example.ui.viewmodel.CampaignAnalytics
import com.example.ui.viewmodel.CenterBreakdown
import com.example.ui.viewmodel.GenderBreakdown
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

private data class StatusSlice(
    val status: SupportStatus,
    val count: Int,
    val fg: Color,
    val bg: Color,
)

@Composable
fun InteractiveSupportDonutCard(
    analytics: CampaignAnalytics,
    onDrillDownStatus: (SupportStatus?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val slices = remember(analytics) {
        listOf(
            StatusSlice(SupportStatus.CONFIRMED, analytics.confirmedSupporters, StatusConfirmedFg, StatusConfirmedBg),
            StatusSlice(SupportStatus.LIKELY, analytics.likelySupporters, StatusLikelyFg, StatusLikelyBg),
            StatusSlice(SupportStatus.UNDECIDED, analytics.undecidedVoters, StatusUndecidedFg, StatusUndecidedBg),
            StatusSlice(SupportStatus.AWAY, analytics.awayVoters, StatusAwayFg, StatusAwayBg),
        )
    }
    var selectedStatus by remember { mutableStateOf<SupportStatus?>(null) }
    var animateTrigger by remember { mutableStateOf(false) }
    LaunchedEffect(analytics.totalVoters, analytics.confirmedSupporters, analytics.likelySupporters) {
        animateTrigger = true
    }
    val sweepProgress by animateFloatAsState(
        targetValue = if (animateTrigger) 1f else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "donut_sweep",
    )

    val total = analytics.totalVoters.coerceAtLeast(1)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val selectedSlice = slices.firstOrNull { it.status == selectedStatus }

    val centerCount = selectedSlice?.count ?: analytics.totalVoters
    val centerLabel = selectedSlice?.status?.banglaLabel ?: "মোট ভোটার"
    val centerSub = if (selectedSlice != null && analytics.totalVoters > 0) {
        "${formatPct(selectedSlice.count, total)}% অংশ"
    } else {
        "${analytics.centerBreakdowns.size.toBanglaDigits()} টি এলাকা"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "সমর্থন অবস্থার ডোনাট চার্ট",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "যেকোনো অংশে ট্যাপ করে বিস্তারিত সংখ্যা দেখুন",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = { onDrillDownStatus(selectedStatus) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("analytics_donut_drilldown"),
                ) {
                    Text(
                        text = if (selectedStatus != null) "তালিকা" else "সব ভোটার",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "নির্বাচিত তালিকা দেখুন",
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            if (analytics.totalVoters == 0) {
                ChartEmptyPlaceholder(message = "চার্ট প্রদর্শনের জন্য এখনো কোনো ভোটার তথ্য নেই।")
            } else {
                // Precompute start/sweep angles for tap hit testing
                val arcRanges = remember(slices, total) {
                    var cursor = 0f
                    slices.mapNotNull { slice ->
                        if (slice.count <= 0) null
                        else {
                            val span = (slice.count.toFloat() / total.toFloat()) * 360f
                            val entry = Triple(slice.status, cursor, cursor + span)
                            cursor += span
                            entry
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val activeStrokeDp by animateDpAsState(
                        targetValue = if (selectedStatus != null) 28.dp else 24.dp,
                        animationSpec = spring(),
                        label = "donut_stroke",
                    )

                    Box(
                        modifier = Modifier.size(196.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .semantics { contentDescription = "সমর্থন অবস্থার ডোনাট চার্ট: মোট ${analytics.totalVoters} জন ভোটার" }
                                .pointerInput(arcRanges) {
                                    detectTapGestures { offset ->
                                        val cx = size.width / 2f
                                        val cy = size.height / 2f
                                        val dx = offset.x - cx
                                        val dy = offset.y - cy
                                        val dist = hypot(dx, dy)
                                        val outerR = size.width / 2f
                                        val innerR = outerR * 0.45f
                                        if (dist in innerR..outerR) {
                                            // Angle from top (-90° = 0°) clockwise in 0..360
                                            val rawDeg = (atan2(dy, dx) * 180f / PI.toFloat())
                                            val normalized = (rawDeg + 450f) % 360f
                                            val hit = arcRanges.firstOrNull { (_, s, e) ->
                                                normalized >= s && normalized < e
                                            }?.first
                                            selectedStatus = if (selectedStatus == hit) null else hit
                                        } else {
                                            selectedStatus = null
                                        }
                                    }
                                },
                        ) {
                            val baseStroke = 24.dp.toPx()
                            val selStroke = activeStrokeDp.toPx()
                            val pad = selStroke / 2f + 4.dp.toPx()
                            val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)

                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = baseStroke),
                            )

                            val gap = if (arcRanges.size > 1) 2.2f else 0f
                            var startAngle = -90f
                            slices.forEach { slice ->
                                if (slice.count > 0) {
                                    val fullSweep = (slice.count.toFloat() / total.toFloat()) * 360f
                                    val animSweep = (fullSweep * sweepProgress - gap).coerceAtLeast(1.2f)
                                    val isSelected = selectedStatus == slice.status
                                    val drawColor = when {
                                        selectedStatus == null || isSelected -> slice.fg
                                        else -> slice.fg.copy(alpha = 0.28f)
                                    }
                                    drawArc(
                                        color = drawColor,
                                        startAngle = startAngle + gap / 2f,
                                        sweepAngle = animSweep,
                                        useCenter = false,
                                        topLeft = Offset(pad, pad),
                                        size = arcSize,
                                        style = Stroke(
                                            width = if (isSelected) selStroke else baseStroke,
                                            cap = StrokeCap.Butt,
                                        ),
                                    )
                                    startAngle += fullSweep
                                }
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 24.dp),
                        ) {
                            Text(
                                text = centerCount.toBanglaDigits(),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = selectedSlice?.fg ?: MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = centerLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = centerSub,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    slices.forEach { slice ->
                        val isSelected = selectedStatus == slice.status
                        val pct = formatPct(slice.count, total)
                        Surface(
                            color = if (isSelected) slice.bg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) slice.fg else Color.Transparent,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable {
                                    selectedStatus = if (selectedStatus == slice.status) null else slice.status
                                }
                                .testTag("analytics_donut_legend_${slice.status.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(slice.fg),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = slice.status.banglaLabel,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (isSelected) slice.fg else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Text(
                                    text = "${slice.count.toBanglaDigits()} জন  •  $pct%",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = slice.fg,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupedStatusBarChartCard(
    centers: List<CenterBreakdown>,
    analytics: CampaignAnalytics,
    isFilteredSingleArea: Boolean,
    modifier: Modifier = Modifier,
) {
    var animateTrigger by remember { mutableStateOf(false) }
    LaunchedEffect(centers, analytics.totalVoters) {
        animateTrigger = true
    }
    val growth by animateFloatAsState(
        targetValue = if (animateTrigger) 1f else 0f,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "bar_growth",
    )

    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = if (isFilteredSingleArea) "নির্বাচিত এলাকার সমর্থন তুলনা" else "এলাকাভিত্তিক সমর্থন তুলনা",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = if (isFilteredSingleArea) {
                    "নিশ্চিত, সম্ভাব্য, অনিশ্চিত ও অন্যত্র অবস্থানরত ভোটারের সংখ্যা"
                } else {
                    "নিশ্চিত, সম্ভাব্য ও অনিশ্চিত ভোটারের পাশাপাশি বার চার্ট"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))

            if (analytics.totalVoters == 0 || centers.isEmpty()) {
                ChartEmptyPlaceholder(message = "তুলনামূলক বার চার্টের জন্য কোনো তথ্য পাওয়া যায়নি।")
            } else {
                if (!isFilteredSingleArea) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SeriesLegendDot("নিশ্চিত", StatusConfirmedFg)
                        SeriesLegendDot("সম্ভাব্য", StatusLikelyFg)
                        SeriesLegendDot("অনিশ্চিত", StatusUndecidedFg)
                    }
                    Spacer(Modifier.height(12.dp))
                }

                // Compute nice Y-axis max
                val rawMax = if (isFilteredSingleArea) {
                    maxOf(
                        analytics.confirmedSupporters,
                        analytics.likelySupporters,
                        analytics.undecidedVoters,
                        analytics.awayVoters,
                        1,
                    )
                } else {
                    centers.maxOfOrNull { maxOf(it.confirmed, it.likely, it.undecided) }?.coerceAtLeast(1) ?: 1
                }
                val yMax = niceAxisMax(rawMax)
                val yTicks = listOf(yMax, (yMax * 3) / 4, yMax / 2, yMax / 4, 0)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    // Y-axis labels
                    Column(
                        modifier = Modifier
                            .width(42.dp)
                            .height(190.dp)
                            .padding(bottom = 2.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End,
                    ) {
                        yTicks.forEach { tick ->
                            Text(
                                text = tick.toBanglaDigits(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    // Canvas bar chart area
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(190.dp)
                            .semantics {
                                contentDescription = "সমর্থন অবস্থার বার চার্ট"
                            },
                    ) {
                        val chartW = size.width
                        val chartH = size.height
                        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

                        // Horizontal gridlines
                        for (i in 0..4) {
                            val y = (chartH / 4f) * i
                            drawLine(
                                color = if (i == 4) gridColor else gridColor.copy(alpha = 0.7f),
                                start = Offset(0f, y),
                                end = Offset(chartW, y),
                                strokeWidth = if (i == 4) 1.5.dp.toPx() else 1.dp.toPx(),
                                pathEffect = if (i == 4) null else dash,
                            )
                        }

                        if (isFilteredSingleArea) {
                            val items = listOf(
                                analytics.confirmedSupporters to StatusConfirmedFg,
                                analytics.likelySupporters to StatusLikelyFg,
                                analytics.undecidedVoters to StatusUndecidedFg,
                                analytics.awayVoters to StatusAwayFg,
                            )
                            val slotW = chartW / items.size
                            val barW = (slotW * 0.56f).coerceAtMost(48.dp.toPx())
                            val corner = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                            items.forEachIndexed { idx, (value, color) ->
                                val x = slotW * idx + (slotW - barW) / 2f
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(x, 0f),
                                    size = Size(barW, chartH),
                                    cornerRadius = corner,
                                )
                                val barH = ((value.toFloat() / yMax.toFloat()) * chartH * growth)
                                    .coerceAtLeast(if (value > 0) 3.dp.toPx() else 0f)
                                if (barH > 0f) {
                                    drawRoundRect(
                                        color = color,
                                        topLeft = Offset(x, chartH - barH),
                                        size = Size(barW, barH),
                                        cornerRadius = corner,
                                    )
                                }
                            }
                        } else {
                            val groups = centers.take(4)
                            val groupSlotW = chartW / groups.size
                            val innerGap = 4.dp.toPx()
                            val barW = ((groupSlotW * 0.74f - innerGap * 2f) / 3f).coerceAtMost(24.dp.toPx())
                            val totalGroupW = barW * 3f + innerGap * 2f
                            val corner = CornerRadius(5.dp.toPx(), 5.dp.toPx())

                            groups.forEachIndexed { gIdx, center ->
                                val groupStartX = groupSlotW * gIdx + (groupSlotW - totalGroupW) / 2f
                                val trio = listOf(
                                    center.confirmed to StatusConfirmedFg,
                                    center.likely to StatusLikelyFg,
                                    center.undecided to StatusUndecidedFg,
                                )
                                trio.forEachIndexed { sIdx, (value, color) ->
                                    val x = groupStartX + sIdx * (barW + innerGap)
                                    drawRoundRect(
                                        color = trackColor,
                                        topLeft = Offset(x, 0f),
                                        size = Size(barW, chartH),
                                        cornerRadius = corner,
                                    )
                                    val barH = ((value.toFloat() / yMax.toFloat()) * chartH * growth)
                                        .coerceAtLeast(if (value > 0) 3.dp.toPx() else 0f)
                                    if (barH > 0f) {
                                        drawRoundRect(
                                            color = color,
                                            topLeft = Offset(x, chartH - barH),
                                            size = Size(barW, barH),
                                            cornerRadius = corner,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                // X-axis labels aligned with bars
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 50.dp),
                ) {
                    if (isFilteredSingleArea) {
                        val labels = listOf(
                            SupportStatus.CONFIRMED.banglaLabel to analytics.confirmedSupporters,
                            SupportStatus.LIKELY.banglaLabel to analytics.likelySupporters,
                            SupportStatus.UNDECIDED.banglaLabel to analytics.undecidedVoters,
                            "অন্যত্র" to analytics.awayVoters,
                        )
                        labels.forEach { (label, count) ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = count.toBanglaDigits(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        centers.take(4).forEach { center ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = shortenAreaLabel(center.centerName),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "${center.confirmed.toBanglaDigits()}/${center.likely.toBanglaDigits()}/${center.undecided.toBanglaDigits()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgeGroupBreakdownCard(
    breakdowns: List<AgeGroupBreakdown>,
    modifier: Modifier = Modifier,
) {
    val maxTotal = (breakdowns.maxOfOrNull { it.total } ?: 1).coerceAtLeast(1)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val totalAll = breakdowns.sumOf { it.total }.coerceAtLeast(1)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "বয়সভিত্তিক সমর্থন বিশ্লেষণ",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "১৮-২৫, ২৬-৪০, ৪১-৬০ ও ৬০+ বয়সী ভোটারদের বিভাজন",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))

            if (breakdowns.all { it.total == 0 }) {
                ChartEmptyPlaceholder(message = "বয়সভিত্তিক বিশ্লেষণের জন্য তথ্য পাওয়া যায়নি।")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    breakdowns.forEach { item ->
                        val sharePct = formatPct(item.total, totalAll)
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = item.ageGroup.banglaLabel,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${item.total.toBanglaDigits()} জন ($sharePct%)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                            ) {
                                drawRoundRect(
                                    color = trackColor,
                                    size = size,
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                                )
                                val barFullW = size.width * (item.total.toFloat() / maxTotal.toFloat())
                                val denom = item.total.coerceAtLeast(1).toFloat()
                                val parts = listOf(
                                    item.confirmed to StatusConfirmedFg,
                                    item.likely to StatusLikelyFg,
                                    item.undecided to StatusUndecidedFg,
                                    item.away to StatusAwayFg,
                                )
                                var x = 0f
                                parts.forEach { (count, color) ->
                                    if (count > 0) {
                                        val segW = barFullW * (count.toFloat() / denom)
                                        drawRect(
                                            color = color,
                                            topLeft = Offset(x, 0f),
                                            size = Size(segW, size.height),
                                        )
                                        x += segW
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                SeriesLegendDot("নিশ্চিত ${item.confirmed.toBanglaDigits()}", StatusConfirmedFg)
                                SeriesLegendDot("সম্ভাব্য ${item.likely.toBanglaDigits()}", StatusLikelyFg)
                                SeriesLegendDot("অনিশ্চিত ${item.undecided.toBanglaDigits()}", StatusUndecidedFg)
                                if (item.away > 0) {
                                    SeriesLegendDot("অন্যত্র ${item.away.toBanglaDigits()}", StatusAwayFg)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GenderBreakdownCard(
    breakdowns: List<GenderBreakdown>,
    modifier: Modifier = Modifier,
) {
    val visible = breakdowns.filter { it.total > 0 }
    val totalAll = visible.sumOf { it.total }.coerceAtLeast(1)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val maleColor = MaterialTheme.colorScheme.primary
    val femaleColor = MaterialTheme.colorScheme.secondary
    val otherColor = MaterialTheme.colorScheme.tertiary

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "লিঙ্গভিত্তিক ভোটার বিভাজন",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "পুরুষ ও মহিলা ভোটারের অনুপাত ও সমর্থনের চিত্র",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))

            if (visible.isEmpty()) {
                ChartEmptyPlaceholder(message = "লিঙ্গভিত্তিক বিভাজনের জন্য তথ্য পাওয়া যায়নি।")
            } else {
                // Proportional split bar
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(RoundedCornerShape(11.dp)),
                ) {
                    drawRoundRect(
                        color = trackColor,
                        size = size,
                        cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx()),
                    )
                    var x = 0f
                    visible.forEach { entry ->
                        val color = when (entry.gender) {
                            Gender.MALE -> maleColor
                            Gender.FEMALE -> femaleColor
                            Gender.OTHER -> otherColor
                        }
                        val segW = size.width * (entry.total.toFloat() / totalAll.toFloat())
                        drawRect(color = color, topLeft = Offset(x, 0f), size = Size(segW, size.height))
                        x += segW
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    visible.forEach { entry ->
                        val color = when (entry.gender) {
                            Gender.MALE -> maleColor
                            Gender.FEMALE -> femaleColor
                            Gender.OTHER -> otherColor
                        }
                        val pct = formatPct(entry.total, totalAll)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(color),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = entry.gender.banglaLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${entry.total.toBanglaDigits()} জন ($pct%)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = color,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "নিশ্চিত ${entry.confirmed.toBanglaDigits()} • সম্ভাব্য ${entry.likely.toBanglaDigits()} • অনিশ্চিত ${entry.undecided.toBanglaDigits()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
fun VerificationCoverageGaugeCard(
    verifiedVoters: Int,
    totalVoters: Int,
    coveredVoters: Long,
    targetVoters: Long,
    modifier: Modifier = Modifier,
) {
    val verifiedFraction = if (totalVoters > 0) (verifiedVoters.toFloat() / totalVoters.toFloat()).coerceIn(0f, 1f) else 0f
    val coverageFraction = if (targetVoters > 0L) (coveredVoters.toFloat() / targetVoters.toFloat()).coerceIn(0f, 1f) else 0f

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "যাচাই ও মাঠ কভারেজ অগ্রগতি",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "তালিকা যাচাইকরণ এবং স্বেচ্ছাসেবক দলের লক্ষ্যমাত্রা পূরণ",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularGaugeItem(
                    label = "ভোটার যাচাইকৃত",
                    fraction = verifiedFraction,
                    valueLabel = "${formatPct(verifiedVoters, totalVoters.coerceAtLeast(1))}%",
                    detail = "${verifiedVoters.toBanglaDigits()} / ${totalVoters.toBanglaDigits()} জন",
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f),
                )
                CircularGaugeItem(
                    label = "মাঠ কভারেজ",
                    fraction = coverageFraction,
                    valueLabel = if (targetVoters > 0L) {
                        "${((coveredVoters * 100L) / targetVoters).toInt().toBanglaDigits()}%"
                    } else {
                        "০%"
                    },
                    detail = if (targetVoters > 0L) {
                        "${coveredVoters.toBanglaDigits()} / ${targetVoters.toBanglaDigits()} জন"
                    } else {
                        "লক্ষ্যমাত্রা নির্ধারিত হয়নি"
                    },
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun CircularGaugeItem(
    label: String,
    fraction: Float,
    valueLabel: String,
    detail: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val animFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "gauge_$label",
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(104.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 11.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = trackColor,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                if (animFraction > 0f) {
                    drawArc(
                        color = color,
                        startAngle = 135f,
                        sweepAngle = (270f * animFraction).coerceAtLeast(6f),
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
            }
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = color,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SeriesLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun ChartEmptyPlaceholder(message: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Rounded.PieChart,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(36.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

private fun formatPct(count: Int, total: Int): String {
    if (total <= 0 || count <= 0) return "০"
    val pct = (count * 100f) / total.toFloat()
    return if (pct < 1f) "<১" else pct.toInt().toBanglaDigits()
}

private fun niceAxisMax(rawMax: Int): Int {
    if (rawMax <= 4) return 4
    val step = when {
        rawMax <= 20 -> 5
        rawMax <= 100 -> 25
        rawMax <= 400 -> 100
        rawMax <= 1000 -> 250
        rawMax <= 2000 -> 500
        else -> 1000
    }
    return ((rawMax + step - 1) / step) * step
}

private fun shortenAreaLabel(fullName: String): String {
    val clean = fullName.substringBefore("(").trim()
    return if (clean.length > 12) clean.take(11) + "…" else clean
}

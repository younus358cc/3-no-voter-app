package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.SupportStatus
import com.example.model.UiState
import com.example.model.UserRole
import com.example.model.Volunteer
import com.example.model.toBanglaDigits
import com.example.ui.components.AgeGroupBreakdownCard
import com.example.ui.components.CenterBreakdownBarCard
import com.example.ui.components.GenderBreakdownCard
import com.example.ui.components.GroupedStatusBarChartCard
import com.example.ui.components.InteractiveSupportDonutCard
import com.example.ui.components.RoleBadge
import com.example.ui.components.VerificationCoverageGaugeCard
import com.example.ui.theme.StatusAwayBg
import com.example.ui.theme.StatusAwayFg
import com.example.ui.theme.StatusConfirmedBg
import com.example.ui.theme.StatusConfirmedFg
import com.example.ui.theme.StatusLikelyBg
import com.example.ui.theme.StatusLikelyFg
import com.example.ui.theme.StatusUndecidedBg
import com.example.ui.theme.StatusUndecidedFg
import com.example.ui.viewmodel.CampaignAnalytics

@Composable
fun AnalyticsScreen(
    analytics: CampaignAnalytics,
    selectedArea: String?,
    availableAreas: List<String>,
    volunteersState: UiState<List<Volunteer>>,
    effectiveRole: UserRole,
    isPreviewRole: Boolean,
    onAreaSelected: (String?) -> Unit,
    onDrillDownStatus: (SupportStatus?) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val volunteers = (volunteersState as? UiState.Success)?.data.orEmpty()
    val scopedVolunteers = if (selectedArea == null) volunteers else volunteers.filter { it.assignedCenter == selectedArea }
    val totalTarget = scopedVolunteers.sumOf { it.targetVoters }
    val totalCovered = scopedVolunteers.sumOf { it.coveredVoters }
    val total = analytics.totalVoters.coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Header bar with Back navigation
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("analytics_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "ড্যাশবোর্ডে ফিরে যান",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ক্যাম্পেইন বিশ্লেষণ",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = selectedArea ?: "৩ নং ওয়ার্ড • সব ভোটার এলাকা",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                RoleBadge(role = effectiveRole, isPreview = isPreviewRole)
                Spacer(Modifier.width(8.dp))
            }
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Area Filter Chips
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                    ) {
                        item {
                            FilterChip(
                                selected = selectedArea == null,
                                onClick = { onAreaSelected(null) },
                                label = { Text("সব এলাকা") },
                                leadingIcon = if (selectedArea == null) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("analytics_area_all"),
                            )
                        }
                        items(availableAreas, key = { it }) { area ->
                            val isSelected = selectedArea == area
                            FilterChip(
                                selected = isSelected,
                                onClick = { onAreaSelected(if (isSelected) null else area) },
                                label = { Text(area, maxLines = 1) },
                                leadingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("analytics_area_chip"),
                            )
                        }
                    }
                }

                // Total summary strip
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "বিশ্লেষণকৃত মোট ভোটার",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = "যেকোনো স্ট্যাটাস কার্ডে ট্যাপ করলে ভোটার তালিকা খুলবে",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = analytics.totalVoters.toBanglaDigits(),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }

                // 2x2 Support Status KPI Cards (clickable to drill down)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            StatusMetricCard(
                                label = SupportStatus.CONFIRMED.banglaLabel,
                                count = analytics.confirmedSupporters,
                                total = total,
                                icon = Icons.Rounded.ThumbUp,
                                fg = StatusConfirmedFg,
                                bg = StatusConfirmedBg,
                                testTag = "analytics_kpi_confirmed",
                                onClick = { onDrillDownStatus(SupportStatus.CONFIRMED) },
                                modifier = Modifier.weight(1f),
                            )
                            StatusMetricCard(
                                label = SupportStatus.LIKELY.banglaLabel,
                                count = analytics.likelySupporters,
                                total = total,
                                icon = Icons.Rounded.TrendingUp,
                                fg = StatusLikelyFg,
                                bg = StatusLikelyBg,
                                testTag = "analytics_kpi_likely",
                                onClick = { onDrillDownStatus(SupportStatus.LIKELY) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            StatusMetricCard(
                                label = SupportStatus.UNDECIDED.banglaLabel,
                                count = analytics.undecidedVoters,
                                total = total,
                                icon = Icons.Rounded.HelpOutline,
                                fg = StatusUndecidedFg,
                                bg = StatusUndecidedBg,
                                testTag = "analytics_kpi_undecided",
                                onClick = { onDrillDownStatus(SupportStatus.UNDECIDED) },
                                modifier = Modifier.weight(1f),
                            )
                            StatusMetricCard(
                                label = SupportStatus.AWAY.banglaLabel,
                                count = analytics.awayVoters,
                                total = total,
                                icon = Icons.Rounded.FlightTakeoff,
                                fg = StatusAwayFg,
                                bg = StatusAwayBg,
                                testTag = "analytics_kpi_away",
                                onClick = { onDrillDownStatus(SupportStatus.AWAY) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Interactive Compose Canvas Donut Chart
                item {
                    InteractiveSupportDonutCard(
                        analytics = analytics,
                        onDrillDownStatus = onDrillDownStatus,
                    )
                }

                // Compose Canvas Grouped Vertical Bar Chart
                item {
                    GroupedStatusBarChartCard(
                        centers = analytics.centerBreakdowns,
                        analytics = analytics,
                        isFilteredSingleArea = selectedArea != null,
                    )
                }

                // Stacked Horizontal Area Bars (shown when viewing all areas)
                if (selectedArea == null && analytics.centerBreakdowns.isNotEmpty()) {
                    item {
                        CenterBreakdownBarCard(centers = analytics.centerBreakdowns)
                    }
                }

                // Age Group Stacked Canvas Chart
                item {
                    AgeGroupBreakdownCard(breakdowns = analytics.ageGroupBreakdowns)
                }

                // Gender Split Canvas Chart
                item {
                    GenderBreakdownCard(breakdowns = analytics.genderBreakdowns)
                }

                // Verification & Coverage Ring Gauges
                item {
                    VerificationCoverageGaugeCard(
                        verifiedVoters = analytics.verifiedVoters,
                        totalVoters = analytics.totalVoters,
                        coveredVoters = totalCovered,
                        targetVoters = totalTarget,
                    )
                }

                // Compliance & Privacy Note
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "এখানে শুধুমাত্র সামগ্রিক পরিসংখ্যান দেখানো হয়, কোনো ব্যক্তিগত তথ্য (NID, ফোন বা জন্ম তারিখ) প্রকাশ করা হয় না। কোনো অনলাইন ভোট গ্রহণ করা হয় না।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusMetricCard(
    label: String,
    count: Int,
    total: Int,
    icon: ImageVector,
    fg: Color,
    bg: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pctText = if (total <= 0 || count <= 0) {
        "০%"
    } else {
        val raw = (count * 100f) / total.toFloat()
        if (raw < 1f) "<১%" else "${raw.toInt().toBanglaDigits()}%"
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, fg.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(fg.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = fg,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Surface(
                    color = fg.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = pctText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = fg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = count.toBanglaDigits(),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = fg,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

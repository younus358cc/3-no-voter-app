package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.UiState
import com.example.model.UserRole
import com.example.model.Voter
import com.example.model.Volunteer
import com.example.model.toBanglaDigits
import com.example.ui.components.CenterBreakdownBarCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiCard
import com.example.ui.components.RoleBadge
import com.example.ui.components.SupportDonutChartCard
import com.example.ui.theme.StatusAwayBg
import com.example.ui.theme.StatusAwayFg
import com.example.ui.theme.StatusConfirmedBg
import com.example.ui.theme.StatusConfirmedFg
import com.example.ui.viewmodel.CampaignAnalytics

@Composable
fun DashboardScreen(
    votersState: UiState<List<Voter>>,
    volunteersState: UiState<List<Volunteer>>,
    analytics: CampaignAnalytics,
    effectiveRole: UserRole,
    actualRole: UserRole,
    isPreviewRole: Boolean,
    currentUserName: String,
    totalUsersCount: Int,
    isBusy: Boolean,
    onSeedSampleData: () -> Unit,
    onNavigateToLookup: () -> Unit,
    onNavigateToAnalytics: () -> Unit,
    onNavigateToImport: () -> Unit,
    onNavigateToAdminPanel: () -> Unit,
    onNavigateToUserPanel: () -> Unit,
) {
    val verifiedPct = if (analytics.totalVoters > 0) ((analytics.verifiedVoters * 100f) / analytics.totalVoters).toInt() else 0
    val confirmedPct = if (analytics.totalVoters > 0) ((analytics.confirmedSupporters * 100f) / analytics.totalVoters).toInt() else 0
    val awayPct = if (analytics.totalVoters > 0) ((analytics.awayVoters * 100f) / analytics.totalVoters).toInt() else 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Illustrated Ward Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(22.dp)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ward_hero_bg_1797998347608),
                    contentDescription = "৩ নং ওয়ার্ড ক্যাম্পেইন ব্যানার",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xDD063B2D), Color(0x880B5D47))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RoleBadge(role = effectiveRole, isPreview = isPreviewRole)
                        Surface(
                            color = Color(0x33FFFFFF),
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = "ভোটার সহায়ক ড্যাশবোর্ড",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "৩ নং ওয়ার্ড মেম্বার নির্বাচন",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                        )
                        Text(
                            text = "নাংলা ইউনিয়ন • মেলান্দহ, জামালপুর • প্রকাশ: ৯/১২/২০২৬",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE6F4EE),
                        )
                    }
                }
            }
        }

        // Admin Panel & User Panel Quick Access Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "প্যানেল সমূহ",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = "রোল-ভিত্তিক প্রবেশ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Admin Panel Card (Interactive strictly for verified Admin)
                    if (actualRole == UserRole.ADMIN) {
                        Surface(
                            onClick = onNavigateToAdminPanel,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(18.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                    RoundedCornerShape(18.dp),
                                )
                                .testTag("dashboard_admin_panel_button"),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AdminPanelSettings,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "অ্যাডমিন প্যানেল খুলুন",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "অ্যাডমিন প্যানেল",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (totalUsersCount > 0) {
                                            "${totalUsersCount.toBanglaDigits()} অ্যাকাউন্ট • ডকুমেন্ট ও অডিট"
                                        } else {
                                            "অ্যাকাউন্ট, ডকুমেন্ট ও অডিট"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    } else {
                        // Non-clickable locked status card for non-Admin roles (no dead-end button)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(18.dp),
                                ),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "অ্যাডমিন প্যানেল সংরক্ষিত",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "অ্যাডমিন প্যানেল",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "শুধুমাত্র অনুমোদিত অ্যাডমিনের জন্য",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    // User Panel Card (Available to all signed-in team members)
                    Surface(
                        onClick = onNavigateToUserPanel,
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(18.dp),
                            )
                            .testTag("dashboard_user_panel_button"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ManageAccounts,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "ইউজার প্যানেল খুলুন",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "ইউজার প্যানেল",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (currentUserName.isNotBlank()) {
                                        "$currentUserName • ${effectiveRole.banglaLabel}"
                                    } else {
                                        "${effectiveRole.banglaLabel} • প্রোফাইল ও সেটিংস"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Loading / Error / Empty Prompt
        when (votersState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = votersState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }
            is UiState.Success -> {
                if (votersState.data.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.CloudUpload,
                            title = "এখনো ভোটার তালিকা যুক্ত হয়নি",
                            description = if (actualRole == UserRole.ADMIN) {
                                "তাৎক্ষণিকভাবে পরীক্ষা করার জন্য ১৫ জন নমুনা ভোটার ও ৫ জন স্বেচ্ছাসেবক লোড করুন অথবা আপনার নিজস্ব CSV ফাইল ইমপোর্ট করুন।"
                            } else {
                                "অ্যাডমিন ভোটার তালিকা ইমপোর্ট করলে এখানে সব পরিসংখ্যান ও অনুসন্ধান সুবিধা চালু হবে।"
                            },
                            action = if (actualRole == UserRole.ADMIN) {
                                {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Button(
                                            onClick = onSeedSampleData,
                                            enabled = !isBusy,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("seed_sample_button"),
                                        ) {
                                            if (isBusy) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                )
                                                Spacer(Modifier.width(8.dp))
                                            }
                                            Text("১৫ জন নমুনা তথ্য লোড করুন")
                                        }
                                        OutlinedButton(
                                            onClick = onNavigateToImport,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp),
                                        ) {
                                            Text("CSV ফাইল ইমপোর্ট করুন")
                                        }
                                    }
                                }
                            } else null,
                        )
                    }
                }
            }
        }

        // KPI Grid (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KpiCard(
                        title = "মোট ভোটার",
                        value = analytics.totalVoters.toBanglaDigits(),
                        subtitle = "${analytics.centerBreakdowns.size.toBanglaDigits()} টি এলাকা",
                        icon = Icons.Rounded.Groups,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    KpiCard(
                        title = "যাচাইকৃত ভোটার",
                        value = analytics.verifiedVoters.toBanglaDigits(),
                        subtitle = "${verifiedPct.toBanglaDigits()}%",
                        icon = Icons.Rounded.CheckCircle,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KpiCard(
                        title = "নিশ্চিত সমর্থক",
                        value = analytics.confirmedSupporters.toBanglaDigits(),
                        subtitle = "${confirmedPct.toBanglaDigits()}%",
                        icon = Icons.Rounded.ThumbUp,
                        containerColor = StatusConfirmedBg,
                        contentColor = StatusConfirmedFg,
                        modifier = Modifier.weight(1f),
                    )
                    KpiCard(
                        title = "অন্যত্র অবস্থানরত",
                        value = analytics.awayVoters.toBanglaDigits(),
                        subtitle = "${awayPct.toBanglaDigits()}%",
                        icon = Icons.Rounded.FlightTakeoff,
                        containerColor = StatusAwayBg,
                        contentColor = StatusAwayFg,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Quick Actions Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onNavigateToLookup,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("dashboard_lookup_button"),
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ভোটার খুঁজুন", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onNavigateToAnalytics,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("dashboard_analytics_button"),
                    ) {
                        Icon(Icons.Rounded.BarChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("বিশ্লেষণ চার্ট", maxLines = 1)
                    }
                }
                if (effectiveRole == UserRole.ADMIN) {
                    OutlinedButton(
                        onClick = onNavigateToImport,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dashboard_import_button"),
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("CSV / Excel ভোটার ইমপোর্ট", maxLines = 1)
                    }
                }
            }
        }

        // Charts Preview Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "সমর্থন বিশ্লেষণ সারসংক্ষেপ",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                TextButton(
                    onClick = onNavigateToAnalytics,
                    modifier = Modifier.testTag("dashboard_see_all_charts_button"),
                ) {
                    Text("বিস্তারিত চার্ট")
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "বিস্তারিত বিশ্লেষণ দেখুন",
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        // Charts
        item {
            SupportDonutChartCard(
                analytics = analytics,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onNavigateToAnalytics),
            )
        }
        item {
            CenterBreakdownBarCard(
                centers = analytics.centerBreakdowns,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onNavigateToAnalytics),
            )
        }

        // Privacy & Compliance Reminder Card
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
                        text = "এই অ্যাপটি শুধুমাত্র ভোটার তালিকা অনুসন্ধান, স্বেচ্ছাসেবক সমন্বয় ও ক্যাম্পেইন বিশ্লেষণের জন্য। কোনো অনলাইন ভোট গ্রহণ করা হয় না।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

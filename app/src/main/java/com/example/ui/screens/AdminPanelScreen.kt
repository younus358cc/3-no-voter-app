package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ActivityLog
import com.example.model.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.Voter
import com.example.model.VoterStatusOverlay
import com.example.model.Volunteer
import com.example.model.toBanglaDigits
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoleBadge
import com.example.ui.components.SupportStatusChip
import com.example.ui.theme.StatusAwayBg
import com.example.ui.theme.StatusAwayFg
import com.example.ui.theme.StatusConfirmedBg
import com.example.ui.theme.StatusConfirmedFg
import java.text.SimpleDateFormat
import java.util.Locale

private enum class AdminSection(val label: String) {
    ACCOUNTS("অ্যাকাউন্ট"),
    DOCUMENTS("ডকুমেন্টস"),
    AUDIT("অডিট লগ"),
}

@Composable
fun AdminPanelScreen(
    allUsersState: UiState<List<UserProfile>>,
    voterStatusDocs: List<VoterStatusOverlay>,
    remoteVoterDocs: List<Voter>,
    bundledVoterCount: Int,
    volunteersState: UiState<List<Volunteer>>,
    auditLogsState: UiState<List<ActivityLog>>,
    currentUserId: String,
    isBusy: Boolean,
    onUpdateUserAccount: (UserProfile, UserRole, Boolean?, String?, String?) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var activeSection by rememberSaveable { mutableStateOf(AdminSection.ACCOUNTS) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var roleFilter by rememberSaveable { mutableStateOf<UserRole?>(null) }
    var editingUser by remember { mutableStateOf<UserProfile?>(null) }

    val users = (allUsersState as? UiState.Success)?.data.orEmpty()
    val volunteers = (volunteersState as? UiState.Success)?.data.orEmpty()
    val logs = (auditLogsState as? UiState.Success)?.data.orEmpty()
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    val filteredUsers = remember(users, searchQuery, roleFilter) {
        val q = searchQuery.trim().lowercase()
        users.filter { u ->
            val matchRole = roleFilter == null || u.parsedRole() == roleFilter
            val matchQuery = q.isEmpty() ||
                u.displayName.lowercase().contains(q) ||
                u.email.lowercase().contains(q) ||
                u.userId.lowercase().contains(q) ||
                u.assignedCenter.orEmpty().lowercase().contains(q) ||
                u.assignedPara.orEmpty().lowercase().contains(q)
            matchRole && matchQuery
        }.sortedWith(compareBy<UserProfile> { it.parsedRole().ordinal }.thenBy { it.displayName.lowercase() })
    }

    val filteredLogs = remember(logs, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) logs
        else logs.filter {
            it.summary.lowercase().contains(q) ||
                it.actorName.lowercase().contains(q) ||
                it.actorUid.lowercase().contains(q) ||
                it.parsedAction().banglaLabel.lowercase().contains(q)
        }
    }

    val adminCount = users.count { it.parsedRole() == UserRole.ADMIN }
    val coordCount = users.count { it.parsedRole() == UserRole.COORDINATOR }
    val volCount = users.count { it.parsedRole() == UserRole.VOLUNTEER }
    val totalCloudDocs = users.size + voterStatusDocs.size + remoteVoterDocs.size + volunteers.size + logs.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Header Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("admin_panel_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "ফিরে যান",
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "অ্যাডমিন প্যানেল",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "সব ব্যবহারকারী, অ্যাকাউন্ট ও ডকুমেন্টস",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                }

                TabRow(selectedTabIndex = activeSection.ordinal) {
                    AdminSection.entries.forEach { section ->
                        Tab(
                            selected = activeSection == section,
                            onClick = {
                                activeSection = section
                                searchQuery = ""
                            },
                            text = { Text(section.label, maxLines = 1) },
                            modifier = Modifier.testTag("admin_tab_${section.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Admin Auth & Security Notice Banner
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "যাচাইকৃত অ্যাডমিন: $BOOTSTRAPPED_ADMIN_EMAIL",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Text(
                                    text = "নিরাপত্তার জন্য অ্যাপের কোডে কোনো ইউজারনেম বা পাসওয়ার্ড সংরক্ষণ করা হয় না। সব অ্যাডমিন অ্যাক্সেস Google Sign-In ও ডাটাবেস রুল দ্বারা সুরক্ষিত। কাস্টম ইমেইল/পাসওয়ার্ড লগইন চাইলে Firebase Console থেকে চালু করুন।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }
                }

                // Summary KPI Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AdminMiniStat("মোট অ্যাকাউন্ট", users.size.toBanglaDigits(), Modifier.weight(1f))
                        AdminMiniStat("অ্যাডমিন", adminCount.toBanglaDigits(), Modifier.weight(1f))
                        AdminMiniStat("সমন্বয়কারী", coordCount.toBanglaDigits(), Modifier.weight(1f))
                        AdminMiniStat("স্বেচ্ছাসেবক", volCount.toBanglaDigits(), Modifier.weight(1f))
                    }
                }

                when (activeSection) {
                    AdminSection.ACCOUNTS -> {
                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("নাম, ইমেইল, UID বা এলাকা দিয়ে খুঁজুন...") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "মুছুন")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_user_search_input"),
                            )
                        }
                        item {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = roleFilter == null,
                                    onClick = { roleFilter = null },
                                    label = { Text("সব (${users.size.toBanglaDigits()})") },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                                UserRole.entries.forEach { role ->
                                    val c = users.count { it.parsedRole() == role }
                                    FilterChip(
                                        selected = roleFilter == role,
                                        onClick = { roleFilter = if (roleFilter == role) null else role },
                                        label = { Text("${role.banglaLabel} (${c.toBanglaDigits()})") },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                        }

                        if (allUsersState is UiState.Error) {
                            item {
                                Text(
                                    text = allUsersState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        } else if (filteredUsers.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.ManageAccounts,
                                    title = "কোনো অ্যাকাউন্ট পাওয়া যায়নি",
                                    description = "ব্যবহারকারীরা Google Sign-In করলে তাদের অ্যাকাউন্ট ডকুমেন্ট এখানে স্বয়ংক্রিয়ভাবে দেখাবে।",
                                )
                            }
                        } else {
                            items(filteredUsers, key = { it.userId }) { user ->
                                UserAccountDocumentCard(
                                    user = user,
                                    isSelf = user.userId == currentUserId,
                                    dateFmt = dateFmt,
                                    isBusy = isBusy,
                                    onChangeRole = { newRole ->
                                        onUpdateUserAccount(user, newRole, null, user.assignedCenter, user.assignedPara)
                                    },
                                    onToggleActive = { newActive ->
                                        onUpdateUserAccount(user, user.parsedRole(), newActive, user.assignedCenter, user.assignedPara)
                                    },
                                    onEditArea = { editingUser = user },
                                )
                            }
                        }
                    }

                    AdminSection.DOCUMENTS -> {
                        item {
                            Text(
                                text = "কালেকশন ও ডকুমেন্ট সারাংশ (মোট ${totalCloudDocs.toBanglaDigits()} টি ক্লাউড ডকুমেন্ট)",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CollectionSummaryRow("users", "ব্যবহারকারী অ্যাকাউন্ট", users.size)
                                CollectionSummaryRow("voter_statuses", "ভোটার স্ট্যাটাস ও নোট আপডেট", voterStatusDocs.size)
                                CollectionSummaryRow("voters", "ইমপোর্টকৃত ভোটার রেকর্ড", remoteVoterDocs.size)
                                CollectionSummaryRow("volunteers", "স্বেচ্ছাসেবক ও এজেন্ট", volunteers.size)
                                CollectionSummaryRow("activity_logs", "অপরিবর্তনযোগ্য অডিট লগ", logs.size)
                                CollectionSummaryRow("ward3_voters.json", "অফলাইন চূড়ান্ত তালিকা (সংরক্ষিত)", bundledVoterCount)
                            }
                        }

                        item {
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("ভোটার স্ট্যাটাস ডকুমেন্টস (voter_statuses)", style = MaterialTheme.typography.titleMedium)
                            }
                        }

                        if (voterStatusDocs.isEmpty()) {
                            item {
                                Text(
                                    text = "এখনো কোনো ভোটারের স্ট্যাটাস বা নোট ডাটাবেসে সংরক্ষিত হয়নি।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            items(voterStatusDocs.take(50), key = { it.id }) { doc ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "ID: ${doc.id}",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            SupportStatusChip(doc.parsedStatus())
                                        }
                                        if (!doc.followUpNote.isNullOrBlank()) {
                                            Text(
                                                text = "নোট: ${doc.followUpNote}",
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = if (doc.verified) "যাচাইকৃত: হ্যাঁ" else "যাচাইকৃত: না",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (doc.verified) StatusConfirmedFg else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                text = doc.updatedAt?.toDate()?.let { dateFmt.format(it) } ?: "এখনই",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Text(
                                            text = "আপডেটকারী UID: ${doc.updatedByUid}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AdminSection.AUDIT -> {
                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("অ্যাকশন, বিবরণ বা সম্পাদনকারী খুঁজুন...") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (filteredLogs.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.History,
                                    title = "কোনো অডিট লগ পাওয়া যায়নি",
                                    description = "ব্যবহারকারীর যেকোনো পরিবর্তন, রোল আপডেট বা ইমপোর্ট এখানে লিপিবদ্ধ হবে।",
                                )
                            }
                        } else {
                            items(filteredLogs.take(100), key = { it.id }) { log ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = log.parsedAction().banglaLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Text(
                                                text = log.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "এখনই",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Text(log.summary, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            text = "সম্পাদনকারী: ${log.actorName} (${log.actorUid.take(10)}…)",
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
    }

    val target = editingUser
    if (target != null) {
        EditUserAreaDialog(
            user = target,
            onDismiss = { editingUser = null },
            onSave = { center, para ->
                onUpdateUserAccount(target, target.parsedRole(), null, center, para)
                editingUser = null
            },
        )
    }
}

@Composable
private fun AdminMiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CollectionSummaryRow(collectionKey: String, title: String, count: Int) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                Text(
                    text = collectionKey,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(50),
            ) {
                Text(
                    text = "${count.toBanglaDigits()} টি",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun UserAccountDocumentCard(
    user: UserProfile,
    isSelf: Boolean,
    dateFmt: SimpleDateFormat,
    isBusy: Boolean,
    onChangeRole: (UserRole) -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onEditArea: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = user.displayName.take(1).ifBlank { "U" },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = user.displayName.ifBlank { "নাম নেই" },
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = "প্রাথমিক অ্যাডমিন",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(6.dp))
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    RoleBadge(role = user.parsedRole())
                    Surface(
                        color = if (user.active) StatusConfirmedBg else StatusAwayBg,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = if (user.active) "সক্রিয়" else "নিষ্ক্রিয়",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (user.active) StatusConfirmedFg else StatusAwayFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = "অ্যাকাউন্ট ডকুমেন্ট বিস্তারিত",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }

            // Quick Role Chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UserRole.entries.forEach { role ->
                    FilterChip(
                        selected = user.parsedRole() == role,
                        enabled = !isBusy,
                        onClick = { if (user.parsedRole() != role) onChangeRole(role) },
                        label = { Text(role.banglaLabel) },
                        leadingIcon = if (user.parsedRole() == role) {
                            { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "অ্যাকাউন্ট ডকুমেন্ট (users/${user.userId})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    DocFieldRow("userId (UID)", user.userId, mono = true)
                    DocFieldRow("email", user.email)
                    DocFieldRow("displayName", user.displayName)
                    DocFieldRow("phone", user.phone?.takeIf { it.isNotBlank() } ?: "—")
                    DocFieldRow("role", "${user.role} (${user.parsedRole().banglaLabel})")
                    DocFieldRow("active", if (user.active) "true (সক্রিয়)" else "false (নিষ্ক্রিয়)")
                    DocFieldRow("assignedCenter", user.assignedCenter?.takeIf { it.isNotBlank() } ?: "নির্ধারিত নয়")
                    DocFieldRow("assignedPara", user.assignedPara?.takeIf { it.isNotBlank() } ?: "নির্ধারিত নয়")
                    DocFieldRow("createdAt", user.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "—")
                    DocFieldRow("updatedAt", user.updatedAt?.toDate()?.let { dateFmt.format(it) } ?: "—")

                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("অ্যাকাউন্ট সক্রিয়", style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = user.active,
                                enabled = !isBusy && !isSelf,
                                onCheckedChange = onToggleActive,
                            )
                        }
                        OutlinedButton(
                            onClick = onEditArea,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("এলাকা নির্ধারণ")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DocFieldRow(key: String, value: String, mono: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = key,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(124.dp),
        )
        Text(
            text = value,
            style = if (mono) {
                MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace)
            } else {
                MaterialTheme.typography.bodySmall
            },
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun EditUserAreaDialog(
    user: UserProfile,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var center by remember(user.userId) { mutableStateOf(user.assignedCenter.orEmpty()) }
    var para by remember(user.userId) { mutableStateOf(user.assignedPara.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("এলাকা ও পাড়া নির্ধারণ") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(user.displayName, style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = center,
                    onValueChange = { center = it },
                    label = { Text("নির্ধারিত ভোটার এলাকা / কেন্দ্র") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = para,
                    onValueChange = { para = it },
                    label = { Text("নির্ধারিত পাড়া / মহল্লা") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(center, para) }) {
                Text("সংরক্ষণ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        },
    )
}

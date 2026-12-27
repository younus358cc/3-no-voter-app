package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.data.SampleWardData
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.Volunteer
import com.example.model.VolunteerStatus
import com.example.model.toBanglaDigits
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoleBadge
import com.example.ui.components.VolunteerStatusBadge

@Composable
fun TeamScreen(
    volunteersState: UiState<List<Volunteer>>,
    allUsersState: UiState<List<UserProfile>>,
    effectiveRole: UserRole,
    actualRole: UserRole,
    onAddVolunteer: (String, String, String, String, String, Long, Long, VolunteerStatus) -> Unit,
    onUpdateCoverage: (Volunteer, Long, VolunteerStatus) -> Unit,
    onUpdateUserRole: (UserProfile, UserRole) -> Unit,
    onOpenAdminPanel: () -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingVolunteer by remember { mutableStateOf<Volunteer?>(null) }
    val canManageVolunteers = effectiveRole == UserRole.ADMIN || effectiveRole == UserRole.COORDINATOR
    val isAdmin = actualRole == UserRole.ADMIN && effectiveRole == UserRole.ADMIN

    val volunteers = (volunteersState as? UiState.Success)?.data.orEmpty()
    val users = (allUsersState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "স্বেচ্ছাসেবক ও পোলিং এজেন্ট",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "মোট ${volunteers.size.toBanglaDigits()} জন সদস্য দায়িত্বপ্রাপ্ত",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (canManageVolunteers) {
                    Button(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_volunteer_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("যুক্ত করুন")
                    }
                }
            }
        }

        if (volunteers.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Groups,
                    title = "কোনো স্বেচ্ছাসেবক যুক্ত নেই",
                    description = "ড্যাশবোর্ড থেকে নমুনা তথ্য লোড করুন অথবা নতুন স্বেচ্ছাসেবক/পোলিং এজেন্ট যুক্ত করুন।",
                )
            }
        } else {
            items(volunteers, key = { it.id }) { vol ->
                val pct = (vol.coverageFraction() * 100).toInt()
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = vol.fullName.take(1),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(vol.fullName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${vol.roleTitle} • ${vol.assignedPara}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            VolunteerStatusBadge(vol.parsedStatus())
                        }
                        Text(
                            text = "কেন্দ্র: ${vol.assignedCenter}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = vol.phone.toBanglaDigits(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("কভারেজ অগ্রগতি", style = MaterialTheme.typography.labelSmall)
                            Text(
                                "${vol.coveredVoters.toBanglaDigits()} / ${vol.targetVoters.toBanglaDigits()} (${pct.toBanglaDigits()}%)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { vol.coverageFraction() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                        )
                        if (canManageVolunteers) {
                            OutlinedButton(
                                onClick = { editingVolunteer = vol },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("অগ্রগতি আপডেট করুন")
                            }
                        }
                    }
                }
            }
        }

        // Admin RBAC User Management
        if (isAdmin) {
            item {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "অ্যাকাউন্ট ও রোল ব্যবস্থাপনা",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    TextButton(
                        onClick = onOpenAdminPanel,
                        modifier = Modifier.testTag("team_open_admin_panel_button"),
                    ) {
                        Text("সব ডকুমেন্টস")
                    }
                }
            }
            items(users, key = { it.userId }) { u ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(u.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(u.email, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            RoleBadge(role = u.parsedRole())
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            UserRole.entries.forEach { r ->
                                FilterChip(
                                    selected = u.parsedRole() == r,
                                    onClick = { if (u.parsedRole() != r) onUpdateUserRole(u, r) },
                                    label = { Text(r.banglaLabel) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddVolunteerDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { name, phone, title, center, para, target ->
                onAddVolunteer(name, phone, title, center, para, target, 0L, VolunteerStatus.ACTIVE)
                showAddDialog = false
            },
        )
    }

    val targetVol = editingVolunteer
    if (targetVol != null) {
        UpdateCoverageDialog(
            volunteer = targetVol,
            onDismiss = { editingVolunteer = null },
            onSave = { cov, status ->
                onUpdateCoverage(targetVol, cov, status)
                editingVolunteer = null
            },
        )
    }
}

@Composable
private fun AddVolunteerDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, String, String, Long) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var roleTitle by remember { mutableStateOf("পোলিং এজেন্ট") }
    var para by remember { mutableStateOf("পূর্ব পাড়া") }
    var center by remember { mutableStateOf(SampleWardData.CENTER_EAST) }
    var target by remember { mutableStateOf("100") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন সদস্য যুক্ত করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("পূর্ণ নাম") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("মোবাইল নম্বর") }, singleLine = true)
                OutlinedTextField(value = roleTitle, onValueChange = { roleTitle = it }, label = { Text("পদবি (এজেন্ট/স্বেচ্ছাসেবক)") }, singleLine = true)
                OutlinedTextField(value = para, onValueChange = { para = it }, label = { Text("পাড়া/মহল্লা") }, singleLine = true)
                OutlinedTextField(value = center, onValueChange = { center = it }, label = { Text("ভোট কেন্দ্র") }, singleLine = true)
                OutlinedTextField(value = target, onValueChange = { target = it.filter(Char::isDigit) }, label = { Text("লক্ষ্যমাত্রা ভোটার সংখ্যা") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onAdd(name, phone, roleTitle, center, para, target.toLongOrNull() ?: 100L)
                    }
                }
            ) { Text("সংরক্ষণ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
    )
}

@Composable
private fun UpdateCoverageDialog(
    volunteer: Volunteer,
    onDismiss: () -> Unit,
    onSave: (Long, VolunteerStatus) -> Unit,
) {
    var covered by remember(volunteer.id) { mutableStateOf(volunteer.coveredVoters.toString()) }
    var status by remember(volunteer.id) { mutableStateOf(volunteer.parsedStatus()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(volunteer.fullName) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = covered,
                    onValueChange = { covered = it.filter(Char::isDigit) },
                    label = { Text("সম্পন্ন ভোটার সংখ্যা (লক্ষ্য ${volunteer.targetVoters.toBanglaDigits()})") },
                    singleLine = true,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VolunteerStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.banglaLabel) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(covered.toLongOrNull() ?: volunteer.coveredVoters, status) }) {
                Text("আপডেট")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
    )
}

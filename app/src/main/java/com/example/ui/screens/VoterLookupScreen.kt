package com.example.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AgeGroup
import com.example.model.Gender
import com.example.model.SupportStatus
import com.example.model.UiState
import com.example.model.UserRole
import com.example.model.Voter
import com.example.model.VoterFilterState
import com.example.model.VoterPrivatePii
import com.example.model.toBanglaDigits
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SupportStatusChip
import com.example.ui.components.printVoterSlip

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoterLookupScreen(
    voters: List<Voter>,
    filterState: VoterFilterState,
    centers: List<String>,
    paras: List<String>,
    effectiveRole: UserRole,
    actualRole: UserRole,
    selectedPiiState: UiState<VoterPrivatePii?>?,
    isBusy: Boolean,
    householdProvider: (Voter) -> List<Voter>,
    onQueryChange: (String) -> Unit,
    onCenterChange: (String?) -> Unit,
    onParaChange: (String?) -> Unit,
    onGenderChange: (Gender?) -> Unit,
    onAgeGroupChange: (AgeGroup?) -> Unit,
    onStatusChange: (SupportStatus?) -> Unit,
    onClearFilters: () -> Unit,
    onRequestPrivatePii: (Voter) -> Unit,
    onClearPrivatePii: () -> Unit,
    onUpdateVoter: (Voter, SupportStatus, String, Boolean?, () -> Unit) -> Unit,
    onDeleteVoter: (Voter, () -> Unit) -> Unit,
    onPrintAudit: (Voter) -> Unit,
) {
    var showFilters by remember { mutableStateOf(false) }
    var selectedVoter by remember { mutableStateOf<Voter?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Search Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = filterState.query,
                        onValueChange = onQueryChange,
                        placeholder = {
                            Text(
                                "নাম, পিতা/মাতা, ভোটার নং বা ক্রমিক...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "অনুসন্ধান") },
                        trailingIcon = {
                            if (filterState.query.isNotEmpty()) {
                                IconButton(onClick = { onQueryChange("") }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "মুছুন")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("voter_search_input"),
                    )
                    Surface(
                        color = if (showFilters || filterState.activeFilterCount > 0) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showFilters = !showFilters }
                            .testTag("toggle_filters_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = "ফিল্টার",
                                tint = if (showFilters || filterState.activeFilterCount > 0) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Quick Status Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = filterState.status == null,
                        onClick = { onStatusChange(null) },
                        label = { Text("সব (${voters.size.toBanglaDigits()})") },
                    )
                    SupportStatus.entries.forEach { st ->
                        FilterChip(
                            selected = filterState.status == st,
                            onClick = { onStatusChange(if (filterState.status == st) null else st) },
                            label = { Text(st.banglaLabel) },
                        )
                    }
                }

                // Quick Voter Area Chips (1162, 1163, 1164)
                if (centers.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = filterState.center == null,
                            onClick = { onCenterChange(null) },
                            label = { Text("সব এলাকা") },
                            modifier = Modifier.testTag("area_chip_all"),
                        )
                        centers.forEach { area ->
                            FilterChip(
                                selected = filterState.center == area,
                                onClick = { onCenterChange(if (filterState.center == area) null else area) },
                                label = { Text(area, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showFilters) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HorizontalDivider()
                        Text("পাড়া / মহল্লা", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = filterState.para == null,
                                onClick = { onParaChange(null) },
                                label = { Text("সব পাড়া") },
                            )
                            paras.forEach { p ->
                                FilterChip(
                                    selected = filterState.para == p,
                                    onClick = { onParaChange(if (filterState.para == p) null else p) },
                                    label = { Text(p) },
                                )
                            }
                        }

                        Text("ভোটার এলাকা", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = filterState.center == null,
                                onClick = { onCenterChange(null) },
                                label = { Text("সব এলাকা") },
                            )
                            centers.forEach { c ->
                                FilterChip(
                                    selected = filterState.center == c,
                                    onClick = { onCenterChange(if (filterState.center == c) null else c) },
                                    label = { Text(c, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                )
                            }
                        }

                        Text("লিঙ্গ ও বয়স গ্রুপ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Gender.entries.forEach { g ->
                                FilterChip(
                                    selected = filterState.gender == g,
                                    onClick = { onGenderChange(if (filterState.gender == g) null else g) },
                                    label = { Text(g.banglaLabel) },
                                )
                            }
                            AgeGroup.entries.forEach { ag ->
                                FilterChip(
                                    selected = filterState.ageGroup == ag,
                                    onClick = { onAgeGroupChange(if (filterState.ageGroup == ag) null else ag) },
                                    label = { Text(ag.banglaLabel) },
                                )
                            }
                        }

                        if (filterState.activeFilterCount > 0) {
                            TextButton(onClick = onClearFilters) {
                                Text("সব ফিল্টার রিসেট করুন")
                            }
                        }
                    }
                }
            }
        }

        // Results List
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "পাওয়া গেছে ${voters.size.toBanglaDigits()} জন ভোটার",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (effectiveRole == UserRole.VOLUNTEER) {
                        Text(
                            text = "NID ও ফোন সুরক্ষিত",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            if (voters.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Search,
                        title = "কোনো ভোটার পাওয়া যায়নি",
                        description = "অনুসন্ধান শব্দ বা ফিল্টার পরিবর্তন করে আবার চেষ্টা করুন।",
                    )
                }
            } else {
                items(voters, key = { it.id }) { voter ->
                    VoterListCard(
                        voter = voter,
                        onClick = { selectedVoter = voter },
                    )
                }
            }
        }
    }

    val activeVoter = selectedVoter
    if (activeVoter != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        LaunchedEffect(activeVoter.id, effectiveRole) {
            if (effectiveRole != UserRole.VOLUNTEER) {
                onRequestPrivatePii(activeVoter)
            } else {
                onClearPrivatePii()
            }
        }
        ModalBottomSheet(
            onDismissRequest = {
                selectedVoter = null
                onClearPrivatePii()
            },
            sheetState = sheetState,
        ) {
            VoterDetailSheetContent(
                voter = activeVoter,
                householdMembers = householdProvider(activeVoter),
                effectiveRole = effectiveRole,
                actualRole = actualRole,
                piiState = selectedPiiState,
                isBusy = isBusy,
                onSave = { st, note, verified ->
                    onUpdateVoter(activeVoter, st, note, verified) {
                        selectedVoter = null
                        onClearPrivatePii()
                    }
                },
                onDelete = {
                    onDeleteVoter(activeVoter) {
                        selectedVoter = null
                        onClearPrivatePii()
                    }
                },
                onPrintAudit = { onPrintAudit(activeVoter) },
                onSelectMember = { member -> selectedVoter = member },
            )
        }
    }
}

@Composable
private fun VoterListCard(
    voter: Voter,
    onClick: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("voter_card_${voter.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = voter.serialNo.toBanglaDigits(),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = voter.fullName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (voter.verified) {
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "যাচাইকৃত",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Text(
                            text = "পিতা/স্বামী: ${voter.fatherOrHusbandName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!voter.motherName.isNullOrBlank()) {
                            Text(
                                text = "মাতা: ${voter.motherName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                SupportStatusChip(status = voter.parsedStatus())
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        Icons.Rounded.Home,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (voter.houseName.isNotBlank() && voter.houseName != "—") {
                            "${voter.para}, ${voter.houseName}"
                        } else {
                            voter.para.ifBlank { voter.voterArea }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "${voter.parsedGender().banglaLabel}, ${voter.age.toBanglaDigits()} বছর",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${voter.pollingCenter} • ${voter.boothNo}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (voter.occupation.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = voter.occupation,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = "ভোটার নং: ${voter.voterNo.toBanglaDigits()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun VoterDetailSheetContent(
    voter: Voter,
    householdMembers: List<Voter>,
    effectiveRole: UserRole,
    actualRole: UserRole,
    piiState: UiState<VoterPrivatePii?>?,
    isBusy: Boolean,
    onSave: (SupportStatus, String, Boolean?) -> Unit,
    onDelete: () -> Unit,
    onPrintAudit: () -> Unit,
    onSelectMember: (Voter) -> Unit,
) {
    val context = LocalContext.current
    var selectedStatus by remember(voter.id) { mutableStateOf(voter.parsedStatus()) }
    var noteText by remember(voter.id) { mutableStateOf(voter.followUpNote.orEmpty()) }
    var verifiedFlag by remember(voter.id) { mutableStateOf(voter.verified) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val canVerify = effectiveRole == UserRole.ADMIN || effectiveRole == UserRole.COORDINATOR
    val canDelete = actualRole == UserRole.ADMIN && effectiveRole == UserRole.ADMIN && !voter.isBundled
    val canPrintSlip = effectiveRole == UserRole.ADMIN || effectiveRole == UserRole.COORDINATOR

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ক্রমিক ${voter.serialNo.toBanglaDigits()} • ভোটার নং ${voter.voterNo.toBanglaDigits()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = voter.fullName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "পিতা/স্বামী: ${voter.fatherOrHusbandName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!voter.motherName.isNullOrBlank()) {
                    Text(
                        text = "মাতা: ${voter.motherName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            SupportStatusChip(status = selectedStatus)
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DetailRow("ভোটার এলাকা", voter.pollingCenter)
                DetailRow("তালিকা", voter.boothNo)
                DetailRow(
                    "পাড়া ও বাড়ি",
                    if (voter.houseName.isNotBlank() && voter.houseName != "—") "${voter.para} — ${voter.houseName}" else voter.para,
                )
                if (voter.occupation.isNotBlank()) {
                    DetailRow("পেশা", voter.occupation)
                }
                DetailRow("বয়স ও লিঙ্গ", "${voter.age.toBanglaDigits()} বছর (${voter.parsedAgeGroup().banglaLabel}) • ${voter.parsedGender().banglaLabel}")
                if (!voter.isBundled) {
                    DetailRow("NID (মাস্কড)", voter.maskedNid ?: "—")
                    DetailRow("ফোন (মাস্কড)", voter.maskedPhone ?: "—")
                }
            }
        }

        // Split PII Isolated Card (Admin/Coordinator only)
        if (effectiveRole == UserRole.VOLUNTEER) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "স্বেচ্ছাসেবক ভিউতে পূর্ণ NID, জন্ম তারিখ ও পূর্ণ মোবাইল নম্বর গোপনীয় রাখা হয়েছে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        } else {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "সংরক্ষিত ব্যক্তিগত তথ্য (অনুমোদিত অ্যাক্সেস)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    when (piiState) {
                        is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        is UiState.Error -> Text(piiState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        is UiState.Success -> {
                            val pii = piiState.data
                            if (pii == null) {
                                Text("কোনো অতিরিক্ত ব্যক্তিগত তথ্য নেই", style = MaterialTheme.typography.bodySmall)
                            } else {
                                if (!pii.rawNid.isNullOrBlank()) DetailRow("পূর্ণ NID", pii.rawNid)
                                if (!pii.rawDob.isNullOrBlank()) DetailRow("জন্ম তারিখ", pii.rawDob)
                                if (!pii.fullPhone.isNullOrBlank()) DetailRow("মোবাইল", pii.fullPhone)
                                if (!pii.fullAddress.isNullOrBlank()) DetailRow("পূর্ণ ঠিকানা", pii.fullAddress)
                            }
                        }
                        null -> {}
                    }
                }
            }
        }

        // Support Status Selector
        Text("সমর্থন অবস্থা হালনাগাদ করুন", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SupportStatus.entries.forEach { st ->
                FilterChip(
                    selected = selectedStatus == st,
                    onClick = { selectedStatus = st },
                    label = { Text(st.banglaLabel) },
                )
            }
        }

        if (canVerify) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("মাঠপর্যায়ে যাচাইকৃত হিসেবে চিহ্নিত করুন", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = verifiedFlag, onCheckedChange = { verifiedFlag = it })
            }
        }

        OutlinedTextField(
            value = noteText,
            onValueChange = { if (it.length <= 500) noteText = it },
            label = { Text("ফলো-আপ নোট / মন্তব্য") },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 84.dp)
                .testTag("voter_note_input"),
        )

        // Household Members
        if (householdMembers.isNotEmpty()) {
            Text(
                text = "একই বাড়ির অন্যান্য ভোটার (${householdMembers.size.toBanglaDigits()} জন)",
                style = MaterialTheme.typography.titleSmall,
            )
            householdMembers.forEach { member ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectMember(member) },
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(member.fullName, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                Text("ক্রমিক ${member.serialNo.toBanglaDigits()} • ${member.parsedGender().banglaLabel}, ${member.age.toBanglaDigits()} বছর", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        SupportStatusChip(member.parsedStatus())
                    }
                }
            }
        }

        // Actions
        Button(
            onClick = { onSave(selectedStatus, noteText, if (canVerify) verifiedFlag else null) },
            enabled = !isBusy,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("save_voter_update_button"),
        ) {
            Text(if (isBusy) "সংরক্ষণ হচ্ছে..." else "পরিবর্তন সংরক্ষণ করুন")
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (canPrintSlip) {
                OutlinedButton(
                    onClick = {
                        printVoterSlip(context, voter)
                        onPrintAudit()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("print_voter_slip_button"),
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("স্লিপ প্রিন্ট")
                }
            }
            if (canDelete) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("delete_voter_button"),
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = "মুছুন", modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("ভোটার মুছে ফেলবেন?") },
            text = { Text("${voter.fullName} (ক্রমিক ${voter.serialNo.toBanglaDigits()}) স্থায়ীভাবে মুছে ফেলা হবে।") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    }
                ) {
                    Text("হ্যাঁ, মুছুন", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("বাতিল") }
            },
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

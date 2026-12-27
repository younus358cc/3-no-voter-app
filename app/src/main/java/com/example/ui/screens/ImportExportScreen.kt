package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CsvTargetField
import com.example.data.CsvUtils
import com.example.data.SampleWardData
import com.example.model.UserRole
import com.example.model.Voter
import com.example.model.toBanglaDigits
import com.example.ui.components.EmptyStateCard
import com.example.ui.viewmodel.CsvImportState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ImportExportScreen(
    effectiveRole: UserRole,
    actualRole: UserRole,
    voters: List<Voter>,
    csvState: CsvImportState,
    isBusy: Boolean,
    onLoadCsvText: (String, String) -> Unit,
    onUpdateMapping: (CsvTargetField, Int?) -> Unit,
    onClearCsv: () -> Unit,
    onCommitImport: () -> Unit,
    onSeedSampleData: () -> Unit,
    onExportCompleted: (Int) -> Unit,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hasAccess = actualRole == UserRole.ADMIN && effectiveRole == UserRole.ADMIN

    val openCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }
                if (!text.isNullOrBlank()) {
                    onLoadCsvText(uri.lastPathSegment ?: "voter_list.csv", text)
                } else {
                    onMessage("ফাইলটি পড়া যায়নি বা খালি।")
                }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val csvData = CsvUtils.exportVotersToCsv(voters)
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                            it.write(csvData)
                        }
                    }.isSuccess
                }
                if (ok) {
                    onExportCompleted(voters.size)
                    onMessage("CSV ফাইল সফলভাবে এক্সপোর্ট হয়েছে")
                } else {
                    onMessage("CSV এক্সপোর্ট ব্যর্থ হয়েছে")
                }
            }
        }
    }

    if (!hasAccess) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            EmptyStateCard(
                icon = Icons.Rounded.Lock,
                title = "শুধুমাত্র অ্যাডমিনের জন্য সংরক্ষিত",
                description = "গোপনীয়তা ও নীতিমালা রক্ষার্থে CSV ভোটার ইমপোর্ট ও এক্সপোর্ট শুধুমাত্র অ্যাডমিন অ্যাকাউন্ট থেকে করা যাবে।",
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = "CSV ইমপোর্ট ম্যাপার ও এক্সপোর্ট",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "৩ নং ওয়ার্ডের ভোটার তালিকা কলাম মিলিয়ে নিরাপদে যুক্ত করুন",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Action Buttons Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { openCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("pick_csv_file_button"),
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("CSV ফাইল নির্বাচন করুন")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onLoadCsvText("sample_ward3_15.csv", SampleWardData.sampleCsvContent) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("load_sample_csv_preview_button"),
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("নমুনা CSV ম্যাপার", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { exportCsvLauncher.launch("ward3_voters_masked.csv") },
                            enabled = voters.isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_csv_button"),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("CSV এক্সপোর্ট", maxLines = 1)
                        }
                    }
                    TextButton(
                        onClick = onSeedSampleData,
                        enabled = !isBusy,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text("সরাসরি ১৫ জন নমুনা ভোটার ও ৫ জন স্বেচ্ছাসেবক লোড করুন")
                    }
                }
            }
        }

        // Column Mapper Section
        val parsed = csvState.parsed
        if (parsed != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("কলাম ম্যাপিং: ${csvState.sourceName}", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "মোট ${parsed.rows.size.toBanglaDigits()} টি সারি • বৈধ ${csvState.previewDrafts.size.toBanglaDigits()} জন",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            TextButton(onClick = onClearCsv) { Text("বাতিল") }
                        }

                        CsvTargetField.entries.forEach { field ->
                            ColumnMappingRow(
                                field = field,
                                headers = parsed.headers,
                                selectedIndex = csvState.mapping[field],
                                onSelect = { idx -> onUpdateMapping(field, idx) },
                            )
                        }

                        Spacer(Modifier.height(6.dp))
                        Text("প্রিভিউ (প্রথম ৩ জন)", style = MaterialTheme.typography.titleSmall)
                        csvState.previewDrafts.take(3).forEach { d ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("${d.serialNo.toBanglaDigits()}. ${d.fullName} (${d.gender.banglaLabel}, ${d.age.toBanglaDigits()})", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                    Text("${d.para} • ${d.houseName} • ${d.pollingCenter}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = onCommitImport,
                            enabled = !csvState.isImporting && csvState.previewDrafts.isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("commit_csv_import_button"),
                        ) {
                            if (csvState.isImporting) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(Modifier.width(8.dp))
                                Text("ডাটাবেসে সংরক্ষণ হচ্ছে...")
                            } else {
                                Text("${csvState.previewDrafts.size.toBanglaDigits()} জন ভোটার ইমপোর্ট নিশ্চিত করুন")
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "নির্দেশনা: বাংলা বা ইংরেজি হেডারসহ UTF-8 CSV ফাইল আপলোড করুন। Excel ফাইল (.xlsx) হলে প্রথমে 'CSV UTF-8' হিসেবে সেভ করে নিন। এক্সপোর্টে কেবল মাস্কড NID/ফোন যুক্ত হয়।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnMappingRow(
    field: CsvTargetField,
    headers: List<String>,
    selectedIndex: Int?,
    onSelect: (Int?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = selectedIndex?.let { headers.getOrNull(it) } ?: "ম্যাপ করা হয়নি"

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = if (field.required) "${field.banglaLabel} *" else field.banglaLabel,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
        )
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.height(48.dp),
            ) {
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(
                    text = { Text("ম্যাপ করবেন না") },
                    onClick = { onSelect(null); expanded = false },
                )
                headers.forEachIndexed { idx, h ->
                    DropdownMenuItem(
                        text = { Text(h) },
                        onClick = { onSelect(idx); expanded = false },
                    )
                }
            }
        }
    }
}

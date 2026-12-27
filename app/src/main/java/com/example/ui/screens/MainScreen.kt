package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOut
import com.example.data.CampaignRepository
import com.example.data.WardVoterAssetLoader
import com.example.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.viewmodel.CampaignViewModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    DASHBOARD("হোম", Icons.Rounded.Home, Icons.Outlined.Home, "tab_dashboard"),
    VOTERS("ভোটার", Icons.Rounded.Search, Icons.Outlined.Search, "tab_voters"),
    TEAM("দল", Icons.Rounded.Groups, Icons.Outlined.Groups, "tab_team"),
    IMPORT("ইমপোর্ট", Icons.Rounded.UploadFile, Icons.Outlined.UploadFile, "tab_import"),
    PROFILE("প্রোফাইল", Icons.Rounded.Person, Icons.Outlined.Person, "tab_profile"),
}

@Composable
fun MainScreen(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CampaignViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CampaignViewModel(
                    repository = CampaignRepository(db),
                    currentUserId = currentUserId,
                    assetLoader = WardVoterAssetLoader(app),
                )
            }
        }
    )

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(AppTab.DASHBOARD) }
    var showAnalyticsScreen by rememberSaveable { mutableStateOf(false) }
    var showAdminPanel by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showAdminPanel || showAnalyticsScreen || currentTab != AppTab.DASHBOARD) {
        when {
            showAdminPanel -> showAdminPanel = false
            showAnalyticsScreen -> showAnalyticsScreen = false
            else -> currentTab = AppTab.DASHBOARD
        }
    }

    val profileError by viewModel.profileError.collectAsStateWithLifecycle()
    val myProfileState by viewModel.myProfile.collectAsStateWithLifecycle()
    val actualRole by viewModel.actualRole.collectAsStateWithLifecycle()
    val effectiveRole by viewModel.effectiveRole.collectAsStateWithLifecycle()
    val previewOverride by viewModel.previewRoleOverride.collectAsStateWithLifecycle()
    val votersState by viewModel.votersState.collectAsStateWithLifecycle()
    val filteredVoters by viewModel.filteredVoters.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val centers by viewModel.availableCenters.collectAsStateWithLifecycle()
    val paras by viewModel.availableParas.collectAsStateWithLifecycle()
    val analytics by viewModel.analytics.collectAsStateWithLifecycle()
    val analyticsAreaFilter by viewModel.analyticsAreaFilter.collectAsStateWithLifecycle()
    val filteredAnalytics by viewModel.filteredAnalytics.collectAsStateWithLifecycle()
    val volunteersState by viewModel.volunteersState.collectAsStateWithLifecycle()
    val allUsersState by viewModel.allUsersState.collectAsStateWithLifecycle()
    val voterStatusDocs by viewModel.voterStatusDocs.collectAsStateWithLifecycle()
    val remoteVoterDocs by viewModel.remoteVoterDocs.collectAsStateWithLifecycle()
    val bundledVoterCount by viewModel.bundledVoterCount.collectAsStateWithLifecycle()
    val auditLogsState by viewModel.auditLogsState.collectAsStateWithLifecycle()
    val selectedPiiState by viewModel.selectedVoterPii.collectAsStateWithLifecycle()
    val csvState by viewModel.csvState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    if (profileError != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            EmptyStateCard(
                icon = Icons.Rounded.Person,
                title = "সংযোগে সমস্যা হয়েছে",
                description = profileError.orEmpty(),
                action = {
                    Button(onClick = { viewModel.bootstrapProfile() }) {
                        Text("পুনরায় চেষ্টা করুন")
                    }
                }
            )
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    currentTab = tab
                                    showAnalyticsScreen = false
                                    showAdminPanel = false
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.statusBarsPadding(),
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    currentTab = tab
                                    showAnalyticsScreen = false
                                    showAdminPanel = false
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    if (showAdminPanel && actualRole == com.example.model.UserRole.ADMIN) {
                        AdminPanelScreen(
                            allUsersState = allUsersState,
                            voterStatusDocs = voterStatusDocs,
                            remoteVoterDocs = remoteVoterDocs,
                            bundledVoterCount = bundledVoterCount,
                            volunteersState = volunteersState,
                            auditLogsState = auditLogsState,
                            currentUserId = currentUserId,
                            isBusy = isBusy,
                            onUpdateUserAccount = { user, role, active, center, para ->
                                viewModel.updateUserAccount(user, role, active, center, para)
                            },
                            onBack = { showAdminPanel = false },
                        )
                    } else when (currentTab) {
                        AppTab.DASHBOARD -> if (showAnalyticsScreen) {
                            AnalyticsScreen(
                                analytics = filteredAnalytics,
                                selectedArea = analyticsAreaFilter,
                                availableAreas = centers,
                                volunteersState = volunteersState,
                                effectiveRole = effectiveRole,
                                isPreviewRole = previewOverride != null,
                                onAreaSelected = { viewModel.setAnalyticsAreaFilter(it) },
                                onDrillDownStatus = { status ->
                                    viewModel.openLookupWithFilter(status, analyticsAreaFilter)
                                    showAnalyticsScreen = false
                                    currentTab = AppTab.VOTERS
                                },
                                onBack = { showAnalyticsScreen = false },
                            )
                        } else {
                            val profileData = (myProfileState as? UiState.Success)?.data
                            val totalUsersCount = (allUsersState as? UiState.Success)?.data?.size ?: 0
                            DashboardScreen(
                                votersState = votersState,
                                volunteersState = volunteersState,
                                analytics = analytics,
                                effectiveRole = effectiveRole,
                                actualRole = actualRole,
                                isPreviewRole = previewOverride != null,
                                currentUserName = profileData?.displayName.orEmpty(),
                                totalUsersCount = totalUsersCount,
                                isBusy = isBusy,
                                onSeedSampleData = { viewModel.seedSampleData() },
                                onNavigateToLookup = { currentTab = AppTab.VOTERS },
                                onNavigateToAnalytics = { showAnalyticsScreen = true },
                                onNavigateToImport = { currentTab = AppTab.IMPORT },
                                onNavigateToAdminPanel = {
                                    if (actualRole == com.example.model.UserRole.ADMIN) {
                                        showAdminPanel = true
                                    }
                                },
                                onNavigateToUserPanel = { currentTab = AppTab.PROFILE },
                            )
                        }
                        AppTab.VOTERS -> VoterLookupScreen(
                            voters = filteredVoters,
                            filterState = filterState,
                            centers = centers,
                            paras = paras,
                            effectiveRole = effectiveRole,
                            actualRole = actualRole,
                            selectedPiiState = selectedPiiState,
                            isBusy = isBusy,
                            householdProvider = { viewModel.householdMembersOf(it) },
                            onQueryChange = { viewModel.updateQuery(it) },
                            onCenterChange = { viewModel.toggleCenterFilter(it) },
                            onParaChange = { viewModel.toggleParaFilter(it) },
                            onGenderChange = { viewModel.toggleGenderFilter(it) },
                            onAgeGroupChange = { viewModel.toggleAgeGroupFilter(it) },
                            onStatusChange = { viewModel.toggleStatusFilter(it) },
                            onClearFilters = { viewModel.clearFilters() },
                            onRequestPrivatePii = { voter -> viewModel.loadPrivatePii(voter) },
                            onClearPrivatePii = { viewModel.clearSelectedPii() },
                            onUpdateVoter = { v, st, note, ver, done ->
                                viewModel.updateVoter(v, st, note, ver, done)
                            },
                            onDeleteVoter = { v, done -> viewModel.deleteVoter(v, done) },
                            onPrintAudit = { viewModel.recordSlipPrintAudit(it) },
                        )
                        AppTab.TEAM -> TeamScreen(
                            volunteersState = volunteersState,
                            allUsersState = allUsersState,
                            effectiveRole = effectiveRole,
                            actualRole = actualRole,
                            onAddVolunteer = { n, p, r, c, para, t, cov, st ->
                                viewModel.addVolunteer(n, p, r, c, para, t, cov, st)
                            },
                            onUpdateCoverage = { vol, cov, st ->
                                viewModel.updateVolunteerCoverage(vol, cov, st)
                            },
                            onUpdateUserRole = { u, role ->
                                viewModel.updateUserRole(u, role)
                            },
                            onOpenAdminPanel = { showAdminPanel = true },
                        )
                        AppTab.IMPORT -> ImportExportScreen(
                            effectiveRole = effectiveRole,
                            actualRole = actualRole,
                            voters = (votersState as? UiState.Success)?.data.orEmpty(),
                            csvState = csvState,
                            isBusy = isBusy,
                            onLoadCsvText = { name, raw -> viewModel.loadCsvText(name, raw) },
                            onUpdateMapping = { field, idx -> viewModel.updateCsvColumnMapping(field, idx) },
                            onClearCsv = { viewModel.clearCsvState() },
                            onCommitImport = { viewModel.commitCsvImport() },
                            onSeedSampleData = { viewModel.seedSampleData() },
                            onExportCompleted = { count -> viewModel.recordExportAudit(count) },
                            onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                        )
                        AppTab.PROFILE -> ProfileScreen(
                            profileState = myProfileState,
                            actualRole = actualRole,
                            effectiveRole = effectiveRole,
                            previewOverride = previewOverride,
                            auditLogsState = auditLogsState,
                            onSetPreviewRole = { viewModel.setPreviewRole(it) },
                            onOpenAdminPanel = { showAdminPanel = true },
                            onSignOut = {
                                signOut(credentialManager = credentialManager, scope = scope)
                            },
                        )
                    }
                }
            }
        }
    }
}

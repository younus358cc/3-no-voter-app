package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CampaignRepository
import com.example.data.CsvTargetField
import com.example.data.CsvUtils
import com.example.data.ParsedCsv
import com.example.data.WardMetadata
import com.example.data.WardVoterAssetLoader
import com.example.model.ActionType
import com.example.model.ActivityLog
import com.example.model.AgeGroup
import com.example.model.Gender
import com.example.model.SupportStatus
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.Voter
import com.example.model.VoterDraft
import com.example.model.VoterFilterState
import com.example.model.VoterPrivatePii
import com.example.model.VoterStatusOverlay
import com.example.model.Volunteer
import com.example.model.VolunteerStatus
import com.example.model.normalizeForSearch
import com.example.model.toBanglaDigits
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CenterBreakdown(
    val centerName: String,
    val confirmed: Int,
    val likely: Int,
    val undecided: Int,
    val away: Int,
) {
    val total: Int get() = confirmed + likely + undecided + away
}

data class AgeGroupBreakdown(
    val ageGroup: AgeGroup,
    val confirmed: Int,
    val likely: Int,
    val undecided: Int,
    val away: Int,
) {
    val total: Int get() = confirmed + likely + undecided + away
}

data class GenderBreakdown(
    val gender: Gender,
    val confirmed: Int,
    val likely: Int,
    val undecided: Int,
    val away: Int,
) {
    val total: Int get() = confirmed + likely + undecided + away
}

data class CampaignAnalytics(
    val totalVoters: Int = 0,
    val verifiedVoters: Int = 0,
    val confirmedSupporters: Int = 0,
    val likelySupporters: Int = 0,
    val undecidedVoters: Int = 0,
    val awayVoters: Int = 0,
    val centerBreakdowns: List<CenterBreakdown> = emptyList(),
    val ageGroupBreakdowns: List<AgeGroupBreakdown> = emptyList(),
    val genderBreakdowns: List<GenderBreakdown> = emptyList(),
)

data class CsvImportState(
    val sourceName: String = "",
    val parsed: ParsedCsv? = null,
    val mapping: Map<CsvTargetField, Int> = emptyMap(),
    val previewDrafts: List<VoterDraft> = emptyList(),
    val isImporting: Boolean = false,
)

private data class IndexedVoter(
    val voter: Voter,
    val searchBlob: String,
)

@OptIn(ExperimentalCoroutinesApi::class)
class CampaignViewModel(
    private val repository: CampaignRepository,
    val currentUserId: String,
    private val assetLoader: WardVoterAssetLoader? = null,
) : ViewModel() {

    private val _profileReady = MutableStateFlow(false)
    private val _profileError = MutableStateFlow<String?>(null)
    val profileError: StateFlow<String?> = _profileError.asStateFlow()

    private val _wardMetadata = MutableStateFlow(WardMetadata())
    val wardMetadata: StateFlow<WardMetadata> = _wardMetadata.asStateFlow()

    private val _bundledVoters = MutableStateFlow<List<Voter>?>(null)

    private val _previewRoleOverride = MutableStateFlow<UserRole?>(null)
    val previewRoleOverride: StateFlow<UserRole?> = _previewRoleOverride.asStateFlow()

    private val _filterState = MutableStateFlow(VoterFilterState())
    val filterState: StateFlow<VoterFilterState> = _filterState.asStateFlow()

    private val _analyticsAreaFilter = MutableStateFlow<String?>(null)
    val analyticsAreaFilter: StateFlow<String?> = _analyticsAreaFilter.asStateFlow()

    private val _selectedVoterPii = MutableStateFlow<UiState<VoterPrivatePii?>?>(null)
    val selectedVoterPii: StateFlow<UiState<VoterPrivatePii?>?> = _selectedVoterPii.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _csvState = MutableStateFlow(CsvImportState())
    val csvState: StateFlow<CsvImportState> = _csvState.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    init {
        loadBundledRoster()
        bootstrapProfile()
    }

    private fun loadBundledRoster() {
        val loader = assetLoader ?: run {
            _bundledVoters.value = emptyList()
            return
        }
        viewModelScope.launch {
            runCatching { loader.loadBundledVoters() }
                .onSuccess { (meta, list) ->
                    _wardMetadata.value = meta
                    _bundledVoters.value = list
                }
                .onFailure { e ->
                    Log.w(TAG, "Failed to load bundled ward3_voters.json", e)
                    _bundledVoters.value = emptyList()
                }
        }
    }

    fun bootstrapProfile() {
        viewModelScope.launch {
            _profileError.value = null
            repository.ensureUserProfile()
                .onSuccess { _profileReady.value = true }
                .onFailure { e ->
                    Log.w(TAG, "Profile bootstrap failed", e)
                    _profileError.value = e.localizedMessage ?: "প্রোফাইল প্রস্তুত করতে সমস্যা হয়েছে"
                }
        }
    }

    val myProfile: StateFlow<UiState<UserProfile?>> = _profileReady
        .flatMapLatest { ready ->
            if (!ready) flowOf<UiState<UserProfile?>>(UiState.Loading)
            else repository.observeMyProfile(currentUserId)
                .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
                .catch { error -> emit(unwrapToUiError(error, "প্রোফাইল লোড ব্যর্থ")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val actualRole: StateFlow<UserRole> = myProfile
        .map { state -> (state as? UiState.Success)?.data?.parsedRole() ?: UserRole.VOLUNTEER }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UserRole.VOLUNTEER)

    val effectiveRole: StateFlow<UserRole> = combine(actualRole, _previewRoleOverride) { actual, preview ->
        if (actual == UserRole.ADMIN && preview != null) preview else actual
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UserRole.VOLUNTEER)

    private val remoteVotersFlow = _profileReady
        .flatMapLatest { ready ->
            if (!ready) flowOf(emptyList())
            else repository.observeVoters(currentUserId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "Remote voters stream failed", error)
                    emit(emptyList())
                }
        }

    private val voterStatusesFlow: StateFlow<Map<String, VoterStatusOverlay>> = _profileReady
        .flatMapLatest { ready ->
            if (!ready) flowOf(emptyMap())
            else repository.observeVoterStatuses(currentUserId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "Voter status overlays stream failed", error)
                    emit(emptyMap())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyMap())

    val voterStatusDocs: StateFlow<List<VoterStatusOverlay>> = voterStatusesFlow
        .map { map ->
            map.values.sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val votersState: StateFlow<UiState<List<Voter>>> = combine(
        _bundledVoters,
        remoteVotersFlow,
        voterStatusesFlow,
    ) { bundled, remote, overlays ->
        if (bundled == null) {
            UiState.Loading
        } else {
            val bundledIds = HashSet<String>(bundled.size * 2)
            val merged = ArrayList<Voter>(bundled.size + remote.size)
            for (v in bundled) {
                bundledIds.add(v.id)
                val ov = overlays[v.id]
                if (ov != null) {
                    merged.add(
                        v.copy(
                            supportStatus = ov.supportStatus,
                            verified = ov.verified,
                            followUpNote = ov.followUpNote,
                            updatedByUid = ov.updatedByUid,
                            updatedAt = ov.updatedAt,
                        )
                    )
                } else {
                    merged.add(v)
                }
            }
            for (rv in remote) {
                if (!bundledIds.contains(rv.id)) {
                    merged.add(rv)
                }
            }
            UiState.Success(merged)
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val indexedVoters: StateFlow<List<IndexedVoter>> = votersState
        .map { state ->
            val list = (state as? UiState.Success)?.data.orEmpty()
            list.map { v ->
                val rawBlob = buildString(180) {
                    append(v.fullName).append(' ')
                    append(v.fatherOrHusbandName).append(' ')
                    v.motherName?.let { append(it).append(' ') }
                    append(v.voterNo).append(' ')
                    append(v.serialNo).append(' ')
                    append(v.voterArea).append(' ')
                    append(v.voterAreaCode).append(' ')
                    append(v.para).append(' ')
                    append(v.houseName).append(' ')
                    append(v.pollingCenter).append(' ')
                    append(v.occupation).append(' ')
                    v.fullAddress?.let { append(it) }
                }
                IndexedVoter(v, normalizeForSearch(rawBlob))
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val volunteersState: StateFlow<UiState<List<Volunteer>>> = _profileReady
        .flatMapLatest { ready ->
            if (!ready) flowOf<UiState<List<Volunteer>>>(UiState.Loading)
            else repository.observeVolunteers(currentUserId)
                .map<List<Volunteer>, UiState<List<Volunteer>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapToUiError(error, "স্বেচ্ছাসেবক তালিকা লোড ব্যর্থ")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val allUsersState: StateFlow<UiState<List<UserProfile>>> = actualRole
        .flatMapLatest { role ->
            if (role != UserRole.ADMIN) flowOf<UiState<List<UserProfile>>>(UiState.Success(emptyList()))
            else repository.observeAllUsers(currentUserId)
                .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapToUiError(error, "ব্যবহারকারী তালিকা লোড ব্যর্থ")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    val auditLogsState: StateFlow<UiState<List<ActivityLog>>> = actualRole
        .flatMapLatest { role ->
            if (role != UserRole.ADMIN) flowOf<UiState<List<ActivityLog>>>(UiState.Success(emptyList()))
            else repository.observeActivityLogs(currentUserId)
                .map<List<ActivityLog>, UiState<List<ActivityLog>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapToUiError(error, "অডিট লগ লোড ব্যর্থ")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    val filteredVoters: StateFlow<List<Voter>> = combine(indexedVoters, _filterState) { indexed, filter ->
        val normalized = normalizeForSearch(filter.query)
        val tokens = if (normalized.isEmpty()) emptyList() else normalized.split(' ').filter { it.isNotEmpty() }
        indexed.asSequence()
            .filter { (v, blob) ->
                val matchQuery = tokens.isEmpty() || tokens.all { blob.contains(it) }
                val matchCenter = filter.center == null || v.pollingCenter == filter.center
                val matchPara = filter.para == null || v.para == filter.para
                val matchGender = filter.gender == null || v.parsedGender() == filter.gender
                val matchAge = filter.ageGroup == null || v.parsedAgeGroup() == filter.ageGroup
                val matchStatus = filter.status == null || v.parsedStatus() == filter.status
                matchQuery && matchCenter && matchPara && matchGender && matchAge && matchStatus
            }
            .map { it.voter }
            .toList()
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val availableCenters: StateFlow<List<String>> = votersState
        .map { state ->
            (state as? UiState.Success)?.data.orEmpty()
                .map { it.pollingCenter }
                .distinct()
                .sorted()
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val availableParas: StateFlow<List<String>> = votersState
        .map { state ->
            (state as? UiState.Success)?.data.orEmpty()
                .groupingBy { it.para }
                .eachCount()
                .entries
                .filter { it.key.isNotBlank() && it.key != "—" }
                .sortedByDescending { it.value }
                .take(18)
                .map { it.key }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val analytics: StateFlow<CampaignAnalytics> = votersState
        .map { state ->
            val voters = (state as? UiState.Success)?.data.orEmpty()
            buildAnalytics(voters)
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CampaignAnalytics())

    val filteredAnalytics: StateFlow<CampaignAnalytics> = combine(votersState, _analyticsAreaFilter) { state, area ->
        val voters = (state as? UiState.Success)?.data.orEmpty()
        val scoped = if (area == null) voters else voters.filter { it.pollingCenter == area }
        buildAnalytics(scoped)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CampaignAnalytics())

    private fun buildAnalytics(voters: List<Voter>): CampaignAnalytics {
        var verified = 0
        var confirmed = 0
        var likely = 0
        var undecided = 0
        var away = 0

        val centerMap = LinkedHashMap<String, IntArray>()
        val ageMap = LinkedHashMap<AgeGroup, IntArray>()
        AgeGroup.entries.forEach { ageMap[it] = IntArray(4) }
        val genderMap = LinkedHashMap<Gender, IntArray>()
        Gender.entries.forEach { genderMap[it] = IntArray(4) }

        for (v in voters) {
            if (v.verified) verified++
            val status = v.parsedStatus()
            val idx = when (status) {
                SupportStatus.CONFIRMED -> {
                    confirmed++
                    0
                }
                SupportStatus.LIKELY -> {
                    likely++
                    1
                }
                SupportStatus.UNDECIDED -> {
                    undecided++
                    2
                }
                SupportStatus.AWAY -> {
                    away++
                    3
                }
            }
            val cCounts = centerMap.getOrPut(v.pollingCenter) { IntArray(4) }
            cCounts[idx]++
            ageMap.getValue(v.parsedAgeGroup())[idx]++
            genderMap.getValue(v.parsedGender())[idx]++
        }

        val byCenter = centerMap.entries
            .map { (center, c) ->
                CenterBreakdown(
                    centerName = center,
                    confirmed = c[0],
                    likely = c[1],
                    undecided = c[2],
                    away = c[3],
                )
            }
            .sortedByDescending { it.total }

        val byAge = ageMap.entries.map { (group, c) ->
            AgeGroupBreakdown(
                ageGroup = group,
                confirmed = c[0],
                likely = c[1],
                undecided = c[2],
                away = c[3],
            )
        }

        val byGender = genderMap.entries.map { (gender, c) ->
            GenderBreakdown(
                gender = gender,
                confirmed = c[0],
                likely = c[1],
                undecided = c[2],
                away = c[3],
            )
        }

        return CampaignAnalytics(
            totalVoters = voters.size,
            verifiedVoters = verified,
            confirmedSupporters = confirmed,
            likelySupporters = likely,
            undecidedVoters = undecided,
            awayVoters = away,
            centerBreakdowns = byCenter,
            ageGroupBreakdowns = byAge,
            genderBreakdowns = byGender,
        )
    }

    fun setAnalyticsAreaFilter(area: String?) {
        _analyticsAreaFilter.value = area
    }

    fun openLookupWithFilter(status: SupportStatus?, center: String?) {
        _filterState.value = VoterFilterState(
            query = "",
            center = center,
            status = status,
        )
    }

    fun setPreviewRole(role: UserRole?) {
        _previewRoleOverride.value = role
    }

    fun updateQuery(query: String) {
        _filterState.value = _filterState.value.copy(query = query)
    }

    fun toggleCenterFilter(center: String?) {
        _filterState.value = _filterState.value.copy(center = center)
    }

    fun toggleParaFilter(para: String?) {
        _filterState.value = _filterState.value.copy(para = para)
    }

    fun toggleGenderFilter(gender: Gender?) {
        _filterState.value = _filterState.value.copy(gender = gender)
    }

    fun toggleAgeGroupFilter(ageGroup: AgeGroup?) {
        _filterState.value = _filterState.value.copy(ageGroup = ageGroup)
    }

    fun toggleStatusFilter(status: SupportStatus?) {
        _filterState.value = _filterState.value.copy(status = status)
    }

    fun clearFilters() {
        _filterState.value = VoterFilterState(query = _filterState.value.query)
    }

    fun householdMembersOf(voter: Voter): List<Voter> {
        if (voter.houseName.isBlank() || voter.houseName == "—") return emptyList()
        val all = (votersState.value as? UiState.Success)?.data.orEmpty()
        return all.filter { it.householdKey == voter.householdKey && it.id != voter.id }
            .sortedBy { it.serialNo }
            .take(25)
    }

    fun loadPrivatePii(voter: Voter) {
        val role = effectiveRole.value
        if (role == UserRole.VOLUNTEER) {
            _selectedVoterPii.value = null
            return
        }
        if (voter.isBundled) {
            _selectedVoterPii.value = UiState.Success(
                VoterPrivatePii(
                    id = voter.id,
                    rawDob = voter.rawDob,
                    fullAddress = voter.fullAddress,
                )
            )
            return
        }
        viewModelScope.launch {
            _selectedVoterPii.value = UiState.Loading
            repository.getVoterPrivatePii(voter.id)
                .onSuccess { _selectedVoterPii.value = UiState.Success(it) }
                .onFailure { e -> _selectedVoterPii.value = UiState.Error(e.localizedMessage ?: "ব্যক্তিগত তথ্য লোড হয়নি") }
        }
    }

    fun clearSelectedPii() {
        _selectedVoterPii.value = null
    }

    private fun actorName(): String =
        (myProfile.value as? UiState.Success)?.data?.displayName?.ifBlank { "ব্যবহারকারী" } ?: "ব্যবহারকারী"

    fun updateVoter(
        voter: Voter,
        newStatus: SupportStatus,
        newNote: String,
        newVerified: Boolean?,
        onDone: () -> Unit = {},
    ) {
        val canVerify = actualRole.value == UserRole.ADMIN || actualRole.value == UserRole.COORDINATOR
        val label = "ক্রমিক ${voter.serialNo.toBanglaDigits()} (${voter.fullName})"
        viewModelScope.launch {
            _isBusy.value = true
            val res = if (voter.isBundled) {
                repository.upsertVoterStatusOverlay(
                    voterId = voter.id,
                    status = newStatus,
                    note = newNote,
                    verified = if (canVerify) newVerified else null,
                    canVerify = canVerify,
                    actorName = actorName(),
                    voterLabel = label,
                )
            } else {
                repository.updateVoterStatusAndNote(
                    voterId = voter.id,
                    status = newStatus,
                    note = newNote,
                    verified = if (canVerify) newVerified else null,
                    actorName = actorName(),
                    voterLabel = label,
                )
            }
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit("ভোটারের তথ্য সফলভাবে হালনাগাদ হয়েছে")
                onDone()
            }.onFailure { e ->
                _events.tryEmit("আপডেট ব্যর্থ: ${e.localizedMessage ?: "অনুমতি নেই"}")
            }
        }
    }

    fun deleteVoter(voter: Voter, onDone: () -> Unit = {}) {
        if (voter.isBundled) {
            _events.tryEmit("সরকারি চূড়ান্ত ভোটার তালিকার রেকর্ড মুছে ফেলা যাবে না")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteVoter(
                voterId = voter.id,
                voterLabel = "ক্রমিক ${voter.serialNo.toBanglaDigits()} (${voter.fullName})",
                actorName = actorName(),
            )
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit("ভোটার রেকর্ড মুছে ফেলা হয়েছে")
                onDone()
            }.onFailure { e ->
                _events.tryEmit("মুছতে ব্যর্থ: ${e.localizedMessage ?: "অনুমতি নেই"}")
            }
        }
    }

    fun seedSampleData() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.seedSampleCampaign(actorName())
            _isBusy.value = false
            res.onSuccess { count ->
                _events.tryEmit("${count.toBanglaDigits()} জন নমুনা ভোটার ও ৫ জন স্বেচ্ছাসেবক লোড হয়েছে")
            }.onFailure { e ->
                _events.tryEmit("নমুনা লোড ব্যর্থ: ${e.localizedMessage ?: "অনুমতি নেই"}")
            }
        }
    }

    fun loadCsvText(sourceName: String, rawText: String) {
        val parsed = CsvUtils.parseCsv(rawText)
        if (parsed.headers.isEmpty()) {
            _events.tryEmit("CSV ফাইলে কোনো হেডার পাওয়া যায়নি")
            return
        }
        val mapping = CsvUtils.autoMapColumns(parsed.headers)
        val preview = CsvUtils.convertRowsToDrafts(parsed.rows, mapping)
        _csvState.value = CsvImportState(
            sourceName = sourceName,
            parsed = parsed,
            mapping = mapping,
            previewDrafts = preview,
            isImporting = false,
        )
    }

    fun updateCsvColumnMapping(field: CsvTargetField, headerIndex: Int?) {
        val current = _csvState.value
        val parsed = current.parsed ?: return
        val newMap = current.mapping.toMutableMap()
        if (headerIndex == null) newMap.remove(field) else newMap[field] = headerIndex
        val drafts = CsvUtils.convertRowsToDrafts(parsed.rows, newMap)
        _csvState.value = current.copy(mapping = newMap, previewDrafts = drafts)
    }

    fun clearCsvState() {
        _csvState.value = CsvImportState()
    }

    fun commitCsvImport() {
        val drafts = _csvState.value.previewDrafts
        if (drafts.isEmpty()) {
            _events.tryEmit("ইমপোর্ট করার মতো কোনো বৈধ সারি নেই")
            return
        }
        viewModelScope.launch {
            _csvState.value = _csvState.value.copy(isImporting = true)
            val res = repository.importVoterDrafts(drafts, actorName(), ActionType.IMPORT_CSV)
            _csvState.value = _csvState.value.copy(isImporting = false)
            res.onSuccess { count ->
                _events.tryEmit("${count.toBanglaDigits()} জন ভোটার সফলভাবে ইমপোর্ট হয়েছে")
                _csvState.value = CsvImportState()
            }.onFailure { e ->
                _events.tryEmit("ইমপোর্ট ব্যর্থ: ${e.localizedMessage ?: "অনুমতি নেই"}")
            }
        }
    }

    fun recordExportAudit(count: Int) {
        viewModelScope.launch {
            repository.logActivity(actorName(), ActionType.EXPORT_CSV, "${count.toBanglaDigits()} জন ভোটারের CSV এক্সপোর্ট")
        }
    }

    fun recordSlipPrintAudit(voter: Voter) {
        viewModelScope.launch {
            repository.logActivity(actorName(), ActionType.PRINT_SLIP, "ভোটার স্লিপ প্রিন্ট: ক্রমিক ${voter.serialNo.toBanglaDigits()}")
        }
    }

    fun addVolunteer(
        fullName: String,
        phone: String,
        roleTitle: String,
        assignedCenter: String,
        assignedPara: String,
        targetVoters: Long,
        coveredVoters: Long,
        status: VolunteerStatus,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addVolunteer(
                fullName = fullName,
                phone = phone,
                roleTitle = roleTitle,
                assignedCenter = assignedCenter,
                assignedPara = assignedPara,
                targetVoters = targetVoters,
                coveredVoters = coveredVoters,
                status = status,
                actorName = actorName(),
            )
            _isBusy.value = false
            res.onSuccess { _events.tryEmit("নতুন স্বেচ্ছাসেবক যুক্ত হয়েছে") }
                .onFailure { e -> _events.tryEmit("যুক্ত করা যায়নি: ${e.localizedMessage ?: "অনুমতি নেই"}") }
        }
    }

    fun updateVolunteerCoverage(volunteer: Volunteer, covered: Long, status: VolunteerStatus) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateVolunteerCoverage(
                volunteerId = volunteer.id,
                coveredVoters = covered,
                status = status,
                actorName = actorName(),
                volName = volunteer.fullName,
            )
            _isBusy.value = false
            res.onSuccess { _events.tryEmit("অগ্রগতি হালনাগাদ হয়েছে") }
                .onFailure { e -> _events.tryEmit("আপডেট ব্যর্থ: ${e.localizedMessage ?: "অনুমতি নেই"}") }
        }
    }

    val remoteVoterDocs: StateFlow<List<Voter>> = votersState
        .map { state ->
            (state as? UiState.Success)?.data.orEmpty().filter { !it.isBundled }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val bundledVoterCount: StateFlow<Int> = _bundledVoters
        .map { it?.size ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    fun updateUserRole(target: UserProfile, newRole: UserRole) {
        updateUserAccount(
            target = target,
            newRole = newRole,
            active = null,
            assignedCenter = target.assignedCenter,
            assignedPara = target.assignedPara,
        )
    }

    fun updateUserAccount(
        target: UserProfile,
        newRole: UserRole,
        active: Boolean?,
        assignedCenter: String?,
        assignedPara: String?,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateUserAccount(
                targetUid = target.userId,
                newRole = newRole,
                active = active,
                assignedCenter = assignedCenter,
                assignedPara = assignedPara,
                actorName = actorName(),
                targetName = target.displayName,
            )
            _isBusy.value = false
            res.onSuccess {
                val msg = when (active) {
                    false -> "${target.displayName} অ্যাকাউন্ট নিষ্ক্রিয় করা হয়েছে"
                    true -> "${target.displayName} অ্যাকাউন্ট সক্রিয় করা হয়েছে"
                    null -> "${target.displayName} এর তথ্য হালনাগাদ হয়েছে (${newRole.banglaLabel})"
                }
                _events.tryEmit(msg)
            }.onFailure { e ->
                _events.tryEmit("অ্যাকাউন্ট আপডেট ব্যর্থ: ${e.localizedMessage ?: "অনুমতি নেই"}")
            }
        }
    }

    private fun unwrapToUiError(error: Throwable, fallback: String): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, fallback, rootError)
        return UiState.Error("$fallback: ${rootError.message ?: "অজানা ত্রুটি"}")
    }

    private companion object {
        const val TAG = "CampaignVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}

package com.example.data

import com.example.model.ActionType
import com.example.model.ActivityLog
import com.example.model.AgeGroup
import com.example.model.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.model.CAMPAIGN_ID_WARD_3
import com.example.model.SupportStatus
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.Voter
import com.example.model.VoterDraft
import com.example.model.VoterPrivatePii
import com.example.model.VoterStatusOverlay
import com.example.model.Volunteer
import com.example.model.VolunteerStatus
import com.example.model.makeHouseholdKey
import com.example.model.maskNid
import com.example.model.maskPhone
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CampaignRepository(
    private val db: FirebaseFirestore,
) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Firebase sign-in required before accessing campaign data.")

    /** Ensures the signed-in Google user has a Firestore RBAC profile document. */
    suspend fun ensureUserProfile(): Result<UserProfile> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        val docRef = db.collection("users").document(uid)
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                val profile = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(
                        id = uid,
                        userId = uid,
                        email = user.email.orEmpty(),
                        displayName = user.displayName.orEmpty().ifBlank { "ব্যবহারকারী" },
                    )
                Result.success(profile)
            } else {
                val isBootAdmin = user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
                val role = if (isBootAdmin) UserRole.ADMIN else UserRole.VOLUNTEER
                val displayName = (user.displayName ?: user.email?.substringBefore("@") ?: "স্বেচ্ছাসেবক").take(100)
                val email = user.email.orEmpty().take(160)
                val payload = mapOf(
                    "userId" to uid,
                    "email" to email,
                    "displayName" to displayName,
                    "role" to role.name,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                Result.success(
                    UserProfile(
                        id = uid,
                        userId = uid,
                        email = email,
                        displayName = displayName,
                        role = role.name,
                        active = true,
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeMyProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                logIfStillSignedIn(uid, error, OperationType.GET, "users/$uid")
                throw error
            }

    fun observeAllUsers(adminUid: String): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap -> snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                logIfStillSignedIn(adminUid, error, OperationType.LIST, "users")
                throw error
            }

    fun observeVoters(uid: String): Flow<List<Voter>> = flow {
        val path = "voters"
        emitAll(
            db.collection(path)
                .whereEqualTo("campaignId", CAMPAIGN_ID_WARD_3)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Voter::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.serialNo }
                }
                .catch { error ->
                    logIfStillSignedIn(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeVoterStatuses(uid: String): Flow<Map<String, VoterStatusOverlay>> = flow {
        val path = "voter_statuses"
        emitAll(
            db.collection(path)
                .whereEqualTo("campaignId", CAMPAIGN_ID_WARD_3)
                .snapshots()
                .map { snap ->
                    snap.toObjects(VoterStatusOverlay::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .associateBy { it.id }
                }
                .catch { error ->
                    logIfStillSignedIn(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeVolunteers(uid: String): Flow<List<Volunteer>> = flow {
        val path = "volunteers"
        emitAll(
            db.collection(path)
                .whereEqualTo("campaignId", CAMPAIGN_ID_WARD_3)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Volunteer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.fullName }
                }
                .catch { error ->
                    logIfStillSignedIn(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeActivityLogs(adminUid: String): Flow<List<ActivityLog>> = flow {
        val path = "activity_logs"
        emitAll(
            db.collection(path)
                .whereEqualTo("campaignId", CAMPAIGN_ID_WARD_3)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logIfStillSignedIn(adminUid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun getVoterPrivatePii(voterId: String): Result<VoterPrivatePii?> {
        val path = "voters/$voterId/private/pii"
        return try {
            requireUserId()
            val snap = db.collection("voters").document(voterId)
                .collection("private").document("pii")
                .get().await()
            val data = snap.toObject(VoterPrivatePii::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(data)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun updateVoterStatusAndNote(
        voterId: String,
        status: SupportStatus,
        note: String,
        verified: Boolean?,
        actorName: String,
        voterLabel: String,
    ): Result<Unit> {
        val path = "voters/$voterId"
        return try {
            val uid = requireUserId()
            val safeNote = note.trim().take(500)
            val updates = mutableMapOf<String, Any>(
                "supportStatus" to status.name,
                "followUpNote" to safeNote,
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (verified != null) {
                updates["verified"] = verified
            }
            db.collection("voters").document(voterId).update(updates).await()
            logActivity(actorName, ActionType.STATUS_UPDATE, "$voterLabel → ${status.banglaLabel}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertVoterStatusOverlay(
        voterId: String,
        status: SupportStatus,
        note: String,
        verified: Boolean?,
        canVerify: Boolean,
        actorName: String,
        voterLabel: String,
    ): Result<Unit> {
        val path = "voter_statuses/$voterId"
        return try {
            val uid = requireUserId()
            val safeNote = note.trim().take(500)
            val docRef = db.collection("voter_statuses").document(voterId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "supportStatus" to status.name,
                    "followUpNote" to safeNote,
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (canVerify && verified != null) {
                    updates["verified"] = verified
                }
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "campaignId" to CAMPAIGN_ID_WARD_3,
                    "supportStatus" to status.name,
                    "verified" to if (canVerify) (verified ?: false) else false,
                    "followUpNote" to safeNote,
                    "updatedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            logActivity(actorName, ActionType.STATUS_UPDATE, "$voterLabel → ${status.banglaLabel}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVoter(voterId: String, voterLabel: String, actorName: String): Result<Unit> {
        val path = "voters/$voterId"
        return try {
            requireUserId()
            val ref = db.collection("voters").document(voterId)
            val piiRef = ref.collection("private").document("pii")
            runCatching { piiRef.delete().await() }
            ref.delete().await()
            logActivity(actorName, ActionType.STATUS_UPDATE, "ভোটার মুছে ফেলা হয়েছে: $voterLabel")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun importVoterDrafts(
        drafts: List<VoterDraft>,
        actorName: String,
        actionType: ActionType = ActionType.IMPORT_CSV,
    ): Result<Int> {
        return try {
            val uid = requireUserId()
            var imported = 0
            // Commit in safe batches (2 operations per voter: main + private/pii, max 400 ops/batch)
            drafts.chunked(180).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { d ->
                    val voterRef = db.collection("voters").document(d.docId)
                    val piiRef = voterRef.collection("private").document("pii")
                    val voterMap = mutableMapOf<String, Any?>(
                        "campaignId" to CAMPAIGN_ID_WARD_3,
                        "serialNo" to d.serialNo.toLong(),
                        "voterNo" to d.voterNo.take(40),
                        "fullName" to d.fullName.take(120),
                        "fatherOrHusbandName" to d.fatherOrHusbandName.take(120),
                        "motherName" to d.motherName.takeIf { it.isNotBlank() }?.take(120),
                        "para" to d.para.take(120),
                        "houseName" to d.houseName.take(120),
                        "householdKey" to makeHouseholdKey(d.para, d.houseName).take(260),
                        "pollingCenter" to d.pollingCenter.take(160),
                        "boothNo" to d.boothNo.take(40),
                        "gender" to d.gender.name,
                        "age" to d.age.toLong(),
                        "ageGroup" to AgeGroup.fromAge(d.age).name,
                        "supportStatus" to d.supportStatus.name,
                        "verified" to d.verified,
                        "followUpNote" to d.followUpNote.takeIf { it.isNotBlank() }?.take(500),
                        "maskedNid" to maskNid(d.rawNid).take(30),
                        "maskedPhone" to maskPhone(d.fullPhone).take(30),
                        "createdByUid" to uid,
                        "updatedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null }

                    val piiMap = mutableMapOf<String, Any?>(
                        "rawNid" to d.rawNid.takeIf { it.isNotBlank() }?.take(30),
                        "rawDob" to d.rawDob.takeIf { it.isNotBlank() }?.take(30),
                        "fullPhone" to d.fullPhone.takeIf { it.isNotBlank() }?.take(30),
                        "fullAddress" to d.fullAddress.takeIf { it.isNotBlank() }?.take(240),
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null }

                    @Suppress("UNCHECKED_CAST")
                    batch.set(voterRef, voterMap as Map<String, Any>)
                    @Suppress("UNCHECKED_CAST")
                    batch.set(piiRef, piiMap as Map<String, Any>)
                    imported++
                }
                batch.commit().await()
            }
            logActivity(actorName, actionType, "$imported জন ভোটারের তথ্য সফলভাবে সংরক্ষণ করা হয়েছে")
            Result.success(imported)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "voters")
            Result.failure(e)
        }
    }

    suspend fun seedSampleCampaign(actorName: String): Result<Int> {
        return try {
            val uid = requireUserId()
            val voterResult = importVoterDrafts(SampleWardData.sampleVoters, actorName, ActionType.SAMPLE_SEED)
            if (voterResult.isFailure) return voterResult

            val batch = db.batch()
            SampleWardData.sampleVolunteers.forEach { v ->
                val ref = db.collection("volunteers").document(v.docId)
                val map = mapOf(
                    "campaignId" to CAMPAIGN_ID_WARD_3,
                    "fullName" to v.fullName,
                    "phone" to v.phone,
                    "roleTitle" to v.roleTitle,
                    "assignedCenter" to v.assignedCenter,
                    "assignedPara" to v.assignedPara,
                    "targetVoters" to v.targetVoters,
                    "coveredVoters" to v.coveredVoters,
                    "status" to v.status.name,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                batch.set(ref, map)
            }
            batch.commit().await()
            voterResult
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "volunteers")
            Result.failure(e)
        }
    }

    suspend fun addVolunteer(
        fullName: String,
        phone: String,
        roleTitle: String,
        assignedCenter: String,
        assignedPara: String,
        targetVoters: Long,
        coveredVoters: Long,
        status: VolunteerStatus,
        actorName: String,
    ): Result<Unit> {
        val docRef = db.collection("volunteers").document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "campaignId" to CAMPAIGN_ID_WARD_3,
                "fullName" to fullName.trim().take(120),
                "phone" to phone.trim().take(30),
                "roleTitle" to roleTitle.trim().take(80),
                "assignedCenter" to assignedCenter.trim().take(160),
                "assignedPara" to assignedPara.trim().take(120),
                "targetVoters" to targetVoters.coerceIn(0L, 50000L),
                "coveredVoters" to coveredVoters.coerceIn(0L, 50000L),
                "status" to status.name,
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            logActivity(actorName, ActionType.VOLUNTEER_UPDATE, "নতুন সদস্য যুক্ত: $fullName")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateVolunteerCoverage(
        volunteerId: String,
        coveredVoters: Long,
        status: VolunteerStatus,
        actorName: String,
        volName: String,
    ): Result<Unit> {
        val path = "volunteers/$volunteerId"
        return try {
            requireUserId()
            db.collection("volunteers").document(volunteerId).update(
                mapOf(
                    "coveredVoters" to coveredVoters.coerceIn(0L, 50000L),
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            logActivity(actorName, ActionType.VOLUNTEER_UPDATE, "$volName অগ্রগতি হালনাগাদ: $coveredVoters")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserRole(
        targetUid: String,
        newRole: UserRole,
        assignedCenter: String?,
        assignedPara: String?,
        actorName: String,
        targetName: String,
    ): Result<Unit> = updateUserAccount(
        targetUid = targetUid,
        newRole = newRole,
        active = null,
        assignedCenter = assignedCenter,
        assignedPara = assignedPara,
        actorName = actorName,
        targetName = targetName,
    )

    suspend fun updateUserAccount(
        targetUid: String,
        newRole: UserRole,
        active: Boolean?,
        assignedCenter: String?,
        assignedPara: String?,
        actorName: String,
        targetName: String,
    ): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "role" to newRole.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (active != null) updates["active"] = active
            if (!assignedCenter.isNullOrBlank()) updates["assignedCenter"] = assignedCenter.trim().take(160)
            if (!assignedPara.isNullOrBlank()) updates["assignedPara"] = assignedPara.trim().take(120)
            db.collection("users").document(targetUid).update(updates).await()
            val statusNote = when (active) {
                true -> "সক্রিয়"
                false -> "নিষ্ক্রিয়"
                null -> newRole.banglaLabel
            }
            logActivity(actorName, ActionType.ROLE_UPDATE, "$targetName → ${newRole.banglaLabel} ($statusNote)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun logActivity(actorName: String, actionType: ActionType, summary: String) {
        try {
            val uid = auth.currentUser?.uid ?: return
            db.collection("activity_logs").document().set(
                mapOf(
                    "campaignId" to CAMPAIGN_ID_WARD_3,
                    "actorUid" to uid,
                    "actorName" to actorName.ifBlank { "ব্যবহারকারী" }.take(120),
                    "actionType" to actionType.name,
                    "summary" to summary.take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "activity_logs")
        }
    }

    private fun logIfStillSignedIn(
        expectedUid: String,
        error: Throwable,
        operationType: OperationType,
        path: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}

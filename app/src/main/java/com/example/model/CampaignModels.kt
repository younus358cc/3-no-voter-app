package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val CAMPAIGN_ID_WARD_3 = "ward-3"
const val BOOTSTRAPPED_ADMIN_EMAIL = "ayounus358cc@gmail.com"

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole(val banglaLabel: String, val englishLabel: String) {
    ADMIN("অ্যাডমিন", "Admin"),
    COORDINATOR("সমন্বয়কারী", "Coordinator"),
    VOLUNTEER("স্বেচ্ছাসেবক", "Volunteer");

    companion object {
        fun safeValueOf(raw: String?): UserRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: VOLUNTEER
    }
}

enum class Gender(val banglaLabel: String) {
    MALE("পুরুষ"),
    FEMALE("মহিলা"),
    OTHER("অন্যান্য");

    companion object {
        fun safeValueOf(raw: String?): Gender = when (raw?.trim()?.lowercase()) {
            "male", "m", "পুরুষ" -> MALE
            "female", "f", "মহিলা", "নারী" -> FEMALE
            else -> entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
        }
    }
}

enum class AgeGroup(val banglaLabel: String) {
    YOUTH_18_25("১৮-২৫ বছর"),
    ADULT_26_40("২৬-৪০ বছর"),
    MIDDLE_41_60("৪১-৬০ বছর"),
    SENIOR_60_PLUS("৬০+ বছর");

    companion object {
        fun fromAge(age: Int): AgeGroup = when {
            age <= 25 -> YOUTH_18_25
            age <= 40 -> ADULT_26_40
            age <= 60 -> MIDDLE_41_60
            else -> SENIOR_60_PLUS
        }

        fun safeValueOf(raw: String?): AgeGroup =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ADULT_26_40
    }
}

enum class SupportStatus(val banglaLabel: String) {
    CONFIRMED("নিশ্চিত"),
    LIKELY("সম্ভাব্য"),
    UNDECIDED("অনিশ্চিত"),
    AWAY("অন্যত্র অবস্থানরত");

    companion object {
        fun safeValueOf(raw: String?): SupportStatus = when (raw?.trim()?.lowercase()) {
            "confirmed", "নিশ্চিত" -> CONFIRMED
            "likely", "সম্ভাব্য" -> LIKELY
            "away", "expatriate", "অন্যত্র অবস্থানরত", "প্রবাসী" -> AWAY
            else -> entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNDECIDED
        }
    }
}

enum class VolunteerStatus(val banglaLabel: String) {
    ACTIVE("সক্রিয়"),
    STANDBY("প্রস্তুত"),
    OFFLINE("অফলাইন");

    companion object {
        fun safeValueOf(raw: String?): VolunteerStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class ActionType(val banglaLabel: String) {
    IMPORT_CSV("CSV ইমপোর্ট"),
    EXPORT_CSV("CSV এক্সপোর্ট"),
    PRINT_SLIP("স্লিপ প্রিন্ট"),
    STATUS_UPDATE("অবস্থা হালনাগাদ"),
    ROLE_UPDATE("রোল পরিবর্তন"),
    SAMPLE_SEED("নমুনা লোড"),
    VOLUNTEER_UPDATE("স্বেচ্ছাসেবক আপডেট");

    companion object {
        fun safeValueOf(raw: String?): ActionType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STATUS_UPDATE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val phone: String? = null,
    val role: String = UserRole.VOLUNTEER.name,
    val assignedCenter: String? = null,
    val assignedPara: String? = null,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedRole(): UserRole = UserRole.safeValueOf(role)
}

@Keep
@IgnoreExtraProperties
data class Voter(
    @DocumentId val id: String = "",
    val campaignId: String = CAMPAIGN_ID_WARD_3,
    val serialNo: Long = 0L,
    val voterNo: String = "",
    val fullName: String = "",
    val fatherOrHusbandName: String = "",
    val motherName: String? = null,
    val para: String = "",
    val houseName: String = "",
    val householdKey: String = "",
    val pollingCenter: String = "",
    val boothNo: String = "",
    val gender: String = Gender.MALE.name,
    val age: Long = 18L,
    val ageGroup: String = AgeGroup.ADULT_26_40.name,
    val supportStatus: String = SupportStatus.UNDECIDED.name,
    val verified: Boolean = false,
    val followUpNote: String? = null,
    val maskedNid: String? = null,
    val maskedPhone: String? = null,
    val assignedVolunteerId: String? = null,
    val occupation: String = "",
    val voterArea: String = "",
    val voterAreaCode: String = "",
    val rawDob: String? = null,
    val fullAddress: String? = null,
    val isBundled: Boolean = false,
    val createdByUid: String = "",
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedGender(): Gender = Gender.safeValueOf(gender)
    fun parsedAgeGroup(): AgeGroup = AgeGroup.safeValueOf(ageGroup)
    fun parsedStatus(): SupportStatus = SupportStatus.safeValueOf(supportStatus)
}

@Keep
@IgnoreExtraProperties
data class VoterStatusOverlay(
    @DocumentId val id: String = "",
    val campaignId: String = CAMPAIGN_ID_WARD_3,
    val supportStatus: String = SupportStatus.UNDECIDED.name,
    val verified: Boolean = false,
    val followUpNote: String? = null,
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedStatus(): SupportStatus = SupportStatus.safeValueOf(supportStatus)
}

@Keep
@IgnoreExtraProperties
data class VoterPrivatePii(
    @DocumentId val id: String = "",
    val rawNid: String? = null,
    val rawDob: String? = null,
    val fullPhone: String? = null,
    val fullAddress: String? = null,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Volunteer(
    @DocumentId val id: String = "",
    val campaignId: String = CAMPAIGN_ID_WARD_3,
    val fullName: String = "",
    val phone: String = "",
    val roleTitle: String = "",
    val assignedCenter: String = "",
    val assignedPara: String = "",
    val targetVoters: Long = 0L,
    val coveredVoters: Long = 0L,
    val status: String = VolunteerStatus.ACTIVE.name,
    val userId: String? = null,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedStatus(): VolunteerStatus = VolunteerStatus.safeValueOf(status)
    fun coverageFraction(): Float =
        if (targetVoters <= 0L) 0f else (coveredVoters.toFloat() / targetVoters.toFloat()).coerceIn(0f, 1f)
}

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val campaignId: String = CAMPAIGN_ID_WARD_3,
    val actorUid: String = "",
    val actorName: String = "",
    val actionType: String = ActionType.STATUS_UPDATE.name,
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun parsedAction(): ActionType = ActionType.safeValueOf(actionType)
}

data class VoterFilterState(
    val query: String = "",
    val center: String? = null,
    val para: String? = null,
    val gender: Gender? = null,
    val ageGroup: AgeGroup? = null,
    val status: SupportStatus? = null,
) {
    val activeFilterCount: Int
        get() = listOfNotNull(center, para, gender, ageGroup, status).size
}

data class VoterDraft(
    val docId: String,
    val serialNo: Int,
    val voterNo: String,
    val fullName: String,
    val fatherOrHusbandName: String,
    val motherName: String,
    val para: String,
    val houseName: String,
    val pollingCenter: String,
    val boothNo: String,
    val gender: Gender,
    val age: Int,
    val supportStatus: SupportStatus,
    val verified: Boolean,
    val followUpNote: String,
    val rawNid: String,
    val rawDob: String,
    val fullPhone: String,
    val fullAddress: String,
)

private val BANGLA_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

fun Int.toBanglaDigits(): String = toString().toBanglaDigits()
fun Long.toBanglaDigits(): String = toString().toBanglaDigits()
fun String.toBanglaDigits(): String = buildString(length) {
    for (ch in this@toBanglaDigits) {
        append(if (ch in '0'..'9') BANGLA_DIGITS[ch - '0'] else ch)
    }
}

fun String.toEnglishDigits(): String = buildString(length) {
    for (ch in this@toEnglishDigits) {
        val idx = BANGLA_DIGITS.indexOf(ch)
        append(if (idx >= 0) ('0' + idx) else ch)
    }
}

private val MULTI_SPACE_REGEX = Regex("\\s+")

/** Normalizes Bangla/English variants for fast, forgiving voter search. */
fun normalizeForSearch(raw: String): String = raw
    .replace("য়", "য়")
    .replace("ড়", "ড়")
    .replace("ঢ়", "ঢ়")
    .replace("ো", "ো")
    .replace("ৌ", "ৌ")
    .replace("়", "")
    .toEnglishDigits()
    .lowercase()
    .replace(MULTI_SPACE_REGEX, " ")
    .trim()

fun maskNid(raw: String): String {
    val clean = raw.trim()
    if (clean.isEmpty()) return "—"
    if (clean.length <= 4) return "••••"
    return "••••••" + clean.takeLast(4)
}

fun maskPhone(raw: String): String {
    val clean = raw.trim()
    if (clean.isEmpty()) return "—"
    if (clean.length <= 6) return "••••"
    return clean.take(3) + "••-•••" + clean.takeLast(3)
}

fun makeHouseholdKey(para: String, houseName: String): String =
    "${para.trim().lowercase()}|${houseName.trim().lowercase()}"

fun safeDocId(raw: String, fallbackPrefix: String): String {
    val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        .replace(Regex("_+"), "_").trim('_').take(80)
    return if (cleaned.isNotEmpty()) "${fallbackPrefix}_$cleaned".take(120) else "${fallbackPrefix}_${System.currentTimeMillis()}"
}

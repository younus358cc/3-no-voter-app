package com.example.data

import android.content.Context
import com.example.model.AgeGroup
import com.example.model.CAMPAIGN_ID_WARD_3
import com.example.model.Gender
import com.example.model.SupportStatus
import com.example.model.Voter
import com.example.model.makeHouseholdKey
import com.example.model.toBanglaDigits
import com.example.model.toEnglishDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class WardMetadata(
    val ward: String = "৩",
    val union: String = "নাংলা",
    val upazila: String = "মেলান্দহ",
    val district: String = "জামালপুর",
    val postOffice: String = "বয়ড়া ডাঙ্গা",
    val postCode: String = "২০১০",
    val publishedDate: String = "৯/১২/২০২৬",
    val totalActive: Int = 0,
)

class WardVoterAssetLoader(
    private val context: Context,
) {
    suspend fun loadBundledVoters(): Pair<WardMetadata, List<Voter>> = withContext(Dispatchers.IO) {
        val rawJson = context.assets.open(ASSET_FILE_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val root = JSONObject(rawJson)
        val metadata = WardMetadata(
            ward = root.optString("ward", "৩"),
            union = root.optString("union", "নাংলা"),
            upazila = root.optString("upazila", "মেলান্দহ"),
            district = root.optString("district", "জামালপুর"),
            postOffice = root.optString("postOffice", "বয়ড়া ডাঙ্গা"),
            postCode = root.optString("postCode", "২০১০"),
            publishedDate = root.optString("publishedDate", "৯/১২/২০২৬"),
            totalActive = root.optInt("totalActive", 0),
        )

        val array = root.optJSONArray("voters") ?: return@withContext metadata to emptyList()
        val voters = ArrayList<Voter>(array.length())

        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val serialBn = obj.optString("s", "")
            val serialLong = serialBn.toEnglishDigits().filter { it.isDigit() }.toLongOrNull() ?: (i + 1L)
            val voterNo = obj.optString("v", "").toEnglishDigits().trim()
            val fullName = obj.optString("n", "").trim()
            val fatherOrHusband = obj.optString("f", "").trim()
            val motherName = obj.optString("m", "").trim().takeIf { it.isNotEmpty() }
            val occupation = obj.optString("o", "").trim()
            val rawDob = obj.optString("d", "").trim().takeIf { it.isNotEmpty() }
            val fullAddress = obj.optString("a", "").trim()
            val gender = if (obj.optString("g", "M") == "F") Gender.FEMALE else Gender.MALE
            val areaCodeEn = obj.optString("c", "").trim()
            val areaNameBn = obj.optString("e", "").trim()

            val ageInt = parseAgeFromDob(rawDob)
            val (para, houseName) = extractParaAndHouse(fullAddress, areaNameBn)
            val householdKey = if (houseName != "—") {
                makeHouseholdKey(areaNameBn, houseName)
            } else {
                "none|$voterNo"
            }
            val areaCodeBn = areaCodeEn.toBanglaDigits()
            val pollingCenter = if (areaCodeBn.isNotEmpty()) "$areaNameBn ($areaCodeBn)" else areaNameBn
            val boothNo = if (gender == Gender.FEMALE) "মহিলা তালিকা" else "পুরুষ তালিকা"

            voters.add(
                Voter(
                    id = "v_$voterNo",
                    campaignId = CAMPAIGN_ID_WARD_3,
                    serialNo = serialLong,
                    voterNo = voterNo,
                    fullName = fullName,
                    fatherOrHusbandName = fatherOrHusband,
                    motherName = motherName,
                    para = para,
                    houseName = houseName,
                    householdKey = householdKey,
                    pollingCenter = pollingCenter,
                    boothNo = boothNo,
                    gender = gender.name,
                    age = ageInt.toLong(),
                    ageGroup = AgeGroup.fromAge(ageInt).name,
                    supportStatus = SupportStatus.UNDECIDED.name,
                    verified = false,
                    followUpNote = null,
                    maskedNid = "—",
                    maskedPhone = "—",
                    occupation = occupation,
                    voterArea = areaNameBn,
                    voterAreaCode = areaCodeEn,
                    rawDob = rawDob,
                    fullAddress = fullAddress.takeIf { it.isNotEmpty() },
                    isBundled = true,
                )
            )
        }

        metadata to voters
    }

    private fun parseAgeFromDob(rawDob: String?): Int {
        if (rawDob.isNullOrBlank()) return 30
        val english = rawDob.toEnglishDigits()
        val year = YEAR_REGEX.find(english)?.value?.toIntOrNull() ?: return 30
        return (REFERENCE_YEAR - year).coerceIn(18, 130)
    }

    private fun extractParaAndHouse(address: String, fallbackArea: String): Pair<String, String> {
        if (address.isBlank()) return fallbackArea to "—"
        val segments = address.split(",")
            .map { it.trim().trimStart('.', '-', ' ') }
            .filter { it.isNotEmpty() }
        if (segments.isEmpty()) return fallbackArea to "—"
        val first = segments.first()
        val looksLikeHouse = first.contains("বাড়ি") || first.contains("বাড়ী")
        return if (looksLikeHouse) {
            val secondPara = segments.getOrNull(1)
                ?.takeIf { !it.contains("মেলান্দহ") && !it.contains("জামালপুর") && !it.contains("বাড়ি") && !it.contains("বাড়ী") }
                ?: fallbackArea
            secondPara to first
        } else {
            val cleanPara = first.takeIf { !it.contains("মেলান্দহ") && !it.contains("জামালপুর") } ?: fallbackArea
            cleanPara to "—"
        }
    }

    private companion object {
        const val ASSET_FILE_NAME = "ward3_voters.json"
        const val REFERENCE_YEAR = 2026
        val YEAR_REGEX = Regex("\\b(19|20)\\d{2}\\b")
    }
}

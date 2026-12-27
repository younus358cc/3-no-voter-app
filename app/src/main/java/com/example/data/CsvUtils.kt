package com.example.data

import com.example.model.Gender
import com.example.model.SupportStatus
import com.example.model.Voter
import com.example.model.VoterDraft
import com.example.model.safeDocId
import com.example.model.toEnglishDigits

enum class CsvTargetField(val banglaLabel: String, val required: Boolean = false) {
    SERIAL_NO("ক্রমিক নং (Serial)", true),
    VOTER_NO("ভোটার নং (Voter No)", true),
    FULL_NAME("ভোটারের নাম (Name)", true),
    FATHER_OR_HUSBAND("পিতা/স্বামীর নাম"),
    MOTHER_NAME("মাতার নাম"),
    PARA("পাড়া/মহল্লা (Para)", true),
    HOUSE_NAME("বাড়ি/ঠিকানা (House)", true),
    POLLING_CENTER("ভোট কেন্দ্র (Center)", true),
    BOOTH_NO("বুথ নং (Booth)"),
    GENDER("লিঙ্গ (Gender)"),
    AGE("বয়স (Age)"),
    SUPPORT_STATUS("সমর্থন অবস্থা (Status)"),
    VERIFIED("যাচাইকৃত (Verified)"),
    PHONE("মোবাইল (Phone)"),
    NID("এনআইডি (NID)"),
    DOB("জন্ম তারিখ (DOB)"),
    NOTE("ফলো-আপ নোট (Note)"),
}

data class ParsedCsv(
    val headers: List<String>,
    val rows: List<List<String>>,
)

object CsvUtils {

    fun parseCsv(rawText: String): ParsedCsv {
        val text = rawText.removePrefix("\uFEFF").replace("\r\n", "\n").replace("\r", "\n")
        val allRows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentCell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < text.length && text[i + 1] == '"') {
                            currentCell.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        currentCell.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    currentRow.add(currentCell.toString().trim())
                    currentCell.clear()
                }
                ch == '\n' -> {
                    currentRow.add(currentCell.toString().trim())
                    currentCell.clear()
                    if (currentRow.any { it.isNotEmpty() }) {
                        allRows.add(currentRow.toList())
                    }
                    currentRow.clear()
                }
                else -> currentCell.append(ch)
            }
            i++
        }
        if (currentCell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentCell.toString().trim())
            if (currentRow.any { it.isNotEmpty() }) {
                allRows.add(currentRow.toList())
            }
        }
        if (allRows.isEmpty()) return ParsedCsv(emptyList(), emptyList())
        return ParsedCsv(headers = allRows.first(), rows = allRows.drop(1))
    }

    fun autoMapColumns(headers: List<String>): Map<CsvTargetField, Int> {
        val mapping = mutableMapOf<CsvTargetField, Int>()
        headers.forEachIndexed { idx, raw ->
            val h = raw.lowercase().trim()
            fun match(vararg keys: String) = keys.any { h.contains(it) }
            when {
                match("serial", "ক্রমিক", "sl") -> mapping.putIfAbsent(CsvTargetField.SERIAL_NO, idx)
                match("voter_no", "voter no", "voterno", "ভোটার নং", "ভোটার নম্বর") -> mapping.putIfAbsent(CsvTargetField.VOTER_NO, idx)
                match("father", "husband", "পিতা", "স্বামী") -> mapping.putIfAbsent(CsvTargetField.FATHER_OR_HUSBAND, idx)
                match("mother", "মাতা") -> mapping.putIfAbsent(CsvTargetField.MOTHER_NAME, idx)
                match("name", "নাম") && !match("house", "bari", "বাড়ি", "center", "কেন্দ্র") -> mapping.putIfAbsent(CsvTargetField.FULL_NAME, idx)
                match("para", "mahalla", "পাড়া", "মহল্লা") -> mapping.putIfAbsent(CsvTargetField.PARA, idx)
                match("house", "bari", "address", "বাড়ি", "ঠিকানা") -> mapping.putIfAbsent(CsvTargetField.HOUSE_NAME, idx)
                match("center", "কেন্দ্র") -> mapping.putIfAbsent(CsvTargetField.POLLING_CENTER, idx)
                match("booth", "বুথ") -> mapping.putIfAbsent(CsvTargetField.BOOTH_NO, idx)
                match("gender", "sex", "লিঙ্গ") -> mapping.putIfAbsent(CsvTargetField.GENDER, idx)
                match("age", "বয়স") -> mapping.putIfAbsent(CsvTargetField.AGE, idx)
                match("status", "support", "অবস্থা", "সমর্থন") -> mapping.putIfAbsent(CsvTargetField.SUPPORT_STATUS, idx)
                match("verified", "যাচাই") -> mapping.putIfAbsent(CsvTargetField.VERIFIED, idx)
                match("phone", "mobile", "মোবাইল", "ফোন") -> mapping.putIfAbsent(CsvTargetField.PHONE, idx)
                match("nid", "এনআইডি", "জাতীয়") -> mapping.putIfAbsent(CsvTargetField.NID, idx)
                match("dob", "birth", "জন্ম") -> mapping.putIfAbsent(CsvTargetField.DOB, idx)
                match("note", "মন্তব্য", "নোট") -> mapping.putIfAbsent(CsvTargetField.NOTE, idx)
            }
        }
        return mapping
    }

    fun convertRowsToDrafts(
        rows: List<List<String>>,
        mapping: Map<CsvTargetField, Int>,
    ): List<VoterDraft> {
        fun List<String>.cell(field: CsvTargetField): String {
            val idx = mapping[field] ?: return ""
            return getOrNull(idx)?.trim().orEmpty()
        }

        return rows.mapIndexedNotNull { index, row ->
            val name = row.cell(CsvTargetField.FULL_NAME)
            val para = row.cell(CsvTargetField.PARA).ifBlank { "অনির্ধারিত পাড়া" }
            val house = row.cell(CsvTargetField.HOUSE_NAME).ifBlank { "অনির্ধারিত বাড়ি" }
            val center = row.cell(CsvTargetField.POLLING_CENTER).ifBlank { SampleWardData.CENTER_EAST }
            if (name.isBlank()) return@mapIndexedNotNull null

            val serialRaw = row.cell(CsvTargetField.SERIAL_NO).toEnglishDigits()
            val serial = serialRaw.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 999999) ?: (index + 1)
            val voterNo = row.cell(CsvTargetField.VOTER_NO).ifBlank { "300${serial.toString().padStart(3, '0')}" }.take(40)
            val ageRaw = row.cell(CsvTargetField.AGE).toEnglishDigits()
            val age = ageRaw.filter { it.isDigit() }.toIntOrNull()?.coerceIn(18, 130) ?: 30
            val verifiedRaw = row.cell(CsvTargetField.VERIFIED).lowercase()
            val verified = verifiedRaw in listOf("true", "yes", "1", "হ্যাঁ", "যাচাইকৃত")
            val booth = row.cell(CsvTargetField.BOOTH_NO).ifBlank { "বুথ-১" }.take(40)
            val docId = safeDocId("${voterNo}_$serial", "v")

            VoterDraft(
                docId = docId,
                serialNo = serial,
                voterNo = voterNo,
                fullName = name.take(120),
                fatherOrHusbandName = row.cell(CsvTargetField.FATHER_OR_HUSBAND).take(120),
                motherName = row.cell(CsvTargetField.MOTHER_NAME).take(120),
                para = para.take(120),
                houseName = house.take(120),
                pollingCenter = center.take(160),
                boothNo = booth,
                gender = Gender.safeValueOf(row.cell(CsvTargetField.GENDER)),
                age = age,
                supportStatus = SupportStatus.safeValueOf(row.cell(CsvTargetField.SUPPORT_STATUS)),
                verified = verified,
                followUpNote = row.cell(CsvTargetField.NOTE).take(500),
                rawNid = row.cell(CsvTargetField.NID).take(30),
                rawDob = row.cell(CsvTargetField.DOB).take(30),
                fullPhone = row.cell(CsvTargetField.PHONE).take(30),
                fullAddress = "$house, $para, ৩ নং ওয়ার্ড".take(240),
            )
        }
    }

    private fun escapeCsvCell(value: String): String {
        val neutralized = if (value.startsWith("=") || value.startsWith("+") || value.startsWith("-") || value.startsWith("@")) {
            "'$value"
        } else value
        return "\"${neutralized.replace("\"", "\"\"")}\""
    }

    fun exportVotersToCsv(voters: List<Voter>): String = buildString {
        append("\uFEFF") // UTF-8 BOM for Excel Bangla rendering
        appendLine("ক্রমিক,ভোটার নং,নাম,পিতা/স্বামী,পাড়া,বাড়ি,ভোট কেন্দ্র,বুথ,লিঙ্গ,বয়স,বয়স গ্রুপ,সমর্থন অবস্থা,যাচাইকৃত,মাস্কড NID,মাস্কড ফোন,নোট")
        voters.sortedBy { it.serialNo }.forEach { v ->
            appendLine(
                listOf(
                    v.serialNo.toString(),
                    v.voterNo,
                    v.fullName,
                    v.fatherOrHusbandName,
                    v.para,
                    v.houseName,
                    v.pollingCenter,
                    v.boothNo,
                    v.parsedGender().banglaLabel,
                    v.age.toString(),
                    v.parsedAgeGroup().banglaLabel,
                    v.parsedStatus().banglaLabel,
                    if (v.verified) "হ্যাঁ" else "না",
                    v.maskedNid.orEmpty(),
                    v.maskedPhone.orEmpty(),
                    v.followUpNote.orEmpty(),
                ).joinToString(",") { escapeCsvCell(it) }
            )
        }
    }
}

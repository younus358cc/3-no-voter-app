package com.example.data

import com.example.model.Gender
import com.example.model.SupportStatus
import com.example.model.VoterDraft
import com.example.model.VolunteerStatus

data class VolunteerSeed(
    val docId: String,
    val fullName: String,
    val phone: String,
    val roleTitle: String,
    val assignedCenter: String,
    val assignedPara: String,
    val targetVoters: Long,
    val coveredVoters: Long,
    val status: VolunteerStatus,
)

object SampleWardData {

    const val CENTER_EAST = "পূর্ব পাড়া সরকারি প্রাথমিক বিদ্যালয়"
    const val CENTER_WEST = "পশ্চিম চক উচ্চ বিদ্যালয়"
    const val CENTER_NORTH = "উত্তর বাজার মাদ্রাসা কেন্দ্র"

    val sampleVoters: List<VoterDraft> = listOf(
        VoterDraft("v_3001", 101, "300101", "মোঃ আব্দুল রহিম (নমুনা)", "মোঃ করিম উদ্দিন", "আমেনা বেগম", "পূর্ব পাড়া", "মোল্লা বাড়ি", CENTER_EAST, "বুথ-১ (পুরুষ)", Gender.MALE, 46, SupportStatus.CONFIRMED, true, "বাড়িতে সাক্ষাৎ সম্পন্ন, পরিবারের সবাই সমর্থন জানিয়েছেন", "1980000001001", "1980-03-14", "01700000101", "মোল্লা বাড়ি, রোড-২, পূর্ব পাড়া, ওয়ার্ড ৩"),
        VoterDraft("v_3002", 102, "300102", "রোকসানা বেগম (নমুনা)", "মোঃ আব্দুল রহিম", "হালিমা খাতুন", "পূর্ব পাড়া", "মোল্লা বাড়ি", CENTER_EAST, "বুথ-২ (মহিলা)", Gender.FEMALE, 39, SupportStatus.CONFIRMED, true, "মহিলা দলের সাথে কথা হয়েছে", "1987000001002", "1987-08-22", "01700000102", "মোল্লা বাড়ি, রোড-২, পূর্ব পাড়া, ওয়ার্ড ৩"),
        VoterDraft("v_3003", 103, "300103", "তানভীর আহমেদ (নমুনা)", "মোঃ আব্দুল রহিম", "রোকসানা বেগম", "পূর্ব পাড়া", "মোল্লা বাড়ি", CENTER_EAST, "বুথ-১ (পুরুষ)", Gender.MALE, 22, SupportStatus.LIKELY, true, "প্রথমবার ভোটার, পরীক্ষার পর যোগাযোগ", "2004000001003", "2004-01-19", "01700000103", "মোল্লা বাড়ি, রোড-২, পূর্ব পাড়া, ওয়ার্ড ৩"),
        VoterDraft("v_3004", 104, "300104", "সালমা আক্তার (নমুনা)", "মৃত জব্বার মিয়া", "নূরজাহান বেগম", "পূর্ব পাড়া", "চৌধুরী বাড়ি", CENTER_EAST, "বুথ-২ (মহিলা)", Gender.FEMALE, 54, SupportStatus.UNDECIDED, false, "বিস্তারিত উন্নয়ন পরিকল্পনা শুনতে চেয়েছেন", "1972000001004", "1972-11-05", "01700000104", "চৌধুরী বাড়ি, পূর্ব পাড়া, ওয়ার্ড ৩"),
        VoterDraft("v_3005", 105, "300105", "মোঃ সাইফুল ইসলাম (নমুনা)", "মৃত জব্বার মিয়া", "নূরজাহান বেগম", "পূর্ব পাড়া", "চৌধুরী বাড়ি", CENTER_EAST, "বুথ-১ (পুরুষ)", Gender.MALE, 33, SupportStatus.AWAY, true, "বর্তমানে কর্মস্থল ঢাকায় অবস্থানরত", "1993000001005", "1993-04-11", "01700000105", "চৌধুরী বাড়ি, পূর্ব পাড়া, ওয়ার্ড ৩"),
        VoterDraft("v_3006", 201, "300201", "হাজী নূর মোহাম্মদ (নমুনা)", "মৃত শামসুদ্দিন", "সখিনা বেগম", "পশ্চিম চক", "সর্দার বাড়ি", CENTER_WEST, "বুথ-১ (পুরুষ)", Gender.MALE, 67, SupportStatus.CONFIRMED, true, "এলাকার প্রবীণ মুরুব্বি, পূর্ণ সমর্থন", "1959000002001", "1959-06-30", "01700000201", "সর্দার বাড়ি, পশ্চিম চক, ওয়ার্ড ৩"),
        VoterDraft("v_3007", 202, "300202", "ফাতেমা খাতুন (নমুনা)", "হাজী নূর মোহাম্মদ", "মরিয়ম বিবি", "পশ্চিম চক", "সর্দার বাড়ি", CENTER_WEST, "বুথ-২ (মহিলা)", Gender.FEMALE, 61, SupportStatus.CONFIRMED, true, "নির্বাচনের দিন যানবাহন সহায়তা প্রয়োজন", "1965000002002", "1965-02-17", "01700000202", "সর্দার বাড়ি, পশ্চিম চক, ওয়ার্ড ৩"),
        VoterDraft("v_3008", 203, "300203", "কামরুল হাসান (নমুনা)", "মোঃ রফিকুল ইসলাম", "আছিয়া বেগম", "পশ্চিম চক", "মিয়া বাড়ি", CENTER_WEST, "বুথ-১ (পুরুষ)", Gender.MALE, 29, SupportStatus.LIKELY, true, "স্থানীয় যুব কমিটির সদস্য", "1997000002003", "1997-09-09", "01700000203", "মিয়া বাড়ি, পশ্চিম চক, ওয়ার্ড ৩"),
        VoterDraft("v_3009", 204, "300204", "নাসরিন সুলতানা (নমুনা)", "কামরুল হাসান", "জবেদা খাতুন", "পশ্চিম চক", "মিয়া বাড়ি", CENTER_WEST, "বুথ-২ (মহিলা)", Gender.FEMALE, 25, SupportStatus.UNDECIDED, false, "পুনরায় সাক্ষাৎ নির্ধারিত", "2001000002004", "2001-12-03", "01700000204", "মিয়া বাড়ি, পশ্চিম চক, ওয়ার্ড ৩"),
        VoterDraft("v_3010", 205, "300205", "মোঃ জালাল উদ্দিন (নমুনা)", "মোঃ ইসমাইল হোসেন", "রেহেনা বেগম", "পশ্চিম চক", "তালুকদার বাড়ি", CENTER_WEST, "বুথ-১ (পুরুষ)", Gender.MALE, 44, SupportStatus.CONFIRMED, true, "দোকান মালিক সমিতির প্রতিনিধি", "1982000002005", "1982-05-28", "01700000205", "তালুকদার বাড়ি, পশ্চিম চক, ওয়ার্ড ৩"),
        VoterDraft("v_3011", 301, "300301", "মাওলানা আব্দুর রাজ্জাক (নমুনা)", "মোঃ ইউসুফ আলী", "রাবেয়া বেগম", "উত্তর বাজার", "ভূঁইয়া বাড়ি", CENTER_NORTH, "বুথ-১ (পুরুষ)", Gender.MALE, 51, SupportStatus.CONFIRMED, true, "কমিউনিটি বৈঠকে অংশগ্রহণ করেছেন", "1975000003001", "1975-07-12", "01700000301", "ভূঁইয়া বাড়ি, উত্তর বাজার, ওয়ার্ড ৩"),
        VoterDraft("v_3012", 302, "300302", "শাহনাজ পারভীন (নমুনা)", "মোঃ দেলোয়ার হোসেন", "তাহমিনা খাতুন", "উত্তর বাজার", "ভূঁইয়া বাড়ি", CENTER_NORTH, "বুথ-২ (মহিলা)", Gender.FEMALE, 37, SupportStatus.LIKELY, false, "ড্রেনেজ সমস্যার কথা জানিয়েছেন", "1989000003002", "1989-10-15", "01700000302", "ভূঁইয়া বাড়ি, উত্তর বাজার, ওয়ার্ড ৩"),
        VoterDraft("v_3013", 303, "300303", "রিয়াদ হোসেন (নমুনা)", "মোঃ আনোয়ার হোসেন", "মাজেদা বেগম", "দক্ষিণ পাড়া", "খাঁন বাড়ি", CENTER_NORTH, "বুথ-১ (পুরুষ)", Gender.MALE, 24, SupportStatus.AWAY, true, "প্রবাসী (সৌদি আরব), পরিবার এলাকায় আছেন", "2002000003003", "2002-03-21", "01700000303", "খাঁন বাড়ি, দক্ষিণ পাড়া, ওয়ার্ড ৩"),
        VoterDraft("v_3014", 304, "300304", "আনোয়ারা বেগম (নমুনা)", "মোঃ আনোয়ার হোসেন", "শিরিন আক্তার", "দক্ষিণ পাড়া", "খাঁন বাড়ি", CENTER_NORTH, "বুথ-২ (মহিলা)", Gender.FEMALE, 49, SupportStatus.CONFIRMED, true, "পরিবারের প্রধান সমন্বয়ক", "1977000003004", "1977-01-08", "01700000304", "খাঁন বাড়ি, দক্ষিণ পাড়া, ওয়ার্ড ৩"),
        VoterDraft("v_3015", 305, "300305", "মোঃ মিজানুর রহমান (নমুনা)", "মোঃ সিরাজুল ইসলাম", "জহুরা খাতুন", "দক্ষিণ পাড়া", "পাটোয়ারী বাড়ি", CENTER_NORTH, "বুথ-১ (পুরুষ)", Gender.MALE, 35, SupportStatus.UNDECIDED, false, "আগামী শুক্রবার ফলো-আপ করা হবে", "1991000003005", "1991-06-04", "01700000305", "পাটোয়ারী বাড়ি, দক্ষিণ পাড়া, ওয়ার্ড ৩"),
    )

    val sampleVolunteers: List<VolunteerSeed> = listOf(
        VolunteerSeed("vol_101", "রাকিবুল ইসলাম (নমুনা)", "01700111201", "পাড়া সমন্বয়কারী", CENTER_EAST, "পূর্ব পাড়া", 120L, 94L, VolunteerStatus.ACTIVE),
        VolunteerSeed("vol_102", "সুমাইয়া আক্তার (নমুনা)", "01700111202", "মহিলা দলনেত্রী", CENTER_EAST, "পূর্ব পাড়া", 85L, 71L, VolunteerStatus.ACTIVE),
        VolunteerSeed("vol_201", "মাহমুদ হাসান (নমুনা)", "01700111203", "পোলিং এজেন্ট", CENTER_WEST, "পশ্চিম চক", 140L, 108L, VolunteerStatus.ACTIVE),
        VolunteerSeed("vol_301", "নাজমুল হক (নমুনা)", "01700111204", "পোলিং এজেন্ট", CENTER_NORTH, "উত্তর বাজার", 110L, 68L, VolunteerStatus.STANDBY),
        VolunteerSeed("vol_302", "ফারজানা ইয়াসমিন (নমুনা)", "01700111205", "মাঠ স্বেচ্ছাসেবক", CENTER_NORTH, "দক্ষিণ পাড়া", 90L, 42L, VolunteerStatus.ACTIVE),
    )

    val sampleCsvContent: String = buildString {
        appendLine("serial_no,voter_no,name,father_or_husband,mother,para,house,center,booth,gender,age,status,verified,phone,nid,dob,note")
        sampleVoters.forEach { v ->
            appendLine(
                listOf(
                    v.serialNo, v.voterNo, v.fullName, v.fatherOrHusbandName, v.motherName,
                    v.para, v.houseName, v.pollingCenter, v.boothNo, v.gender.name,
                    v.age, v.supportStatus.name, v.verified, v.fullPhone, v.rawNid, v.rawDob, v.followUpNote
                ).joinToString(",") { "\"${it.toString().replace("\"", "\"\"")}\"" }
            )
        }
    }
}

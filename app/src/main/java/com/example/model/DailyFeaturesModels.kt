package com.example.model

import androidx.annotation.Keep
import java.util.Calendar
import java.util.Locale

@Keep
data class SuvicharItem(
    val id: String = "",
    val text: String = "",
    val author: String = "",
    val category: String = "प्रेरणा"
)

@Keep
data class DinvisheshItem(
    val id: String = "",
    val day: Int = 1,
    val month: Int = 1, // 1..12
    val title: String = "",
    val description: String = "",
    val category: String = "राष्ट्रीय / सांस्कृतिक"
) {
    val dateLabel: String get() = String.format(Locale.US, "%02d/%02d", day, month)
}

@Keep
data class BirthdayEntry(
    val id: String,
    val name: String,
    val roleLabel: String, // "विद्यार्थी" or "शिक्षक"
    val subLabel: String,  // e.g., "इ. ४ थी" or "मुख्याध्यापक"
    val dobRaw: String,
    val day: Int,
    val month: Int,
    val mobile: String = "",
    val daysRemaining: Int = 0
) {
    val isToday: Boolean get() = daysRemaining == 0
    val dateLabel: String get() = String.format(Locale.US, "%02d/%02d", day, month)
}

@Keep
data class NotificationSettings(
    val enabled: Boolean = true,
    val notifyBirthdays: Boolean = true,
    val notifyDinvishesh: Boolean = true,
    val notifySuvichar: Boolean = true,
    val notifyAttendance: Boolean = true,
    val notifyPoshan: Boolean = true,
    val hourOfDay: Int = 8,
    val minute: Int = 0
)

val DEFAULT_SUVICHAR_LIST = listOf(
    SuvicharItem("suv_1", "शिक्षण हे वाघिणीचे दूध आहे, जो ते पिईल तो गुरगुरल्याशिवाय राहणार नाही.", "डॉ. बाबासाहेब आंबेडकर", "शिक्षण"),
    SuvicharItem("suv_2", "मुलगी शिकली, प्रगती झाली.", "सावित्रीबाई फुले", "स्त्री शिक्षण"),
    SuvicharItem("suv_3", "प्रयत्नांती परमेश्वर — सातत्य आणि कष्ट हेच यशाचे खरे गुपित आहे.", "मराठी सुभाषित", "प्रेरणा"),
    SuvicharItem("suv_4", "चांगले विचार आणि चांगल्या सवयी व्यक्तीला महान बनवतात.", "संत तुकाराम महाराज", "संस्कार"),
    SuvicharItem("suv_5", "स्वावलंबन हेच खरे शिक्षण आहे.", "महात्मा गांधी", "शिक्षण"),
    SuvicharItem("suv_6", "अज्ञानाचा अंधार दूर करणारा सर्वात मोठा दिवा म्हणजे ज्ञान.", "संत ज्ञानेश्वर", "ज्ञान"),
    SuvicharItem("suv_7", "स्वप्न ती नसतात जी झोपेत पडतात; स्वप्न ती असतात जी तुम्हाला झोपू देत नाहीत.", "डॉ. ए. पी. जे. अब्दुल कलाम", "प्रेरणा"),
    SuvicharItem("suv_8", "खरा तो एकचि धर्म, जगाला प्रेम अर्पावे.", "साने गुरुजी", "संस्कार"),
    SuvicharItem("suv_9", "शक्तीपेक्षा युक्ती श्रेष्ठ आणि धनापेक्षा विद्या श्रेष्ठ.", "मराठी सुभाषित", "ज्ञान"),
    SuvicharItem("suv_10", "वेळेचा सदुपयोग करणारा विद्यार्थी आयुष्यात कधीच अपयशी होत नाही.", "शैक्षणिक विचार", "शिस्त"),
    SuvicharItem("suv_11", "स्वच्छता तिथे परमेश्वर आणि आरोग्य तिथे समृद्धी.", "संत गाडगेबाबा", "स्वच्छता"),
    SuvicharItem("suv_12", "आजचे कष्ट ही उद्याच्या उज्ज्वल भविष्याची गुंतवणूक आहे.", "शैक्षणिक विचार", "प्रेरणा")
)

val DEFAULT_DINVISHESH_LIST = listOf(
    DinvisheshItem("din_01_03", 3, 1, "क्रांतीज्योती सावित्रीबाई फुले जयंती (बालिका दिन)", "भारतातील पहिल्या महिला शिक्षिका सावित्रीबाई फुले यांच्या जयंतीनिमित्त बालिका दिन साजरा केला जातो.", "जयंती"),
    DinvisheshItem("din_01_12", 12, 1, "राष्ट्रीय युवा दिन", "स्वामी विवेकानंद जयंतीनिमित्त देशभरात युवा दिन साजरा होतो.", "राष्ट्रीय"),
    DinvisheshItem("din_01_26", 26, 1, "प्रजासत्ताक दिन", "भारताची राज्यघटना २६ जानेवारी १९५० रोजी लागू झाली.", "राष्ट्रीय"),
    DinvisheshItem("din_02_19", 19, 2, "छत्रपती शिवाजी महाराज जयंती", "हिंदवी स्वराज्याचे संस्थापक छत्रपती शिवाजी महाराज यांना त्रिवार वंदन.", "जयंती"),
    DinvisheshItem("din_02_27", 27, 2, "मराठी भाषा गौरव दिन", "कवी कुसुमाग्रज यांच्या जन्मदिनानिमित्त मराठी भाषा गौरव दिन.", "सांस्कृतिक"),
    DinvisheshItem("din_02_28", 28, 2, "राष्ट्रीय विज्ञान दिन", "डॉ. सी. व्ही. रमण यांच्या 'रमण इफेक्ट' शोधाप्रीत्यर्थ विज्ञान दिन.", "विज्ञान"),
    DinvisheshItem("din_03_08", 8, 3, "आंतरराष्ट्रीय महिला दिन", "स्त्रीशक्तीचा सन्मान आणि समानतेचा दिवस.", "सामाजिक"),
    DinvisheshItem("din_04_11", 11, 4, "महात्मा जोतीराव फुले जयंती", "समाजसुधारणा व स्त्रीशिक्षणाचे जनक महात्मा फुले यांना अभिवादन.", "जयंती"),
    DinvisheshItem("din_04_14", 14, 4, "डॉ. बाबासाहेब आंबेडकर जयंती", "भारतीय संविधानाचे शिल्पकार भारतरत्न डॉ. आंबेडकर यांची जयंती.", "जयंती"),
    DinvisheshItem("din_05_01", 1, 5, "महाराष्ट्र दिन व कामगार दिन", "१ मे १९६० रोजी महाराष्ट्र राज्याची स्थापना झाली.", "राज्य दिन"),
    DinvisheshItem("din_06_05", 5, 6, "जागतिक पर्यावरण दिन", "झाडे लावा, पाणी वाचवा आणि निसर्ग जपा.", "पर्यावरण"),
    DinvisheshItem("din_06_21", 21, 6, "आंतरराष्ट्रीय योग दिन", "निरोगी शरीर आणि शांत मनासाठी दररोज योग.", "आरोग्य"),
    DinvisheshItem("din_06_26", 26, 6, "राजर्षी शाहू महाराज जयंती (सामाजिक न्याय दिन)", "आरक्षणाचे जनक राजर्षी शाहू महाराज यांना अभिवादन.", "जयंती"),
    DinvisheshItem("din_08_01", 1, 8, "लोकमान्य टिळक पुण्यतिथी व अण्णाभाऊ साठे जयंती", "थोर देशभक्त लोकमान्य टिळक आणि साहित्यरत्न अण्णाभाऊ साठे यांना वंदन.", "सामाजिक"),
    DinvisheshItem("din_08_15", 15, 8, "स्वातंत्र्य दिन", "१५ ऑगस्ट १९४७ रोजी भारत देश स्वतंत्र झाला.", "राष्ट्रीय"),
    DinvisheshItem("din_08_29", 29, 8, "राष्ट्रीय क्रीडा दिन", "हॉकीचे जादूगार मेजर ध्यानचंद यांची जयंती.", "क्रीडा"),
    DinvisheshItem("din_09_05", 5, 9, "शिक्षक दिन", "डॉ. सर्वपल्ली राधाकृष्णन यांची जयंती — सर्व शिक्षकांना मनःपूर्वक शुभेच्छा.", "शिक्षण"),
    DinvisheshItem("din_10_02", 2, 10, "महात्मा गांधी व लाल बहादूर शास्त्री जयंती", "अहिंसा, सत्य आणि स्वच्छतेचा संदेश देणारा दिवस.", "जयंती"),
    DinvisheshItem("din_10_15", 15, 10, "वाचन प्रेरणा दिन", "डॉ. ए. पी. जे. अब्दुल कलाम यांच्या जन्मदिनानिमित्त वाचन प्रेरणा दिन.", "शिक्षण"),
    DinvisheshItem("din_11_14", 14, 11, "बालदिन", "भारताचे पहिले पंतप्रधान पंडित जवाहरलाल नेहरू यांची जयंती.", "शिक्षण"),
    DinvisheshItem("din_11_26", 26, 11, "भारतीय संविधान दिन", "२६ नोव्हेंबर १९४९ रोजी भारतीय संविधान स्वीकारले गेले.", "राष्ट्रीय"),
    DinvisheshItem("din_12_06", 6, 12, "महापरिनिर्वाण दिन", "डॉ. बाबासाहेब आंबेडकर यांना विनम्र अभिवादन.", "स्मृतिदिन"),
    DinvisheshItem("din_12_20", 20, 12, "संत गाडगेबाबा पुण्यतिथी", "स्वच्छता, अंधश्रद्धा निर्मूलन आणि मानवतेचे थोर संत गाडगेबाबा यांना वंदन.", "स्मृतिदिन"),
    DinvisheshItem("din_12_21", 21, 12, "जागतिक ध्यान दिन व शालेय प्रगती दिवस", "एकाग्रता, आरोग्य आणि सकारात्मक विचारांचा दिवस.", "आरोग्य"),
    DinvisheshItem("din_12_22", 22, 12, "राष्ट्रीय गणित दिन", "महान गणितज्ञ श्रीनिवास रामानुजन यांची जयंती.", "विज्ञान")
)

object BirthdayHelper {
    private val DEV_DIGITS = mapOf(
        '०' to '0', '१' to '1', '२' to '2', '३' to '3', '४' to '4',
        '५' to '5', '६' to '6', '७' to '7', '८' to '8', '९' to '9'
    )

    private fun normalizeDigits(raw: String): String =
        raw.map { DEV_DIGITS[it] ?: it }.joinToString("")

    fun parseDayMonth(dobRaw: String): Pair<Int, Int>? {
        val clean = normalizeDigits(dobRaw).trim()
        if (clean.isBlank()) return null
        val parts = clean.split('/', '-', '.', ' ').filter { it.isNotBlank() }
        if (parts.size < 2) return null
        val a = parts[0].toIntOrNull() ?: return null
        val b = parts[1].toIntOrNull() ?: return null
        // Support YYYY-MM-DD as well as DD/MM/YYYY
        return if (parts[0].length == 4 && parts.size >= 3) {
            val d = parts[2].toIntOrNull() ?: return null
            if (b in 1..12 && d in 1..31) d to b else null
        } else {
            if (a in 1..31 && b in 1..12) a to b else null
        }
    }

    private fun daysUntil(day: Int, month: Int): Int {
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val next = Calendar.getInstance().apply {
            set(Calendar.YEAR, today.get(Calendar.YEAR))
            set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, day.coerceIn(1, getActualMaximum(Calendar.DAY_OF_MONTH)))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (next.before(today)) {
            next.add(Calendar.YEAR, 1)
        }
        val diffMs = next.timeInMillis - today.timeInMillis
        return (diffMs / (24L * 60L * 60L * 1000L)).toInt()
    }

    fun collectAllBirthdays(
        students: List<StudentRecord>,
        teachers: List<TeacherRecord>
    ): List<BirthdayEntry> {
        val result = mutableListOf<BirthdayEntry>()
        val seenKeys = mutableSetOf<String>()

        teachers.forEach { t ->
            val dm = parseDayMonth(t.dob) ?: return@forEach
            val key = "t_${t.fullName.trim().lowercase()}_${dm.first}_${dm.second}"
            if (seenKeys.add(key)) {
                result.add(
                    BirthdayEntry(
                        id = "bday_t_${t.id}",
                        name = t.fullName,
                        roleLabel = "शिक्षक",
                        subLabel = t.designation.ifBlank { "शिक्षक" },
                        dobRaw = t.dob,
                        day = dm.first,
                        month = dm.second,
                        daysRemaining = daysUntil(dm.first, dm.second)
                    )
                )
            }
        }

        students.filter { it.leaveDate.isBlank() }.forEach { s ->
            val dm = parseDayMonth(s.dobFormatted) ?: return@forEach
            val key = "s_${s.studentName.trim().lowercase()}_${dm.first}_${dm.second}"
            if (seenKeys.add(key)) {
                result.add(
                    BirthdayEntry(
                        id = "bday_s_${s.id}",
                        name = "${s.prefix} ${s.studentName}".trim(),
                        roleLabel = "विद्यार्थी",
                        subLabel = "इयत्ता ${s.currentClass}",
                        dobRaw = s.dobFormatted,
                        day = dm.first,
                        month = dm.second,
                        mobile = s.parentMobile,
                        daysRemaining = daysUntil(dm.first, dm.second)
                    )
                )
            }
        }

        return result.sortedWith(compareBy<BirthdayEntry> { it.daysRemaining }.thenBy { it.roleLabel }.thenBy { it.name })
    }

    fun getTodayDinvishesh(items: List<DinvisheshItem>): List<DinvisheshItem> {
        val cal = Calendar.getInstance()
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val m = cal.get(Calendar.MONTH) + 1
        return items.filter { it.day == d && it.month == m }
    }

    fun getTodaySuvichar(items: List<SuvicharItem>): SuvicharItem {
        if (items.isEmpty()) return DEFAULT_SUVICHAR_LIST.first()
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return items[dayOfYear % items.size]
    }
}

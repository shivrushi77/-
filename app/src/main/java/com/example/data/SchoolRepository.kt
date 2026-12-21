package com.example.data

import android.content.Context
import com.example.core.MarathiDateUtils
import com.example.model.BhattaEntryRow
import com.example.model.BhattaRegister
import com.example.model.CookInfo
import com.example.model.CustomReportColumn
import com.example.model.CustomReportTemplate
import com.example.model.DEFAULT_COOKS
import com.example.model.DEFAULT_DINVISHESH_LIST
import com.example.model.DEFAULT_NORMS_1_TO_5
import com.example.model.DEFAULT_NORMS_6_TO_8
import com.example.model.DEFAULT_RECIPES
import com.example.model.DEFAULT_SEED_BHATTA_REGISTERS
import com.example.model.DEFAULT_SEED_JATVAR_REPORTS
import com.example.model.DEFAULT_SEED_STUDENTS
import com.example.model.DEFAULT_SEED_TEACHERS
import com.example.model.DEFAULT_SUVICHAR_LIST
import com.example.model.DailyAttendance
import com.example.model.DinvisheshItem
import com.example.model.JatvarCasteRow
import com.example.model.JatvarMinorityRow
import com.example.model.JatvarReport
import com.example.model.NotificationSettings
import com.example.model.PoshanConfig
import com.example.model.PoshanDayEntry
import com.example.model.PoshanMonthData
import com.example.model.PoshanRecipe
import com.example.model.PoshanStockEntry
import com.example.model.SavedApplication
import com.example.model.SchoolNotice
import com.example.model.SchoolProfile
import com.example.model.StudentRecord
import com.example.model.SuvicharItem
import com.example.model.TeacherRecord
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Login-free, offline-first, atomic persistent repository with strict deduplication
 * across all school sections. Single source of truth for Dashboard, Registers,
 * Attendance, PM POSHAN, Teachers, Bhatta, Jatvar, Birthdays, Dinvishesh & Suvichar.
 */
class SchoolRepository(context: Context) {
    private val appContext = context.applicationContext
    private val storeFile = File(appContext.filesDir, "school_data_store.json")
    private val ioLock = storeLock

    private val _profile = MutableStateFlow(SchoolProfile(userId = "local"))
    private val _students = MutableStateFlow<List<StudentRecord>>(emptyList())
    private val _attendance = MutableStateFlow<Map<String, DailyAttendance>>(emptyMap())
    private val _poshanMonths = MutableStateFlow<Map<String, PoshanMonthData>>(emptyMap())
    private val _poshanConfig = MutableStateFlow(PoshanConfig(userId = "local"))
    private val _customReports = MutableStateFlow<List<CustomReportTemplate>>(emptyList())
    private val _applications = MutableStateFlow<List<SavedApplication>>(emptyList())
    private val _notices = MutableStateFlow<List<SchoolNotice>>(emptyList())
    private val _teachers = MutableStateFlow<List<TeacherRecord>>(emptyList())
    private val _bhattaRegisters = MutableStateFlow<List<BhattaRegister>>(emptyList())
    private val _jatvarReports = MutableStateFlow<List<JatvarReport>>(emptyList())
    private val _suvicharList = MutableStateFlow<List<SuvicharItem>>(DEFAULT_SUVICHAR_LIST)
    private val _dinvisheshList = MutableStateFlow<List<DinvisheshItem>>(DEFAULT_DINVISHESH_LIST)
    private val _notificationSettings = MutableStateFlow(NotificationSettings())

    val students: StateFlow<List<StudentRecord>> = _students.asStateFlow()
    val teachers: StateFlow<List<TeacherRecord>> = _teachers.asStateFlow()
    val suvicharList: StateFlow<List<SuvicharItem>> = _suvicharList.asStateFlow()
    val dinvisheshList: StateFlow<List<DinvisheshItem>> = _dinvisheshList.asStateFlow()
    val notificationSettings: StateFlow<NotificationSettings> = _notificationSettings.asStateFlow()

    init {
        loadFromDiskOrSeed()
    }

    private fun normKey(raw: String): String =
        SheetAndBackupParser.normalizeDigits(raw.trim()).lowercase()

    // --- Strict Deduplication Helpers (Zero Duplicate Data) ---
    private fun deduplicateStudents(list: List<StudentRecord>): List<StudentRecord> {
        val byKey = LinkedHashMap<String, StudentRecord>()
        list.forEach { stu ->
            val regKey = normKey(stu.regNo)
            val key = if (regKey.isNotBlank() && regKey != "0") "reg:$regKey"
            else "name:${stu.studentName.trim().lowercase()}_${normKey(stu.dobFormatted)}"
            val cleanId = stu.id.ifBlank { "stu_${regKey.ifBlank { System.currentTimeMillis().toString() }}" }
            byKey[key] = stu.copy(id = cleanId, userId = "local")
        }
        return byKey.values.sortedByDescending {
            SheetAndBackupParser.normalizeDigits(it.regNo).toIntOrNull() ?: 0
        }
    }

    private fun deduplicateTeachers(list: List<TeacherRecord>): List<TeacherRecord> {
        val byKey = LinkedHashMap<String, TeacherRecord>()
        list.forEach { t ->
            val key = t.fullName.trim().lowercase().ifBlank { t.id.ifBlank { t.serialNo } }
            val cleanId = t.id.ifBlank { "tch_${System.currentTimeMillis()}" }
            byKey[key] = t.copy(id = cleanId, userId = "local")
        }
        return byKey.values.sortedBy {
            SheetAndBackupParser.normalizeDigits(it.serialNo).toIntOrNull() ?: 999
        }
    }

    private fun deduplicateNotices(list: List<SchoolNotice>): List<SchoolNotice> {
        val byKey = LinkedHashMap<String, SchoolNotice>()
        list.forEach { n ->
            val key = "${n.title.trim().lowercase()}|${n.noticeDate.trim()}"
            byKey[key] = n.copy(
                id = n.id.ifBlank { "not_${key.hashCode().toUInt()}" },
                userId = "local"
            )
        }
        return byKey.values.toList()
    }

    private fun deduplicateApplications(list: List<SavedApplication>): List<SavedApplication> {
        val byKey = LinkedHashMap<String, SavedApplication>()
        list.forEach { a ->
            val key = "${a.title.trim().lowercase()}|${a.subject.trim().lowercase()}|${a.issueDate.trim()}"
            byKey[key] = a.copy(
                id = a.id.ifBlank { "app_${key.hashCode().toUInt()}" },
                userId = "local"
            )
        }
        return byKey.values.toList()
    }

    private fun deduplicateReports(list: List<CustomReportTemplate>): List<CustomReportTemplate> {
        val byKey = LinkedHashMap<String, CustomReportTemplate>()
        list.forEach { r ->
            val key = r.id.ifBlank { r.title.trim().lowercase() }
            byKey[key] = r.copy(
                id = r.id.ifBlank { "rep_${System.currentTimeMillis()}" },
                userId = "local"
            )
        }
        return byKey.values.toList()
    }

    private fun deduplicateBhatta(list: List<BhattaRegister>): List<BhattaRegister> {
        val byKey = LinkedHashMap<String, BhattaRegister>()
        list.forEach { reg ->
            val key = reg.id.ifBlank { "${reg.accountHeadShort.trim().lowercase()}|${reg.title.trim().lowercase()}" }
            // Also deduplicate student rows inside each register
            val seenRows = LinkedHashMap<String, BhattaEntryRow>()
            reg.rows.forEach { row ->
                val rk = "${row.studentName.trim().lowercase()}|${row.studentClass.trim()}"
                seenRows[rk] = row
            }
            byKey[key] = reg.copy(
                id = reg.id.ifBlank { "bhatta_${System.currentTimeMillis()}" },
                userId = "local",
                rows = seenRows.values.toList()
            )
        }
        return byKey.values.toList()
    }

    private fun deduplicateJatvar(list: List<JatvarReport>): List<JatvarReport> {
        val byKey = LinkedHashMap<String, JatvarReport>()
        list.forEach { rep ->
            val key = rep.id.ifBlank { "${rep.academicYear.trim()}|${rep.title.trim().lowercase()}" }
            byKey[key] = rep.copy(
                id = rep.id.ifBlank { "jatvar_${System.currentTimeMillis()}" },
                userId = "local"
            )
        }
        return byKey.values.toList()
    }

    private fun deduplicateSuvichar(list: List<SuvicharItem>): List<SuvicharItem> {
        val byKey = LinkedHashMap<String, SuvicharItem>()
        list.forEachIndexed { idx, s ->
            val key = s.text.trim().lowercase()
            if (key.isNotBlank()) {
                byKey[key] = s.copy(id = s.id.ifBlank { "suv_${idx}_${key.hashCode().toUInt()}" })
            }
        }
        return byKey.values.toList()
    }

    private fun deduplicateDinvishesh(list: List<DinvisheshItem>): List<DinvisheshItem> {
        val byKey = LinkedHashMap<String, DinvisheshItem>()
        list.forEachIndexed { idx, d ->
            val key = "${d.month}_${d.day}_${d.title.trim().lowercase()}"
            if (d.title.isNotBlank()) {
                byKey[key] = d.copy(id = d.id.ifBlank { "din_${d.month}_${d.day}_$idx" })
            }
        }
        return byKey.values.sortedWith(compareBy<DinvisheshItem> { it.month }.thenBy { it.day })
    }

    // --- Disk Load & Atomic Save ---
    private fun loadFromDiskOrSeed() {
        synchronized(ioLock) {
            if (storeFile.exists() && storeFile.length() > 10L) {
                try {
                    val raw = storeFile.readText(Charsets.UTF_8)
                    val root = JSONObject(raw)
                    applyJsonSnapshot(root)
                    return
                } catch (_: Exception) {
                    // Fall through to seed defaults cleanly if file was corrupted
                }
            }
            _profile.value = SchoolProfile(userId = "local")
            _students.value = deduplicateStudents(DEFAULT_SEED_STUDENTS)
            _teachers.value = deduplicateTeachers(DEFAULT_SEED_TEACHERS)
            _bhattaRegisters.value = deduplicateBhatta(DEFAULT_SEED_BHATTA_REGISTERS)
            _jatvarReports.value = deduplicateJatvar(DEFAULT_SEED_JATVAR_REPORTS)
            _suvicharList.value = deduplicateSuvichar(DEFAULT_SUVICHAR_LIST)
            _dinvisheshList.value = deduplicateDinvishesh(DEFAULT_DINVISHESH_LIST)
            _notificationSettings.value = NotificationSettings()
            _notices.value = listOf(
                SchoolNotice(
                    id = "not_welcome_1",
                    userId = "local",
                    title = "नवीन शैक्षणिक वर्ष २०२६-२०२७ हार्दिक शुभेच्छा",
                    content = "सर्व विद्यार्थी, पालक व शिक्षकवृंदांचे नवीन शैक्षणिक वर्षात स्वागत आहे. दैनंदिन उपस्थिती व शालेय पोषण आहार नोंदी वेळेवर अद्ययावत करा.",
                    noticeDate = MarathiDateUtils.todayDDMMYYYY(),
                    category = "सूचना"
                )
            )
            persistToDiskLocked()
        }
    }

    private fun applyJsonSnapshot(root: JSONObject) {
        // Profile
        root.optJSONObject("schoolProfile")?.let { p ->
            val cooks = mutableListOf<CookInfo>()
            p.optJSONArray("cooks")?.let { ca ->
                for (i in 0 until ca.length()) {
                    val co = ca.optJSONObject(i) ?: continue
                    cooks.add(
                        CookInfo(
                            name = co.optString("name", ""),
                            gender = co.optString("gender", "स्त्री"),
                            cat = co.optString("cat", ""),
                            bpl = co.optString("bpl", "नाही"),
                            pay = co.optLong("pay", 2500L)
                        )
                    )
                }
            }
            _profile.value = SchoolProfile(
                userId = "local",
                schoolName = p.optString("schoolName", SchoolProfile().schoolName),
                taluka = p.optString("taluka", SchoolProfile().taluka),
                district = p.optString("district", SchoolProfile().district),
                kendra = p.optString("kendra", SchoolProfile().kendra),
                udise = p.optString("udise", SchoolProfile().udise),
                phone = p.optString("phone", SchoolProfile().phone),
                email = p.optString("email", SchoolProfile().email),
                pat1to5 = p.optInt("pat1to5", 113),
                pat6to8 = p.optInt("pat6to8", 0),
                rate1to5 = p.optDouble("rate1to5", 2.36),
                rate6to8 = p.optDouble("rate6to8", 3.54),
                cooks = if (cooks.isNotEmpty()) cooks else DEFAULT_COOKS
            )
        }

        // Students
        val stuList = mutableListOf<StudentRecord>()
        root.optJSONArray("studentRecords")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                stuList.add(parseStudentJson(o, i, _profile.value))
            }
        }
        _students.value = deduplicateStudents(if (stuList.isNotEmpty()) stuList else DEFAULT_SEED_STUDENTS)

        // Attendance
        val attMap = LinkedHashMap<String, DailyAttendance>()
        root.optJSONObject("attendance")?.let { ao ->
            val keys = ao.keys()
            while (keys.hasNext()) {
                val dk = keys.next()
                val recObj = ao.optJSONObject(dk) ?: continue
                val records = LinkedHashMap<String, String>()
                val rk = recObj.keys()
                while (rk.hasNext()) {
                    val sid = rk.next()
                    records[sid] = recObj.optString(sid, "P")
                }
                attMap[dk] = DailyAttendance(
                    id = dk,
                    userId = "local",
                    dateKey = dk,
                    records = records,
                    presentCount = records.values.count { it == "P" },
                    absentCount = records.values.count { it == "A" }
                )
            }
        }
        _attendance.value = attMap

        // Poshan Months
        val pmMap = LinkedHashMap<String, PoshanMonthData>()
        root.optJSONObject("poshanMonths")?.let { po ->
            val keys = po.keys()
            while (keys.hasNext()) {
                val mk = keys.next()
                val mo = po.optJSONObject(mk) ?: continue
                val stockMap = LinkedHashMap<String, PoshanStockEntry>()
                mo.optJSONObject("stock")?.let { so ->
                    val sk = so.keys()
                    while (sk.hasNext()) {
                        val ik = sk.next()
                        val io = so.optJSONObject(ik) ?: continue
                        stockMap[ik] = PoshanStockEntry(io.optDouble("opening", 0.0), io.optDouble("received", 0.0))
                    }
                }
                val daysMap = LinkedHashMap<String, PoshanDayEntry>()
                mo.optJSONObject("days")?.let { doObj ->
                    val dkIt = doObj.keys()
                    while (dkIt.hasNext()) {
                        val dk = dkIt.next()
                        val dv = doObj.optJSONObject(dk) ?: continue
                        daysMap[dk] = PoshanDayEntry(
                            day = dv.optInt("day", dk.toIntOrNull() ?: 1),
                            dow = dv.optInt("dow", 1),
                            type = dv.optString("type", "working"),
                            pat = dv.optInt("pat", _profile.value.pat1to5),
                            beneficiaries = dv.optInt("beneficiaries", 0),
                            recipeId = dv.optString("recipeId", "w1d1"),
                            savedFlag = dv.optBoolean("savedFlag", false)
                        )
                    }
                }
                pmMap[mk] = PoshanMonthData(
                    id = mk,
                    userId = "local",
                    monthKey = mk,
                    riceDate = mo.optString("riceDate", ""),
                    grocDate = mo.optString("grocDate", ""),
                    fundOp = mo.optDouble("fundOp", 0.0),
                    fundRec = mo.optDouble("fundRec", 0.0),
                    demandDays = mo.optInt("demandDays", 20),
                    stock = stockMap,
                    days = daysMap
                )
            }
        }
        _poshanMonths.value = pmMap

        // Poshan Config
        root.optJSONObject("poshanConfig")?.let { cfg ->
            val m1 = parseDoubleMap(cfg.optJSONObject("masterNorms1to5"), DEFAULT_NORMS_1_TO_5)
            val m2 = parseDoubleMap(cfg.optJSONObject("masterNorms6to8"), DEFAULT_NORMS_6_TO_8)
            val recipes = mutableListOf<PoshanRecipe>()
            cfg.optJSONArray("recipes")?.let { ra ->
                for (i in 0 until ra.length()) {
                    val ro = ra.optJSONObject(i) ?: continue
                    val pulses = mutableListOf<String>()
                    ro.optJSONArray("mainPulses")?.let { pa ->
                        for (j in 0 until pa.length()) pulses.add(pa.optString(j))
                    }
                    recipes.add(
                        PoshanRecipe(
                            id = ro.optString("id", "w1d${i + 1}"),
                            week = ro.optInt("week", 1),
                            dow = ro.optInt("dow", 1),
                            name = ro.optString("name", ""),
                            mainPulses = pulses,
                            p1 = parseDoubleMap(ro.optJSONObject("p1"), DEFAULT_NORMS_1_TO_5),
                            p2 = parseDoubleMap(ro.optJSONObject("p2"), DEFAULT_NORMS_6_TO_8)
                        )
                    )
                }
            }
            _poshanConfig.value = PoshanConfig(
                userId = "local",
                weekPattern = cfg.optString("weekPattern", "alt_12"),
                masterNorms1to5 = m1,
                masterNorms6to8 = m2,
                recipes = if (recipes.isNotEmpty()) recipes else DEFAULT_RECIPES
            )
        }

        // Custom Reports
        val reps = mutableListOf<CustomReportTemplate>()
        root.optJSONArray("customReports")?.let { ra ->
            for (i in 0 until ra.length()) {
                val o = ra.optJSONObject(i) ?: continue
                val cols = mutableListOf<CustomReportColumn>()
                o.optJSONArray("columns")?.let { ca ->
                    for (j in 0 until ca.length()) {
                        val co = ca.optJSONObject(j) ?: continue
                        cols.add(CustomReportColumn(co.optString("key"), co.optString("label"), co.optString("fieldType", "text")))
                    }
                }
                val rows = mutableListOf<Map<String, String>>()
                o.optJSONArray("rows")?.let { roa ->
                    for (j in 0 until roa.length()) {
                        val rObj = roa.optJSONObject(j) ?: continue
                        val map = LinkedHashMap<String, String>()
                        val rKeys = rObj.keys()
                        while (rKeys.hasNext()) {
                            val rk = rKeys.next()
                            map[rk] = rObj.optString(rk, "")
                        }
                        rows.add(map)
                    }
                }
                reps.add(
                    CustomReportTemplate(
                        id = o.optString("id", "rep_$i"),
                        userId = "local",
                        title = o.optString("title", "कस्टम अहवाल"),
                        subtitle = o.optString("subtitle", ""),
                        category = o.optString("category", "सामान्य"),
                        orientation = o.optString("orientation", "portrait"),
                        dataSource = o.optString("dataSource", "students"),
                        headerNote = o.optString("headerNote", ""),
                        footerLeft = o.optString("footerLeft", ""),
                        footerRight = o.optString("footerRight", ""),
                        columns = cols,
                        rows = rows
                    )
                )
            }
        }
        _customReports.value = deduplicateReports(reps)

        // Applications
        val apps = mutableListOf<SavedApplication>()
        root.optJSONArray("applications")?.let { aa ->
            for (i in 0 until aa.length()) {
                val o = aa.optJSONObject(i) ?: continue
                apps.add(
                    SavedApplication(
                        id = o.optString("id", "app_$i"),
                        userId = "local",
                        title = o.optString("title", ""),
                        recipient = o.optString("recipient", ""),
                        subject = o.optString("subject", ""),
                        bodyText = o.optString("bodyText", ""),
                        category = o.optString("category", "अर्ज"),
                        relatedStudentName = o.optString("relatedStudentName", ""),
                        issueDate = o.optString("issueDate", MarathiDateUtils.todayDDMMYYYY())
                    )
                )
            }
        }
        _applications.value = deduplicateApplications(apps)

        // Notices
        val nots = mutableListOf<SchoolNotice>()
        root.optJSONArray("notices")?.let { na ->
            for (i in 0 until na.length()) {
                val o = na.optJSONObject(i) ?: continue
                nots.add(
                    SchoolNotice(
                        id = o.optString("id", "not_$i"),
                        userId = "local",
                        title = o.optString("title", ""),
                        content = o.optString("content", ""),
                        noticeDate = o.optString("noticeDate", MarathiDateUtils.todayDDMMYYYY()),
                        category = o.optString("category", "सूचना")
                    )
                )
            }
        }
        _notices.value = deduplicateNotices(nots)

        // Teachers
        val tchs = mutableListOf<TeacherRecord>()
        root.optJSONArray("teachers")?.let { ta ->
            for (i in 0 until ta.length()) {
                val o = ta.optJSONObject(i) ?: continue
                tchs.add(parseTeacherJson(o, i))
            }
        }
        _teachers.value = deduplicateTeachers(if (tchs.isNotEmpty()) tchs else DEFAULT_SEED_TEACHERS)

        // Bhatta
        val bhattas = mutableListOf<BhattaRegister>()
        root.optJSONArray("bhattaRegisters")?.let { ba ->
            for (i in 0 until ba.length()) {
                val o = ba.optJSONObject(i) ?: continue
                bhattas.add(parseBhattaJson(o, i))
            }
        }
        _bhattaRegisters.value = deduplicateBhatta(if (bhattas.isNotEmpty()) bhattas else DEFAULT_SEED_BHATTA_REGISTERS)

        // Jatvar
        val jatvars = mutableListOf<JatvarReport>()
        root.optJSONArray("jatvarReports")?.let { ja ->
            for (i in 0 until ja.length()) {
                val o = ja.optJSONObject(i) ?: continue
                jatvars.add(parseJatvarJson(o, i))
            }
        }
        _jatvarReports.value = deduplicateJatvar(if (jatvars.isNotEmpty()) jatvars else DEFAULT_SEED_JATVAR_REPORTS)

        // Suvichar
        val suvs = mutableListOf<SuvicharItem>()
        root.optJSONArray("suvicharList")?.let { sa ->
            for (i in 0 until sa.length()) {
                val o = sa.optJSONObject(i) ?: continue
                suvs.add(
                    SuvicharItem(
                        id = o.optString("id", "suv_$i"),
                        text = o.optString("text", ""),
                        author = o.optString("author", ""),
                        category = o.optString("category", "प्रेरणा")
                    )
                )
            }
        }
        _suvicharList.value = deduplicateSuvichar(if (suvs.isNotEmpty()) suvs else DEFAULT_SUVICHAR_LIST)

        // Dinvishesh
        val dins = mutableListOf<DinvisheshItem>()
        root.optJSONArray("dinvisheshList")?.let { da ->
            for (i in 0 until da.length()) {
                val o = da.optJSONObject(i) ?: continue
                dins.add(
                    DinvisheshItem(
                        id = o.optString("id", "din_$i"),
                        day = o.optInt("day", 1),
                        month = o.optInt("month", 1),
                        title = o.optString("title", ""),
                        description = o.optString("description", ""),
                        category = o.optString("category", "राष्ट्रीय")
                    )
                )
            }
        }
        _dinvisheshList.value = deduplicateDinvishesh(if (dins.isNotEmpty()) dins else DEFAULT_DINVISHESH_LIST)

        // Notification Settings
        root.optJSONObject("notificationSettings")?.let { ns ->
            _notificationSettings.value = NotificationSettings(
                enabled = ns.optBoolean("enabled", true),
                notifyBirthdays = ns.optBoolean("notifyBirthdays", true),
                notifyDinvishesh = ns.optBoolean("notifyDinvishesh", true),
                notifySuvichar = ns.optBoolean("notifySuvichar", true),
                notifyAttendance = ns.optBoolean("notifyAttendance", true),
                notifyPoshan = ns.optBoolean("notifyPoshan", true),
                hourOfDay = ns.optInt("hourOfDay", 8),
                minute = ns.optInt("minute", 0)
            )
        }
    }

    private fun persistToDiskLocked() {
        val json = buildFullBackupJson(
            profile = _profile.value,
            students = _students.value,
            attendance = _attendance.value,
            poshanMonths = _poshanMonths.value,
            poshanConfig = _poshanConfig.value,
            customReports = _customReports.value,
            applications = _applications.value,
            notices = _notices.value,
            teachers = _teachers.value,
            bhattaRegisters = _bhattaRegisters.value,
            jatvarReports = _jatvarReports.value,
            suvicharList = _suvicharList.value,
            dinvisheshList = _dinvisheshList.value,
            notificationSettings = _notificationSettings.value
        )
        val tmpFile = File(storeFile.parentFile, "${storeFile.name}.tmp")
        tmpFile.writeText(json, Charsets.UTF_8)
        if (!tmpFile.renameTo(storeFile)) {
            storeFile.writeText(json, Charsets.UTF_8)
            tmpFile.delete()
        }
    }

    private suspend fun persistAsync() {
        withContext(Dispatchers.IO) {
            synchronized(ioLock) { persistToDiskLocked() }
        }
    }

    private fun parseDoubleMap(obj: JSONObject?, fallback: Map<String, Double>): Map<String, Double> {
        if (obj == null) return fallback
        val map = LinkedHashMap<String, Double>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            map[k] = obj.optDouble(k, fallback[k] ?: 0.0)
        }
        return if (map.isNotEmpty()) map else fallback
    }

    private fun parseStudentJson(o: JSONObject, idx: Int, prof: SchoolProfile): StudentRecord {
        val rawReg = SheetAndBackupParser.normalizeDigits(o.optString("regNo", "").trim())
        val regFinal = rawReg.ifBlank { (3099 + idx).toString() }
        val dobFmt = SheetAndBackupParser.normalizeDateString(o.optString("dobFormatted", ""))
        val dobWords = o.optString("dobWords", "").ifBlank { MarathiDateUtils.convertDDMMYYYYToMarathiWords(dobFmt) }
        val curCls = o.optString("currentClass", "१ ली").ifBlank { "१ ली" }
        val rawPhoto = o.optString("photoBase64", "").ifBlank { o.optString("photo", "") }
        val cleanPhoto = if (rawPhoto.contains("base64,")) rawPhoto.substringAfter("base64,") else rawPhoto
        return StudentRecord(
            id = o.optString("id", "reg_$regFinal").ifBlank { "reg_$regFinal" },
            userId = "local",
            regNo = regFinal,
            serialNo = o.optString("serialNo", (idx + 1).toString().padStart(2, '0')),
            penId = SheetAndBackupParser.normalizeDigits(o.optString("penId", "")).filter { it.isDigit() }.take(11),
            aadhaar = SheetAndBackupParser.normalizeDigits(o.optString("aadhaar", "")).filter { it.isDigit() }.take(12),
            prefix = o.optString("prefix", "कु.").ifBlank { "कु." },
            studentName = o.optString("studentName", "").ifBlank { o.optString("name", "विद्यार्थी $regFinal") }.trim(),
            fatherName = o.optString("fatherName", ""),
            motherName = o.optString("motherName", ""),
            parentMobile = SheetAndBackupParser.normalizeDigits(o.optString("parentMobile", "")).filter { it.isDigit() }.takeLast(10),
            altMobile = SheetAndBackupParser.normalizeDigits(o.optString("altMobile", "")).filter { it.isDigit() }.takeLast(10),
            nationality = o.optString("nationality", "भारतीय").ifBlank { "भारतीय" },
            motherTongue = o.optString("motherTongue", "मराठी").ifBlank { "मराठी" },
            religion = o.optString("religion", "हिंदू").ifBlank { "हिंदू" },
            caste = o.optString("caste", ""),
            subCaste = o.optString("subCaste", ""),
            birthPlace = o.optString("birthPlace", prof.kendra),
            birthTaluka = o.optString("birthTaluka", prof.taluka),
            birthDistrict = o.optString("birthDistrict", prof.district),
            dobFormatted = dobFmt,
            dobWords = dobWords,
            prevSchool = o.optString("prevSchool", ""),
            prevClass = o.optString("prevClass", "अंगणवाडी"),
            admDate = SheetAndBackupParser.normalizeDateString(o.optString("admDate", "")),
            admClass = o.optString("admClass", "१ ली").ifBlank { "१ ली" },
            academicYear = o.optString("academicYear", "२०२६-२०२७").ifBlank { "२०२६-२०२७" },
            progress = o.optString("progress", "उत्तम").ifBlank { "उत्तम" },
            conduct = o.optString("conduct", "चांगली").ifBlank { "चांगली" },
            leaveDate = SheetAndBackupParser.normalizeDateString(o.optString("leaveDate", "")),
            currentClass = curCls,
            studyingSince = o.optString("studyingSince", "").ifBlank { "इयत्ता $curCls मध्ये जून २०२६ पासून" },
            leaveReason = o.optString("leaveReason", "पुढील शिक्षणासाठी"),
            remark = o.optString("remark", "सदर वर्गात शिकत आहे"),
            issueDate = o.optString("issueDate", MarathiDateUtils.todayDDMMYYYY()),
            issuePlace = o.optString("issuePlace", prof.kendra),
            photoBase64 = cleanPhoto
        )
    }

    private fun parseTeacherJson(o: JSONObject, idx: Int): TeacherRecord = TeacherRecord(
        id = o.optString("id", "tch_$idx").ifBlank { "tch_$idx" },
        userId = "local",
        serialNo = o.optString("serialNo", (idx + 1).toString()),
        fullName = o.optString("fullName", "").trim(),
        designation = o.optString("designation", "सहाय्यक शिक्षक"),
        currentPostJoinDate = o.optString("currentPostJoinDate", ""),
        basicPay = o.optString("basicPay", "-"),
        caste = o.optString("caste", ""),
        dob = o.optString("dob", ""),
        deptJoinDate = o.optString("deptJoinDate", ""),
        psArrivalDate = o.optString("psArrivalDate", ""),
        thisSchoolJoinDate = o.optString("thisSchoolJoinDate", ""),
        prevSchoolPs = o.optString("prevSchoolPs", ""),
        nativePlacePs = o.optString("nativePlacePs", ""),
        distanceKm = o.optString("distanceKm", "-"),
        eduQualification = o.optString("eduQualification", ""),
        profQualification = o.optString("profQualification", ""),
        msCit = o.optString("msCit", "होय"),
        disabilityType = o.optString("disabilityType", "नाही"),
        interDistrictTransferDate = o.optString("interDistrictTransferDate", "-"),
        staysAtHq = o.optString("staysAtHq", "होय"),
        currentClass = o.optString("currentClass", "-"),
        lastYearClassResult = o.optString("lastYearClassResult", "-"),
        signatureNote = o.optString("signatureNote", "")
    )

    private fun parseBhattaJson(o: JSONObject, idx: Int): BhattaRegister {
        val rows = mutableListOf<BhattaEntryRow>()
        o.optJSONArray("rows")?.let { ra ->
            for (j in 0 until ra.length()) {
                val ro = ra.optJSONObject(j) ?: continue
                rows.add(
                    BhattaEntryRow(
                        id = ro.optString("id", "row_${idx}_$j"),
                        studentName = ro.optString("studentName", ""),
                        studentClass = ro.optString("studentClass", "१ ला"),
                        caste = ro.optString("caste", ""),
                        month1Days = ro.optInt("month1Days", 0),
                        month2Days = ro.optInt("month2Days", 0),
                        parentSignature = ro.optString("parentSignature", "")
                    )
                )
            }
        }
        return BhattaRegister(
            id = o.optString("id", "bhatta_$idx").ifBlank { "bhatta_$idx" },
            userId = "local",
            title = o.optString("title", "उपस्थिती भत्ता"),
            accountHead = o.optString("accountHead", "VJNT"),
            accountHeadShort = o.optString("accountHeadShort", "VJNT"),
            month1Label = o.optString("month1Label", "महिना १ दिवस"),
            month2Label = o.optString("month2Label", "महिना २ दिवस"),
            ratePerDay = o.optDouble("ratePerDay", 1.0),
            rows = rows
        )
    }

    private fun parseJatvarJson(o: JSONObject, idx: Int): JatvarReport {
        val casteRows = mutableListOf<JatvarCasteRow>()
        o.optJSONArray("casteRows")?.let { ca ->
            for (j in 0 until ca.length()) {
                val co = ca.optJSONObject(j) ?: continue
                casteRows.add(
                    JatvarCasteRow(
                        className = co.optString("className", "१ ला"),
                        scBoys = co.optInt("scBoys", 0), scGirls = co.optInt("scGirls", 0),
                        stBoys = co.optInt("stBoys", 0), stGirls = co.optInt("stGirls", 0),
                        ntBoys = co.optInt("ntBoys", 0), ntGirls = co.optInt("ntGirls", 0),
                        vjBoys = co.optInt("vjBoys", 0), vjGirls = co.optInt("vjGirls", 0),
                        obcBoys = co.optInt("obcBoys", 0), obcGirls = co.optInt("obcGirls", 0),
                        openBoys = co.optInt("openBoys", 0), openGirls = co.optInt("openGirls", 0)
                    )
                )
            }
        }
        val minorityRows = mutableListOf<JatvarMinorityRow>()
        o.optJSONArray("minorityRows")?.let { ma ->
            for (j in 0 until ma.length()) {
                val mo = ma.optJSONObject(j) ?: continue
                minorityRows.add(
                    JatvarMinorityRow(
                        className = mo.optString("className", "१ ला"),
                        minorityBoys = mo.optInt("minorityBoys", 0),
                        minorityGirls = mo.optInt("minorityGirls", 0),
                        remark = mo.optString("remark", "")
                    )
                )
            }
        }
        return JatvarReport(
            id = o.optString("id", "jatvar_$idx").ifBlank { "jatvar_$idx" },
            userId = "local",
            title = o.optString("title", "जातवार अहवाल"),
            academicYear = o.optString("academicYear", "२०२६-२०२७"),
            noteText = o.optString("noteText", ""),
            casteRows = casteRows,
            minorityRows = minorityRows
        )
    }

    // --- Public Observers (No Login Required!) ---
    fun observeSchoolProfile(@Suppress("UNUSED_PARAMETER") uid: String = "local"): Flow<SchoolProfile> = _profile.asStateFlow()
    fun observeStudents(@Suppress("UNUSED_PARAMETER") uid: String = "local"): Flow<List<StudentRecord>> = _students.asStateFlow()
    fun observeAttendanceMap(@Suppress("UNUSED_PARAMETER") uid: String = "local"): Flow<Map<String, DailyAttendance>> = _attendance.asStateFlow()
    fun observePoshanMonths(@Suppress("UNUSED_PARAMETER") uid: String = "local"): Flow<Map<String, PoshanMonthData>> = _poshanMonths.asStateFlow()
    fun observePoshanConfig(@Suppress("UNUSED_PARAMETER") uid: String = "local"): Flow<PoshanConfig> = _poshanConfig.asStateFlow()
    fun observeCustomReports(@Suppress("UNUSED_PARAMETER") uid: String = "local"): Flow<List<CustomReportTemplate>> = _customReports.asStateFlow()
    fun observeApplications(@Suppress("UNUSED_PARAMETER") uid: String = "local"): Flow<List<SavedApplication>> = _applications.asStateFlow()
    fun observeNotices(@Suppress("UNUSED_PARAMETER") uid: String = "local"): Flow<List<SchoolNotice>> = _notices.asStateFlow()
    fun observeTeachers(@Suppress("UNUSED_PARAMETER") uid: String = "local"): Flow<List<TeacherRecord>> = _teachers.asStateFlow()
    fun observeBhattaRegisters(@Suppress("UNUSED_PARAMETER") uid: String = "local"): Flow<List<BhattaRegister>> = _bhattaRegisters.asStateFlow()
    fun observeJatvarReports(@Suppress("UNUSED_PARAMETER") uid: String = "local"): Flow<List<JatvarReport>> = _jatvarReports.asStateFlow()

    // --- Seeders (idempotent, zero duplicates) ---
    suspend fun seedInitialStudentsIfEmpty(): Result<Unit> = Result.success(Unit)
    suspend fun seedInitialTeachersIfEmpty(): Result<Unit> = Result.success(Unit)
    suspend fun seedInitialBhattaIfEmpty(): Result<Unit> = Result.success(Unit)
    suspend fun seedInitialJatvarIfEmpty(): Result<Unit> = Result.success(Unit)

    // --- CRUD Mutations ---
    suspend fun saveSchoolProfile(profile: SchoolProfile): Result<Unit> {
        _profile.value = profile.copy(userId = "local")
        persistAsync()
        return Result.success(Unit)
    }

    suspend fun saveStudent(student: StudentRecord): Result<String> {
        val regNorm = normKey(student.regNo)
        val existingByReg = _students.value.firstOrNull {
            regNorm.isNotBlank() && regNorm != "0" && normKey(it.regNo) == regNorm
        }
        val docId = student.id.ifBlank {
            existingByReg?.id ?: "reg_${regNorm.ifBlank { System.currentTimeMillis().toString() }}"
        }
        val updated = _students.value.filterNot { it.id == docId || (regNorm.isNotBlank() && regNorm != "0" && normKey(it.regNo) == regNorm) } +
            student.copy(id = docId, userId = "local")
        _students.value = deduplicateStudents(updated)
        persistAsync()
        return Result.success(docId)
    }

    suspend fun deleteStudent(studentId: String): Result<Unit> {
        _students.value = _students.value.filterNot { it.id == studentId }
        persistAsync()
        return Result.success(Unit)
    }

    suspend fun saveAttendance(attendance: DailyAttendance): Result<Unit> {
        val dk = attendance.dateKey.ifBlank { attendance.id }
        _attendance.value = _attendance.value + (dk to attendance.copy(id = dk, dateKey = dk, userId = "local"))
        persistAsync()
        return Result.success(Unit)
    }

    suspend fun savePoshanMonth(monthData: PoshanMonthData): Result<Unit> {
        val mk = monthData.monthKey.ifBlank { monthData.id }
        _poshanMonths.value = _poshanMonths.value + (mk to monthData.copy(id = mk, monthKey = mk, userId = "local"))
        persistAsync()
        return Result.success(Unit)
    }

    suspend fun savePoshanConfig(config: PoshanConfig): Result<Unit> {
        _poshanConfig.value = config.copy(userId = "local")
        persistAsync()
        return Result.success(Unit)
    }

    suspend fun saveCustomReport(report: CustomReportTemplate): Result<String> {
        val docId = report.id.ifBlank { "rep_${System.currentTimeMillis()}" }
        _customReports.value = deduplicateReports(_customReports.value.filterNot { it.id == docId } + report.copy(id = docId))
        persistAsync()
        return Result.success(docId)
    }

    suspend fun deleteCustomReport(reportId: String): Result<Unit> {
        _customReports.value = _customReports.value.filterNot { it.id == reportId }
        persistAsync()
        return Result.success(Unit)
    }

    suspend fun saveApplication(app: SavedApplication): Result<String> {
        val docId = app.id.ifBlank { "app_${System.currentTimeMillis()}" }
        _applications.value = deduplicateApplications(listOf(app.copy(id = docId)) + _applications.value.filterNot { it.id == docId })
        persistAsync()
        return Result.success(docId)
    }

    suspend fun deleteApplication(appId: String): Result<Unit> {
        _applications.value = _applications.value.filterNot { it.id == appId }
        persistAsync()
        return Result.success(Unit)
    }

    suspend fun saveNotice(notice: SchoolNotice): Result<String> {
        val docId = notice.id.ifBlank { "not_${System.currentTimeMillis()}" }
        _notices.value = deduplicateNotices(listOf(notice.copy(id = docId)) + _notices.value.filterNot { it.id == docId })
        persistAsync()
        return Result.success(docId)
    }

    suspend fun deleteNotice(noticeId: String): Result<Unit> {
        _notices.value = _notices.value.filterNot { it.id == noticeId }
        persistAsync()
        return Result.success(Unit)
    }

    suspend fun saveTeacher(teacher: TeacherRecord): Result<String> {
        val docId = teacher.id.ifBlank { "tch_${System.currentTimeMillis()}" }
        val updated = _teachers.value.filterNot {
            it.id == docId || it.fullName.trim().equals(teacher.fullName.trim(), ignoreCase = true)
        } + teacher.copy(id = docId)
        _teachers.value = deduplicateTeachers(updated)
        persistAsync()
        return Result.success(docId)
    }

    suspend fun deleteTeacher(teacherId: String): Result<Unit> {
        _teachers.value = _teachers.value.filterNot { it.id == teacherId }
        persistAsync()
        return Result.success(Unit)
    }

    suspend fun saveBhattaRegister(register: BhattaRegister): Result<String> {
        val docId = register.id.ifBlank { "bhatta_${System.currentTimeMillis()}" }
        _bhattaRegisters.value = deduplicateBhatta(listOf(register.copy(id = docId)) + _bhattaRegisters.value.filterNot { it.id == docId })
        persistAsync()
        return Result.success(docId)
    }

    suspend fun deleteBhattaRegister(registerId: String): Result<Unit> {
        _bhattaRegisters.value = _bhattaRegisters.value.filterNot { it.id == registerId }
        persistAsync()
        return Result.success(Unit)
    }

    suspend fun saveJatvarReport(report: JatvarReport): Result<String> {
        val docId = report.id.ifBlank { "jatvar_${System.currentTimeMillis()}" }
        _jatvarReports.value = deduplicateJatvar(listOf(report.copy(id = docId)) + _jatvarReports.value.filterNot { it.id == docId })
        persistAsync()
        return Result.success(docId)
    }

    suspend fun deleteJatvarReport(reportId: String): Result<Unit> {
        _jatvarReports.value = _jatvarReports.value.filterNot { it.id == reportId }
        persistAsync()
        return Result.success(Unit)
    }

    suspend fun saveSuvichar(item: SuvicharItem): Result<String> {
        val docId = item.id.ifBlank { "suv_${System.currentTimeMillis()}" }
        _suvicharList.value = deduplicateSuvichar(listOf(item.copy(id = docId)) + _suvicharList.value.filterNot { it.id == docId })
        persistAsync()
        return Result.success(docId)
    }

    suspend fun deleteSuvichar(id: String): Result<Unit> {
        _suvicharList.value = _suvicharList.value.filterNot { it.id == id }
        persistAsync()
        return Result.success(Unit)
    }

    suspend fun saveDinvishesh(item: DinvisheshItem): Result<String> {
        val docId = item.id.ifBlank { "din_${item.month}_${item.day}_${System.currentTimeMillis()}" }
        _dinvisheshList.value = deduplicateDinvishesh(_dinvisheshList.value.filterNot { it.id == docId } + item.copy(id = docId))
        persistAsync()
        return Result.success(docId)
    }

    suspend fun deleteDinvishesh(id: String): Result<Unit> {
        _dinvisheshList.value = _dinvisheshList.value.filterNot { it.id == id }
        persistAsync()
        return Result.success(Unit)
    }

    suspend fun saveNotificationSettings(settings: NotificationSettings): Result<Unit> {
        _notificationSettings.value = settings
        persistAsync()
        return Result.success(Unit)
    }

    // --- Full JSON Backup & Restore ---
    fun buildFullBackupJson(
        profile: SchoolProfile,
        students: List<StudentRecord>,
        attendance: Map<String, DailyAttendance>,
        poshanMonths: Map<String, PoshanMonthData>,
        poshanConfig: PoshanConfig,
        customReports: List<CustomReportTemplate>,
        applications: List<SavedApplication>,
        notices: List<SchoolNotice>,
        teachers: List<TeacherRecord> = emptyList(),
        bhattaRegisters: List<BhattaRegister> = emptyList(),
        jatvarReports: List<JatvarReport> = emptyList(),
        suvicharList: List<SuvicharItem> = _suvicharList.value,
        dinvisheshList: List<DinvisheshItem> = _dinvisheshList.value,
        notificationSettings: NotificationSettings = _notificationSettings.value
    ): String {
        val root = JSONObject()
        root.put("app", "KanyaShalaSultanpur")
        root.put("exportedAt", MarathiDateUtils.todayDDMMYYYY())

        root.put("schoolProfile", JSONObject().apply {
            put("schoolName", profile.schoolName)
            put("taluka", profile.taluka)
            put("district", profile.district)
            put("kendra", profile.kendra)
            put("udise", profile.udise)
            put("phone", profile.phone)
            put("email", profile.email)
            put("pat1to5", profile.pat1to5)
            put("pat6to8", profile.pat6to8)
            put("rate1to5", profile.rate1to5)
            put("rate6to8", profile.rate6to8)
            put("cooks", JSONArray().apply {
                profile.cooks.forEach { c -> put(JSONObject(c.toMap())) }
            })
        })

        val stuArr = JSONArray()
        deduplicateStudents(students).forEach { s ->
            stuArr.put(JSONObject().apply {
                put("id", s.id)
                put("regNo", s.regNo)
                put("serialNo", s.serialNo)
                put("penId", s.penId)
                put("aadhaar", s.aadhaar)
                put("prefix", s.prefix)
                put("studentName", s.studentName)
                put("fatherName", s.fatherName)
                put("motherName", s.motherName)
                put("parentMobile", s.parentMobile)
                put("altMobile", s.altMobile)
                put("nationality", s.nationality)
                put("motherTongue", s.motherTongue)
                put("religion", s.religion)
                put("caste", s.caste)
                put("subCaste", s.subCaste)
                put("birthPlace", s.birthPlace)
                put("birthTaluka", s.birthTaluka)
                put("birthDistrict", s.birthDistrict)
                put("dobFormatted", s.dobFormatted)
                put("dobWords", s.dobWords)
                put("prevSchool", s.prevSchool)
                put("prevClass", s.prevClass)
                put("admDate", s.admDate)
                put("admClass", s.admClass)
                put("academicYear", s.academicYear)
                put("progress", s.progress)
                put("conduct", s.conduct)
                put("leaveDate", s.leaveDate)
                put("currentClass", s.currentClass)
                put("studyingSince", s.studyingSince)
                put("leaveReason", s.leaveReason)
                put("remark", s.remark)
                put("issueDate", s.issueDate)
                put("issuePlace", s.issuePlace)
                put("photoBase64", s.photoBase64)
            })
        }
        root.put("studentRecords", stuArr)

        val attObj = JSONObject()
        attendance.forEach { (dateKey, day) -> attObj.put(dateKey, JSONObject(day.records)) }
        root.put("attendance", attObj)

        val pMonthsObj = JSONObject()
        poshanMonths.forEach { (mKey, mData) ->
            pMonthsObj.put(mKey, JSONObject().apply {
                put("riceDate", mData.riceDate)
                put("grocDate", mData.grocDate)
                put("fundOp", mData.fundOp)
                put("fundRec", mData.fundRec)
                put("demandDays", mData.demandDays)
                put("stock", JSONObject().apply {
                    mData.stock.forEach { (k, v) ->
                        put(k, JSONObject().apply {
                            put("opening", v.opening)
                            put("received", v.received)
                        })
                    }
                })
                put("days", JSONObject().apply {
                    mData.days.forEach { (dKey, dVal) ->
                        put(dKey, JSONObject().apply {
                            put("day", dVal.day)
                            put("dow", dVal.dow)
                            put("type", dVal.type)
                            put("pat", dVal.pat)
                            put("beneficiaries", dVal.beneficiaries)
                            put("recipeId", dVal.recipeId)
                            put("savedFlag", dVal.savedFlag)
                        })
                    }
                })
            })
        }
        root.put("poshanMonths", pMonthsObj)

        root.put("poshanConfig", JSONObject().apply {
            put("weekPattern", poshanConfig.weekPattern)
            put("masterNorms1to5", JSONObject(poshanConfig.masterNorms1to5))
            put("masterNorms6to8", JSONObject(poshanConfig.masterNorms6to8))
            put("recipes", JSONArray().apply {
                poshanConfig.recipes.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("week", r.week)
                        put("dow", r.dow)
                        put("name", r.name)
                        put("mainPulses", JSONArray(r.mainPulses))
                        put("p1", JSONObject(r.p1))
                        put("p2", JSONObject(r.p2))
                    })
                }
            })
        })

        val repArr = JSONArray()
        deduplicateReports(customReports).forEach { r ->
            repArr.put(JSONObject().apply {
                put("id", r.id)
                put("title", r.title)
                put("subtitle", r.subtitle)
                put("category", r.category)
                put("orientation", r.orientation)
                put("dataSource", r.dataSource)
                put("headerNote", r.headerNote)
                put("footerLeft", r.footerLeft)
                put("footerRight", r.footerRight)
                put("columns", JSONArray().apply {
                    r.columns.forEach { c ->
                        put(JSONObject().apply {
                            put("key", c.key)
                            put("label", c.label)
                            put("fieldType", c.fieldType)
                        })
                    }
                })
                put("rows", JSONArray().apply { r.rows.forEach { put(JSONObject(it)) } })
            })
        }
        root.put("customReports", repArr)

        val appArr = JSONArray()
        deduplicateApplications(applications).forEach { a ->
            appArr.put(JSONObject().apply {
                put("id", a.id)
                put("title", a.title)
                put("recipient", a.recipient)
                put("subject", a.subject)
                put("bodyText", a.bodyText)
                put("category", a.category)
                put("relatedStudentName", a.relatedStudentName)
                put("issueDate", a.issueDate)
            })
        }
        root.put("applications", appArr)

        val notArr = JSONArray()
        deduplicateNotices(notices).forEach { n ->
            notArr.put(JSONObject().apply {
                put("id", n.id)
                put("title", n.title)
                put("content", n.content)
                put("noticeDate", n.noticeDate)
                put("category", n.category)
            })
        }
        root.put("notices", notArr)

        val tchArr = JSONArray()
        deduplicateTeachers(teachers).forEach { t ->
            tchArr.put(JSONObject().apply {
                put("id", t.id)
                put("serialNo", t.serialNo)
                put("fullName", t.fullName)
                put("designation", t.designation)
                put("currentPostJoinDate", t.currentPostJoinDate)
                put("basicPay", t.basicPay)
                put("caste", t.caste)
                put("dob", t.dob)
                put("deptJoinDate", t.deptJoinDate)
                put("psArrivalDate", t.psArrivalDate)
                put("thisSchoolJoinDate", t.thisSchoolJoinDate)
                put("prevSchoolPs", t.prevSchoolPs)
                put("nativePlacePs", t.nativePlacePs)
                put("distanceKm", t.distanceKm)
                put("eduQualification", t.eduQualification)
                put("profQualification", t.profQualification)
                put("msCit", t.msCit)
                put("disabilityType", t.disabilityType)
                put("interDistrictTransferDate", t.interDistrictTransferDate)
                put("staysAtHq", t.staysAtHq)
                put("currentClass", t.currentClass)
                put("lastYearClassResult", t.lastYearClassResult)
                put("signatureNote", t.signatureNote)
            })
        }
        root.put("teachers", tchArr)

        val bhattaArr = JSONArray()
        deduplicateBhatta(bhattaRegisters).forEach { b ->
            bhattaArr.put(JSONObject().apply {
                put("id", b.id)
                put("title", b.title)
                put("accountHead", b.accountHead)
                put("accountHeadShort", b.accountHeadShort)
                put("month1Label", b.month1Label)
                put("month2Label", b.month2Label)
                put("ratePerDay", b.ratePerDay)
                put("rows", JSONArray().apply { b.rows.forEach { put(JSONObject(it.toMap())) } })
            })
        }
        root.put("bhattaRegisters", bhattaArr)

        val jatvarArr = JSONArray()
        deduplicateJatvar(jatvarReports).forEach { j ->
            jatvarArr.put(JSONObject().apply {
                put("id", j.id)
                put("title", j.title)
                put("academicYear", j.academicYear)
                put("noteText", j.noteText)
                put("casteRows", JSONArray().apply { j.casteRows.forEach { put(JSONObject(it.toMap())) } })
                put("minorityRows", JSONArray().apply { j.minorityRows.forEach { put(JSONObject(it.toMap())) } })
            })
        }
        root.put("jatvarReports", jatvarArr)

        root.put("suvicharList", JSONArray().apply {
            deduplicateSuvichar(suvicharList).forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("text", s.text)
                    put("author", s.author)
                    put("category", s.category)
                })
            }
        })

        root.put("dinvisheshList", JSONArray().apply {
            deduplicateDinvishesh(dinvisheshList).forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("day", d.day)
                    put("month", d.month)
                    put("title", d.title)
                    put("description", d.description)
                    put("category", d.category)
                })
            }
        })

        root.put("notificationSettings", JSONObject().apply {
            put("enabled", notificationSettings.enabled)
            put("notifyBirthdays", notificationSettings.notifyBirthdays)
            put("notifyDinvishesh", notificationSettings.notifyDinvishesh)
            put("notifySuvichar", notificationSettings.notifySuvichar)
            put("notifyAttendance", notificationSettings.notifyAttendance)
            put("notifyPoshan", notificationSettings.notifyPoshan)
            put("hourOfDay", notificationSettings.hourOfDay)
            put("minute", notificationSettings.minute)
        })

        return root.toString(2)
    }

    data class RestoreSummary(
        val studentsCount: Int = 0,
        val attendanceDaysCount: Int = 0,
        val poshanMonthsCount: Int = 0,
        val reportsCount: Int = 0,
        val applicationsCount: Int = 0,
        val noticesCount: Int = 0,
        val teachersCount: Int = 0,
        val bhattaCount: Int = 0,
        val jatvarCount: Int = 0,
        val profileRestored: Boolean = false,
        val poshanConfigRestored: Boolean = false
    ) {
        fun toMarathiMessage(): String {
            val parts = mutableListOf<String>()
            if (studentsCount > 0) parts.add("$studentsCount विद्यार्थी")
            if (teachersCount > 0) parts.add("$teachersCount शिक्षक")
            if (bhattaCount > 0) parts.add("$bhattaCount भत्ता रजिस्टर")
            if (jatvarCount > 0) parts.add("$jatvarCount जातवार अहवाल")
            if (attendanceDaysCount > 0) parts.add("$attendanceDaysCount दिवसांची हजेरी")
            if (poshanMonthsCount > 0) parts.add("$poshanMonthsCount पोषण महिने")
            if (poshanConfigRestored) parts.add("पोषण मेनू")
            if (reportsCount > 0) parts.add("$reportsCount कस्टम अहवाल")
            if (applicationsCount > 0) parts.add("$applicationsCount अर्ज")
            if (noticesCount > 0) parts.add("$noticesCount सूचना")
            if (profileRestored) parts.add("शाळा माहिती")
            return if (parts.isEmpty()) "बॅकअपमधून कोणतीही नवीन नोंद आढळली नाही."
            else "बॅकअप रिस्टोअर यशस्वी! (${parts.joinToString(", ")}) डुप्लिकेटशिवाय सेव्ह झाले."
        }
    }

    suspend fun restoreFromBackupJson(
        jsonString: String,
        currentProfile: SchoolProfile = _profile.value,
        existingStudents: List<StudentRecord> = _students.value
    ): Result<RestoreSummary> {
        return try {
            val trimmed = jsonString.trim().trimStart('\uFEFF')
            val root = if (trimmed.startsWith("[")) {
                JSONObject().apply { put("studentRecords", JSONArray(trimmed)) }
            } else {
                JSONObject(trimmed)
            }

            var studentsCount = 0
            var attendanceDaysCount = 0
            var poshanMonthsCount = 0
            var reportsCount = 0
            var applicationsCount = 0
            var noticesCount = 0
            var teachersCount = 0
            var bhattaCount = 0
            var jatvarCount = 0
            var profileRestored = false
            var poshanConfigRestored = false

            // 1. Profile
            val profObj = root.optJSONObject("schoolProfile") ?: root.optJSONObject("schoolSettings")
            if (profObj != null) {
                val restoredProf = currentProfile.copy(
                    schoolName = profObj.optString("schoolName", currentProfile.schoolName).ifBlank { currentProfile.schoolName },
                    taluka = profObj.optString("taluka", currentProfile.taluka).ifBlank { currentProfile.taluka },
                    district = profObj.optString("district", currentProfile.district).ifBlank { currentProfile.district },
                    kendra = profObj.optString("kendra", currentProfile.kendra).ifBlank { currentProfile.kendra },
                    udise = profObj.optString("udise", currentProfile.udise).ifBlank { currentProfile.udise },
                    phone = profObj.optString("phone", currentProfile.phone),
                    email = profObj.optString("email", currentProfile.email),
                    pat1to5 = profObj.optInt("pat1to5", currentProfile.pat1to5),
                    pat6to8 = profObj.optInt("pat6to8", currentProfile.pat6to8),
                    rate1to5 = profObj.optDouble("rate1to5", currentProfile.rate1to5),
                    rate6to8 = profObj.optDouble("rate6to8", currentProfile.rate6to8)
                )
                saveSchoolProfile(restoredProf)
                profileRestored = true
            }

            // 2. Students (deduplicated strictly by regNo)
            val stuArr = root.optJSONArray("studentRecords")
                ?: root.optJSONArray("students")
                ?: root.optJSONArray("records")
                ?: root.optJSONArray("data")
            if (stuArr != null) {
                val merged = existingStudents.toMutableList()
                for (i in 0 until stuArr.length()) {
                    val o = stuArr.optJSONObject(i) ?: continue
                    val parsed = parseStudentJson(o, i, _profile.value)
                    if (parsed.studentName.isBlank()) continue
                    merged.add(parsed)
                    studentsCount++
                }
                _students.value = deduplicateStudents(merged)
            }

            // 3. Attendance
            root.optJSONObject("attendance")?.let { ao ->
                val map = _attendance.value.toMutableMap()
                val keys = ao.keys()
                while (keys.hasNext()) {
                    val dk = keys.next()
                    val recObj = ao.optJSONObject(dk) ?: continue
                    val records = LinkedHashMap<String, String>()
                    val rk = recObj.keys()
                    while (rk.hasNext()) {
                        val sid = rk.next()
                        records[sid] = recObj.optString(sid, "P")
                    }
                    map[dk] = DailyAttendance(
                        id = dk,
                        userId = "local",
                        dateKey = dk,
                        records = records,
                        presentCount = records.values.count { it == "P" },
                        absentCount = records.values.count { it == "A" }
                    )
                    attendanceDaysCount++
                }
                _attendance.value = map
            }

            // 4. Poshan Months
            root.optJSONObject("poshanMonths")?.let { po ->
                val map = _poshanMonths.value.toMutableMap()
                val keys = po.keys()
                while (keys.hasNext()) {
                    val mk = keys.next()
                    val mo = po.optJSONObject(mk) ?: continue
                    val stockMap = LinkedHashMap<String, PoshanStockEntry>()
                    mo.optJSONObject("stock")?.let { so ->
                        val sk = so.keys()
                        while (sk.hasNext()) {
                            val ik = sk.next()
                            val io = so.optJSONObject(ik) ?: continue
                            stockMap[ik] = PoshanStockEntry(io.optDouble("opening", 0.0), io.optDouble("received", 0.0))
                        }
                    }
                    val daysMap = LinkedHashMap<String, PoshanDayEntry>()
                    mo.optJSONObject("days")?.let { doObj ->
                        val dkIt = doObj.keys()
                        while (dkIt.hasNext()) {
                            val dk = dkIt.next()
                            val dv = doObj.optJSONObject(dk) ?: continue
                            daysMap[dk] = PoshanDayEntry(
                                day = dv.optInt("day", dk.toIntOrNull() ?: 1),
                                dow = dv.optInt("dow", 1),
                                type = dv.optString("type", "working"),
                                pat = dv.optInt("pat", _profile.value.pat1to5),
                                beneficiaries = dv.optInt("beneficiaries", 0),
                                recipeId = dv.optString("recipeId", "w1d1"),
                                savedFlag = dv.optBoolean("savedFlag", false)
                            )
                        }
                    }
                    map[mk] = PoshanMonthData(
                        id = mk, userId = "local", monthKey = mk,
                        riceDate = mo.optString("riceDate", ""), grocDate = mo.optString("grocDate", ""),
                        fundOp = mo.optDouble("fundOp", 0.0), fundRec = mo.optDouble("fundRec", 0.0),
                        demandDays = mo.optInt("demandDays", 20), stock = stockMap, days = daysMap
                    )
                    poshanMonthsCount++
                }
                _poshanMonths.value = map
            }

            // 5. Poshan Config
            root.optJSONObject("poshanConfig")?.let { cfg ->
                _poshanConfig.value = _poshanConfig.value.copy(
                    weekPattern = cfg.optString("weekPattern", "alt_12"),
                    masterNorms1to5 = parseDoubleMap(cfg.optJSONObject("masterNorms1to5"), DEFAULT_NORMS_1_TO_5),
                    masterNorms6to8 = parseDoubleMap(cfg.optJSONObject("masterNorms6to8"), DEFAULT_NORMS_6_TO_8)
                )
                poshanConfigRestored = true
            }

            // 6. Reports
            root.optJSONArray("customReports")?.let { ra ->
                val list = _customReports.value.toMutableList()
                for (i in 0 until ra.length()) {
                    val o = ra.optJSONObject(i) ?: continue
                    val cols = mutableListOf<CustomReportColumn>()
                    o.optJSONArray("columns")?.let { ca ->
                        for (j in 0 until ca.length()) {
                            val co = ca.optJSONObject(j) ?: continue
                            cols.add(CustomReportColumn(co.optString("key"), co.optString("label"), co.optString("fieldType", "text")))
                        }
                    }
                    list.add(
                        CustomReportTemplate(
                            id = o.optString("id", "rep_rest_$i"),
                            userId = "local",
                            title = o.optString("title", "कस्टम अहवाल"),
                            subtitle = o.optString("subtitle", ""),
                            category = o.optString("category", "सामान्य"),
                            orientation = o.optString("orientation", "portrait"),
                            dataSource = o.optString("dataSource", "students"),
                            columns = cols
                        )
                    )
                    reportsCount++
                }
                _customReports.value = deduplicateReports(list)
            }

            // 7. Applications
            root.optJSONArray("applications")?.let { aa ->
                val list = _applications.value.toMutableList()
                for (i in 0 until aa.length()) {
                    val o = aa.optJSONObject(i) ?: continue
                    val title = o.optString("title", "")
                    val body = o.optString("bodyText", "")
                    if (title.isNotBlank() && body.isNotBlank()) {
                        list.add(
                            SavedApplication(
                                id = o.optString("id", "app_rest_$i"),
                                userId = "local",
                                title = title,
                                recipient = o.optString("recipient", ""),
                                subject = o.optString("subject", title),
                                bodyText = body,
                                category = o.optString("category", "अर्ज"),
                                relatedStudentName = o.optString("relatedStudentName", ""),
                                issueDate = o.optString("issueDate", MarathiDateUtils.todayDDMMYYYY())
                            )
                        )
                        applicationsCount++
                    }
                }
                _applications.value = deduplicateApplications(list)
            }

            // 8. Notices
            root.optJSONArray("notices")?.let { na ->
                val list = _notices.value.toMutableList()
                for (i in 0 until na.length()) {
                    val o = na.optJSONObject(i) ?: continue
                    val title = o.optString("title", "")
                    val content = o.optString("content", "")
                    if (title.isNotBlank() && content.isNotBlank()) {
                        list.add(
                            SchoolNotice(
                                id = o.optString("id", "not_rest_$i"),
                                userId = "local",
                                title = title,
                                content = content,
                                noticeDate = o.optString("noticeDate", MarathiDateUtils.todayDDMMYYYY()),
                                category = o.optString("category", "सूचना")
                            )
                        )
                        noticesCount++
                    }
                }
                _notices.value = deduplicateNotices(list)
            }

            // 9. Teachers
            root.optJSONArray("teachers")?.let { ta ->
                val list = _teachers.value.toMutableList()
                for (i in 0 until ta.length()) {
                    val o = ta.optJSONObject(i) ?: continue
                    val rec = parseTeacherJson(o, i)
                    if (rec.fullName.isNotBlank()) {
                        list.add(rec)
                        teachersCount++
                    }
                }
                _teachers.value = deduplicateTeachers(list)
            }

            // 10. Bhatta
            root.optJSONArray("bhattaRegisters")?.let { ba ->
                val list = _bhattaRegisters.value.toMutableList()
                for (i in 0 until ba.length()) {
                    val o = ba.optJSONObject(i) ?: continue
                    list.add(parseBhattaJson(o, i))
                    bhattaCount++
                }
                _bhattaRegisters.value = deduplicateBhatta(list)
            }

            // 11. Jatvar
            root.optJSONArray("jatvarReports")?.let { ja ->
                val list = _jatvarReports.value.toMutableList()
                for (i in 0 until ja.length()) {
                    val o = ja.optJSONObject(i) ?: continue
                    list.add(parseJatvarJson(o, i))
                    jatvarCount++
                }
                _jatvarReports.value = deduplicateJatvar(list)
            }

            // 12. Suvichar / Dinvishesh
            root.optJSONArray("suvicharList")?.let { sa ->
                val list = _suvicharList.value.toMutableList()
                for (i in 0 until sa.length()) {
                    val o = sa.optJSONObject(i) ?: continue
                    list.add(SuvicharItem(o.optString("id", "suv_rest_$i"), o.optString("text"), o.optString("author"), o.optString("category", "प्रेरणा")))
                }
                _suvicharList.value = deduplicateSuvichar(list)
            }
            root.optJSONArray("dinvisheshList")?.let { da ->
                val list = _dinvisheshList.value.toMutableList()
                for (i in 0 until da.length()) {
                    val o = da.optJSONObject(i) ?: continue
                    list.add(DinvisheshItem(o.optString("id", "din_rest_$i"), o.optInt("day", 1), o.optInt("month", 1), o.optString("title"), o.optString("description"), o.optString("category", "राष्ट्रीय")))
                }
                _dinvisheshList.value = deduplicateDinvishesh(list)
            }

            persistAsync()

            Result.success(
                RestoreSummary(
                    studentsCount = studentsCount,
                    attendanceDaysCount = attendanceDaysCount,
                    poshanMonthsCount = poshanMonthsCount,
                    reportsCount = reportsCount,
                    applicationsCount = applicationsCount,
                    noticesCount = noticesCount,
                    teachersCount = teachersCount,
                    bhattaCount = bhattaCount,
                    jatvarCount = jatvarCount,
                    profileRestored = profileRestored,
                    poshanConfigRestored = poshanConfigRestored
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        private val storeLock = Any()
    }
}

package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.classTrackDataStore by preferencesDataStore(name = "classtrack_prefs")

data class PersistedAppPreferences(
    val isDarkMode: Boolean = false,
    val isSidebarCollapsed: Boolean = false,
    val isDemoMode: Boolean = false,
    val supabaseSession: SupabaseSession? = null,
    val targetAttendancePct: Int = 75,
    val subjectsJson: String? = null,
    val timetableJson: String? = null,
    val dailyLogsJson: String = "[]",
    val assignmentsJson: String? = null,
    val examsJson: String? = null,
    val labsJson: String? = null,
    val sharedBundlesJson: String = "[]",
    val activeShareCode: String? = null,
    val notificationPrefs: NotificationPrefState = NotificationPrefState(),
    val customSupabaseUrl: String = "",
    val customSupabaseAnonKey: String = "",
    val customGoogleServicesJson: String = "",
)

class LocalPreferencesRepository(private val context: Context) {

    private object Keys {
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val IS_SIDEBAR_COLLAPSED = booleanPreferencesKey("is_sidebar_collapsed")
        val IS_DEMO_MODE = booleanPreferencesKey("is_demo_mode")
        val ACCESS_TOKEN = stringPreferencesKey("supabase_access_token")
        val USER_ID = stringPreferencesKey("supabase_user_id")
        val USER_EMAIL = stringPreferencesKey("supabase_user_email")
        val USER_NAME = stringPreferencesKey("supabase_user_name")
        val TARGET_ATTENDANCE_PCT = intPreferencesKey("target_attendance_pct")
        val SUBJECTS_JSON = stringPreferencesKey("timetable_subjects_v2_json")
        val TIMETABLE_JSON = stringPreferencesKey("timetable_periods_v2_json")
        val DAILY_LOGS_JSON = stringPreferencesKey("daily_class_logs_v2_json")
        val ASSIGNMENTS_JSON = stringPreferencesKey("assignments_v4_json")
        val EXAMS_JSON = stringPreferencesKey("exams_v4_json")
        val LABS_JSON = stringPreferencesKey("labs_v4_json")
        val SHARED_BUNDLES_JSON = stringPreferencesKey("shared_timetable_bundles_json")
        val ACTIVE_SHARE_CODE = stringPreferencesKey("active_share_code")
        val NOTIF_CLASS = booleanPreferencesKey("notif_class")
        val NOTIF_ATTENDANCE = booleanPreferencesKey("notif_attendance")
        val NOTIF_ASSIGNMENT = booleanPreferencesKey("notif_assignment")
        val NOTIF_EXAM = booleanPreferencesKey("notif_exam")
        val NOTIF_LAB = booleanPreferencesKey("notif_lab")
        val NOTIF_DIGEST = booleanPreferencesKey("notif_digest")
        val NOTIF_LEAD_MIN = intPreferencesKey("notif_lead_min")
        val CUSTOM_SUPABASE_URL = stringPreferencesKey("custom_supabase_url")
        val CUSTOM_SUPABASE_ANON_KEY = stringPreferencesKey("custom_supabase_anon_key")
        val CUSTOM_GOOGLE_SERVICES_JSON = stringPreferencesKey("custom_google_services_json")
    }

    val preferencesFlow: Flow<PersistedAppPreferences> = context.classTrackDataStore.data.map { prefs ->
        val token = prefs[Keys.ACCESS_TOKEN].orEmpty()
        val userId = prefs[Keys.USER_ID].orEmpty()
        val session = if (token.isNotBlank() && userId.isNotBlank()) {
            SupabaseSession(
                accessToken = token,
                userId = userId,
                email = prefs[Keys.USER_EMAIL].orEmpty(),
                fullName = prefs[Keys.USER_NAME].orEmpty(),
            )
        } else null

        PersistedAppPreferences(
            isDarkMode = prefs[Keys.IS_DARK_MODE] ?: false,
            isSidebarCollapsed = prefs[Keys.IS_SIDEBAR_COLLAPSED] ?: false,
            isDemoMode = prefs[Keys.IS_DEMO_MODE] ?: false,
            supabaseSession = session,
            targetAttendancePct = prefs[Keys.TARGET_ATTENDANCE_PCT] ?: 75,
            subjectsJson = prefs[Keys.SUBJECTS_JSON],
            timetableJson = prefs[Keys.TIMETABLE_JSON],
            dailyLogsJson = prefs[Keys.DAILY_LOGS_JSON] ?: "[]",
            assignmentsJson = prefs[Keys.ASSIGNMENTS_JSON],
            examsJson = prefs[Keys.EXAMS_JSON],
            labsJson = prefs[Keys.LABS_JSON],
            sharedBundlesJson = prefs[Keys.SHARED_BUNDLES_JSON] ?: "[]",
            activeShareCode = prefs[Keys.ACTIVE_SHARE_CODE],
            notificationPrefs = NotificationPrefState(
                classReminders = prefs[Keys.NOTIF_CLASS] ?: true,
                attendanceAlerts = prefs[Keys.NOTIF_ATTENDANCE] ?: true,
                assignmentReminders = prefs[Keys.NOTIF_ASSIGNMENT] ?: true,
                examCountdowns = prefs[Keys.NOTIF_EXAM] ?: true,
                labAlerts = prefs[Keys.NOTIF_LAB] ?: true,
                dailyDigest = prefs[Keys.NOTIF_DIGEST] ?: false,
                reminderLeadMinutes = prefs[Keys.NOTIF_LEAD_MIN] ?: 15,
            ),
            customSupabaseUrl = prefs[Keys.CUSTOM_SUPABASE_URL].orEmpty(),
            customSupabaseAnonKey = prefs[Keys.CUSTOM_SUPABASE_ANON_KEY].orEmpty(),
            customGoogleServicesJson = prefs[Keys.CUSTOM_GOOGLE_SERVICES_JSON].orEmpty(),
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.classTrackDataStore.edit { it[Keys.IS_DARK_MODE] = enabled }
    }

    suspend fun setSidebarCollapsed(collapsed: Boolean) {
        context.classTrackDataStore.edit { it[Keys.IS_SIDEBAR_COLLAPSED] = collapsed }
    }

    suspend fun setTargetAttendancePct(pct: Int) {
        context.classTrackDataStore.edit { it[Keys.TARGET_ATTENDANCE_PCT] = pct.coerceIn(50, 95) }
    }

    suspend fun setDemoMode(enabled: Boolean) {
        context.classTrackDataStore.edit { prefs ->
            prefs[Keys.IS_DEMO_MODE] = enabled
            if (enabled) {
                prefs.remove(Keys.ACCESS_TOKEN)
                prefs.remove(Keys.USER_ID)
            }
        }
    }

    suspend fun saveSupabaseSession(session: SupabaseSession) {
        context.classTrackDataStore.edit { prefs ->
            prefs[Keys.IS_DEMO_MODE] = false
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.USER_EMAIL] = session.email
            prefs[Keys.USER_NAME] = session.fullName
        }
    }

    suspend fun clearAuthState() {
        context.classTrackDataStore.edit { prefs ->
            prefs[Keys.IS_DEMO_MODE] = false
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.USER_EMAIL)
            prefs.remove(Keys.USER_NAME)
        }
    }

    suspend fun saveSubjectsAndTimetable(subjects: List<SubjectItem>, periods: List<ClassPeriodItem>) {
        context.classTrackDataStore.edit { prefs ->
            prefs[Keys.SUBJECTS_JSON] = encodeSubjects(subjects).toString()
            prefs[Keys.TIMETABLE_JSON] = encodePeriods(periods).toString()
        }
    }

    suspend fun saveDailyLogs(logs: List<DailyClassLog>) {
        val arr = JSONArray()
        logs.forEach { log ->
            arr.put(
                JSONObject()
                    .put("id", log.id)
                    .put("periodId", log.periodId ?: "")
                    .put("subjectId", log.subjectId)
                    .put("dateKey", log.dateKey)
                    .put("startTime", log.startTime)
                    .put("endTime", log.endTime)
                    .put("room", log.room)
                    .put("periodType", log.periodType)
                    .put("isExtraProxy", log.isExtraProxy)
                    .put("attendance", log.attendance.name)
                    .put("notesCompleted", log.notesCompleted)
                    .put("assignmentGiven", log.assignmentGiven)
                    .put("classworkDone", log.classworkDone)
            )
        }
        context.classTrackDataStore.edit { it[Keys.DAILY_LOGS_JSON] = arr.toString() }
    }

    suspend fun saveAssignments(list: List<AssignmentItem>) {
        val arr = JSONArray()
        list.forEach { a ->
            arr.put(
                JSONObject()
                    .put("id", a.id)
                    .put("subjectCode", a.subjectCode)
                    .put("facultyName", a.facultyName)
                    .put("title", a.title)
                    .put("description", a.description)
                    .put("dueDateIso", a.dueDateIso)
                    .put("priority", a.priority.name)
                    .put("status", a.status.name)
            )
        }
        context.classTrackDataStore.edit { it[Keys.ASSIGNMENTS_JSON] = arr.toString() }
    }

    suspend fun saveExams(list: List<ExamItem>) {
        val arr = JSONArray()
        list.forEach { e ->
            val obj = JSONObject()
                .put("id", e.id)
                .put("subjectCode", e.subjectCode)
                .put("title", e.title)
                .put("examType", e.examType)
                .put("examDateIso", e.examDateIso)
                .put("room", e.room)
                .put("maxMarks", e.maxMarks)
            if (e.obtainedMarks != null) obj.put("obtainedMarks", e.obtainedMarks)
            arr.put(obj)
        }
        context.classTrackDataStore.edit { it[Keys.EXAMS_JSON] = arr.toString() }
    }

    suspend fun saveLabs(list: List<LabExperimentItem>) {
        val arr = JSONArray()
        list.forEach { l ->
            arr.put(
                JSONObject()
                    .put("id", l.id)
                    .put("subjectCode", l.subjectCode)
                    .put("subjectName", l.subjectName)
                    .put("number", l.number)
                    .put("title", l.title)
                    .put("dateIso", l.dateIso)
                    .put("performed", l.performed)
                    .put("recordWritten", l.recordWritten)
                    .put("submitted", l.submitted)
                    .put("facultySigned", l.facultySigned)
            )
        }
        context.classTrackDataStore.edit { it[Keys.LABS_JSON] = arr.toString() }
    }

    suspend fun saveSharedBundles(bundles: List<SharedTimetableBundle>, activeShareCode: String?) {
        val arr = JSONArray()
        bundles.forEach { b ->
            arr.put(
                JSONObject()
                    .put("shareCode", b.shareCode)
                    .put("title", b.title)
                    .put("sectionLabel", b.sectionLabel)
                    .put("semesterLabel", b.semesterLabel)
                    .put("createdByName", b.createdByName)
                    .put("isOwnGenerated", b.isOwnGenerated)
                    .put("subjects", encodeSubjects(b.subjects))
                    .put("periods", encodePeriods(b.periods))
            )
        }
        context.classTrackDataStore.edit { prefs ->
            prefs[Keys.SHARED_BUNDLES_JSON] = arr.toString()
            if (activeShareCode != null) prefs[Keys.ACTIVE_SHARE_CODE] = activeShareCode
            else prefs.remove(Keys.ACTIVE_SHARE_CODE)
        }
    }

    suspend fun saveNotificationPrefs(state: NotificationPrefState) {
        context.classTrackDataStore.edit { prefs ->
            prefs[Keys.NOTIF_CLASS] = state.classReminders
            prefs[Keys.NOTIF_ATTENDANCE] = state.attendanceAlerts
            prefs[Keys.NOTIF_ASSIGNMENT] = state.assignmentReminders
            prefs[Keys.NOTIF_EXAM] = state.examCountdowns
            prefs[Keys.NOTIF_LAB] = state.labAlerts
            prefs[Keys.NOTIF_DIGEST] = state.dailyDigest
            prefs[Keys.NOTIF_LEAD_MIN] = state.reminderLeadMinutes
        }
    }

    suspend fun saveCustomSupabaseConfig(url: String, anonKey: String) {
        context.classTrackDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_SUPABASE_URL] = url.trim().trimEnd('/')
            prefs[Keys.CUSTOM_SUPABASE_ANON_KEY] = anonKey.trim()
        }
    }

    suspend fun clearCustomSupabaseConfig() {
        context.classTrackDataStore.edit { prefs ->
            prefs.remove(Keys.CUSTOM_SUPABASE_URL)
            prefs.remove(Keys.CUSTOM_SUPABASE_ANON_KEY)
        }
    }

    suspend fun saveCustomGoogleServicesJson(rawJson: String) {
        context.classTrackDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_GOOGLE_SERVICES_JSON] = rawJson.trim()
        }
    }

    suspend fun clearCustomGoogleServicesJson() {
        context.classTrackDataStore.edit { prefs ->
            prefs.remove(Keys.CUSTOM_GOOGLE_SERVICES_JSON)
        }
    }

    suspend fun resetDemoData() {
        context.classTrackDataStore.edit { prefs ->
            prefs.remove(Keys.SUBJECTS_JSON)
            prefs.remove(Keys.TIMETABLE_JSON)
            prefs.remove(Keys.DAILY_LOGS_JSON)
            prefs.remove(Keys.ASSIGNMENTS_JSON)
            prefs.remove(Keys.EXAMS_JSON)
            prefs.remove(Keys.LABS_JSON)
            prefs.remove(Keys.SHARED_BUNDLES_JSON)
            prefs.remove(Keys.ACTIVE_SHARE_CODE)
            prefs.remove(Keys.TARGET_ATTENDANCE_PCT)
        }
    }

    fun decodeSubjects(raw: String?): List<SubjectItem>? {
        if (raw.isNullOrBlank()) return null
        return runCatching { decodeSubjectsArray(JSONArray(raw)) }.getOrNull()
    }

    fun decodePeriods(raw: String?): List<ClassPeriodItem>? {
        if (raw.isNullOrBlank()) return null
        return runCatching { decodePeriodsArray(JSONArray(raw)) }.getOrNull()
    }

    fun decodeDailyLogs(raw: String): List<DailyClassLog> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val att = runCatching {
                        DailyAttendanceStatus.valueOf(o.optString("attendance", DailyAttendanceStatus.UNMARKED.name))
                    }.getOrDefault(DailyAttendanceStatus.UNMARKED)
                    add(
                        DailyClassLog(
                            id = o.getString("id"),
                            periodId = o.optString("periodId").ifBlank { null },
                            subjectId = o.getString("subjectId"),
                            dateKey = o.getString("dateKey"),
                            startTime = o.optString("startTime", "09:00"),
                            endTime = o.optString("endTime", "09:55"),
                            room = o.optString("room", ""),
                            periodType = o.optString("periodType", "Lecture"),
                            isExtraProxy = o.optBoolean("isExtraProxy", false),
                            attendance = att,
                            notesCompleted = o.optBoolean("notesCompleted", false),
                            assignmentGiven = o.optBoolean("assignmentGiven", false),
                            classworkDone = o.optBoolean("classworkDone", false),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun decodeAssignments(raw: String?): List<AssignmentItem>? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val priority = runCatching { TaskPriority.valueOf(o.optString("priority")) }.getOrDefault(TaskPriority.MEDIUM)
                    val status = runCatching { AssignmentStatus.valueOf(o.optString("status")) }.getOrDefault(AssignmentStatus.PENDING)
                    add(
                        AssignmentItem(
                            id = o.getString("id"),
                            subjectCode = o.optString("subjectCode", "CS301"),
                            facultyName = o.optString("facultyName", ""),
                            title = o.getString("title"),
                            description = o.optString("description", ""),
                            dueDateIso = o.optString("dueDateIso", "2027-01-05"),
                            priority = priority,
                            status = status,
                        )
                    )
                }
            }
        }.getOrNull()
    }

    fun decodeExams(raw: String?): List<ExamItem>? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        ExamItem(
                            id = o.getString("id"),
                            subjectCode = o.optString("subjectCode", "CS301"),
                            title = o.getString("title"),
                            examType = o.optString("examType", "CIA-1"),
                            examDateIso = o.optString("examDateIso", "2027-01-10"),
                            room = o.optString("room", ""),
                            maxMarks = o.optDouble("maxMarks", 50.0),
                            obtainedMarks = if (o.has("obtainedMarks") && !o.isNull("obtainedMarks")) o.getDouble("obtainedMarks") else null,
                        )
                    )
                }
            }
        }.getOrNull()
    }

    fun decodeLabs(raw: String?): List<LabExperimentItem>? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        LabExperimentItem(
                            id = o.getString("id"),
                            subjectCode = o.optString("subjectCode", "CS351L"),
                            subjectName = o.optString("subjectName", "Systems Lab"),
                            number = o.optInt("number", 1),
                            title = o.getString("title"),
                            dateIso = o.optString("dateIso", "2027-01-02"),
                            performed = o.optBoolean("performed", false),
                            recordWritten = o.optBoolean("recordWritten", false),
                            submitted = o.optBoolean("submitted", false),
                            facultySigned = o.optBoolean("facultySigned", false),
                        )
                    )
                }
            }
        }.getOrNull()
    }

    fun decodeSharedBundles(raw: String): List<SharedTimetableBundle> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        SharedTimetableBundle(
                            shareCode = o.getString("shareCode"),
                            title = o.optString("title", "Shared Timetable"),
                            sectionLabel = o.optString("sectionLabel", ""),
                            semesterLabel = o.optString("semesterLabel", "Spring 2026"),
                            createdByName = o.optString("createdByName", "Classmate"),
                            isOwnGenerated = o.optBoolean("isOwnGenerated", false),
                            subjects = decodeSubjectsArray(o.getJSONArray("subjects")),
                            periods = decodePeriodsArray(o.getJSONArray("periods")),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeSubjects(list: List<SubjectItem>): JSONArray {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(
                JSONObject()
                    .put("id", s.id)
                    .put("code", s.code)
                    .put("name", s.name)
                    .put("instructor", s.instructor)
                    .put("room", s.room)
                    .put("credits", s.credits)
                    .put("colorHex", colorToHex(s.color))
                    .put("attended", s.attended)
                    .put("total", s.total)
                    .put("cancelledCount", s.cancelledCount)
                    .put("targetPct", s.targetPct)
            )
        }
        return arr
    }

    private fun decodeSubjectsArray(arr: JSONArray): List<SubjectItem> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                SubjectItem(
                    id = o.getString("id"),
                    code = o.getString("code"),
                    name = o.getString("name"),
                    instructor = o.optString("instructor", ""),
                    room = o.optString("room", ""),
                    credits = o.optDouble("credits", 3.0),
                    color = hexToColor(o.optString("colorHex", "#2563EB")),
                    attended = o.optInt("attended", 0),
                    total = o.optInt("total", 0),
                    cancelledCount = o.optInt("cancelledCount", 0),
                    targetPct = o.optInt("targetPct", 75),
                )
            )
        }
    }

    private fun encodePeriods(list: List<ClassPeriodItem>): JSONArray {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("subjectId", p.subjectId)
                    .put("dayOfWeek", p.dayOfWeek)
                    .put("startTime", p.startTime)
                    .put("endTime", p.endTime)
                    .put("room", p.room)
                    .put("periodType", p.periodType)
                    .put("facultyOverride", p.facultyOverride)
            )
        }
        return arr
    }

    private fun decodePeriodsArray(arr: JSONArray): List<ClassPeriodItem> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                ClassPeriodItem(
                    id = o.getString("id"),
                    subjectId = o.getString("subjectId"),
                    dayOfWeek = o.optInt("dayOfWeek", 1).coerceIn(1, 6),
                    startTime = o.optString("startTime", "09:00"),
                    endTime = o.optString("endTime", "09:55"),
                    room = o.optString("room", ""),
                    periodType = o.optString("periodType", "Lecture"),
                    facultyOverride = o.optString("facultyOverride", ""),
                )
            )
        }
    }
}

package com.example.ui

import android.app.Application
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AssignmentItem
import com.example.data.AssignmentStatus
import com.example.data.AuthScreenMode
import com.example.data.ClassPeriodItem
import com.example.data.DailyAttendanceStatus
import com.example.data.DailyClassLog
import com.example.data.DemoSeedData
import com.example.data.ExamItem
import com.example.data.ExtractedPeriodDraft
import com.example.data.GeminiTimetableExtractor
import com.example.data.LabExperimentItem
import com.example.data.LocalPreferencesRepository
import com.example.data.NavDestination
import com.example.data.NotificationPrefState
import com.example.data.SharedTimetableBundle
import com.example.data.SubjectItem
import com.example.data.SupabaseAuthClient
import com.example.data.SupabaseAuthResult
import com.example.data.SupabaseSession
import com.example.data.SupabaseTimetableRepository
import com.example.data.TaskPriority
import com.example.data.TimetableExtractionState
import com.example.data.UploadedTimetableFile
import com.example.data.UserProfile
import com.example.data.VaultFileItem
import com.example.data.currentWeekdayMonToSat
import com.example.data.todayDateKey
import com.example.ui.theme.SubjectAmber
import com.example.ui.theme.SubjectCobalt
import com.example.ui.theme.SubjectEmerald
import com.example.ui.theme.SubjectIndigo
import com.example.ui.theme.SubjectRose
import com.example.ui.theme.SubjectTeal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "ClassTrackVM"

private val SubjectPalette = listOf(
    SubjectCobalt,
    SubjectEmerald,
    SubjectIndigo,
    SubjectTeal,
    SubjectAmber,
    SubjectRose,
)

data class PendingTimetableReplace(
    val sourceLabel: String,
    val newSubjects: List<SubjectItem>,
    val newPeriods: List<ClassPeriodItem>,
)

data class ClassTrackUiState(
    val isHydrated: Boolean = false,
    val isDarkMode: Boolean = false,
    val isSidebarCollapsed: Boolean = false,
    val isSupabaseConfigured: Boolean = false,
    val supabaseStatusLabel: String = "Supabase Keys Not Configured",
    val effectiveSupabaseUrl: String = "",
    val hasCustomSupabaseConfig: Boolean = false,
    val isDemoMode: Boolean = false,
    val supabaseSession: SupabaseSession? = null,
    val authMode: AuthScreenMode = AuthScreenMode.LOGIN,
    val isAuthLoading: Boolean = false,
    val authError: String? = null,
    val authSuccessMessage: String? = null,
    val currentDestination: NavDestination = NavDestination.DASHBOARD,
    val profile: UserProfile = DemoSeedData.demoProfile,
    val targetAttendancePct: Int = 75,
    val subjects: List<SubjectItem> = DemoSeedData.subjects,
    val timetable: List<ClassPeriodItem> = DemoSeedData.timetable,
    val todayDateKey: String = todayDateKey(),
    val todayDayOfWeek: Int = currentWeekdayMonToSat(),
    val todayLogs: List<DailyClassLog> = emptyList(),
    val assignments: List<AssignmentItem> = DemoSeedData.assignments,
    val exams: List<ExamItem> = DemoSeedData.exams,
    val labs: List<LabExperimentItem> = DemoSeedData.labExperiments,
    val vaultFiles: List<VaultFileItem> = DemoSeedData.vaultFiles,
    val selectedDayOfWeek: Int = currentWeekdayMonToSat(),
    val notificationPrefs: NotificationPrefState = NotificationPrefState(),
    val statusToastMessage: String? = null,
    // Step 2: AI Upload & Batch Sharing
    val uploadedFile: UploadedTimetableFile? = null,
    val extractionState: TimetableExtractionState = TimetableExtractionState.Idle,
    val pendingReplace: PendingTimetableReplace? = null,
    val sharedBundles: List<SharedTimetableBundle> = DemoSeedData.presetSharedTimetables,
    val activeShareCode: String? = null,
    val isSharingBusy: Boolean = false,
    val shareError: String? = null,
    val isFirebaseAiReady: Boolean = false,
    val firebaseProjectId: String = "",
) {
    val isAuthenticated: Boolean
        get() = isDemoMode || supabaseSession != null

    /** Effective subjects computed from base counts + today's DailyClassLog deltas (Cancelled excluded from total). */
    val effectiveSubjects: List<SubjectItem>
        get() {
            val deltasBySubject = mutableMapOf<String, Triple<Int, Int, Int>>() // attended, total, cancelled
            todayLogs.forEach { log ->
                val cur = deltasBySubject[log.subjectId] ?: Triple(0, 0, 0)
                val updated = when (log.attendance) {
                    DailyAttendanceStatus.ATTENDED,
                    DailyAttendanceStatus.EXTRA_PROXY -> Triple(cur.first + 1, cur.second + 1, cur.third)
                    DailyAttendanceStatus.ABSENT -> Triple(cur.first, cur.second + 1, cur.third)
                    DailyAttendanceStatus.CANCELLED -> Triple(cur.first, cur.second, cur.third + 1)
                    DailyAttendanceStatus.UNMARKED -> cur
                }
                deltasBySubject[log.subjectId] = updated
            }
            return subjects.map { s ->
                val d = deltasBySubject[s.id] ?: Triple(0, 0, 0)
                s.copy(
                    attended = (s.attended + d.first).coerceAtLeast(0),
                    total = (s.total + d.second).coerceAtLeast(0),
                    cancelledCount = (s.cancelledCount + d.third).coerceAtLeast(0),
                    targetPct = targetAttendancePct,
                )
            }
        }

    val overallAttendancePct: Int
        get() {
            val eff = effectiveSubjects
            val total = eff.sumOf { it.total }
            if (total == 0) return 100
            val attended = eff.sumOf { it.attended }
            return ((attended.toFloat() / total.toFloat()) * 100f).toInt()
        }

    val activeClassesTodayCount: Int
        get() = todayLogs.count { it.attendance != DailyAttendanceStatus.CANCELLED }

    val atRiskSubjectsCount: Int
        get() = effectiveSubjects.count { it.percentage < targetAttendancePct }

    val pendingAssignmentsCount: Int
        get() = assignments.count { !it.isCompleted }

    val pendingLabRecordsCount: Int
        get() = labs.count { !it.isFullySigned }

    val signedLabsCount: Int
        get() = labs.count { it.isFullySigned }

    val nextUpcomingExam: ExamItem?
        get() = exams.filter { it.daysRemaining >= 0 }.minByOrNull { it.daysRemaining }
}

class ClassTrackViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsRepo = LocalPreferencesRepository(application.applicationContext)
    private var supabaseAuth = SupabaseAuthClient()
    private var supabaseTimetable = SupabaseTimetableRepository()
    private val geminiExtractor = GeminiTimetableExtractor()

    private val _uiState = MutableStateFlow(
        ClassTrackUiState(
            isSupabaseConfigured = supabaseAuth.isConfigured,
            supabaseStatusLabel = supabaseAuth.configStatusLabel,
            effectiveSupabaseUrl = com.example.BuildConfig.SUPABASE_URL.trim().trimEnd('/'),
            isFirebaseAiReady = GeminiTimetableExtractor.isFirebaseReady(application.applicationContext),
            firebaseProjectId = GeminiTimetableExtractor.currentFirebaseProjectId(application.applicationContext),
        )
    )
    val uiState: StateFlow<ClassTrackUiState> = _uiState.asStateFlow()

    private var savedSubjects: List<SubjectItem> = DemoSeedData.subjects
    private var savedPeriods: List<ClassPeriodItem> = DemoSeedData.timetable
    private var savedDailyLogs: List<DailyClassLog> = emptyList()
    private var savedAssignments: List<AssignmentItem> = DemoSeedData.assignments
    private var savedExams: List<ExamItem> = DemoSeedData.exams
    private var savedLabs: List<LabExperimentItem> = DemoSeedData.labExperiments
    private var currentUserBundles: List<SharedTimetableBundle> = emptyList()

    init {
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                val dateKey = todayDateKey()
                val weekday = currentWeekdayMonToSat()

                savedSubjects = prefsRepo.decodeSubjects(prefs.subjectsJson) ?: DemoSeedData.subjects
                savedPeriods = prefsRepo.decodePeriods(prefs.timetableJson) ?: DemoSeedData.timetable
                savedDailyLogs = prefsRepo.decodeDailyLogs(prefs.dailyLogsJson)
                savedAssignments = prefsRepo.decodeAssignments(prefs.assignmentsJson) ?: DemoSeedData.assignments
                savedExams = prefsRepo.decodeExams(prefs.examsJson) ?: DemoSeedData.exams
                savedLabs = prefsRepo.decodeLabs(prefs.labsJson) ?: DemoSeedData.labExperiments
                currentUserBundles = prefsRepo.decodeSharedBundles(prefs.sharedBundlesJson)

                val mergedBundles = (currentUserBundles + DemoSeedData.presetSharedTimetables)
                    .distinctBy { it.shareCode.uppercase() }

                val todayMergedLogs = buildTodayLogs(dateKey, weekday, savedPeriods, savedSubjects, savedDailyLogs)

                val activeProfile = if (prefs.supabaseSession != null) {
                    DemoSeedData.demoProfile.copy(
                        userId = prefs.supabaseSession.userId,
                        fullName = prefs.supabaseSession.fullName.ifBlank { "Student" },
                        email = prefs.supabaseSession.email,
                        targetAttendancePct = prefs.targetAttendancePct,
                        isDemoMode = false,
                    )
                } else {
                    DemoSeedData.demoProfile.copy(targetAttendancePct = prefs.targetAttendancePct)
                }

                val resolvedUrl = prefs.customSupabaseUrl.trim().trimEnd('/')
                    .ifBlank { com.example.BuildConfig.SUPABASE_URL.trim().trimEnd('/') }
                val resolvedKey = prefs.customSupabaseAnonKey.trim()
                    .ifBlank { com.example.BuildConfig.SUPABASE_ANON_KEY.trim() }
                supabaseAuth = SupabaseAuthClient(baseUrl = resolvedUrl, anonKey = resolvedKey)
                supabaseTimetable = SupabaseTimetableRepository(baseUrl = resolvedUrl, anonKey = resolvedKey)

                val ctx = getApplication<Application>().applicationContext
                if (!GeminiTimetableExtractor.isFirebaseReady(ctx) && prefs.customGoogleServicesJson.isNotBlank()) {
                    GeminiTimetableExtractor.initializeFromGoogleServicesJson(ctx, prefs.customGoogleServicesJson)
                }
                val firebaseReady = GeminiTimetableExtractor.isFirebaseReady(ctx)
                val firebaseProj = GeminiTimetableExtractor.currentFirebaseProjectId(ctx)

                val validSubjectCodes = savedSubjects.map { it.code.trim().uppercase() }.toSet()
                _uiState.update { state ->
                    state.copy(
                        isHydrated = true,
                        isDarkMode = prefs.isDarkMode,
                        isSidebarCollapsed = prefs.isSidebarCollapsed,
                        isSupabaseConfigured = supabaseAuth.isConfigured,
                        supabaseStatusLabel = supabaseAuth.configStatusLabel,
                        effectiveSupabaseUrl = resolvedUrl,
                        hasCustomSupabaseConfig = prefs.customSupabaseUrl.isNotBlank() || prefs.customSupabaseAnonKey.isNotBlank(),
                        isDemoMode = prefs.isDemoMode,
                        supabaseSession = prefs.supabaseSession,
                        profile = activeProfile,
                        targetAttendancePct = prefs.targetAttendancePct,
                        subjects = savedSubjects,
                        timetable = savedPeriods,
                        todayDateKey = dateKey,
                        todayDayOfWeek = weekday,
                        todayLogs = todayMergedLogs,
                        assignments = savedAssignments,
                        exams = savedExams,
                        labs = savedLabs,
                        vaultFiles = DemoSeedData.vaultFiles.filter { f -> f.subjectCode.trim().uppercase() in validSubjectCodes },
                        notificationPrefs = prefs.notificationPrefs,
                        sharedBundles = mergedBundles,
                        activeShareCode = prefs.activeShareCode,
                        isFirebaseAiReady = firebaseReady,
                        firebaseProjectId = firebaseProj,
                    )
                }
            }
        }
    }

    /** Auto-loads today's scheduled classes from master weekly timetable + preserves saved toggles & extra/proxy classes. */
    private fun buildTodayLogs(
        dateKey: String,
        weekday: Int,
        periods: List<ClassPeriodItem>,
        subjects: List<SubjectItem>,
        allLogs: List<DailyClassLog>,
    ): List<DailyClassLog> {
        val validSubjectIds = subjects.map { it.id }.toSet()
        val existingToday = allLogs.filter { it.dateKey == dateKey && it.subjectId in validSubjectIds }
        val existingByPeriodId = existingToday.filter { it.periodId != null }.associateBy { it.periodId!! }

        val scheduledForToday = periods
            .filter { it.dayOfWeek == weekday && it.subjectId in validSubjectIds }
            .map { p ->
                existingByPeriodId[p.id] ?: DailyClassLog(
                    id = "log_${dateKey}_${p.id}",
                    periodId = p.id,
                    subjectId = p.subjectId,
                    dateKey = dateKey,
                    startTime = p.startTime,
                    endTime = p.endTime,
                    room = p.room,
                    periodType = p.periodType,
                    isExtraProxy = false,
                )
            }

        val extrasForToday = existingToday.filter { it.isExtraProxy }
        return (scheduledForToday + extrasForToday).sortedBy { it.startTime }
    }

    // -------------------------------------------------------------------------
    // Shell & Auth Actions
    // -------------------------------------------------------------------------
    fun toggleDarkMode() {
        val next = !_uiState.value.isDarkMode
        viewModelScope.launch { prefsRepo.setDarkMode(next) }
    }

    fun toggleSidebarCollapsed() {
        val next = !_uiState.value.isSidebarCollapsed
        viewModelScope.launch { prefsRepo.setSidebarCollapsed(next) }
    }

    fun navigateTo(destination: NavDestination) {
        _uiState.update { it.copy(currentDestination = destination) }
    }

    fun selectDay(dayOfWeek: Int) {
        _uiState.update { it.copy(selectedDayOfWeek = dayOfWeek.coerceIn(1, 6)) }
    }

    fun setTargetAttendancePct(pct: Int) {
        viewModelScope.launch { prefsRepo.setTargetAttendancePct(pct) }
    }

    fun switchAuthMode(mode: AuthScreenMode) {
        _uiState.update { it.copy(authMode = mode, authError = null, authSuccessMessage = null) }
    }

    fun saveCustomSupabaseConfig(rawUrl: String, rawKey: String) {
        val cleanUrl = rawUrl.trim()
            .replace(Regex("^(NEXT_PUBLIC_)?SUPABASE_URL="), "")
            .trim()
            .trimEnd('/')
        val cleanKey = rawKey.trim()
            .replace(Regex("^(NEXT_PUBLIC_)?SUPABASE_(ANON|PUBLISHABLE)_KEY="), "")
            .trim()
        if (!cleanUrl.startsWith("https://")) {
            _uiState.update { it.copy(authError = "Supabase URL must start with https://") }
            return
        }
        if (cleanKey.length <= 10 || cleanKey.contains("YOUR_SUPABASE")) {
            _uiState.update { it.copy(authError = "Please paste your full Supabase publishable / anon key.") }
            return
        }
        viewModelScope.launch {
            prefsRepo.saveCustomSupabaseConfig(cleanUrl, cleanKey)
            _uiState.update {
                it.copy(
                    authError = null,
                    authSuccessMessage = "Supabase connected on this device! You can sign in or create an account now.",
                )
            }
        }
    }

    fun clearCustomSupabaseConfig() {
        viewModelScope.launch {
            prefsRepo.clearCustomSupabaseConfig()
            _uiState.update { it.copy(authError = null, authSuccessMessage = "Cleared on-device Supabase override.") }
        }
    }

    fun enterDemoMode() {
        viewModelScope.launch {
            prefsRepo.setDemoMode(true)
            _uiState.update {
                it.copy(
                    authError = null,
                    authSuccessMessage = null,
                    currentDestination = NavDestination.DASHBOARD,
                    statusToastMessage = "Demo/Local Mode enabled. Changes save on this device.",
                )
            }
        }
    }

    fun signIn(email: String, password: String) {
        if (!email.contains("@") || email.isBlank()) {
            _uiState.update { it.copy(authError = "Please enter a valid college email address.") }
            return
        }
        if (password.length < 6) {
            _uiState.update { it.copy(authError = "Password must be at least 6 characters.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true, authError = null, authSuccessMessage = null) }
            when (val result = supabaseAuth.signIn(email, password)) {
                is SupabaseAuthResult.Success -> {
                    prefsRepo.saveSupabaseSession(result.data)
                    _uiState.update { it.copy(isAuthLoading = false, currentDestination = NavDestination.DASHBOARD) }
                }
                is SupabaseAuthResult.Error -> {
                    _uiState.update { it.copy(isAuthLoading = false, authError = result.message) }
                }
            }
        }
    }

    fun signUp(fullName: String, email: String, password: String) {
        if (fullName.isBlank()) {
            _uiState.update { it.copy(authError = "Please enter your full name.") }
            return
        }
        if (!email.contains("@") || email.isBlank()) {
            _uiState.update { it.copy(authError = "Please enter a valid college email address.") }
            return
        }
        if (password.length < 6) {
            _uiState.update { it.copy(authError = "Password must be at least 6 characters.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true, authError = null, authSuccessMessage = null) }
            when (val result = supabaseAuth.signUp(fullName, email, password)) {
                is SupabaseAuthResult.Success -> {
                    prefsRepo.saveSupabaseSession(result.data)
                    _uiState.update { it.copy(isAuthLoading = false, currentDestination = NavDestination.DASHBOARD) }
                }
                is SupabaseAuthResult.Error -> {
                    _uiState.update { it.copy(isAuthLoading = false, authError = result.message) }
                }
            }
        }
    }

    fun resetPassword(email: String) {
        if (!email.contains("@") || email.isBlank()) {
            _uiState.update { it.copy(authError = "Please enter a valid college email address.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true, authError = null, authSuccessMessage = null) }
            when (val result = supabaseAuth.sendPasswordReset(email)) {
                is SupabaseAuthResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            authSuccessMessage = "Reset link sent to $email. Check your inbox.",
                        )
                    }
                }
                is SupabaseAuthResult.Error -> {
                    _uiState.update { it.copy(isAuthLoading = false, authError = result.message) }
                }
            }
        }
    }

    fun signOut() {
        val token = _uiState.value.supabaseSession?.accessToken
        viewModelScope.launch {
            supabaseAuth.signOut(token)
            prefsRepo.clearAuthState()
            _uiState.update {
                it.copy(
                    authMode = AuthScreenMode.LOGIN,
                    authError = null,
                    authSuccessMessage = null,
                    currentDestination = NavDestination.DASHBOARD,
                )
            }
        }
    }

    // -------------------------------------------------------------------------
    // Daily Class Tracker Actions (Step 3)
    // -------------------------------------------------------------------------
    fun updateDailyAttendance(log: DailyClassLog, status: DailyAttendanceStatus) {
        val nextStatus = if (log.attendance == status) DailyAttendanceStatus.UNMARKED else status
        upsertDailyLog(log.copy(attendance = nextStatus)) {
            val subjectCode = savedSubjects.find { it.id == log.subjectId }?.code ?: "Class"
            "$subjectCode: ${nextStatus.label}"
        }
    }

    fun toggleDailyNotes(log: DailyClassLog) {
        upsertDailyLog(log.copy(notesCompleted = !log.notesCompleted)) {
            if (!log.notesCompleted) "Notes marked Completed" else "Notes marked Pending"
        }
    }

    fun toggleDailyAssignment(log: DailyClassLog) {
        upsertDailyLog(log.copy(assignmentGiven = !log.assignmentGiven)) {
            if (!log.assignmentGiven) "Assignment logged as Given" else "Assignment cleared"
        }
    }

    fun toggleDailyClasswork(log: DailyClassLog) {
        upsertDailyLog(log.copy(classworkDone = !log.classworkDone)) {
            if (!log.classworkDone) "Classwork marked Done" else "Classwork marked Pending"
        }
    }

    fun addExtraProxyClassForToday(
        subjectId: String,
        startTime: String,
        endTime: String,
        room: String,
        periodType: String,
    ) {
        val dateKey = todayDateKey()
        val extra = DailyClassLog(
            id = "extra_${UUID.randomUUID().toString().take(8)}",
            periodId = null,
            subjectId = subjectId,
            dateKey = dateKey,
            startTime = startTime.trim().ifBlank { "16:15" },
            endTime = endTime.trim().ifBlank { "17:10" },
            room = room.trim().ifBlank { "TBA" },
            periodType = periodType,
            isExtraProxy = true,
            attendance = DailyAttendanceStatus.EXTRA_PROXY,
        )
        val nextLogs = savedDailyLogs + extra
        viewModelScope.launch {
            prefsRepo.saveDailyLogs(nextLogs)
            _uiState.update { it.copy(statusToastMessage = "Added Extra/Proxy class for today only") }
        }
    }

    fun removeExtraProxyClass(logId: String) {
        val nextLogs = savedDailyLogs.filterNot { it.id == logId }
        viewModelScope.launch {
            prefsRepo.saveDailyLogs(nextLogs)
            _uiState.update { it.copy(statusToastMessage = "Removed Extra/Proxy class") }
        }
    }

    private fun upsertDailyLog(updated: DailyClassLog, toastProvider: () -> String) {
        val next = savedDailyLogs.toMutableList()
        val idx = next.indexOfFirst { it.id == updated.id }
        if (idx >= 0) next[idx] = updated else next.add(updated)
        viewModelScope.launch {
            prefsRepo.saveDailyLogs(next)
            _uiState.update { it.copy(statusToastMessage = toastProvider()) }
        }
    }

    // -------------------------------------------------------------------------
    // Direct Subject Attendance Actions (Calculator & Timetable)
    // -------------------------------------------------------------------------
    fun logSubjectAttendance(subjectId: String, status: DailyAttendanceStatus) {
        val next = savedSubjects.map { s ->
            if (s.id != subjectId) s
            else when (status) {
                DailyAttendanceStatus.ATTENDED,
                DailyAttendanceStatus.EXTRA_PROXY -> s.copy(attended = s.attended + 1, total = s.total + 1)
                DailyAttendanceStatus.ABSENT -> s.copy(total = s.total + 1)
                DailyAttendanceStatus.CANCELLED -> s.copy(cancelledCount = s.cancelledCount + 1)
                DailyAttendanceStatus.UNMARKED -> s
            }
        }
        val code = savedSubjects.find { it.id == subjectId }?.code ?: "Subject"
        viewModelScope.launch {
            prefsRepo.saveSubjectsAndTimetable(next, savedPeriods)
            _uiState.update { it.copy(statusToastMessage = "$code logged ${status.label}") }
        }
    }

    // -------------------------------------------------------------------------
    // Subject & Class Period CRUD (Step 2)
    // -------------------------------------------------------------------------
    fun saveSubject(
        existingId: String?,
        code: String,
        name: String,
        instructor: String,
        room: String,
        credits: Double,
        color: Color,
    ) {
        val cleanCode = code.trim().uppercase()
        val cleanName = name.trim()
        if (cleanCode.isBlank() || cleanName.isBlank()) return

        val current = savedSubjects.toMutableList()
        val idx = if (existingId != null) current.indexOfFirst { it.id == existingId } else -1
        if (idx >= 0) {
            current[idx] = current[idx].copy(
                code = cleanCode,
                name = cleanName,
                instructor = instructor.trim(),
                room = room.trim(),
                credits = credits,
                color = color,
            )
        } else {
            current.add(
                SubjectItem(
                    id = "sub_${UUID.randomUUID().toString().take(8)}",
                    code = cleanCode,
                    name = cleanName,
                    instructor = instructor.trim(),
                    room = room.trim(),
                    credits = credits,
                    color = color,
                    attended = 0,
                    total = 0,
                )
            )
        }
        viewModelScope.launch {
            prefsRepo.saveSubjectsAndTimetable(current, savedPeriods)
            _uiState.update {
                it.copy(statusToastMessage = if (idx >= 0) "Updated $cleanCode" else "Added subject $cleanCode")
            }
        }
    }

    fun deleteSubject(subjectId: String) {
        val subject = savedSubjects.find { it.id == subjectId } ?: return
        val nextSubjects = savedSubjects.filterNot { it.id == subjectId }
        val nextPeriods = savedPeriods.filterNot { it.subjectId == subjectId }
        viewModelScope.launch {
            prefsRepo.saveSubjectsAndTimetable(nextSubjects, nextPeriods)
            _uiState.update { it.copy(statusToastMessage = "Deleted ${subject.code} and its classes") }
        }
    }

    fun savePeriod(
        existingId: String?,
        subjectId: String,
        dayOfWeek: Int,
        startTime: String,
        endTime: String,
        room: String,
        periodType: String,
        facultyOverride: String = "",
    ) {
        val next = savedPeriods.toMutableList()
        val idx = if (existingId != null) next.indexOfFirst { it.id == existingId } else -1
        val item = ClassPeriodItem(
            id = existingId ?: "p_${UUID.randomUUID().toString().take(8)}",
            subjectId = subjectId,
            dayOfWeek = dayOfWeek.coerceIn(1, 6),
            startTime = startTime.trim(),
            endTime = endTime.trim(),
            room = room.trim(),
            periodType = periodType,
            facultyOverride = facultyOverride.trim(),
        )
        if (idx >= 0) next[idx] = item else next.add(item)
        val sorted = next.sortedWith(compareBy({ it.dayOfWeek }, { it.startTime }))
        viewModelScope.launch {
            prefsRepo.saveSubjectsAndTimetable(savedSubjects, sorted)
            _uiState.update {
                it.copy(
                    selectedDayOfWeek = dayOfWeek.coerceIn(1, 6),
                    statusToastMessage = if (idx >= 0) "Updated class period" else "Added class period",
                )
            }
        }
    }

    fun deletePeriod(periodId: String) {
        val next = savedPeriods.filterNot { it.id == periodId }
        viewModelScope.launch {
            prefsRepo.saveSubjectsAndTimetable(savedSubjects, next)
            _uiState.update { it.copy(statusToastMessage = "Class period deleted") }
        }
    }

    // -------------------------------------------------------------------------
    // Assignments Full CRUD (Step 3)
    // -------------------------------------------------------------------------
    fun saveAssignment(
        existingId: String?,
        subjectCode: String,
        facultyName: String,
        title: String,
        description: String,
        dueDateIso: String,
        priority: TaskPriority,
        status: AssignmentStatus,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return
        val next = savedAssignments.toMutableList()
        val idx = if (existingId != null) next.indexOfFirst { it.id == existingId } else -1
        val item = AssignmentItem(
            id = existingId ?: "asgn_${UUID.randomUUID().toString().take(8)}",
            subjectCode = subjectCode.trim().uppercase().ifBlank { "ECA" },
            facultyName = facultyName.trim(),
            title = cleanTitle,
            description = description.trim(),
            dueDateIso = dueDateIso.trim().ifBlank { todayDateKey() },
            priority = priority,
            status = status,
        )
        if (idx >= 0) next[idx] = item else next.add(0, item)
        viewModelScope.launch {
            prefsRepo.saveAssignments(next)
            _uiState.update {
                it.copy(statusToastMessage = if (idx >= 0) "Updated assignment" else "Added \"$cleanTitle\"")
            }
        }
    }

    fun toggleAssignmentCompleted(assignmentId: String) {
        val next = savedAssignments.map { a ->
            if (a.id == assignmentId) {
                a.copy(status = if (a.isCompleted) AssignmentStatus.PENDING else AssignmentStatus.COMPLETED)
            } else a
        }
        viewModelScope.launch { prefsRepo.saveAssignments(next) }
    }

    fun deleteAssignment(assignmentId: String) {
        val next = savedAssignments.filterNot { it.id == assignmentId }
        viewModelScope.launch {
            prefsRepo.saveAssignments(next)
            _uiState.update { it.copy(statusToastMessage = "Assignment deleted") }
        }
    }

    // -------------------------------------------------------------------------
    // CIA / Exam Tracker Full CRUD (Step 3)
    // -------------------------------------------------------------------------
    fun saveExam(
        existingId: String?,
        subjectCode: String,
        title: String,
        examType: String,
        examDateIso: String,
        room: String,
        maxMarks: Double,
        obtainedMarks: Double?,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return
        val next = savedExams.toMutableList()
        val idx = if (existingId != null) next.indexOfFirst { it.id == existingId } else -1
        val item = ExamItem(
            id = existingId ?: "exam_${UUID.randomUUID().toString().take(8)}",
            subjectCode = subjectCode.trim().uppercase().ifBlank { "ECA" },
            title = cleanTitle,
            examType = examType.ifBlank { "CIA-1" },
            examDateIso = examDateIso.trim().ifBlank { todayDateKey() },
            room = room.trim(),
            maxMarks = maxMarks.coerceAtLeast(1.0),
            obtainedMarks = obtainedMarks?.coerceIn(0.0, maxMarks.coerceAtLeast(1.0)),
        )
        if (idx >= 0) next[idx] = item else next.add(item)
        val sorted = next.sortedBy { it.examDateIso }
        viewModelScope.launch {
            prefsRepo.saveExams(sorted)
            _uiState.update {
                it.copy(statusToastMessage = if (idx >= 0) "Updated exam" else "Added \"$cleanTitle\"")
            }
        }
    }

    fun deleteExam(examId: String) {
        val next = savedExams.filterNot { it.id == examId }
        viewModelScope.launch {
            prefsRepo.saveExams(next)
            _uiState.update { it.copy(statusToastMessage = "Exam removed") }
        }
    }

    // -------------------------------------------------------------------------
    // 4-Stage Lab Record & Practical Pipeline (Step 3)
    // -------------------------------------------------------------------------
    fun toggleLabStage(labId: String, stageIndex: Int) {
        val next = savedLabs.map { l ->
            if (l.id != labId) l
            else when (stageIndex) {
                1 -> {
                    val v = !l.performed
                    if (!v) l.copy(performed = false, recordWritten = false, submitted = false, facultySigned = false)
                    else l.copy(performed = true)
                }
                2 -> {
                    val v = !l.recordWritten
                    if (v) l.copy(performed = true, recordWritten = true)
                    else l.copy(recordWritten = false, submitted = false, facultySigned = false)
                }
                3 -> {
                    val v = !l.submitted
                    if (v) l.copy(performed = true, recordWritten = true, submitted = true)
                    else l.copy(submitted = false, facultySigned = false)
                }
                4 -> {
                    val v = !l.facultySigned
                    if (v) l.copy(performed = true, recordWritten = true, submitted = true, facultySigned = true)
                    else l.copy(facultySigned = false)
                }
                else -> l
            }
        }
        viewModelScope.launch { prefsRepo.saveLabs(next) }
    }

    fun saveLabExperiment(
        existingId: String?,
        subjectCode: String,
        subjectName: String,
        number: Int,
        title: String,
        dateIso: String,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return
        val next = savedLabs.toMutableList()
        val idx = if (existingId != null) next.indexOfFirst { it.id == existingId } else -1
        val item = if (idx >= 0) {
            next[idx].copy(
                subjectCode = subjectCode.trim().uppercase(),
                subjectName = subjectName.trim(),
                number = number.coerceAtLeast(1),
                title = cleanTitle,
                dateIso = dateIso.trim(),
            )
        } else {
            LabExperimentItem(
                id = "lab_${UUID.randomUUID().toString().take(8)}",
                subjectCode = subjectCode.trim().uppercase().ifBlank { "CS-L" },
                subjectName = subjectName.trim().ifBlank { "Lab Course" },
                number = number.coerceAtLeast(1),
                title = cleanTitle,
                dateIso = dateIso.trim().ifBlank { todayDateKey() },
            )
        }
        if (idx >= 0) next[idx] = item else next.add(item)
        val sorted = next.sortedWith(compareBy({ it.subjectCode }, { it.number }))
        viewModelScope.launch {
            prefsRepo.saveLabs(sorted)
            _uiState.update { it.copy(statusToastMessage = if (idx >= 0) "Updated experiment" else "Added Exp #$number") }
        }
    }

    fun deleteLabExperiment(labId: String) {
        val next = savedLabs.filterNot { it.id == labId }
        viewModelScope.launch {
            prefsRepo.saveLabs(next)
            _uiState.update { it.copy(statusToastMessage = "Experiment deleted") }
        }
    }

    // -------------------------------------------------------------------------
    // Smart Multimodal Timetable Upload (Gemini Structured JSON)
    // -------------------------------------------------------------------------
    fun onTimetableFileSelected(file: UploadedTimetableFile) {
        _uiState.update { it.copy(uploadedFile = file, extractionState = TimetableExtractionState.Idle) }
    }

    fun clearUploadedFile() {
        _uiState.update { it.copy(uploadedFile = null, extractionState = TimetableExtractionState.Idle) }
    }

    fun importGoogleServicesJson(uri: android.net.Uri) {
        viewModelScope.launch {
            val ctx = getApplication<Application>().applicationContext
            val raw = runCatching {
                ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.getOrDefault("")
            if (raw.isBlank()) {
                _uiState.update {
                    it.copy(statusToastMessage = "Could not read google-services.json. Try selecting it again.")
                }
                return@launch
            }
            val result = GeminiTimetableExtractor.initializeFromGoogleServicesJson(ctx, raw)
            result.onSuccess { projectId ->
                prefsRepo.saveCustomGoogleServicesJson(raw)
                _uiState.update {
                    it.copy(
                        isFirebaseAiReady = true,
                        firebaseProjectId = projectId,
                        extractionState = TimetableExtractionState.Idle,
                        statusToastMessage = "Firebase AI connected ($projectId)! Ready to extract.",
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        statusToastMessage = err.localizedMessage ?: "Invalid google-services.json file.",
                    )
                }
            }
        }
    }

    fun analyzeUploadedTimetable() {
        val file = _uiState.value.uploadedFile ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    extractionState = TimetableExtractionState.Analyzing(
                        "Scanning ${if (file.isPdf) "PDF" else "image"} with Gemini Vision..."
                    )
                )
            }
            try {
                val result = geminiExtractor.extractTimetable(getApplication(), file)
                _uiState.update {
                    it.copy(
                        extractionState = TimetableExtractionState.PreviewReady(
                            drafts = result.drafts,
                            summaryNote = result.summaryNote,
                            modelUsed = result.modelUsed,
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Timetable extraction timed out", e)
                _uiState.update {
                    it.copy(
                        extractionState = TimetableExtractionState.Error(
                            "Extraction timed out. Your file stays visible below — try again or add periods manually."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Timetable extraction failed", e)
                _uiState.update {
                    it.copy(
                        extractionState = TimetableExtractionState.Error(
                            e.localizedMessage
                                ?: "Extraction failed. Keep the uploaded timetable open alongside the manual editor."
                        )
                    )
                }
            }
        }
    }

    fun updateDraftPeriod(updated: ExtractedPeriodDraft) {
        _uiState.update { state ->
            val current = state.extractionState
            if (current is TimetableExtractionState.PreviewReady) {
                state.copy(
                    extractionState = current.copy(
                        drafts = current.drafts.map { if (it.id == updated.id) updated else it }
                    )
                )
            } else state
        }
    }

    fun removeDraftPeriod(draftId: String) {
        _uiState.update { state ->
            val current = state.extractionState
            if (current is TimetableExtractionState.PreviewReady) {
                state.copy(
                    extractionState = current.copy(
                        drafts = current.drafts.filterNot { it.id == draftId }
                    )
                )
            } else state
        }
    }

    fun duplicateDraftPeriod(draftId: String) {
        _uiState.update { state ->
            val current = state.extractionState
            if (current is TimetableExtractionState.PreviewReady) {
                val source = current.drafts.find { it.id == draftId } ?: return@update state
                val copy = source.copy(
                    id = "draft_${UUID.randomUUID().toString().take(8)}",
                    dayOfWeek = if (source.dayOfWeek < 6) source.dayOfWeek + 1 else 1,
                )
                val idx = current.drafts.indexOfFirst { it.id == draftId }
                val updatedList = current.drafts.toMutableList().apply { add(idx + 1, copy) }
                state.copy(
                    extractionState = current.copy(drafts = updatedList),
                    statusToastMessage = "Duplicated ${source.subjectCode} to next day",
                )
            } else state
        }
    }

    fun addBlankDraftPeriod() {
        _uiState.update { state ->
            val current = state.extractionState
            val last = (current as? TimetableExtractionState.PreviewReady)?.drafts?.lastOrNull()
            val blank = ExtractedPeriodDraft(
                id = "draft_${UUID.randomUUID().toString().take(8)}",
                dayOfWeek = last?.dayOfWeek ?: state.selectedDayOfWeek,
                startTime = last?.endTime ?: "09:00",
                endTime = nextSlotEndTime(last?.endTime ?: "09:00"),
                subjectCode = "",
                subjectName = "",
                facultyName = "",
                room = last?.room.orEmpty(),
                periodType = "Lecture",
                isMergedLab = false,
            )
            if (current is TimetableExtractionState.PreviewReady) {
                state.copy(extractionState = current.copy(drafts = current.drafts + blank))
            } else {
                state.copy(
                    extractionState = TimetableExtractionState.PreviewReady(
                        drafts = listOf(blank),
                        summaryNote = "Manual timetable draft",
                        modelUsed = "manual",
                    )
                )
            }
        }
    }

    private fun nextSlotEndTime(start: String): String {
        val parts = start.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return "09:55"
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return "09:55"
        val total = (h * 60 + m + 55).coerceAtMost(23 * 60 + 55)
        return "%02d:%02d".format(total / 60, total % 60)
    }

    fun requestApplyExtractedDrafts() {
        val state = _uiState.value.extractionState
        if (state !is TimetableExtractionState.PreviewReady || state.drafts.isEmpty()) return

        val validDrafts = state.drafts.filter { it.subjectCode.isNotBlank() || it.subjectName.isNotBlank() }
        if (validDrafts.isEmpty()) {
            _uiState.update { it.copy(statusToastMessage = "Enter at least one subject code before saving.") }
            return
        }

        val groupedSubjects = mutableMapOf<String, SubjectItem>()
        validDrafts.forEach { draft ->
            val key = draft.subjectCode.trim().uppercase().ifBlank {
                draft.subjectName.trim().split(Regex("\\s+")).take(2).joinToString("") { it.take(3).uppercase() }
            }
            val existing = groupedSubjects[key]
            if (existing == null) {
                val color = SubjectPalette[groupedSubjects.size % SubjectPalette.size]
                groupedSubjects[key] = SubjectItem(
                    id = "ai_${key.lowercase().replace(Regex("[^a-z0-9]"), "")}_${UUID.randomUUID().toString().take(4)}",
                    code = key,
                    name = draft.subjectName.trim().ifBlank { key },
                    instructor = draft.facultyName.trim(),
                    room = draft.room.trim(),
                    credits = if (draft.periodType.equals("Lab", true)) 2.0 else 3.0,
                    color = color,
                    attended = 0,
                    total = 0,
                )
            } else {
                groupedSubjects[key] = existing.copy(
                    name = existing.name.takeIf { it != key && it.isNotBlank() } ?: draft.subjectName.trim().ifBlank { key },
                    instructor = existing.instructor.ifBlank { draft.facultyName.trim() },
                    room = existing.room.ifBlank { draft.room.trim() },
                )
            }
        }

        val newPeriods = validDrafts.mapNotNull { draft ->
            val key = draft.subjectCode.trim().uppercase().ifBlank {
                draft.subjectName.trim().split(Regex("\\s+")).take(2).joinToString("") { it.take(3).uppercase() }
            }
            val sub = groupedSubjects[key] ?: return@mapNotNull null
            ClassPeriodItem(
                id = "aip_${UUID.randomUUID().toString().take(8)}",
                subjectId = sub.id,
                dayOfWeek = draft.dayOfWeek.coerceIn(1, 6),
                startTime = draft.startTime,
                endTime = draft.endTime,
                room = draft.room.ifBlank { sub.room },
                periodType = draft.periodType,
                facultyOverride = draft.facultyName,
            )
        }.sortedWith(compareBy({ it.dayOfWeek }, { it.startTime }))

        val newSubjects = groupedSubjects.values.toList()
        if (savedPeriods.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    pendingReplace = PendingTimetableReplace(
                        sourceLabel = "AI Extraction (${newPeriods.size} periods)",
                        newSubjects = newSubjects,
                        newPeriods = newPeriods,
                    )
                )
            }
        } else {
            applyTimetableReplacement(newSubjects, newPeriods, "Saved extracted timetable!")
        }
    }

    fun confirmPendingReplace() {
        val pending = _uiState.value.pendingReplace ?: return
        applyTimetableReplacement(
            pending.newSubjects,
            pending.newPeriods,
            "Replaced timetable with ${pending.newPeriods.size} classes!",
        )
    }

    fun cancelPendingReplace() {
        _uiState.update { it.copy(pendingReplace = null) }
    }

    private fun applyTimetableReplacement(
        subjects: List<SubjectItem>,
        periods: List<ClassPeriodItem>,
        toast: String,
    ) {
        val validCodes = subjects.map { it.code.trim().uppercase() }.toSet()
        val keptAssignments = savedAssignments.filter { it.subjectCode.trim().uppercase() in validCodes }
        val keptExams = savedExams.filter { it.subjectCode.trim().uppercase() in validCodes }
        val labSubjectIds = periods.filter { it.isLab }.map { it.subjectId }.toSet()
        val labSubjects = subjects.filter {
            it.id in labSubjectIds ||
                it.code.endsWith("L", ignoreCase = true) ||
                it.name.contains("lab", ignoreCase = true)
        }
        val dateKey = todayDateKey()
        val syncedLabs = labSubjects.map { sub ->
            LabExperimentItem(
                id = "lab_${sub.code.lowercase().replace(Regex("[^a-z0-9]"), "")}_1",
                subjectCode = sub.code,
                subjectName = sub.name,
                number = 1,
                title = "${sub.name} — Exp 1 (tap to edit)",
                dateIso = dateKey,
            )
        }

        viewModelScope.launch {
            prefsRepo.saveSubjectsAndTimetable(subjects, periods)
            prefsRepo.saveDailyLogs(emptyList())
            prefsRepo.saveAssignments(keptAssignments)
            prefsRepo.saveExams(keptExams)
            prefsRepo.saveLabs(syncedLabs)
            _uiState.update {
                it.copy(
                    pendingReplace = null,
                    uploadedFile = null,
                    extractionState = TimetableExtractionState.Idle,
                    selectedDayOfWeek = periods.firstOrNull()?.dayOfWeek ?: 1,
                    vaultFiles = DemoSeedData.vaultFiles.filter { f -> f.subjectCode.trim().uppercase() in validCodes },
                    statusToastMessage = toast,
                )
            }
        }
    }

    // -------------------------------------------------------------------------
    // Batch / Section Sharing (Step 2)
    // -------------------------------------------------------------------------
    fun generateBatchShareCode(sectionPrefix: String) {
        val cleanPrefix = sectionPrefix.trim().uppercase()
            .replace(Regex("[^A-Z0-9-]"), "")
            .ifBlank { "CT-S6" }
        val suffix = UUID.randomUUID().toString().replace("-", "").take(4).uppercase()
        val code = "$cleanPrefix-$suffix"

        val bundle = SharedTimetableBundle(
            shareCode = code,
            title = "${cleanPrefix.replace("-", " ")} Timetable",
            sectionLabel = cleanPrefix,
            semesterLabel = _uiState.value.profile.semesterLabel,
            createdByName = _uiState.value.profile.fullName,
            subjects = savedSubjects,
            periods = savedPeriods,
            isOwnGenerated = true,
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSharingBusy = true, shareError = null) }
            val session = _uiState.value.supabaseSession
            val updated = listOf(bundle) + currentUserBundles.filterNot { it.shareCode == code }
            prefsRepo.saveSharedBundles(updated, code)

            when {
                session == null -> {
                    _uiState.update {
                        it.copy(
                            isSharingBusy = false,
                            shareError = "Saved on this device only. Sign in to Supabase on both devices so your phone can download $code.",
                            statusToastMessage = "Generated local code $code",
                        )
                    }
                }
                !supabaseTimetable.isConfigured -> {
                    _uiState.update {
                        it.copy(
                            isSharingBusy = false,
                            shareError = "Saved on this device only. Connect Supabase to sync $code across devices.",
                            statusToastMessage = "Generated local code $code",
                        )
                    }
                }
                else -> {
                    val syncResult = supabaseTimetable.publishShareBundle(session, bundle)
                    syncResult.onSuccess {
                        _uiState.update {
                            it.copy(
                                isSharingBusy = false,
                                shareError = null,
                                statusToastMessage = "Synced $code to cloud! Enter it on your phone.",
                            )
                        }
                    }.onFailure { err ->
                        _uiState.update {
                            it.copy(
                                isSharingBusy = false,
                                shareError = "Saved locally only — ${err.localizedMessage ?: "cloud sync failed."}",
                                statusToastMessage = "Generated local code $code",
                            )
                        }
                    }
                }
            }
        }
    }

    fun importTimetableByCode(rawCode: String) {
        val code = rawCode.trim().uppercase()
        if (code.length < 4) {
            _uiState.update { it.copy(shareError = "Enter a valid share code (e.g., EEVLSIDT-25).") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSharingBusy = true, shareError = null) }
            val localMatch = _uiState.value.sharedBundles.find { it.shareCode.equals(code, ignoreCase = true) }
            if (localMatch != null) {
                _uiState.update {
                    it.copy(
                        isSharingBusy = false,
                        shareError = null,
                        pendingReplace = PendingTimetableReplace(
                            sourceLabel = "Shared Batch ${localMatch.shareCode} (${localMatch.title})",
                            newSubjects = localMatch.subjects.map { s -> s.copy(attended = 0, total = 0, cancelledCount = 0) },
                            newPeriods = localMatch.periods,
                        ),
                    )
                }
                return@launch
            }

            val remoteResult = supabaseTimetable.fetchShareBundleResult(_uiState.value.supabaseSession, code)
            remoteResult.onSuccess { bundle ->
                if (bundle == null) {
                    _uiState.update {
                        it.copy(
                            isSharingBusy = false,
                            shareError = "No cloud timetable found for \"$code\". Make sure the code was generated while signed into Supabase.",
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isSharingBusy = false,
                            shareError = null,
                            pendingReplace = PendingTimetableReplace(
                                sourceLabel = "Shared Batch ${bundle.shareCode} (${bundle.title})",
                                newSubjects = bundle.subjects.map { s -> s.copy(attended = 0, total = 0, cancelledCount = 0) },
                                newPeriods = bundle.periods,
                            ),
                        )
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSharingBusy = false,
                        shareError = err.localizedMessage ?: "Cloud lookup failed for \"$code\".",
                    )
                }
            }
        }
    }

    fun clearShareError() {
        _uiState.update { it.copy(shareError = null) }
    }

    fun updateNotificationPrefs(updated: NotificationPrefState) {
        viewModelScope.launch { prefsRepo.saveNotificationPrefs(updated) }
    }

    fun resetDemoData() {
        viewModelScope.launch {
            prefsRepo.resetDemoData()
            _uiState.update { it.copy(statusToastMessage = "Demo academic data reset to defaults.") }
        }
    }

    fun copyToastMessage(message: String) {
        _uiState.update { it.copy(statusToastMessage = message) }
    }

    fun clearStatusToast() {
        _uiState.update { it.copy(statusToastMessage = null) }
    }
}

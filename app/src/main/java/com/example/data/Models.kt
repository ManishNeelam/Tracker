package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import java.util.Calendar
import java.util.concurrent.TimeUnit

enum class NavDestination(
    val route: String,
    val labelRes: Int,
    val shortLabelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val showInBottomBar: Boolean,
) {
    DASHBOARD(
        route = "dashboard",
        labelRes = R.string.nav_dashboard,
        shortLabelRes = R.string.nav_dashboard,
        selectedIcon = Icons.Rounded.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_dashboard",
        showInBottomBar = true,
    ),
    TIMETABLE(
        route = "timetable",
        labelRes = R.string.nav_timetable,
        shortLabelRes = R.string.nav_timetable_short,
        selectedIcon = Icons.Rounded.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_timetable",
        showInBottomBar = true,
    ),
    ATTENDANCE(
        route = "attendance",
        labelRes = R.string.nav_attendance,
        shortLabelRes = R.string.nav_attendance,
        selectedIcon = Icons.AutoMirrored.Rounded.FactCheck,
        unselectedIcon = Icons.AutoMirrored.Outlined.FactCheck,
        testTag = "nav_attendance",
        showInBottomBar = true,
    ),
    ASSESSMENTS(
        route = "assessments",
        labelRes = R.string.nav_assessments,
        shortLabelRes = R.string.nav_assessments_short,
        selectedIcon = Icons.Rounded.Assessment,
        unselectedIcon = Icons.Outlined.Assessment,
        testTag = "nav_assessments",
        showInBottomBar = true,
    ),
    LABS(
        route = "labs",
        labelRes = R.string.nav_labs,
        shortLabelRes = R.string.nav_labs,
        selectedIcon = Icons.Rounded.Science,
        unselectedIcon = Icons.Outlined.Science,
        testTag = "nav_labs",
        showInBottomBar = false,
    ),
    VAULT(
        route = "vault",
        labelRes = R.string.nav_vault,
        shortLabelRes = R.string.nav_vault,
        selectedIcon = Icons.Rounded.Description,
        unselectedIcon = Icons.Outlined.Description,
        testTag = "nav_vault",
        showInBottomBar = false,
    ),
    SETTINGS(
        route = "settings",
        labelRes = R.string.nav_settings,
        shortLabelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings",
        showInBottomBar = false,
    ),
}

enum class AuthScreenMode {
    LOGIN,
    SIGNUP,
    FORGOT_PASSWORD,
}

enum class DailyAttendanceStatus(val label: String) {
    UNMARKED("Unmarked"),
    ATTENDED("Attended"),
    ABSENT("Absent"),
    CANCELLED("Cancelled"),
    EXTRA_PROXY("Extra/Proxy"),
}

enum class AttendanceHealth(val label: String) {
    SAFE("Safe"),
    WARNING("Warning"),
    CRITICAL("Critical"),
}

enum class TaskPriority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
    CRITICAL("Critical"),
}

enum class AssignmentStatus(val label: String) {
    PENDING("Pending"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
}

enum class AssignmentFilter(val label: String) {
    UPCOMING("Upcoming"),
    OVERDUE("Overdue"),
    COMPLETED("Completed"),
}

enum class LabStatus(val label: String, val stageIndex: Int) {
    UPCOMING("Upcoming", 0),
    PERFORMED("Performed", 1),
    WRITTEN("Record Written", 2),
    SUBMITTED("Submitted", 3),
    SIGNED("Faculty Signed", 4),
}

data class UserProfile(
    val userId: String,
    val fullName: String,
    val email: String,
    val collegeName: String,
    val department: String,
    val semesterLabel: String,
    val targetAttendancePct: Int = 75,
    val isDemoMode: Boolean = false,
)

data class SubjectItem(
    val id: String,
    val code: String,
    val name: String,
    val instructor: String,
    val room: String,
    val credits: Double,
    val color: Color,
    val attended: Int,
    val total: Int,
    val cancelledCount: Int = 0,
    val targetPct: Int = 75,
) {
    val percentage: Int
        get() = if (total == 0) 100 else ((attended.toFloat() / total.toFloat()) * 100f).toInt()

    fun healthFor(minTarget: Int): AttendanceHealth = when {
        total == 0 -> AttendanceHealth.SAFE
        percentage >= minTarget + 5 -> AttendanceHealth.SAFE
        percentage >= minTarget -> AttendanceHealth.WARNING
        else -> AttendanceHealth.CRITICAL
    }

    fun classesNeededFor(minTarget: Int): Int {
        if (total == 0 || percentage >= minTarget) return 0
        if (minTarget >= 100) return 999
        val targetRatio = minTarget / 100.0
        val needed = (targetRatio * total - attended) / (1.0 - targetRatio)
        return kotlin.math.ceil(needed).toInt().coerceAtLeast(1)
    }

    fun safeSkipsFor(minTarget: Int): Int {
        if (total == 0 || percentage < minTarget || minTarget <= 0) return 0
        val targetRatio = minTarget / 100.0
        val maxTotal = kotlin.math.floor(attended / targetRatio).toInt()
        return (maxTotal - total).coerceAtLeast(0)
    }
}

data class ClassPeriodItem(
    val id: String,
    val subjectId: String,
    val dayOfWeek: Int, // 1=Mon..6=Sat
    val startTime: String,
    val endTime: String,
    val room: String,
    val periodType: String, // Lecture, Lab, Tutorial, Seminar
    val facultyOverride: String = "",
) {
    val isLab: Boolean
        get() = periodType.equals("Lab", ignoreCase = true)

    val durationMinutes: Int
        get() {
            val start = parseMinutes(startTime) ?: return 55
            val end = parseMinutes(endTime) ?: return 55
            return (end - start).coerceAtLeast(30)
        }

    val isMergedBlock: Boolean
        get() = durationMinutes >= 100

    private fun parseMinutes(hhmm: String): Int? {
        val parts = hhmm.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        return h * 60 + m
    }
}

data class DailyClassLog(
    val id: String,
    val periodId: String?,
    val subjectId: String,
    val dateKey: String, // yyyy-MM-dd
    val startTime: String,
    val endTime: String,
    val room: String,
    val periodType: String,
    val isExtraProxy: Boolean = false,
    val attendance: DailyAttendanceStatus = DailyAttendanceStatus.UNMARKED,
    val notesCompleted: Boolean = false,
    val assignmentGiven: Boolean = false,
    val classworkDone: Boolean = false,
)

data class UploadedTimetableFile(
    val uriString: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
) {
    val isPdf: Boolean
        get() = mimeType.equals("application/pdf", ignoreCase = true) ||
            displayName.endsWith(".pdf", ignoreCase = true)

    val formattedSize: String
        get() = when {
            sizeBytes <= 0L -> "Selected file"
            sizeBytes < 1024L -> "$sizeBytes B"
            sizeBytes < 1024L * 1024L -> "${sizeBytes / 1024L} KB"
            else -> String.format(java.util.Locale.US, "%.1f MB", sizeBytes / (1024f * 1024f))
        }
}

data class ExtractedPeriodDraft(
    val id: String,
    val dayOfWeek: Int,
    val startTime: String,
    val endTime: String,
    val subjectCode: String,
    val subjectName: String,
    val facultyName: String,
    val room: String,
    val periodType: String,
    val isMergedLab: Boolean = false,
)

sealed interface TimetableExtractionState {
    data object Idle : TimetableExtractionState
    data class Analyzing(val stageLabel: String = "Reading timetable layout...") : TimetableExtractionState
    data class PreviewReady(
        val drafts: List<ExtractedPeriodDraft>,
        val summaryNote: String,
        val modelUsed: String,
    ) : TimetableExtractionState
    data class Error(val message: String) : TimetableExtractionState
}

data class SharedTimetableBundle(
    val shareCode: String,
    val title: String,
    val sectionLabel: String,
    val semesterLabel: String,
    val createdByName: String,
    val subjects: List<SubjectItem>,
    val periods: List<ClassPeriodItem>,
    val isOwnGenerated: Boolean = false,
)

data class AssignmentItem(
    val id: String,
    val subjectCode: String,
    val facultyName: String = "",
    val title: String,
    val description: String = "",
    val dueDateIso: String = "2027-01-05", // yyyy-MM-dd
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val status: AssignmentStatus = AssignmentStatus.PENDING,
) {
    val isCompleted: Boolean
        get() = status == AssignmentStatus.COMPLETED

    fun isOverdue(todayIso: String = todayDateKey()): Boolean =
        !isCompleted && dueDateIso.isNotBlank() && dueDateIso < todayIso

    val daysFromToday: Int
        get() = daysUntilIsoDate(dueDateIso)
}

data class ExamItem(
    val id: String,
    val subjectCode: String,
    val title: String,
    val examType: String, // CIA-1, CIA-2, Quiz, Midterm, Final, Practical, Viva
    val examDateIso: String, // yyyy-MM-dd
    val room: String,
    val maxMarks: Double = 50.0,
    val obtainedMarks: Double? = null,
) {
    val daysRemaining: Int
        get() = daysUntilIsoDate(examDateIso)

    val scorePercentage: Int?
        get() = if (obtainedMarks != null && maxMarks > 0) {
            ((obtainedMarks / maxMarks) * 100.0).toInt()
        } else null
}

data class LabExperimentItem(
    val id: String,
    val subjectCode: String,
    val subjectName: String = "Systems & DB Lab",
    val number: Int,
    val title: String,
    val dateIso: String, // yyyy-MM-dd
    val performed: Boolean = false,
    val recordWritten: Boolean = false,
    val submitted: Boolean = false,
    val facultySigned: Boolean = false,
) {
    val completedStagesCount: Int
        get() = listOf(performed, recordWritten, submitted, facultySigned).count { it }

    val progressFraction: Float
        get() = completedStagesCount / 4f

    val isFullySigned: Boolean
        get() = facultySigned

    val currentStatus: LabStatus
        get() = when {
            facultySigned -> LabStatus.SIGNED
            submitted -> LabStatus.SUBMITTED
            recordWritten -> LabStatus.WRITTEN
            performed -> LabStatus.PERFORMED
            else -> LabStatus.UPCOMING
        }
}

data class VaultFileItem(
    val id: String,
    val subjectCode: String,
    val title: String,
    val category: String,
    val fileName: String,
    val sizeLabel: String,
    val updatedLabel: String,
)

data class NotificationPrefState(
    val classReminders: Boolean = true,
    val attendanceAlerts: Boolean = true,
    val assignmentReminders: Boolean = true,
    val examCountdowns: Boolean = true,
    val labAlerts: Boolean = true,
    val dailyDigest: Boolean = false,
    val reminderLeadMinutes: Int = 15,
)

data class SupabaseSession(
    val accessToken: String,
    val userId: String,
    val email: String,
    val fullName: String,
)

val DayLabels = listOf(
    1 to "Mon",
    2 to "Tue",
    3 to "Wed",
    4 to "Thu",
    5 to "Fri",
    6 to "Sat",
)

fun dayName(dayOfWeek: Int): String = when (dayOfWeek) {
    1 -> "Monday"
    2 -> "Tuesday"
    3 -> "Wednesday"
    4 -> "Thursday"
    5 -> "Friday"
    6 -> "Saturday"
    else -> "Day $dayOfWeek"
}

fun todayDateKey(): String {
    val cal = Calendar.getInstance()
    return String.format(
        java.util.Locale.US,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
    )
}

/**
 * Returns 1=Monday..6=Saturday for current device day (maps Sunday -> 1 so students always see an actionable schedule).
 */
fun currentWeekdayMonToSat(): Int {
    return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        else -> 1
    }
}

fun isTodaySunday(): Boolean = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY

fun daysUntilIsoDate(isoDate: String): Int {
    val parts = isoDate.trim().split("-")
    if (parts.size != 3) return 0
    val y = parts[0].toIntOrNull() ?: return 0
    val m = parts[1].toIntOrNull() ?: return 0
    val d = parts[2].toIntOrNull() ?: return 0

    val today = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val target = Calendar.getInstance().apply {
        set(y, m - 1, d, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val diffMs = target.timeInMillis - today.timeInMillis
    return TimeUnit.MILLISECONDS.toDays(diffMs).toInt()
}

fun formatRelativeDue(isoDate: String): String {
    val days = daysUntilIsoDate(isoDate)
    return when {
        days < -1 -> "${-days}d overdue ($isoDate)"
        days == -1 -> "Overdue yesterday"
        days == 0 -> "Due today"
        days == 1 -> "Due tomorrow"
        days in 2..14 -> "Due in $days days"
        else -> "Due $isoDate"
    }
}

fun colorToHex(color: Color): String {
    val r = (color.red * 255).toInt().coerceIn(0, 255)
    val g = (color.green * 255).toInt().coerceIn(0, 255)
    val b = (color.blue * 255).toInt().coerceIn(0, 255)
    return String.format(java.util.Locale.US, "#%02X%02X%02X", r, g, b)
}

fun hexToColor(hex: String, fallback: Color = Color(0xFF2563EB)): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}

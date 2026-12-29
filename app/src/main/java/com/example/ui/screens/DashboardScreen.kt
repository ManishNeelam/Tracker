package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DailyAttendanceStatus
import com.example.data.DailyClassLog
import com.example.data.DemoSeedData
import com.example.data.NavDestination
import com.example.data.SubjectItem
import com.example.data.dayName
import com.example.data.isTodaySunday
import com.example.ui.ClassTrackUiState
import com.example.ui.components.AttendanceRingChart
import com.example.ui.components.StatusPill
import com.example.ui.components.SurfaceCard
import com.example.ui.components.WeeklyAttendanceTrendChart
import com.example.ui.theme.LocalSemanticColors

@Composable
fun DashboardScreen(
    uiState: ClassTrackUiState,
    onNavigate: (NavDestination) -> Unit,
    onUpdateDailyAttendance: (DailyClassLog, DailyAttendanceStatus) -> Unit,
    onToggleDailyNotes: (DailyClassLog) -> Unit,
    onToggleDailyAssignment: (DailyClassLog) -> Unit,
    onToggleDailyClasswork: (DailyClassLog) -> Unit,
    onAddExtraProxy: (subjectId: String, start: String, end: String, room: String, type: String) -> Unit,
    onRemoveExtraProxy: (String) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val firstName = uiState.profile.fullName.substringBefore(' ').ifBlank { "Student" }
    val subjectsById = uiState.effectiveSubjects.associateBy { it.id }
    var showExtraDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Hero Greeting Banner
        item {
            val heroBrush = Brush.linearGradient(colors = listOf(Color(0xFF0F172A), Color(0xFF1D4ED8)))
            Surface(
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
                color = Color.Transparent,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(heroBrush)
                        .padding(20.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_tagline),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF93C5FD),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Good morning, $firstName",
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val dayLabel = if (isTodaySunday()) {
                                "Sunday preview · Showing Monday classes"
                            } else {
                                "${dayName(uiState.todayDayOfWeek)} · ${uiState.todayDateKey}"
                            }
                            Text(
                                text = dayLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        AttendanceRingChart(
                            percentage = uiState.overallAttendancePct,
                            targetPct = uiState.targetAttendancePct,
                            size = 84.dp,
                            strokeWidth = 8.dp,
                        )
                    }
                }
            }
        }

        // 4 Live Dynamic KPI Summary Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KpiSummaryTile(
                        label = "Classes Today",
                        value = "${uiState.activeClassesTodayCount}",
                        sub = "${uiState.todayLogs.count { it.attendance == DailyAttendanceStatus.CANCELLED }} cancelled",
                        accent = MaterialTheme.colorScheme.primary,
                        icon = Icons.Rounded.EventAvailable,
                        onClick = { onNavigate(NavDestination.TIMETABLE) },
                        modifier = Modifier.weight(1f).testTag("kpi_classes_today"),
                    )
                    KpiSummaryTile(
                        label = "Attendance",
                        value = "${uiState.overallAttendancePct}%",
                        sub = "Target ≥${uiState.targetAttendancePct}%",
                        accent = if (uiState.overallAttendancePct >= uiState.targetAttendancePct) semantic.success else semantic.danger,
                        icon = Icons.Rounded.FactCheck,
                        onClick = { onNavigate(NavDestination.ATTENDANCE) },
                        modifier = Modifier.weight(1f).testTag("kpi_attendance"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KpiSummaryTile(
                        label = "Pending Tasks",
                        value = "${uiState.pendingAssignmentsCount}",
                        sub = "${uiState.assignments.count { it.isOverdue() }} overdue",
                        accent = semantic.warning,
                        icon = Icons.AutoMirrored.Rounded.Assignment,
                        onClick = { onNavigate(NavDestination.ASSESSMENTS) },
                        modifier = Modifier.weight(1f).testTag("kpi_pending_assignments"),
                    )
                    KpiSummaryTile(
                        label = "Pending Labs",
                        value = "${uiState.pendingLabRecordsCount}",
                        sub = "${uiState.signedLabsCount}/${uiState.labs.size} signed",
                        accent = semantic.success,
                        icon = Icons.Rounded.Science,
                        onClick = { onNavigate(NavDestination.LABS) },
                        modifier = Modifier.weight(1f).testTag("kpi_pending_labs"),
                    )
                }
            }
        }

        // Daily Class Tracker Header + Add Extra/Proxy Class button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Daily Class Tracker", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Cancelled classes are excluded from attendance math",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = { showExtraDialog = true },
                    modifier = Modifier.height(48.dp).testTag("add_extra_proxy_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Extra/Proxy")
                }
            }
        }

        // Auto-loaded Today's Classes
        if (uiState.todayLogs.isEmpty()) {
            item {
                SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No classes scheduled today", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Enjoy your free day, or tap Extra/Proxy above if a substitute session was announced.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(uiState.todayLogs, key = { it.id }) { log ->
                val subject = subjectsById[log.subjectId] ?: return@items
                DailyTrackerCard(
                    log = log,
                    subject = subject,
                    onUpdateAttendance = { onUpdateDailyAttendance(log, it) },
                    onToggleNotes = { onToggleDailyNotes(log) },
                    onToggleAssignment = { onToggleDailyAssignment(log) },
                    onToggleClasswork = { onToggleDailyClasswork(log) },
                    onRemoveExtra = if (log.isExtraProxy) ({ onRemoveExtraProxy(log.id) }) else null,
                )
            }
        }

        // Attendance Trend Chart
        item {
            SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Attendance Trend", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Weekly average · dashed line = ${uiState.targetAttendancePct}% target",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = { onNavigate(NavDestination.ATTENDANCE) }) {
                        Text("Calculator")
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                WeeklyAttendanceTrendChart(
                    points = DemoSeedData.weeklyTrendPoints,
                    targetPct = uiState.targetAttendancePct.toFloat(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showExtraDialog) {
        AddExtraProxyDialog(
            subjects = uiState.effectiveSubjects,
            onDismiss = { showExtraDialog = false },
            onSave = { subjectId, start, end, room, type ->
                onAddExtraProxy(subjectId, start, end, room, type)
                showExtraDialog = false
            },
        )
    }
}

@Composable
private fun DailyTrackerCard(
    log: DailyClassLog,
    subject: SubjectItem,
    onUpdateAttendance: (DailyAttendanceStatus) -> Unit,
    onToggleNotes: () -> Unit,
    onToggleAssignment: () -> Unit,
    onToggleClasswork: () -> Unit,
    onRemoveExtra: (() -> Unit)?,
) {
    val semantic = LocalSemanticColors.current
    val isCancelled = log.attendance == DailyAttendanceStatus.CANCELLED

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isCancelled) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (log.isExtraProxy) 1.5.dp else 1.dp,
            color = if (log.isExtraProxy) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth().testTag("daily_card_${log.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(42.dp)
                        .clip(CircleShape)
                        .background(if (isCancelled) MaterialTheme.colorScheme.outline else subject.color),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = subject.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                textDecoration = if (isCancelled) TextDecoration.LineThrough else TextDecoration.None,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (log.isExtraProxy) {
                            StatusPill("Extra/Proxy", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                    Text(
                        text = "${subject.code} · ${log.startTime}–${log.endTime} · ${log.room} · ${log.periodType}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (onRemoveExtra != null) {
                    IconButton(onClick = onRemoveExtra) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Remove Extra/Proxy class", tint = semantic.danger, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // One-tap Attendance Status Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    DailyAttendanceStatus.ATTENDED,
                    DailyAttendanceStatus.ABSENT,
                    DailyAttendanceStatus.CANCELLED,
                    DailyAttendanceStatus.EXTRA_PROXY,
                ).forEach { status ->
                    FilterChip(
                        selected = log.attendance == status,
                        onClick = { onUpdateAttendance(status) },
                        label = { Text(status.label) },
                        modifier = Modifier.height(44.dp).testTag("daily_att_${log.id}_${status.name}"),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // One-tap Notes, Assignment, Classwork toggles
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = log.notesCompleted,
                    onClick = onToggleNotes,
                    leadingIcon = { Icon(Icons.Outlined.NoteAlt, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (log.notesCompleted) "Notes: Done" else "Notes: Pending") },
                    modifier = Modifier.height(44.dp).testTag("daily_notes_${log.id}"),
                )
                FilterChip(
                    selected = log.assignmentGiven,
                    onClick = onToggleAssignment,
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Assignment, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (log.assignmentGiven) "Assign: Given" else "Assign: None") },
                    modifier = Modifier.height(44.dp).testTag("daily_assign_${log.id}"),
                )
                FilterChip(
                    selected = log.classworkDone,
                    onClick = onToggleClasswork,
                    leadingIcon = { Icon(if (log.classworkDone) Icons.Rounded.CheckCircle else Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (log.classworkDone) "CW: Done" else "CW: Pending") },
                    modifier = Modifier.height(44.dp).testTag("daily_cw_${log.id}"),
                )
            }
        }
    }
}

@Composable
private fun KpiSummaryTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable { onClick() },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun AddExtraProxyDialog(
    subjects: List<SubjectItem>,
    onDismiss: () -> Unit,
    onSave: (subjectId: String, start: String, end: String, room: String, type: String) -> Unit,
) {
    var selectedSubjectId by remember { mutableStateOf(subjects.firstOrNull()?.id.orEmpty()) }
    var start by remember { mutableStateOf("16:15") }
    var end by remember { mutableStateOf("17:10") }
    var room by remember { mutableStateOf(subjects.firstOrNull()?.room ?: "Block B · 204") }
    var periodType by remember { mutableStateOf("Lecture") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Extra / Proxy Class") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Added only for today — your master weekly timetable remains unchanged.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    subjects.forEach { s ->
                        FilterChip(
                            selected = selectedSubjectId == s.id,
                            onClick = { selectedSubjectId = s.id; room = s.room },
                            label = { Text(s.code) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Start") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("End") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Room") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Lecture", "Lab", "Tutorial").forEach { t ->
                        FilterChip(selected = periodType == t, onClick = { periodType = t }, label = { Text(t) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedSubjectId.isNotBlank(),
                onClick = { onSave(selectedSubjectId, start, end, room, periodType) },
                modifier = Modifier.testTag("confirm_extra_proxy_button"),
            ) {
                Text("Add for Today")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

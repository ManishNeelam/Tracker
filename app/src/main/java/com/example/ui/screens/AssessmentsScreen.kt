package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.AssignmentFilter
import com.example.data.AssignmentItem
import com.example.data.AssignmentStatus
import com.example.data.ExamItem
import com.example.data.TaskPriority
import com.example.data.formatRelativeDue
import com.example.data.todayDateKey
import com.example.ui.ClassTrackUiState
import com.example.ui.components.StatusPill
import com.example.ui.components.SurfaceCard
import com.example.ui.theme.LocalSemanticColors

@Composable
fun AssessmentsScreen(
    uiState: ClassTrackUiState,
    onToggleAssignment: (String) -> Unit,
    onSaveAssignment: (id: String?, subjectCode: String, faculty: String, title: String, desc: String, dueIso: String, priority: TaskPriority, status: AssignmentStatus) -> Unit,
    onDeleteAssignment: (String) -> Unit,
    onSaveExam: (id: String?, subjectCode: String, title: String, type: String, dateIso: String, room: String, maxMarks: Double, obtained: Double?) -> Unit,
    onDeleteExam: (String) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var filter by remember { mutableStateOf(AssignmentFilter.UPCOMING) }
    var showAssignmentDialog by remember { mutableStateOf(false) }
    var editingAssignment by remember { mutableStateOf<AssignmentItem?>(null) }
    var showExamDialog by remember { mutableStateOf(false) }
    var editingExam by remember { mutableStateOf<ExamItem?>(null) }

    val todayIso = todayDateKey()
    val upcomingList = uiState.assignments.filter { !it.isCompleted && !it.isOverdue(todayIso) }
    val overdueList = uiState.assignments.filter { it.isOverdue(todayIso) }
    val completedList = uiState.assignments.filter { it.isCompleted }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Assignments (${uiState.pendingAssignmentsCount})") },
                modifier = Modifier.testTag("tab_assignments"),
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("CIA & Exams (${uiState.exams.size})") },
                modifier = Modifier.testTag("tab_exams"),
            )
        }

        if (selectedTab == 0) {
            val activeList = when (filter) {
                AssignmentFilter.UPCOMING -> upcomingList
                AssignmentFilter.OVERDUE -> overdueList
                AssignmentFilter.COMPLETED -> completedList
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FilterChip(
                                selected = filter == AssignmentFilter.UPCOMING,
                                onClick = { filter = AssignmentFilter.UPCOMING },
                                label = { Text("Upcoming (${upcomingList.size})") },
                                modifier = Modifier.height(48.dp).testTag("filter_upcoming"),
                            )
                            FilterChip(
                                selected = filter == AssignmentFilter.OVERDUE,
                                onClick = { filter = AssignmentFilter.OVERDUE },
                                label = { Text("Overdue (${overdueList.size})") },
                                modifier = Modifier.height(48.dp).testTag("filter_overdue"),
                            )
                            FilterChip(
                                selected = filter == AssignmentFilter.COMPLETED,
                                onClick = { filter = AssignmentFilter.COMPLETED },
                                label = { Text("Done (${completedList.size})") },
                                modifier = Modifier.height(48.dp).testTag("filter_completed"),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = { editingAssignment = null; showAssignmentDialog = true },
                            modifier = Modifier.height(48.dp).testTag("add_assignment_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                }

                if (activeList.isEmpty()) {
                    item {
                        SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = when (filter) {
                                    AssignmentFilter.OVERDUE -> "No overdue assignments 🎉"
                                    AssignmentFilter.UPCOMING -> "No upcoming assignments"
                                    AssignmentFilter.COMPLETED -> "No completed assignments yet"
                                },
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap Add to create a task with subject, faculty, due date, and priority.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    items(activeList, key = { it.id }) { task ->
                        SurfaceCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingAssignment = task; showAssignmentDialog = true }
                                .testTag("assignment_card_${task.id}"),
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                IconButton(onClick = { onToggleAssignment(task.id) }) {
                                    Icon(
                                        imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = if (task.isCompleted) "Mark pending" else "Mark completed",
                                        tint = if (task.isCompleted) semantic.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill(task.subjectCode, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                        val (pBg, pFg) = when (task.priority) {
                                            TaskPriority.CRITICAL -> semantic.dangerContainer to semantic.onDangerContainer
                                            TaskPriority.HIGH -> semantic.warningContainer to semantic.onWarningContainer
                                            TaskPriority.MEDIUM -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                                            TaskPriority.LOW -> semantic.successContainer to semantic.onSuccessContainer
                                        }
                                        StatusPill(task.priority.label, pBg, pFg)
                                    }
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                        ),
                                        color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (task.description.isNotBlank()) {
                                        Text(task.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = formatRelativeDue(task.dueDateIso),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (task.isOverdue(todayIso)) semantic.danger else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (task.facultyName.isNotBlank()) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text(task.facultyName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                                IconButton(onClick = { editingAssignment = task; showAssignmentDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit assignment", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("CIA & Exam Tracker", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Countdowns, max marks & obtained scores",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = { editingExam = null; showExamDialog = true },
                            modifier = Modifier.height(48.dp).testTag("add_exam_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                }

                items(uiState.exams, key = { it.id }) { exam ->
                    val pct = exam.scorePercentage
                    SurfaceCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editingExam = exam; showExamDialog = true }
                            .testTag("exam_card_${exam.id}"),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(exam.subjectCode, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                    StatusPill(exam.examType, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (pct != null) {
                                        StatusPill(
                                            text = "${exam.obtainedMarks}/${exam.maxMarks} ($pct%)",
                                            containerColor = if (pct >= 75) semantic.successContainer else semantic.warningContainer,
                                            contentColor = if (pct >= 75) semantic.onSuccessContainer else semantic.onWarningContainer,
                                        )
                                    } else {
                                        StatusPill("Max ${exam.maxMarks.toInt()}m", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Text(exam.title, style = MaterialTheme.typography.titleMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(exam.examDateIso, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (exam.room.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(exam.room, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                val days = exam.daysRemaining
                                Text(
                                    text = if (days < 0) "Done" else "${days}d",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = when {
                                        days < 0 -> semantic.success
                                        days <= 7 -> semantic.danger
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                )
                                Text(
                                    text = if (days < 0) "graded" else "left",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAssignmentDialog) {
        AssignmentEditorDialog(
            existing = editingAssignment,
            subjectCodes = uiState.effectiveSubjects.map { it.code }.ifEmpty { listOf("CS301") },
            onDismiss = { showAssignmentDialog = false },
            onSave = { id, code, faculty, title, desc, dueIso, prio, status ->
                onSaveAssignment(id, code, faculty, title, desc, dueIso, prio, status)
                showAssignmentDialog = false
            },
            onDelete = if (editingAssignment != null) ({ id -> onDeleteAssignment(id); showAssignmentDialog = false }) else null,
        )
    }

    if (showExamDialog) {
        ExamEditorDialog(
            existing = editingExam,
            subjectCodes = uiState.effectiveSubjects.map { it.code }.ifEmpty { listOf("CS301") },
            onDismiss = { showExamDialog = false },
            onSave = { id, code, title, type, dateIso, room, max, obt ->
                onSaveExam(id, code, title, type, dateIso, room, max, obt)
                showExamDialog = false
            },
            onDelete = if (editingExam != null) ({ id -> onDeleteExam(id); showExamDialog = false }) else null,
        )
    }
}

@Composable
private fun AssignmentEditorDialog(
    existing: AssignmentItem?,
    subjectCodes: List<String>,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, String, String, String, TaskPriority, AssignmentStatus) -> Unit,
    onDelete: ((String) -> Unit)?,
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var subjectCode by remember { mutableStateOf(existing?.subjectCode ?: subjectCodes.first()) }
    var faculty by remember { mutableStateOf(existing?.facultyName ?: "") }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var dueIso by remember { mutableStateOf(existing?.dueDateIso ?: todayDateKey()) }
    var priority by remember { mutableStateOf(existing?.priority ?: TaskPriority.MEDIUM) }
    var status by remember { mutableStateOf(existing?.status ?: AssignmentStatus.PENDING) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Assignment" else "Edit Assignment") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("asgn_title_input"))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjectCodes.forEach { code ->
                        FilterChip(selected = subjectCode == code, onClick = { subjectCode = code }, label = { Text(code) })
                    }
                }
                OutlinedTextField(value = faculty, onValueChange = { faculty = it }, label = { Text("Faculty Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                OutlinedTextField(value = dueIso, onValueChange = { dueIso = it }, label = { Text("Due Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Priority", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.label) })
                    }
                }
                Text("Status", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssignmentStatus.entries.forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.label) })
                    }
                }
                if (existing != null && onDelete != null) {
                    TextButton(
                        onClick = { onDelete(existing.id) },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Assignment")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = { onSave(existing?.id, subjectCode, faculty, title, desc, dueIso, priority, status) },
                modifier = Modifier.testTag("save_assignment_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ExamEditorDialog(
    existing: ExamItem?,
    subjectCodes: List<String>,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, String, String, String, Double, Double?) -> Unit,
    onDelete: ((String) -> Unit)?,
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var subjectCode by remember { mutableStateOf(existing?.subjectCode ?: subjectCodes.first()) }
    var examType by remember { mutableStateOf(existing?.examType ?: "CIA-1") }
    var dateIso by remember { mutableStateOf(existing?.examDateIso ?: todayDateKey()) }
    var room by remember { mutableStateOf(existing?.room ?: "") }
    var maxMarksText by remember { mutableStateOf(existing?.maxMarks?.toString() ?: "50") }
    var obtainedText by remember { mutableStateOf(existing?.obtainedMarks?.toString() ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add CIA / Exam" else "Edit CIA / Exam") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Exam Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjectCodes.forEach { code ->
                        FilterChip(selected = subjectCode == code, onClick = { subjectCode = code }, label = { Text(code) })
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CIA-1", "CIA-2", "Quiz", "Midterm", "Practical", "Viva", "Final").forEach { t ->
                        FilterChip(selected = examType == t, onClick = { examType = t }, label = { Text(t) })
                    }
                }
                OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Exam Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Room / Hall") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = maxMarksText, onValueChange = { maxMarksText = it }, label = { Text("Max Marks") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = obtainedText, onValueChange = { obtainedText = it }, label = { Text("Obtained") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                if (existing != null && onDelete != null) {
                    TextButton(
                        onClick = { onDelete(existing.id) },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Exam")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    val max = maxMarksText.toDoubleOrNull() ?: 50.0
                    val obt = obtainedText.trim().toDoubleOrNull()
                    onSave(existing?.id, subjectCode, title, examType, dateIso, room, max, obt)
                },
                modifier = Modifier.testTag("save_exam_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

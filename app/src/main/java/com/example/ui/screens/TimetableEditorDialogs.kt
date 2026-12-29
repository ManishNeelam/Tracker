package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ClassPeriodItem
import com.example.data.DayLabels
import com.example.data.SubjectItem
import com.example.ui.PendingTimetableReplace
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.SubjectAmber
import com.example.ui.theme.SubjectCobalt
import com.example.ui.theme.SubjectEmerald
import com.example.ui.theme.SubjectIndigo
import com.example.ui.theme.SubjectRose
import com.example.ui.theme.SubjectTeal

private val PaletteSwatches = listOf(
    SubjectCobalt,
    SubjectEmerald,
    SubjectIndigo,
    SubjectTeal,
    SubjectAmber,
    SubjectRose,
)

private val SessionTypes = listOf("Lecture", "Lab", "Tutorial", "Seminar")

@Composable
fun SubjectEditorDialog(
    existing: SubjectItem?,
    onDismiss: () -> Unit,
    onSave: (id: String?, code: String, name: String, instructor: String, room: String, credits: Double, color: Color) -> Unit,
    onDelete: ((String) -> Unit)? = null,
) {
    var code by remember { mutableStateOf(existing?.code ?: "") }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var instructor by remember { mutableStateOf(existing?.instructor ?: "") }
    var room by remember { mutableStateOf(existing?.room ?: "") }
    var creditsText by remember { mutableStateOf(existing?.credits?.toString() ?: "3.0") }
    var selectedColor by remember { mutableStateOf(existing?.color ?: PaletteSwatches.first()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Subject" else "Edit Subject") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase(); errorMsg = null },
                    label = { Text("Subject Code (e.g. CS301)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("subject_code_input"),
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Subject Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("subject_name_input"),
                )
                OutlinedTextField(
                    value = instructor,
                    onValueChange = { instructor = it },
                    label = { Text("Faculty Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = room,
                        onValueChange = { room = it },
                        label = { Text("Default Room") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f),
                    )
                    OutlinedTextField(
                        value = creditsText,
                        onValueChange = { creditsText = it },
                        label = { Text("Credits") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f),
                    )
                }
                Text("Accent Color", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PaletteSwatches.forEach { swatch ->
                        val isPicked = swatch == selectedColor
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(
                                    width = if (isPicked) 3.dp else 0.dp,
                                    color = if (isPicked) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { selectedColor = swatch },
                        )
                    }
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (existing != null && onDelete != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(
                        onClick = { onDelete(existing.id); onDismiss() },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("delete_subject_button"),
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Subject & Periods")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (code.isBlank() || name.isBlank()) {
                        errorMsg = "Code and name are required."
                    } else {
                        onSave(
                            existing?.id,
                            code,
                            name,
                            instructor,
                            room,
                            creditsText.toDoubleOrNull() ?: 3.0,
                            selectedColor,
                        )
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("save_subject_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun PeriodEditorDialog(
    existing: ClassPeriodItem?,
    defaultDay: Int,
    subjects: List<SubjectItem>,
    onDismiss: () -> Unit,
    onSave: (id: String?, subjectId: String, dayOfWeek: Int, start: String, end: String, room: String, type: String, faculty: String) -> Unit,
    onDelete: ((String) -> Unit)? = null,
) {
    var selectedSubjectId by remember {
        mutableStateOf(existing?.subjectId ?: subjects.firstOrNull()?.id.orEmpty())
    }
    var dayOfWeek by remember { mutableIntStateOf(existing?.dayOfWeek ?: defaultDay.coerceIn(1, 6)) }
    var startTime by remember { mutableStateOf(existing?.startTime ?: "09:00") }
    var endTime by remember { mutableStateOf(existing?.endTime ?: "09:55") }
    var room by remember {
        mutableStateOf(existing?.room ?: subjects.find { it.id == selectedSubjectId }?.room.orEmpty())
    }
    var periodType by remember { mutableStateOf(existing?.periodType ?: "Lecture") }
    var faculty by remember { mutableStateOf(existing?.facultyOverride ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Class Period" else "Edit Class Period") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (subjects.isEmpty()) {
                    Text(
                        "Add a subject first before scheduling a class period.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    Text("Subject", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        subjects.forEach { sub ->
                            FilterChip(
                                selected = sub.id == selectedSubjectId,
                                onClick = {
                                    selectedSubjectId = sub.id
                                    if (room.isBlank()) room = sub.room
                                },
                                label = { Text(sub.code) },
                                modifier = Modifier.height(44.dp),
                            )
                        }
                    }

                    Text("Day (Mon–Sat)", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DayLabels.forEach { (num, label) ->
                            FilterChip(
                                selected = dayOfWeek == num,
                                onClick = { dayOfWeek = num },
                                label = { Text(label) },
                                modifier = Modifier.height(44.dp),
                            )
                        }
                    }

                    Text("Session Type", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SessionTypes.forEach { t ->
                            FilterChip(
                                selected = periodType.equals(t, ignoreCase = true),
                                onClick = {
                                    periodType = t
                                    if (t == "Lab" && existing == null && endTime == "09:55") {
                                        endTime = "11:55"
                                    }
                                },
                                label = { Text(t) },
                                modifier = Modifier.height(44.dp),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = startTime,
                            onValueChange = { startTime = it; errorMsg = null },
                            label = { Text("Start (HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("period_start_input"),
                        )
                        OutlinedTextField(
                            value = endTime,
                            onValueChange = { endTime = it; errorMsg = null },
                            label = { Text("End (HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("period_end_input"),
                        )
                    }

                    OutlinedTextField(
                        value = room,
                        onValueChange = { room = it },
                        label = { Text("Classroom / Lab Room") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = faculty,
                        onValueChange = { faculty = it },
                        label = { Text("Faculty Override (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (existing != null && onDelete != null) {
                    TextButton(
                        onClick = { onDelete(existing.id); onDismiss() },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("delete_period_button"),
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Period")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = subjects.isNotEmpty(),
                onClick = {
                    val timeRegex = Regex("^\\d{2}:\\d{2}$")
                    if (!timeRegex.matches(startTime.trim()) || !timeRegex.matches(endTime.trim())) {
                        errorMsg = "Use 24-hour HH:mm format (e.g., 09:00)."
                    } else if (selectedSubjectId.isBlank()) {
                        errorMsg = "Please choose a subject."
                    } else {
                        onSave(existing?.id, selectedSubjectId, dayOfWeek, startTime, endTime, room, periodType, faculty)
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("save_period_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun SafeReplaceReviewDialog(
    currentSubjectCount: Int,
    currentPeriodCount: Int,
    pending: PendingTimetableReplace,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val incomingLabs = pending.newPeriods.count { it.isLab }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = semantic.warning)
        },
        title = { Text("Review Timetable Replacement") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Replacing your schedule with ${pending.sourceLabel} updates your Daily Tracker, Attendance, Lab Records, Assignments, Exams, and Vault to match the imported subjects.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("CURRENT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("$currentSubjectCount subjects", style = MaterialTheme.typography.titleSmall)
                            Text("$currentPeriodCount periods", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = semantic.successContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, semantic.success.copy(alpha = 0.45f)),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("INCOMING", style = MaterialTheme.typography.labelSmall, color = semantic.onSuccessContainer)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("${pending.newSubjects.size} subjects", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text("${pending.newPeriods.size} periods ($incomingLabs labs)", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_replace_timetable_button"),
            ) {
                Text("Replace Timetable")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Keep Current") }
        },
    )
}

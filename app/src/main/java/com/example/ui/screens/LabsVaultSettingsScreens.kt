package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LabExperimentItem
import com.example.data.NotificationPrefState
import com.example.data.todayDateKey
import com.example.ui.ClassTrackUiState
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentAvatar
import com.example.ui.components.SurfaceCard
import com.example.ui.theme.LocalSemanticColors

@Composable
fun LabsScreen(
    uiState: ClassTrackUiState,
    onToggleStage: (labId: String, stageIndex: Int) -> Unit,
    onSaveExperiment: (id: String?, subjectCode: String, subjectName: String, number: Int, title: String, dateIso: String) -> Unit,
    onDeleteExperiment: (String) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    var showDialog by remember { mutableStateOf(false) }
    var editingLab by remember { mutableStateOf<LabExperimentItem?>(null) }

    val groupedBySubject = uiState.labs.groupBy { it.subjectCode }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Lab Record Pipeline", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Performed → Record Written → Submitted → Faculty Signed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = { editingLab = null; showDialog = true },
                    modifier = Modifier.height(48.dp).testTag("add_lab_exp_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Exp")
                }
            }
        }

        if (groupedBySubject.isEmpty()) {
            item {
                SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No lab experiments yet", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Tap Add Exp to track your practical record pipeline.", style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            groupedBySubject.forEach { (subjectCode, experiments) ->
                val subjectName = experiments.firstOrNull()?.subjectName ?: subjectCode
                val totalStages = experiments.size * 4
                val completedStages = experiments.sumOf { it.completedStagesCount }
                val progress = if (totalStages == 0) 0f else completedStages.toFloat() / totalStages.toFloat()
                val signedCount = experiments.count { it.facultySigned }

                item(key = "header_$subjectCode") {
                    SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                StatusPill(
                                    text = subjectCode,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(subjectName, style = MaterialTheme.typography.titleLarge)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${(progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = semantic.success,
                                )
                                Text(
                                    text = "$signedCount/${experiments.size} signed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50)),
                            color = semantic.success,
                        )
                    }
                }

                items(experiments, key = { it.id }) { lab ->
                    LabPipelineCard(
                        lab = lab,
                        onToggleStage = { stageIdx -> onToggleStage(lab.id, stageIdx) },
                        onEdit = { editingLab = lab; showDialog = true },
                    )
                }
            }
        }
    }

    if (showDialog) {
        LabExperimentEditorDialog(
            existing = editingLab,
            onDismiss = { showDialog = false },
            onSave = { id, code, name, num, title, date ->
                onSaveExperiment(id, code, name, num, title, date)
                showDialog = false
            },
            onDelete = if (editingLab != null) ({ id -> onDeleteExperiment(id); showDialog = false }) else null,
        )
    }
}

@Composable
private fun LabPipelineCard(
    lab: LabExperimentItem,
    onToggleStage: (Int) -> Unit,
    onEdit: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    SurfaceCard(modifier = Modifier.fillMaxWidth().testTag("lab_card_${lab.id}")) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Exp #${lab.number} · ${lab.dateIso}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(lab.title, style = MaterialTheme.typography.titleMedium)
            }
            StatusPill(
                text = lab.currentStatus.label,
                containerColor = if (lab.facultySigned) semantic.successContainer else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (lab.facultySigned) semantic.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            IconButton(onClick = onEdit) {
                Icon(Icons.Outlined.Edit, contentDescription = "Edit experiment", modifier = Modifier.size(18.dp))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        // 4-Stage Visual Toggle Pipeline
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PipelineStageChip(
                label = "Performed",
                active = lab.performed,
                onClick = { onToggleStage(1) },
                testTag = "lab_${lab.id}_s1",
            )
            PipelineStageChip(
                label = "Written",
                active = lab.recordWritten,
                onClick = { onToggleStage(2) },
                testTag = "lab_${lab.id}_s2",
            )
            PipelineStageChip(
                label = "Submitted",
                active = lab.submitted,
                onClick = { onToggleStage(3) },
                testTag = "lab_${lab.id}_s3",
            )
            PipelineStageChip(
                label = "Signed",
                active = lab.facultySigned,
                onClick = { onToggleStage(4) },
                testTag = "lab_${lab.id}_s4",
            )
        }
    }
}

@Composable
private fun PipelineStageChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val semantic = LocalSemanticColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) semantic.successContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, if (active) semantic.success.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (active) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = semantic.onSuccessContainer, modifier = Modifier.size(14.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium),
                color = if (active) semantic.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LabExperimentEditorDialog(
    existing: LabExperimentItem?,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, Int, String, String) -> Unit,
    onDelete: ((String) -> Unit)?,
) {
    var code by remember { mutableStateOf(existing?.subjectCode ?: "CS-L") }
    var name by remember { mutableStateOf(existing?.subjectName ?: "Communication Systems Lab") }
    var numText by remember { mutableStateOf(existing?.number?.toString() ?: "2") }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var dateIso by remember { mutableStateOf(existing?.dateIso ?: todayDateKey()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Lab Experiment" else "Edit Experiment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("Lab Code") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = numText, onValueChange = { numText = it }, label = { Text("Exp #") }, singleLine = true, modifier = Modifier.weight(0.7f))
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Lab Subject Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Experiment Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (existing != null && onDelete != null) {
                    TextButton(
                        onClick = { onDelete(existing.id) },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Experiment")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = { onSave(existing?.id, code, name, numText.toIntOrNull() ?: 1, title, dateIso) },
                modifier = Modifier.testTag("save_lab_exp_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun VaultScreen(uiState: ClassTrackUiState) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = listOf("All", "Slides", "Notes", "Past Paper", "Lab Manual", "Report")

    val filtered = uiState.vaultFiles.filter { file ->
        val matchesCategory = selectedCategory == "All" || file.category == selectedCategory
        val matchesQuery = query.isBlank() ||
            file.title.contains(query, ignoreCase = true) ||
            file.subjectCode.contains(query, ignoreCase = true)
        matchesCategory && matchesQuery
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search syllabus, notes, past papers...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("vault_search_input"),
                shape = MaterialTheme.shapes.small,
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        modifier = Modifier.height(48.dp),
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No files for your current subjects", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Demo subject PDFs are automatically hidden once you upload your own timetable.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { file ->
                SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (file.fileName.endsWith(".pdf")) Icons.Outlined.PictureAsPdf else Icons.Outlined.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(file.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${file.subjectCode} · ${file.sizeLabel} · ${file.updatedLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusPill(
                            text = file.category,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    uiState: ClassTrackUiState,
    onToggleDarkMode: () -> Unit,
    onUpdateNotificationPrefs: (NotificationPrefState) -> Unit,
    onResetDemoData: () -> Unit,
    onSignOut: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val prefs = uiState.notificationPrefs

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StudentAvatar(size = 56.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(uiState.profile.fullName, style = MaterialTheme.typography.titleLarge)
                        Text(uiState.profile.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        StatusPill(
                            text = if (uiState.isDemoMode) "Demo / Local Mode" else "Supabase Authenticated",
                            containerColor = if (uiState.isDemoMode) semantic.warningContainer else semantic.successContainer,
                            contentColor = if (uiState.isDemoMode) semantic.onWarningContainer else semantic.onSuccessContainer,
                        )
                    }
                }
            }
        }

        item {
            SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text("Appearance", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                PreferenceSwitchRow(
                    title = "Dark Mode",
                    subtitle = "Persisted automatically across restarts",
                    checked = uiState.isDarkMode,
                    onCheckedChange = { onToggleDarkMode() },
                    testTag = "settings_dark_mode_switch",
                )
            }
        }

        item {
            SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (uiState.isSupabaseConfigured) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                        contentDescription = null,
                        tint = if (uiState.isSupabaseConfigured) semantic.success else semantic.warning,
                    )
                    Text("Backend & Schema", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (uiState.isSupabaseConfigured) {
                        "Connected to Supabase via BuildConfig keys."
                    } else {
                        "Running in local fallback mode. Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets to enable live cloud sync."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Storage, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "supabase/schema.sql · 12 RLS-protected tables ready",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        item {
            SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text("Notifications", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                PreferenceSwitchRow("Class Reminders", "${prefs.reminderLeadMinutes} min before each period", prefs.classReminders) {
                    onUpdateNotificationPrefs(prefs.copy(classReminders = it))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                PreferenceSwitchRow("Attendance Alerts", "Warn when any subject drops below ${uiState.targetAttendancePct}%", prefs.attendanceAlerts) {
                    onUpdateNotificationPrefs(prefs.copy(attendanceAlerts = it))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                PreferenceSwitchRow("Assignment Deadlines", "Nudge before submissions are due", prefs.assignmentReminders) {
                    onUpdateNotificationPrefs(prefs.copy(assignmentReminders = it))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                PreferenceSwitchRow("Exam Countdowns", "Daily countdown before midterms & CIAs", prefs.examCountdowns) {
                    onUpdateNotificationPrefs(prefs.copy(examCountdowns = it))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                PreferenceSwitchRow("Lab Record Alerts", "Reminders for record writing & faculty sign-off", prefs.labAlerts) {
                    onUpdateNotificationPrefs(prefs.copy(labAlerts = it))
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onResetDemoData,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_reset_demo_button"),
                ) {
                    Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reset Demo Data")
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_signout_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = semantic.danger),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
        )
    }
}

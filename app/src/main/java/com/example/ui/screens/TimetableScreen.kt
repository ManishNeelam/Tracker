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
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CalendarViewWeek
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ClassPeriodItem
import com.example.data.DayLabels
import com.example.data.ExtractedPeriodDraft
import com.example.data.SubjectItem
import com.example.data.UploadedTimetableFile
import com.example.ui.ClassTrackUiState
import com.example.ui.components.StatusPill
import com.example.ui.components.SurfaceCard
import com.example.ui.theme.LocalSemanticColors

@Composable
fun TimetableScreen(
    uiState: ClassTrackUiState,
    onSelectDay: (Int) -> Unit,
    onMarkAttendance: (String, Boolean) -> Unit,
    onSaveSubject: (id: String?, code: String, name: String, instructor: String, room: String, credits: Double, color: Color) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onSavePeriod: (id: String?, subjectId: String, dayOfWeek: Int, start: String, end: String, room: String, type: String, faculty: String) -> Unit,
    onDeletePeriod: (String) -> Unit,
    onFileSelected: (UploadedTimetableFile) -> Unit,
    onClearFile: () -> Unit,
    onAnalyzeUploaded: () -> Unit,
    onUpdateDraft: (ExtractedPeriodDraft) -> Unit,
    onRemoveDraft: (String) -> Unit,
    onAddBlankDraft: () -> Unit,
    onDuplicateDraft: (String) -> Unit,
    onImportGoogleServicesJson: (android.net.Uri) -> Unit,
    onRequestApplyDrafts: () -> Unit,
    onGenerateShareCode: (String) -> Unit,
    onImportShareCode: (String) -> Unit,
    onClearShareError: () -> Unit,
    onConfirmReplace: () -> Unit,
    onCancelReplace: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    var activeTab by remember { mutableIntStateOf(0) }
    var editingSubject by remember { mutableStateOf<SubjectItem?>(null) }
    var showSubjectDialog by remember { mutableStateOf(false) }
    var editingPeriod by remember { mutableStateOf<ClassPeriodItem?>(null) }
    var showPeriodDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = activeTab) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text("Mon–Sat Grid") },
                icon = { Icon(Icons.Rounded.CalendarViewWeek, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("tt_tab_grid"),
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text("AI Upload") },
                icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("tt_tab_ai_upload"),
            )
            Tab(
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                text = { Text("Batch Share") },
                icon = { Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("tt_tab_batch_share"),
            )
        }

        when (activeTab) {
            0 -> WeeklyGridTab(
                uiState = uiState,
                onSelectDay = onSelectDay,
                onMarkAttendance = onMarkAttendance,
                onAddSubject = { editingSubject = null; showSubjectDialog = true },
                onEditSubject = { editingSubject = it; showSubjectDialog = true },
                onAddPeriod = { editingPeriod = null; showPeriodDialog = true },
                onEditPeriod = { editingPeriod = it; showPeriodDialog = true },
            )
            1 -> TimetableAiUploadTab(
                uiState = uiState,
                onFileSelected = onFileSelected,
                onClearFile = onClearFile,
                onAnalyze = onAnalyzeUploaded,
                onUpdateDraft = onUpdateDraft,
                onRemoveDraft = onRemoveDraft,
                onDuplicateDraft = onDuplicateDraft,
                onAddBlankDraft = onAddBlankDraft,
                onImportGoogleServicesJson = onImportGoogleServicesJson,
                onOpenBatchShare = { activeTab = 2 },
                onApplyDrafts = onRequestApplyDrafts,
            )
            2 -> TimetableBatchShareTab(
                uiState = uiState,
                onGenerateCode = onGenerateShareCode,
                onImportCode = onImportShareCode,
                onClearError = onClearShareError,
                onCopyToast = onShowMessage,
            )
        }
    }

    if (showSubjectDialog) {
        SubjectEditorDialog(
            existing = editingSubject,
            onDismiss = { showSubjectDialog = false },
            onSave = onSaveSubject,
            onDelete = if (editingSubject != null) onDeleteSubject else null,
        )
    }

    if (showPeriodDialog) {
        PeriodEditorDialog(
            existing = editingPeriod,
            defaultDay = uiState.selectedDayOfWeek,
            subjects = uiState.subjects,
            onDismiss = { showPeriodDialog = false },
            onSave = onSavePeriod,
            onDelete = if (editingPeriod != null) onDeletePeriod else null,
        )
    }

    val pending = uiState.pendingReplace
    if (pending != null) {
        SafeReplaceReviewDialog(
            currentSubjectCount = uiState.subjects.size,
            currentPeriodCount = uiState.timetable.size,
            pending = pending,
            onConfirm = {
                onConfirmReplace()
                activeTab = 0
            },
            onDismiss = onCancelReplace,
        )
    }
}

@Composable
private fun WeeklyGridTab(
    uiState: ClassTrackUiState,
    onSelectDay: (Int) -> Unit,
    onMarkAttendance: (String, Boolean) -> Unit,
    onAddSubject: () -> Unit,
    onEditSubject: (SubjectItem) -> Unit,
    onAddPeriod: () -> Unit,
    onEditPeriod: (ClassPeriodItem) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val subjectsById = uiState.subjects.associateBy { it.id }
    val periods = uiState.timetable.filter { it.dayOfWeek == uiState.selectedDayOfWeek }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Legend + Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill("Theory", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                    StatusPill("Lab Block", semantic.successContainer, semantic.onSuccessContainer)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = onAddSubject,
                        modifier = Modifier.height(48.dp).testTag("add_subject_button"),
                    ) {
                        Icon(Icons.Rounded.Book, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Subject")
                    }
                    OutlinedButton(
                        onClick = onAddPeriod,
                        modifier = Modifier.height(48.dp).testTag("add_period_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Period")
                    }
                }
            }
        }

        // Day selector chips (Mon–Sat)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DayLabels.forEach { (dayNum, label) ->
                    val count = uiState.timetable.count { it.dayOfWeek == dayNum }
                    FilterChip(
                        selected = uiState.selectedDayOfWeek == dayNum,
                        onClick = { onSelectDay(dayNum) },
                        label = {
                            Text(
                                text = "$label ($count)",
                                fontWeight = if (uiState.selectedDayOfWeek == dayNum) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("day_chip_$label"),
                    )
                }
            }
        }

        // Empty day message
        if (periods.isEmpty()) {
            item {
                SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No classes scheduled for this day.", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Tap \"Period\" above to add one manually or switch to AI Upload to import your timetable.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(periods, key = { it.id }) { period ->
                val subject = subjectsById[period.subjectId] ?: return@items
                val isLab = period.isLab
                val cardBg = if (isLab) {
                    semantic.successContainer.copy(alpha = 0.28f)
                } else {
                    MaterialTheme.colorScheme.surface
                }
                val cardBorder = if (isLab) {
                    BorderStroke(1.5.dp, semantic.success.copy(alpha = 0.55f))
                } else {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = cardBg,
                    border = cardBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("period_card_${period.id}"),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.width(62.dp)) {
                                Text(
                                    text = period.startTime,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                                Text(
                                    text = period.endTime,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(if (period.isMergedBlock) 72.dp else 56.dp)
                                    .clip(CircleShape)
                                    .background(if (isLab) semantic.success else subject.color),
                            )
                            Spacer(modifier = Modifier.width(12.dp))

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    StatusPill(
                                        text = subject.code,
                                        containerColor = subject.color.copy(alpha = 0.14f),
                                        contentColor = subject.color,
                                    )
                                    StatusPill(
                                        text = if (period.isMergedBlock) "${period.periodType} · ${(period.durationMinutes / 60)}h+" else period.periodType,
                                        containerColor = if (isLab) semantic.successContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (isLab) semantic.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = subject.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(period.room.ifBlank { subject.room }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    val fac = period.facultyOverride.ifBlank { subject.instructor }
                                    if (fac.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(fac, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                            IconButton(
                                onClick = { onEditPeriod(period) },
                                modifier = Modifier.testTag("edit_period_${period.id}"),
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit period", modifier = Modifier.size(18.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onMarkAttendance(subject.id, true) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("tt_present_${period.id}"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = semantic.success),
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Present")
                            }
                            OutlinedButton(
                                onClick = { onMarkAttendance(subject.id, false) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("tt_absent_${period.id}"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = semantic.danger),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Absent")
                            }
                        }
                    }
                }
            }
        }

        // Editable Subject Directory strip at bottom
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Subjects (${uiState.subjects.size}) — tap to edit",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                uiState.subjects.forEach { sub ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, sub.color.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clickable { onEditSubject(sub) }
                            .testTag("subject_chip_${sub.code}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(sub.color),
                            )
                            Column {
                                Text(sub.code, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = "${sub.name} · ${sub.credits} cr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

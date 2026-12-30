package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DayLabels
import com.example.data.ExtractedPeriodDraft
import com.example.data.TimetableExtractionState
import com.example.data.UploadedTimetableFile
import com.example.data.dayName
import com.example.ui.ClassTrackUiState
import com.example.ui.components.StatusPill
import com.example.ui.components.SurfaceCard
import com.example.ui.theme.LocalSemanticColors

@Composable
fun TimetableAiUploadTab(
    uiState: ClassTrackUiState,
    onFileSelected: (UploadedTimetableFile) -> Unit,
    onClearFile: () -> Unit,
    onAnalyze: () -> Unit,
    onUpdateDraft: (ExtractedPeriodDraft) -> Unit,
    onRemoveDraft: (String) -> Unit,
    onDuplicateDraft: (String) -> Unit,
    onAddBlankDraft: () -> Unit,
    onImportGoogleServicesJson: (Uri) -> Unit,
    onOpenBatchShare: () -> Unit,
    onApplyDrafts: () -> Unit,
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current

    // Zero-permission Storage Access Framework picker supporting PDF, JPG, JPEG, PNG
    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onFileSelected(readFileInfo(context, uri))
        }
    }

    val firebaseJsonPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onImportGoogleServicesJson(uri)
        }
    }

    val file = uiState.uploadedFile
    val state = uiState.extractionState
    val aiReady = uiState.isFirebaseAiReady

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val sideBySide = maxWidth >= 820.dp && file != null

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Upload dropzone / picker card
            if (file == null) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                documentPicker.launch(arrayOf("application/pdf", "image/jpeg", "image/png", "image/jpg"))
                            }
                            .testTag("upload_timetable_dropzone"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp, horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.UploadFile,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                            Text(
                                text = "Upload College Timetable",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Supports PDF, JPG, JPEG, PNG. Gemini Vision extracts merged 2–3h lab blocks, rooms, faculty & weekdays into an editable preview.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    documentPicker.launch(arrayOf("application/pdf", "image/jpeg", "image/png", "image/jpg"))
                                },
                                modifier = Modifier.height(48.dp).testTag("pick_timetable_file_button"),
                            ) {
                                Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Choose PDF or Image")
                            }
                        }
                    }
                }
            } else if (sideBySide) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        UploadedPreviewCard(
                            file = file,
                            state = state,
                            aiReady = aiReady,
                            onReplaceFile = {
                                documentPicker.launch(arrayOf("application/pdf", "image/jpeg", "image/png", "image/jpg"))
                            },
                            onClearFile = onClearFile,
                            onAnalyze = onAnalyze,
                            onConnectFirebase = {
                                firebaseJsonPicker.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            modifier = Modifier.weight(0.95f),
                        )
                        Column(
                            modifier = Modifier.weight(1.25f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ExtractionPanel(
                                state = state,
                                aiReady = aiReady,
                                onAnalyze = onAnalyze,
                                onConnectFirebase = {
                                    firebaseJsonPicker.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                onOpenBatchShare = onOpenBatchShare,
                                onUpdateDraft = onUpdateDraft,
                                onRemoveDraft = onRemoveDraft,
                                onDuplicateDraft = onDuplicateDraft,
                                onAddBlankDraft = onAddBlankDraft,
                                onApplyDrafts = onApplyDrafts,
                                semantic = semantic,
                            )
                        }
                    }
                }
            } else {
                item {
                    UploadedPreviewCard(
                        file = file,
                        state = state,
                        aiReady = aiReady,
                        onReplaceFile = {
                            documentPicker.launch(arrayOf("application/pdf", "image/jpeg", "image/png", "image/jpg"))
                        },
                        onClearFile = onClearFile,
                        onAnalyze = onAnalyze,
                        onConnectFirebase = {
                            firebaseJsonPicker.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    ExtractionPanel(
                        state = state,
                        aiReady = aiReady,
                        onAnalyze = onAnalyze,
                        onConnectFirebase = {
                            firebaseJsonPicker.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        onOpenBatchShare = onOpenBatchShare,
                        onUpdateDraft = onUpdateDraft,
                        onRemoveDraft = onRemoveDraft,
                        onDuplicateDraft = onDuplicateDraft,
                        onAddBlankDraft = onAddBlankDraft,
                        onApplyDrafts = onApplyDrafts,
                        semantic = semantic,
                    )
                }
            }
        }
    }
}

@Composable
private fun UploadedPreviewCard(
    file: UploadedTimetableFile,
    state: TimetableExtractionState,
    aiReady: Boolean,
    onReplaceFile: () -> Unit,
    onClearFile: () -> Unit,
    onAnalyze: () -> Unit,
    onConnectFirebase: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SurfaceCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${if (file.isPdf) "PDF Document" else "Image"} · ${file.formattedSize}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onClearFile, modifier = Modifier.testTag("clear_upload_button")) {
                Icon(Icons.Outlined.Close, contentDescription = "Remove uploaded file")
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (file.isPdf) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PictureAsPdf,
                        contentDescription = "PDF preview",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("PDF ready for Gemini multimodal parsing", style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            AsyncImage(
                model = Uri.parse(file.uriString),
                contentDescription = "Uploaded timetable image preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = if (aiReady) onAnalyze else onConnectFirebase,
                enabled = state !is TimetableExtractionState.Analyzing,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("extract_with_gemini_button"),
            ) {
                if (state is TimetableExtractionState.Analyzing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Icon(
                        imageVector = if (aiReady) Icons.Rounded.AutoAwesome else Icons.Outlined.UploadFile,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    when {
                        state is TimetableExtractionState.Analyzing -> "Extracting..."
                        aiReady -> "Extract with AI"
                        else -> "Connect AI Config"
                    }
                )
            }
            OutlinedButton(
                onClick = onReplaceFile,
                enabled = state !is TimetableExtractionState.Analyzing,
                modifier = Modifier.height(48.dp),
            ) {
                Text("Swap")
            }
        }
    }
}

@Composable
private fun ExtractionPanel(
    state: TimetableExtractionState,
    aiReady: Boolean,
    onAnalyze: () -> Unit,
    onConnectFirebase: () -> Unit,
    onOpenBatchShare: () -> Unit,
    onUpdateDraft: (ExtractedPeriodDraft) -> Unit,
    onRemoveDraft: (String) -> Unit,
    onDuplicateDraft: (String) -> Unit,
    onAddBlankDraft: () -> Unit,
    onApplyDrafts: () -> Unit,
    semantic: com.example.ui.theme.SemanticColors,
) {
    when (state) {
        is TimetableExtractionState.Idle -> {
            if (!aiReady) {
                SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusPill(
                            text = "Setup Needed",
                            containerColor = semantic.warningContainer,
                            contentColor = semantic.onWarningContainer,
                        )
                        Text("AI Config Not Bundled", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "This APK was built without google-services.json. Import it once to unlock AI extraction, use Batch Share from the AI Studio preview, or enter periods right beside your file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onAddBlankDraft,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("manual_draft_fallback_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Manual Editor")
                        }
                        OutlinedButton(
                            onClick = onOpenBatchShare,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("jump_batch_share_button"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Batch Code")
                        }
                    }
                }
            } else {
                SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Ready to Extract", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Tap \"Extract with AI\" to detect weekdays, start/end times, merged 2–3 hour lab blocks, faculty names, and rooms as editable rows.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onAddBlankDraft,
                        modifier = Modifier.height(48.dp).testTag("manual_draft_fallback_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Or Add Draft Manually")
                    }
                }
            }
        }

        is TimetableExtractionState.Analyzing -> {
            SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                    Column {
                        Text("Analyzing Timetable", style = MaterialTheme.typography.titleMedium)
                        Text(state.stageLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        is TimetableExtractionState.Error -> {
            SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = semantic.danger)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Extraction Needed Attention", style = MaterialTheme.typography.titleSmall, color = semantic.danger)
                        Text(state.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "Your uploaded file remains visible so you can enter periods manually right beside it.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = if (aiReady) onAnalyze else onConnectFirebase,
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text(if (aiReady) "Retry AI" else "Connect AI")
                    }
                    OutlinedButton(
                        onClick = onAddBlankDraft,
                        modifier = Modifier.height(48.dp).testTag("fallback_add_manual_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Manual Editor")
                    }
                }
            }
        }

        is TimetableExtractionState.PreviewReady -> {
            SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = semantic.success, modifier = Modifier.size(18.dp))
                            Text("Editable Preview (${state.drafts.size} classes)", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "${state.summaryNote} · Model: ${state.modelUsed}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onApplyDrafts,
                        enabled = state.drafts.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("confirm_extracted_timetable_button"),
                    ) {
                        Text("Review & Save Schedule")
                    }
                    OutlinedButton(
                        onClick = onAddBlankDraft,
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.drafts.forEach { draft ->
                    DraftPeriodCard(
                        draft = draft,
                        onUpdate = onUpdateDraft,
                        onDuplicate = { onDuplicateDraft(draft.id) },
                        onRemove = { onRemoveDraft(draft.id) },
                        semantic = semantic,
                    )
                }
            }
        }
    }
}

@Composable
private fun DraftPeriodCard(
    draft: ExtractedPeriodDraft,
    onUpdate: (ExtractedPeriodDraft) -> Unit,
    onDuplicate: () -> Unit,
    onRemove: () -> Unit,
    semantic: com.example.ui.theme.SemanticColors,
) {
    SurfaceCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusPill(
                    text = dayName(draft.dayOfWeek).take(3),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                StatusPill(
                    text = if (draft.isMergedLab) "Merged Lab" else draft.periodType,
                    containerColor = if (draft.periodType.equals("Lab", true)) semantic.successContainer else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (draft.periodType.equals("Lab", true)) semantic.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDuplicate, modifier = Modifier.testTag("duplicate_draft_button")) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate to next day", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Delete extracted row", tint = semantic.danger, modifier = Modifier.size(18.dp))
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = draft.subjectCode,
                onValueChange = { onUpdate(draft.copy(subjectCode = it.uppercase())) },
                label = { Text("Code") },
                singleLine = true,
                modifier = Modifier.weight(0.9f),
            )
            OutlinedTextField(
                value = draft.subjectName,
                onValueChange = { onUpdate(draft.copy(subjectName = it)) },
                label = { Text("Subject Name") },
                singleLine = true,
                modifier = Modifier.weight(1.6f),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = draft.startTime,
                onValueChange = { onUpdate(draft.copy(startTime = it)) },
                label = { Text("Start") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = draft.endTime,
                onValueChange = { onUpdate(draft.copy(endTime = it)) },
                label = { Text("End") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = draft.room,
                onValueChange = { onUpdate(draft.copy(room = it)) },
                label = { Text("Room") },
                singleLine = true,
                modifier = Modifier.weight(1.2f),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = draft.facultyName,
            onValueChange = { onUpdate(draft.copy(facultyName = it)) },
            label = { Text("Faculty") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            DayLabels.forEach { (num, label) ->
                FilterChip(
                    selected = draft.dayOfWeek == num,
                    onClick = { onUpdate(draft.copy(dayOfWeek = num)) },
                    label = { Text(label) },
                )
            }
            listOf("Lecture", "Lab", "Tutorial").forEach { t ->
                FilterChip(
                    selected = draft.periodType.equals(t, true),
                    onClick = { onUpdate(draft.copy(periodType = t, isMergedLab = t == "Lab")) },
                    label = { Text(t) },
                )
            }
        }
    }
}

@Composable
fun TimetableBatchShareTab(
    uiState: ClassTrackUiState,
    onGenerateCode: (String) -> Unit,
    onImportCode: (String) -> Unit,
    onClearError: () -> Unit,
    onCopyToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    var sectionPrefix by remember { mutableStateOf("EEVLSIDT-25") }
    var importInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Generate Batch Share Code
        item {
            SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Share Your Verified Timetable", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Generate a unique batch code so classmates in your section can clone all ${uiState.subjects.size} subjects and ${uiState.timetable.size} periods in one tap.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = sectionPrefix,
                        onValueChange = { sectionPrefix = it.uppercase() },
                        label = { Text("Dept / Sem Prefix") },
                        placeholder = { Text("e.g. ECE-S4") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("share_prefix_input"),
                    )
                    Button(
                        onClick = { onGenerateCode(sectionPrefix) },
                        enabled = !uiState.isSharingBusy,
                        modifier = Modifier.height(52.dp).testTag("generate_share_code_button"),
                    ) {
                        Text("Generate")
                    }
                }

                if (uiState.activeShareCode != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = semantic.successContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, semantic.success.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("ACTIVE BATCH CODE", style = MaterialTheme.typography.labelSmall, color = semantic.onSuccessContainer)
                                Text(
                                    text = uiState.activeShareCode,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = semantic.onSuccessContainer,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    copyToClipboard(context, uiState.activeShareCode)
                                    onCopyToast("Copied ${uiState.activeShareCode}")
                                },
                                modifier = Modifier.height(48.dp).testTag("copy_share_code_button"),
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy")
                            }
                        }
                    }
                }
                if (uiState.shareError != null && uiState.activeShareCode != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(uiState.shareError, color = semantic.warning, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Import / Clone by Code
        item {
            SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.GroupAdd, contentDescription = null, tint = semantic.success)
                    Text("Import by Share Code", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Enter a classmate's code to preview and safely clone their timetable into your semester hub.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = importInput,
                        onValueChange = { importInput = it.uppercase(); onClearError() },
                        label = { Text("Share Code (e.g. EEVLSIDT-25)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("import_share_code_input"),
                    )
                    Button(
                        onClick = { onImportCode(importInput) },
                        enabled = !uiState.isSharingBusy,
                        modifier = Modifier.height(52.dp).testTag("import_share_code_button"),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
                if (uiState.shareError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(uiState.shareError, color = semantic.danger, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Available Batch Timetables
        item {
            Text(
                text = "Available Batch Codes",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        items(uiState.sharedBundles, key = { it.shareCode }) { bundle ->
            SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(
                                text = bundle.shareCode,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            if (bundle.isOwnGenerated) {
                                StatusPill(
                                    text = "Yours",
                                    containerColor = semantic.successContainer,
                                    contentColor = semantic.onSuccessContainer,
                                )
                            }
                        }
                        Text(bundle.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${bundle.subjects.size} subjects · ${bundle.periods.size} classes · ${bundle.createdByName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = { onImportCode(bundle.shareCode) },
                        modifier = Modifier.height(48.dp).testTag("clone_bundle_${bundle.shareCode}"),
                    ) {
                        Text("Clone")
                    }
                }
            }
        }
    }
}

private fun readFileInfo(context: Context, uri: Uri): UploadedTimetableFile {
    var name = "timetable_upload"
    var size = 0L
    val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
        }
    }
    return UploadedTimetableFile(
        uriString = uri.toString(),
        displayName = name,
        mimeType = mime,
        sizeBytes = size,
    )
}

private fun copyToClipboard(context: Context, value: String) {
    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cb.setPrimaryClip(ClipData.newPlainText("ClassTrack Share Code", value))
}

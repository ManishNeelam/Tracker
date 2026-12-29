package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AttendanceHealth
import com.example.data.DailyAttendanceStatus
import com.example.ui.ClassTrackUiState
import com.example.ui.components.AttendanceRingChart
import com.example.ui.components.StatusPill
import com.example.ui.components.SubjectAttendanceBarChart
import com.example.ui.components.SurfaceCard
import com.example.ui.theme.LocalSemanticColors

@Composable
fun AttendanceScreen(
    uiState: ClassTrackUiState,
    onTargetChange: (Int) -> Unit,
    onLogSubjectAttendance: (String, DailyAttendanceStatus) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val subjects = uiState.effectiveSubjects
    val minTarget = uiState.targetAttendancePct

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Overall Standing + Customizable Minimum Target Slider
        item {
            SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AttendanceRingChart(
                        percentage = uiState.overallAttendancePct,
                        targetPct = minTarget,
                        size = 94.dp,
                        strokeWidth = 9.dp,
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Safe-Skip Calculator", style = MaterialTheme.typography.titleLarge)
                        val totalAttended = subjects.sumOf { it.attended }
                        val totalHeld = subjects.sumOf { it.total }
                        val totalCancelled = subjects.sumOf { it.cancelledCount }
                        Text(
                            text = "$totalAttended / $totalHeld held · $totalCancelled cancelled (excl.)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        StatusPill(
                            text = if (uiState.atRiskSubjectsCount == 0) "All Safe (≥$minTarget%)" else "${uiState.atRiskSubjectsCount} Critical (<$minTarget%)",
                            containerColor = if (uiState.atRiskSubjectsCount == 0) semantic.successContainer else semantic.dangerContainer,
                            contentColor = if (uiState.atRiskSubjectsCount == 0) semantic.onSuccessContainer else semantic.onDangerContainer,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Minimum Target", style = MaterialTheme.typography.labelLarge)
                    StatusPill(
                        text = "$minTarget%",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Slider(
                    value = minTarget.toFloat(),
                    onValueChange = { onTargetChange(it.toInt()) },
                    valueRange = 50f..95f,
                    steps = 8,
                    modifier = Modifier.fillMaxWidth().testTag("attendance_target_slider"),
                )
            }
        }

        // Comparative Bar Chart
        item {
            SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text("Subject Breakdown", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Live comparison against your $minTarget% minimum threshold",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                SubjectAttendanceBarChart(
                    subjects = subjects,
                    targetPct = minTarget,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Subject-wise Safe-Skip Cards
        items(subjects, key = { it.id }) { subject ->
            val pct = subject.percentage
            val health = subject.healthFor(minTarget)
            val (badgeBg, badgeFg) = when (health) {
                AttendanceHealth.SAFE -> semantic.successContainer to semantic.onSuccessContainer
                AttendanceHealth.WARNING -> semantic.warningContainer to semantic.onWarningContainer
                AttendanceHealth.CRITICAL -> semantic.dangerContainer to semantic.onDangerContainer
            }
            val guidanceColor = when (health) {
                AttendanceHealth.SAFE -> semantic.success
                AttendanceHealth.WARNING -> semantic.warning
                AttendanceHealth.CRITICAL -> semantic.danger
            }

            SurfaceCard(modifier = Modifier.fillMaxWidth().testTag("att_card_${subject.id}")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(subject.color),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(subject.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${subject.code} · ${subject.attended}/${subject.total} (${subject.cancelledCount} cancelled)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    StatusPill(text = "${health.label} · $pct%", containerColor = badgeBg, contentColor = badgeFg)
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (pct >= minTarget) {
                        "Safe to skip: ${subject.safeSkipsFor(minTarget)} classes"
                    } else {
                        "Must attend: ${subject.classesNeededFor(minTarget)} consecutive classes"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = guidanceColor,
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Button(
                        onClick = { onLogSubjectAttendance(subject.id, DailyAttendanceStatus.ATTENDED) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("att_present_${subject.id}"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = semantic.success),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Attended")
                    }
                    OutlinedButton(
                        onClick = { onLogSubjectAttendance(subject.id, DailyAttendanceStatus.ABSENT) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("att_absent_${subject.id}"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = semantic.danger),
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Absent")
                    }
                    OutlinedButton(
                        onClick = { onLogSubjectAttendance(subject.id, DailyAttendanceStatus.CANCELLED) },
                        modifier = Modifier.height(48.dp).testTag("att_cancelled_${subject.id}"),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = "Log cancelled class", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

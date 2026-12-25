package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.DropdownSelector
import com.example.ui.components.GateCard
import com.example.ui.components.formatInt
import com.example.ui.theme.IbmPlexMono
import com.example.ui.theme.LocalGateColors
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun StudyPlannerScreen(
    studyPlan: StudyPlanConfig,
    audit: AuditReport,
    reports: List<QuestionReport>,
    todayAnsweredCount: Int,
    onUpdateStudyPlan: (StudyPlanConfig) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Result<Unit>,
    onJumpToQuestion: (String) -> Unit,
    onStartTopicPractice: (String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val sem = LocalGateColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var newTaskTitle by remember { mutableStateOf("") }
    var newTaskDomain by remember { mutableStateOf("ece_core") }
    var newTaskCount by remember { mutableStateOf("20") }
    var pasteJson by remember { mutableStateOf("") }
    var importMsg by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val daysRemaining = remember(studyPlan.targetDate) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val targetMs = runCatching { sdf.parse(studyPlan.targetDate)?.time }.getOrNull() ?: System.currentTimeMillis()
        ((targetMs - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0L)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val json = onExportJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onShowToast("Backup JSON saved")
            }.onFailure {
                onShowToast("Could not save backup file")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() } ?: ""
            }.onSuccess { content ->
                val res = onImportJson(content)
                importMsg = res.fold(
                    onSuccess = { true to "Backup restored successfully!" },
                    onFailure = { false to (it.message ?: "Invalid backup JSON.") }
                )
            }.onFailure {
                importMsg = false to "Failed to read backup file."
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Planner Header & Targets
        item {
            GateCard {
                Text("Study Planner & Goal Tracker", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = sem.surfaceMuted,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text("Target Countdown", style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
                            Text("$daysRemaining Days", style = MaterialTheme.typography.titleMedium.copy(fontFamily = IbmPlexMono, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Surface(
                        color = sem.surfaceMuted,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text("Today's Progress", style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
                            Text("$todayAnsweredCount / ${studyPlan.dailyQuestionGoal} Q", style = MaterialTheme.typography.titleMedium.copy(fontFamily = IbmPlexMono, fontWeight = FontWeight.Bold), color = sem.success)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                DropdownSelector(
                    label = "Target Examination",
                    selectedLabel = studyPlan.targetExam,
                    options = listOf(
                        "GATE ECE" to "GATE ECE (Core Focus)",
                        "Core ECE Placements" to "Core ECE & Semiconductor Placements",
                        "GATE + PSU + Placements" to "GATE ECE + PSU + Placements",
                        "IT & Software Placements" to "IT & Software Placements"
                    ),
                    onSelect = { onUpdateStudyPlan(studyPlan.copy(targetExam = it)) }
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = studyPlan.dailyQuestionGoal.toString(),
                        onValueChange = { v ->
                            val num = v.filter(Char::isDigit).toIntOrNull()
                            if (num != null && num in 1..500) onUpdateStudyPlan(studyPlan.copy(dailyQuestionGoal = num))
                        },
                        label = { Text("Daily Q Goal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = studyPlan.dailyStudyMinutesGoal.toString(),
                        onValueChange = { v ->
                            val num = v.filter(Char::isDigit).toIntOrNull()
                            if (num != null && num in 1..720) onUpdateStudyPlan(studyPlan.copy(dailyStudyMinutesGoal = num))
                        },
                        label = { Text("Daily Minutes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Add Study Task
        item {
            GateCard {
                Text("Add Study Task", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newTaskTitle,
                    onValueChange = { newTaskTitle = it },
                    placeholder = { Text("e.g., Solve 25 Root Locus MCQs") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownSelector(
                        label = "Domain",
                        selectedLabel = SubjectDomain.fromKey(newTaskDomain).shortLabel,
                        options = SubjectDomain.entries.map { it.key to it.label },
                        onSelect = { newTaskDomain = it },
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = newTaskCount,
                        onValueChange = { newTaskCount = it.filter(Char::isDigit) },
                        label = { Text("Target Q") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (newTaskTitle.isNotBlank()) {
                            val t = StudyTask(
                                id = "task_${System.currentTimeMillis()}",
                                title = newTaskTitle.trim(),
                                domain = newTaskDomain,
                                targetQuestions = newTaskCount.toIntOrNull() ?: 20,
                                completed = false,
                                dueDate = GateStorage.getTodayIso()
                            )
                            onUpdateStudyPlan(studyPlan.copy(tasks = listOf(t) + studyPlan.tasks))
                            newTaskTitle = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add to Schedule")
                }
            }
        }

        // Active Study Tasks
        items(studyPlan.tasks, key = { it.id }) { task ->
            GateCard(contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            onUpdateStudyPlan(
                                studyPlan.copy(
                                    tasks = studyPlan.tasks.map {
                                        if (it.id == task.id) it.copy(completed = !it.completed) else it
                                    }
                                )
                            )
                        }
                    ) {
                        Icon(
                            imageVector = if (task.completed) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                            contentDescription = "Toggle task",
                            tint = if (task.completed) sem.success else sem.mutedText
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                onUpdateStudyPlan(
                                    studyPlan.copy(
                                        tasks = studyPlan.tasks.map {
                                            if (it.id == task.id) it.copy(completed = !it.completed) else it
                                        }
                                    )
                                )
                            }
                    ) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleSmall,
                            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                        )
                        Text(
                            "${SubjectDomain.fromKey(task.domain).shortLabel} · ${task.targetQuestions} Q · ${task.dueDate}",
                            style = MaterialTheme.typography.labelSmall,
                            color = sem.mutedText
                        )
                    }
                    if (!task.topic.isNullOrBlank()) {
                        TextButton(
                            onClick = { onStartTopicPractice(task.topic) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Start") }
                    }
                    IconButton(
                        onClick = {
                            onUpdateStudyPlan(studyPlan.copy(tasks = studyPlan.tasks.filter { it.id != task.id }))
                        }
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete task", tint = sem.mutedText)
                    }
                }
            }
        }

        // Backup & Restore (compatible with original web app JSON!)
        item {
            GateCard {
                Text("Data Backup & Restore", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Export or restore your answers, bookmarks, notes, exam history, and study plans in JSON format (100% compatible with the web version).",
                    style = MaterialTheme.typography.bodySmall,
                    color = sem.mutedText
                )
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { exportLauncher.launch("gate_ece_backup_${GateStorage.getTodayIso()}.json") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export")
                    }
                    FilledTonalButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import")
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(onExportJson()))
                        onShowToast("Backup JSON copied to clipboard")
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Backup JSON")
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = pasteJson,
                    onValueChange = { pasteJson = it },
                    label = { Text("Paste Backup JSON") },
                    placeholder = { Text("{\"version\":2,\"answers\":{...}}") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                FilledTonalButton(
                    onClick = {
                        if (pasteJson.isNotBlank()) {
                            val res = onImportJson(pasteJson)
                            importMsg = res.fold(
                                onSuccess = {
                                    pasteJson = ""
                                    true to "JSON restored successfully!"
                                },
                                onFailure = { false to (it.message ?: "Invalid JSON.") }
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Restore from Pasted JSON") }
                importMsg?.let { (ok, msg) ->
                    Spacer(Modifier.height(8.dp))
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = if (ok) sem.success else sem.danger)
                }
            }
        }

        // Question Bank Integrity Audit
        item {
            GateCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Question Bank Audit", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (audit.isHealthy) "✓ Verified" else "Check",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (audit.isHealthy) sem.success else sem.warning
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AuditMiniBox("Part 1", formatInt(audit.part1Count), Modifier.weight(1f))
                    AuditMiniBox("Part 2", formatInt(audit.part2Count), Modifier.weight(1f))
                    AuditMiniBox("Unique", formatInt(audit.uniqueStemsCount), Modifier.weight(1f))
                    AuditMiniBox("Valid Ans", formatInt(audit.validAnsCount), Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "${formatInt(audit.totalCount)} total questions loaded (${audit.duplicateStemsCount} duplicate stems).",
                    style = MaterialTheme.typography.bodySmall,
                    color = sem.mutedText
                )
                if (reports.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Flagged Questions (${reports.size})", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    reports.forEach { r ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = sem.warningContainer,
                            border = BorderStroke(1.dp, sem.warning.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable { onJumpToQuestion(r.questionId) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${r.questionId} · ${r.reason}: ${r.comment.ifBlank { "Flagged" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("Open →", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditMiniBox(label: String, value: String, modifier: Modifier = Modifier) {
    val sem = LocalGateColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = sem.surfaceMuted,
        modifier = modifier
    ) {
        Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
            Text(value, style = MaterialTheme.typography.labelLarge.copy(fontFamily = IbmPlexMono, fontWeight = FontWeight.Bold))
        }
    }
}

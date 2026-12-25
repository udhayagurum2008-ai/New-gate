package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.IbmPlexMono
import com.example.ui.theme.LocalGateColors
import kotlin.math.roundToLong

@Composable
fun ExamSimulationSection(
    examState: ExamSessionState,
    filteredCount: Int,
    onUpdateSetup: (String?, Int?, Int?, String?) -> Unit,
    onStartExam: () -> Unit,
    onSelectOption: (String, Int?) -> Unit,
    onToggleMark: (String) -> Unit,
    onSetIndex: (Int) -> Unit,
    onSetStatus: (ExamStatus) -> Unit,
    onFinishExam: () -> Unit
) {
    val sem = LocalGateColors.current
    val scheme = GateEngine.EXAM_MARKING_SCHEMES.firstOrNull { it.id == examState.selectedSchemeId }
        ?: GateEngine.EXAM_MARKING_SCHEMES.first()
    var showPalette by remember { mutableStateOf(false) }

    when (examState.status) {
        ExamStatus.SETUP -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    GateCard(contentPadding = PaddingValues(18.dp)) {
                        Text("Configure Timed Exam Simulation", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Simulate real test conditions with answer-changing, review palette, and transparent marking rules.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = sem.mutedText
                        )
                        Spacer(Modifier.height(16.dp))
                        DropdownSelector(
                            label = "Question Pool",
                            selectedLabel = when (examState.poolMode) {
                                "ece_gate" -> "GATE ECE Core + Math + Aptitude"
                                "placement_full" -> "Core & IT Placement Pool"
                                else -> "Current Filtered Pool (${formatInt(filteredCount)})"
                            },
                            options = listOf(
                                "all_filtered" to "Current Filtered Pool (${formatInt(filteredCount)})",
                                "ece_gate" to "GATE ECE Core + Engineering Math",
                                "placement_full" to "Core & IT Placement Assessment Pool"
                            ),
                            onSelect = { onUpdateSetup(it, null, null, null) }
                        )
                        Spacer(Modifier.height(10.dp))
                        DropdownSelector(
                            label = "Questions & Duration",
                            selectedLabel = "${examState.questionCount} Q — ${examState.durationMinutes} min",
                            options = listOf(
                                15 to "15 Questions — 20 Minutes (Sprint)",
                                30 to "30 Questions — 45 Minutes (Subject Test)",
                                65 to "65 Questions — 180 Minutes (Full Mock)"
                            ),
                            onSelect = { count ->
                                val mins = when (count) {
                                    15 -> 20
                                    30 -> 45
                                    else -> 180
                                }
                                onUpdateSetup(null, count, mins, null)
                            }
                        )
                        Spacer(Modifier.height(14.dp))
                        Text("Marking Scheme", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(8.dp))
                        GateEngine.EXAM_MARKING_SCHEMES.forEach { s ->
                            val active = s.id == examState.selectedSchemeId
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) MaterialTheme.colorScheme.primary else sem.subtleBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable { onUpdateSetup(null, null, null, s.id) }
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(s.name, style = MaterialTheme.typography.titleSmall)
                                    Text(s.description, style = MaterialTheme.typography.bodySmall, color = sem.mutedText)
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = onStartExam,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Start Timed Examination")
                        }
                    }
                }
            }
        }

        ExamStatus.RUNNING -> {
            val q = examState.questions.getOrNull(examState.currentIndex) ?: return
            val negDisp = (scheme.negativeMarks * 100.0).roundToLong() / 100.0
            val letters = listOf("A", "B", "C", "D")
            val isMarked = examState.markedReview.contains(q.id)

            Column(modifier = Modifier.fillMaxSize()) {
                // Live Timer Header
                Surface(
                    color = sem.warningContainer,
                    border = BorderStroke(1.dp, sem.warning.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Timer, contentDescription = null, tint = sem.warning, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Time Left: ${GateEngine.formatTimer(examState.remainingSec)}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = IbmPlexMono),
                                color = sem.warning
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(onClick = { showPalette = true }) {
                                Icon(Icons.Default.GridView, contentDescription = "Open question palette")
                            }
                            Button(
                                onClick = { onSetStatus(ExamStatus.REVIEW_CONFIRM) },
                                colors = ButtonDefaults.buttonColors(containerColor = sem.success),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Submit") }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        GateCard {
                            Text(
                                text = "Question ${examState.currentIndex + 1} of ${examState.questions.size} · ${q.topic} · +${scheme.correctMarks} / −$negDisp",
                                style = MaterialTheme.typography.labelSmall,
                                color = sem.mutedText
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = q.q,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(Modifier.height(14.dp))
                            q.opts.forEachIndexed { idx, opt ->
                                val selected = examState.selections[q.id] == idx
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else sem.subtleBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .heightIn(min = 52.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectOption(q.id, idx) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (selected) MaterialTheme.colorScheme.primary else sem.surfaceMuted),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                letters.getOrElse(idx) { "${idx + 1}" },
                                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = IbmPlexMono),
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(opt, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onToggleMark(q.id) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Text(if (isMarked) "★ Marked" else "Mark Review", maxLines = 1)
                                }
                                TextButton(
                                    onClick = { onSelectOption(q.id, null) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Clear") }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onSetIndex(examState.currentIndex - 1) },
                                    enabled = examState.currentIndex > 0,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("← Previous") }
                                Button(
                                    onClick = {
                                        if (examState.currentIndex < examState.questions.lastIndex) {
                                            onSetIndex(examState.currentIndex + 1)
                                        } else {
                                            onSetStatus(ExamStatus.REVIEW_CONFIRM)
                                        }
                                    },
                                    modifier = Modifier.weight(1.3f).heightIn(min = 48.dp)
                                ) {
                                    Text(if (examState.currentIndex < examState.questions.lastIndex) "Save & Next →" else "Review →")
                                }
                            }
                        }
                    }
                }
            }

            if (showPalette) {
                AlertDialog(
                    onDismissRequest = { showPalette = false },
                    title = { Text("Question Palette") },
                    text = {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(5),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.height(300.dp)
                        ) {
                            itemsIndexed(examState.questions) { idx, itemQ ->
                                val answered = examState.selections[itemQ.id] != null
                                val marked = examState.markedReview.contains(itemQ.id)
                                val bg = when {
                                    answered && marked -> sem.purple
                                    marked -> sem.warning
                                    answered -> sem.success
                                    else -> sem.surfaceMuted
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = bg,
                                    border = if (idx == examState.currentIndex) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                                    modifier = Modifier.height(48.dp).clickable {
                                        onSetIndex(idx)
                                        showPalette = false
                                    }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("${idx + 1}", color = if (answered || marked) Color.White else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge.copy(fontFamily = IbmPlexMono))
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showPalette = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
                    }
                )
            }
        }

        ExamStatus.REVIEW_CONFIRM -> {
            val answeredCount = examState.selections.values.count { it != null }
            val unanswered = examState.questions.size - answeredCount
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
                GateCard(contentPadding = PaddingValues(20.dp)) {
                    Text("Review Before Final Submission", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReviewStatBox("Answered", "$answeredCount", sem.success, Modifier.weight(1f))
                        ReviewStatBox("Unanswered", "$unanswered", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                        ReviewStatBox("Marked", "${examState.markedReview.size}", sem.warning, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { onSetStatus(ExamStatus.RUNNING) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Return")
                        }
                        Button(
                            onClick = onFinishExam,
                            colors = ButtonDefaults.buttonColors(containerColor = sem.success),
                            modifier = Modifier.weight(1.3f).heightIn(min = 48.dp)
                        ) { Text("Confirm & Submit") }
                    }
                }
            }
        }

        ExamStatus.COMPLETED -> {
            val res = examState.lastResult ?: return
            val letters = listOf("A", "B", "C", "D")
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GateCard {
                        Text("${res.title} · ${res.mode}", style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
                        Spacer(Modifier.height(4.dp))
                        Text("Examination Scorecard", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ReviewStatBox("Score", "${res.score}/${res.maxScore}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            ReviewStatBox("Accuracy", "${res.accuracy}%", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ReviewStatBox("Correct", "✓${res.correct}", sem.success, Modifier.weight(1f))
                            ReviewStatBox("Wrong", "✗${res.wrong}", sem.danger, Modifier.weight(1f))
                            ReviewStatBox("Time", GateEngine.formatTimer(res.durationSec), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = { onSetStatus(ExamStatus.SETUP) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text("Start Another Mock Exam")
                        }
                    }
                }
                item {
                    Text("Detailed Solution Review", style = MaterialTheme.typography.titleMedium)
                }
                itemsIndexed(examState.questions) { idx, q ->
                    val sel = examState.selections[q.id]
                    val ok = sel == q.ans
                    val statusColor = when {
                        sel == null -> sem.mutedText
                        ok -> sem.success
                        else -> sem.danger
                    }
                    GateCard(contentPadding = PaddingValues(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Q${idx + 1} · ${q.id} · ${q.topic}", style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
                            Text(
                                when {
                                    sel == null -> "Unattempted"
                                    ok -> "✓ Correct"
                                    else -> "✗ Incorrect"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(q.q, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        Text("Your answer: ${if (sel != null) "${letters.getOrElse(sel) { "" }}. ${q.opts[sel]}" else "Not Attempted"}", style = MaterialTheme.typography.bodySmall)
                        Text("Correct: ${letters.getOrElse(q.ans) { "" }}. ${q.opts[q.ans]}", style = MaterialTheme.typography.bodySmall, color = sem.success)
                        Spacer(Modifier.height(6.dp))
                        Text("Solution: ${q.sol}", style = MaterialTheme.typography.bodySmall, color = sem.mutedText)
                        Text("Formula: ${q.form}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewStatBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val sem = LocalGateColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = sem.surfaceMuted.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, sem.subtleBorder),
        modifier = modifier
    ) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = IbmPlexMono, fontWeight = FontWeight.Bold), color = color)
        }
    }
}

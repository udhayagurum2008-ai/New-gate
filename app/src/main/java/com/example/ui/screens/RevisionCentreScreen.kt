package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.GateCard
import com.example.ui.theme.IbmPlexMono
import com.example.ui.theme.LocalGateColors

private enum class RevisionBucket(val label: String) {
    DUE("Due"),
    INCORRECT("Wrong"),
    REPEATED("Repeated"),
    BOOKMARKS("Saved"),
    NOTES("Notes"),
    LISTS("Lists")
}

@Composable
fun RevisionCentreScreen(
    allQuestions: List<EnrichedQuestion>,
    questionsById: Map<String, EnrichedQuestion>,
    storage: PlatformStorageData,
    onJumpToQuestion: (String) -> Unit,
    onLaunchRevisionFilter: (StatusFilter, String?) -> Unit,
    onCreateList: (String, String) -> Unit,
    onDeleteList: (String) -> Unit,
    onIncrementRevisionSession: () -> Unit
) {
    val sem = LocalGateColors.current
    var activeBucket by remember { mutableStateOf(RevisionBucket.DUE) }
    var newListName by remember { mutableStateOf("") }
    var newListDesc by remember { mutableStateOf("") }

    val answers = storage.answers
    val dueQuestions = remember(allQuestions, answers) {
        allQuestions.filter { GateEngine.isQuestionDueForRevision(answers[it.id]) }
    }
    val incorrectQuestions = remember(allQuestions, answers) {
        allQuestions.filter {
            val a = answers[it.id]
            a != null && !a.correct && a.selected != null
        }
    }
    val repeatedQuestions = remember(allQuestions, answers) {
        allQuestions.filter { (answers[it.id]?.wrongCount ?: 0) >= 2 }
    }
    val bookmarkedQuestions = remember(storage.bookmarks, questionsById) {
        storage.bookmarks.mapNotNull { questionsById[it] }
    }
    val noteEntries = remember(storage.notes) {
        storage.notes.values.filter { it.text.isNotBlank() }.sortedByDescending { it.updatedAt }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GateCard {
                Text("Spaced-Repetition Centre", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Reviews scheduled automatically (1d → 3d → 7d → 21d intervals). Completed sessions: ${storage.studyPlan.completedRevisionSessions}",
                    style = MaterialTheme.typography.bodySmall,
                    color = sem.mutedText
                )
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onIncrementRevisionSession()
                            onLaunchRevisionFilter(StatusFilter.DUE_REVISION, null)
                        },
                        modifier = Modifier.weight(1.3f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Due (${dueQuestions.size})", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = { onLaunchRevisionFilter(StatusFilter.WRONG, null) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Wrong (${incorrectQuestions.size})", maxLines = 1)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val bucketCounts = mapOf(
                        RevisionBucket.DUE to dueQuestions.size,
                        RevisionBucket.INCORRECT to incorrectQuestions.size,
                        RevisionBucket.REPEATED to repeatedQuestions.size,
                        RevisionBucket.BOOKMARKS to bookmarkedQuestions.size,
                        RevisionBucket.NOTES to noteEntries.size,
                        RevisionBucket.LISTS to storage.customLists.size
                    )
                    RevisionBucket.entries.forEach { b ->
                        val active = activeBucket == b
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) MaterialTheme.colorScheme.primary else sem.subtleBorder),
                            modifier = Modifier
                                .heightIn(min = 56.dp)
                                .clickable { activeBucket = b }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(b.label, style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
                                Text(
                                    "${bucketCounts[b] ?: 0}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = IbmPlexMono, fontWeight = FontWeight.Bold),
                                    color = when (b) {
                                        RevisionBucket.DUE -> MaterialTheme.colorScheme.primary
                                        RevisionBucket.INCORRECT -> sem.danger
                                        RevisionBucket.REPEATED -> sem.warning
                                        RevisionBucket.LISTS -> sem.success
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        when (activeBucket) {
            RevisionBucket.LISTS -> {
                item {
                    GateCard {
                        Text("Create Custom Revision List", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newListName,
                            onValueChange = { newListName = it },
                            label = { Text("List title") },
                            placeholder = { Text("e.g. Bode Plot & Nyquist Tricky Qs") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newListDesc,
                            onValueChange = { newListDesc = it },
                            label = { Text("Focus notes") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (newListName.isNotBlank()) {
                                    onCreateList(newListName, newListDesc)
                                    newListName = ""
                                    newListDesc = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Create List")
                        }
                    }
                }
                items(storage.customLists, key = { it.id }) { lst ->
                    GateCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(lst.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    lst.description.ifBlank { "Custom revision deck" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = sem.mutedText
                                )
                                Text(
                                    "${lst.questionIds.size} saved questions",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (lst.id != "list_high_yield_ece") {
                                IconButton(onClick = { onDeleteList(lst.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete list", tint = sem.danger)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { onLaunchRevisionFilter(StatusFilter.ALL, lst.id) },
                            enabled = lst.questionIds.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Practice List") }
                    }
                }
            }

            RevisionBucket.NOTES -> {
                if (noteEntries.isEmpty()) {
                    item {
                        GateCard {
                            Text(
                                "No personal notes yet. Tap the Note icon on any question during practice to save insights.",
                                style = MaterialTheme.typography.bodySmall,
                                color = sem.mutedText
                            )
                        }
                    }
                } else {
                    items(noteEntries, key = { it.questionId }) { note ->
                        val q = questionsById[note.questionId]
                        GateCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${note.questionId}${if (q != null) " · ${q.topic}" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = sem.mutedText
                                )
                                TextButton(
                                    onClick = { onJumpToQuestion(note.questionId) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Open →") }
                            }
                            if (q != null) {
                                Text(q.q, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(6.dp))
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(note.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(10.dp))
                            }
                        }
                    }
                }
            }

            else -> {
                val list = when (activeBucket) {
                    RevisionBucket.DUE -> dueQuestions
                    RevisionBucket.INCORRECT -> incorrectQuestions
                    RevisionBucket.REPEATED -> repeatedQuestions
                    RevisionBucket.BOOKMARKS -> bookmarkedQuestions
                    else -> emptyList()
                }
                if (list.isEmpty()) {
                    item {
                        GateCard {
                            Text(
                                "No questions currently in this revision bucket. Keep practicing to populate your review deck!",
                                style = MaterialTheme.typography.bodySmall,
                                color = sem.mutedText
                            )
                        }
                    }
                } else {
                    items(list.take(50), key = { it.id }) { q ->
                        val ans = answers[q.id]
                        GateCard(contentPadding = PaddingValues(14.dp)) {
                            Text(
                                "${q.id} · ${q.topic} · ${q.diff}${if ((ans?.wrongCount ?: 0) > 0) " · Missed ${ans?.wrongCount}×" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = sem.mutedText
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(q.q, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Takeaway: ${q.form}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                FilledTonalButton(
                                    onClick = { onJumpToQuestion(q.id) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Revise Question →") }
                            }
                        }
                    }
                }
            }
        }
    }
}

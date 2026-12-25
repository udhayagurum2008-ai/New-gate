package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.IbmPlexMono
import com.example.ui.theme.LocalGateColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun AnalyticsScreen(
    analytics: AnalyticsSummary,
    storage: PlatformStorageData,
    questionsById: Map<String, EnrichedQuestion>,
    onStartMode: (PracticeMode, SubjectDomain?, String?) -> Unit,
    onJumpToQuestion: (String) -> Unit
) {
    val sem = LocalGateColors.current
    var topicSearch by remember { mutableStateOf("") }
    var domainFilter by remember { mutableStateOf<SubjectDomain?>(null) }
    var sortField by remember { mutableStateOf("attempted") }

    val filteredTopics = remember(analytics.topicStats, topicSearch, domainFilter, sortField) {
        val q = topicSearch.trim().lowercase()
        analytics.topicStats
            .filter { t ->
                (domainFilter == null || t.domain == domainFilter) &&
                    (q.isEmpty() || t.topic.lowercase().contains(q))
            }
            .let { list ->
                when (sortField) {
                    "accuracy" -> list.sortedWith(compareByDescending<TopicStat> { it.accuracy }.thenByDescending { it.attempted })
                    "wrong" -> list.sortedWith(compareByDescending<TopicStat> { it.wrong }.thenBy { it.accuracy })
                    "total" -> list.sortedByDescending { it.total }
                    else -> list.sortedWith(compareByDescending<TopicStat> { it.attempted }.thenByDescending { it.accuracy })
                }
            }
    }

    val frequentMistakes = remember(storage.answers) {
        storage.answers.entries
            .filter { it.value.wrongCount >= 1 && !it.value.correct }
            .sortedWith(compareByDescending<Map.Entry<String, AnswerRecord>> { it.value.wrongCount }.thenByDescending { it.value.time })
            .take(10)
    }

    val recentDays = remember(storage.dailyActivity) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        (6 downTo 0).map { offset ->
            cal.timeInMillis = System.currentTimeMillis()
            cal.add(Calendar.DAY_OF_YEAR, -offset)
            val iso = sdf.format(cal.time)
            val entry = storage.dailyActivity[iso] ?: DailyActivityEntry()
            Triple(iso.takeLast(5), entry.questionsAnswered, entry.correct)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GateCard {
                Text("Performance Telemetry", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Computed strictly from your practice responses and mock examinations.",
                    style = MaterialTheme.typography.bodySmall,
                    color = sem.mutedText
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onStartMode(PracticeMode.WEAKNESS, null, null) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.TrackChanges, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Practice Weakest Topics")
                }
            }
        }

        // Difficulty Breakdown
        item {
            GateCard {
                Text("Accuracy by Difficulty", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                listOf("Easy", "Medium", "Hard").forEach { diff ->
                    val st = analytics.byDifficulty[diff] ?: return@forEach
                    val barColor = when (diff) {
                        "Easy" -> sem.success
                        "Medium" -> sem.warning
                        else -> sem.danger
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("$diff (${formatInt(st.total)})", style = MaterialTheme.typography.titleSmall)
                        Text("${st.correct}/${st.attempted} · ${st.accuracy}%", style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
                    }
                    Spacer(Modifier.height(4.dp))
                    ThinProgressBar(progress = (st.accuracy / 100.0).toFloat(), fillColor = barColor)
                    Spacer(Modifier.height(10.dp))
                }
            }
        }

        // 7-Day Activity Bar Chart (Custom Compose Canvas)
        item {
            val barFill = MaterialTheme.colorScheme.primary
            val trackFill = sem.surfaceMuted
            val maxVal = recentDays.maxOfOrNull { it.second }?.coerceAtLeast(10) ?: 10
            GateCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("7-Day Practice Consistency", style = MaterialTheme.typography.titleMedium)
                    Text("Avg ${analytics.avgTimeSec}s/q", style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
                }
                Spacer(Modifier.height(12.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                ) {
                    val slotW = size.width / recentDays.size
                    val barW = slotW * 0.56f
                    recentDays.forEachIndexed { i, (_, count, _) ->
                        val left = i * slotW + (slotW - barW) / 2f
                        drawRoundRect(
                            color = trackFill,
                            topLeft = Offset(left, 0f),
                            size = Size(barW, size.height),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        val h = if (count > 0) (count.toFloat() / maxVal * size.height).coerceAtLeast(8f) else 3f
                        drawRoundRect(
                            color = barFill,
                            topLeft = Offset(left, size.height - h),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    recentDays.forEach { (date, count, _) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$count", style = MaterialTheme.typography.labelSmall.copy(fontFamily = IbmPlexMono))
                            Text(date, style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
                        }
                    }
                }
            }
        }

        // Exam History
        item {
            GateCard {
                Text("Timed Exam History (${storage.examHistory.size})", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                if (storage.examHistory.isEmpty()) {
                    Text(
                        "No mock exams completed yet. Take a timed sprint in Exam Simulation mode.",
                        style = MaterialTheme.typography.bodySmall,
                        color = sem.mutedText
                    )
                } else {
                    storage.examHistory.take(5).forEach { ex ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, sem.subtleBorder),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(ex.title, style = MaterialTheme.typography.titleSmall)
                                    Text("${ex.attempted}/${ex.totalQuestions} attempted · ${ex.accuracy}%", style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${ex.score}/${ex.maxScore}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = IbmPlexMono), color = MaterialTheme.colorScheme.primary)
                                    Text("✓${ex.correct} ✗${ex.wrong}", style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Mistake Log
        item {
            GateCard {
                Text("Mistake Log (${analytics.wrong} wrong · ${analytics.repeatedMistakesCount} repeated)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                if (frequentMistakes.isEmpty()) {
                    Text(
                        "No incorrect responses logged yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = sem.mutedText
                    )
                } else {
                    frequentMistakes.forEach { (qId, rec) ->
                        val q = questionsById[qId] ?: return@forEach
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, sem.subtleBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable { onJumpToQuestion(qId) }
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${q.id} · ${q.topic} · ${q.diff}", style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
                                    Text("Missed ${rec.wrongCount}×", style = MaterialTheme.typography.labelSmall, color = sem.danger)
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(q.q, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // Topic-Wise Matrix Filter Card
        item {
            GateCard {
                Text("Topic Performance Matrix (${filteredTopics.size})", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = topicSearch,
                    onValueChange = { topicSearch = it },
                    placeholder = { Text("Filter topic name…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownSelector(
                        label = "Domain",
                        selectedLabel = domainFilter?.shortLabel ?: "All",
                        options = listOf(null to "All Domains") + SubjectDomain.entries.map { it to it.label },
                        onSelect = { domainFilter = it },
                        modifier = Modifier.weight(1f)
                    )
                    DropdownSelector(
                        label = "Sort",
                        selectedLabel = sortField.replaceFirstChar { it.uppercase() },
                        options = listOf(
                            "attempted" to "Sort by Attempted",
                            "accuracy" to "Sort by Accuracy",
                            "wrong" to "Sort by Mistakes",
                            "total" to "Sort by Question Count"
                        ),
                        onSelect = { sortField = it },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        items(filteredTopics, key = { it.topic }) { t ->
            GateCard(contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(t.topic, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "${t.domain.shortLabel} · ${t.attempted}/${t.total} · ✓${t.correct} ✗${t.wrong}",
                            style = MaterialTheme.typography.labelSmall,
                            color = sem.mutedText
                        )
                    }
                    Text(
                        if (t.attempted > 0) "${t.accuracy}%" else "—",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = IbmPlexMono)
                    )
                    TextButton(
                        onClick = { onStartMode(PracticeMode.TOPIC, null, t.topic) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Drill") }
                }
            }
        }
    }
}

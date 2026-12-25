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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AnalyticsSummary
import com.example.data.SubjectDomain
import com.example.ui.components.GateCard
import com.example.ui.components.ThinProgressBar
import com.example.ui.components.formatInt
import com.example.ui.theme.IbmPlexMono
import com.example.ui.theme.LocalGateColors

private fun domainDescription(domain: SubjectDomain): Pair<String, String> = when (domain) {
    SubjectDomain.ECE_CORE ->
        "Official GATE ECE Core Technical Syllabus" to
            "Covers Network Theory, Signals & Systems, Electronic Devices (EDC), Analog Circuits, Digital Circuits & Logic, Control Systems, Communications, Electromagnetics, and Computer Organization."
    SubjectDomain.ENG_MATH ->
        "High-Weightage Engineering Math (~13–15%)" to
            "Covers Linear Algebra, Calculus, Differential Equations, Probability & Statistics, Discrete Mathematics, and Graph Theory."
    SubjectDomain.CS_PLACEMENT ->
        "Core Software, Embedded & IT Placement" to
            "Covers C Programming, Data Structures, Heaps, Graphs, Algorithms, Sorting, Searching, Dynamic Programming, OS, DBMS, and Computer Networks."
    SubjectDomain.QUANT_APTITUDE ->
        "GATE General & Placement Quant Aptitude" to
            "Covers Time & Work, Speed-Time-Distance, Percentages, Profit & Loss, Ratio & Proportion, Interest, Permutations, Mensuration, and Number Systems."
    SubjectDomain.REASONING_VERBAL ->
        "Analytical Reasoning & Verbal Ability" to
            "Covers Syllogisms, Blood Relations, Seating Arrangements, Coding-Decoding, Direction Sense, Critical Reasoning, Vocabulary, Grammar, and Sentence Correction."
}

@Composable
fun LearningCentreScreen(
    analytics: AnalyticsSummary,
    onStartTopicPractice: (String, SubjectDomain) -> Unit,
    onOpenFormulasForTopic: (String) -> Unit
) {
    val sem = LocalGateColors.current
    var selectedDomain by remember { mutableStateOf(SubjectDomain.ECE_CORE) }
    val topicsInDomain = remember(analytics.topicStats, selectedDomain) {
        analytics.topicStats.filter { it.domain == selectedDomain }.sortedBy { it.topic }
    }
    val domSummary = analytics.byDomain[selectedDomain]
    val (subtitle, syllabusNote) = domainDescription(selectedDomain)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GateCard {
                Text(
                    "Structured Curriculum Taxonomy",
                    style = MaterialTheme.typography.labelSmall,
                    color = sem.mutedText
                )
                Spacer(Modifier.height(4.dp))
                Text("Learning Centre", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Every topic across the 20,000-question bank is grouped by its academic discipline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = sem.mutedText
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubjectDomain.entries.forEach { dom ->
                        val stat = analytics.byDomain[dom]
                        val active = selectedDomain == dom
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) MaterialTheme.colorScheme.primary else sem.subtleBorder),
                            modifier = Modifier
                                .width(156.dp)
                                .clickable { selectedDomain = dom }
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(dom.shortLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${formatInt(stat?.total ?: 0)} Q · ${stat?.completion ?: 0.0}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(6.dp))
                                ThinProgressBar(progress = ((stat?.completion ?: 0.0) / 100.0).toFloat())
                            }
                        }
                    }
                }
            }
        }

        item {
            GateCard {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(2.dp))
                Text(
                    "${selectedDomain.label} (${topicsInDomain.size} Modules)",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(syllabusNote, style = MaterialTheme.typography.bodySmall, color = sem.mutedText)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        "Attempted: ${domSummary?.attempted ?: 0}/${domSummary?.total ?: 0}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = IbmPlexMono)
                    )
                    Text(
                        "Accuracy: ${domSummary?.accuracy ?: 0.0}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = IbmPlexMono),
                        color = sem.success
                    )
                }
            }
        }

        items(topicsInDomain, key = { it.topic }) { t ->
            GateCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${t.total} Questions", style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
                    Text(
                        if (t.attempted > 0) "${t.accuracy}% Acc" else "Not Started",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (t.attempted > 0) sem.success else sem.mutedText
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(t.topic, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Progress: ${t.attempted}/${t.total}", style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
                    Text("✓ ${t.correct} · ✗ ${t.wrong}", style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
                }
                Spacer(Modifier.height(4.dp))
                ThinProgressBar(progress = (t.completionPercent / 100.0).toFloat())
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onOpenFormulasForTopic(t.topic) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.BookmarkBorder, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Formulas")
                    }
                    Button(
                        onClick = { onStartTopicPractice(t.topic, t.domain) },
                        modifier = Modifier.weight(1.3f).heightIn(min = 48.dp)
                    ) {
                        Text("Practice")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

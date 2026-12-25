package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.GateUiState
import com.example.ui.components.*
import com.example.ui.theme.IbmPlexMono
import com.example.ui.theme.LocalGateColors

private data class MilestoneItem(
    val title: String,
    val desc: String,
    val unlocked: Boolean,
    val progress: String
)

private data class ModeCardData(
    val mode: PracticeMode,
    val title: String,
    val desc: String,
    val meta: String,
    val icon: ImageVector
)

@Composable
fun DashboardScreen(
    state: GateUiState,
    questionsById: Map<String, EnrichedQuestion>,
    onStartMode: (PracticeMode, SubjectDomain?, String?) -> Unit,
    onJumpToQuestion: (String) -> Unit,
    onNavigateTab: (AppTab) -> Unit
) {
    val sem = LocalGateColors.current
    val analytics = state.analytics
    val audit = state.audit
    val plan = state.storage.studyPlan
    val streak = state.storage.streakDays
    val todayCount = state.todayAnsweredCount
    val dailyPct = ((todayCount.toFloat() / plan.dailyQuestionGoal.coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)

    val eceAttempted = analytics.byDomain[SubjectDomain.ECE_CORE]?.attempted ?: 0
    val milestones = listOf(
        MilestoneItem("First Circuit Closed", "Attempt your first practice question", analytics.attempted >= 1, "${analytics.attempted.coerceAtMost(1)}/1"),
        MilestoneItem("25-Question Milestone", "Solve 25 questions across the bank", analytics.attempted >= 25, "${analytics.attempted.coerceAtMost(25)}/25"),
        MilestoneItem("Centurion Scholar", "Complete 100 practice questions", analytics.attempted >= 100, "${analytics.attempted.coerceAtMost(100)}/100"),
        MilestoneItem("Core ECE Specialist", "Solve 20+ GATE ECE Core questions", eceAttempted >= 20, "${eceAttempted.coerceAtMost(20)}/20"),
        MilestoneItem(
            "High-Precision Engineer",
            "Maintain 75%+ accuracy over 10+ attempts",
            analytics.attempted >= 10 && analytics.accuracy >= 75.0,
            if (analytics.attempted >= 10) "${analytics.accuracy}%" else "${analytics.attempted}/10 q"
        ),
        MilestoneItem("Consistency Streak", "Maintain an active daily study streak", streak >= 1, "${streak}d streak")
    )

    val modes = listOf(
        ModeCardData(PracticeMode.NORMAL, "Normal Practice", "Instant validation, step-by-step solutions, and formulas.", "${formatInt(analytics.totalQuestions)} questions", Icons.AutoMirrored.Filled.MenuBook),
        ModeCardData(PracticeMode.EXAM, "Timed Exam Simulation", "GATE (+1/−0.33) or Placement (+1/0) marking & review palette.", "15, 30, or 65 Q presets", Icons.Default.Timer),
        ModeCardData(PracticeMode.TOPIC, "Subject & Topic Drill", "Focus on a single ECE Core, Math, or Placement topic.", "${analytics.topicStats.size} topics", Icons.Default.Explore),
        ModeCardData(PracticeMode.WEAKNESS, "Weakness Recovery", "Prioritizes low-accuracy topics and previously wrong items.", "${analytics.wrong} wrong · ${analytics.repeatedMistakesCount} repeated", Icons.Default.TrackChanges),
        ModeCardData(PracticeMode.REVISION, "Spaced Revision", "Review due spaced-repetition cards and bookmarked items.", "${analytics.dueForRevisionCount} due · ${analytics.bookmarkedCount} saved", Icons.Default.Refresh),
        ModeCardData(PracticeMode.RANDOM, "Random 20 Challenge", "Shuffled mixed-bag sprint from the full question bank.", "Instant shuffled deck", Icons.Default.Shuffle)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Command Centre Banner + KPIs
        item {
            GateCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "Verified Bank · ${formatInt(audit.part1Count)} + ${formatInt(audit.part2Count)} · ${plan.targetExam}",
                    style = MaterialTheme.typography.labelSmall,
                    color = sem.mutedText
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Engineering & Placement Command Centre",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Master GATE ECE Core, Engineering Math, CS/IT Coding, Quantitative Aptitude, and Reasoning with live telemetry and spaced repetition.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = sem.mutedText
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onStartMode(PracticeMode.NORMAL, null, null) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("resume_practice_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Resume Practice", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FilledTonalButton(
                        onClick = { onStartMode(PracticeMode.EXAM, null, null) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("start_mock_exam_button")
                    ) {
                        Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mock Exam", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = sem.subtleBorder)
                Spacer(Modifier.height(14.dp))

                // 2x4 KPI grid
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        KpiTile("Total Bank", formatInt(analytics.totalQuestions), "${formatInt(audit.uniqueStemsCount)} unique", Modifier.weight(1f))
                        KpiTile("Attempted", formatInt(analytics.attempted), "${formatInt(analytics.remaining)} left", Modifier.weight(1f), MaterialTheme.colorScheme.primary)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        KpiTile("Correct", formatInt(analytics.correct), "+${analytics.correct} pts raw", Modifier.weight(1f), sem.success)
                        KpiTile("Incorrect", formatInt(analytics.wrong), "${analytics.repeatedMistakesCount} repeated", Modifier.weight(1f), sem.danger)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        KpiTile("Accuracy", "${analytics.accuracy}%", "GATE Net: ${analytics.gateScore}", Modifier.weight(1f))
                        KpiTile("Study Streak", "${streak}d", "Today: $todayCount/${plan.dailyQuestionGoal}", Modifier.weight(1f), sem.warning)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        KpiTile("Practice Time", GateEngine.formatDuration(state.storage.totalPracticeTimeSec), "Avg: ${analytics.avgTimeSec}s/q", Modifier.weight(1f))
                        KpiTile("Revision Queue", "${analytics.dueForRevisionCount}", "${analytics.bookmarkedCount} bookmarked", Modifier.weight(1f))
                    }
                }
            }
        }

        // Diagnostic Recommendations + Daily Goal Progress
        item {
            GateCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Diagnostic Recommendations", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "$todayCount/${plan.dailyQuestionGoal} ($dailyPct%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = sem.mutedText
                    )
                }
                Spacer(Modifier.height(8.dp))
                ThinProgressBar(progress = dailyPct / 100f)
                Spacer(Modifier.height(12.dp))
                analytics.recommendations.forEachIndexed { idx, rec ->
                    Surface(
                        color = sem.surfaceMuted.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, sem.subtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = rec,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    if (idx < analytics.recommendations.lastIndex) Spacer(Modifier.height(8.dp))
                }
            }
        }

        // 6 Practice Modes Grid (2 per row)
        item {
            SectionHeader(
                title = "Practice & Simulation Modes",
                subtitle = "Select a mode for your current preparation phase",
                actionLabel = "Open",
                onAction = { onNavigateTab(AppTab.PRACTICE) }
            )
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                modes.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { card ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, sem.subtleBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onStartMode(card.mode, null, null) }
                                    .testTag("mode_card_${card.mode.name.lowercase()}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = card.meta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = sem.mutedText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = card.icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(card.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = card.desc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = sem.mutedText,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Launch",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subject-Domain Coverage Breakdown
        item {
            GateCard {
                SectionHeader(
                    title = "Subject-Domain Coverage",
                    subtitle = "ECE Core, Eng. Math, CS Placement & Aptitude",
                    actionLabel = "Syllabus",
                    onAction = { onNavigateTab(AppTab.LEARNING) }
                )
                Spacer(Modifier.height(8.dp))
                SubjectDomain.entries.forEach { domain ->
                    val stat = analytics.byDomain[domain] ?: return@forEach
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, sem.subtleBorder),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stat.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${stat.attempted}/${stat.total} (${stat.completion}%) · ✓${stat.correct} · ✗${stat.wrong} · ${stat.accuracy}% acc",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = sem.mutedText
                                    )
                                }
                                TextButton(
                                    onClick = { onStartMode(PracticeMode.TOPIC, domain, null) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Practice")
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            ThinProgressBar(
                                progress = if (stat.attempted > 0) (stat.completion / 100.0).toFloat().coerceAtLeast(0.02f) else 0f
                            )
                        }
                    }
                }
            }
        }

        // Weakest & Strongest Topics
        item {
            GateCard {
                SectionHeader(
                    title = "Priority Focus Topics",
                    actionLabel = "Drill Weak",
                    onAction = { onStartMode(PracticeMode.WEAKNESS, null, null) }
                )
                if (analytics.weakestTopics.isEmpty()) {
                    Text(
                        "Attempt questions across topics to detect accuracy gaps automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = sem.mutedText,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    analytics.weakestTopics.take(4).forEach { t ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(t.topic, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${t.domain.shortLabel} · ${t.correct}/${t.attempted} correct", style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
                            }
                            Text("${t.accuracy}%", style = MaterialTheme.typography.labelLarge.copy(fontFamily = IbmPlexMono), color = sem.danger)
                            Spacer(Modifier.width(8.dp))
                            TextButton(
                                onClick = { onStartMode(PracticeMode.TOPIC, null, t.topic) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Fix") }
                        }
                        HorizontalDivider(color = sem.subtleBorder)
                    }
                }
                Spacer(Modifier.height(12.dp))
                SectionHeader(
                    title = "Strongest Topics",
                    actionLabel = "Analytics",
                    onAction = { onNavigateTab(AppTab.ANALYTICS) }
                )
                if (analytics.strongestTopics.isEmpty()) {
                    Text(
                        "Topics with ≥60% accuracy appear here as you practice.",
                        style = MaterialTheme.typography.bodySmall,
                        color = sem.mutedText,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    analytics.strongestTopics.take(4).forEach { t ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(t.topic, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${t.domain.shortLabel} · ${t.correct}/${t.attempted} correct", style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
                            }
                            Text("${t.accuracy}%", style = MaterialTheme.typography.labelLarge.copy(fontFamily = IbmPlexMono), color = sem.success)
                        }
                    }
                }
            }
        }

        // Recent & Bookmarked Questions
        if (analytics.recentQuestionIds.isNotEmpty() || state.storage.bookmarks.isNotEmpty()) {
            item {
                GateCard {
                    if (analytics.recentQuestionIds.isNotEmpty()) {
                        Text("Recently Attempted", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        analytics.recentQuestionIds.take(4).forEach { qId ->
                            val q = questionsById[qId] ?: return@forEach
                            QuickQuestionRow(q = q, onClick = { onJumpToQuestion(qId) })
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                    if (state.storage.bookmarks.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Bookmarked (${state.storage.bookmarks.size})", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        state.storage.bookmarks.take(4).forEach { qId ->
                            val q = questionsById[qId] ?: return@forEach
                            QuickQuestionRow(q = q, onClick = { onJumpToQuestion(qId) })
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }
            }
        }

        // Engineering Mastery Milestones
        item {
            GateCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = sem.warning, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mastery Milestones", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "${milestones.count { it.unlocked }}/${milestones.size} unlocked",
                        style = MaterialTheme.typography.labelSmall,
                        color = sem.mutedText
                    )
                }
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    milestones.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { m ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (m.unlocked) sem.successContainer.copy(alpha = 0.5f) else sem.surfaceMuted.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, if (m.unlocked) sem.success else sem.subtleBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = m.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = m.progress,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (m.unlocked) sem.success else sem.mutedText
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(m.desc, style = MaterialTheme.typography.bodySmall, color = sem.mutedText, maxLines = 2)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val sem = LocalGateColors.current
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
        Spacer(Modifier.height(2.dp))
        MonoStatValue(text = value, color = valueColor)
        Text(sub, style = MaterialTheme.typography.labelSmall, color = sem.mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun QuickQuestionRow(q: EnrichedQuestion, onClick: () -> Unit) {
    val sem = LocalGateColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, sem.subtleBorder),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(10.dp)) {
            Text(
                "${q.id} · ${q.topic} · ${q.diff}",
                style = MaterialTheme.typography.labelSmall,
                color = sem.mutedText
            )
            Spacer(Modifier.height(2.dp))
            Text(q.q, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

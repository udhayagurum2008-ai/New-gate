package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.FormulaCardItem
import com.example.data.SubjectDomain
import com.example.ui.components.DropdownSelector
import com.example.ui.components.GateCard
import com.example.ui.theme.IbmPlexMono
import com.example.ui.theme.LocalGateColors

@Composable
fun FormulaLibraryScreen(
    formulas: List<FormulaCardItem>,
    savedFormulaIds: List<String>,
    initialTopicFilter: String,
    onConsumeInitialTopic: () -> Unit,
    onToggleSaveFormula: (String) -> Unit,
    onPracticeTopic: (String) -> Unit,
    onJumpToQuestion: (String) -> Unit
) {
    val sem = LocalGateColors.current
    var search by remember { mutableStateOf("") }
    var domainFilter by remember { mutableStateOf<SubjectDomain?>(null) }
    var topicFilter by remember { mutableStateOf(initialTopicFilter) }
    var statusFilter by remember { mutableStateOf("all") } // all, verified_core, saved
    var flashcardMode by remember { mutableStateOf(false) }
    var flashIndex by remember { mutableIntStateOf(0) }
    var flashRevealed by remember { mutableStateOf(false) }

    LaunchedEffect(initialTopicFilter) {
        if (initialTopicFilter != "all") {
            topicFilter = initialTopicFilter
            onConsumeInitialTopic()
        }
    }

    val savedSet = remember(savedFormulaIds) { savedFormulaIds.toSet() }
    val availableTopics = remember(formulas, domainFilter) {
        formulas
            .filter { domainFilter == null || it.domain == domainFilter }
            .map { it.topic }
            .distinct()
            .sorted()
    }
    val filtered = remember(formulas, search, domainFilter, topicFilter, statusFilter, savedSet) {
        val q = search.trim().lowercase()
        formulas.filter { f ->
            if (domainFilter != null && f.domain != domainFilter) return@filter false
            if (topicFilter != "all" && f.topic != topicFilter) return@filter false
            if (statusFilter == "verified_core" && !f.isVerifiedCore) return@filter false
            if (statusFilter == "saved" && !savedSet.contains(f.id)) return@filter false
            if (q.isNotEmpty()) {
                val hay = "${f.title} ${f.topic} ${f.formula} ${f.definition} ${f.applicationHint}".lowercase()
                if (!hay.contains(q)) return@filter false
            }
            true
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GateCard {
                Text("Formula & Quick-Revision Library", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Verified core formulas and question-bank takeaways with flashcard review.",
                    style = MaterialTheme.typography.bodySmall,
                    color = sem.mutedText
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        flashcardMode = !flashcardMode
                        flashIndex = 0
                        flashRevealed = false
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (flashcardMode) "Exit Flashcard Mode" else "Quick Revision Flashcards")
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it; flashIndex = 0 },
                    placeholder = { Text("Search formula, theorem, symbol…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownSelector(
                        label = "Domain",
                        selectedLabel = domainFilter?.shortLabel ?: "All Domains",
                        options = listOf(null to "All Domains") + SubjectDomain.entries.map { it to it.label },
                        onSelect = { domainFilter = it; topicFilter = "all"; flashIndex = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    DropdownSelector(
                        label = "Topic",
                        selectedLabel = if (topicFilter == "all") "All Topics" else topicFilter,
                        options = listOf("all" to "All Topics (${availableTopics.size})") + availableTopics.map { it to it },
                        onSelect = { topicFilter = it; flashIndex = 0 },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                DropdownSelector(
                    label = "Filter",
                    selectedLabel = when (statusFilter) {
                        "verified_core" -> "Verified Core Only"
                        "saved" -> "Saved (${savedFormulaIds.size})"
                        else -> "All Formulas (${formulas.size})"
                    },
                    options = listOf(
                        "all" to "All Formulas (${formulas.size})",
                        "verified_core" to "Verified Core Reference Only",
                        "saved" to "Saved / Bookmarked (${savedFormulaIds.size})"
                    ),
                    onSelect = { statusFilter = it; flashIndex = 0 }
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                GateCard {
                    Text(
                        "No formulas match your filters.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = sem.mutedText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(24.dp)
                    )
                }
            }
        } else if (flashcardMode) {
            item {
                val safeIdx = flashIndex.coerceIn(0, filtered.lastIndex)
                val card = filtered[safeIdx]
                val isSaved = savedSet.contains(card.id)
                GateCard(contentPadding = PaddingValues(18.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Card ${safeIdx + 1}/${filtered.size} · ${card.topic}", style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
                        Text(
                            if (card.isVerifiedCore) "✓ Verified Core" else "Bank Takeaway",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (card.isVerifiedCore) sem.success else sem.warning
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(
                        card.title,
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(20.dp))
                    if (!flashRevealed) {
                        Button(
                            onClick = { flashRevealed = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                        ) { Text("Reveal Formula & Note") }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = sem.surfaceMuted,
                            border = BorderStroke(1.dp, sem.subtleBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                card.formula,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = IbmPlexMono, fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Definition: ${card.definition}", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(6.dp))
                        Text("Hint: ${card.applicationHint}", style = MaterialTheme.typography.bodySmall, color = sem.mutedText)
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                flashRevealed = false
                                flashIndex = if (safeIdx > 0) safeIdx - 1 else filtered.lastIndex
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("← Prev") }
                        OutlinedButton(
                            onClick = { onToggleSaveFormula(card.id) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(if (isSaved) "★" else "☆") }
                        Button(
                            onClick = {
                                flashRevealed = false
                                flashIndex = if (safeIdx < filtered.lastIndex) safeIdx + 1 else 0
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Next →") }
                    }
                }
            }
        } else {
            items(filtered.take(60), key = { it.id }) { f ->
                val isSaved = savedSet.contains(f.id)
                GateCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "${f.domain.shortLabel} · ${f.topic}",
                            style = MaterialTheme.typography.labelSmall,
                            color = sem.mutedText,
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (f.isVerifiedCore) "Verified" else "Takeaway",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (f.isVerifiedCore) sem.success else sem.warning
                            )
                            IconButton(onClick = { onToggleSaveFormula(f.id) }) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = if (isSaved) "Remove saved formula" else "Save formula",
                                    tint = if (isSaved) sem.warning else sem.mutedText
                                )
                            }
                        }
                    }
                    Text(f.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = sem.surfaceMuted,
                        border = BorderStroke(1.dp, sem.subtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            f.formula,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = IbmPlexMono, fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(f.definition, style = MaterialTheme.typography.bodySmall, color = sem.mutedText)
                    Spacer(Modifier.height(6.dp))
                    Text(f.applicationHint, style = MaterialTheme.typography.labelSmall, color = sem.mutedText)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (f.relatedQuestionIds.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { onJumpToQuestion(f.relatedQuestionIds.first()) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Sample Q (${f.relatedQuestionIds.first()})", maxLines = 1) }
                        }
                        TextButton(
                            onClick = { onPracticeTopic(f.topic) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Practice →") }
                    }
                }
            }
        }
    }
}

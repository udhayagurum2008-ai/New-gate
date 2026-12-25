package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.GateUiState
import com.example.ui.components.*
import com.example.ui.theme.IbmPlexMono
import com.example.ui.theme.LocalGateColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeScreen(
    state: GateUiState,
    onSelectMode: (PracticeMode) -> Unit,
    onUpdateFilters: (Boolean, (FilterState) -> FilterState) -> Unit,
    onResetFilters: () -> Unit,
    onShuffle: () -> Unit,
    onResetAllProgress: () -> Unit,
    onSetIndex: (Int) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onAnswer: (String, Int) -> Unit,
    onReveal: (String) -> Unit,
    onClearSingle: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onSaveNote: (String, String) -> Unit,
    onSubmitReport: (String, String, String) -> Unit,
    onToggleInList: (String, String) -> Unit,
    // Exam callbacks
    onUpdateExamSetup: (String?, Int?, Int?, String?) -> Unit,
    onStartExam: () -> Unit,
    onSelectExamOption: (String, Int?) -> Unit,
    onToggleExamMark: (String) -> Unit,
    onSetExamIndex: (Int) -> Unit,
    onSetExamStatus: (ExamStatus) -> Unit,
    onFinishExam: () -> Unit
) {
    val sem = LocalGateColors.current
    var showFiltersSheet by remember { mutableStateOf(false) }
    var showGridDialog by remember { mutableStateOf(false) }
    var showNoteEditor by remember { mutableStateOf(false) }
    var noteDraft by remember { mutableStateOf("") }
    var showListDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var jumpInput by remember { mutableStateOf("") }

    val currentQ = state.currentQuestion
    val existingNote = currentQ?.let { state.storage.notes[it.id]?.text }.orEmpty()

    LaunchedEffect(currentQ?.id) {
        noteDraft = existingNote
        showNoteEditor = existingNote.isNotBlank()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Horizontal Mode Switcher Strip
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, sem.subtleBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PracticeMode.entries.forEach { mode ->
                    val active = state.practiceMode == mode
                    FilterChip(
                        selected = active,
                        onClick = { onSelectMode(mode) },
                        label = {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("practice_mode_${mode.name.lowercase()}")
                    )
                }
            }
        }

        if (state.practiceMode == PracticeMode.EXAM) {
            ExamSimulationSection(
                examState = state.examState,
                filteredCount = state.filteredQuestions.size,
                onUpdateSetup = onUpdateExamSetup,
                onStartExam = onStartExam,
                onSelectOption = onSelectExamOption,
                onToggleMark = onToggleExamMark,
                onSetIndex = onSetExamIndex,
                onSetStatus = onSetExamStatus,
                onFinishExam = onFinishExam
            )
            return@Column
        }

        val totalFiltered = state.filteredQuestions.size
        val savedAnswer = currentQ?.let { state.storage.answers[it.id] }
        val isBookmarked = currentQ != null && state.storage.bookmarks.contains(currentQ.id)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Filter + Search Toolbar
            item {
                GateCard(contentPadding = PaddingValues(12.dp)) {
                    OutlinedTextField(
                        value = state.filters.search,
                        onValueChange = { txt ->
                            onUpdateFilters(true) { it.copy(search = txt) }
                        },
                        placeholder = { Text("Search text, topic, ID (T401), formula…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.filters.search.isNotEmpty()) {
                                IconButton(onClick = { onUpdateFilters(true) { it.copy(search = "") } }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("practice_search_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { showFiltersSheet = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("open_filters_button")
                        ) {
                            Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Filters & Sort")
                        }
                        OutlinedButton(
                            onClick = onShuffle,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Shuffle")
                        }
                        OutlinedButton(
                            onClick = { showGridDialog = true },
                            enabled = totalFiltered > 0,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Grid")
                        }
                        OutlinedButton(
                            onClick = onResetFilters,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Reset Filters")
                        }
                        TextButton(
                            onClick = { showResetConfirm = true },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Reset Progress", color = sem.danger)
                        }
                    }
                }
            }

            // Live Stats Strip + Progress + Jump
            item {
                val a = state.analytics
                GateCard(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Showing ${formatInt(totalFiltered)} · Q ${if (totalFiltered > 0) "${state.currentIndex + 1}/$totalFiltered" else "0"}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = IbmPlexMono)
                            )
                            Text(
                                text = "✓${a.correct} · ✗${a.wrong} · Net ${a.legacyScore} · GATE ${a.gateScore}",
                                style = MaterialTheme.typography.labelSmall,
                                color = sem.mutedText
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedTextField(
                                value = jumpInput,
                                onValueChange = { if (it.length <= 5) jumpInput = it.filter(Char::isDigit) },
                                placeholder = { Text("#", style = MaterialTheme.typography.labelSmall) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.width(72.dp)
                            )
                            FilledTonalButton(
                                onClick = {
                                    val n = jumpInput.toIntOrNull()
                                    if (n != null && n in 1..totalFiltered) {
                                        onSetIndex(n - 1)
                                        jumpInput = ""
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Go") }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    ThinProgressBar(
                        progress = if (totalFiltered > 0) (state.currentIndex + 1).toFloat() / totalFiltered else 0f
                    )
                }
            }

            // Empty State or Active Question Card
            if (currentQ == null) {
                item {
                    GateCard(contentPadding = PaddingValues(28.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.SearchOff, contentDescription = null, tint = sem.mutedText, modifier = Modifier.size(40.dp))
                            Text("No questions match your filters", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Try resetting your domain, topic, status, or search text filters.",
                                style = MaterialTheme.typography.bodySmall,
                                color = sem.mutedText
                            )
                            Button(onClick = onResetFilters, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Reset All Filters")
                            }
                        }
                    }
                }
            } else {
                item {
                    GateCard(contentPadding = PaddingValues(16.dp)) {
                        // Metadata Line
                        val diffColor = when (currentQ.diff) {
                            "Hard" -> sem.danger
                            "Medium" -> sem.warning
                            else -> sem.success
                        }
                        Text(
                            text = "${currentQ.domain.shortLabel} · ${currentQ.topic} · ${currentQ.diff} · ${currentQ.exam} · ${currentQ.id}",
                            style = MaterialTheme.typography.labelSmall,
                            color = diffColor
                        )
                        if (currentQ.isDuplicateStem) {
                            Text(
                                text = "Duplicate stem of ${currentQ.canonicalId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = sem.warning
                            )
                        }
                        Spacer(Modifier.height(6.dp))

                        // Quick Actions Row (48dp touch targets)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            IconButton(
                                onClick = { onToggleBookmark(currentQ.id) },
                                modifier = Modifier.testTag("bookmark_button")
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark question",
                                    tint = if (isBookmarked) sem.warning else sem.mutedText
                                )
                            }
                            IconButton(onClick = { showNoteEditor = !showNoteEditor }) {
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = "Edit personal note",
                                    tint = if (existingNote.isNotBlank()) MaterialTheme.colorScheme.primary else sem.mutedText
                                )
                            }
                            IconButton(onClick = { showListDialog = true }) {
                                Icon(Icons.Default.CreateNewFolder, contentDescription = "Save to revision list", tint = sem.mutedText)
                            }
                            IconButton(onClick = { showReportDialog = true }) {
                                Icon(Icons.Default.Flag, contentDescription = "Flag question", tint = sem.mutedText)
                            }
                        }

                        // Question Stem
                        Text(
                            text = currentQ.q,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(14.dp))

                        // Options List
                        val letters = listOf("A", "B", "C", "D")
                        val isAnswered = savedAnswer != null
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            currentQ.opts.forEachIndexed { idx, opt ->
                                val isCorrectOpt = idx == currentQ.ans
                                val isSelectedWrong = isAnswered && savedAnswer?.selected == idx && !savedAnswer.correct
                                val borderColor = when {
                                    isAnswered && isCorrectOpt -> sem.success
                                    isSelectedWrong -> sem.danger
                                    else -> sem.subtleBorder
                                }
                                val bgColor = when {
                                    isAnswered && isCorrectOpt -> sem.successContainer
                                    isSelectedWrong -> sem.dangerContainer
                                    else -> MaterialTheme.colorScheme.surface
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = bgColor,
                                    border = BorderStroke(if (isAnswered && (isCorrectOpt || isSelectedWrong)) 1.5.dp else 1.dp, borderColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = !isAnswered) { onAnswer(currentQ.id, idx) }
                                        .testTag("option_$idx")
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
                                                .background(
                                                    when {
                                                        isAnswered && isCorrectOpt -> sem.success
                                                        isSelectedWrong -> sem.danger
                                                        else -> sem.surfaceMuted
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = letters.getOrElse(idx) { "${idx + 1}" },
                                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = IbmPlexMono),
                                                color = if (isAnswered && (isCorrectOpt || isSelectedWrong)) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = opt,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isAnswered && isCorrectOpt) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = "Correct answer", tint = sem.success, modifier = Modifier.size(20.dp))
                                        } else if (isSelectedWrong) {
                                            Icon(Icons.Default.Cancel, contentDescription = "Wrong choice", tint = sem.danger, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }

                        // Solution & Formula Explanation
                        if (savedAnswer != null) {
                            Spacer(Modifier.height(14.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = sem.surfaceMuted.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, sem.subtleBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        val labelText = when {
                                            savedAnswer.correct -> "✓ Correct — ${letters.getOrElse(currentQ.ans) { "" }}"
                                            savedAnswer.selected != null -> "✗ Incorrect — Correct: ${letters.getOrElse(currentQ.ans) { "" }}"
                                            else -> "Answer Revealed — ${letters.getOrElse(currentQ.ans) { "" }}"
                                        }
                                        val labelColor = when {
                                            savedAnswer.correct -> sem.success
                                            savedAnswer.selected != null -> sem.danger
                                            else -> sem.warning
                                        }
                                        Text(labelText, style = MaterialTheme.typography.labelLarge, color = labelColor, modifier = Modifier.weight(1f))
                                        TextButton(
                                            onClick = { onClearSingle(currentQ.id) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Retry")
                                        }
                                    }
                                    Text(
                                        text = if (savedAnswer.intervalDays > 0) "Next Review: in ${savedAnswer.intervalDays}d" else "Next Review: Urgent (Revision Queue)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = sem.mutedText
                                    )
                                    Text("Step-by-Step Solution", style = MaterialTheme.typography.labelLarge)
                                    Text(currentQ.sol, style = MaterialTheme.typography.bodyMedium)
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, sem.subtleBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(10.dp)) {
                                            Text(
                                                "FORMULA / KEY TAKEAWAY",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                currentQ.form,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = IbmPlexMono)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Personal Note Editor
                        if (showNoteEditor) {
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Personal Note (${currentQ.id})", style = MaterialTheme.typography.labelLarge)
                                    OutlinedTextField(
                                        value = noteDraft,
                                        onValueChange = { noteDraft = it },
                                        placeholder = { Text("Add your shortcut, mnemonic, or mistake reminder…") },
                                        minLines = 2,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        Button(
                                            onClick = { onSaveNote(currentQ.id, noteDraft) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Save Note") }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        // Bottom Previous / Show Answer / Next Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onPrev,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("prev_question_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                                Text("Prev")
                            }
                            Button(
                                onClick = { onReveal(currentQ.id) },
                                modifier = Modifier
                                    .weight(1.3f)
                                    .heightIn(min = 48.dp)
                                    .testTag("reveal_answer_button")
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (savedAnswer != null) "Shown" else "Answer", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onNext,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("next_question_button")
                            ) {
                                Text("Next")
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }
    }

    // Filters & Sort Bottom Sheet
    if (showFiltersSheet) {
        ModalBottomSheet(onDismissRequest = { showFiltersSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Filters & Sorting", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownSelector(
                        label = "Section",
                        selectedLabel = when (state.filters.sec) {
                            "technical" -> "Technical"
                            "quant" -> "Quant Aptitude"
                            "reasoning" -> "Reasoning / Verbal"
                            else -> "All Sections"
                        },
                        options = listOf(
                            "all" to "All Sections",
                            "technical" to "Technical (ECE + Math + CS)",
                            "quant" to "Quantitative Aptitude",
                            "reasoning" to "Reasoning / Verbal"
                        ),
                        onSelect = { s -> onUpdateFilters(true) { it.copy(sec = s) } },
                        modifier = Modifier.weight(1f)
                    )
                    DropdownSelector(
                        label = "Domain",
                        selectedLabel = state.filters.domain?.shortLabel ?: "All Domains",
                        options = listOf(null to "All Domains") + SubjectDomain.entries.map { it to it.label },
                        onSelect = { d -> onUpdateFilters(true) { it.copy(domain = d, topic = "all") } },
                        modifier = Modifier.weight(1f)
                    )
                }
                DropdownSelector(
                    label = "Topic (${state.availableTopics.size})",
                    selectedLabel = if (state.filters.topic == "all") "All Topics" else state.filters.topic,
                    options = listOf("all" to "All Topics (${state.availableTopics.size})") + state.availableTopics.map { it.first to "${it.first} (${it.second})" },
                    onSelect = { t -> onUpdateFilters(true) { it.copy(topic = t) } }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownSelector(
                        label = "Difficulty",
                        selectedLabel = if (state.filters.diff == "all") "All Levels" else state.filters.diff,
                        options = listOf("all" to "All Levels", "Easy" to "Easy", "Medium" to "Medium", "Hard" to "Hard"),
                        onSelect = { d -> onUpdateFilters(true) { it.copy(diff = d) } },
                        modifier = Modifier.weight(1f)
                    )
                    DropdownSelector(
                        label = "Exam",
                        selectedLabel = if (state.filters.exam == "all") "All Exams" else state.filters.exam,
                        options = listOf("all" to "All Exams", "GATE" to "GATE", "Placement" to "Placement", "GATE + Placement" to "GATE + Placement"),
                        onSelect = { e -> onUpdateFilters(true) { it.copy(exam = e) } },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownSelector(
                        label = "Status",
                        selectedLabel = state.filters.status.label,
                        options = StatusFilter.entries.map { it to it.label },
                        onSelect = { st -> onUpdateFilters(true) { it.copy(status = st) } },
                        modifier = Modifier.weight(1f)
                    )
                    DropdownSelector(
                        label = "Sort By",
                        selectedLabel = state.filters.sortBy.label,
                        options = SortOption.entries.map { it to it.label },
                        onSelect = { s -> onUpdateFilters(true) { it.copy(sortBy = s) } },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Unique stems only", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = state.filters.uniqueStemsOnly,
                        onCheckedChange = { v -> onUpdateFilters(true) { it.copy(uniqueStemsOnly = v) } }
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onResetFilters(); showFiltersSheet = false }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Reset")
                    }
                    Button(onClick = { showFiltersSheet = false }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Apply (${formatInt(state.filteredQuestions.size)})")
                    }
                }
            }
        }
    }

    // Paginated Question Grid Dialog
    if (showGridDialog && state.filteredQuestions.isNotEmpty()) {
        var gridPage by remember { mutableIntStateOf(state.currentIndex / 50) }
        val totalPages = ((state.filteredQuestions.size - 1) / 50) + 1
        val startIdx = gridPage * 50
        val slice = state.filteredQuestions.drop(startIdx).take(50)

        AlertDialog(
            onDismissRequest = { showGridDialog = false },
            title = { Text("Question Palette (${startIdx + 1}–${startIdx + slice.size})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.height(300.dp)
                    ) {
                        itemsIndexed(slice) { offset, q ->
                            val absIdx = startIdx + offset
                            val ans = state.storage.answers[q.id]
                            val bg = when {
                                ans?.correct == true -> sem.success
                                ans?.correct == false && ans.selected != null -> sem.danger
                                ans?.revealed == true -> sem.warning
                                else -> sem.surfaceMuted
                            }
                            val fg = if (ans != null) Color.White else MaterialTheme.colorScheme.onSurface
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = bg,
                                border = if (absIdx == state.currentIndex) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable {
                                        onSetIndex(absIdx)
                                        showGridDialog = false
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("${absIdx + 1}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = IbmPlexMono), color = fg)
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { if (gridPage > 0) gridPage-- }, enabled = gridPage > 0, modifier = Modifier.heightIn(min = 48.dp)) { Text("← Prev") }
                        Text("Page ${gridPage + 1}/$totalPages", style = MaterialTheme.typography.labelSmall)
                        TextButton(onClick = { if (gridPage < totalPages - 1) gridPage++ }, enabled = gridPage < totalPages - 1, modifier = Modifier.heightIn(min = 48.dp)) { Text("Next →") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGridDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
            }
        )
    }

    // Add to Custom Revision List Dialog
    if (showListDialog && currentQ != null) {
        AlertDialog(
            onDismissRequest = { showListDialog = false },
            title = { Text("Save to Revision List") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.storage.customLists.forEach { lst ->
                        val has = lst.questionIds.contains(currentQ.id)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, sem.subtleBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { onToggleInList(lst.id, currentQ.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(lst.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                if (has) Icon(Icons.Default.Check, contentDescription = "Added", tint = sem.success)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showListDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Done") }
            }
        )
    }

    // Flag / Report Question Dialog
    if (showReportDialog && currentQ != null) {
        var reason by remember { mutableStateOf("unclear_explanation") }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Flag Question ${currentQ.id}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Original questions are preserved intact. Flagging saves a note to your local review log.",
                        style = MaterialTheme.typography.bodySmall,
                        color = sem.mutedText
                    )
                    DropdownSelector(
                        label = "Issue Category",
                        selectedLabel = when (reason) {
                            "wrong_answer" -> "Suspected answer key issue"
                            "typo_in_question" -> "Typographical issue"
                            "duplicate_question" -> "Duplicate stem"
                            "other" -> "Other note"
                            else -> "Unclear explanation"
                        },
                        options = listOf(
                            "unclear_explanation" to "Explanation needs detail",
                            "wrong_answer" to "Suspected answer key issue",
                            "typo_in_question" to "Formatting / typo",
                            "duplicate_question" to "Duplicate question stem",
                            "other" to "Other note"
                        ),
                        onSelect = { reason = it }
                    )
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        placeholder = { Text("Describe the observation…") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitReport(currentQ.id, reason, comment)
                        showReportDialog = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Save Flag") }
            }
        )
    }

    // Reset All Progress Confirmation Dialog
    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset All Progress?") },
            text = { Text("This clears all saved answers, streak, and daily activity. Bookmarks and notes stay intact.") },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAllProgress()
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = sem.danger),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Reset") }
            }
        )
    }
}

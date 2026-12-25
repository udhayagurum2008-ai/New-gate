package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class GateUiState(
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val activeTab: AppTab = AppTab.DASHBOARD,
    val practiceMode: PracticeMode = PracticeMode.NORMAL,
    val filters: FilterState = FilterState(),
    val filteredQuestions: List<EnrichedQuestion> = emptyList(),
    val availableTopics: List<Pair<String, Int>> = emptyList(),
    val currentIndex: Int = 0,
    val isCustomDeck: Boolean = false,
    val storage: PlatformStorageData = GateStorage.defaultStorageData(),
    val audit: AuditReport = AuditReport(),
    val analytics: AnalyticsSummary = AnalyticsSummary(),
    val formulas: List<FormulaCardItem> = emptyList(),
    val formulaInitialTopic: String = "all",
    val examState: ExamSessionState = ExamSessionState(),
    val toastMessage: String? = null,
    val questionStartTimeMs: Long = System.currentTimeMillis()
) {
    val currentQuestion: EnrichedQuestion?
        get() = filteredQuestions.getOrNull(currentIndex)

    val todayAnsweredCount: Int
        get() = storage.dailyActivity[GateStorage.getTodayIso()]?.questionsAnswered ?: 0
}

class GateViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(GateUiState())
    val uiState: StateFlow<GateUiState> = _uiState.asStateFlow()

    var allQuestions: List<EnrichedQuestion> = emptyList()
        private set
    var questionsById: Map<String, EnrichedQuestion> = emptyMap()
        private set

    private var customDeckOrder: List<EnrichedQuestion>? = null
    private var studyTimerJob: Job? = null
    private var examTimerJob: Job? = null
    private var saveJob: Job? = null
    private var filterJob: Job? = null
    private var analyticsJob: Job? = null

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            runCatching {
                val loaded = QuestionBankLoader.loadFromAssets(getApplication())
                val stored = GateStorage.load(getApplication())
                val formulas = withContext(Dispatchers.Default) {
                    FormulaLibrary.buildCompleteFormulaLibrary(loaded.questions)
                }
                val analytics = withContext(Dispatchers.Default) {
                    GateEngine.computeAnalytics(loaded.questions, stored.answers, stored.bookmarks)
                }
                val topics = withContext(Dispatchers.Default) {
                    GateEngine.getAvailableTopics(loaded.questions, "all", null)
                }
                Triple(loaded, stored, Triple(formulas, analytics, topics))
            }.onSuccess { (loaded, stored, computed) ->
                allQuestions = loaded.questions
                questionsById = loaded.questionsById
                val (formulas, analytics, topics) = computed
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadError = null,
                        storage = stored,
                        audit = loaded.audit,
                        formulas = formulas,
                        analytics = analytics,
                        filteredQuestions = loaded.questions,
                        availableTopics = topics,
                        questionStartTimeMs = System.currentTimeMillis()
                    )
                }
                startStudyTimeTracker()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadError = err.message ?: "Failed to load question bank assets."
                    )
                }
            }
        }
    }

    private fun startStudyTimeTracker() {
        studyTimerJob?.cancel()
        studyTimerJob = viewModelScope.launch {
            while (true) {
                delay(5000L)
                val today = GateStorage.getTodayIso()
                _uiState.update { state ->
                    val prevDay = state.storage.dailyActivity[today] ?: DailyActivityEntry()
                    val nextStorage = state.storage.copy(
                        totalPracticeTimeSec = state.storage.totalPracticeTimeSec + 5,
                        dailyActivity = state.storage.dailyActivity + (
                            today to prevDay.copy(studySeconds = prevDay.studySeconds + 5)
                        )
                    )
                    state.copy(storage = nextStorage)
                }
                schedulePersist()
            }
        }
    }

    private fun schedulePersist() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(400L)
            GateStorage.save(getApplication(), _uiState.value.storage)
        }
    }

    private fun refreshAnalytics() {
        analyticsJob?.cancel()
        analyticsJob = viewModelScope.launch {
            val st = _uiState.value.storage
            val analytics = withContext(Dispatchers.Default) {
                GateEngine.computeAnalytics(allQuestions, st.answers, st.bookmarks)
            }
            _uiState.update { it.copy(analytics = analytics) }
        }
    }

    private fun refreshFiltered(resetIndex: Boolean = false) {
        val deck = customDeckOrder
        if (deck != null) {
            _uiState.update {
                val safeIdx = if (resetIndex || it.currentIndex >= deck.size) 0 else it.currentIndex
                it.copy(filteredQuestions = deck, isCustomDeck = true, currentIndex = safeIdx)
            }
            return
        }
        filterJob?.cancel()
        filterJob = viewModelScope.launch {
            val st = _uiState.value
            val bookmarkSet = st.storage.bookmarks.toSet()
            val (filtered, topics) = withContext(Dispatchers.Default) {
                val f = GateEngine.filterAndSortQuestions(
                    allQuestions, st.filters, st.storage.answers, bookmarkSet, st.storage.customLists
                )
                val t = GateEngine.getAvailableTopics(allQuestions, st.filters.sec, st.filters.domain)
                f to t
            }
            _uiState.update {
                val safeIdx = if (resetIndex || it.currentIndex >= filtered.size) 0 else it.currentIndex
                it.copy(
                    filteredQuestions = filtered,
                    availableTopics = topics,
                    isCustomDeck = false,
                    currentIndex = safeIdx
                )
            }
        }
    }

    private fun updateStorageAndSync(
        recomputeAnalytics: Boolean = false,
        recomputeFilter: Boolean = false,
        transform: (PlatformStorageData) -> PlatformStorageData
    ) {
        _uiState.update { state ->
            val updated = transform(state.storage)
            val withStreak = updated.copy(streakDays = GateStorage.computeStreak(updated.dailyActivity))
            state.copy(storage = withStreak)
        }
        schedulePersist()
        if (recomputeAnalytics) refreshAnalytics()
        if (recomputeFilter) refreshFiltered(resetIndex = false)
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun navigateToTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun toggleTheme() {
        updateStorageAndSync { st ->
            st.copy(theme = if (st.theme == "dark") "light" else "dark")
        }
    }

    fun updateFilters(resetIndex: Boolean = true, transform: (FilterState) -> FilterState) {
        customDeckOrder = null
        _uiState.update { it.copy(filters = transform(it.filters)) }
        refreshFiltered(resetIndex = resetIndex)
    }

    fun resetFilters() {
        customDeckOrder = null
        _uiState.update { it.copy(filters = FilterState(), currentIndex = 0) }
        refreshFiltered(resetIndex = true)
    }

    fun setCurrentIndex(index: Int) {
        val maxIdx = (_uiState.value.filteredQuestions.size - 1).coerceAtLeast(0)
        val clamped = index.coerceIn(0, maxIdx)
        _uiState.update { it.copy(currentIndex = clamped, questionStartTimeMs = System.currentTimeMillis()) }
    }

    fun nextQuestion() {
        val size = _uiState.value.filteredQuestions.size
        if (size == 0) return
        val next = if (_uiState.value.currentIndex < size - 1) _uiState.value.currentIndex + 1 else 0
        setCurrentIndex(next)
    }

    fun prevQuestion() {
        val size = _uiState.value.filteredQuestions.size
        if (size == 0) return
        val prev = if (_uiState.value.currentIndex > 0) _uiState.value.currentIndex - 1 else size - 1
        setCurrentIndex(prev)
    }

    fun shuffleFiltered() {
        val copy = _uiState.value.filteredQuestions.shuffled()
        customDeckOrder = copy
        _uiState.update {
            it.copy(
                filteredQuestions = copy,
                isCustomDeck = true,
                currentIndex = 0,
                questionStartTimeMs = System.currentTimeMillis()
            )
        }
        showToast("Shuffled ${copy.size} questions")
    }

    fun startMode(
        mode: PracticeMode,
        domain: SubjectDomain? = null,
        topic: String? = null
    ) {
        _uiState.update {
            it.copy(
                practiceMode = mode,
                activeTab = AppTab.PRACTICE,
                currentIndex = 0,
                questionStartTimeMs = System.currentTimeMillis()
            )
        }
        when (mode) {
            PracticeMode.WEAKNESS -> {
                viewModelScope.launch {
                    val weakSet = withContext(Dispatchers.Default) {
                        GateEngine.buildWeaknessPracticeSet(allQuestions, _uiState.value.storage.answers, 40)
                    }
                    customDeckOrder = weakSet
                    refreshFiltered(resetIndex = true)
                }
            }
            PracticeMode.RANDOM -> {
                viewModelScope.launch {
                    val randSet = withContext(Dispatchers.Default) {
                        allQuestions.filter { !it.isDuplicateStem }.shuffled().take(20)
                    }
                    customDeckOrder = randSet
                    refreshFiltered(resetIndex = true)
                }
            }
            PracticeMode.REVISION -> {
                customDeckOrder = null
                val analytics = _uiState.value.analytics
                val targetStatus = when {
                    analytics.dueForRevisionCount > 0 -> StatusFilter.DUE_REVISION
                    analytics.bookmarkedCount > 0 -> StatusFilter.BOOKMARKED
                    else -> StatusFilter.ANSWERED
                }
                _uiState.update { it.copy(filters = FilterState(status = targetStatus)) }
                refreshFiltered(resetIndex = true)
            }
            PracticeMode.TOPIC -> {
                customDeckOrder = null
                _uiState.update {
                    it.copy(filters = FilterState(domain = domain, topic = topic ?: "all"))
                }
                refreshFiltered(resetIndex = true)
            }
            PracticeMode.NORMAL -> {
                customDeckOrder = null
                if (domain != null || topic != null) {
                    _uiState.update {
                        it.copy(filters = FilterState(domain = domain, topic = topic ?: "all"))
                    }
                }
                refreshFiltered(resetIndex = true)
            }
            PracticeMode.EXAM -> {
                // Keep existing exam setup or running session
            }
        }
    }

    fun launchRevisionFilter(status: StatusFilter, listId: String? = null) {
        customDeckOrder = null
        _uiState.update {
            it.copy(
                practiceMode = PracticeMode.REVISION,
                activeTab = AppTab.PRACTICE,
                filters = FilterState(
                    status = if (listId != null) StatusFilter.ALL else status,
                    revisionListId = listId ?: "all"
                ),
                currentIndex = 0,
                questionStartTimeMs = System.currentTimeMillis()
            )
        }
        refreshFiltered(resetIndex = true)
    }

    fun jumpToQuestion(questionId: String) {
        customDeckOrder = null
        val idx = allQuestions.indexOfFirst { it.id == questionId }.coerceAtLeast(0)
        _uiState.update {
            it.copy(
                filters = FilterState(),
                practiceMode = PracticeMode.NORMAL,
                activeTab = AppTab.PRACTICE,
                filteredQuestions = allQuestions,
                isCustomDeck = false,
                currentIndex = idx,
                questionStartTimeMs = System.currentTimeMillis()
            )
        }
    }

    fun openFormulasForTopic(topic: String) {
        _uiState.update {
            it.copy(formulaInitialTopic = topic, activeTab = AppTab.FORMULAS)
        }
    }

    fun clearFormulaInitialTopic() {
        _uiState.update { it.copy(formulaInitialTopic = "all") }
    }

    fun answerQuestion(questionId: String, selectedIndex: Int) {
        val q = questionsById[questionId] ?: return
        if (_uiState.value.storage.answers.containsKey(questionId)) return
        val elapsed = (System.currentTimeMillis() - _uiState.value.questionStartTimeMs).coerceAtLeast(500L)
        val isCorrect = selectedIndex == q.ans
        val today = GateStorage.getTodayIso()
        updateStorageAndSync(recomputeAnalytics = true, recomputeFilter = false) { st ->
            val record = GateEngine.calculateSpacedRepetition(
                prev = st.answers[questionId],
                selected = selectedIndex,
                isCorrect = isCorrect,
                revealed = false,
                timeSpentMs = elapsed
            )
            val prevDay = st.dailyActivity[today] ?: DailyActivityEntry()
            st.copy(
                lastActiveDate = today,
                answers = st.answers + (questionId to record),
                dailyActivity = st.dailyActivity + (
                    today to prevDay.copy(
                        questionsAnswered = prevDay.questionsAnswered + 1,
                        correct = prevDay.correct + if (isCorrect) 1 else 0
                    )
                )
            )
        }
    }

    fun revealAnswer(questionId: String) {
        if (_uiState.value.storage.answers.containsKey(questionId)) return
        val elapsed = (System.currentTimeMillis() - _uiState.value.questionStartTimeMs).coerceAtLeast(500L)
        updateStorageAndSync(recomputeAnalytics = true, recomputeFilter = false) { st ->
            val record = GateEngine.calculateSpacedRepetition(
                prev = st.answers[questionId],
                selected = null,
                isCorrect = false,
                revealed = true,
                timeSpentMs = elapsed
            )
            st.copy(answers = st.answers + (questionId to record))
        }
    }

    fun clearSingleQuestion(questionId: String) {
        updateStorageAndSync(recomputeAnalytics = true, recomputeFilter = false) { st ->
            st.copy(answers = st.answers - questionId)
        }
        _uiState.update { it.copy(questionStartTimeMs = System.currentTimeMillis()) }
    }

    fun toggleBookmark(questionId: String) {
        updateStorageAndSync(recomputeAnalytics = true, recomputeFilter = _uiState.value.filters.status == StatusFilter.BOOKMARKED) { st ->
            val next = if (st.bookmarks.contains(questionId)) {
                st.bookmarks.filter { it != questionId }
            } else {
                listOf(questionId) + st.bookmarks
            }
            st.copy(bookmarks = next)
        }
    }

    fun saveNote(questionId: String, text: String) {
        updateStorageAndSync { st ->
            st.copy(
                notes = st.notes + (
                    questionId to QuestionNote(
                        questionId = questionId,
                        text = text.trim(),
                        updatedAt = System.currentTimeMillis()
                    )
                )
            )
        }
        showToast("Personal note saved for $questionId")
    }

    fun submitReport(questionId: String, reason: String, comment: String) {
        updateStorageAndSync { st ->
            val report = QuestionReport(
                questionId = questionId,
                reason = reason,
                comment = comment.trim(),
                createdAt = System.currentTimeMillis()
            )
            st.copy(reports = listOf(report) + st.reports)
        }
        showToast("Question $questionId flagged for review")
    }

    fun toggleQuestionInList(listId: String, questionId: String) {
        updateStorageAndSync { st ->
            st.copy(
                customLists = st.customLists.map { list ->
                    if (list.id != listId) list
                    else {
                        val updated = if (list.questionIds.contains(questionId)) {
                            list.questionIds.filter { it != questionId }
                        } else {
                            list.questionIds + questionId
                        }
                        list.copy(questionIds = updated)
                    }
                }
            )
        }
    }

    fun createCustomList(name: String, description: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val newList = CustomRevisionList(
            id = "list_${System.currentTimeMillis()}",
            name = trimmed,
            description = description.trim(),
            questionIds = emptyList(),
            createdAt = System.currentTimeMillis()
        )
        updateStorageAndSync { st -> st.copy(customLists = listOf(newList) + st.customLists) }
        showToast("Created list \"$trimmed\"")
    }

    fun deleteCustomList(listId: String) {
        updateStorageAndSync { st ->
            st.copy(customLists = st.customLists.filter { it.id != listId })
        }
    }

    fun incrementRevisionSession() {
        updateStorageAndSync { st ->
            st.copy(
                studyPlan = st.studyPlan.copy(
                    completedRevisionSessions = st.studyPlan.completedRevisionSessions + 1
                )
            )
        }
    }

    fun toggleSaveFormula(formulaId: String) {
        updateStorageAndSync { st ->
            val next = if (st.savedFormulas.contains(formulaId)) {
                st.savedFormulas.filter { it != formulaId }
            } else {
                listOf(formulaId) + st.savedFormulas
            }
            st.copy(savedFormulas = next)
        }
    }

    fun updateStudyPlan(plan: StudyPlanConfig) {
        updateStorageAndSync { st -> st.copy(studyPlan = plan) }
    }

    fun resetAllProgress() {
        updateStorageAndSync(recomputeAnalytics = true, recomputeFilter = true) { st ->
            st.copy(answers = emptyMap(), dailyActivity = emptyMap(), streakDays = 0)
        }
        showToast("All question progress cleared")
    }

    fun exportBackupJson(): String = GateStorage.exportPrettyJson(_uiState.value.storage)

    fun importBackupJson(raw: String): Result<Unit> {
        val res = GateStorage.validateAndImport(raw)
        return res.map { restored ->
            _uiState.update { it.copy(storage = restored) }
            schedulePersist()
            refreshAnalytics()
            refreshFiltered(resetIndex = false)
            showToast("Backup restored successfully")
        }
    }

    // =========================================================================
    // EXAM SIMULATION
    // =========================================================================

    fun updateExamSetup(
        poolMode: String? = null,
        questionCount: Int? = null,
        durationMinutes: Int? = null,
        schemeId: String? = null
    ) {
        _uiState.update { st ->
            val e = st.examState
            st.copy(
                examState = e.copy(
                    poolMode = poolMode ?: e.poolMode,
                    questionCount = questionCount ?: e.questionCount,
                    durationMinutes = durationMinutes ?: e.durationMinutes,
                    selectedSchemeId = schemeId ?: e.selectedSchemeId
                )
            )
        }
    }

    fun startExam() {
        val st = _uiState.value
        val cfg = st.examState
        viewModelScope.launch {
            val selected = withContext(Dispatchers.Default) {
                val pool = when (cfg.poolMode) {
                    "ece_gate" -> allQuestions.filter {
                        !it.isDuplicateStem && (
                            it.domain == SubjectDomain.ECE_CORE ||
                                it.domain == SubjectDomain.ENG_MATH ||
                                it.exam.contains("GATE")
                            )
                    }
                    "placement_full" -> allQuestions.filter {
                        !it.isDuplicateStem && it.exam.contains("Placement")
                    }
                    else -> if (st.filteredQuestions.size >= cfg.questionCount) st.filteredQuestions else allQuestions
                }
                pool.shuffled().take(cfg.questionCount.coerceAtMost(pool.size))
            }
            _uiState.update {
                it.copy(
                    examState = it.examState.copy(
                        status = ExamStatus.RUNNING,
                        questions = selected,
                        currentIndex = 0,
                        selections = emptyMap(),
                        markedReview = emptySet(),
                        remainingSec = cfg.durationMinutes * 60,
                        lastResult = null
                    )
                )
            }
            startExamTimer()
        }
    }

    private fun startExamTimer() {
        examTimerJob?.cancel()
        examTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val currentExam = _uiState.value.examState
                if (currentExam.status != ExamStatus.RUNNING) break
                val nextSec = currentExam.remainingSec - 1
                if (nextSec <= 0) {
                    _uiState.update { it.copy(examState = it.examState.copy(remainingSec = 0)) }
                    finishExam()
                    break
                } else {
                    _uiState.update { it.copy(examState = it.examState.copy(remainingSec = nextSec)) }
                }
            }
        }
    }

    fun selectExamOption(questionId: String, optionIndex: Int?) {
        _uiState.update { st ->
            st.copy(
                examState = st.examState.copy(
                    selections = st.examState.selections + (questionId to optionIndex)
                )
            )
        }
    }

    fun toggleExamMarkReview(questionId: String) {
        _uiState.update { st ->
            val current = st.examState.markedReview
            val next = if (current.contains(questionId)) current - questionId else current + questionId
            st.copy(examState = st.examState.copy(markedReview = next))
        }
    }

    fun setExamIndex(index: Int) {
        _uiState.update { st ->
            val maxIdx = (st.examState.questions.size - 1).coerceAtLeast(0)
            st.copy(examState = st.examState.copy(currentIndex = index.coerceIn(0, maxIdx)))
        }
    }

    fun setExamStatus(status: ExamStatus) {
        _uiState.update { st ->
            st.copy(examState = st.examState.copy(status = status))
        }
        if (status == ExamStatus.RUNNING) startExamTimer()
        else if (status == ExamStatus.SETUP || status == ExamStatus.COMPLETED) examTimerJob?.cancel()
    }

    fun finishExam() {
        examTimerJob?.cancel()
        val cfg = _uiState.value.examState
        if (cfg.questions.isEmpty()) return
        val scheme = GateEngine.EXAM_MARKING_SCHEMES.firstOrNull { it.id == cfg.selectedSchemeId }
            ?: GateEngine.EXAM_MARKING_SCHEMES.first()
        val timeLimitSec = cfg.durationMinutes * 60
        val durationSec = (timeLimitSec - cfg.remainingSec).coerceAtLeast(1)
        val title = when (cfg.poolMode) {
            "ece_gate" -> "GATE ECE Mock (${cfg.questions.size} Q)"
            "placement_full" -> "Placement Mock (${cfg.questions.size} Q)"
            else -> "Custom Mock Exam (${cfg.questions.size} Q)"
        }
        val result = GateEngine.calculateExamResult(
            cfg.questions, cfg.selections, scheme, durationSec, timeLimitSec, title
        )
        _uiState.update { st ->
            st.copy(
                examState = st.examState.copy(
                    status = ExamStatus.COMPLETED,
                    lastResult = result
                )
            )
        }
        val today = GateStorage.getTodayIso()
        val perQMs = ((durationSec * 1000L) / result.attempted.coerceAtLeast(1))
        updateStorageAndSync(recomputeAnalytics = true, recomputeFilter = false) { st ->
            val nextAnswers = st.answers.toMutableMap()
            var newlyAnswered = 0
            var newlyCorrect = 0
            for (q in cfg.questions) {
                val sel = cfg.selections[q.id] ?: continue
                val isCorrect = sel == q.ans
                nextAnswers[q.id] = GateEngine.calculateSpacedRepetition(
                    prev = st.answers[q.id],
                    selected = sel,
                    isCorrect = isCorrect,
                    revealed = false,
                    timeSpentMs = perQMs
                )
                newlyAnswered++
                if (isCorrect) newlyCorrect++
            }
            val prevDay = st.dailyActivity[today] ?: DailyActivityEntry()
            st.copy(
                lastActiveDate = today,
                answers = nextAnswers,
                examHistory = listOf(result) + st.examHistory,
                dailyActivity = st.dailyActivity + (
                    today to prevDay.copy(
                        questionsAnswered = prevDay.questionsAnswered + newlyAnswered,
                        correct = prevDay.correct + newlyCorrect
                    )
                )
            )
        }
    }

    override fun onCleared() {
        studyTimerJob?.cancel()
        examTimerJob?.cancel()
        saveJob?.cancel()
        super.onCleared()
    }
}

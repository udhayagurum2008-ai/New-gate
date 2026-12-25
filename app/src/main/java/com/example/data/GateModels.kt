package com.example.data

import kotlinx.serialization.Serializable

@Serializable
enum class SubjectDomain(val key: String, val label: String, val shortLabel: String) {
    ECE_CORE("ece_core", "GATE ECE Core Subjects", "ECE Core"),
    ENG_MATH("eng_math", "Engineering Mathematics", "Eng. Math"),
    CS_PLACEMENT("cs_placement", "CS / IT & Coding Placement", "CS & Coding"),
    QUANT_APTITUDE("quant_aptitude", "Quantitative Aptitude", "Quant Aptitude"),
    REASONING_VERBAL("reasoning_verbal", "Logical Reasoning & Verbal", "Reasoning & Verbal");

    companion object {
        fun fromKey(key: String): SubjectDomain = entries.firstOrNull { it.key == key } ?: CS_PLACEMENT
    }
}

enum class PracticeMode(val label: String, val shortLabel: String) {
    NORMAL("Normal Practice", "Normal"),
    EXAM("Exam Simulation", "Exam"),
    TOPIC("Topic Practice", "Topic"),
    WEAKNESS("Weakness Practice", "Weakness"),
    REVISION("Revision Mode", "Revision"),
    RANDOM("Random Challenge", "Random")
}

enum class StatusFilter(val label: String) {
    ALL("All Questions"),
    UNANSWERED("Unanswered"),
    ANSWERED("Answered"),
    CORRECT("Correct"),
    WRONG("Wrong"),
    REVEALED("Answer Revealed"),
    BOOKMARKED("Bookmarked"),
    DUE_REVISION("Due for Revision"),
    REPEATED_MISTAKES("Repeated Mistakes (2+)")
}

enum class SortOption(val label: String) {
    DEFAULT("Default Order"),
    ID_ASC("Question ID"),
    DIFFICULTY_ASC("Easy -> Hard"),
    DIFFICULTY_DESC("Hard -> Easy"),
    MOST_MISTAKES("Most Mistakes"),
    RECENTLY_ATTEMPTED("Recently Attempted")
}

enum class AppTab(val label: String) {
    DASHBOARD("Dashboard"),
    PRACTICE("Practice"),
    LEARNING("Learn"),
    FORMULAS("Formulas"),
    REVISION("Revision"),
    ANALYTICS("Analytics"),
    PLANNER("Planner")
}

data class EnrichedQuestion(
    val id: String,
    val sec: String,
    val topic: String,
    val diff: String,
    val q: String,
    val opts: List<String>,
    val ans: Int,
    val sol: String,
    val form: String,
    val exam: String,
    val domain: SubjectDomain,
    val searchIndex: String,
    val isDuplicateStem: Boolean,
    val canonicalId: String,
    val sourceFile: String
)

@Serializable
data class AnswerRecord(
    val selected: Int? = null,
    val correct: Boolean = false,
    val revealed: Boolean = false,
    val time: Long = 0L,
    val timeSpentMs: Long = 0L,
    val attempts: Int = 0,
    val wrongCount: Int = 0,
    val intervalDays: Int = 0,
    val easeFactor: Double = 2.5,
    val nextReviewAt: Long = 0L
)

@Serializable
data class QuestionNote(
    val questionId: String,
    val text: String,
    val updatedAt: Long
)

@Serializable
data class QuestionReport(
    val questionId: String,
    val reason: String,
    val comment: String,
    val createdAt: Long
)

@Serializable
data class CustomRevisionList(
    val id: String,
    val name: String,
    val description: String = "",
    val questionIds: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class ExamMarkingScheme(
    val id: String,
    val name: String,
    val correctMarks: Double,
    val negativeMarks: Double,
    val description: String
)

@Serializable
data class TopicExamBreakdown(
    val total: Int = 0,
    val correct: Int = 0,
    val wrong: Int = 0
)

@Serializable
data class ExamSessionResult(
    val id: String,
    val title: String,
    val mode: String,
    val createdAt: Long,
    val durationSec: Int,
    val timeLimitSec: Int,
    val totalQuestions: Int,
    val attempted: Int,
    val correct: Int,
    val wrong: Int,
    val unanswered: Int,
    val score: Double,
    val maxScore: Double,
    val accuracy: Double,
    val markingScheme: ExamMarkingScheme,
    val topicBreakdown: Map<String, TopicExamBreakdown> = emptyMap(),
    val questionIds: List<String> = emptyList()
)

@Serializable
data class StudyTask(
    val id: String,
    val title: String,
    val domain: String = "ece_core",
    val topic: String? = null,
    val targetQuestions: Int = 20,
    val completed: Boolean = false,
    val dueDate: String = ""
)

@Serializable
data class StudyPlanConfig(
    val targetExam: String = "GATE + PSU + Placements",
    val targetDate: String = "",
    val dailyQuestionGoal: Int = 30,
    val dailyStudyMinutesGoal: Int = 90,
    val weeklyRevisionTarget: Int = 50,
    val tasks: List<StudyTask> = emptyList(),
    val completedRevisionSessions: Int = 0
)

@Serializable
data class DailyActivityEntry(
    val questionsAnswered: Int = 0,
    val correct: Int = 0,
    val studySeconds: Int = 0
)

@Serializable
data class PlatformStorageData(
    val version: Int = 2,
    val answers: Map<String, AnswerRecord> = emptyMap(),
    val bookmarks: List<String> = emptyList(),
    val savedFormulas: List<String> = listOf("f_ece_nt_1", "f_ece_ss_1", "f_math_la_1"),
    val notes: Map<String, QuestionNote> = emptyMap(),
    val reports: List<QuestionReport> = emptyList(),
    val customLists: List<CustomRevisionList> = emptyList(),
    val examHistory: List<ExamSessionResult> = emptyList(),
    val studyPlan: StudyPlanConfig = StudyPlanConfig(),
    val totalPracticeTimeSec: Int = 0,
    val dailyActivity: Map<String, DailyActivityEntry> = emptyMap(),
    val streakDays: Int = 0,
    val lastActiveDate: String = "",
    val theme: String = "light"
)

data class FilterState(
    val sec: String = "all",
    val domain: SubjectDomain? = null,
    val topic: String = "all",
    val diff: String = "all",
    val exam: String = "all",
    val status: StatusFilter = StatusFilter.ALL,
    val search: String = "",
    val sortBy: SortOption = SortOption.DEFAULT,
    val uniqueStemsOnly: Boolean = false,
    val revisionListId: String = "all"
)

data class AuditAnomaly(
    val id: String,
    val type: String,
    val description: String,
    val canonicalId: String? = null
)

data class AuditReport(
    val part1Count: Int = 0,
    val part2Count: Int = 0,
    val totalCount: Int = 0,
    val uniqueIdsCount: Int = 0,
    val uniqueStemsCount: Int = 0,
    val duplicateStemsCount: Int = 0,
    val validOptionsCount: Int = 0,
    val validAnsCount: Int = 0,
    val withSolutionCount: Int = 0,
    val withFormulaCount: Int = 0,
    val sampleAnomalies: List<AuditAnomaly> = emptyList(),
    val isHealthy: Boolean = false
)

data class DomainStat(
    val domain: SubjectDomain,
    val label: String,
    val total: Int = 0,
    val attempted: Int = 0,
    val correct: Int = 0,
    val wrong: Int = 0,
    val accuracy: Double = 0.0,
    val completion: Double = 0.0
)

data class DifficultyStat(
    val diff: String,
    val total: Int = 0,
    val attempted: Int = 0,
    val correct: Int = 0,
    val wrong: Int = 0,
    val accuracy: Double = 0.0
)

data class TopicStat(
    val topic: String,
    val sec: String,
    val domain: SubjectDomain,
    val total: Int,
    val attempted: Int,
    val correct: Int,
    val wrong: Int,
    val revealed: Int,
    val accuracy: Double,
    val completionPercent: Double,
    val avgTimeMs: Long,
    val repeatedMistakes: Int
)

data class AnalyticsSummary(
    val totalQuestions: Int = 0,
    val attempted: Int = 0,
    val remaining: Int = 0,
    val correct: Int = 0,
    val wrong: Int = 0,
    val revealed: Int = 0,
    val accuracy: Double = 0.0,
    val gateScore: Double = 0.0,
    val legacyScore: Int = 0,
    val avgTimeSec: Double = 0.0,
    val repeatedMistakesCount: Int = 0,
    val dueForRevisionCount: Int = 0,
    val bookmarkedCount: Int = 0,
    val byDomain: Map<SubjectDomain, DomainStat> = emptyMap(),
    val byDifficulty: Map<String, DifficultyStat> = emptyMap(),
    val topicStats: List<TopicStat> = emptyList(),
    val weakestTopics: List<TopicStat> = emptyList(),
    val strongestTopics: List<TopicStat> = emptyList(),
    val recentQuestionIds: List<String> = emptyList(),
    val recommendations: List<String> = emptyList()
)

data class FormulaCardItem(
    val id: String,
    val title: String,
    val domain: SubjectDomain,
    val topic: String,
    val formula: String,
    val definition: String,
    val applicationHint: String,
    val isVerifiedCore: Boolean,
    val relatedQuestionIds: List<String> = emptyList()
)

data class ExamSessionState(
    val status: ExamStatus = ExamStatus.SETUP,
    val poolMode: String = "all_filtered",
    val questionCount: Int = 15,
    val durationMinutes: Int = 20,
    val selectedSchemeId: String = "gate_standard",
    val questions: List<EnrichedQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selections: Map<String, Int?> = emptyMap(),
    val markedReview: Set<String> = emptySet(),
    val remainingSec: Int = 1200,
    val lastResult: ExamSessionResult? = null
)

enum class ExamStatus {
    SETUP, RUNNING, REVIEW_CONFIRM, COMPLETED
}

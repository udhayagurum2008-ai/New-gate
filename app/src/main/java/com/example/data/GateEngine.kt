package com.example.data

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

object GateEngine {

    val ECE_CORE_TOPICS = setOf(
        "Network Theory",
        "Signals & Systems",
        "Electronic Devices",
        "Analog Circuits",
        "Digital Circuits",
        "Digital Logic",
        "Control Systems",
        "Communications",
        "Electromagnetics",
        "Computer Architecture"
    )

    val ENG_MATH_TOPICS = setOf(
        "Engineering Mathematics",
        "Linear Algebra",
        "Calculus",
        "Probability & Statistics",
        "Statistics",
        "Discrete Mathematics",
        "Graph Theory"
    )

    val CS_PLACEMENT_TOPICS = setOf(
        "C Programming",
        "Data Structures",
        "Heaps",
        "Graphs",
        "Algorithms",
        "Sorting",
        "Searching",
        "Dynamic Programming",
        "Greedy Algorithms",
        "Operating Systems",
        "File Systems",
        "Computer Networks",
        "DBMS",
        "Compiler Design",
        "Theory of Computation"
    )

    val EXAM_MARKING_SCHEMES = listOf(
        ExamMarkingScheme(
            id = "gate_standard",
            name = "GATE Standard (+1 / −0.33)",
            correctMarks = 1.0,
            negativeMarks = 1.0 / 3.0,
            description = "+1 mark for correct MCQ response, −1/3 negative penalty for wrong response, 0 for unattempted."
        ),
        ExamMarkingScheme(
            id = "gate_2mark",
            name = "GATE 2-Mark Pattern (+2 / −0.67)",
            correctMarks = 2.0,
            negativeMarks = 2.0 / 3.0,
            description = "+2 marks for correct MCQ response, −2/3 negative penalty for wrong response, 0 for unattempted."
        ),
        ExamMarkingScheme(
            id = "placement_noneg",
            name = "Placement Standard (+1 / 0)",
            correctMarks = 1.0,
            negativeMarks = 0.0,
            description = "+1 mark for correct response, no negative marking for wrong response."
        ),
        ExamMarkingScheme(
            id = "legacy_net",
            name = "Original Bank Net Score (+1 / −1)",
            correctMarks = 1.0,
            negativeMarks = 1.0,
            description = "Matches original net formula: Score = Correct − Wrong."
        )
    )

    fun classifyQuestionDomain(sec: String, topic: String): SubjectDomain = when {
        ECE_CORE_TOPICS.contains(topic) -> SubjectDomain.ECE_CORE
        ENG_MATH_TOPICS.contains(topic) -> SubjectDomain.ENG_MATH
        CS_PLACEMENT_TOPICS.contains(topic) -> SubjectDomain.CS_PLACEMENT
        sec == "reasoning" -> SubjectDomain.REASONING_VERBAL
        sec == "quant" -> SubjectDomain.QUANT_APTITUDE
        else -> SubjectDomain.CS_PLACEMENT
    }

    fun calculateSpacedRepetition(
        prev: AnswerRecord?,
        selected: Int?,
        isCorrect: Boolean,
        revealed: Boolean,
        timeSpentMs: Long,
        now: Long = System.currentTimeMillis()
    ): AnswerRecord {
        val prevAttempts = prev?.attempts ?: 0
        val prevWrongCount = prev?.wrongCount ?: 0
        val prevEase = prev?.easeFactor ?: 2.5
        val prevInterval = prev?.intervalDays ?: 0
        val prevTime = prev?.timeSpentMs ?: 0L

        if (revealed && selected == null) {
            return AnswerRecord(
                selected = null,
                correct = false,
                revealed = true,
                time = now,
                timeSpentMs = prevTime + timeSpentMs,
                attempts = prevAttempts + 1,
                wrongCount = prevWrongCount + 1,
                intervalDays = 0,
                easeFactor = max(1.3, prevEase - 0.2),
                nextReviewAt = now + 6L * 3600L * 1000L
            )
        }

        return if (isCorrect) {
            val nextInterval = when {
                prevInterval == 0 -> 1
                prevInterval == 1 -> 3
                prevInterval <= 3 -> 7
                else -> min(60, (prevInterval * prevEase).roundToInt())
            }
            val nextEase = min(3.0, prevEase + 0.1)
            AnswerRecord(
                selected = selected,
                correct = true,
                revealed = false,
                time = now,
                timeSpentMs = prevTime + timeSpentMs,
                attempts = prevAttempts + 1,
                wrongCount = prevWrongCount,
                intervalDays = nextInterval,
                easeFactor = nextEase,
                nextReviewAt = now + nextInterval.toLong() * 86_400_000L
            )
        } else {
            AnswerRecord(
                selected = selected,
                correct = false,
                revealed = false,
                time = now,
                timeSpentMs = prevTime + timeSpentMs,
                attempts = prevAttempts + 1,
                wrongCount = prevWrongCount + 1,
                intervalDays = 0,
                easeFactor = max(1.3, prevEase - 0.25),
                nextReviewAt = now + 4L * 3600L * 1000L
            )
        }
    }

    fun isQuestionDueForRevision(ans: AnswerRecord?, now: Long = System.currentTimeMillis()): Boolean {
        if (ans == null) return false
        if (!ans.correct) return true
        return ans.nextReviewAt in 1..now
    }

    fun getAvailableTopics(
        questions: List<EnrichedQuestion>,
        sec: String,
        domain: SubjectDomain?
    ): List<Pair<String, Int>> {
        val counts = HashMap<String, Int>()
        for (q in questions) {
            if (sec != "all" && q.sec != sec) continue
            if (domain != null && q.domain != domain) continue
            counts[q.topic] = (counts[q.topic] ?: 0) + 1
        }
        return counts.entries.map { it.key to it.value }.sortedBy { it.first }
    }

    private fun diffWeight(diff: String): Int = when (diff) {
        "Easy" -> 1
        "Medium" -> 2
        "Hard" -> 3
        else -> 2
    }

    fun filterAndSortQuestions(
        questions: List<EnrichedQuestion>,
        filters: FilterState,
        answers: Map<String, AnswerRecord>,
        bookmarks: Set<String>,
        customLists: List<CustomRevisionList>,
        now: Long = System.currentTimeMillis()
    ): List<EnrichedQuestion> {
        val searchTerms = filters.search.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val listSet: Set<String>? = if (filters.revisionListId != "all") {
            customLists.firstOrNull { it.id == filters.revisionListId }?.questionIds?.toSet()
        } else null

        val result = ArrayList<EnrichedQuestion>(questions.size.coerceAtLeast(16))

        for (q in questions) {
            if (filters.uniqueStemsOnly && q.isDuplicateStem) continue
            if (filters.sec != "all" && q.sec != filters.sec) continue
            if (filters.domain != null && q.domain != filters.domain) continue
            if (filters.topic != "all" && q.topic != filters.topic) continue
            if (filters.diff != "all" && q.diff != filters.diff) continue
            if (filters.exam != "all" && q.exam != filters.exam) continue
            if (listSet != null && !listSet.contains(q.id)) continue

            val saved = answers[q.id]
            when (filters.status) {
                StatusFilter.ALL -> Unit
                StatusFilter.UNANSWERED -> if (saved != null) continue
                StatusFilter.ANSWERED -> if (saved == null) continue
                StatusFilter.CORRECT -> if (saved == null || !saved.correct) continue
                StatusFilter.WRONG -> if (saved == null || saved.correct || saved.selected == null) continue
                StatusFilter.REVEALED -> if (saved == null || !saved.revealed) continue
                StatusFilter.BOOKMARKED -> if (!bookmarks.contains(q.id)) continue
                StatusFilter.DUE_REVISION -> if (!isQuestionDueForRevision(saved, now)) continue
                StatusFilter.REPEATED_MISTAKES -> if (saved == null || saved.wrongCount < 2) continue
            }

            if (searchTerms.isNotEmpty()) {
                var allMatched = true
                for (t in searchTerms) {
                    if (!q.searchIndex.contains(t)) {
                        allMatched = false
                        break
                    }
                }
                if (!allMatched) continue
            }

            result.add(q)
        }

        when (filters.sortBy) {
            SortOption.DEFAULT -> Unit
            SortOption.ID_ASC -> result.sortWith(compareBy({ naturalPrefix(it.id) }, { naturalNumber(it.id) }))
            SortOption.DIFFICULTY_ASC -> result.sortBy { diffWeight(it.diff) }
            SortOption.DIFFICULTY_DESC -> result.sortByDescending { diffWeight(it.diff) }
            SortOption.MOST_MISTAKES -> result.sortByDescending { answers[it.id]?.wrongCount ?: 0 }
            SortOption.RECENTLY_ATTEMPTED -> result.sortByDescending { answers[it.id]?.time ?: 0L }
        }

        return result
    }

    private fun naturalPrefix(id: String): String = id.takeWhile { !it.isDigit() }
    private fun naturalNumber(id: String): Int = id.dropWhile { !it.isDigit() }.takeWhile { it.isDigit() }.toIntOrNull() ?: 0

    fun computeAnalytics(
        questions: List<EnrichedQuestion>,
        answers: Map<String, AnswerRecord>,
        bookmarks: List<String>,
        now: Long = System.currentTimeMillis()
    ): AnalyticsSummary {
        val totalQuestions = questions.size
        var attempted = 0
        var correct = 0
        var wrong = 0
        var revealed = 0
        var totalTimeMs = 0L
        var timedAnswersCount = 0
        var repeatedMistakesCount = 0
        var dueForRevisionCount = 0

        class MutDomain(val domain: SubjectDomain) {
            var total = 0; var attempted = 0; var correct = 0; var wrong = 0
        }
        class MutDiff(val diff: String) {
            var total = 0; var attempted = 0; var correct = 0; var wrong = 0
        }
        class MutTopic(val topic: String, val sec: String, val domain: SubjectDomain) {
            var total = 0; var attempted = 0; var correct = 0; var wrong = 0; var revealed = 0
            var totalTimeMs = 0L; var timedCount = 0; var repeatedMistakes = 0
        }

        val domMap = SubjectDomain.entries.associateWith { MutDomain(it) }
        val diffMap = mapOf(
            "Easy" to MutDiff("Easy"),
            "Medium" to MutDiff("Medium"),
            "Hard" to MutDiff("Hard")
        )
        val topicMap = HashMap<String, MutTopic>()

        for (q in questions) {
            val dm = domMap.getValue(q.domain)
            dm.total++
            val df = diffMap[q.diff]
            df?.total = (df?.total ?: 0) + 1

            val tm = topicMap.getOrPut(q.topic) { MutTopic(q.topic, q.sec, q.domain) }
            tm.total++

            val a = answers[q.id]
            if (a != null) {
                if (isQuestionDueForRevision(a, now)) dueForRevisionCount++
                if (a.wrongCount >= 2) {
                    repeatedMistakesCount++
                    tm.repeatedMistakes++
                }
                if (a.timeSpentMs > 0) {
                    totalTimeMs += a.timeSpentMs
                    timedAnswersCount++
                    tm.totalTimeMs += a.timeSpentMs
                    tm.timedCount++
                }
                when {
                    a.correct -> {
                        correct++; attempted++
                        dm.correct++; dm.attempted++
                        df?.let { it.correct++; it.attempted++ }
                        tm.correct++; tm.attempted++
                    }
                    a.selected != null -> {
                        wrong++; attempted++
                        dm.wrong++; dm.attempted++
                        df?.let { it.wrong++; it.attempted++ }
                        tm.wrong++; tm.attempted++
                    }
                    a.revealed -> {
                        revealed++
                        tm.revealed++
                    }
                }
            }
        }

        fun round1(num: Double): Double = (num * 10.0).roundToLong() / 10.0
        fun round2(num: Double): Double = (num * 100.0).roundToLong() / 100.0

        val byDomain = domMap.mapValues { (d, m) ->
            DomainStat(
                domain = d,
                label = d.label,
                total = m.total,
                attempted = m.attempted,
                correct = m.correct,
                wrong = m.wrong,
                accuracy = if (m.attempted > 0) round1(m.correct * 100.0 / m.attempted) else 0.0,
                completion = if (m.total > 0) round1(m.attempted * 100.0 / m.total) else 0.0
            )
        }

        val byDifficulty = diffMap.mapValues { (k, m) ->
            DifficultyStat(
                diff = k,
                total = m.total,
                attempted = m.attempted,
                correct = m.correct,
                wrong = m.wrong,
                accuracy = if (m.attempted > 0) round1(m.correct * 100.0 / m.attempted) else 0.0
            )
        }

        val topicStats = topicMap.values.map { t ->
            TopicStat(
                topic = t.topic,
                sec = t.sec,
                domain = t.domain,
                total = t.total,
                attempted = t.attempted,
                correct = t.correct,
                wrong = t.wrong,
                revealed = t.revealed,
                accuracy = if (t.attempted > 0) round1(t.correct * 100.0 / t.attempted) else 0.0,
                completionPercent = if (t.total > 0) round1(t.attempted * 100.0 / t.total) else 0.0,
                avgTimeMs = if (t.timedCount > 0) t.totalTimeMs / t.timedCount else 0L,
                repeatedMistakes = t.repeatedMistakes
            )
        }

        val attemptedTopics = topicStats.filter { it.attempted >= 1 }
        val weakestTopics = attemptedTopics
            .sortedWith(compareBy<TopicStat> { it.accuracy }.thenByDescending { it.wrong })
            .take(6)
        val strongestTopics = attemptedTopics
            .filter { it.accuracy >= 60.0 }
            .sortedWith(compareByDescending<TopicStat> { it.accuracy }.thenByDescending { it.correct })
            .take(6)

        val recentIds = answers.entries
            .sortedByDescending { it.value.time }
            .take(12)
            .map { it.key }

        val accuracy = if (attempted > 0) round1(correct * 100.0 / attempted) else 0.0
        val gateScore = round2(correct - wrong / 3.0)
        val legacyScore = correct - wrong
        val avgTimeSec = if (timedAnswersCount > 0) round1(totalTimeMs / timedAnswersCount.toDouble() / 1000.0) else 0.0

        val recommendations = mutableListOf<String>()
        if (attempted == 0) {
            recommendations.add(
                "Start with a 15-question Topic Practice session in Network Theory, Signals & Systems, or Engineering Mathematics to establish your baseline accuracy."
            )
        } else {
            if (weakestTopics.isNotEmpty() && strongestTopics.isNotEmpty() && weakestTopics[0].topic != strongestTopics[0].topic) {
                recommendations.add(
                    "Strong in ${strongestTopics[0].topic} (${strongestTopics[0].accuracy}%), while ${weakestTopics[0].topic} is at ${weakestTopics[0].accuracy}%. Review formulas and launch a Weakness session."
                )
            } else if (weakestTopics.isNotEmpty() && weakestTopics[0].accuracy < 65.0) {
                recommendations.add(
                    "Your accuracy in ${weakestTopics[0].topic} is ${weakestTopics[0].accuracy}% (${weakestTopics[0].wrong} wrong). Open its Formula cards before re-attempting."
                )
            }
            if ((byDomain[SubjectDomain.ECE_CORE]?.attempted ?: 0) == 0) {
                recommendations.add(
                    "You haven't attempted any GATE ECE Core questions yet. Explore Network Theory, Signals & Systems, or Digital Circuits in Learn."
                )
            } else if ((byDomain[SubjectDomain.ENG_MATH]?.attempted ?: 0) == 0) {
                recommendations.add(
                    "Engineering Mathematics carries ~13% weightage in GATE ECE. Add Linear Algebra and Calculus to your daily practice."
                )
            }
            if (dueForRevisionCount > 0) {
                recommendations.add(
                    "You have $dueForRevisionCount question${if (dueForRevisionCount > 1) "s" else ""} due for spaced-repetition review. Clear your Revision queue to lock concepts in."
                )
            }
            val hardStat = byDifficulty["Hard"]
            if (hardStat != null && hardStat.attempted > 0 && hardStat.accuracy < 45.0) {
                recommendations.add(
                    "Hard-level accuracy is ${hardStat.accuracy}%. In GATE Exam Simulation, consider skipping uncertain Hard questions to avoid −0.33 penalty."
                )
            }
        }

        return AnalyticsSummary(
            totalQuestions = totalQuestions,
            attempted = attempted,
            remaining = totalQuestions - attempted,
            correct = correct,
            wrong = wrong,
            revealed = revealed,
            accuracy = accuracy,
            gateScore = gateScore,
            legacyScore = legacyScore,
            avgTimeSec = avgTimeSec,
            repeatedMistakesCount = repeatedMistakesCount,
            dueForRevisionCount = dueForRevisionCount,
            bookmarkedCount = bookmarks.size,
            byDomain = byDomain,
            byDifficulty = byDifficulty,
            topicStats = topicStats,
            weakestTopics = weakestTopics,
            strongestTopics = strongestTopics,
            recentQuestionIds = recentIds,
            recommendations = recommendations
        )
    }

    fun buildWeaknessPracticeSet(
        questions: List<EnrichedQuestion>,
        answers: Map<String, AnswerRecord>,
        limit: Int = 40
    ): List<EnrichedQuestion> {
        val topicScores = HashMap<String, IntArray>() // [attempted, correct]
        for (q in questions) {
            val a = answers[q.id] ?: continue
            if (a.selected == null) continue
            val arr = topicScores.getOrPut(q.topic) { IntArray(2) }
            arr[0]++
            if (a.correct) arr[1]++
        }

        return questions
            .asSequence()
            .filter { !it.isDuplicateStem }
            .map { q ->
                val a = answers[q.id]
                val ts = topicScores[q.topic]
                var priority = 0
                if (a != null && !a.correct) {
                    priority += 100 + max(1, a.wrongCount) * 25
                }
                if (ts != null && ts[0] > 0) {
                    val acc = ts[1].toDouble() / ts[0]
                    priority += ((1.0 - acc) * 60.0).roundToInt()
                }
                if (q.domain == SubjectDomain.ECE_CORE) priority += 15
                if (q.domain == SubjectDomain.ENG_MATH) priority += 12
                if (q.diff == "Medium") priority += 5
                if (q.diff == "Hard") priority += 8
                if (a != null && a.correct) priority -= 80
                q to priority
            }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
            .toList()
    }

    fun calculateExamResult(
        examQuestions: List<EnrichedQuestion>,
        examSelections: Map<String, Int?>,
        scheme: ExamMarkingScheme,
        durationSec: Int,
        timeLimitSec: Int,
        title: String
    ): ExamSessionResult {
        var attempted = 0
        var correct = 0
        var wrong = 0
        var unanswered = 0
        val breakdown = LinkedHashMap<String, TopicExamBreakdown>()

        for (q in examQuestions) {
            val prev = breakdown[q.topic] ?: TopicExamBreakdown()
            val sel = examSelections[q.id]
            if (sel == null) {
                unanswered++
                breakdown[q.topic] = prev.copy(total = prev.total + 1)
            } else {
                attempted++
                if (sel == q.ans) {
                    correct++
                    breakdown[q.topic] = prev.copy(total = prev.total + 1, correct = prev.correct + 1)
                } else {
                    wrong++
                    breakdown[q.topic] = prev.copy(total = prev.total + 1, wrong = prev.wrong + 1)
                }
            }
        }

        val rawScore = correct * scheme.correctMarks - wrong * scheme.negativeMarks
        val score = (rawScore * 100.0).roundToLong() / 100.0
        val maxScore = (examQuestions.size * scheme.correctMarks * 100.0).roundToLong() / 100.0
        val accuracy = if (attempted > 0) (correct * 1000.0 / attempted).roundToLong() / 10.0 else 0.0

        return ExamSessionResult(
            id = "exam_${System.currentTimeMillis()}",
            title = title,
            mode = scheme.name,
            createdAt = System.currentTimeMillis(),
            durationSec = durationSec,
            timeLimitSec = timeLimitSec,
            totalQuestions = examQuestions.size,
            attempted = attempted,
            correct = correct,
            wrong = wrong,
            unanswered = unanswered,
            score = score,
            maxScore = maxScore,
            accuracy = accuracy,
            markingScheme = scheme,
            topicBreakdown = breakdown,
            questionIds = examQuestions.map { it.id }
        )
    }

    fun formatDuration(seconds: Int): String {
        if (seconds < 60) return "${seconds}s"
        val hrs = seconds / 3600
        val mins = (seconds % 3600) / 60
        return if (hrs > 0) "${hrs}h ${mins}m" else "${mins}m"
    }

    fun formatTimer(seconds: Int): String {
        val safe = max(0, seconds)
        val m = safe / 60
        val s = safe % 60
        return "%02d:%02d".format(m, s)
    }
}

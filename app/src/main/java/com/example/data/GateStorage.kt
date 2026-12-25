package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object GateStorage {
    private const val STORAGE_FILE_NAME = "gate_ece_platform_v2.json"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private val prettyJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun getTodayIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun getFutureIso(daysAhead: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysAhead)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun defaultStudyPlan(): StudyPlanConfig {
        val today = getTodayIso()
        return StudyPlanConfig(
            targetExam = "GATE + PSU + Placements",
            targetDate = getFutureIso(90),
            dailyQuestionGoal = 30,
            dailyStudyMinutesGoal = 90,
            weeklyRevisionTarget = 50,
            completedRevisionSessions = 0,
            tasks = listOf(
                StudyTask(
                    id = "task_default_1",
                    title = "Network Theory — Transient & Phasor Analysis Drill",
                    domain = "ece_core",
                    topic = "Network Theory",
                    targetQuestions = 20,
                    completed = false,
                    dueDate = today
                ),
                StudyTask(
                    id = "task_default_2",
                    title = "Signals & Systems — Fourier & Sampling Practice",
                    domain = "ece_core",
                    topic = "Signals & Systems",
                    targetQuestions = 20,
                    completed = false,
                    dueDate = today
                ),
                StudyTask(
                    id = "task_default_3",
                    title = "Engineering Mathematics — Eigenvalues & Linear Algebra",
                    domain = "eng_math",
                    topic = "Linear Algebra",
                    targetQuestions = 15,
                    completed = false,
                    dueDate = today
                ),
                StudyTask(
                    id = "task_default_4",
                    title = "Core Placement — C Pointers & Data Structures",
                    domain = "cs_placement",
                    topic = "C Programming",
                    targetQuestions = 15,
                    completed = false,
                    dueDate = today
                )
            )
        )
    }

    fun defaultStorageData(): PlatformStorageData = PlatformStorageData(
        version = 2,
        answers = emptyMap(),
        bookmarks = emptyList(),
        savedFormulas = listOf("f_ece_nt_1", "f_ece_ss_1", "f_math_la_1"),
        notes = emptyMap(),
        reports = emptyList(),
        customLists = listOf(
            CustomRevisionList(
                id = "list_high_yield_ece",
                name = "High-Yield GATE ECE Must-Revise",
                description = "Key conceptual and numerical questions across Network Theory, Signals, and Digital Circuits.",
                questionIds = emptyList(),
                createdAt = System.currentTimeMillis()
            )
        ),
        examHistory = emptyList(),
        studyPlan = defaultStudyPlan(),
        totalPracticeTimeSec = 0,
        dailyActivity = emptyMap(),
        streakDays = 0,
        lastActiveDate = "",
        theme = "light"
    )

    fun computeStreak(dailyActivity: Map<String, DailyActivityEntry>): Int {
        val dates = dailyActivity.entries
            .filter { it.value.questionsAnswered > 0 }
            .map { it.key }
            .sortedDescending()
        if (dates.isEmpty()) return 0

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val today = getTodayIso()
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterday = sdf.format(cal.time)

        if (dates[0] != today && dates[0] != yesterday) return 0

        var streak = 1
        var currDate = runCatching { sdf.parse(dates[0]) }.getOrNull() ?: return 1
        val walkCal = Calendar.getInstance()
        for (i in 1 until dates.size) {
            walkCal.time = currDate
            walkCal.add(Calendar.DAY_OF_YEAR, -1)
            val prevIso = sdf.format(walkCal.time)
            if (dates[i] == prevIso) {
                streak++
                currDate = walkCal.time
            } else {
                break
            }
        }
        return streak
    }

    suspend fun load(context: Context): PlatformStorageData = withContext(Dispatchers.IO) {
        val file = File(context.filesDir, STORAGE_FILE_NAME)
        if (!file.exists()) return@withContext defaultStorageData()
        runCatching {
            val raw = file.readText(Charsets.UTF_8)
            val decoded = json.decodeFromString<PlatformStorageData>(raw)
            val defaults = defaultStorageData()
            decoded.copy(
                customLists = decoded.customLists.ifEmpty { defaults.customLists },
                studyPlan = if (decoded.studyPlan.targetDate.isBlank()) defaults.studyPlan else decoded.studyPlan,
                streakDays = computeStreak(decoded.dailyActivity)
            )
        }.getOrElse { defaultStorageData() }
    }

    suspend fun save(context: Context, data: PlatformStorageData) = withContext(Dispatchers.IO) {
        runCatching {
            val updated = data.copy(streakDays = computeStreak(data.dailyActivity))
            val file = File(context.filesDir, STORAGE_FILE_NAME)
            val tmp = File(context.filesDir, "$STORAGE_FILE_NAME.tmp")
            tmp.writeText(json.encodeToString(PlatformStorageData.serializer(), updated), Charsets.UTF_8)
            tmp.renameTo(file)
        }
    }

    fun exportPrettyJson(data: PlatformStorageData): String {
        val updated = data.copy(streakDays = computeStreak(data.dailyActivity))
        return prettyJson.encodeToString(PlatformStorageData.serializer(), updated)
    }

    fun validateAndImport(jsonString: String): Result<PlatformStorageData> {
        return runCatching {
            val trimmed = jsonString.trim()
            require(trimmed.startsWith("{")) { "Backup JSON must be a valid JSON object." }
            require(trimmed.contains("\"answers\"")) { "Backup JSON is missing the \"answers\" object." }
            val decoded = json.decodeFromString<PlatformStorageData>(trimmed)
            val defaults = defaultStorageData()
            decoded.copy(
                version = 2,
                customLists = decoded.customLists.ifEmpty { defaults.customLists },
                studyPlan = if (decoded.studyPlan.targetDate.isBlank()) defaults.studyPlan else decoded.studyPlan,
                streakDays = computeStreak(decoded.dailyActivity)
            )
        }
    }
}

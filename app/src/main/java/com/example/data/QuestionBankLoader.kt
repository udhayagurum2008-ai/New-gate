package com.example.data

import android.content.Context
import android.util.JsonReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStreamReader

data class LoadedQuestionBank(
    val questions: List<EnrichedQuestion>,
    val questionsById: Map<String, EnrichedQuestion>,
    val audit: AuditReport
)

object QuestionBankLoader {

    suspend fun loadFromAssets(context: Context): LoadedQuestionBank = withContext(Dispatchers.IO) {
        val questions = ArrayList<EnrichedQuestion>(20000)
        val stemToCanonicalId = HashMap<String, String>(20000)
        val seenIds = HashSet<String>(20000)
        val sampleAnomalies = mutableListOf<AuditAnomaly>()

        var part1Count = 0
        var part2Count = 0
        var duplicateStemsCount = 0
        var validOptionsCount = 0
        var validAnsCount = 0
        var withSolutionCount = 0
        var withFormulaCount = 0

        fun readAsset(fileName: String): Int {
            var count = 0
            context.assets.open(fileName).use { stream ->
                JsonReader(InputStreamReader(stream, Charsets.UTF_8).buffered(32768)).use { reader ->
                    reader.beginArray()
                    while (reader.hasNext()) {
                        var id = ""
                        var sec = ""
                        var topic = ""
                        var diff = "Medium"
                        var qText = ""
                        val opts = ArrayList<String>(4)
                        var ans = 0
                        var sol = ""
                        var form = ""
                        var exam = "GATE"

                        reader.beginObject()
                        while (reader.hasNext()) {
                            when (reader.nextName()) {
                                "id" -> id = reader.nextString()
                                "sec" -> sec = reader.nextString()
                                "topic" -> topic = reader.nextString()
                                "diff" -> diff = reader.nextString()
                                "q" -> qText = reader.nextString()
                                "opts" -> {
                                    reader.beginArray()
                                    while (reader.hasNext()) {
                                        opts.add(reader.nextString())
                                    }
                                    reader.endArray()
                                }
                                "ans" -> ans = reader.nextInt()
                                "sol" -> sol = reader.nextString()
                                "form" -> form = reader.nextString()
                                "exam" -> exam = reader.nextString()
                                else -> reader.skipValue()
                            }
                        }
                        reader.endObject()

                        count++
                        seenIds.add(id)
                        val domain = GateEngine.classifyQuestionDomain(sec, topic)
                        val normStem = qText.trim().lowercase()

                        var isDup = false
                        var canonicalId = id
                        val existing = stemToCanonicalId[normStem]
                        if (existing != null) {
                            isDup = true
                            canonicalId = existing
                            duplicateStemsCount++
                            if (sampleAnomalies.size < 25) {
                                sampleAnomalies.add(
                                    AuditAnomaly(
                                        id = id,
                                        type = "duplicate_stem",
                                        canonicalId = canonicalId,
                                        description = "Stem matches earlier question $canonicalId in \"$topic\"."
                                    )
                                )
                            }
                        } else {
                            stemToCanonicalId[normStem] = id
                        }

                        if (sec == "quant" && GateEngine.ENG_MATH_TOPICS.contains(topic) && sampleAnomalies.size < 40) {
                            sampleAnomalies.add(
                                AuditAnomaly(
                                    id = id,
                                    type = "section_topic_mismatch",
                                    description = "Raw sec=\"quant\" with Engineering Math topic \"$topic\". Mapped to Eng. Math."
                                )
                            )
                        }

                        if (opts.size == 4) validOptionsCount++
                        if (ans in opts.indices) validAnsCount++
                        if (sol.isNotBlank()) withSolutionCount++
                        if (form.isNotBlank()) withFormulaCount++

                        val searchIdx = "$id $qText $topic $exam $sec $sol $form".lowercase()
                        questions.add(
                            EnrichedQuestion(
                                id = id,
                                sec = sec,
                                topic = topic,
                                diff = diff,
                                q = qText,
                                opts = opts,
                                ans = ans,
                                sol = sol,
                                form = form,
                                exam = exam,
                                domain = domain,
                                searchIndex = searchIdx,
                                isDuplicateStem = isDup,
                                canonicalId = canonicalId,
                                sourceFile = fileName
                            )
                        )
                    }
                    reader.endArray()
                }
            }
            return count
        }

        part1Count = readAsset("questions_part1.json")
        part2Count = readAsset("questions_part2.json")

        val total = questions.size
        val byId = HashMap<String, EnrichedQuestion>(total)
        for (item in questions) byId[item.id] = item

        val audit = AuditReport(
            part1Count = part1Count,
            part2Count = part2Count,
            totalCount = total,
            uniqueIdsCount = seenIds.size,
            uniqueStemsCount = stemToCanonicalId.size,
            duplicateStemsCount = duplicateStemsCount,
            validOptionsCount = validOptionsCount,
            validAnsCount = validAnsCount,
            withSolutionCount = withSolutionCount,
            withFormulaCount = withFormulaCount,
            sampleAnomalies = sampleAnomalies,
            isHealthy = total >= 20000 &&
                seenIds.size == total &&
                validOptionsCount == total &&
                validAnsCount == total &&
                duplicateStemsCount == 0
        )

        LoadedQuestionBank(questions, byId, audit)
    }
}

package com.example.data.remote

import android.util.Log
import com.example.core.i18n.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "InnovaAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class AiAssistantTask {
    ORGANIZE_IDEA,
    IMPROVE_DESCRIPTION,
    MISSING_SECTIONS,
    SUGGEST_COLLABORATORS,
    FIND_CATEGORIES,
    PREPARE_PRESENTATION
}

data class StructuredIdeaAnalysis(
    val polishedTitle: String,
    val improvedDescription: String,
    val recommendedCategories: List<String>,
    val missingSections: List<String>,
    val suggestedCollaborators: List<String>
)

sealed interface AiStreamChunk {
    data class Delta(val accumulatedText: String) : AiStreamChunk
    data class Completed(val fullText: String) : AiStreamChunk
}

class AiRepository {

    private val systemPromptText = """
        You are INNOVA AI, a modular academic and startup innovation advisor built for students, researchers, incubators, and enterprises in Algeria (such as Abbas Laghrour University in Khenchela) and internationally.
        Respond strictly in the user's selected language (Arabic, French, or English).
        Be concise, structured, practical, and encouraging. Never claim to provide legal patent protection.
    """.trimIndent()

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemPromptText) }
        )

    private val primaryTextModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "polishedTitle" to Schema.string("Clear, compelling innovation project title"),
            "improvedDescription" to Schema.string("Well-structured project description covering problem, solution, and impact"),
            "recommendedCategories" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 relevant innovation categories"
            ),
            "missingSections" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 missing sections or technical details the innovator should add"
            ),
            "suggestedCollaborators" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 collaborator profiles or institutional partners to invite"
            )
        )
    )

    private fun structuredConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = analysisSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryStructuredModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(systemPromptText) }
        )
    }

    private val fallbackStructuredModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(systemPromptText) }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun languageInstruction(language: AppLanguage): String = when (language) {
        AppLanguage.AR -> "Respond completely in clear Modern Standard Arabic."
        AppLanguage.FR -> "Respond completely in clear professional French."
        AppLanguage.EN -> "Respond completely in clear professional English."
    }

    suspend fun analyzeStructuredIdea(
        ideaInput: String,
        language: AppLanguage
    ): StructuredIdeaAnalysis {
        val prompt = """
            ${languageInstruction(language)}
            Analyze this student/researcher innovation project and return structured JSON:
            - polishedTitle
            - improvedDescription
            - recommendedCategories (2-4 innovation categories)
            - missingSections (3-5 concrete missing sections)
            - suggestedCollaborators (3-5 collaborator roles/partners, including university labs or incubators if relevant)

            Project Input:
            $ideaInput
        """.trimIndent()

        val jsonString = runWithFallback(primaryStructuredModel, fallbackStructuredModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val json = JSONObject(jsonString)
        fun readList(key: String): List<String> {
            val arr = json.optJSONArray(key) ?: return emptyList()
            return (0 until arr.length()).mapNotNull { idx -> arr.optString(idx).takeIf { it.isNotBlank() } }
        }
        return StructuredIdeaAnalysis(
            polishedTitle = json.optString("polishedTitle", ""),
            improvedDescription = json.optString("improvedDescription", ""),
            recommendedCategories = readList("recommendedCategories"),
            missingSections = readList("missingSections"),
            suggestedCollaborators = readList("suggestedCollaborators")
        )
    }

    fun streamTaskResponse(
        task: AiAssistantTask,
        ideaInput: String,
        language: AppLanguage
    ): Flow<AiStreamChunk> = flow {
        val taskDirective = when (task) {
            AiAssistantTask.ORGANIZE_IDEA -> "Organize this innovation idea into: 1) Core Problem, 2) Proposed Solution, 3) Target Beneficiaries, 4) Technical Architecture, 5) Next Validation Milestones."
            AiAssistantTask.IMPROVE_DESCRIPTION -> "Rewrite and elevate this project description so it is clear, persuasive, and ready for university incubators and international investors."
            AiAssistantTask.MISSING_SECTIONS -> "Identify all missing technical, market, ethical, and validation sections in this project submission and give actionable questions to fill each gap."
            AiAssistantTask.SUGGEST_COLLABORATORS -> "Suggest ideal collaborator profiles (students, researchers, developers, investors, laboratories, and incubators) and the exact skills needed."
            AiAssistantTask.FIND_CATEGORIES -> "Identify the primary and secondary innovation categories, SDGs, and relevant hashtags for this project."
            AiAssistantTask.PREPARE_PRESENTATION -> "Create a concise 6-slide presentation outline (Hook, Problem, Innovation, Prototype/Tech, Ecosystem/Market, Ask & Next Steps) plus a 45-second elevator pitch."
        }

        val prompt = """
            ${languageInstruction(language)}
            Task: $taskDirective

            Project Input:
            $ideaInput
        """.trimIndent()

        val fullText = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(AiStreamChunk.Delta(accumulated.toString()))
                }
            }
            accumulated.toString()
        }
        emit(AiStreamChunk.Completed(fullText))
    }
}

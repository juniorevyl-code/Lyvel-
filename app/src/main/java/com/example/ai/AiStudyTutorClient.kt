package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "AiStudyTutorClient"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_CHAT_HISTORY_TURNS = 12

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
    "deadline exceeded"
)

interface AiStudyTutorClient {
    suspend fun streamReply(
        profile: AiStudyProfile,
        subject: AiStudySubjectItem,
        history: List<AiStudyMessage>,
        userPrompt: String,
        onChunk: (String) -> Unit
    ): String
}

class FirebaseAiStudyTutorClient : AiStudyTutorClient {

    private val sharedSystemInstruction: Content by lazy {
        content {
            text(
                "You are LYVEL AI Study, a warm, patient, and encouraging personal tutor for students worldwide. " +
                    "Answer in simple, easy-to-understand English (or in the language of the subject being studied, such as Kiswahili, when requested). " +
                    "Explain every concept step-by-step using clear numbered steps, relevant examples, and concise explanations matched to the student's curriculum and class level. " +
                    "Unless the student asked specifically for a quiz or summary, include a helpful worked example and conclude with 1 short practice question so they can check their understanding. " +
                    "Keep replies well-structured and concise so they load fast on mobile devices and low data connections."
            )
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 1536
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )

    private val primaryModel: GenerativeModel by lazy {
        // gemini-4-hydrogen requires LOW (or higher); MINIMAL is rejected with HTTP 400.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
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
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    override suspend fun streamReply(
        profile: AiStudyProfile,
        subject: AiStudySubjectItem,
        history: List<AiStudyMessage>,
        userPrompt: String,
        onChunk: (String) -> Unit
    ): String {
        val chatHistory = history
            .takeLast(MAX_CHAT_HISTORY_TURNS)
            .map { msg ->
                content(role = if (msg.isFromUser) "user" else "model") {
                    text(msg.text)
                }
            }

        val scopedPrompt = "[Student Profile: Country: ${profile.country.displayName}, Curriculum: ${profile.curriculum.displayName}, Class: ${profile.studentClass}, Subject: ${subject.label}]\n$userPrompt"

        val reply = runWithFallback { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(scopedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString().trim()
        }

        if (reply.isBlank()) {
            throw IllegalStateException("AI tutor returned an empty response. Please try again.")
        }
        return reply
    }
}

package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.Message
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val AI_TAG = "NabdhAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

const val AI_MENTION_ID = "ai:nabdh"
const val AI_DISPLAY_NAME_AR = "مساعد نبض"
const val AI_DISPLAY_NAME_EN = "Nabdh AI"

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

/**
 * Pure, unit-testable engine for @AI / @نبض group chat mentions.
 * Prevents self-reply loops, ignores unmentioned normal messages,
 * enforces idempotent deduplication via aiTriggerMessageId, and extracts minimal privacy context.
 */
object AiMentionEngine {
    fun shouldTriggerAiReply(
        message: Message,
        existingMessages: List<Message>,
        replyTarget: Message? = null
    ): Boolean {
        // 1. Never reply to AI or SYSTEM messages (loop prevention)
        if (message.senderType == "AI" || message.senderType == "SYSTEM") return false
        if (message.deletedForAll) return false
        if (message.text.isBlank()) return false

        // 2. Idempotency: never reply twice to the same trigger message
        val alreadyReplied = existingMessages.any {
            it.senderType == "AI" && it.aiTriggerMessageId == message.id && message.id.isNotBlank()
        }
        if (alreadyReplied) return false

        // 3. Structured mention check (preferred) OR direct reply to an AI message
        val hasStructuredMention = message.mentions.contains(AI_MENTION_ID)
        val isReplyToAi = replyTarget != null && replyTarget.senderType == "AI"
        return hasStructuredMention || isReplyToAi
    }

    fun stripAiMention(text: String): String {
        return text
            .replace(Regex("@(?:AI|Nabdh\\s*AI|نبض|مساعد\\s*نبض)", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { text.trim() }
    }

    fun buildMinimalGroupPrompt(
        triggerMessage: Message,
        replyTarget: Message?,
        language: String
    ): String {
        val question = stripAiMention(triggerMessage.text)
        val contextBlock = if (replyTarget != null && replyTarget.text.isNotBlank()) {
            "\nQuoted message (explicitly shared by user): \"${replyTarget.text.take(500)}\""
        } else {
            ""
        }
        val langInstruction = if (language == "ar") {
            "Respond concisely and helpfully in Arabic (or the language of the question)."
        } else {
            "Respond concisely and helpfully in English (or the language of the question)."
        }
        return "$langInstruction\nSender: ${triggerMessage.senderName}$contextBlock\nQuestion: $question"
    }
}

class AiRepository {
    private val systemPrompt = content {
        text(
            "You are Nabdh AI (مساعد نبض), a helpful, respectful, privacy-first messaging assistant inside the Nabdh app. " +
                "Keep replies clear, concise, well-structured, and free of excessive markdown clutter. " +
                "Match the user's language (Arabic or English). Never claim to read private chats that were not explicitly shared."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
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

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(AI_TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun streamChat(
        historyPairs: List<Pair<String, String>>,
        userMessage: String,
        attachedImage: Bitmap? = null
    ): Flow<String> = flow {
        val fullBuffer = runWithFallback { model ->
            val sb = StringBuilder()
            if (attachedImage != null) {
                val prompt = content {
                    image(attachedImage)
                    text(userMessage.ifBlank { "Analyze this image clearly and concisely." })
                }
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        sb.append(delta)
                        emit(sb.toString())
                    }
                }
            } else {
                val history = historyPairs.takeLast(12).map { (role, text) ->
                    content(if (role == "model") "model" else "user") { text(text) }
                }
                val chat = model.startChat(history = history)
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        sb.append(delta)
                        emit(sb.toString())
                    }
                }
            }
            sb.toString()
        }
        if (fullBuffer.isBlank()) {
            error("Model returned an empty response.")
        }
    }

    suspend fun generateQuickReply(prompt: String): Result<String> {
        return try {
            val responseText = runWithFallback { model ->
                model.generateContent(prompt).text.orEmpty()
            }
            if (responseText.isBlank()) {
                Result.failure(IllegalStateException("Model returned an empty response."))
            } else {
                Result.success(responseText.trim())
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Quick AI reply timed out", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Quick AI reply failed", e)
            Result.failure(e)
        }
    }

    suspend fun translateMessage(text: String, targetLang: String): Result<String> {
        val langName = if (targetLang == "ar") "Arabic" else "English"
        return generateQuickReply("Translate the following message accurately into $langName. Return only the translation:\n\n$text")
    }

    suspend fun summarizeMessage(text: String, language: String): Result<String> {
        val langName = if (language == "ar") "Arabic" else "English"
        return generateQuickReply("Summarize the following text clearly in 1-3 short bullet points in $langName:\n\n$text")
    }
}

package com.example.motiva

import android.util.Log
import com.example.data.local.MotivaMessageEntity
import com.example.data.preferences.AppSettings
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.FirebaseAIException
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

sealed class MotivaStreamEvent {
    data class Chunk(val textDelta: String, val modelUsed: String) : MotivaStreamEvent()
    data class Completed(val fullText: String, val modelUsed: String) : MotivaStreamEvent()
    data class Failed(val userMessage: String, val isTransient: Boolean) : MotivaStreamEvent()
}

interface MotivaAiClient {
    fun streamReply(
        history: List<MotivaMessageEntity>,
        userMessage: String,
        mode: MotivaCoachingMode,
        settings: AppSettings
    ): Flow<MotivaStreamEvent>
}

/**
 * Real Gemini AI client powered by Firebase AI Logic (`Firebase.ai`) + App Check.
 * Uses ultra-fast gemini-3.5-flash-lite (ThinkingLevel.MINIMAL) as primary for instant
 * streaming chat replies, with automatic failover to gemini-4-hydrogen (ThinkingLevel.LOW).
 * No API keys, no hardcoded mock replies, and no automatic transmission of Personal Streak data.
 */
class FirebaseMotivaAiRepository : MotivaAiClient {

    private companion object {
        const val TAG = "MotivaAiRepo"
        const val PRIMARY_MODEL_ID = "gemini-3.5-flash-lite"
        const val FALLBACK_MODEL_ID = "gemini-4-hydrogen"
        const val PRIMARY_TIMEOUT_MS = 18_000L
        const val FALLBACK_TIMEOUT_MS = 25_000L
        const val MAX_HISTORY_TURNS = 10
    }

    private var cachedPrompt: String? = null
    private var cachedPrimary: GenerativeModel? = null
    private var cachedFallback: GenerativeModel? = null

    private fun getPrimaryModel(systemPrompt: String): GenerativeModel {
        if (cachedPrompt == systemPrompt && cachedPrimary != null) {
            return cachedPrimary!!
        }
        val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = PRIMARY_MODEL_ID,
            generationConfig = generationConfig {
                temperature = 0.7f
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = content { text(systemPrompt) }
        )
        cachedPrompt = systemPrompt
        cachedPrimary = model
        cachedFallback = null
        return model
    }

    private fun getFallbackModel(systemPrompt: String): GenerativeModel {
        if (cachedPrompt == systemPrompt && cachedFallback != null) {
            return cachedFallback!!
        }
        val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = FALLBACK_MODEL_ID,
            generationConfig = generationConfig {
                temperature = 0.7f
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = content { text(systemPrompt) }
        )
        cachedPrompt = systemPrompt
        cachedFallback = model
        return model
    }

    override fun streamReply(
        history: List<MotivaMessageEntity>,
        userMessage: String,
        mode: MotivaCoachingMode,
        settings: AppSettings
    ): Flow<MotivaStreamEvent> = flow {
        val systemPrompt = MotivaPromptBuilder.buildSystemInstruction(mode, settings)
        val chatHistory = buildHistoryContent(history)

        // Attempt 1: Ultra-fast primary gemini-3.5-flash-lite
        val primaryResult = runAttempt(
            modelLabel = PRIMARY_MODEL_ID,
            model = getPrimaryModel(systemPrompt),
            history = chatHistory,
            userMessage = userMessage,
            timeoutMs = PRIMARY_TIMEOUT_MS,
            emitChunk = { delta ->
                emit(MotivaStreamEvent.Chunk(delta, PRIMARY_MODEL_ID))
            }
        )

        if (primaryResult.fullText != null) {
            emit(MotivaStreamEvent.Completed(primaryResult.fullText, PRIMARY_MODEL_ID))
            return@flow
        }

        val err = primaryResult.error
        if (err == null || !isTransientOrQuotaError(err)) {
            emit(
                MotivaStreamEvent.Failed(
                    userMessage = mapErrorMessage(err),
                    isTransient = false
                )
            )
            return@flow
        }

        // Only fail over on transient/timeout/empty errors
        Log.w(TAG, "Primary model transient failure (${err.javaClass.simpleName}), trying $FALLBACK_MODEL_ID")
        val fallbackResult = runAttempt(
            modelLabel = FALLBACK_MODEL_ID,
            model = getFallbackModel(systemPrompt),
            history = chatHistory,
            userMessage = userMessage,
            timeoutMs = FALLBACK_TIMEOUT_MS,
            emitChunk = { delta ->
                emit(MotivaStreamEvent.Chunk(delta, FALLBACK_MODEL_ID))
            }
        )

        if (fallbackResult.fullText != null) {
            emit(MotivaStreamEvent.Completed(fallbackResult.fullText, FALLBACK_MODEL_ID))
        } else {
            emit(
                MotivaStreamEvent.Failed(
                    userMessage = mapErrorMessage(fallbackResult.error ?: err),
                    isTransient = true
                )
            )
        }
    }

    private data class AttemptResult(
        val fullText: String?,
        val error: Throwable?
    )

    private suspend fun runAttempt(
        modelLabel: String,
        model: GenerativeModel,
        history: List<Content>,
        userMessage: String,
        timeoutMs: Long,
        emitChunk: suspend (String) -> Unit
    ): AttemptResult {
        val builder = StringBuilder()
        return try {
            withTimeout(timeoutMs) {
                val chat = model.startChat(history = history)
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val piece = chunk.text
                    if (!piece.isNullOrEmpty()) {
                        builder.append(piece)
                        emitChunk(piece)
                    }
                }
            }
            val finalOutput = builder.toString().trim()
            if (finalOutput.isEmpty()) {
                AttemptResult(null, IllegalStateException("Empty response from $modelLabel"))
            } else {
                AttemptResult(finalOutput, null)
            }
        } catch (te: kotlinx.coroutines.TimeoutCancellationException) {
            Log.w(TAG, "Model $modelLabel timed out after ${timeoutMs}ms")
            AttemptResult(null, te)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.e(TAG, "Model $modelLabel error: ${t.javaClass.simpleName}: ${t.message}", t)
            AttemptResult(null, t)
        }
    }

    private fun buildHistoryContent(messages: List<MotivaMessageEntity>): List<Content> {
        val raw = messages
            .filter { it.content.isNotBlank() }
            .takeLast(MAX_HISTORY_TURNS)

        val cleaned = mutableListOf<Content>()
        for (msg in raw) {
            val mappedRole = if (msg.role == "model") "model" else "user"
            // Gemini chat history must start with a user turn and alternate roles
            if (cleaned.isEmpty() && mappedRole != "user") continue
            val lastRole = cleaned.lastOrNull()?.role
            if (lastRole == mappedRole) continue
            cleaned.add(content(role = mappedRole) { text(msg.content) })
        }
        // Ensure history ends on a model turn because the new message is always a user turn
        if (cleaned.lastOrNull()?.role == "user") {
            cleaned.removeAt(cleaned.lastIndex)
        }
        return cleaned
    }

    private fun isTransientOrQuotaError(error: Throwable): Boolean {
        val msg = error.message.orEmpty().lowercase()
        // Never fail over on client config, auth, or App Check rejections
        if (msg.contains("app check") || msg.contains("403") || msg.contains("400") ||
            msg.contains("permission") || msg.contains("invalid argument")
        ) {
            return false
        }
        return error is QuotaExceededException ||
            error is ServerException ||
            error is SocketTimeoutException ||
            error is kotlinx.coroutines.TimeoutCancellationException ||
            error is IllegalStateException ||
            msg.contains("429") ||
            msg.contains("503") ||
            msg.contains("504") ||
            msg.contains("quota") ||
            msg.contains("overloaded") ||
            msg.contains("resource exhausted") ||
            msg.contains("unavailable") ||
            msg.contains("deadline") ||
            msg.contains("empty response")
    }

    private fun mapErrorMessage(error: Throwable?): String {
        val msg = error?.message.orEmpty().lowercase()
        return when {
            error is kotlinx.coroutines.TimeoutCancellationException ||
                error is SocketTimeoutException ||
                msg.contains("timeout") ->
                "The response took too long. Check your connection and tap Retry."
            error is UnknownHostException || error is IOException ->
                "No internet connection right now. Check your network and tap Retry."
            msg.contains("app check") || msg.contains("403") ->
                "AI verification (App Check) rejected the request. Please ensure the app is running a verified build."
            error is QuotaExceededException || msg.contains("429") || msg.contains("quota") ->
                "Motiva AI is busy right now (rate limit reached). Please wait a moment and try again."
            error is FirebaseAIException || error is ServerException ->
                "Motiva AI service is temporarily unavailable. Please try again in a few seconds."
            else ->
                error?.message?.take(140) ?: "Unable to reach Motiva AI right now. Please try again."
        }
    }
}

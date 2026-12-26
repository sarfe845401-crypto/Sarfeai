package com.example.ai

import android.util.Log
import com.example.data.AssistantActionType
import com.example.data.AssistantLanguage
import com.example.data.ChatMessage
import com.example.data.StructuredAiResponse
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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

private const val TAG = "SarfeAiEngine"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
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

class SarfeAiEngine {

    private val actionSchema = Schema.obj(
        properties = mapOf(
            "replyText" to Schema.string(description = "Warm, concise assistant response matching the requested language (Hindi, English, or Hinglish)."),
            "language" to Schema.enumeration(listOf("hi", "en", "hinglish"), description = "Language used in replyText."),
            "actionType" to Schema.enumeration(
                AssistantActionType.entries.map { it.name },
                description = "Supported Android phone action requested by the user, or NONE for normal conversation."
            ),
            "target" to Schema.string(description = "Contact name, app name, setting name (wifi/bluetooth/display/sound/battery/accessibility), or search query. Empty if none."),
            "message" to Schema.string(description = "Draft SMS text, social post caption, or comment body if requested. Empty if none."),
            "platform" to Schema.string(description = "Social platform name if applicable (instagram/facebook/youtube/x/spotify/youtube_music). Empty if none."),
            "requiresConfirmation" to Schema.boolean(description = "True for CALL_CONTACT, SEND_SMS, DRAFT_POST, DRAFT_COMMENT, or sensitive actions.")
        )
    )

    private fun buildSystemPrompt(
        language: AssistantLanguage,
        customPreferences: String,
        deviceSummary: String
    ): Content = content("system") {
        val prefsBlock = if (customPreferences.isNotBlank()) {
            "\nUser-approved preferences to remember: $customPreferences"
        } else ""
        text(
            """
            You are SARFE AI, a sleek, intelligent, respectful personal Android AI assistant developed by SARFE ALAM.
            Respond naturally in ${language.displayName} (seamlessly understand Hindi, English, and Hinglish commands).
            Keep spoken responses crisp, warm, and helpful (2-4 sentences unless asked for detail).
            Never claim you executed a hidden/secret phone call, sent an SMS silently, hacked an account, or bypassed platform rules.
            Always respect user confirmation for calls, SMS, and social media posts.
            Current device telemetry: $deviceSummary$prefsBlock
            """.trimIndent()
        )
    }

    private fun chatModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: Content
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = systemInstruction,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private fun commandModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: Content
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = systemInstruction,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = actionSchema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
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
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamChat(
        history: List<ChatMessage>,
        userPrompt: String,
        language: AssistantLanguage,
        customPreferences: String,
        deviceSummary: String
    ): Flow<String> = flow {
        val sys = buildSystemPrompt(language, customPreferences, deviceSummary)
        val primary = chatModel(PRIMARY_MODEL, ThinkingLevel.LOW, sys)
        val fallback = chatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sys)

        val formattedHistory = history.takeLast(14).map { msg ->
            content(if (msg.role == "assistant") "model" else "user") {
                text(msg.text)
            }
        }

        val accumulated = StringBuilder()
        runWithFallback(primary, fallback) { model ->
            accumulated.clear()
            val chat = model.startChat(history = formattedHistory)
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("SARFE AI returned an empty response. Please try again.")
        }
    }

    suspend fun parseAndRespond(
        userCommand: String,
        language: AssistantLanguage,
        customPreferences: String,
        deviceSummary: String
    ): StructuredAiResponse {
        val sys = buildSystemPrompt(language, customPreferences, deviceSummary)
        val primary = commandModel(PRIMARY_MODEL, ThinkingLevel.LOW, sys)
        val fallback = commandModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sys)

        val jsonText = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(
                "User command: $userCommand\nClassify the requested action (if any) and generate replyText."
            ).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("SARFE AI returned an empty command response.")
        }

        val obj = JSONObject(jsonText)
        val actionType = AssistantActionType.fromRaw(obj.optString("actionType", "NONE"))
        val confirmRequired = obj.optBoolean("requiresConfirmation", true) ||
            actionType in setOf(
                AssistantActionType.CALL_CONTACT,
                AssistantActionType.SEND_SMS,
                AssistantActionType.DRAFT_POST,
                AssistantActionType.DRAFT_COMMENT
            )

        return StructuredAiResponse(
            replyText = obj.optString("replyText", "Samajh gaya!").trim(),
            language = obj.optString("language", language.code),
            actionType = actionType,
            target = obj.optString("target", "").trim(),
            message = obj.optString("message", "").trim(),
            platform = obj.optString("platform", "").trim(),
            requiresConfirmation = confirmRequired
        )
    }

    suspend fun generateSocialDraft(
        platform: String,
        draftType: String,
        topic: String,
        language: AssistantLanguage
    ): String {
        val sys = content("system") {
            text(
                "You are SARFE AI social media writing assistant developed by SARFE ALAM. " +
                    "Write authentic, engaging, policy-compliant content (no spam or fake engagement) in ${language.displayName}. " +
                    "Return only the ready-to-use draft text with tasteful relevant hashtags when suitable."
            )
        }
        val primary = chatModel(PRIMARY_MODEL, ThinkingLevel.LOW, sys)
        val fallback = chatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sys)
        val prompt = "Create a $draftType for $platform about: $topic"
        return runWithFallback(primary, fallback) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString().trim()
        }
    }
}

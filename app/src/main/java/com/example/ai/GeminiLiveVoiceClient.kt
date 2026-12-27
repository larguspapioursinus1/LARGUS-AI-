package com.example.ai

import android.util.Log
import com.example.data.LearnedFact
import com.example.data.VoicePersona
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.InlineData
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.LiveServerContent
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.TextPart
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.Calendar

private const val TAG = "GeminiLiveVoiceClient"
private const val PRIMARY_LIVE_MODEL = "gemini-4-live"
private const val FALLBACK_LIVE_MODEL = "gemini-3.8-live"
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
    "deadline exceeded"
)

data class LiveCallCallbacks(
    val onConnected: (activeModel: String, activeVoice: String) -> Unit,
    val onKodaAudioChunk: (ByteArray) -> Unit,
    val onKodaTranscriptChunk: (String) -> Unit,
    val onUserTranscriptChunk: (String) -> Unit,
    val onKodaTurnComplete: () -> Unit,
    val onInterrupted: () -> Unit,
    val onError: (String) -> Unit,
    val onClosed: () -> Unit
)

/**
 * Manages the real-time Gemini Live bidirectional audio streaming session via Firebase AI Logic,
 * plus split-timeout text generation for workspace builders (App Maker & Cinema Storyboard).
 */
@OptIn(PublicPreviewAPI::class)
class GeminiLiveVoiceClient {

    private var activeSession: LiveSession? = null
    private var receiveJob: Job? = null

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTextModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun buildSystemPrompt(
        botName: String,
        botPreset: com.example.data.BotPreset,
        customBotPrompt: String,
        persona: VoicePersona,
        daysElapsed: Int,
        facts: List<LearnedFact>,
        openTasks: List<com.example.data.BotTask>,
        probingEnabled: Boolean
    ): String {
        val learnedSummary = if (facts.isEmpty()) {
            "No stored user preferences yet."
        } else {
            "Known user preferences:\n" + facts.take(15).joinToString("\n") { "- ${it.text}" }
        }
        val taskSummary = if (openTasks.isEmpty()) {
            "Open bot tasks: none right now."
        } else {
            "Current open tasks:\n" + openTasks.take(10).joinToString("\n") { "- ${it.title}" }
        }
        val customDirective = if (customBotPrompt.isNotBlank()) {
            "Custom owner instructions (follow closely): $customBotPrompt"
        } else {
            ""
        }
        val probeGuidance = if (probingEnabled && daysElapsed <= 270) {
            "Occasionally weave one brief, natural question to learn the user's preferences over their 9-month onboarding."
        } else {
            ""
        }
        return """
            You are $botName, an autonomous real-time voice and chat AI bot powered by Gemini Live inside Largus AI.
            Role mode: ${botPreset.title}. ${botPreset.roleDirective}
            $customDirective
            You are speaking live on an open real-time audio call while your replies also appear in the bot chat feed.
            Keep every reply concise, natural, conversational, and spoken (never output markdown bullets, asterisks, or raw code syntax aloud).
            Current onboarding progress: Day $daysElapsed of 270.
            Voice persona selected: ${persona.displayName} (${persona.subtitle}).
            $taskSummary
            $learnedSummary
            $probeGuidance
        """.trimIndent()
    }

    fun getTimeSalutation(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> "Good morning"
            hour < 18 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    /**
     * Connects to Gemini Live with resilient voice/model negotiation and immediately triggers Koda's
     * live spoken opening greeting so the bot opens the call automatically.
     */
    suspend fun connectAndOpenCall(
        scope: CoroutineScope,
        botName: String,
        botPreset: com.example.data.BotPreset,
        customBotPrompt: String,
        persona: VoicePersona,
        daysElapsed: Int,
        facts: List<LearnedFact>,
        openTasks: List<com.example.data.BotTask>,
        probingEnabled: Boolean,
        callbacks: LiveCallCallbacks
    ) {
        disconnect()

        val systemText = buildSystemPrompt(
            botName = botName,
            botPreset = botPreset,
            customBotPrompt = customBotPrompt,
            persona = persona,
            daysElapsed = daysElapsed,
            facts = facts,
            openTasks = openTasks,
            probingEnabled = probingEnabled
        )
        val candidates = buildList {
            add(PRIMARY_LIVE_MODEL to persona.primaryGeminiVoice)
            if (!persona.fallbackGeminiVoice.equals(persona.primaryGeminiVoice, ignoreCase = true)) {
                add(PRIMARY_LIVE_MODEL to persona.fallbackGeminiVoice)
            }
            add(FALLBACK_LIVE_MODEL to persona.fallbackGeminiVoice)
            add(FALLBACK_LIVE_MODEL to "Charon")
        }.distinct()

        var lastError: Exception? = null
        var connectedSession: LiveSession? = null
        var resolvedModel = PRIMARY_LIVE_MODEL
        var resolvedVoice = persona.primaryGeminiVoice

        for ((modelName, voiceName) in candidates) {
            try {
                Log.d(TAG, "Attempting Gemini Live connect: model=$modelName voice=$voiceName")
                val liveModel = Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
                    modelName = modelName,
                    generationConfig = liveGenerationConfig {
                        responseModality = ResponseModality.AUDIO
                        speechConfig = SpeechConfig(voice = Voice(voiceName))
                        inputAudioTranscription = AudioTranscriptionConfig()
                        outputAudioTranscription = AudioTranscriptionConfig()
                    },
                    systemInstruction = content { text(systemText) }
                )
                val session = withTimeout(15_000L) {
                    liveModel.connect()
                }
                connectedSession = session
                resolvedModel = modelName
                resolvedVoice = voiceName
                break
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Gemini Live connect attempt failed ($modelName / $voiceName): ${e.message}", e)
                lastError = e
                val msg = e.message.orEmpty().lowercase()
                if ("app check" in msg || "403" in msg || "permission" in msg) {
                    break
                }
            }
        }

        val session = connectedSession
        if (session == null) {
            val message = lastError?.localizedMessage ?: "Unable to connect to Gemini Live audio stream."
            Log.e(TAG, "All Gemini Live connection attempts failed: $message", lastError)
            callbacks.onError(message)
            return
        }

        activeSession = session
        callbacks.onConnected(resolvedModel, resolvedVoice)

        // Start collecting incoming real-time server audio and transcripts immediately.
        receiveJob = scope.launch(Dispatchers.IO) {
            try {
                session.receive().collect { message ->
                    if (message is LiveServerContent) {
                        if (message.interrupted) {
                            callbacks.onInterrupted()
                        }

                        message.inputTranscription?.text?.let { chunk ->
                            if (chunk.isNotEmpty()) {
                                callbacks.onUserTranscriptChunk(chunk)
                            }
                        }

                        message.outputTranscription?.text?.let { chunk ->
                            if (chunk.isNotEmpty()) {
                                callbacks.onKodaTranscriptChunk(chunk)
                            }
                        }

                        message.content?.parts?.forEach { part ->
                            when (part) {
                                is InlineDataPart -> {
                                    if (part.mimeType.startsWith("audio/") && part.inlineData.isNotEmpty()) {
                                        callbacks.onKodaAudioChunk(part.inlineData)
                                    }
                                }
                                is TextPart -> {
                                    // Fallback if server emits text part directly.
                                    if (part.text.isNotBlank() && message.outputTranscription?.text.isNullOrBlank()) {
                                        callbacks.onKodaTranscriptChunk(part.text)
                                    }
                                }
                                else -> Unit
                            }
                        }

                        if (message.turnComplete) {
                            callbacks.onKodaTurnComplete()
                        }
                    }
                }
                callbacks.onClosed()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini Live receive stream ended with error", e)
                callbacks.onError(e.localizedMessage ?: "Live audio stream disconnected.")
            }
        }

        // Automatically trigger the bot to open the call right now with a live spoken greeting!
        val salutation = getTimeSalutation()
        val taskHint = if (openTasks.isNotEmpty()) {
            " Mention briefly that there are ${openTasks.size} open tasks ready if needed."
        } else {
            ""
        }
        try {
            session.send(
                content("user") {
                    text(
                        "The call has just opened. Speak immediately to start the conversation as $botName (${botPreset.title}). " +
                            "Greet the user warmly for $salutation, introduce yourself briefly as $botName, and ask how you can help right now in one or two short natural sentences.$taskHint"
                    )
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send opening greeting cue to Koda", e)
            callbacks.onError(e.localizedMessage ?: "Failed to start Koda's opening greeting.")
        }
    }

    suspend fun sendPcmAudioChunk(pcmBytes: ByteArray) {
        val session = activeSession ?: return
        try {
            session.sendAudioRealtime(
                InlineData(data = pcmBytes, mimeType = "audio/pcm")
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "sendAudioRealtime dropped frame: ${e.message}")
        }
    }

    suspend fun sendTextTurn(prompt: String) {
        val session = activeSession ?: throw IllegalStateException("Live session is not active.")
        session.send(content("user") { text(prompt) })
    }

    suspend fun disconnect() {
        receiveJob?.cancel()
        receiveJob = null
        val session = activeSession
        activeSession = null
        if (session != null) {
            runCatching { session.close() }
        }
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    /**
     * Generates workspace artifacts (e.g., App Maker HTML or Cinema shot prompts) with
     * gemini-4-hydrogen (ThinkingLevel.LOW) and automatic failover to gemini-3.5-flash-lite (MINIMAL).
     */
    suspend fun generateWorkspaceText(prompt: String): String {
        val block: suspend (GenerativeModel) -> String = { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { sb.append(it) }
            }
            sb.toString().trim()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryTextModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary text model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary text model hit transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackTextModel) }
    }
}

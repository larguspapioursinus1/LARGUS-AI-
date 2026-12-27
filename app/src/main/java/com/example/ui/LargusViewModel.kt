package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiLiveVoiceClient
import com.example.ai.LiveAudioEngine
import com.example.ai.LiveCallCallbacks
import com.example.data.BotPreset
import com.example.data.BotTask
import com.example.data.CallMode
import com.example.data.LargusFirestoreRepository
import com.example.data.LargusSettings
import com.example.data.LearnedFact
import com.example.data.PolderEntry
import com.example.data.SessionNote
import com.example.data.StageViewMode
import com.example.data.TranscriptTurn
import com.example.data.VoicePersona
import com.example.data.WorkspaceKind
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "LargusViewModel"
private const val LEARN_DAYS_TOTAL = 270

data class LargusUiState(
    val userEmail: String? = null,
    val settings: LargusSettings = LargusSettings(),
    val viewMode: StageViewMode = StageViewMode.VOICE_STAGE,
    val callActive: Boolean = false,
    val micMuted: Boolean = false,
    val hasMicPermission: Boolean = false,
    val micPermissionChecked: Boolean = false,
    val callMode: CallMode = CallMode.CONNECTING,
    val activeModelName: String = "gemini-4-live",
    val activeVoiceName: String = "Koda",
    val mainPromptText: String = "",
    val liveKodaTranscript: String = "",
    val liveUserTranscript: String = "",
    val errorMessage: String? = null,
    val cloudSyncError: String? = null,
    val toastMessage: String? = null,
    val trayExpanded: Boolean = false,
    val settingsOpen: Boolean = false,
    val tasksOpen: Boolean = false,
    val activeWorkspace: WorkspaceKind? = null,
    val learningDaysElapsed: Int = 1,
    val learningProgressFraction: Float = 1f / LEARN_DAYS_TOTAL,
    val facts: List<LearnedFact> = emptyList(),
    val polderEntries: List<PolderEntry> = emptyList(),
    val notes: List<SessionNote> = emptyList(),
    val botTasks: List<BotTask> = emptyList(),
    val transcriptHistory: List<TranscriptTurn> = emptyList(),
    val workspaceBusy: Boolean = false,
    val workspaceAiOutput: String? = null,
    val workspaceError: String? = null
)

class LargusViewModel(
    private val repository: LargusFirestoreRepository,
    private val currentUserId: String,
    userEmail: String? = null
) : ViewModel() {

    private val audioEngine = LiveAudioEngine()
    private val liveClient = GeminiLiveVoiceClient()

    private val _uiState = MutableStateFlow(
        LargusUiState(
            userEmail = userEmail,
            mainPromptText = ""
        )
    )
    val uiState: StateFlow<LargusUiState> = _uiState.asStateFlow()

    val micLevel: StateFlow<Float> = audioEngine.micLevel
    val outputLevel: StateFlow<Float> = audioEngine.outputLevel

    private var connectJob: Job? = null
    private var toastJob: Job? = null
    private var outputDecayJob: Job? = null
    private var hasBootedAutoCall = false
    private var profileLoaded = false
    private var currentLearningStartMs: Long = System.currentTimeMillis()
    private var lastAutoCapturedVoiceCmd = ""

    private val kodaTurnBuffer = StringBuilder()
    private val userTurnBuffer = StringBuilder()

    init {
        if (currentUserId.isNotBlank()) {
            viewModelScope.launch {
                repository.ensureProfileExists(currentUserId)
            }
            observeFirestoreStreams()
        }
    }

    private fun <T> Flow<T>.collectFirestoreStream(
        label: String,
        onValue: (T) -> Unit
    ) {
        viewModelScope.launch {
            this@collectFirestoreStream
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing $label", rootError)
                    _uiState.update {
                        it.copy(cloudSyncError = rootError.localizedMessage ?: "Cloud sync error ($label)")
                    }
                }
                .collect { value ->
                    if (_uiState.value.cloudSyncError != null) {
                        _uiState.update { it.copy(cloudSyncError = null) }
                    }
                    onValue(value)
                }
        }
    }

    private fun observeFirestoreStreams() {
        repository.observeProfile(currentUserId).collectFirestoreStream("profile") { profile ->
            currentLearningStartMs = profile.learningStartMs
            val elapsedDays = computeElapsedDays(profile.learningStartMs)
            _uiState.update { cur ->
                cur.copy(
                    settings = profile.settings,
                    learningDaysElapsed = elapsedDays,
                    learningProgressFraction = (elapsedDays.toFloat() / LEARN_DAYS_TOTAL).coerceIn(0.01f, 1f)
                )
            }
            audioEngine.setPlaybackMuted(!profile.settings.speakResponses)

            val shouldAutoStart = !profileLoaded && profile.settings.autoStartCall
            profileLoaded = true
            if (shouldAutoStart && _uiState.value.micPermissionChecked && !hasBootedAutoCall) {
                hasBootedAutoCall = true
                startLiveCall()
            }
        }

        repository.observeTasks(currentUserId).collectFirestoreStream("tasks") { tasks ->
            _uiState.update { it.copy(botTasks = tasks) }
        }

        repository.observeFacts(currentUserId).collectFirestoreStream("facts") { facts ->
            _uiState.update { it.copy(facts = facts) }
        }

        repository.observePolderEntries(currentUserId).collectFirestoreStream("polder_entries") { entries ->
            _uiState.update { it.copy(polderEntries = entries) }
        }

        repository.observeNotes(currentUserId).collectFirestoreStream("notes") { notes ->
            _uiState.update { it.copy(notes = notes) }
        }

        repository.observeTranscripts(currentUserId).collectFirestoreStream("transcripts") { turns ->
            _uiState.update { it.copy(transcriptHistory = turns) }
        }
    }

    fun onMicPermissionResolved(granted: Boolean) {
        val previouslyGranted = _uiState.value.hasMicPermission
        _uiState.update {
            it.copy(
                hasMicPermission = granted,
                micPermissionChecked = true
            )
        }

        if (granted && !previouslyGranted && _uiState.value.callActive && !_uiState.value.micMuted) {
            beginMicCapture()
            showToast("Microphone live — speak anytime.")
        }

        if (profileLoaded && !hasBootedAutoCall) {
            hasBootedAutoCall = true
            if (_uiState.value.settings.autoStartCall) {
                startLiveCall()
            } else {
                _uiState.update {
                    it.copy(
                        callActive = false,
                        callMode = CallMode.ENDED,
                        mainPromptText = ""
                    )
                }
            }
        }
    }

    fun setViewMode(mode: StageViewMode) {
        _uiState.update { it.copy(viewMode = mode) }
    }

    fun openTasksPanel() {
        _uiState.update { it.copy(tasksOpen = true, trayExpanded = false) }
    }

    fun closeTasksPanel() {
        _uiState.update { it.copy(tasksOpen = false) }
    }

    fun prepareForSignOut() {
        endLiveCall()
        closeSettings()
        closeTasksPanel()
        closeWorkspace()
    }

    fun startLiveCall(customOpeningCue: String? = null) {
        connectJob?.cancel()
        outputDecayJob?.cancel()
        kodaTurnBuffer.clear()
        userTurnBuffer.clear()

        val snapshot = _uiState.value
        val settings = snapshot.settings
        val persona = settings.voicePersona
        val openTasks = snapshot.botTasks.filterNot { it.completed }

        _uiState.update {
            it.copy(
                callActive = true,
                micMuted = false,
                callMode = CallMode.CONNECTING,
                errorMessage = null,
                liveKodaTranscript = "",
                liveUserTranscript = "",
                mainPromptText = ""
            )
        }

        audioEngine.setMicMuted(false)
        audioEngine.setPlaybackMuted(!settings.speakResponses)
        audioEngine.startPlayback()

        connectJob = viewModelScope.launch {
            liveClient.connectAndOpenCall(
                scope = viewModelScope,
                botName = settings.botName,
                botPreset = settings.botPreset,
                customBotPrompt = settings.customBotPrompt,
                persona = persona,
                daysElapsed = snapshot.learningDaysElapsed,
                facts = snapshot.facts,
                openTasks = openTasks,
                probingEnabled = settings.probingEnabled,
                callbacks = LiveCallCallbacks(
                    onConnected = { modelName, voiceName ->
                        _uiState.update { cur ->
                            cur.copy(
                                activeModelName = modelName,
                                activeVoiceName = voiceName,
                                callMode = CallMode.THINKING,
                                errorMessage = null
                            )
                        }
                        if (_uiState.value.hasMicPermission && !_uiState.value.micMuted) {
                            beginMicCapture()
                        }
                        if (!customOpeningCue.isNullOrBlank()) {
                            viewModelScope.launch(Dispatchers.IO) {
                                runCatching { liveClient.sendTextTurn(customOpeningCue) }
                            }
                        }
                    },
                    onKodaAudioChunk = { pcmBytes ->
                        if (_uiState.value.callActive) {
                            if (_uiState.value.callMode != CallMode.SPEAKING) {
                                _uiState.update { it.copy(callMode = CallMode.SPEAKING) }
                            }
                            audioEngine.writePlaybackPcm(pcmBytes)
                            scheduleOutputDecay()
                        }
                    },
                    onKodaTranscriptChunk = { chunk ->
                        kodaTurnBuffer.append(chunk)
                        val text = kodaTurnBuffer.toString().trim()
                        if (text.isNotEmpty()) {
                            _uiState.update { cur ->
                                cur.copy(
                                    mainPromptText = text,
                                    liveKodaTranscript = text,
                                    callMode = CallMode.SPEAKING
                                )
                            }
                        }
                    },
                    onUserTranscriptChunk = { chunk ->
                        userTurnBuffer.append(chunk)
                        val userText = userTurnBuffer.toString().trim()
                        if (userText.isNotEmpty()) {
                            _uiState.update { it.copy(liveUserTranscript = userText) }
                            maybeHandleVoiceWorkspaceCommand(userText)
                        }
                    },
                    onKodaTurnComplete = {
                        val finalUser = userTurnBuffer.toString().trim()
                        val finalKoda = kodaTurnBuffer.toString().trim()
                        userTurnBuffer.clear()
                        kodaTurnBuffer.clear()
                        audioEngine.decayOutputLevel()

                        if (finalUser.isNotEmpty()) {
                            maybeExtractNaturalBotAction(finalUser)
                        }

                        _uiState.update { cur ->
                            cur.copy(
                                callMode = if (!cur.callActive) CallMode.ENDED else if (cur.micMuted) CallMode.MUTED else CallMode.LISTENING,
                                liveKodaTranscript = "",
                                liveUserTranscript = ""
                            )
                        }

                        viewModelScope.launch {
                            if (finalUser.isNotEmpty()) {
                                val lastTurn = _uiState.value.transcriptHistory.lastOrNull()
                                if (lastTurn == null || lastTurn.role != "user" || lastTurn.text != finalUser) {
                                    repository.addTranscriptTurn(currentUserId, "user", finalUser)
                                }
                            }
                            if (finalKoda.isNotEmpty()) {
                                repository.addTranscriptTurn(currentUserId, "koda", finalKoda)
                            }
                        }
                    },
                    onInterrupted = {
                        audioEngine.flushPlayback()
                        val partialKoda = kodaTurnBuffer.toString().trim()
                        kodaTurnBuffer.clear()
                        _uiState.update { cur ->
                            cur.copy(
                                callMode = if (cur.micMuted) CallMode.MUTED else CallMode.LISTENING,
                                liveKodaTranscript = ""
                            )
                        }
                        if (partialKoda.isNotEmpty()) {
                            viewModelScope.launch {
                                repository.addTranscriptTurn(currentUserId, "koda", partialKoda)
                            }
                        }
                    },
                    onError = { message ->
                        audioEngine.stopAll()
                        _uiState.update { cur ->
                            cur.copy(
                                callActive = false,
                                callMode = CallMode.ERROR,
                                liveKodaTranscript = "",
                                errorMessage = message,
                                mainPromptText = message
                            )
                        }
                        showToast(message)
                    },
                    onClosed = {
                        audioEngine.stopAll()
                        _uiState.update { cur ->
                            if (cur.callMode == CallMode.ERROR || !cur.callActive) cur
                            else cur.copy(
                                callActive = false,
                                callMode = CallMode.ENDED,
                                liveKodaTranscript = "",
                                mainPromptText = "Call ended. Tap reconnect to talk with ${cur.settings.botName}."
                            )
                        }
                    }
                )
            )
        }
    }

    private fun beginMicCapture() {
        val started = audioEngine.startCapture(viewModelScope) { pcmChunk ->
            liveClient.sendPcmAudioChunk(pcmChunk)
        }
        if (!started) {
            Log.w(TAG, "AudioRecord capture could not start")
        }
    }

    private fun scheduleOutputDecay() {
        outputDecayJob?.cancel()
        outputDecayJob = viewModelScope.launch {
            delay(280)
            audioEngine.decayOutputLevel()
            delay(280)
            audioEngine.decayOutputLevel()
        }
    }

    fun endLiveCall() {
        connectJob?.cancel()
        outputDecayJob?.cancel()
        audioEngine.stopAll()
        viewModelScope.launch(Dispatchers.IO) {
            liveClient.disconnect()
        }
        kodaTurnBuffer.clear()
        userTurnBuffer.clear()
        _uiState.update {
            it.copy(
                callActive = false,
                micMuted = false,
                callMode = CallMode.ENDED,
                trayExpanded = false,
                liveKodaTranscript = "",
                liveUserTranscript = "",
                errorMessage = null,
                mainPromptText = ""
            )
        }
    }

    fun toggleCall() {
        if (_uiState.value.callActive) {
            endLiveCall()
        } else {
            startLiveCall()
        }
    }

    fun toggleMicMute() {
        val current = _uiState.value
        if (!current.callActive) {
            startLiveCall()
            return
        }
        if (!current.hasMicPermission) {
            showToast("Grant microphone permission to talk live.")
            return
        }
        val nextMuted = !current.micMuted
        audioEngine.setMicMuted(nextMuted)
        if (!nextMuted) {
            beginMicCapture()
        }
        _uiState.update {
            it.copy(
                micMuted = nextMuted,
                callMode = if (nextMuted) CallMode.MUTED else if (it.callMode == CallMode.SPEAKING) CallMode.SPEAKING else CallMode.LISTENING
            )
        }
        showToast(if (nextMuted) "Microphone muted." else "Microphone live.")
    }

    fun onWaveformTap() {
        val current = _uiState.value
        if (current.callMode == CallMode.SPEAKING) {
            audioEngine.flushPlayback()
            _uiState.update {
                it.copy(
                    callMode = if (it.micMuted) CallMode.MUTED else CallMode.LISTENING,
                    liveKodaTranscript = ""
                )
            }
            showToast("Interrupted — listening.")
        } else {
            toggleMicMute()
        }
    }

    fun sendTextMessage(rawInput: String) {
        val query = rawInput.trim()
        if (query.isEmpty()) return

        _uiState.update { it.copy(trayExpanded = false) }

        val lower = query.lowercase()
        when {
            lower == "/clear" -> {
                clearChatHistory()
                return
            }
            lower == "/tasks" -> {
                openTasksPanel()
                return
            }
            lower.startsWith("/task ") -> {
                val taskTitle = query.substring(6).trim()
                if (taskTitle.isNotEmpty()) {
                    addBotTask(taskTitle, announceViaBot = true)
                    return
                }
            }
            lower.startsWith("/remember ") -> {
                val factText = query.substring(10).trim()
                if (factText.isNotEmpty()) {
                    addLearnedFact(factText)
                    appendSystemTurn("Saved to cloud memory: $factText")
                    sendLivePromptToBot("I just saved a new preference to your memory: \"$factText\". Acknowledge it briefly.")
                    return
                }
            }
            lower == "/briefing" -> {
                triggerDailyBriefing()
                return
            }
        }

        maybeExtractNaturalBotAction(query)

        val workspaceHit = detectWorkspaceCommand(query)
        if (workspaceHit != null) {
            openWorkspace(workspaceHit)
            appendSystemTurn("Opened ${workspaceHit.title}")
        }

        appendTurnAndSend(userDisplay = query, promptForBot = query)
    }

    fun triggerDailyBriefing() {
        val openTasks = _uiState.value.botTasks.filterNot { it.completed }
        val taskSummary = if (openTasks.isEmpty()) {
            "There are currently no open tasks."
        } else {
            "Open tasks (${openTasks.size}): " + openTasks.joinToString("; ") { it.title }
        }
        val factsSummary = if (_uiState.value.facts.isEmpty()) {
            ""
        } else {
            " Preferences: " + _uiState.value.facts.take(5).joinToString("; ") { it.text }
        }
        appendTurnAndSend(
            userDisplay = "/briefing · Daily Briefing",
            promptForBot = "Give me a crisp, energetic spoken daily briefing right now. $taskSummary$factsSummary Keep it to 3 concise sentences and ask what we should tackle first."
        )
    }

    fun briefOnTasks() {
        closeTasksPanel()
        val openTasks = _uiState.value.botTasks.filterNot { it.completed }
        val cue = if (openTasks.isEmpty()) {
            "Tell me I have no open tasks right now and ask if I'd like to add one."
        } else {
            "Read and prioritize my ${openTasks.size} open tasks concisely aloud: " +
                openTasks.joinToString("; ") { it.title }
        }
        appendTurnAndSend(
            userDisplay = "Brief me on my tasks",
            promptForBot = cue
        )
    }

    private fun appendTurnAndSend(userDisplay: String, promptForBot: String) {
        _uiState.update { it.copy(liveUserTranscript = "") }
        viewModelScope.launch {
            repository.addTranscriptTurn(currentUserId, "user", userDisplay)
        }
        sendLivePromptToBot(promptForBot)
    }

    private fun sendLivePromptToBot(promptForBot: String) {
        if (!_uiState.value.callActive) {
            startLiveCall(customOpeningCue = promptForBot)
            return
        }

        audioEngine.flushPlayback()
        kodaTurnBuffer.clear()
        _uiState.update { it.copy(callMode = CallMode.THINKING, liveKodaTranscript = "") }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                liveClient.sendTextTurn(promptForBot)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send text turn to bot", e)
                _uiState.update {
                    it.copy(
                        callMode = CallMode.ERROR,
                        errorMessage = e.localizedMessage ?: "Failed to send message."
                    )
                }
            }
        }
    }

    private fun appendSystemTurn(text: String) {
        viewModelScope.launch {
            repository.addTranscriptTurn(currentUserId, "system", text)
        }
    }

    private fun maybeExtractNaturalBotAction(utterance: String) {
        val clean = utterance.trim()
        if (clean.length < 8 || clean.equals(lastAutoCapturedVoiceCmd, ignoreCase = true)) return

        val taskRegex = Regex("^(?:add task|create task|remind me to|add a reminder to)\\s+(.+)$", RegexOption.IGNORE_CASE)
        val rememberRegex = Regex("^(?:remember that|note that|remember my)\\s+(.+)$", RegexOption.IGNORE_CASE)

        val taskMatch = taskRegex.find(clean)
        if (taskMatch != null) {
            val title = taskMatch.groupValues[1].trim().trimEnd('.', '!')
            if (title.isNotEmpty()) {
                lastAutoCapturedVoiceCmd = clean
                addBotTask(title, announceViaBot = false)
                return
            }
        }

        val memMatch = rememberRegex.find(clean)
        if (memMatch != null) {
            val fact = memMatch.groupValues[1].trim().trimEnd('.', '!')
            if (fact.isNotEmpty()) {
                lastAutoCapturedVoiceCmd = clean
                addLearnedFact(fact)
                appendSystemTurn("Saved to cloud memory: $fact")
            }
        }
    }

    fun addBotTask(title: String, announceViaBot: Boolean = false) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.addTask(currentUserId, clean)
                .onSuccess { created ->
                    appendSystemTurn("Bot task added: ${created.title}")
                    showToast("Task synced: ${created.title}")
                    if (announceViaBot) {
                        sendLivePromptToBot("I just added this task to my bot task list: \"${created.title}\". Confirm briefly in one sentence.")
                    }
                }
                .onFailure { err ->
                    showToast(err.localizedMessage ?: "Failed to save task.")
                }
        }
    }

    fun toggleBotTask(id: String) {
        val task = _uiState.value.botTasks.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            repository.toggleTask(currentUserId, id, !task.completed)
                .onFailure { err -> showToast(err.localizedMessage ?: "Failed to update task.") }
        }
    }

    fun deleteBotTask(id: String) {
        viewModelScope.launch {
            repository.deleteTask(currentUserId, id)
                .onFailure { err -> showToast(err.localizedMessage ?: "Failed to delete task.") }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearTranscripts(currentUserId)
                .onSuccess {
                    _uiState.update { it.copy(liveKodaTranscript = "", liveUserTranscript = "") }
                    showToast("Bot chat log cleared.")
                }
                .onFailure { err -> showToast(err.localizedMessage ?: "Failed to clear chat log.") }
        }
    }

    private fun persistSettings(transform: (LargusSettings) -> LargusSettings, onSuccess: () -> Unit = {}) {
        val updated = transform(_uiState.value.settings)
        _uiState.update { it.copy(settings = updated) }
        viewModelScope.launch {
            repository.saveSettings(currentUserId, updated, currentLearningStartMs)
                .onSuccess { onSuccess() }
                .onFailure { err -> showToast(err.localizedMessage ?: "Failed to sync settings.") }
        }
    }

    fun updateBotIdentity(
        botName: String,
        preset: BotPreset,
        customPrompt: String,
        reconnectNow: Boolean
    ) {
        persistSettings(
            transform = {
                it.copy(
                    botName = botName.trim().ifEmpty { "Koda" }.take(40),
                    botPreset = preset,
                    customBotPrompt = customPrompt.trim().take(500)
                )
            },
            onSuccess = {
                if (reconnectNow) {
                    viewModelScope.launch {
                        delay(120)
                        startLiveCall()
                        showToast("Bot synced — reconnecting live voice...")
                    }
                } else {
                    showToast("Bot identity synced.")
                }
            }
        )
    }

    fun recordAttachmentNote(label: String) {
        viewModelScope.launch {
            repository.addNote(currentUserId, "Attached: $label")
        }
        appendSystemTurn("Attached file: $label")
        showToast("Attached $label to session.")
        if (_uiState.value.callActive) {
            sendLivePromptToBot("I just attached a file named \"$label\" to our bot session. Acknowledge it briefly.")
        }
    }

    private fun detectWorkspaceCommand(input: String): WorkspaceKind? {
        val lower = input.lowercase()
        val hasIntent = listOf("open", "launch", "start", "show").any { it in lower }
        if (!hasIntent) return null
        return when {
            "website" in lower || "studio" in lower -> WorkspaceKind.WEBSITE_STUDIO
            "app maker" in lower || "app builder" in lower -> WorkspaceKind.APP_MAKER
            "polder" in lower || "bbz" in lower || "ledger" in lower -> WorkspaceKind.POLDER
            "woo" in lower || "foia" in lower -> WorkspaceKind.WOO
            "consulent" in lower || "bezwaar" in lower -> WorkspaceKind.CONSULENT
            "cinema" in lower || "storyboard" in lower -> WorkspaceKind.CINEMA
            else -> null
        }
    }

    private fun maybeHandleVoiceWorkspaceCommand(transcript: String) {
        val target = detectWorkspaceCommand(transcript)
        if (target != null && _uiState.value.activeWorkspace != target) {
            openWorkspace(target)
        }
    }

    fun toggleTray() {
        _uiState.update { it.copy(trayExpanded = !it.trayExpanded) }
    }

    fun closeTray() {
        _uiState.update { it.copy(trayExpanded = false) }
    }

    fun openSettings() {
        _uiState.update { it.copy(settingsOpen = true, trayExpanded = false, tasksOpen = false) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(settingsOpen = false) }
    }

    fun openWorkspace(kind: WorkspaceKind) {
        _uiState.update {
            it.copy(
                activeWorkspace = kind,
                settingsOpen = false,
                tasksOpen = false,
                trayExpanded = false,
                workspaceAiOutput = null,
                workspaceError = null
            )
        }
    }

    fun closeWorkspace() {
        _uiState.update { it.copy(activeWorkspace = null, workspaceBusy = false, workspaceError = null) }
    }

    fun selectVoicePersona(persona: VoicePersona, auditionNow: Boolean = false) {
        persistSettings(
            transform = { it.copy(voicePersona = persona) },
            onSuccess = {
                if (_uiState.value.callActive || auditionNow) {
                    viewModelScope.launch {
                        delay(120)
                        startLiveCall()
                        showToast("Switching live voice to ${persona.displayName}...")
                    }
                }
            }
        )
    }

    fun updateAutoStartCall(enabled: Boolean) {
        persistSettings({ it.copy(autoStartCall = enabled) })
    }

    fun updateSpeakResponses(enabled: Boolean) {
        audioEngine.setPlaybackMuted(!enabled)
        persistSettings({ it.copy(speakResponses = enabled) })
    }

    fun updateProbingEnabled(enabled: Boolean) {
        persistSettings({ it.copy(probingEnabled = enabled) })
    }

    fun updateWaveIntensity(value: Float) {
        persistSettings({ it.copy(waveIntensity = value.coerceIn(0.5f, 1.6f)) })
    }

    fun updateReducedMotion(enabled: Boolean) {
        persistSettings({ it.copy(reducedMotion = enabled) })
    }

    fun addLearnedFact(text: String) {
        viewModelScope.launch {
            repository.addFact(currentUserId, text)
                .onSuccess { showToast("Preference synced to cloud.") }
                .onFailure { err -> showToast(err.localizedMessage ?: "Failed to save preference.") }
        }
    }

    fun deleteLearnedFact(id: String) {
        viewModelScope.launch {
            repository.deleteFact(currentUserId, id)
                .onFailure { err -> showToast(err.localizedMessage ?: "Failed to delete preference.") }
        }
    }

    fun resetLearningProfile() {
        viewModelScope.launch {
            repository.resetLearningProfile(currentUserId)
                .onSuccess { showToast("9-month learning profile reset.") }
                .onFailure { err -> showToast(err.localizedMessage ?: "Failed to reset learning profile.") }
        }
    }

    fun addPolderEntry(channel: String, label: String, amountEur: Double) {
        viewModelScope.launch {
            repository.addPolderEntry(currentUserId, channel, label, amountEur)
                .onFailure { err -> showToast(err.localizedMessage ?: "Failed to add ledger entry.") }
        }
    }

    fun deletePolderEntry(id: String) {
        viewModelScope.launch {
            repository.deletePolderEntry(currentUserId, id)
                .onFailure { err -> showToast(err.localizedMessage ?: "Failed to remove ledger entry.") }
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            repository.clearAllUserData(currentUserId)
                .onSuccess {
                    _uiState.update { it.copy(liveKodaTranscript = "", liveUserTranscript = "") }
                    showToast("All Largus cloud data cleared.")
                }
                .onFailure { err -> showToast(err.localizedMessage ?: "Failed to clear cloud data.") }
        }
    }

    fun generateAppMakerCode(prompt: String, onGenerated: (String) -> Unit) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(workspaceBusy = true, workspaceError = null) }
            try {
                val raw = liveClient.generateWorkspaceText(
                    """
                    Create a complete, self-contained, dark-themed mobile-friendly single-file HTML/CSS/JS utility app for:
                    "$prompt"
                    Return ONLY valid HTML starting with <!DOCTYPE html> and ending with </html>. Do not wrap in markdown code fences.
                    """.trimIndent()
                )
                val cleaned = raw
                    .removePrefix("```html")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()
                if (cleaned.isBlank()) {
                    _uiState.update { it.copy(workspaceBusy = false, workspaceError = "Model returned empty output.") }
                } else {
                    _uiState.update { it.copy(workspaceBusy = false, workspaceAiOutput = cleaned) }
                    onGenerated(cleaned)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "App Maker generation failed", e)
                _uiState.update {
                    it.copy(
                        workspaceBusy = false,
                        workspaceError = e.localizedMessage ?: "App generation failed."
                    )
                }
            }
        }
    }

    fun generateCinemaStoryboard(idea: String, visualLook: String) {
        if (idea.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(workspaceBusy = true, workspaceError = null) }
            try {
                val output = liveClient.generateWorkspaceText(
                    """
                    Create a concise 3-shot cinematic storyboard for: "$idea"
                    Visual style: $visualLook
                    Format as 3 numbered shots with: Shot Type, Lens, Camera Movement, Lighting, and a ready-to-paste 16:9 video prompt.
                    """.trimIndent()
                )
                _uiState.update { it.copy(workspaceBusy = false, workspaceAiOutput = output) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Cinema storyboard generation failed", e)
                _uiState.update {
                    it.copy(
                        workspaceBusy = false,
                        workspaceError = e.localizedMessage ?: "Storyboard generation failed."
                    )
                }
            }
        }
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(3200)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    private fun computeElapsedDays(startMs: Long): Int {
        val diff = ((System.currentTimeMillis() - startMs) / 86_400_000L).toInt() + 1
        return diff.coerceIn(1, LEARN_DAYS_TOTAL)
    }

    override fun onCleared() {
        super.onCleared()
        connectJob?.cancel()
        audioEngine.stopAll()
    }
}

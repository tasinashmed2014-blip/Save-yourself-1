package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SaveYourselfApp
import com.example.data.local.MotivaConversationEntity
import com.example.data.local.MotivaMessageEntity
import com.example.data.preferences.AppSettings
import com.example.motiva.FirebaseMotivaAiRepository
import com.example.motiva.MotivaAiClient
import com.example.motiva.MotivaCoachingMode
import com.example.motiva.MotivaLanguagePref
import com.example.motiva.MotivaPromptBuilder
import com.example.motiva.MotivaStreamEvent
import com.example.motiva.VoiceInputManager
import com.example.motiva.VoiceInputState
import com.example.motiva.VoiceOutputManager
import com.example.motiva.VoiceOutputState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MotivaConnectionStatus { READY, CONNECTING, STREAMING, ERROR }

data class MotivaUiState(
    val settings: AppSettings = AppSettings(),
    val conversations: List<MotivaConversationEntity> = emptyList(),
    val activeConversationId: Long? = null,
    val messages: List<MotivaMessageEntity> = emptyList(),
    val selectedMode: MotivaCoachingMode = MotivaCoachingMode.DISCIPLINE,
    val searchQuery: String = "",
    val draftInput: String = "",
    val isStreaming: Boolean = false,
    val streamingModelText: String = "",
    val activeModelLabel: String = "gemini-3.5-flash-lite",
    val connectionStatus: MotivaConnectionStatus = MotivaConnectionStatus.READY,
    val errorBanner: String? = null,
    val feedbackMessage: String? = null,
    val voiceMuted: Boolean = false,
    val voiceInput: VoiceInputState = VoiceInputState(),
    val voiceOutput: VoiceOutputState = VoiceOutputState()
) {
    val filteredConversations: List<MotivaConversationEntity>
        get() = if (searchQuery.isBlank()) conversations
        else conversations.filter {
            it.title.contains(searchQuery.trim(), ignoreCase = true)
        }

    val greetingMessage: String
        get() = MotivaPromptBuilder.contextualGreeting(
            selectedMode,
            MotivaLanguagePref.fromId(settings.motivaLanguage)
        )
}

@OptIn(ExperimentalCoroutinesApi::class)
class MotivaViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as SaveYourselfApp).container
    private val settingsRepo = container.settingsRepository
    private val motivaRepo = container.motivaRepository
    private val aiClient: MotivaAiClient = FirebaseMotivaAiRepository()

    val voiceInputManager = VoiceInputManager(application)
    val voiceOutputManager = VoiceOutputManager(application)

    private val _activeConversationId = MutableStateFlow<Long?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _draftInput = MutableStateFlow("")
    private val _isStreaming = MutableStateFlow(false)
    private val _streamingText = MutableStateFlow("")
    private val _activeModelLabel = MutableStateFlow("gemini-3.5-flash-lite")
    private val _connectionStatus = MutableStateFlow(MotivaConnectionStatus.READY)
    private val _errorBanner = MutableStateFlow<String?>(null)
    private val _feedback = MutableStateFlow<String?>(null)
    private val _voiceMuted = MutableStateFlow(false)

    private var streamJob: Job? = null

    private val messagesFlow = _activeConversationId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else motivaRepo.observeMessages(id)
    }

    private data class ChatMeta(
        val convId: Long?,
        val search: String,
        val draft: String,
        val streaming: Boolean,
        val streamText: String,
        val modelLabel: String,
        val conn: MotivaConnectionStatus,
        val err: String?,
        val feedback: String?,
        val muted: Boolean
    )

    private data class MetaA(
        val convId: Long?,
        val search: String,
        val draft: String,
        val streaming: Boolean,
        val streamText: String
    )

    private data class MetaB(
        val modelLabel: String,
        val conn: MotivaConnectionStatus,
        val err: String?,
        val feedback: String?,
        val muted: Boolean
    )

    private val metaFlowA = combine(
        _activeConversationId,
        _searchQuery,
        _draftInput,
        _isStreaming,
        _streamingText
    ) { convId, search, draft, streaming, text ->
        MetaA(convId, search, draft, streaming, text)
    }

    private val metaFlowB = combine(
        _activeModelLabel,
        _connectionStatus,
        _errorBanner,
        _feedback,
        _voiceMuted
    ) { model, conn, err, fb, muted ->
        MetaB(model, conn, err, fb, muted)
    }

    private val metaFlow = combine(metaFlowA, metaFlowB) { a, b ->
        ChatMeta(
            convId = a.convId,
            search = a.search,
            draft = a.draft,
            streaming = a.streaming,
            streamText = a.streamText,
            modelLabel = b.modelLabel,
            conn = b.conn,
            err = b.err,
            feedback = b.feedback,
            muted = b.muted
        )
    }

    val uiState: StateFlow<MotivaUiState> = combine(
        settingsRepo.settings,
        motivaRepo.conversations,
        messagesFlow,
        metaFlow,
        combine(voiceInputManager.state, voiceOutputManager.state) { vi, vo -> vi to vo }
    ) { settings, convs, msgs, meta, (vi, vo) ->
        MotivaUiState(
            settings = settings,
            conversations = convs,
            activeConversationId = meta.convId,
            messages = msgs,
            selectedMode = MotivaCoachingMode.fromId(settings.motivaCoachingMode),
            searchQuery = meta.search,
            draftInput = meta.draft,
            isStreaming = meta.streaming,
            streamingModelText = meta.streamText,
            activeModelLabel = meta.modelLabel,
            connectionStatus = meta.conn,
            errorBanner = meta.err,
            feedbackMessage = meta.feedback,
            voiceMuted = meta.muted,
            voiceInput = vi,
            voiceOutput = vo
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MotivaUiState()
    )

    fun updateDraft(text: String) {
        _draftInput.value = text
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun clearError() {
        _errorBanner.value = null
    }

    fun showFeedback(msg: String) {
        _feedback.value = msg
    }

    fun startNewChat() {
        streamJob?.cancel()
        voiceOutputManager.stop()
        voiceInputManager.stopListening()
        _activeConversationId.value = null
        _streamingText.value = ""
        _isStreaming.value = false
        _errorBanner.value = null
        _connectionStatus.value = MotivaConnectionStatus.READY
    }

    fun selectConversation(id: Long) {
        streamJob?.cancel()
        voiceOutputManager.stop()
        _activeConversationId.value = id
        _streamingText.value = ""
        _isStreaming.value = false
        _errorBanner.value = null
        _connectionStatus.value = MotivaConnectionStatus.READY
    }

    fun selectCoachingMode(mode: MotivaCoachingMode) {
        viewModelScope.launch {
            settingsRepo.setMotivaCoachingMode(mode.id)
            _activeConversationId.value?.let { id ->
                motivaRepo.updateConversationMode(id, mode.id)
            }
        }
    }

    fun sendMessage(rawText: String = _draftInput.value, speakReplyWhenDone: Boolean = false) {
        val clean = rawText.trim()
        if (clean.isEmpty() || _isStreaming.value) return

        // Avoid mic + TTS overlap
        voiceInputManager.stopListening()
        voiceOutputManager.stop()

        _draftInput.value = ""
        _errorBanner.value = null
        _streamingText.value = ""
        _isStreaming.value = true
        _connectionStatus.value = MotivaConnectionStatus.CONNECTING

        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            val settings = settingsRepo.settings.first()
            val mode = MotivaCoachingMode.fromId(settings.motivaCoachingMode)
            val convId = _activeConversationId.value ?: motivaRepo.createConversation(
                title = clean.take(48),
                coachingMode = mode.id
            ).also { _activeConversationId.value = it }

            val priorHistory = motivaRepo.getMessagesOnce(convId)
            motivaRepo.addMessage(convId, "user", clean, mode.id)
            if (priorHistory.isEmpty()) {
                motivaRepo.updateConversationHeader(convId, clean.take(48))
            }

            collectStreamIntoConversation(
                convId = convId,
                history = priorHistory,
                userText = clean,
                mode = mode,
                settings = settings,
                speakReplyWhenDone = speakReplyWhenDone
            )
        }
    }

    fun regenerateLastReply() {
        val convId = _activeConversationId.value ?: return
        if (_isStreaming.value) return

        voiceOutputManager.stop()
        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            val allMsgs = motivaRepo.getMessagesOnce(convId)
            val lastUserIdx = allMsgs.indexOfLast { it.role == "user" }
            if (lastUserIdx < 0) return@launch

            val lastUser = allMsgs[lastUserIdx]
            // Remove trailing model response(s) after the last user message
            allMsgs.drop(lastUserIdx + 1).forEach { motivaRepo.deleteMessage(it.id) }
            val priorHistory = allMsgs.take(lastUserIdx)

            val settings = settingsRepo.settings.first()
            val mode = MotivaCoachingMode.fromId(settings.motivaCoachingMode)

            _errorBanner.value = null
            _streamingText.value = ""
            _isStreaming.value = true
            _connectionStatus.value = MotivaConnectionStatus.CONNECTING

            collectStreamIntoConversation(
                convId = convId,
                history = priorHistory,
                userText = lastUser.content,
                mode = mode,
                settings = settings,
                speakReplyWhenDone = false
            )
        }
    }

    fun cancelStreaming() {
        streamJob?.cancel()
        streamJob = null
        _streamingText.value = ""
        _isStreaming.value = false
        _connectionStatus.value = MotivaConnectionStatus.READY
    }

    private suspend fun collectStreamIntoConversation(
        convId: Long,
        history: List<MotivaMessageEntity>,
        userText: String,
        mode: MotivaCoachingMode,
        settings: AppSettings,
        speakReplyWhenDone: Boolean
    ) {
        val streamedBuffer = StringBuilder()
        var lastStreamModel = ""
        var completedOrFailed = false
        try {
            aiClient.streamReply(history, userText, mode, settings).collect { event ->
                when (event) {
                    is MotivaStreamEvent.Chunk -> {
                        if (lastStreamModel.isNotEmpty() && lastStreamModel != event.modelUsed) {
                            streamedBuffer.clear()
                        }
                        lastStreamModel = event.modelUsed
                        _connectionStatus.value = MotivaConnectionStatus.STREAMING
                        _activeModelLabel.value = event.modelUsed
                        streamedBuffer.append(event.textDelta)
                        _streamingText.value = streamedBuffer.toString()
                    }
                    is MotivaStreamEvent.Completed -> {
                        completedOrFailed = true
                        val savedId = motivaRepo.addMessage(
                            conversationId = convId,
                            role = "model",
                            content = event.fullText,
                            coachingMode = mode.id
                        )
                        _activeModelLabel.value = event.modelUsed
                        _streamingText.value = ""
                        _isStreaming.value = false
                        _connectionStatus.value = MotivaConnectionStatus.READY
                        if (speakReplyWhenDone && !_voiceMuted.value) {
                            voiceOutputManager.speak(
                                text = event.fullText,
                                messageId = savedId,
                                speed = settings.motivaVoiceSpeed,
                                preferredVoiceName = settings.motivaVoiceName
                            )
                        }
                    }
                    is MotivaStreamEvent.Failed -> {
                        completedOrFailed = true
                        _streamingText.value = ""
                        _isStreaming.value = false
                        _connectionStatus.value = MotivaConnectionStatus.ERROR
                        _errorBanner.value = event.userMessage
                    }
                }
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            completedOrFailed = true
            _errorBanner.value = t.message?.take(140)
                ?: "Unable to reach Motiva AI right now. Please tap Retry."
            _connectionStatus.value = MotivaConnectionStatus.ERROR
        } finally {
            if (!completedOrFailed && _isStreaming.value) {
                _connectionStatus.value = MotivaConnectionStatus.READY
            }
            _streamingText.value = ""
            _isStreaming.value = false
        }
    }

    fun deleteConversation(id: Long) {
        viewModelScope.launch {
            motivaRepo.deleteConversation(id)
            if (_activeConversationId.value == id) {
                startNewChat()
            }
            _feedback.value = "Chat deleted"
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            motivaRepo.clearAll()
            startNewChat()
            _feedback.value = "All Motiva AI chat history cleared"
        }
    }

    // --- Voice Controls ---

    fun startVoiceCapture(autoSend: Boolean = false) {
        // Never allow mic capture while TTS is speaking
        voiceOutputManager.stop()
        viewModelScope.launch {
            val settings = settingsRepo.settings.first()
            val localeTag = when (MotivaLanguagePref.fromId(settings.motivaLanguage)) {
                MotivaLanguagePref.ENGLISH -> "en-US"
                else -> "bn-BD"
            }
            voiceInputManager.startListening(localeTag = localeTag) { transcript ->
                if (autoSend) {
                    sendMessage(transcript, speakReplyWhenDone = true)
                } else {
                    _draftInput.value = transcript
                }
            }
        }
    }

    fun stopVoiceCapture() {
        voiceInputManager.stopListening()
    }

    fun toggleMuteVoiceOutput() {
        val next = !_voiceMuted.value
        _voiceMuted.value = next
        if (next) voiceOutputManager.stop()
    }

    fun speakMessage(message: MotivaMessageEntity) {
        viewModelScope.launch {
            val settings = settingsRepo.settings.first()
            voiceInputManager.stopListening()
            voiceOutputManager.speak(
                text = message.content,
                messageId = message.id,
                speed = settings.motivaVoiceSpeed,
                preferredVoiceName = settings.motivaVoiceName
            )
        }
    }

    fun pauseOrResumeSpeech() {
        val st = voiceOutputManager.state.value
        if (st.isSpeaking) voiceOutputManager.pause()
        else if (st.isPaused) voiceOutputManager.resume()
    }

    fun stopSpeech() {
        voiceOutputManager.stop()
    }

    // --- Motiva AI Settings Persistence ---

    fun updateLanguage(pref: MotivaLanguagePref) {
        viewModelScope.launch { settingsRepo.setMotivaLanguage(pref.id) }
    }

    fun updateResponseLength(lengthId: String) {
        viewModelScope.launch { settingsRepo.setMotivaResponseLength(lengthId) }
    }

    fun updateEmojiFrequency(freqId: String) {
        viewModelScope.launch { settingsRepo.setMotivaEmojiFrequency(freqId) }
    }

    fun updateVoiceSpeed(speed: Float) {
        viewModelScope.launch { settingsRepo.setMotivaVoiceSpeed(speed) }
    }

    fun updateVoiceName(voiceName: String) {
        viewModelScope.launch { settingsRepo.setMotivaVoiceName(voiceName) }
    }

    fun updateContextualEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setMotivaContextualEnabled(enabled) }
    }

    fun updateOptionalGoal(goal: String, consent: Boolean) {
        viewModelScope.launch {
            settingsRepo.setMotivaOptionalGoal(goal, consent)
            _feedback.value = "Motiva AI goal preference saved"
        }
    }

    override fun onCleared() {
        streamJob?.cancel()
        voiceInputManager.release()
        voiceOutputManager.release()
        super.onCleared()
    }
}

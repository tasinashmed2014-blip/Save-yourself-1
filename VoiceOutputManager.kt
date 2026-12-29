package com.example.motiva

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.UUID

data class VoiceOption(
    val name: String,
    val label: String,
    val localeTag: String
)

data class VoiceOutputState(
    val ready: Boolean = false,
    val isSpeaking: Boolean = false,
    val isPaused: Boolean = false,
    val activeMessageId: Long? = null,
    val banglaVoiceAvailable: Boolean = false,
    val availableVoices: List<VoiceOption> = emptyList(),
    val statusNote: String? = null
)

/**
 * Native Android TextToSpeech manager with play, pause/resume (chunk-aware),
 * stop, speech rate control, voice selection, and Bangla voice availability detection.
 */
class VoiceOutputManager(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var lastText: String = ""
    private var lastSpeed: Float = 1.0f
    private var lastVoiceName: String = ""
    private var currentUtteranceCallback: (() -> Unit)? = null

    private val _state = MutableStateFlow(VoiceOutputState())
    val state: StateFlow<VoiceOutputState> = _state.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            _state.update {
                it.copy(
                    ready = false,
                    statusNote = "Text-to-Speech engine unavailable on this device."
                )
            }
            return
        }

        val engine = tts ?: return
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _state.update { it.copy(isSpeaking = true, isPaused = false) }
            }

            override fun onDone(utteranceId: String?) {
                _state.update {
                    it.copy(isSpeaking = false, isPaused = false, activeMessageId = null)
                }
                currentUtteranceCallback?.invoke()
                currentUtteranceCallback = null
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _state.update {
                    it.copy(
                        isSpeaking = false,
                        isPaused = false,
                        activeMessageId = null,
                        statusNote = "Voice playback stopped."
                    )
                }
                currentUtteranceCallback = null
            }
        })

        val voices = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
        val banglaAvailable = voices.any { v -> v.locale.language == "bn" } ||
            engine.isLanguageAvailable(Locale.forLanguageTag("bn-BD")) >= TextToSpeech.LANG_AVAILABLE ||
            engine.isLanguageAvailable(Locale.forLanguageTag("bn-IN")) >= TextToSpeech.LANG_AVAILABLE

        val curatedVoices = voices
            .filter { it.locale.language == "bn" || it.locale.language == "en" }
            .sortedWith(compareBy({ if (it.locale.language == "bn") 0 else 1 }, { it.name }))
            .take(12)
            .map { v: Voice ->
                val langLabel = if (v.locale.language == "bn") "বাংলা (${v.locale.country})" else "English (${v.locale.country})"
                VoiceOption(
                    name = v.name,
                    label = "$langLabel • ${v.name.substringAfterLast('-').take(12)}",
                    localeTag = v.locale.toLanguageTag()
                )
            }

        _state.update {
            it.copy(
                ready = true,
                banglaVoiceAvailable = banglaAvailable,
                availableVoices = curatedVoices,
                statusNote = if (!banglaAvailable) {
                    "Bangla TTS voice pack is not installed. English voice fallback will be used when needed — you can install Bangla voice in Android Settings → Text-to-speech."
                } else null
            )
        }
    }

    fun speak(
        text: String,
        messageId: Long? = null,
        speed: Float = 1.0f,
        preferredVoiceName: String = "",
        onFinished: (() -> Unit)? = null
    ) {
        val engine = tts
        val cleanText = sanitizeForSpeech(text)
        if (engine == null || !_state.value.ready || cleanText.isBlank()) {
            onFinished?.invoke()
            return
        }

        lastText = cleanText
        lastSpeed = speed.coerceIn(0.6f, 1.8f)
        lastVoiceName = preferredVoiceName
        currentUtteranceCallback = onFinished

        engine.setSpeechRate(lastSpeed)
        applyBestVoice(engine, cleanText, preferredVoiceName)

        _state.update {
            it.copy(isSpeaking = true, isPaused = false, activeMessageId = messageId)
        }

        val utteranceId = UUID.randomUUID().toString()
        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun pause() {
        if (_state.value.isSpeaking) {
            runCatching { tts?.stop() }
            _state.update { it.copy(isSpeaking = false, isPaused = true) }
        }
    }

    fun resume() {
        if (_state.value.isPaused && lastText.isNotBlank()) {
            speak(
                text = lastText,
                messageId = _state.value.activeMessageId,
                speed = lastSpeed,
                preferredVoiceName = lastVoiceName
            )
        }
    }

    fun stop() {
        currentUtteranceCallback = null
        runCatching { tts?.stop() }
        _state.update {
            it.copy(isSpeaking = false, isPaused = false, activeMessageId = null)
        }
    }

    fun release() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
    }

    private fun applyBestVoice(engine: TextToSpeech, text: String, preferredName: String) {
        val voices = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
        if (preferredName.isNotBlank()) {
            val match = voices.firstOrNull { it.name == preferredName }
            if (match != null) {
                runCatching { engine.voice = match }
                return
            }
        }
        val containsBangla = text.any { it in '\u0980'..'\u09FF' }
        val targetLocale = if (containsBangla && _state.value.banglaVoiceAvailable) {
            Locale.forLanguageTag("bn-BD")
        } else {
            Locale.US
        }
        runCatching { engine.language = targetLocale }
    }

    private fun sanitizeForSpeech(raw: String): String =
        raw.replace(Regex("[*_`#>]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}

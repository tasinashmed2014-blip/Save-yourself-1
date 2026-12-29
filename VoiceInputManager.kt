package com.example.motiva

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class VoiceInputState(
    val isAvailable: Boolean = true,
    val isListening: Boolean = false,
    val partialTranscript: String = "",
    val rmsLevel: Float = 0f,
    val activeLocaleTag: String = "bn-BD",
    val errorMessage: String? = null
)

/**
 * Foreground, user-initiated wrapper around Android's native SpeechRecognizer.
 * Never listens in the background and always cancels cleanly when disposed.
 */
class VoiceInputManager(private val context: Context) {

    private var recognizer: SpeechRecognizer? = null
    private var onFinalResult: ((String) -> Unit)? = null

    private val _state = MutableStateFlow(
        VoiceInputState(isAvailable = SpeechRecognizer.isRecognitionAvailable(context))
    )
    val state: StateFlow<VoiceInputState> = _state.asStateFlow()

    fun startListening(
        localeTag: String = "bn-BD",
        onResult: (String) -> Unit
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _state.update {
                it.copy(
                    isAvailable = false,
                    isListening = false,
                    errorMessage = "Speech recognition is not available on this device. Please type your message instead."
                )
            }
            return
        }

        stopListening()
        onFinalResult = onResult

        val sr = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = sr
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.update {
                    it.copy(
                        isListening = true,
                        partialTranscript = "",
                        activeLocaleTag = localeTag,
                        errorMessage = null
                    )
                }
            }

            override fun onBeginningOfSpeech() = Unit

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _state.update { it.copy(rmsLevel = normalized) }
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                _state.update { it.copy(isListening = false, rmsLevel = 0f) }
            }

            override fun onError(error: Int) {
                val message = mapSpeechError(error)
                _state.update {
                    it.copy(
                        isListening = false,
                        rmsLevel = 0f,
                        errorMessage = message
                    )
                }
            }

            override fun onResults(results: Bundle?) {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                _state.update {
                    it.copy(
                        isListening = false,
                        rmsLevel = 0f,
                        partialTranscript = text,
                        errorMessage = if (text.isBlank()) "Didn't catch that. Try again or type." else null
                    )
                }
                if (text.isNotBlank()) {
                    onFinalResult?.invoke(text)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    _state.update { it.copy(partialTranscript = partial) }
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        runCatching {
            sr.startListening(intent)
        }.onFailure { err ->
            _state.update {
                it.copy(
                    isListening = false,
                    errorMessage = err.message ?: "Could not start voice recognition."
                )
            }
        }
    }

    fun stopListening() {
        runCatching {
            recognizer?.stopListening()
            recognizer?.cancel()
            recognizer?.destroy()
        }
        recognizer = null
        _state.update { it.copy(isListening = false, rmsLevel = 0f) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun release() {
        stopListening()
        onFinalResult = null
    }

    private fun mapSpeechError(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error. Check your microphone."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for voice input."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "Network error during voice recognition. You can also type below."
        SpeechRecognizer.ERROR_NO_MATCH -> "Couldn't understand clearly. Please speak closer or type."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Tap mic to try again."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Voice service is busy. Wait a second and retry."
        else -> "Voice input stopped (code $code). Please try again or type."
    }
}

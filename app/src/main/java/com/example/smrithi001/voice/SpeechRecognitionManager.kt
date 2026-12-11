package com.example.smrithi001.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class TranscriptionResult(
    val text: String,
    val isFinal: Boolean,
    val confidence: Float? = null,
    val source: String = "android_speech_recognizer"
)

/**
 * Extensible seam so a future local or cloud AI transcription engine can be plugged in
 * without coupling UI or domain logic to a single provider.
 */
interface SpeechTranscriptionProvider {
    fun isAvailable(): Boolean
}

interface SpeechRecognitionManager : SpeechTranscriptionProvider {
    val isListening: StateFlow<Boolean>
    val partialTranscript: StateFlow<String>
    val rmsLevel: StateFlow<Float>
    val lastError: StateFlow<String?>

    fun startListening(onResult: (TranscriptionResult) -> Unit)
    fun stopListening()
    fun cancel()
    fun clearError()
    fun destroy()
}

class AndroidSpeechRecognitionManager(
    private val context: Context
) : SpeechRecognitionManager {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null

    private val _isListening = MutableStateFlow(false)
    override val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    override val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0.1f)
    override val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    override val lastError: StateFlow<String?> = _lastError.asStateFlow()

    override fun isAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(context)

    override fun clearError() {
        _lastError.value = null
    }

    override fun startListening(onResult: (TranscriptionResult) -> Unit) {
        if (!isAvailable()) {
            _lastError.value = "Speech recognition is not available on this device."
            return
        }

        mainHandler.post {
            _lastError.value = null
            _partialTranscript.value = ""
            _rmsLevel.value = 0.1f
            runCatching {
                speechRecognizer?.destroy()
                val recognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                    }

                    override fun onBeginningOfSpeech() = Unit

                    override fun onRmsChanged(rmsdB: Float) {
                        _rmsLevel.value = normalizeRmsDb(rmsdB)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        _isListening.value = false
                    }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        _rmsLevel.value = 0.1f
                        val bufferedPartial = _partialTranscript.value.trim()
                        if ((error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) &&
                            bufferedPartial.isNotEmpty()
                        ) {
                            onResult(
                                TranscriptionResult(
                                    text = bufferedPartial,
                                    isFinal = true
                                )
                            )
                            return
                        }
                        _lastError.value = mapErrorMessage(error)
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        _rmsLevel.value = 0.1f
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val scores = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
                        val text = selectBestTranscript(matches, _partialTranscript.value)
                        if (text.isNotBlank()) {
                            _partialTranscript.value = text
                            onResult(
                                TranscriptionResult(
                                    text = text,
                                    isFinal = true,
                                    confidence = scores?.firstOrNull()
                                )
                            )
                        } else {
                            _lastError.value = "No speech was detected."
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            _partialTranscript.value = partial
                            onResult(TranscriptionResult(text = partial, isFinal = false))
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })

                val languageTag = resolveSpeechLanguageTag(Locale.getDefault())
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                }

                speechRecognizer = recognizer
                recognizer.startListening(intent)
                _isListening.value = true
            }.onFailure { e ->
                _isListening.value = false
                _rmsLevel.value = 0.1f
                _lastError.value = e.localizedMessage ?: "Unable to start speech recognition."
            }
        }
    }

    override fun stopListening() {
        mainHandler.post {
            runCatching { speechRecognizer?.stopListening() }
            _isListening.value = false
        }
    }

    override fun cancel() {
        mainHandler.post {
            runCatching { speechRecognizer?.cancel() }
            _isListening.value = false
        }
    }

    override fun destroy() {
        mainHandler.post {
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
            _isListening.value = false
        }
    }

    private fun mapErrorMessage(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error during speech recognition."
        SpeechRecognizer.ERROR_CLIENT -> "Speech recognition client error."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for speech-to-text."
        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network unavailable for speech recognition."
        SpeechRecognizer.ERROR_NO_MATCH -> "Couldn't recognize speech. Try speaking clearly or type manually."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Please try again."
        SpeechRecognizer.ERROR_SERVER -> "Speech recognition service error."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input detected."
        else -> "Speech recognition failed (code $error)."
    }
}

internal fun resolveSpeechLanguageTag(locale: Locale): String {
    val tag = locale.toLanguageTag()
    return if (tag.isBlank() || tag == "und") "en-US" else tag
}

internal fun normalizeRmsDb(rmsdB: Float): Float =
    ((rmsdB - 1f) / 9f).coerceIn(0.08f, 1f)

internal fun selectBestTranscript(matches: List<String>?, partialFallback: String): String =
    matches?.firstOrNull { it.isNotBlank() }?.trim() ?: partialFallback.trim()

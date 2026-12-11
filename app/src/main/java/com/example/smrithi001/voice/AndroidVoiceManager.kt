package com.example.smrithi001.voice

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class AndroidVoiceManager(context: Context) : VoiceManager, TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var pendingSpeak: Triple<String, Float, String?>? = null

    private var currentText: String = ""
    private var currentRate: Float = 1.0f
    private var currentVoiceName: String? = null
    private var currentOffset: Int = 0

    private val _isSpeaking = MutableStateFlow(false)
    override val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    override val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val res = tts?.setLanguage(Locale.getDefault())
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.w("SmritiVoice", "Default TTS locale unsupported")
            }
            tts?.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                    _isPaused.value = false
                }

                override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                    currentOffset = start
                }

                override fun onDone(utteranceId: String?) {
                    if (!_isPaused.value) {
                        _isSpeaking.value = false
                        currentText = ""
                        currentOffset = 0
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                    _isPaused.value = false
                }
            })
            isInitialized = true
            pendingSpeak?.let { (text, rate, voice) ->
                speak(text, rate, voice)
                pendingSpeak = null
            }
        }
    }

    override fun speak(text: String, speechRate: Float, voiceName: String?) {
        currentText = text
        currentRate = speechRate
        currentVoiceName = voiceName
        currentOffset = 0
        _isPaused.value = false

        if (!isInitialized) {
            pendingSpeak = Triple(text, speechRate, voiceName)
            return
        }
        speakInternal(text, speechRate, voiceName)
    }

    private fun speakInternal(text: String, speechRate: Float, voiceName: String?) {
        if (text.isBlank()) return
        tts?.setSpeechRate(speechRate.coerceIn(0.5f, 2.0f))
        if (voiceName != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            tts?.voices?.firstOrNull { it.name == voiceName }?.let { tts?.voice = it }
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "smriti_tts_${System.currentTimeMillis()}")
        _isSpeaking.value = true
    }

    override fun pause() {
        if (!isInitialized || !_isSpeaking.value) return
        _isPaused.value = true
        _isSpeaking.value = false
        tts?.stop()
    }

    override fun resume() {
        if (!isInitialized || !_isPaused.value) return
        val remaining = currentText.drop(currentOffset.coerceIn(0, currentText.length)).trimStart()
        if (remaining.isNotBlank()) {
            currentText = remaining
            currentOffset = 0
            _isPaused.value = false
            speakInternal(remaining, currentRate, currentVoiceName)
        } else {
            _isPaused.value = false
            _isSpeaking.value = false
        }
    }

    override fun getAvailableVoices(): List<String> {
        if (!isInitialized) return emptyList()
        return tts?.voices
            ?.filter { it.locale.language == Locale.getDefault().language }
            ?.map { it.name }
            ?.sorted()
            ?: emptyList()
    }

    override fun stop() {
        _isPaused.value = false
        _isSpeaking.value = false
        currentText = ""
        currentOffset = 0
        if (isInitialized) tts?.stop()
    }

    override fun shutdown() {
        stop()
        tts?.shutdown()
        isInitialized = false
    }
}

package com.example.smrithi001.voice

import kotlinx.coroutines.flow.StateFlow

interface VoiceManager {
    val isSpeaking: StateFlow<Boolean>
    val isPaused: StateFlow<Boolean>

    fun speak(text: String, speechRate: Float = 1.0f, voiceName: String? = null)
    fun pause()
    fun resume()
    fun getAvailableVoices(): List<String>
    fun stop()
    fun shutdown()
}

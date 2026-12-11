package com.example.smrithi001.assistant

import android.content.Intent
import android.speech.RecognitionService
import android.util.Log

/**
 * Minimal [RecognitionService] declared for [SmritiVoiceInteractionService] so Android's
 * VoiceInteractionServiceInfo validator accepts Smrithi as a full system Voice Assistant.
 * Actual speech-to-text during Quick Capture uses the device's default SpeechRecognizer
 * inside [com.example.smrithi001.voice.AndroidSpeechRecognitionManager].
 */
class SmritiRecognitionService : RecognitionService() {

    override fun onStartListening(recognizerIntent: Intent?, listener: Callback?) {
        Log.d(TAG, "SMRITHI_ASSISTANT: recognition service onStartListening")
    }

    override fun onCancel(listener: Callback?) {
        Log.d(TAG, "SMRITHI_ASSISTANT: recognition service onCancel")
    }

    override fun onStopListening(listener: Callback?) {
        Log.d(TAG, "SMRITHI_ASSISTANT: recognition service onStopListening")
    }

    companion object {
        private const val TAG = "SMRITHI_ASSISTANT"
    }
}

package com.example.smrithi001.assistant

import android.service.voice.VoiceInteractionService
import android.util.Log

/**
 * Registers Smrithi as an Android Digital Assistant service so OxygenOS / Android
 * can invoke Smrithi when the user long-presses the Power Button or triggers Assist.
 */
class SmritiVoiceInteractionService : VoiceInteractionService() {

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "SMRITHI_ASSISTANT: service created")
    }

    override fun onReady() {
        super.onReady()
        Log.i(TAG, "SMRITHI_ASSISTANT: service ready")
    }

    override fun onShutdown() {
        Log.i(TAG, "SMRITHI_ASSISTANT: service shutdown")
        super.onShutdown()
    }

    companion object {
        private const val TAG = "SMRITHI_ASSISTANT"
    }
}

package com.example.smrithi001.assistant

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import android.util.Log
import com.example.smrithi001.ui.capture.QuickCaptureManager

/**
 * Creates [SmritiVoiceInteractionSession] instances when Android / OxygenOS invokes
 * Smrithi as the active voice assistant (e.g., Power Button long press).
 */
class SmritiVoiceInteractionSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession {
        Log.i(TAG, "SMRITHI_ASSISTANT: session created")
        return SmritiVoiceInteractionSession(this)
    }

    companion object {
        private const val TAG = "SMRITHI_ASSISTANT"
    }
}

class SmritiVoiceInteractionSession(
    context: Context
) : VoiceInteractionSession(context) {

    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "SMRITHI_ASSISTANT: session onCreate")
    }

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        Log.i(TAG, "SMRITHI_ASSISTANT: assistant invoked (showFlags=$showFlags, hasArgs=${args != null})")
        val launchIntent = QuickCaptureManager.createLaunchIntent(
            context = context,
            source = QuickCaptureManager.SOURCE_ASSISTANT,
            fromAssistant = true
        )

        Log.i(TAG, "SMRITHI_ASSISTANT: starting quick capture")
        val startedViaAssistantApi = runCatching {
            startAssistantActivity(launchIntent)
            true
        }.getOrElse { error ->
            Log.w(TAG, "SMRITHI_ASSISTANT: startAssistantActivity failed (${error.message}), falling back to startActivity")
            false
        }

        if (!startedViaAssistantApi) {
            runCatching {
                context.startActivity(launchIntent)
            }.onFailure { error ->
                Log.e(TAG, "SMRITHI_ASSISTANT: fallback startActivity failed (${error.message})")
            }
        }

        // Allow the activity transition to acquire focus before dismissing the empty system session.
        mainHandler.postDelayed({
            runCatching { hide() }
            runCatching { finish() }
        }, 250L)
    }

    override fun onHide() {
        Log.i(TAG, "SMRITHI_ASSISTANT: session onHide")
        super.onHide()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        Log.i(TAG, "SMRITHI_ASSISTANT: session onDestroy")
        super.onDestroy()
    }

    companion object {
        private const val TAG = "SMRITHI_ASSISTANT"
    }
}

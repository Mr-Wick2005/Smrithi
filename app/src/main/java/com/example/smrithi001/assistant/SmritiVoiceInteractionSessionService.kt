package com.example.smrithi001.assistant

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.example.smrithi001.notifications.NotificationManagerHelper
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
            val fallbackFailed = runCatching {
                context.startActivity(launchIntent)
            }.onFailure { error ->
                Log.e(TAG, "SMRITHI_ASSISTANT: fallback startActivity failed (${error.message})")
            }.isFailure

            // On some OEMs background activity launch is blocked from a voice session.
            // Surface a high-priority notification so the invocation still lands somewhere.
            if (fallbackFailed) {
                showCaptureUnavailableNotification()
            }
        }

        // Allow the activity transition to acquire focus before dismissing the empty system session.
        mainHandler.postDelayed({
            runCatching { hide() }
            runCatching { finish() }
        }, 250L)
    }

    private fun showCaptureUnavailableNotification() {
        runCatching {
            NotificationManagerHelper.createChannels(context)
            val openIntent = QuickCaptureManager.createLaunchIntent(
                context = context,
                source = QuickCaptureManager.SOURCE_ASSISTANT,
                fromAssistant = true
            )
            val pendingIntent = PendingIntent.getActivity(
                context,
                1001,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = Notification.Builder(context, NotificationManagerHelper.CHANNEL_IMPORTANT)
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentTitle("Smrithi Quick Capture")
                .setContentText("Tap to capture a reminder with your voice.")
                .setContentIntent(pendingIntent)
                .setCategory(Notification.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(1001, notification)
        }.onFailure { error ->
            Log.e(TAG, "SMRITHI_ASSISTANT: fallback notification failed (${error.message})")
        }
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

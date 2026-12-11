package com.example.smrithi001.ui.capture

import android.content.Context
import android.content.Intent

/**
 * Single internal entry point for launching Smrithi Quick Capture from any trigger
 * (home-screen shortcut, widget, deep link, or Android Power Button / Assistant invocation).
 */
object QuickCaptureManager {
    const val EXTRA_ENTRY_SOURCE = "EXTRA_ENTRY_SOURCE"
    const val EXTRA_FROM_ASSISTANT = "EXTRA_FROM_ASSISTANT"

    const val SOURCE_SHORTCUT = "shortcut"
    const val SOURCE_ASSISTANT = "assistant"
    const val SOURCE_DEEP_LINK = "deep_link"

    fun createLaunchIntent(
        context: Context,
        source: String = SOURCE_SHORTCUT,
        fromAssistant: Boolean = false
    ): Intent = Intent(context, QuickCaptureActivity::class.java).apply {
        action = QuickCaptureActivity.ACTION_QUICK_CAPTURE
        putExtra(EXTRA_ENTRY_SOURCE, source)
        putExtra(EXTRA_FROM_ASSISTANT, fromAssistant)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
    }

    fun launch(context: Context, source: String = SOURCE_SHORTCUT) {
        context.startActivity(createLaunchIntent(context, source = source, fromAssistant = false))
    }

    fun launchFromAssistant(context: Context) {
        context.startActivity(
            createLaunchIntent(
                context = context,
                source = SOURCE_ASSISTANT,
                fromAssistant = true
            )
        )
    }
}

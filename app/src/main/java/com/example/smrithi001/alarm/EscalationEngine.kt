package com.example.smrithi001.alarm

import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.domain.model.TaskPriority

/**
 * Dedicated escalation policy and deduplication engine for Smriti reminders.
 * Escalates unacknowledged reminders across levels with stronger vibration, sound,
 * voice playback, and full-screen call-style attention.
 */
object EscalationEngine {
    const val MAX_ESCALATION_LEVEL = 4
    const val DUPLICATE_TRIGGER_WINDOW_MS = 4_000L
    const val BOOT_GRACE_WINDOW_MS = 15 * 60_000L

    val PRESET_DELAYS_SECONDS = listOf(10L, 30L, 60L, 300L, 0L)

    fun isDuplicateTrigger(task: Task, escalationLevel: Int, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!task.isActiveReminder) return true
        val last = task.lastTriggeredAt ?: return false
        // Only suppress rapid duplicate fires at the same level within the debounce window
        if (escalationLevel == 0 && (nowMillis - last) < DUPLICATE_TRIGGER_WINDOW_MS) {
            return true
        }
        return false
    }

    fun maxLevelFor(task: Task): Int =
        if (task.reminderMode == ReminderMode.SILENT_NOTIFICATION && !task.callAttention) 0
        else MAX_ESCALATION_LEVEL

    fun nextEscalationTimeMillis(
        task: Task,
        currentLevel: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        val maxLevel = maxLevelFor(task)
        if (currentLevel >= maxLevel || task.escalationDelaySeconds <= 0L) return null
        return nowMillis + (task.escalationDelaySeconds * 1000L)
    }

    fun shouldUseCallExperience(task: Task, escalationLevel: Int): Boolean =
        task.callAttention ||
            escalationLevel >= 1 ||
            task.priority == TaskPriority.URGENT ||
            task.priority == TaskPriority.HIGH ||
            task.reminderMode == ReminderMode.ORIGINAL_VOICE ||
            task.reminderMode == ReminderMode.COMBINATION

    fun vibrationPatternForLevel(escalationLevel: Int): LongArray = when {
        escalationLevel >= 3 -> longArrayOf(0, 600, 200, 600, 200, 700, 600)
        escalationLevel == 2 -> longArrayOf(0, 500, 250, 500, 800)
        escalationLevel == 1 -> longArrayOf(0, 450, 300, 450, 1000)
        else -> longArrayOf(0, 400, 350, 400, 1200)
    }

    fun formatDelayLabel(seconds: Long): String = when {
        seconds <= 0L -> "Off"
        seconds < 60L -> "${seconds}s"
        seconds % 60L == 0L -> "${seconds / 60L}m"
        else -> "${seconds}s"
    }
}

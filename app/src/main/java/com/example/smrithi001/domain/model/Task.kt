package com.example.smrithi001.domain.model

import java.time.ZoneId

enum class TaskPriority { LOW, MEDIUM, HIGH, URGENT }

enum class TaskStatus { PENDING, DONE, SKIPPED, SNOOZED, MISSED, ARCHIVED }

enum class Recurrence { NONE, DAILY, WEEKDAYS, WEEKLY, MONTHLY, CUSTOM }

enum class ReminderMode {
    ORIGINAL_VOICE,
    TTS,
    SILENT_NOTIFICATION,
    COMBINATION
}

data class Task(
    val id: String,
    val title: String,
    val description: String,
    val scheduledDateTimeMillis: Long,
    val zoneId: ZoneId,
    val priority: TaskPriority,
    val status: TaskStatus,
    val recurrence: Recurrence,
    val customIntervalDays: Int = 1,
    val reminderMode: ReminderMode,
    val escalationDelaySeconds: Long,
    val snoozeMinutes: Int,
    val audioUri: String? = null,
    val transcript: String? = null,
    val sourceType: String = "text",
    val parserConfidence: Float? = null,
    val recurrenceRule: String? = null,
    val syncStatus: String = "PENDING_SYNC",
    val callAttention: Boolean = false,
    val lastTriggeredAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val completedAt: Long? = null,
    val cancelledAt: Long? = null
) {
    val isActiveReminder: Boolean
        get() = status == TaskStatus.PENDING || status == TaskStatus.SNOOZED
}

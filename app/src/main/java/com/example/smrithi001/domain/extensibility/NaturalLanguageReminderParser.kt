package com.example.smrithi001.domain.extensibility

import com.example.smrithi001.domain.model.Recurrence
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.TaskPriority

/**
 * Structured output produced by either the local rule-based parser or a future AI parser.
 */
data class ParsedTaskIntent(
    val title: String,
    val scheduledDateTimeMillis: Long,
    val recurrence: Recurrence = Recurrence.NONE,
    val customIntervalDays: Int = 1,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val reminderMode: ReminderMode? = null
)

/**
 * Clean seam for future on-device or cloud AI natural-language parsing of utterances such as:
 * "Remind me tomorrow at 8 to submit my project." or "Every Friday at 6 remind me to call Mom."
 */
interface NaturalLanguageReminderParser {
    suspend fun parseUtterance(utterance: String, nowMillis: Long = System.currentTimeMillis()): ParsedTaskIntent
}

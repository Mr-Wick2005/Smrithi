package com.example.smrithi001.domain.parser

import com.example.smrithi001.domain.model.Recurrence
import com.example.smrithi001.domain.model.TaskPriority
import java.time.ZoneId
import java.time.ZonedDateTime

sealed interface ValidationResult {
    data class Valid(
        val sanitizedTitle: String,
        val sanitizedDescription: String,
        val sanitizedTranscript: String?,
        val scheduledAtMillis: Long,
        val zoneId: ZoneId,
        val priority: TaskPriority,
        val recurrence: RecurrenceRule
    ) : ValidationResult

    data class Invalid(val reasons: List<String>) : ValidationResult {
        val primaryReason: String get() = reasons.firstOrNull() ?: "Invalid reminder data."
    }
}

object ReminderValidator {
    private const val MAX_TITLE_LENGTH = 140
    private const val MAX_DESCRIPTION_LENGTH = 1000
    private const val MAX_TRANSCRIPT_LENGTH = 2000
    private const val PAST_GRACE_MS = 30_000L

    fun sanitizeText(raw: String, maxLength: Int): String {
        val noControl = raw.replace(Regex("""[\p{Cntrl}&&[^\n\t]]"""), " ")
        return noControl.replace(Regex("""\s+"""), " ").trim().take(maxLength)
    }

    fun validate(
        schema: ParsedReminderSchema,
        nowMillis: Long = System.currentTimeMillis()
    ): ValidationResult {
        val errors = mutableListOf<String>()

        val title = sanitizeText(schema.title, MAX_TITLE_LENGTH)
        if (title.isBlank()) {
            errors += "Reminder title is required."
        }

        if (schema.invalidDateText != null) {
            errors += "Invalid date: ${schema.invalidDateText}."
        }

        val zoneId = runCatching { ZoneId.of(schema.timezone) }.getOrElse {
            errors += "Invalid timezone: ${schema.timezone}."
            ZoneId.systemDefault()
        }

        val date = schema.date
        val time = schema.time
        if (date == null) {
            errors += "Reminder date is missing."
        }
        if (time == null) {
            errors += "Reminder time is missing."
        }

        val scheduledAtMillis = if (date != null && time != null) {
            runCatching {
                ZonedDateTime.of(date, time, zoneId).toInstant().toEpochMilli()
            }.getOrElse {
                errors += "Invalid date/time combination."
                0L
            }
        } else {
            0L
        }

        if (date != null && time != null && scheduledAtMillis > 0L) {
            if (scheduledAtMillis < nowMillis - PAST_GRACE_MS) {
                errors += "Reminder time is in the past."
            }
        }

        if (schema.recurrence.type == Recurrence.CUSTOM && schema.recurrence.intervalDays < 1) {
            errors += "Custom recurrence interval must be at least 1 day."
        }

        if (errors.isNotEmpty()) {
            return ValidationResult.Invalid(errors)
        }

        val description = sanitizeText(schema.description, MAX_DESCRIPTION_LENGTH)
        val transcript = schema.transcript.takeIf { it.isNotBlank() }?.let {
            sanitizeText(it, MAX_TRANSCRIPT_LENGTH)
        }

        return ValidationResult.Valid(
            sanitizedTitle = title,
            sanitizedDescription = description,
            sanitizedTranscript = transcript,
            scheduledAtMillis = scheduledAtMillis,
            zoneId = zoneId,
            priority = schema.priority,
            recurrence = schema.recurrence
        )
    }
}

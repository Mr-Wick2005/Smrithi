package com.example.smrithi001.domain.parser

import com.example.smrithi001.domain.model.Recurrence
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.TaskPriority
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

data class RecurrenceRule(
    val type: Recurrence = Recurrence.NONE,
    val daysOfWeek: List<DayOfWeek> = emptyList(),
    val dayOfMonth: Int? = null,
    val intervalDays: Int = 1
) {
    fun toRuleString(): String? = when (type) {
        Recurrence.NONE -> null
        Recurrence.DAILY -> "DAILY"
        Recurrence.WEEKDAYS -> "WEEKDAYS"
        Recurrence.WEEKLY -> if (daysOfWeek.isNotEmpty()) {
            "WEEKLY;BYDAY=${daysOfWeek.joinToString(",") { it.name.take(2) }}"
        } else {
            "WEEKLY"
        }
        Recurrence.MONTHLY -> if (dayOfMonth != null) {
            "MONTHLY;BYMONTHDAY=$dayOfMonth"
        } else {
            "MONTHLY"
        }
        Recurrence.CUSTOM -> "CUSTOM;INTERVAL=${intervalDays.coerceAtLeast(1)}"
    }
}

data class ParserConfidence(
    val overall: Float,
    val date: Float,
    val time: Float,
    val priority: Float,
    val title: Float
)

data class ParsedReminderSchema(
    val title: String,
    val description: String,
    val date: LocalDate?,
    val time: LocalTime?,
    val timezone: String,
    val priority: TaskPriority,
    val recurrence: RecurrenceRule,
    val reminderMode: ReminderMode? = null,
    val source: String,
    val transcript: String,
    val confidence: ParserConfidence,
    val scheduledAtMillis: Long?,
    val hasExplicitDate: Boolean = false,
    val hasExplicitTime: Boolean = false,
    val invalidDateText: String? = null
) {
    /**
     * Pure-Kotlin JSON serializer matching the strict parser schema (safe for JVM unit tests).
     */
    fun toJsonString(): String {
        fun esc(s: String): String = buildString {
            append('"')
            s.forEach { ch ->
                when (ch) {
                    '"' -> append("\\\"")
                    '\\' -> append("\\\\")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(ch)
                }
            }
            append('"')
        }
        val dateJson = date?.toString()?.let(::esc) ?: "null"
        val timeJson = time?.let { "%02d:%02d".format(it.hour, it.minute) }?.let(::esc) ?: "null"
        val recType = recurrence.type.name.lowercase()
        return """
            {
              "title": ${esc(title)},
              "description": ${esc(description)},
              "date": $dateJson,
              "time": $timeJson,
              "timezone": ${esc(timezone)},
              "priority": ${esc(priority.name.lowercase())},
              "recurrence": {
                "type": ${esc(recType)},
                "rule": ${recurrence.toRuleString()?.let(::esc) ?: "null"}
              },
              "source": ${esc(source)},
              "transcript": ${esc(transcript)},
              "confidence": {
                "overall": ${"%.2f".format(confidence.overall)},
                "date": ${"%.2f".format(confidence.date)},
                "time": ${"%.2f".format(confidence.time)},
                "priority": ${"%.2f".format(confidence.priority)},
                "title": ${"%.2f".format(confidence.title)}
              }
            }
        """.trimIndent()
    }
}

sealed interface AmbiguityPrompt {
    data class AmbiguousAmPm(
        val hour12: Int,
        val minute: Int,
        val amLabel: String = "${hour12}:${"%02d".format(minute)} AM",
        val pmLabel: String = "${hour12}:${"%02d".format(minute)} PM"
    ) : AmbiguityPrompt

    data class MissingTime(val date: LocalDate) : AmbiguityPrompt

    data object MissingSchedule : AmbiguityPrompt

    data class InvalidDate(val rawDateText: String) : AmbiguityPrompt
}

data class ReminderParseResult(
    val schema: ParsedReminderSchema,
    val ambiguity: AmbiguityPrompt? = null,
    val isHighConfidence: Boolean = false
)

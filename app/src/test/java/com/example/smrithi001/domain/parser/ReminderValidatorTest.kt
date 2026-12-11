package com.example.smrithi001.domain.parser

import com.example.smrithi001.domain.model.Recurrence
import com.example.smrithi001.domain.model.TaskPriority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderValidatorTest {

    private val ist = ZoneId.of("Asia/Kolkata")
    private val now = ZonedDateTime.of(2026, 12, 2, 13, 48, 0, 0, ist).toInstant().toEpochMilli()

    @Test
    fun `rejects past reminder timestamp`() {
        val schema = ParsedReminderSchema(
            title = "Call mom",
            description = "Call mom",
            date = LocalDate.of(2026, 12, 2),
            time = LocalTime.of(10, 0),
            timezone = "Asia/Kolkata",
            priority = TaskPriority.MEDIUM,
            recurrence = RecurrenceRule(),
            source = "text",
            transcript = "Call mom at 10 AM",
            confidence = ParserConfidence(0.9f, 0.9f, 0.9f, 0.9f, 0.9f),
            scheduledAtMillis = ZonedDateTime.of(2026, 12, 2, 10, 0, 0, 0, ist).toInstant().toEpochMilli()
        )
        val result = ReminderValidator.validate(schema, now)
        assertTrue(result is ValidationResult.Invalid)
        assertTrue((result as ValidationResult.Invalid).reasons.any { it.contains("past", ignoreCase = true) })
    }

    @Test
    fun `rejects missing title and invalid timezone`() {
        val schema = ParsedReminderSchema(
            title = "   ",
            description = "",
            date = LocalDate.of(2026, 12, 3),
            time = LocalTime.of(9, 0),
            timezone = "Invalid/Zone",
            priority = TaskPriority.HIGH,
            recurrence = RecurrenceRule(type = Recurrence.DAILY),
            source = "text",
            transcript = "",
            confidence = ParserConfidence(0.4f, 0.9f, 0.9f, 0.9f, 0.1f),
            scheduledAtMillis = null
        )
        val result = ReminderValidator.validate(schema, now)
        assertTrue(result is ValidationResult.Invalid)
        val reasons = (result as ValidationResult.Invalid).reasons
        assertTrue(reasons.any { it.contains("title", ignoreCase = true) })
        assertTrue(reasons.any { it.contains("timezone", ignoreCase = true) })
    }

    @Test
    fun `sanitizes control characters and accepts valid future reminder`() {
        val schema = ParsedReminderSchema(
            title = "Submit\u0000  report\u0007",
            description = "Submit\nreport",
            date = LocalDate.of(2026, 12, 3),
            time = LocalTime.of(9, 0),
            timezone = "Asia/Kolkata",
            priority = TaskPriority.URGENT,
            recurrence = RecurrenceRule(type = Recurrence.NONE),
            source = "voice",
            transcript = "Tomorrow at 9 AM\u0000 submit report",
            confidence = ParserConfidence(0.95f, 0.98f, 0.98f, 0.99f, 0.95f),
            scheduledAtMillis = ZonedDateTime.of(2026, 12, 3, 9, 0, 0, 0, ist).toInstant().toEpochMilli()
        )
        val result = ReminderValidator.validate(schema, now)
        assertTrue(result is ValidationResult.Valid)
        val valid = result as ValidationResult.Valid
        assertEquals("Submit report", valid.sanitizedTitle)
        assertEquals("Tomorrow at 9 AM submit report", valid.sanitizedTranscript)
    }
}

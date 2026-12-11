package com.example.smrithi001.core

import com.example.smrithi001.domain.model.Recurrence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class NaturalTimeParserTest {

    private val utc = ZoneId.of("UTC")
    private val now = ZonedDateTime.of(2026, 12, 2, 8, 0, 0, 0, utc).toInstant().toEpochMilli()

    @Test
    fun `parses relative minutes`() {
        val result = NaturalTimeParser.parse("Remind me in 30 minutes to check the server", now, utc)
        assertEquals(now + 30 * 60_000L, result.scheduledMillis)
        assertEquals(Recurrence.NONE, result.recurrence)
        assertTrue(result.cleanedTitle.contains("check the server", ignoreCase = true))
    }

    @Test
    fun `parses tomorrow with morning hour`() {
        val result = NaturalTimeParser.parse("Tomorrow at 9 AM remind me to submit my application", now, utc)
        val expected = ZonedDateTime.of(2026, 12, 3, 9, 0, 0, 0, utc).toInstant().toEpochMilli()
        assertEquals(expected, result.scheduledMillis)
        assertTrue(result.cleanedTitle.contains("submit my application", ignoreCase = true))
    }

    @Test
    fun `parses weekly recurrence`() {
        val result = NaturalTimeParser.parse("Every Monday at 10 AM remind me about the team meeting", now, utc)
        assertEquals(Recurrence.WEEKLY, result.recurrence)
        val scheduled = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(result.scheduledMillis), utc)
        assertEquals(10, scheduled.hour)
        assertEquals(0, scheduled.minute)
    }
}

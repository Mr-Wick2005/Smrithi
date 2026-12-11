package com.example.smrithi001.domain.parser

import com.example.smrithi001.domain.model.Recurrence
import com.example.smrithi001.domain.model.TaskPriority
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class IntelligentReminderParserTest {

    private val parser = IntelligentReminderParser()
    private val ist = ZoneId.of("Asia/Kolkata")
    // Wednesday, December 2, 2026 at 1:48 PM IST
    private val nowIst = ZonedDateTime.of(2026, 12, 2, 13, 48, 0, 0, ist).toInstant().toEpochMilli()

    @Test
    fun `parses tomorrow at 9 AM submit assignment`() = runBlocking {
        val res = parser.parse("Remind me tomorrow at 9 AM to submit my assignment.", "voice", nowIst, ist)
        assertNull(res.ambiguity)
        assertTrue(res.isHighConfidence)
        assertEquals(LocalDate.of(2026, 12, 3), res.schema.date)
        assertEquals(LocalTime.of(9, 0), res.schema.time)
        assertEquals("Asia/Kolkata", res.schema.timezone)
        assertTrue(res.schema.title.contains("submit my assignment", ignoreCase = true))
    }

    @Test
    fun `parses call mom at 7 PM today`() = runBlocking {
        val res = parser.parse("Call mom at 7 PM today.", "text", nowIst, ist)
        assertNull(res.ambiguity)
        assertEquals(LocalDate.of(2026, 12, 2), res.schema.date)
        assertEquals(LocalTime.of(19, 0), res.schema.time)
        assertEquals("Call mom", res.schema.title)
    }

    @Test
    fun `parses in 30 minutes to check the oven`() = runBlocking {
        val res = parser.parse("Remind me in 30 minutes to check the oven.", "voice", nowIst, ist)
        assertNull(res.ambiguity)
        assertEquals(nowIst + 30 * 60_000L, res.schema.scheduledAtMillis)
        assertEquals("Check the oven", res.schema.title)
    }

    @Test
    fun `parses every Monday at 8 AM about the meeting`() = runBlocking {
        val res = parser.parse("Every Monday at 8 AM remind me about the meeting.", "voice", nowIst, ist)
        assertNull(res.ambiguity)
        assertEquals(Recurrence.WEEKLY, res.schema.recurrence.type)
        assertEquals(listOf(DayOfWeek.MONDAY), res.schema.recurrence.daysOfWeek)
        assertEquals(LocalDate.of(2026, 12, 7), res.schema.date)
        assertEquals(LocalTime.of(8, 0), res.schema.time)
        assertTrue(res.schema.title.contains("meeting", ignoreCase = true))
    }

    @Test
    fun `parses tomorrow evening to study`() = runBlocking {
        val res = parser.parse("Tomorrow evening remind me to study.", "text", nowIst, ist)
        assertNull(res.ambiguity)
        assertEquals(LocalDate.of(2026, 12, 3), res.schema.date)
        assertEquals(LocalTime.of(18, 0), res.schema.time)
        assertEquals("Study", res.schema.title)
    }

    @Test
    fun `parses December 15 at 5 PM submit the project`() = runBlocking {
        val res = parser.parse("December 15 at 5 PM submit the project.", "text", nowIst, ist)
        assertNull(res.ambiguity)
        assertEquals(LocalDate.of(2026, 12, 15), res.schema.date)
        assertEquals(LocalTime.of(17, 0), res.schema.time)
        assertEquals("Submit the project", res.schema.title)
    }

    @Test
    fun `parses urgent priority tomorrow at 10 AM`() = runBlocking {
        val res = parser.parse("Urgent: submit the form tomorrow at 10 AM.", "text", nowIst, ist)
        assertNull(res.ambiguity)
        assertEquals(TaskPriority.URGENT, res.schema.priority)
        assertEquals(LocalDate.of(2026, 12, 3), res.schema.date)
        assertEquals(LocalTime.of(10, 0), res.schema.time)
        assertEquals("Submit the form", res.schema.title)
    }

    @Test
    fun `parses low priority next Friday`() = runBlocking {
        val res = parser.parse("Low priority, remind me next Friday to buy stationery.", "text", nowIst, ist)
        assertEquals(TaskPriority.LOW, res.schema.priority)
        // Dec 2, 2026 is Wednesday -> next Friday is Dec 4, 2026
        assertEquals(LocalDate.of(2026, 12, 4), res.schema.date)
        assertEquals("Buy stationery", res.schema.title)
        assertTrue(res.ambiguity is AmbiguityPrompt.MissingTime)
    }

    @Test
    fun `parses every weekday at 9 AM to check email`() = runBlocking {
        val res = parser.parse("Remind me every weekday at 9 AM to check email.", "text", nowIst, ist)
        assertNull(res.ambiguity)
        assertEquals(Recurrence.WEEKDAYS, res.schema.recurrence.type)
        assertEquals(LocalTime.of(9, 0), res.schema.time)
        assertEquals("Check email", res.schema.title)
    }

    @Test
    fun `parses in 2 hours`() = runBlocking {
        val res = parser.parse("Remind me in 2 hours.", "voice", nowIst, ist)
        assertEquals(nowIst + 2 * 3_600_000L, res.schema.scheduledAtMillis)
        assertEquals("", res.schema.title)
    }

    @Test
    fun `detects ambiguous AM PM for bare hour`() = runBlocking {
        val res = parser.parse("Remind me to call John at 8.", "text", nowIst, ist)
        assertTrue(res.ambiguity is AmbiguityPrompt.AmbiguousAmPm)
        val amb = res.ambiguity as AmbiguityPrompt.AmbiguousAmPm
        assertEquals(8, amb.hour12)
        assertEquals("Call John", res.schema.title)
    }

    @Test
    fun `detects missing time when only date is provided`() = runBlocking {
        val res = parser.parse("Buy milk tomorrow", "text", nowIst, ist)
        assertTrue(res.ambiguity is AmbiguityPrompt.MissingTime)
        assertEquals("Buy milk", res.schema.title)
        assertEquals(LocalDate.of(2026, 12, 3), res.schema.date)
    }

    @Test
    fun `detects missing schedule when no date or time is provided`() = runBlocking {
        val res = parser.parse("Remember to buy milk.", "text", nowIst, ist)
        assertTrue(res.ambiguity is AmbiguityPrompt.MissingSchedule)
        assertEquals("Buy milk", res.schema.title)
        assertNull(res.schema.scheduledAtMillis)
    }

    @Test
    fun `detects invalid date like February 30`() = runBlocking {
        val res = parser.parse("February 30 at 5 PM submit report", "text", nowIst, ist)
        assertTrue(res.ambiguity is AmbiguityPrompt.InvalidDate)
        assertNotNull(res.schema.invalidDateText)
    }

    @Test
    fun `parses multi-day recurrence and monthly day-of-month recurrence`() = runBlocking {
        val multi = parser.parse("Every Monday and Wednesday at 8 AM gym", "text", nowIst, ist)
        assertEquals(Recurrence.WEEKLY, multi.schema.recurrence.type)
        assertEquals(listOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), multi.schema.recurrence.daysOfWeek)

        val monthly = parser.parse("On the 15th of every month at 9 AM pay rent", "text", nowIst, ist)
        assertEquals(Recurrence.MONTHLY, monthly.schema.recurrence.type)
        assertEquals(15, monthly.schema.recurrence.dayOfMonth)
        assertEquals("MONTHLY;BYMONTHDAY=15", monthly.schema.recurrence.toRuleString())
    }

    @Test
    fun `respects device timezone across zones`() = runBlocking {
        val ny = ZoneId.of("America/New_York")
        val nowNy = ZonedDateTime.of(2026, 12, 2, 13, 48, 0, 0, ny).toInstant().toEpochMilli()
        val res = parser.parse("Tonight at 8 call dad", "text", nowNy, ny)
        assertNull(res.ambiguity)
        assertEquals("America/New_York", res.schema.timezone)
        assertEquals(LocalDate.of(2026, 12, 2), res.schema.date)
        assertEquals(LocalTime.of(20, 0), res.schema.time)
    }

    @Test
    fun `serializes strict JSON schema`() = runBlocking {
        val res = parser.parse("Tomorrow at 7 PM remind me to submit the database assignment, high priority.", "voice", nowIst, ist)
        val json = res.schema.toJsonString()
        assertTrue(json.contains("\"timezone\": \"Asia/Kolkata\""))
        assertTrue(json.contains("\"priority\": \"high\""))
        assertTrue(json.contains("\"date\": \"2026-12-03\""))
        assertTrue(json.contains("\"time\": \"19:00\""))
        assertTrue(json.contains("\"source\": \"voice\""))
    }

    @Test
    fun `parses in 1 minute and in one minute to study for DeltaX`() = runBlocking {
        val numeric = parser.parse("Remind me in 1 minute to study for DeltaX.", "voice", nowIst, ist)
        assertNull(numeric.ambiguity)
        assertEquals(nowIst + 60_000L, numeric.schema.scheduledAtMillis)
        assertEquals("Study for DeltaX", numeric.schema.title)

        val word = parser.parse("Remind me in one minute to study for DeltaX.", "voice", nowIst, ist)
        assertNull(word.ambiguity)
        assertEquals(nowIst + 60_000L, word.schema.scheduledAtMillis)
        assertEquals("Study for DeltaX", word.schema.title)
    }

    @Test
    fun `parses the next 1 minute voice phrasing from screenshot`() = runBlocking {
        val res = parser.parse(
            "The next 1 minute I would like to remind that I need to study for Delta x",
            "voice",
            nowIst,
            ist
        )
        assertNull(res.ambiguity)
        assertEquals(nowIst + 60_000L, res.schema.scheduledAtMillis)
        assertEquals("Study for Delta x", res.schema.title)
    }

    @Test
    fun `parses in 5 minutes and in five minutes to call Mom`() = runBlocking {
        val numeric = parser.parse("Remind me in 5 minutes to call Mom.", "voice", nowIst, ist)
        assertNull(numeric.ambiguity)
        assertEquals(nowIst + 5 * 60_000L, numeric.schema.scheduledAtMillis)
        assertEquals("Call Mom", numeric.schema.title)

        val word = parser.parse("Remind me in five minutes to call Mom.", "voice", nowIst, ist)
        assertNull(word.ambiguity)
        assertEquals(nowIst + 5 * 60_000L, word.schema.scheduledAtMillis)
        assertEquals("Call Mom", word.schema.title)
    }

    @Test
    fun `parses in 2 hours and in two hours to attend the meeting`() = runBlocking {
        val numeric = parser.parse("Remind me in 2 hours to attend the meeting.", "voice", nowIst, ist)
        assertNull(numeric.ambiguity)
        assertEquals(nowIst + 2 * 3_600_000L, numeric.schema.scheduledAtMillis)
        assertEquals("Attend the meeting", numeric.schema.title)

        val word = parser.parse("Remind me in two hours to attend the meeting.", "voice", nowIst, ist)
        assertNull(word.ambiguity)
        assertEquals(nowIst + 2 * 3_600_000L, word.schema.scheduledAtMillis)
        assertEquals("Attend the meeting", word.schema.title)
    }

    @Test
    fun `parses in 3 days and in a week`() = runBlocking {
        val days = parser.parse("Remind me in three days to renew passport.", "voice", nowIst, ist)
        assertNull(days.ambiguity)
        assertEquals(nowIst + 3 * 86_400_000L, days.schema.scheduledAtMillis)

        val week = parser.parse("Remind me in a week to check grades.", "voice", nowIst, ist)
        assertNull(week.ambiguity)
        assertEquals(nowIst + 7 * 86_400_000L, week.schema.scheduledAtMillis)
    }

    @Test
    fun `parses tomorrow at 8 AM to study`() = runBlocking {
        val res = parser.parse("Remind me tomorrow at 8 AM to study.", "voice", nowIst, ist)
        assertNull(res.ambiguity)
        assertEquals(LocalDate.of(2026, 12, 3), res.schema.date)
        assertEquals(LocalTime.of(8, 0), res.schema.time)
        assertEquals("Study", res.schema.title)
    }

    @Test
    fun `parses at 7 PM to call Mom as next future occurrence`() = runBlocking {
        val res = parser.parse("Remind me at 7 PM to call Mom.", "voice", nowIst, ist)
        assertNull(res.ambiguity)
        assertEquals(LocalDate.of(2026, 12, 2), res.schema.date)
        assertEquals(LocalTime.of(19, 0), res.schema.time)
        assertEquals("Call Mom", res.schema.title)
    }

    @Test
    fun `parses tomorrow evening to prepare`() = runBlocking {
        val res = parser.parse("Remind me tomorrow evening to prepare.", "voice", nowIst, ist)
        assertNull(res.ambiguity)
        assertEquals(LocalDate.of(2026, 12, 3), res.schema.date)
        assertEquals(LocalTime.of(18, 0), res.schema.time)
        assertEquals("Prepare", res.schema.title)
    }
}

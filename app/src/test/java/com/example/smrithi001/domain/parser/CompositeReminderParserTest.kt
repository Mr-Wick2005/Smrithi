package com.example.smrithi001.domain.parser

import com.example.smrithi001.data.remote.EdgeParseRequest
import com.example.smrithi001.data.remote.RemoteReminderParserService
import com.example.smrithi001.data.remote.SupabaseEdgeReminderParser
import com.example.smrithi001.domain.model.TaskPriority
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class CompositeReminderParserTest {

    private val ist = ZoneId.of("Asia/Kolkata")
    private val nowIst = ZonedDateTime.of(2026, 12, 2, 13, 48, 0, 0, ist).toInstant().toEpochMilli()

    @Test
    fun `unconfigured SupabaseEdgeReminderParser reports not configured`() {
        val edge = SupabaseEdgeReminderParser(
            supabaseUrl = "https://hhxpmyvcjrepyqlyxybd.supabase.co",
            publishableKey = "YOUR_SUPABASE_PUBLISHABLE_KEY"
        )
        assertFalse(edge.isConfigured())
    }

    @Test
    fun `EdgeParseRequest serializes expected payload`() {
        val req = EdgeParseRequest(
            text = "Tomorrow at 9 AM submit report",
            timezone = "Asia/Kolkata",
            currentDateTime = "2026-12-02T13:48:00+05:30"
        )
        val json = req.toJsonString()
        assertTrue(json.contains("\"text\":\"Tomorrow at 9 AM submit report\""))
        assertTrue(json.contains("\"timezone\":\"Asia/Kolkata\""))
        assertTrue(json.contains("\"currentDateTime\":\"2026-12-02T13:48:00+05:30\""))
    }

    @Test
    fun `falls back to local IntelligentReminderParser when remote is unconfigured or returns null`() = runBlocking {
        val stubRemote = object : RemoteReminderParserService {
            override fun isConfigured(): Boolean = false
            override suspend fun parseViaEdgeFunction(
                request: EdgeParseRequest,
                source: String,
                originalInput: String
            ): ReminderParseResult? = null
        }

        val composite = CompositeReminderParser(stubRemote)
        val res = composite.parse("Tomorrow at 9 AM remind me to submit assignment", "text", nowIst, ist)
        assertEquals(LocalDate.of(2026, 12, 3), res.schema.date)
        assertEquals(LocalTime.of(9, 0), res.schema.time)
        assertEquals("Submit assignment", res.schema.title)
    }

    @Test
    fun `uses remote result when configured and valid`() = runBlocking {
        val remote = object : RemoteReminderParserService {
            override fun isConfigured(): Boolean = true
            override suspend fun parseViaEdgeFunction(
                request: EdgeParseRequest,
                source: String,
                originalInput: String
            ): ReminderParseResult {
                val date = LocalDate.of(2026, 12, 3)
                val time = LocalTime.of(19, 0)
                return ReminderParseResult(
                    schema = ParsedReminderSchema(
                        title = "Submit database assignment",
                        description = "Submit database assignment",
                        date = date,
                        time = time,
                        timezone = "Asia/Kolkata",
                        priority = TaskPriority.HIGH,
                        recurrence = RecurrenceRule(),
                        source = source,
                        transcript = originalInput,
                        confidence = ParserConfidence(0.97f, 0.99f, 0.98f, 0.99f, 0.96f),
                        scheduledAtMillis = ZonedDateTime.of(date, time, ist).toInstant().toEpochMilli(),
                        hasExplicitDate = true,
                        hasExplicitTime = true
                    ),
                    ambiguity = null,
                    isHighConfidence = true
                )
            }
        }

        val composite = CompositeReminderParser(remote)
        val res = composite.parse("Tomorrow at 7 PM submit database assignment, high priority", "voice", nowIst, ist)
        assertEquals("Submit database assignment", res.schema.title)
        assertEquals(TaskPriority.HIGH, res.schema.priority)
        assertTrue(res.isHighConfidence)
    }

    @Test
    fun `deterministic local relative time overrides remote MissingSchedule ambiguity`() = runBlocking {
        val ambiguousRemote = object : RemoteReminderParserService {
            override fun isConfigured(): Boolean = true
            override suspend fun parseViaEdgeFunction(
                request: EdgeParseRequest,
                source: String,
                originalInput: String
            ): ReminderParseResult {
                return ReminderParseResult(
                    schema = ParsedReminderSchema(
                        title = "Study for DeltaX",
                        description = "Study for DeltaX",
                        date = null,
                        time = null,
                        timezone = "Asia/Kolkata",
                        priority = TaskPriority.MEDIUM,
                        recurrence = RecurrenceRule(),
                        source = source,
                        transcript = originalInput,
                        confidence = ParserConfidence(0.55f, 0.3f, 0.4f, 0.7f, 0.9f),
                        scheduledAtMillis = null,
                        hasExplicitDate = false,
                        hasExplicitTime = false
                    ),
                    ambiguity = AmbiguityPrompt.MissingSchedule,
                    isHighConfidence = false
                )
            }
        }

        val composite = CompositeReminderParser(ambiguousRemote)
        val res = composite.parse(
            "Remind me in one minute that I need to study for DeltaX.",
            "voice",
            nowIst,
            ist
        )
        assertEquals(null, res.ambiguity)
        assertEquals(nowIst + 60_000L, res.schema.scheduledAtMillis)
        assertEquals("Study for DeltaX", res.schema.title)
    }
}

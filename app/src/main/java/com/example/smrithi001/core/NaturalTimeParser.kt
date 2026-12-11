package com.example.smrithi001.core

import com.example.smrithi001.domain.extensibility.NaturalLanguageReminderParser
import com.example.smrithi001.domain.extensibility.ParsedTaskIntent
import com.example.smrithi001.domain.model.Recurrence
import com.example.smrithi001.domain.parser.IntelligentReminderParser
import kotlinx.coroutines.runBlocking
import java.time.ZoneId

data class ParsedReminderIntent(
    val cleanedTitle: String,
    val scheduledMillis: Long,
    val recurrence: Recurrence,
    val customIntervalDays: Int = 1
)

/**
 * Compatibility facade over [IntelligentReminderParser].
 */
object NaturalTimeParser : NaturalLanguageReminderParser {
    private val delegate = IntelligentReminderParser()

    override suspend fun parseUtterance(utterance: String, nowMillis: Long): ParsedTaskIntent =
        delegate.parseUtterance(utterance, nowMillis)

    fun parse(
        input: String,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ParsedReminderIntent {
        val result = runBlocking { delegate.parse(input, source = "text", nowMillis = nowMillis, zoneId = zoneId) }
        val schema = result.schema
        return ParsedReminderIntent(
            cleanedTitle = schema.title.ifBlank { input.trim() },
            scheduledMillis = schema.scheduledAtMillis ?: (nowMillis + 3_600_000L),
            recurrence = schema.recurrence.type,
            customIntervalDays = schema.recurrence.intervalDays
        )
    }
}

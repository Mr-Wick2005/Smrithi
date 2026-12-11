package com.example.smrithi001.domain.parser

import com.example.smrithi001.data.remote.EdgeParseRequest
import com.example.smrithi001.data.remote.RemoteReminderParserService
import com.example.smrithi001.domain.extensibility.ParsedTaskIntent
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Two-stage parser that prefers the Supabase Edge Function (backed by Gemini server-side)
 * when configured and reachable, and transparently falls back to the local deterministic
 * [IntelligentReminderParser] when offline or unconfigured.
 */
class CompositeReminderParser(
    private val remoteParser: RemoteReminderParserService,
    private val localFallback: ReminderParser = IntelligentReminderParser()
) : ReminderParser {

    override suspend fun parseUtterance(utterance: String, nowMillis: Long): ParsedTaskIntent {
        val result = parse(utterance, source = "voice", nowMillis = nowMillis, zoneId = ZoneId.systemDefault())
        val s = result.schema
        return ParsedTaskIntent(
            title = s.title,
            scheduledDateTimeMillis = s.scheduledAtMillis ?: (nowMillis + 3_600_000L),
            recurrence = s.recurrence.type,
            customIntervalDays = s.recurrence.intervalDays,
            priority = s.priority,
            reminderMode = s.reminderMode
        )
    }

    override suspend fun parse(
        input: String,
        source: String,
        nowMillis: Long,
        zoneId: ZoneId
    ): ReminderParseResult {
        val trimmed = input.trim()
        val localResult = localFallback.parse(trimmed, source, nowMillis, zoneId)
        val localHasDeterministicSchedule = localResult.ambiguity == null &&
            localResult.schema.hasExplicitDate &&
            localResult.schema.hasExplicitTime &&
            localResult.schema.scheduledAtMillis != null &&
            ReminderValidator.validate(localResult.schema, nowMillis) is ValidationResult.Valid

        if (trimmed.isNotEmpty() && remoteParser.isConfigured()) {
            val currentDateTimeIso = Instant.ofEpochMilli(nowMillis)
                .atZone(zoneId)
                .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

            val remoteResult = remoteParser.parseViaEdgeFunction(
                request = EdgeParseRequest(
                    text = trimmed,
                    timezone = zoneId.id,
                    currentDateTime = currentDateTimeIso
                ),
                source = source,
                originalInput = trimmed
            )

            if (remoteResult != null) {
                val remoteValid = remoteResult.ambiguity == null &&
                    ReminderValidator.validate(remoteResult.schema, nowMillis) is ValidationResult.Valid

                // Never let a remote ambiguity override a deterministic local temporal extraction
                if (remoteResult.ambiguity != null && localHasDeterministicSchedule) {
                    val mergedTitle = remoteResult.schema.title.trim().takeIf { it.isNotBlank() }
                        ?: localResult.schema.title
                    return localResult.copy(
                        schema = localResult.schema.copy(
                            title = mergedTitle,
                            description = remoteResult.schema.description.trim().ifBlank { mergedTitle }
                        )
                    )
                }

                if (remoteValid || (!localHasDeterministicSchedule && remoteResult.ambiguity != null)) {
                    return remoteResult
                }
            }
        }

        return localResult
    }
}

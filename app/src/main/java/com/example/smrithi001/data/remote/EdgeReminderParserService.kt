package com.example.smrithi001.data.remote

import com.example.smrithi001.domain.model.Recurrence
import com.example.smrithi001.domain.model.TaskPriority
import com.example.smrithi001.domain.parser.AmbiguityPrompt
import com.example.smrithi001.domain.parser.ParsedReminderSchema
import com.example.smrithi001.domain.parser.ParserConfidence
import com.example.smrithi001.domain.parser.RecurrenceRule
import com.example.smrithi001.domain.parser.ReminderParseResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

data class EdgeParseRequest(
    val text: String,
    val timezone: String,
    val currentDateTime: String
) {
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
        return """{"text":${esc(text)},"timezone":${esc(timezone)},"currentDateTime":${esc(currentDateTime)}}"""
    }
}

/**
 * Abstraction for calling a server-side Supabase Edge Function (which holds the Gemini API key)
 * so no LLM secrets ever exist in the Android client.
 */
interface RemoteReminderParserService {
    fun isConfigured(): Boolean
    suspend fun parseViaEdgeFunction(
        request: EdgeParseRequest,
        source: String,
        originalInput: String
    ): ReminderParseResult?
}

class SupabaseEdgeReminderParser(
    private val supabaseUrl: String,
    private val publishableKey: String,
    private val functionName: String = "parse-reminder"
) : RemoteReminderParserService {

    override fun isConfigured(): Boolean =
        supabaseUrl.isNotBlank() &&
            !supabaseUrl.startsWith("YOUR_") &&
            publishableKey.isNotBlank() &&
            !publishableKey.startsWith("YOUR_")

    override suspend fun parseViaEdgeFunction(
        request: EdgeParseRequest,
        source: String,
        originalInput: String
    ): ReminderParseResult? {
        if (!isConfigured()) return null

        return withContext(Dispatchers.IO) {
            runCatching {
                val baseUrl = supabaseUrl.trimEnd('/')
                val endpoint = URL("$baseUrl/functions/v1/$functionName")
                val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 3_000
                    readTimeout = 5_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("apikey", publishableKey)
                    setRequestProperty("Authorization", "Bearer $publishableKey")
                }

                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(request.toJsonString())
                    writer.flush()
                }

                val code = conn.responseCode
                if (code !in 200..299) {
                    conn.disconnect()
                    return@runCatching null
                }

                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                conn.disconnect()
                parseStrictEdgeResponse(body, source, originalInput)
            }.getOrNull()
        }
    }

    internal fun parseStrictEdgeResponse(
        jsonBody: String,
        source: String,
        originalInput: String
    ): ReminderParseResult? {
        val root = JSONObject(jsonBody)
        val status = root.optString("status", "ok")
        val title = root.optString("title", "").trim()
        val description = root.optString("description", title).trim()
        val dateStr = root.optString("date", "").trim().takeIf { it.isNotEmpty() && it != "null" }
        val timeStr = root.optString("time", "").trim().takeIf { it.isNotEmpty() && it != "null" }
        val tzStr = root.optString("timezone", ZoneId.systemDefault().id).trim()

        val date = dateStr?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val time = timeStr?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
        val zoneId = runCatching { ZoneId.of(tzStr) }.getOrElse { ZoneId.systemDefault() }

        if (status == "ambiguous") {
            val reason = root.optString("reason", "")
            val optionsArray = root.optJSONArray("options")
            val firstOptionTime = optionsArray?.optString(0)?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
            val ambiguity = when (reason) {
                "AmbiguousAmPm" -> {
                    val h24 = firstOptionTime?.hour ?: 8
                    val min = firstOptionTime?.minute ?: 0
                    val h12 = if (h24 == 0) 12 else if (h24 > 12) h24 - 12 else h24
                    AmbiguityPrompt.AmbiguousAmPm(hour12 = h12, minute = min)
                }
                "MissingTime" -> if (date != null) AmbiguityPrompt.MissingTime(date) else AmbiguityPrompt.MissingSchedule
                else -> AmbiguityPrompt.MissingSchedule
            }
            val schema = ParsedReminderSchema(
                title = title,
                description = description.ifBlank { title },
                date = date,
                time = time,
                timezone = zoneId.id,
                priority = TaskPriority.MEDIUM,
                recurrence = RecurrenceRule(),
                source = source,
                transcript = originalInput,
                confidence = ParserConfidence(0.55f, if (date != null) 0.9f else 0.3f, 0.4f, 0.7f, 0.9f),
                scheduledAtMillis = null,
                hasExplicitDate = date != null,
                hasExplicitTime = false
            )
            return ReminderParseResult(schema = schema, ambiguity = ambiguity, isHighConfidence = false)
        }

        val priority = when (root.optString("priority", "medium").lowercase()) {
            "urgent", "critical" -> TaskPriority.URGENT
            "high" -> TaskPriority.HIGH
            "low" -> TaskPriority.LOW
            else -> TaskPriority.MEDIUM
        }

        val recObj = root.optJSONObject("recurrence")
        val recType = when (recObj?.optString("type", "none")?.lowercase()) {
            "daily" -> Recurrence.DAILY
            "weekdays" -> Recurrence.WEEKDAYS
            "weekly" -> Recurrence.WEEKLY
            "monthly" -> Recurrence.MONTHLY
            "custom" -> Recurrence.CUSTOM
            else -> Recurrence.NONE
        }
        val intervalDays = recObj?.optInt("intervalDays", 1)?.coerceAtLeast(1) ?: 1
        val recurrence = RecurrenceRule(type = recType, intervalDays = intervalDays)

        val confObj = root.optJSONObject("confidence")
        val confidence = ParserConfidence(
            overall = confObj?.optDouble("overall", 0.9)?.toFloat() ?: 0.9f,
            date = confObj?.optDouble("date", if (date != null) 0.95 else 0.3)?.toFloat() ?: 0.9f,
            time = confObj?.optDouble("time", if (time != null) 0.95 else 0.3)?.toFloat() ?: 0.9f,
            priority = confObj?.optDouble("priority", 0.9)?.toFloat() ?: 0.9f,
            title = confObj?.optDouble("title", if (title.isNotBlank()) 0.95 else 0.3)?.toFloat() ?: 0.9f
        )

        val scheduledAtMillis = if (date != null && time != null) {
            ZonedDateTime.of(date, time, zoneId).toInstant().toEpochMilli()
        } else {
            null
        }

        val ambiguity = when {
            date == null && time == null -> AmbiguityPrompt.MissingSchedule
            date != null && time == null -> AmbiguityPrompt.MissingTime(date)
            else -> null
        }

        val schema = ParsedReminderSchema(
            title = title,
            description = description,
            date = date,
            time = time,
            timezone = zoneId.id,
            priority = priority,
            recurrence = recurrence,
            source = source,
            transcript = originalInput,
            confidence = confidence,
            scheduledAtMillis = scheduledAtMillis,
            hasExplicitDate = date != null,
            hasExplicitTime = time != null
        )

        val isHighConfidence = ambiguity == null && title.isNotBlank() && scheduledAtMillis != null && confidence.overall >= 0.85f
        return ReminderParseResult(schema = schema, ambiguity = ambiguity, isHighConfidence = isHighConfidence)
    }
}

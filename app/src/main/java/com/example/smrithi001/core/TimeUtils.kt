package com.example.smrithi001.core

import com.example.smrithi001.domain.model.Recurrence
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimeUtils {
    private val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.getDefault())
    private val shortDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
    private val fullDateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d · hh:mm a", Locale.getDefault())

    fun getNextOccurrence(
        currentMillis: Long,
        zoneId: ZoneId,
        recurrence: Recurrence,
        customIntervalDays: Int = 1
    ): Long? {
        if (recurrence == Recurrence.NONE) return null

        val currentZoned = Instant.ofEpochMilli(currentMillis).atZone(zoneId)
        val nextZoned = when (recurrence) {
            Recurrence.DAILY -> currentZoned.plusDays(1)
            Recurrence.WEEKDAYS -> {
                var candidate = currentZoned.plusDays(1)
                while (candidate.dayOfWeek == DayOfWeek.SATURDAY || candidate.dayOfWeek == DayOfWeek.SUNDAY) {
                    candidate = candidate.plusDays(1)
                }
                candidate
            }
            Recurrence.WEEKLY -> currentZoned.plusWeeks(1)
            Recurrence.MONTHLY -> currentZoned.plusMonths(1)
            Recurrence.CUSTOM -> currentZoned.plusDays(customIntervalDays.coerceAtLeast(1).toLong())
            Recurrence.NONE -> return null
        }
        return nextZoned.toInstant().toEpochMilli()
    }

    /**
     * Advances a recurring reminder's timestamp until it is strictly in the future relative to [nowMillis].
     */
    fun nextFutureOccurrence(
        currentMillis: Long,
        zoneId: ZoneId,
        recurrence: Recurrence,
        customIntervalDays: Int = 1,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        if (recurrence == Recurrence.NONE) return null
        var candidate = currentMillis
        var guard = 0
        while (candidate <= nowMillis && guard < 10_000) {
            candidate = getNextOccurrence(candidate, zoneId, recurrence, customIntervalDays) ?: return null
            guard++
        }
        return candidate
    }

    fun greetingForHour(hour: Int = ZonedDateTime.now().hour): String = when (hour) {
        in 4..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Good night"
    }

    fun formatTime(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zoneId).format(timeFormatter)

    fun formatShortDate(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zoneId).format(shortDateFormatter)

    fun formatFullDateTime(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zoneId).format(fullDateTimeFormatter)

    fun formatRelativeDay(millis: Long, zoneId: ZoneId = ZoneId.systemDefault(), nowMillis: Long = System.currentTimeMillis()): String {
        val targetDate = Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        return when (targetDate) {
            today -> "Today"
            today.plusDays(1) -> "Tomorrow"
            today.minusDays(1) -> "Yesterday"
            else -> targetDate.format(shortDateFormatter)
        }
    }

    fun isSameLocalDate(millis: Long, date: LocalDate, zoneId: ZoneId = ZoneId.systemDefault()): Boolean =
        Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate() == date

    fun formatCountdown(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diff = targetMillis - nowMillis
        val absMinutes = kotlin.math.abs(diff) / 60_000L
        val days = absMinutes / (60 * 24)
        val hours = (absMinutes % (60 * 24)) / 60
        val mins = absMinutes % 60

        val label = buildString {
            if (days > 0) append("${days}d ")
            if (hours > 0) append("${hours}h ")
            append("${mins}m")
        }.trim()

        return if (diff >= 0) "in $label" else "$label overdue"
    }
}

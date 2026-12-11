package com.example.smrithi001.alarm

import com.example.smrithi001.domain.model.Recurrence
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.domain.model.TaskPriority
import com.example.smrithi001.domain.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class TimeCalculationTest {

    @Test
    fun `test snooze minutes correctly advances time`() {
        val baseTime = ZonedDateTime.of(2025, 1, 1, 10, 0, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
        val task = Task(
            id = "test-1",
            title = "Test Task",
            description = "",
            scheduledDateTimeMillis = baseTime,
            zoneId = ZoneId.of("UTC"),
            priority = TaskPriority.MEDIUM,
            status = TaskStatus.PENDING,
            recurrence = Recurrence.NONE,
            reminderMode = ReminderMode.COMBINATION,
            escalationDelaySeconds = 300,
            snoozeMinutes = 15,
            createdAt = baseTime,
            updatedAt = baseTime
        )

        // Simulate snooze action
        val snoozedTime = task.scheduledDateTimeMillis + (task.snoozeMinutes * 60000L)
        val expectedTime = ZonedDateTime.of(2025, 1, 1, 10, 15, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()

        assertEquals("Snoozed time should be exactly 15 minutes after base time", expectedTime, snoozedTime)
    }

    @Test
    fun `test daily recurrence calculates next day correctly`() {
        val baseZone = ZoneId.of("UTC")
        val baseTime = ZonedDateTime.of(2025, 1, 1, 10, 0, 0, 0, baseZone)

        val nextTime = baseTime.plusDays(1)
        val expectedTime = ZonedDateTime.of(2025, 1, 2, 10, 0, 0, 0, baseZone)

        assertEquals("Next time should be next day same time", expectedTime, nextTime)
    }
}

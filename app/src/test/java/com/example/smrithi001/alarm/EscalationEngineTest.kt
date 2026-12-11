package com.example.smrithi001.alarm

import com.example.smrithi001.domain.model.Recurrence
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.domain.model.TaskPriority
import com.example.smrithi001.domain.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class EscalationEngineTest {

    private fun sampleTask(
        status: TaskStatus = TaskStatus.PENDING,
        priority: TaskPriority = TaskPriority.MEDIUM,
        reminderMode: ReminderMode = ReminderMode.COMBINATION,
        callAttention: Boolean = false,
        escalationDelaySeconds: Long = 30L,
        lastTriggeredAt: Long? = null
    ) = Task(
        id = "task-1",
        title = "Submit project report",
        description = "",
        scheduledDateTimeMillis = 1_700_000_000_000L,
        zoneId = ZoneId.of("UTC"),
        priority = priority,
        status = status,
        recurrence = Recurrence.NONE,
        reminderMode = reminderMode,
        escalationDelaySeconds = escalationDelaySeconds,
        snoozeMinutes = 10,
        audioUri = null,
        transcript = null,
        callAttention = callAttention,
        lastTriggeredAt = lastTriggeredAt,
        createdAt = 1_699_999_000_000L,
        updatedAt = 1_699_999_000_000L
    )

    @Test
    fun `suppresses duplicate level 0 trigger within debounce window`() {
        val now = 1_700_000_010_000L
        val task = sampleTask(lastTriggeredAt = now - 1_500L)
        assertTrue(EscalationEngine.isDuplicateTrigger(task, escalationLevel = 0, nowMillis = now))
        assertFalse(EscalationEngine.isDuplicateTrigger(task, escalationLevel = 1, nowMillis = now))
    }

    @Test
    fun `allows level 0 trigger after debounce window`() {
        val now = 1_700_000_010_000L
        val task = sampleTask(lastTriggeredAt = now - 5_000L)
        assertFalse(EscalationEngine.isDuplicateTrigger(task, escalationLevel = 0, nowMillis = now))
    }

    @Test
    fun `schedules next escalation using configured delay`() {
        val now = 1_700_000_000_000L
        val task = sampleTask(escalationDelaySeconds = 30L)
        val next = EscalationEngine.nextEscalationTimeMillis(task, currentLevel = 0, nowMillis = now)
        assertEquals(now + 30_000L, next)
    }

    @Test
    fun `stops escalating at max level or when delay is zero`() {
        val now = 1_700_000_000_000L
        val maxTask = sampleTask(escalationDelaySeconds = 30L)
        assertNull(EscalationEngine.nextEscalationTimeMillis(maxTask, currentLevel = EscalationEngine.MAX_ESCALATION_LEVEL, nowMillis = now))

        val disabledTask = sampleTask(escalationDelaySeconds = 0L)
        assertNull(EscalationEngine.nextEscalationTimeMillis(disabledTask, currentLevel = 0, nowMillis = now))
    }

    @Test
    fun `silent notification without call attention does not escalate`() {
        val silent = sampleTask(reminderMode = ReminderMode.SILENT_NOTIFICATION, callAttention = false)
        assertEquals(0, EscalationEngine.maxLevelFor(silent))
        assertFalse(EscalationEngine.shouldUseCallExperience(silent, escalationLevel = 0))
    }

    @Test
    fun `escalated or high priority reminder uses call experience`() {
        val urgent = sampleTask(priority = TaskPriority.URGENT)
        assertTrue(EscalationEngine.shouldUseCallExperience(urgent, escalationLevel = 0))

        val normal = sampleTask(priority = TaskPriority.MEDIUM, reminderMode = ReminderMode.TTS)
        assertFalse(EscalationEngine.shouldUseCallExperience(normal, escalationLevel = 0))
        assertTrue(EscalationEngine.shouldUseCallExperience(normal, escalationLevel = 1))
        assertNotNull(EscalationEngine.vibrationPatternForLevel(2))
    }
}

package com.example.smrithi001.domain.service

import com.example.smrithi001.alarm.ReminderScheduler
import com.example.smrithi001.data.sync.ReminderSyncService
import com.example.smrithi001.domain.model.AccentOption
import com.example.smrithi001.domain.model.AppSettings
import com.example.smrithi001.domain.model.Recurrence
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.domain.model.TaskPriority
import com.example.smrithi001.domain.model.TextScaleOption
import com.example.smrithi001.domain.model.ThemeMode
import com.example.smrithi001.domain.parser.IntelligentReminderParser
import com.example.smrithi001.domain.parser.RecurrenceRule
import com.example.smrithi001.domain.repository.SettingsRepository
import com.example.smrithi001.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class ReminderCreatorTest {

    @Test
    fun `parsed voice reminder creates task, schedules alarm, and enqueues sync`() = runBlocking {
        val taskRepo = FakeTaskRepository()
        val settingsRepo = FakeSettingsRepository()
        val scheduler = FakeReminderScheduler()
        val syncService = FakeReminderSyncService()
        val creator = ReminderCreator(taskRepo, settingsRepo, scheduler, syncService)

        val zone = ZoneId.systemDefault()
        val nowMillis = System.currentTimeMillis()

        val parser = IntelligentReminderParser()
        val parsed = parser.parse(
            input = "Remind me tomorrow at 8 AM to submit my assignment",
            source = "voice",
            nowMillis = nowMillis,
            zoneId = zone
        )

        val schema = parsed.schema
        val result = creator.createReminder(
            title = schema.title,
            description = schema.description,
            transcript = schema.transcript,
            scheduledMillis = schema.scheduledAtMillis ?: error("Expected scheduledAtMillis"),
            priority = schema.priority,
            recurrence = schema.recurrence,
            reminderMode = ReminderMode.ORIGINAL_VOICE,
            callAttention = false,
            audioPath = null,
            sourceType = schema.source,
            confidence = schema.confidence.overall
        )

        assertTrue(result is CreateReminderResult.Success)
        val created = (result as CreateReminderResult.Success).task
        assertEquals("Submit my assignment", created.title)
        assertEquals("voice", created.sourceType)
        assertEquals(1, taskRepo.inserted.size)
        assertEquals(1, scheduler.scheduled.size)
        assertEquals(1, syncService.enqueued.size)
        assertEquals(created.id, scheduler.scheduled.first().id)
    }

    @Test
    fun `past timestamp is rejected by ReminderValidator`() = runBlocking {
        val taskRepo = FakeTaskRepository()
        val settingsRepo = FakeSettingsRepository()
        val scheduler = FakeReminderScheduler()
        val syncService = FakeReminderSyncService()
        val creator = ReminderCreator(taskRepo, settingsRepo, scheduler, syncService)

        val pastMillis = System.currentTimeMillis() - 3_600_000L

        val result = creator.createReminder(
            title = "Past task",
            description = "Past task",
            transcript = "Past task",
            scheduledMillis = pastMillis,
            priority = TaskPriority.MEDIUM,
            recurrence = RecurrenceRule(type = Recurrence.NONE),
            reminderMode = ReminderMode.TTS,
            callAttention = false,
            audioPath = null,
            sourceType = "voice",
            confidence = 0.9f
        )

        assertTrue(result is CreateReminderResult.Invalid)
        assertTrue(taskRepo.inserted.isEmpty())
        assertTrue(scheduler.scheduled.isEmpty())
        assertTrue(syncService.enqueued.isEmpty())
    }

    @Test
    fun `blank title is rejected by ReminderValidator`() = runBlocking {
        val taskRepo = FakeTaskRepository()
        val settingsRepo = FakeSettingsRepository()
        val scheduler = FakeReminderScheduler()
        val syncService = FakeReminderSyncService()
        val creator = ReminderCreator(taskRepo, settingsRepo, scheduler, syncService)

        val result = creator.createReminder(
            title = "   ",
            description = "",
            transcript = "",
            scheduledMillis = System.currentTimeMillis() + 3_600_000L,
            priority = TaskPriority.MEDIUM,
            recurrence = RecurrenceRule(type = Recurrence.NONE),
            reminderMode = ReminderMode.TTS,
            callAttention = false,
            audioPath = null,
            sourceType = "voice",
            confidence = 0.9f
        )

        assertTrue(result is CreateReminderResult.Invalid)
        assertTrue(taskRepo.inserted.isEmpty())
    }

    private class FakeTaskRepository : TaskRepository {
        val inserted = mutableListOf<Task>()
        private val flow = MutableStateFlow<List<Task>>(emptyList())

        override fun getAllTasks(): Flow<List<Task>> = flow
        override fun getPendingTasks(): Flow<List<Task>> = flow.map { it }
        override fun searchTasks(query: String): Flow<List<Task>> = flow.map { it }
        override suspend fun getTaskById(id: String): Task? = inserted.firstOrNull { it.id == id }
        override suspend fun insertTask(task: Task) {
            inserted += task
            flow.value = inserted.toList()
        }
        override suspend fun updateTask(task: Task) = Unit
        override suspend fun deleteTask(task: Task) = Unit
        override suspend fun clearAudioReference(taskId: String) = Unit
    }

    private class FakeSettingsRepository : SettingsRepository {
        override val settings: Flow<AppSettings> = MutableStateFlow(AppSettings(onboardingCompleted = true))
        override suspend fun setThemeMode(mode: ThemeMode) = Unit
        override suspend fun setAccentOption(option: AccentOption) = Unit
        override suspend fun setTextScaleOption(option: TextScaleOption) = Unit
        override suspend fun setUserName(name: String) = Unit
        override suspend fun setAppLockEnabled(enabled: Boolean) = Unit
        override suspend fun setBiometricLockEnabled(enabled: Boolean) = Unit
        override suspend fun setAutoLockMinutes(minutes: Int) = Unit
        override suspend fun setPhotosPermissionEnabled(enabled: Boolean) = Unit
        override suspend fun setMicPermissionEnabled(enabled: Boolean) = Unit
        override suspend fun setLocationPermissionEnabled(enabled: Boolean) = Unit
        override suspend fun setDefaultMood(mood: String) = Unit
        override suspend fun setDefaultTags(tags: String) = Unit
        override suspend fun setMemoryReminderTime(time: String) = Unit
        override suspend fun setDeviceBackupEnabled(enabled: Boolean) = Unit
        override suspend fun setIcloudBackupEnabled(enabled: Boolean) = Unit
        override suspend fun setLastBackupLabel(label: String) = Unit
        override suspend fun setDefaultReminderMode(mode: ReminderMode) = Unit
        override suspend fun setDefaultSnoozeMinutes(minutes: Int) = Unit
        override suspend fun setDefaultEscalationDelaySeconds(seconds: Long) = Unit
        override suspend fun setVibrationEnabled(enabled: Boolean) = Unit
        override suspend fun setSoundEnabled(enabled: Boolean) = Unit
        override suspend fun setTtsEnabled(enabled: Boolean) = Unit
        override suspend fun setTtsSpeechRate(rate: Float) = Unit
        override suspend fun setTtsVoiceName(name: String?) = Unit
        override suspend fun setOnboardingCompleted(completed: Boolean) = Unit
    }

    private class FakeReminderScheduler : ReminderScheduler {
        val scheduled = mutableListOf<Task>()
        override fun schedule(task: Task) { scheduled += task }
        override fun scheduleEscalation(task: Task, escalationLevel: Int, triggerTimeMillis: Long) = Unit
        override fun cancel(taskId: String) = Unit
        override fun reschedule(task: Task) = Unit
        override suspend fun restore() = Unit
        override suspend fun restoreAfterBoot() = Unit
        override fun canScheduleExactAlarms(): Boolean = true
    }

    private class FakeReminderSyncService : ReminderSyncService {
        val enqueued = mutableListOf<Task>()
        override fun isConfigured(): Boolean = false
        override suspend fun enqueueSync(task: Task) { enqueued += task }
        override suspend fun syncPendingTasks() = Unit
    }
}

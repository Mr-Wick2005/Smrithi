package com.example.smrithi001.domain.service

import com.example.smrithi001.alarm.ReminderScheduler
import com.example.smrithi001.data.sync.ReminderSyncService
import com.example.smrithi001.domain.model.AppSettings
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.domain.model.TaskPriority
import com.example.smrithi001.domain.model.TaskStatus
import com.example.smrithi001.domain.parser.ParsedReminderSchema
import com.example.smrithi001.domain.parser.ParserConfidence
import com.example.smrithi001.domain.parser.RecurrenceRule
import com.example.smrithi001.domain.parser.ReminderValidator
import com.example.smrithi001.domain.parser.ValidationResult
import com.example.smrithi001.domain.repository.SettingsRepository
import com.example.smrithi001.domain.repository.TaskRepository
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

sealed interface CreateReminderResult {
    data class Success(val task: Task) : CreateReminderResult
    data class Invalid(val reason: String) : CreateReminderResult
}

/**
 * Shared application service for validating, persisting, scheduling, and syncing a reminder.
 * Reused by both normal Capture and Quick Capture so no business logic is duplicated.
 */
class ReminderCreator(
    private val taskRepository: TaskRepository,
    private val settingsRepository: SettingsRepository,
    private val reminderScheduler: ReminderScheduler,
    private val reminderSyncService: ReminderSyncService
) {
    suspend fun createReminder(
        title: String,
        description: String,
        transcript: String,
        scheduledMillis: Long,
        priority: TaskPriority,
        recurrence: RecurrenceRule,
        reminderMode: ReminderMode? = null,
        callAttention: Boolean = false,
        audioPath: String? = null,
        sourceType: String = "voice",
        confidence: Float? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): CreateReminderResult {
        val settings: AppSettings = settingsRepository.settings.first()
        val resolvedMode = reminderMode ?: settings.defaultReminderMode
        val zone = ZoneId.systemDefault()
        val zdt = Instant.ofEpochMilli(scheduledMillis).atZone(zone)

        val schema = ParsedReminderSchema(
            title = title,
            description = description,
            date = zdt.toLocalDate(),
            time = zdt.toLocalTime(),
            timezone = zone.id,
            priority = priority,
            recurrence = recurrence,
            reminderMode = resolvedMode,
            source = sourceType,
            transcript = transcript,
            confidence = ParserConfidence(
                overall = confidence ?: 1f,
                date = 1f,
                time = 1f,
                priority = 1f,
                title = 1f
            ),
            scheduledAtMillis = scheduledMillis
        )

        return when (val validation = ReminderValidator.validate(schema, nowMillis = nowMillis)) {
            is ValidationResult.Invalid -> CreateReminderResult.Invalid(validation.primaryReason)
            is ValidationResult.Valid -> {
                val effectiveMode = if (audioPath != null && resolvedMode == ReminderMode.SILENT_NOTIFICATION) {
                    ReminderMode.ORIGINAL_VOICE
                } else {
                    resolvedMode
                }
                val task = Task(
                    id = UUID.randomUUID().toString(),
                    title = validation.sanitizedTitle,
                    description = validation.sanitizedDescription,
                    scheduledDateTimeMillis = validation.scheduledAtMillis,
                    zoneId = validation.zoneId,
                    priority = validation.priority,
                    status = TaskStatus.PENDING,
                    recurrence = validation.recurrence.type,
                    customIntervalDays = validation.recurrence.intervalDays,
                    reminderMode = effectiveMode,
                    escalationDelaySeconds = settings.defaultEscalationDelaySeconds,
                    snoozeMinutes = settings.defaultSnoozeMinutes,
                    audioUri = audioPath,
                    transcript = validation.sanitizedTranscript,
                    sourceType = sourceType,
                    parserConfidence = confidence,
                    recurrenceRule = validation.recurrence.toRuleString(),
                    syncStatus = "PENDING_SYNC",
                    callAttention = callAttention ||
                        validation.priority == TaskPriority.HIGH ||
                        validation.priority == TaskPriority.URGENT,
                    createdAt = nowMillis,
                    updatedAt = nowMillis
                )
                taskRepository.insertTask(task)
                reminderScheduler.schedule(task)
                reminderSyncService.enqueueSync(task)
                CreateReminderResult.Success(task)
            }
        }
    }
}

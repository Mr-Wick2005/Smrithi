package com.example.smrithi001.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.smrithi001.domain.model.Recurrence
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.domain.model.TaskPriority
import com.example.smrithi001.domain.model.TaskStatus
import java.time.ZoneId

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val scheduledDateTimeMillis: Long,
    val zoneId: String,
    val priority: TaskPriority,
    val status: TaskStatus,
    val recurrence: Recurrence,
    val customIntervalDays: Int = 1,
    val reminderMode: ReminderMode,
    val escalationDelaySeconds: Long,
    val snoozeMinutes: Int,
    val audioUri: String? = null,
    val transcript: String? = null,
    val sourceType: String = "text",
    val parserConfidence: Float? = null,
    val recurrenceRule: String? = null,
    val syncStatus: String = "PENDING_SYNC",
    val callAttention: Boolean = false,
    val lastTriggeredAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val completedAt: Long? = null,
    val cancelledAt: Long? = null
)

fun TaskEntity.toDomain() = Task(
    id = id,
    title = title,
    description = description,
    scheduledDateTimeMillis = scheduledDateTimeMillis,
    zoneId = ZoneId.of(zoneId),
    priority = priority,
    status = status,
    recurrence = recurrence,
    customIntervalDays = customIntervalDays,
    reminderMode = reminderMode,
    escalationDelaySeconds = escalationDelaySeconds,
    snoozeMinutes = snoozeMinutes,
    audioUri = audioUri,
    transcript = transcript,
    sourceType = sourceType,
    parserConfidence = parserConfidence,
    recurrenceRule = recurrenceRule,
    syncStatus = syncStatus,
    callAttention = callAttention,
    lastTriggeredAt = lastTriggeredAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
    completedAt = completedAt,
    cancelledAt = cancelledAt
)

fun Task.toEntity() = TaskEntity(
    id = id,
    title = title,
    description = description,
    scheduledDateTimeMillis = scheduledDateTimeMillis,
    zoneId = zoneId.id,
    priority = priority,
    status = status,
    recurrence = recurrence,
    customIntervalDays = customIntervalDays,
    reminderMode = reminderMode,
    escalationDelaySeconds = escalationDelaySeconds,
    snoozeMinutes = snoozeMinutes,
    audioUri = audioUri,
    transcript = transcript,
    sourceType = sourceType,
    parserConfidence = parserConfidence,
    recurrenceRule = recurrenceRule,
    syncStatus = syncStatus,
    callAttention = callAttention,
    lastTriggeredAt = lastTriggeredAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
    completedAt = completedAt,
    cancelledAt = cancelledAt
)

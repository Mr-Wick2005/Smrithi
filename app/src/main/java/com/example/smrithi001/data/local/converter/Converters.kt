package com.example.smrithi001.data.local.converter

import androidx.room.TypeConverter
import com.example.smrithi001.domain.model.Recurrence
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.TaskPriority
import com.example.smrithi001.domain.model.TaskStatus

class Converters {
    @TypeConverter
    fun fromPriority(value: TaskPriority) = value.name

    @TypeConverter
    fun toPriority(value: String) = runCatching { TaskPriority.valueOf(value) }.getOrDefault(TaskPriority.MEDIUM)

    @TypeConverter
    fun fromStatus(value: TaskStatus) = value.name

    @TypeConverter
    fun toStatus(value: String) = runCatching { TaskStatus.valueOf(value) }.getOrDefault(TaskStatus.PENDING)

    @TypeConverter
    fun fromRecurrence(value: Recurrence) = value.name

    @TypeConverter
    fun toRecurrence(value: String) = runCatching { Recurrence.valueOf(value) }.getOrDefault(Recurrence.NONE)

    @TypeConverter
    fun fromReminderMode(value: ReminderMode) = value.name

    @TypeConverter
    fun toReminderMode(value: String): ReminderMode = when (value) {
        "NOTIFICATION" -> ReminderMode.SILENT_NOTIFICATION
        "ALARM_FULLSCREEN" -> ReminderMode.COMBINATION
        else -> runCatching { ReminderMode.valueOf(value) }.getOrDefault(ReminderMode.COMBINATION)
    }
}

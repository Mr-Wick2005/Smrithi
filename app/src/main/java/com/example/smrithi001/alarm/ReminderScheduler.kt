package com.example.smrithi001.alarm

import com.example.smrithi001.domain.model.Task

interface ReminderScheduler {
    fun schedule(task: Task)
    fun scheduleEscalation(task: Task, escalationLevel: Int, triggerTimeMillis: Long)
    fun cancel(taskId: String)
    fun reschedule(task: Task)
    suspend fun restore()
    suspend fun restoreAfterBoot()
    suspend fun rescheduleAll() = restore()
    fun canScheduleExactAlarms(): Boolean
}

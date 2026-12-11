package com.example.smrithi001.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.smrithi001.core.TimeUtils
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.domain.model.TaskPriority
import com.example.smrithi001.domain.model.TaskStatus
import com.example.smrithi001.domain.repository.TaskRepository
import kotlinx.coroutines.flow.first

class AndroidAlarmScheduler(
    private val context: Context,
    private val taskRepository: TaskRepository
) : ReminderScheduler {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    override fun canScheduleExactAlarms(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

    override fun schedule(task: Task) {
        if (!task.isActiveReminder) return
        cancelEscalation(task.id)

        val pendingIntent = buildPendingIntent(
            taskId = task.id,
            escalationLevel = 0,
            requestCode = primaryRequestCode(task.id)
        )

        val now = System.currentTimeMillis()
        val triggerTime = if (task.scheduledDateTimeMillis < now) {
            now + 1000L
        } else {
            task.scheduledDateTimeMillis
        }

        scheduleAt(
            triggerTimeMillis = triggerTime,
            pendingIntent = pendingIntent,
            useAlarmClock = needsAlarmClock(task)
        )
    }

    override fun scheduleEscalation(task: Task, escalationLevel: Int, triggerTimeMillis: Long) {
        if (!task.isActiveReminder) return

        val pendingIntent = buildPendingIntent(
            taskId = task.id,
            escalationLevel = escalationLevel,
            requestCode = escalationRequestCode(task.id)
        )

        scheduleAt(
            triggerTimeMillis = triggerTimeMillis,
            pendingIntent = pendingIntent,
            useAlarmClock = true
        )
    }

    override fun cancel(taskId: String) {
        cancelPrimary(taskId)
        cancelEscalation(taskId)
    }

    override fun reschedule(task: Task) {
        cancel(task.id)
        schedule(task)
    }

    override suspend fun restore() {
        restoreInternal(isBootRestore = false)
    }

    override suspend fun restoreAfterBoot() {
        restoreInternal(isBootRestore = true)
    }

    private suspend fun restoreInternal(isBootRestore: Boolean) {
        val pendingTasks = taskRepository.getPendingTasks().first()
        val now = System.currentTimeMillis()

        pendingTasks.forEach { task ->
            if (!task.isActiveReminder) return@forEach

            if (task.scheduledDateTimeMillis >= now) {
                reschedule(task)
            } else {
                val nextFuture = TimeUtils.nextFutureOccurrence(
                    currentMillis = task.scheduledDateTimeMillis,
                    zoneId = task.zoneId,
                    recurrence = task.recurrence,
                    customIntervalDays = task.customIntervalDays,
                    nowMillis = now
                )
                if (nextFuture != null) {
                    val advanced = task.copy(
                        status = TaskStatus.PENDING,
                        scheduledDateTimeMillis = nextFuture,
                        updatedAt = now
                    )
                    taskRepository.updateTask(advanced)
                    reschedule(advanced)
                } else if (isBootRestore && (now - task.scheduledDateTimeMillis) > EscalationEngine.BOOT_GRACE_WINDOW_MS) {
                    val missed = task.copy(
                        status = TaskStatus.MISSED,
                        updatedAt = now
                    )
                    taskRepository.updateTask(missed)
                    cancel(task.id)
                } else {
                    reschedule(task)
                }
            }
        }
    }

    private fun scheduleAt(
        triggerTimeMillis: Long,
        pendingIntent: PendingIntent,
        useAlarmClock: Boolean
    ) {
        try {
            if (canScheduleExactAlarms()) {
                if (useAlarmClock) {
                    val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerTimeMillis, pendingIntent)
                    alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
                } else {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTimeMillis, pendingIntent)
                }
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTimeMillis, pendingIntent)
            }
        } catch (se: SecurityException) {
            Log.w("SmritiScheduler", "Exact alarm permission missing, falling back", se)
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTimeMillis, pendingIntent)
        }
    }

    private fun needsAlarmClock(task: Task): Boolean =
        task.callAttention ||
            task.priority == TaskPriority.HIGH ||
            task.priority == TaskPriority.URGENT ||
            task.reminderMode == ReminderMode.ORIGINAL_VOICE ||
            task.reminderMode == ReminderMode.COMBINATION

    private fun cancelPrimary(taskId: String) {
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            primaryRequestCode(taskId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pendingIntent?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
    }

    private fun cancelEscalation(taskId: String) {
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            escalationRequestCode(taskId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pendingIntent?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
    }

    private fun buildPendingIntent(taskId: String, escalationLevel: Int, requestCode: Int): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("EXTRA_TASK_ID", taskId)
            putExtra("EXTRA_ESCALATION_LEVEL", escalationLevel)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun primaryRequestCode(taskId: String): Int = taskId.hashCode()
    private fun escalationRequestCode(taskId: String): Int = ("esc_$taskId").hashCode()
}

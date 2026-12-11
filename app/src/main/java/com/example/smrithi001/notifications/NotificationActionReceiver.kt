package com.example.smrithi001.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.example.smrithi001.SmritiApplication
import com.example.smrithi001.core.TimeUtils
import com.example.smrithi001.di.AppContainer
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.domain.model.TaskStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_DONE = "com.example.smrithi001.ACTION_DONE"
        const val ACTION_SNOOZE = "com.example.smrithi001.ACTION_SNOOZE"
        const val ACTION_SKIP = "com.example.smrithi001.ACTION_SKIP"
        const val EXTRA_TASK_ID = "EXTRA_TASK_ID"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return
        val action = intent.action ?: return

        Log.d("SmritiNotification", "Action=$action taskId=$taskId")
        NotificationManagerCompat.from(context).cancel(taskId.hashCode())

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = (context.applicationContext as SmritiApplication).container
                container.audioPlayerManager.stop()
                container.voiceManager.stop()
                val task = container.taskRepository.getTaskById(taskId)
                if (task != null) {
                    handleAction(action, task, container)
                }
            } catch (e: Exception) {
                Log.e("SmritiNotification", "Error processing notification action", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleAction(action: String, task: Task, container: AppContainer) {
        val now = System.currentTimeMillis()
        val updatedTask = when (action) {
            ACTION_DONE -> handleCompletion(task, now)
            ACTION_SKIP -> handleCompletion(task, now).let {
                if (it.status == TaskStatus.DONE) it.copy(status = TaskStatus.SKIPPED, completedAt = null) else it
            }
            ACTION_SNOOZE -> task.copy(
                status = TaskStatus.SNOOZED,
                scheduledDateTimeMillis = now + (task.snoozeMinutes * 60_000L),
                updatedAt = now
            )
            else -> return
        }

        container.taskRepository.updateTask(updatedTask)
        if (updatedTask.isActiveReminder) {
            container.reminderScheduler.reschedule(updatedTask)
        } else {
            container.reminderScheduler.cancel(task.id)
        }
    }

    private fun handleCompletion(task: Task, now: Long): Task {
        val nextMillis = TimeUtils.getNextOccurrence(
            task.scheduledDateTimeMillis,
            task.zoneId,
            task.recurrence,
            task.customIntervalDays
        )
        return if (nextMillis != null) {
            task.copy(
                status = TaskStatus.PENDING,
                scheduledDateTimeMillis = nextMillis,
                updatedAt = now
            )
        } else {
            task.copy(
                status = TaskStatus.DONE,
                completedAt = now,
                updatedAt = now
            )
        }
    }
}

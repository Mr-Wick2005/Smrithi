package com.example.smrithi001.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.smrithi001.SmritiApplication
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.TaskStatus
import com.example.smrithi001.notifications.NotificationManagerHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra("EXTRA_TASK_ID") ?: return
        val escalationLevel = intent.getIntExtra("EXTRA_ESCALATION_LEVEL", 0)

        Log.d("SmritiAlarm", "Alarm fired for task=$taskId escalation=$escalationLevel")

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = (context.applicationContext as SmritiApplication).container
                val task = container.taskRepository.getTaskById(taskId) ?: return@launch
                val now = System.currentTimeMillis()

                if (EscalationEngine.isDuplicateTrigger(task, escalationLevel, now)) {
                    Log.d("SmritiAlarm", "Suppressed duplicate/inactive trigger for task=$taskId")
                    return@launch
                }

                val triggeredTask = task.copy(lastTriggeredAt = now)
                container.taskRepository.updateTask(triggeredTask)

                NotificationManagerHelper.showTaskNotification(context, triggeredTask, escalationLevel)

                val nextEscalationTime = EscalationEngine.nextEscalationTimeMillis(triggeredTask, escalationLevel, now)
                if (nextEscalationTime != null) {
                    container.reminderScheduler.scheduleEscalation(triggeredTask, escalationLevel + 1, nextEscalationTime)
                } else if (EscalationEngine.maxLevelFor(triggeredTask) > 0 && escalationLevel >= EscalationEngine.maxLevelFor(triggeredTask)) {
                    val missedTask = triggeredTask.copy(status = TaskStatus.MISSED, updatedAt = now)
                    container.taskRepository.updateTask(missedTask)
                }
            } catch (e: Exception) {
                Log.e("SmritiAlarm", "Error handling alarm", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

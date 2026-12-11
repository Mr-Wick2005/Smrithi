package com.example.smrithi001.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.smrithi001.MainActivity
import com.example.smrithi001.R
import com.example.smrithi001.alarm.EscalationEngine
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.ui.reminder.IncomingReminderActivity

object NotificationManagerHelper {
    const val CHANNEL_REMINDERS = "smriti_reminders_channel"
    const val CHANNEL_IMPORTANT = "smriti_important_channel"
    const val CHANNEL_URGENT = "smriti_urgent_channel"
    const val CHANNEL_SILENT = "smriti_silent_channel"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val silentChannel = NotificationChannel(
                CHANNEL_SILENT,
                "Silent Reminders",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Quiet memory reminders without sound"
                setSound(null, null)
                enableVibration(false)
            }

            val defaultChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "Normal Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Standard Smriti reminders"
                enableVibration(true)
            }

            val importantChannel = NotificationChannel(
                CHANNEL_IMPORTANT,
                "Important Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "High-priority reminders with sound and vibration"
                enableVibration(true)
            }

            val urgentChannel = NotificationChannel(
                CHANNEL_URGENT,
                "Critical Attention Calls",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Critical and voice reminders that call your attention"
                enableVibration(true)
                val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                val audioAttributes = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .build()
                setSound(alarmSound, audioAttributes)
            }

            notificationManager.createNotificationChannel(silentChannel)
            notificationManager.createNotificationChannel(defaultChannel)
            notificationManager.createNotificationChannel(importantChannel)
            notificationManager.createNotificationChannel(urgentChannel)
        }
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            return nm.canUseFullScreenIntent()
        }
        return true
    }

    fun showTaskNotification(context: Context, task: Task, escalationLevel: Int = 0) {
        val isSilent = task.reminderMode == ReminderMode.SILENT_NOTIFICATION && escalationLevel == 0 && !task.callAttention
        val useCallAttention = EscalationEngine.shouldUseCallExperience(task, escalationLevel)

        val channelId = when {
            isSilent -> CHANNEL_SILENT
            useCallAttention || task.priority == com.example.smrithi001.domain.model.TaskPriority.URGENT -> CHANNEL_URGENT
            task.priority == com.example.smrithi001.domain.model.TaskPriority.HIGH -> CHANNEL_IMPORTANT
            else -> CHANNEL_REMINDERS
        }

        val incomingIntent = Intent(context, IncomingReminderActivity::class.java).apply {
            putExtra("EXTRA_TASK_ID", task.id)
            putExtra("EXTRA_ESCALATION_LEVEL", escalationLevel)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            task.id.hashCode(),
            incomingIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("EXTRA_TASK_ID", task.id)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            task.id.hashCode() + 10,
            if (useCallAttention) incomingIntent else openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val doneIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_DONE
            putExtra(NotificationActionReceiver.EXTRA_TASK_ID, task.id)
        }
        val donePendingIntent = PendingIntent.getBroadcast(
            context, task.id.hashCode() + 1, doneIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_SNOOZE
            putExtra(NotificationActionReceiver.EXTRA_TASK_ID, task.id)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context, task.id.hashCode() + 2, snoozeIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_SKIP
            putExtra(NotificationActionReceiver.EXTRA_TASK_ID, task.id)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context, task.id.hashCode() + 3, dismissIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val baseBody = when {
            !task.transcript.isNullOrBlank() -> "\"${task.transcript}\""
            task.description.isNotBlank() -> task.description
            else -> "Smriti is reminding you."
        }
        val bodyText = if (escalationLevel > 0) {
            "Escalation $escalationLevel/${EscalationEngine.MAX_ESCALATION_LEVEL} · $baseBody"
        } else {
            baseBody
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(task.title)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(
                when {
                    isSilent -> NotificationCompat.PRIORITY_LOW
                    useCallAttention -> NotificationCompat.PRIORITY_HIGH
                    else -> NotificationCompat.PRIORITY_DEFAULT
                }
            )
            .setAutoCancel(true)
            .setCategory(if (useCallAttention) NotificationCompat.CATEGORY_CALL else NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPendingIntent)
            .addAction(0, "Done", donePendingIntent)
            .addAction(0, "Snooze ${task.snoozeMinutes}m", snoozePendingIntent)
            .addAction(0, "Dismiss", dismissPendingIntent)

        if (useCallAttention && canUseFullScreenIntent(context)) {
            builder.setFullScreenIntent(fullScreenPendingIntent, true)
        }

        with(NotificationManagerCompat.from(context)) {
            try {
                notify(task.id.hashCode(), builder.build())
            } catch (e: SecurityException) {
                e.printStackTrace()
            }
        }
    }
}

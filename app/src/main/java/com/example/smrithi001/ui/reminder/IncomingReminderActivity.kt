package com.example.smrithi001.ui.reminder

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.example.smrithi001.MainActivity
import com.example.smrithi001.SmritiApplication
import com.example.smrithi001.alarm.EscalationEngine
import com.example.smrithi001.core.TimeUtils
import com.example.smrithi001.domain.model.AppSettings
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.domain.model.TaskStatus
import com.example.smrithi001.domain.model.ThemeMode
import com.example.smrithi001.ui.theme.SmritiRadius
import com.example.smrithi001.ui.theme.SmritiSpacing
import com.example.smrithi001.ui.theme.SmritiTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class IncomingReminderActivity : ComponentActivity() {

    private var currentTask by mutableStateOf<Task?>(null)
    private var currentEscalationLevel by mutableIntStateOf(0)
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var vibrator: Vibrator? = null
    private var fallbackRingtone: Ringtone? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setupLockScreenFlags()

        val taskId = intent.getStringExtra("EXTRA_TASK_ID") ?: run {
            finish()
            return
        }
        currentEscalationLevel = intent.getIntExtra("EXTRA_ESCALATION_LEVEL", 0)

        val container = (applicationContext as SmritiApplication).container
        loadAndStartReminder(taskId, currentEscalationLevel, container)

        setContent {
            SmritiTheme(themeMode = ThemeMode.DARK) {
                val isPlayingAudio by container.audioPlayerManager.isPlaying.collectAsState()
                val isSpeaking by container.voiceManager.isSpeaking.collectAsState()
                currentTask?.let { task ->
                    IncomingReminderScreen(
                        task = task,
                        escalationLevel = currentEscalationLevel,
                        isPlayingAudio = isPlayingAudio || isSpeaking,
                        onToggleAudio = {
                            val audioPath = task.audioUri
                            if (audioPath != null) {
                                if (isPlayingAudio) {
                                    container.audioPlayerManager.stop()
                                } else {
                                    container.audioPlayerManager.play(audioPath, asAlarm = true)
                                }
                            }
                        },
                        onAnswerOpen = {
                            stopAttentionPlayback(container)
                            NotificationManagerCompat.from(this).cancel(task.id.hashCode())
                            startActivity(
                                Intent(this, MainActivity::class.java).apply {
                                    putExtra("EXTRA_TASK_ID", task.id)
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                }
                            )
                            finish()
                        },
                        onComplete = {
                            completeOrDismiss(task, isDone = true)
                        },
                        onSnooze = {
                            snoozeTask(task)
                        },
                        onDismiss = {
                            completeOrDismiss(task, isDone = false)
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val taskId = intent.getStringExtra("EXTRA_TASK_ID") ?: return
        val newLevel = intent.getIntExtra("EXTRA_ESCALATION_LEVEL", currentEscalationLevel)
        currentEscalationLevel = newLevel
        val container = (applicationContext as SmritiApplication).container
        stopAttentionPlayback(container)
        loadAndStartReminder(taskId, newLevel, container)
    }

    private fun loadAndStartReminder(
        taskId: String,
        escalationLevel: Int,
        container: com.example.smrithi001.di.AppContainer
    ) {
        activityScope.launch {
            val task = container.taskRepository.getTaskById(taskId)
            val settings = container.settingsRepository.settings.first()
            withContext(Dispatchers.Main) {
                if (task != null && task.isActiveReminder) {
                    currentTask = task
                    startAttentionPlayback(task, escalationLevel, settings, container)
                } else {
                    finish()
                }
            }
        }
    }

    private fun startAttentionPlayback(
        task: Task,
        escalationLevel: Int,
        settings: AppSettings,
        container: com.example.smrithi001.di.AppContainer
    ) {
        if (task.reminderMode == ReminderMode.SILENT_NOTIFICATION && escalationLevel == 0) return

        if (settings.vibrationEnabled) {
            startVibration(escalationLevel)
        }

        val hasAudio = !task.audioUri.isNullOrBlank()
        when (task.reminderMode) {
            ReminderMode.ORIGINAL_VOICE -> {
                if (hasAudio) {
                    container.audioPlayerManager.play(task.audioUri!!, asAlarm = true)
                } else if (settings.ttsEnabled) {
                    container.voiceManager.speak(
                        "Smriti reminder: ${task.title}",
                        settings.ttsSpeechRate,
                        settings.ttsVoiceName
                    )
                } else if (settings.soundEnabled) {
                    playFallbackRingtone()
                }
            }
            ReminderMode.TTS -> {
                if (settings.ttsEnabled) {
                    val spoken = buildString {
                        append("You asked me to remember: ${task.title}.")
                        if (!task.transcript.isNullOrBlank() && task.transcript != task.title) {
                            append(" ${task.transcript}")
                        }
                    }
                    container.voiceManager.speak(spoken, settings.ttsSpeechRate, settings.ttsVoiceName)
                } else if (settings.soundEnabled) {
                    playFallbackRingtone()
                }
            }
            ReminderMode.COMBINATION -> {
                if (hasAudio) {
                    container.audioPlayerManager.play(task.audioUri!!, asAlarm = true) {
                        if (settings.ttsEnabled) {
                            container.voiceManager.speak(
                                "Reminder: ${task.title}",
                                settings.ttsSpeechRate,
                                settings.ttsVoiceName
                            )
                        }
                    }
                } else if (settings.ttsEnabled) {
                    container.voiceManager.speak(
                        "You asked me to remember: ${task.title}",
                        settings.ttsSpeechRate,
                        settings.ttsVoiceName
                    )
                } else if (settings.soundEnabled) {
                    playFallbackRingtone()
                }
            }
            ReminderMode.SILENT_NOTIFICATION -> Unit
        }
    }

    private fun startVibration(escalationLevel: Int) {
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator = vib
        val pattern = EscalationEngine.vibrationPatternForLevel(escalationLevel)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(pattern, 0)
        }
    }

    private fun playFallbackRingtone() {
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            fallbackRingtone = RingtoneManager.getRingtone(this, uri)?.apply { play() }
        }
    }

    private fun stopAttentionPlayback(container: com.example.smrithi001.di.AppContainer) {
        container.audioPlayerManager.stop()
        container.voiceManager.stop()
        runCatching { vibrator?.cancel() }
        runCatching { fallbackRingtone?.stop() }
    }

    private fun snoozeTask(task: Task) {
        val container = (applicationContext as SmritiApplication).container
        stopAttentionPlayback(container)
        NotificationManagerCompat.from(this).cancel(task.id.hashCode())
        val now = System.currentTimeMillis()
        val updated = task.copy(
            scheduledDateTimeMillis = now + (task.snoozeMinutes * 60_000L),
            status = TaskStatus.SNOOZED,
            updatedAt = now
        )
        activityScope.launch {
            container.taskRepository.updateTask(updated)
            container.reminderScheduler.reschedule(updated)
            withContext(Dispatchers.Main) { finish() }
        }
    }

    private fun completeOrDismiss(task: Task, isDone: Boolean) {
        val container = (applicationContext as SmritiApplication).container
        stopAttentionPlayback(container)
        NotificationManagerCompat.from(this).cancel(task.id.hashCode())
        val now = System.currentTimeMillis()
        val nextMillis = TimeUtils.getNextOccurrence(
            task.scheduledDateTimeMillis,
            task.zoneId,
            task.recurrence,
            task.customIntervalDays
        )
        val updated = if (nextMillis != null) {
            task.copy(
                status = TaskStatus.PENDING,
                scheduledDateTimeMillis = nextMillis,
                updatedAt = now
            )
        } else {
            task.copy(
                status = if (isDone) TaskStatus.DONE else TaskStatus.SKIPPED,
                completedAt = if (isDone) now else null,
                updatedAt = now
            )
        }
        activityScope.launch {
            container.taskRepository.updateTask(updated)
            if (updated.isActiveReminder) {
                container.reminderScheduler.reschedule(updated)
            } else {
                container.reminderScheduler.cancel(task.id)
            }
            withContext(Dispatchers.Main) { finish() }
        }
    }

    private fun setupLockScreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            keyguardManager.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }

    override fun onDestroy() {
        val container = (applicationContext as SmritiApplication).container
        stopAttentionPlayback(container)
        activityScope.cancel()
        super.onDestroy()
    }
}

@Composable
private fun IncomingReminderScreen(
    task: Task,
    escalationLevel: Int,
    isPlayingAudio: Boolean,
    onToggleAudio: () -> Unit,
    onAnswerOpen: () -> Unit,
    onComplete: () -> Unit,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = SmritiTheme.palette
    val maxEscalation = EscalationEngine.maxLevelFor(task)
    var countdownSeconds by remember(escalationLevel, task.escalationDelaySeconds) {
        mutableIntStateOf(task.escalationDelaySeconds.toInt().coerceAtLeast(0))
    }

    LaunchedEffect(escalationLevel, task.escalationDelaySeconds, maxEscalation) {
        if (escalationLevel < maxEscalation && task.escalationDelaySeconds > 0L) {
            while (countdownSeconds > 0) {
                kotlinx.coroutines.delay(1000L)
                countdownSeconds--
            }
        }
    }
    val infiniteTransition = rememberInfiniteTransition(label = "halo")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0C12),
                        Color(0xFF121624),
                        Color(0xFF0A0C10)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = SmritiSpacing.xl, vertical = SmritiSpacing.xl)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Identity
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "SMRITI",
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 4.sp,
                    color = palette.primary
                )
                Spacer(modifier = Modifier.height(SmritiSpacing.sm))
                Surface(
                    shape = RoundedCornerShape(SmritiRadius.pill),
                    color = palette.elevatedSurface.copy(alpha = 0.8f)
                ) {
                    val statusLabel = when {
                        escalationLevel >= maxEscalation && maxEscalation > 0 ->
                            "FINAL ESCALATION ($escalationLevel/$maxEscalation)"
                        escalationLevel > 0 && countdownSeconds > 0 ->
                            "ESCALATION $escalationLevel/$maxEscalation · NEXT IN ${countdownSeconds}s"
                        escalationLevel > 0 ->
                            "ESCALATION $escalationLevel/$maxEscalation"
                        maxEscalation > 0 && task.escalationDelaySeconds > 0L && countdownSeconds > 0 ->
                            "INCOMING REMINDER · ESCALATES IN ${countdownSeconds}s"
                        else -> "INCOMING REMINDER"
                    }
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.5.sp,
                        color = if (escalationLevel > 0) palette.warning else palette.accent,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            // Center Halo + Reminder Details
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(144.dp)
                            .scale(pulse)
                            .clip(CircleShape)
                            .background(palette.primary.copy(alpha = 0.10f))
                    )
                    Box(
                        modifier = Modifier
                            .size(108.dp)
                            .clip(CircleShape)
                            .background(palette.primary.copy(alpha = 0.18f))
                            .border(1.5.dp, palette.primary.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (!task.audioUri.isNullOrBlank()) Icons.Filled.GraphicEq else Icons.Filled.NotificationsActive,
                            contentDescription = "Incoming Reminder",
                            tint = palette.primaryText,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(SmritiSpacing.xl))

                Text(
                    text = TimeUtils.formatTime(task.scheduledDateTimeMillis, task.zoneId),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accent
                )

                Spacer(modifier = Modifier.height(SmritiSpacing.sm))

                Text(
                    text = task.title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.primaryText,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                if (!task.transcript.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(SmritiSpacing.md))
                    Text(
                        text = "\"${task.transcript}\"",
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = palette.secondaryText,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (task.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(SmritiSpacing.md))
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryText,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!task.audioUri.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(SmritiSpacing.lg))
                    Surface(
                        onClick = onToggleAudio,
                        shape = RoundedCornerShape(SmritiRadius.pill),
                        color = palette.voice.copy(alpha = 0.18f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.voice.copy(alpha = 0.45f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlayingAudio) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlayingAudio) "Stop voice note" else "Play voice note",
                                tint = palette.voice,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isPlayingAudio) "Playing Voice Note..." else "Play Voice Note",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.primaryText
                            )
                        }
                    }
                }
            }

            // Bottom Call-Style Actions
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(SmritiSpacing.md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.md)
                ) {
                    Button(
                        onClick = onAnswerOpen,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(SmritiRadius.pill),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = Color(0xFF0A0C10)
                        )
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Answer / Open", style = MaterialTheme.typography.labelLarge)
                    }

                    Button(
                        onClick = onComplete,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(SmritiRadius.pill),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.success,
                            contentColor = Color(0xFF0A0C10)
                        )
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Done", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.md)
                ) {
                    OutlinedButton(
                        onClick = onSnooze,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(SmritiRadius.pill)
                    ) {
                        Icon(Icons.Filled.Snooze, contentDescription = null, tint = palette.warning, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Snooze ${task.snoozeMinutes}m", color = palette.primaryText)
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(SmritiRadius.pill)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, tint = palette.danger, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Dismiss", color = palette.primaryText)
                    }
                }
            }
        }
    }
}

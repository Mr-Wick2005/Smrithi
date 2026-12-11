package com.example.smrithi001.ui.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.smrithi001.SmritiApplication
import com.example.smrithi001.core.TimeUtils
import com.example.smrithi001.domain.model.Note
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.domain.model.TaskStatus
import com.example.smrithi001.ui.components.PriorityBadge
import com.example.smrithi001.ui.components.SmritiCard
import com.example.smrithi001.ui.components.displayLabel
import com.example.smrithi001.ui.theme.SmritiRadius
import com.example.smrithi001.ui.theme.SmritiSpacing
import com.example.smrithi001.ui.theme.SmritiTheme
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun TaskDetailScreen(
    taskId: String,
    onBack: () -> Unit,
    onEdit: (String) -> Unit
) {
    val context = LocalContext.current
    val container = (context.applicationContext as SmritiApplication).container
    val palette = SmritiTheme.palette
    val scope = rememberCoroutineScope()
    var task by remember { mutableStateOf<Task?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    val isPlaying by container.audioPlayerManager.isPlaying.collectAsState()
    val activePath by container.audioPlayerManager.activePath.collectAsState()
    val audioError by container.audioPlayerManager.lastError.collectAsState()

    LaunchedEffect(taskId) {
        task = container.taskRepository.getTaskById(taskId)
    }

    val current = task
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SmritiSpacing.lg, vertical = SmritiSpacing.md),
        verticalArrangement = Arrangement.spacedBy(SmritiSpacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.primaryText)
            }
            if (current != null) {
                Row {
                    IconButton(onClick = { onEdit(current.id) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = palette.primaryText)
                    }
                    IconButton(
                        onClick = {
                            scope.launch {
                                val now = System.currentTimeMillis()
                                val duplicate = current.copy(
                                    id = UUID.randomUUID().toString(),
                                    title = "${current.title} (Copy)",
                                    status = TaskStatus.PENDING,
                                    completedAt = null,
                                    createdAt = now,
                                    updatedAt = now
                                )
                                container.taskRepository.insertTask(duplicate)
                                container.reminderScheduler.schedule(duplicate)
                                onBack()
                            }
                        }
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate", tint = palette.secondaryText)
                    }
                    IconButton(
                        onClick = {
                            scope.launch {
                                container.reminderScheduler.cancel(current.id)
                                container.taskRepository.deleteTask(current)
                                onBack()
                            }
                        }
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = palette.danger)
                    }
                }
            }
        }

        if (current == null) {
            Text("Memory not found.", style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
            return@Column
        }

        PriorityBadge(current.priority)

        Text(
            text = current.title,
            style = MaterialTheme.typography.headlineMedium,
            color = palette.primaryText
        )

        if (current.description.isNotBlank()) {
            Text(
                text = current.description,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.secondaryText
            )
        }

        SmritiCard(elevated = true) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(SmritiSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
            ) {
                DetailRow("Scheduled", TimeUtils.formatFullDateTime(current.scheduledDateTimeMillis, current.zoneId))
                DetailRow("Countdown", TimeUtils.formatCountdown(current.scheduledDateTimeMillis))
                DetailRow("Status", current.status.name.lowercase().replaceFirstChar { it.uppercase() })
                DetailRow("Recurrence", current.recurrence.displayLabel())
                DetailRow("Audio Mode", current.reminderMode.displayLabel())
                DetailRow("Created", TimeUtils.formatFullDateTime(current.createdAt, current.zoneId))
            }
        }

        if (!current.audioUri.isNullOrBlank() || !current.transcript.isNullOrBlank()) {
            SmritiCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SmritiSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
                ) {
                    Text("Voice Memory", style = MaterialTheme.typography.titleSmall, color = palette.voice)
                    if (!current.transcript.isNullOrBlank()) {
                        Text(
                            text = "\"${current.transcript}\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.primaryText
                        )
                    }
                    if (!current.audioUri.isNullOrBlank()) {
                        val playingThis = isPlaying && activePath == current.audioUri
                        OutlinedButton(
                            onClick = {
                                if (playingThis) {
                                    container.audioPlayerManager.stop()
                                } else {
                                    container.audioPlayerManager.play(current.audioUri, asAlarm = false)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (playingThis) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (playingThis) "Stop Recording" else "Play Original Voice")
                        }
                        audioError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.danger
                            )
                        }
                    }
                }
            }
        }

        statusBanner?.let { banner ->
            Text(
                text = banner,
                style = MaterialTheme.typography.bodySmall,
                color = palette.success
            )
        }

        Spacer(modifier = Modifier.height(SmritiSpacing.sm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.md)
        ) {
            Button(
                onClick = {
                    scope.launch {
                        val now = System.currentTimeMillis()
                        val updated = if (current.status == TaskStatus.DONE) {
                            current.copy(status = TaskStatus.PENDING, completedAt = null, updatedAt = now)
                        } else {
                            val nextMillis = TimeUtils.getNextOccurrence(
                                current.scheduledDateTimeMillis,
                                current.zoneId,
                                current.recurrence,
                                current.customIntervalDays
                            )
                            if (nextMillis != null) {
                                current.copy(
                                    status = TaskStatus.PENDING,
                                    scheduledDateTimeMillis = nextMillis,
                                    updatedAt = now
                                )
                            } else {
                                current.copy(status = TaskStatus.DONE, completedAt = now, updatedAt = now)
                            }
                        }
                        container.taskRepository.updateTask(updated)
                        if (updated.isActiveReminder) container.reminderScheduler.reschedule(updated)
                        else container.reminderScheduler.cancel(updated.id)
                        task = updated
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(SmritiRadius.pill),
                colors = ButtonDefaults.buttonColors(containerColor = palette.success)
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (current.status == TaskStatus.DONE) "Reopen" else "Complete")
            }

            OutlinedButton(
                onClick = {
                    scope.launch {
                        val now = System.currentTimeMillis()
                        val snoozed = current.copy(
                            status = TaskStatus.SNOOZED,
                            scheduledDateTimeMillis = now + (current.snoozeMinutes * 60_000L),
                            updatedAt = now
                        )
                        container.taskRepository.updateTask(snoozed)
                        container.reminderScheduler.reschedule(snoozed)
                        task = snoozed
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(SmritiRadius.pill)
            ) {
                Icon(Icons.Filled.Snooze, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Snooze ${current.snoozeMinutes}m")
            }
        }

        OutlinedButton(
            onClick = {
                scope.launch {
                    val now = System.currentTimeMillis()
                    val note = Note(
                        id = UUID.randomUUID().toString(),
                        title = current.title,
                        content = current.description.ifBlank { current.transcript.orEmpty() },
                        audioUri = current.audioUri,
                        transcript = current.transcript,
                        tags = listOf("from-reminder"),
                        linkedTaskId = current.id,
                        createdAt = now,
                        updatedAt = now
                    )
                    container.noteRepository.insertNote(note)
                    statusBanner = "Saved to Notes."
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(SmritiRadius.pill)
        ) {
            Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Save as Note")
        }

        OutlinedButton(
            onClick = {
                scope.launch {
                    container.reminderScheduler.cancel(current.id)
                    container.taskRepository.updateTask(
                        current.copy(status = TaskStatus.ARCHIVED, updatedAt = System.currentTimeMillis())
                    )
                    onBack()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(SmritiRadius.pill)
        ) {
            Icon(Icons.Filled.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Archive")
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    val palette = SmritiTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = palette.secondaryText)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, color = palette.primaryText)
    }
}

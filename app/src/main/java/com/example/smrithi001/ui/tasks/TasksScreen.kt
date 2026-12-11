package com.example.smrithi001.ui.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smrithi001.core.TimeUtils
import com.example.smrithi001.domain.model.Note
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.domain.model.TaskStatus
import com.example.smrithi001.ui.AppViewModelProvider
import com.example.smrithi001.ui.components.PriorityBadge
import com.example.smrithi001.ui.components.SmritiCard
import com.example.smrithi001.ui.components.SmritiChip
import com.example.smrithi001.ui.components.SmritiEmptyState
import com.example.smrithi001.ui.theme.SmritiSpacing
import com.example.smrithi001.ui.theme.SmritiTheme

@Composable
fun TasksScreen(
    onOpenTask: (String) -> Unit,
    onOpenSearch: () -> Unit,
    viewModel: TasksViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsState()
    val palette = SmritiTheme.palette

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(top = SmritiSpacing.md)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SmritiSpacing.lg),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Memories & Tasks",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.primaryText
            )
            IconButton(onClick = onOpenSearch) {
                Icon(Icons.Filled.Search, contentDescription = "Search", tint = palette.secondaryText)
            }
        }

        Spacer(modifier = Modifier.height(SmritiSpacing.sm))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = SmritiSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
        ) {
            SmritiChip(
                label = "Active",
                selected = state.selectedTab == TasksTab.ACTIVE,
                onClick = { viewModel.selectTab(TasksTab.ACTIVE) }
            )
            SmritiChip(
                label = "Notes",
                selected = state.selectedTab == TasksTab.NOTES,
                onClick = { viewModel.selectTab(TasksTab.NOTES) },
                accentColor = palette.accent
            )
            SmritiChip(
                label = "Completed",
                selected = state.selectedTab == TasksTab.COMPLETED,
                onClick = { viewModel.selectTab(TasksTab.COMPLETED) },
                accentColor = palette.success
            )
            SmritiChip(
                label = "Archived",
                selected = state.selectedTab == TasksTab.ARCHIVED,
                onClick = { viewModel.selectTab(TasksTab.ARCHIVED) }
            )
        }

        Spacer(modifier = Modifier.height(SmritiSpacing.md))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = SmritiSpacing.lg, vertical = SmritiSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
        ) {
            if (state.selectedTab == TasksTab.NOTES) {
                if (state.notes.isEmpty()) {
                    item {
                        SmritiEmptyState(
                            icon = Icons.Outlined.Description,
                            title = "No saved notes yet",
                            subtitle = "Capture a thought or voice memory from the Capture tab."
                        )
                    }
                } else {
                    items(state.notes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            isPlaying = state.playingPath == note.audioUri && note.audioUri != null,
                            onToggleAudio = { note.audioUri?.let(viewModel::toggleAudio) },
                            onConvertToReminder = {
                                viewModel.convertNoteToReminder(note, System.currentTimeMillis() + 3_600_000L)
                            },
                            onDelete = { viewModel.deleteNote(note) }
                        )
                    }
                }
            } else {
                if (state.tasks.isEmpty()) {
                    item {
                        SmritiEmptyState(
                            icon = Icons.Filled.NotificationsNone,
                            title = "Nothing here",
                            subtitle = "Items in this view will appear here."
                        )
                    }
                } else {
                    items(state.tasks, key = { it.id }) { task ->
                        TaskRowCard(
                            task = task,
                            onOpen = { onOpenTask(task.id) },
                            onToggleDone = { viewModel.toggleTaskDone(task) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskRowCard(
    task: Task,
    onOpen: () -> Unit,
    onToggleDone: () -> Unit
) {
    val palette = SmritiTheme.palette
    val isDone = task.status == TaskStatus.DONE
    SmritiCard(onClick = onOpen) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SmritiSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onToggleDone) {
                Icon(
                    imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Filled.CheckCircleOutline,
                    contentDescription = if (isDone) "Reopen" else "Complete",
                    tint = if (isDone) palette.success else palette.mutedText
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = SmritiSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isDone) palette.mutedText else palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = TimeUtils.formatFullDateTime(task.scheduledDateTimeMillis, task.zoneId),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryText
                    )
                    if (!task.audioUri.isNullOrBlank()) {
                        Icon(
                            Icons.Filled.GraphicEq,
                            contentDescription = "Voice attached",
                            tint = palette.voice,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
            PriorityBadge(task.priority)
        }
    }
}

@Composable
private fun NoteCard(
    note: Note,
    isPlaying: Boolean,
    onToggleAudio: () -> Unit,
    onConvertToReminder: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = SmritiTheme.palette
    SmritiCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SmritiSpacing.md),
            verticalArrangement = Arrangement.spacedBy(SmritiSpacing.xs)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.primaryText,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = TimeUtils.formatRelativeDay(note.updatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedText
                )
            }

            if (note.content.isNotBlank()) {
                Text(
                    text = note.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryText,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (note.tags.isNotEmpty()) {
                Text(
                    text = note.tags.joinToString("  ") { "#$it" },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!note.audioUri.isNullOrBlank()) {
                        TextButton(onClick = onToggleAudio) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = palette.voice,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isPlaying) "Stop" else "Play voice", color = palette.voice)
                        }
                    }
                    if (note.linkedTaskId == null) {
                        TextButton(onClick = onConvertToReminder) {
                            Icon(
                                Icons.Filled.AddAlert,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Remind me (+1h)", color = palette.primary)
                        }
                    } else {
                        Text(
                            text = "Linked to reminder",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.success,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete note", tint = palette.mutedText)
                }
            }
        }
    }
}

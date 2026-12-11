package com.example.smrithi001.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smrithi001.core.TimeUtils
import com.example.smrithi001.domain.model.Note
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.ui.AppViewModelProvider
import com.example.smrithi001.ui.capture.CaptureKind
import com.example.smrithi001.ui.components.PriorityBadge
import com.example.smrithi001.ui.components.SmritiCard
import com.example.smrithi001.ui.components.SmritiEmptyState
import com.example.smrithi001.ui.theme.SmritiRadius
import com.example.smrithi001.ui.theme.SmritiSpacing
import com.example.smrithi001.ui.theme.SmritiTheme

@Composable
fun HomeScreen(
    onOpenTask: (String) -> Unit,
    onQuickCapture: (CaptureKind) -> Unit,
    onOpenSearch: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsState()
    val palette = SmritiTheme.palette

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(horizontal = SmritiSpacing.lg, vertical = SmritiSpacing.md),
        verticalArrangement = Arrangement.spacedBy(SmritiSpacing.lg)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SMRITI",
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 3.sp,
                    color = palette.primary
                )
                IconButton(onClick = onOpenSearch) {
                    Icon(Icons.Filled.Search, contentDescription = "Search memories", tint = palette.secondaryText)
                }
            }

            Spacer(modifier = Modifier.height(SmritiSpacing.xs))

            Text(
                text = state.greeting,
                style = MaterialTheme.typography.headlineLarge,
                color = palette.primaryText
            )
            Text(
                text = state.dateLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryText
            )

            Spacer(modifier = Modifier.height(SmritiSpacing.md))

            SmritiCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SmritiSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Today's progress",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.secondaryText
                        )
                        Text(
                            text = "${state.completedTodayCount} of ${state.totalTodayCount} completed",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.primaryText
                        )
                    }
                    val progress = if (state.totalTodayCount > 0) {
                        state.completedTodayCount.toFloat() / state.totalTodayCount.toFloat()
                    } else 0f
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(SmritiRadius.pill)),
                        color = palette.primary,
                        trackColor = palette.elevatedSurface
                    )
                }
            }
        }

        // Prominent Quick Capture Card
        item {
            Column(verticalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)) {
                SmritiCard(
                    elevated = true,
                    onClick = { onQuickCapture(CaptureKind.VOICE) }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(SmritiSpacing.lg),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
                    ) {
                        Text(
                            text = "What do you want to remember?",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primaryText
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm),
                            modifier = Modifier
                                .clip(RoundedCornerShape(SmritiRadius.pill))
                                .background(palette.voice.copy(alpha = 0.16f))
                                .padding(horizontal = SmritiSpacing.lg, vertical = SmritiSpacing.sm)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = "Tap to speak",
                                tint = palette.voice,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Tap to speak",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.voice
                            )
                        }
                        Text(
                            text = "\"Say it naturally...\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryText
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
                ) {
                    QuickCapturePill(
                        label = "Voice",
                        icon = Icons.Filled.Mic,
                        tint = palette.voice,
                        modifier = Modifier.weight(1f),
                        onClick = { onQuickCapture(CaptureKind.VOICE) }
                    )
                    QuickCapturePill(
                        label = "Type",
                        icon = Icons.Filled.Add,
                        tint = palette.primary,
                        modifier = Modifier.weight(1f),
                        onClick = { onQuickCapture(CaptureKind.REMINDER) }
                    )
                    QuickCapturePill(
                        label = "Note",
                        icon = Icons.Outlined.Description,
                        tint = palette.accent,
                        modifier = Modifier.weight(1f),
                        onClick = { onQuickCapture(CaptureKind.NOTE) }
                    )
                }
            }
        }

        // Up Next Featured Reminder
        state.upNextTask?.let { upNext ->
            item {
                Column(verticalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)) {
                    Text(
                        text = "UP NEXT",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.4.sp,
                        color = palette.mutedText
                    )
                    SmritiCard(elevated = true, onClick = { onOpenTask(upNext.id) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(SmritiSpacing.lg),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(SmritiSpacing.xs)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
                                ) {
                                    Text(
                                        text = TimeUtils.formatTime(upNext.scheduledDateTimeMillis, upNext.zoneId),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.accent
                                    )
                                    Text(
                                        text = TimeUtils.formatCountdown(upNext.scheduledDateTimeMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.secondaryText
                                    )
                                }
                                Text(
                                    text = upNext.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.primaryText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PriorityBadge(upNext.priority)
                                    if (!upNext.audioUri.isNullOrBlank()) {
                                        Icon(
                                            Icons.Filled.GraphicEq,
                                            contentDescription = "Voice attached",
                                            tint = palette.voice,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = { viewModel.completeTask(upNext) }) {
                                Icon(
                                    Icons.Filled.CheckCircleOutline,
                                    contentDescription = "Complete",
                                    tint = palette.success,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.overdueTasks.isNotEmpty()) {
            item {
                SectionHeader(title = "OVERDUE", accent = palette.danger)
            }
            items(state.overdueTasks, key = { "overdue_${it.id}" }) { task ->
                HomeTaskRow(task = task, isOverdue = true, onOpen = { onOpenTask(task.id) }, onComplete = { viewModel.completeTask(task) })
            }
        }

        if (state.todayTasks.isNotEmpty()) {
            item {
                SectionHeader(title = "TODAY", accent = palette.mutedText)
            }
            items(state.todayTasks, key = { "today_${it.id}" }) { task ->
                HomeTaskRow(task = task, isOverdue = false, onOpen = { onOpenTask(task.id) }, onComplete = { viewModel.completeTask(task) })
            }
        }

        if (state.importantReminders.isNotEmpty()) {
            item {
                SectionHeader(title = "IMPORTANT REMINDERS", accent = palette.warning)
            }
            items(state.importantReminders, key = { "imp_${it.id}" }) { task ->
                HomeTaskRow(task = task, isOverdue = false, onOpen = { onOpenTask(task.id) }, onComplete = { viewModel.completeTask(task) })
            }
        }

        if (state.recentNotes.isNotEmpty()) {
            item {
                SectionHeader(title = "RECENT MEMORIES", accent = palette.mutedText)
            }
            items(state.recentNotes, key = { "note_${it.id}" }) { note ->
                HomeNoteRow(note = note)
            }
        }

        if (state.upNextTask == null && state.overdueTasks.isEmpty() && state.todayTasks.isEmpty() && state.recentNotes.isEmpty()) {
            item {
                SmritiEmptyState(
                    icon = Icons.Filled.NotificationsNone,
                    title = "Your mind is clear",
                    subtitle = "Tap Voice or Task above to store something in Smriti."
                )
            }
        }
    }
}

@Composable
private fun QuickCapturePill(
    label: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = SmritiTheme.palette
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(SmritiRadius.md),
        color = palette.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, palette.borderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = palette.primaryText)
        }
    }
}

@Composable
private fun SectionHeader(title: String, accent: Color) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        letterSpacing = 1.4.sp,
        color = accent
    )
}

@Composable
private fun HomeTaskRow(
    task: Task,
    isOverdue: Boolean,
    onOpen: () -> Unit,
    onComplete: () -> Unit
) {
    val palette = SmritiTheme.palette
    SmritiCard(onClick = onOpen) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SmritiSpacing.md, vertical = SmritiSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = TimeUtils.formatRelativeDay(task.scheduledDateTimeMillis, task.zoneId) +
                            " · " + TimeUtils.formatTime(task.scheduledDateTimeMillis, task.zoneId),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOverdue) palette.danger else palette.secondaryText
                    )
                    if (!task.audioUri.isNullOrBlank()) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = "Voice", tint = palette.voice, modifier = Modifier.size(14.dp))
                    }
                }
            }
            IconButton(onClick = onComplete) {
                Icon(Icons.Filled.CheckCircleOutline, contentDescription = "Complete", tint = palette.mutedText)
            }
        }
    }
}

@Composable
private fun HomeNoteRow(note: Note) {
    val palette = SmritiTheme.palette
    SmritiCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SmritiSpacing.md),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!note.audioUri.isNullOrBlank()) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = "Voice note", tint = palette.voice, modifier = Modifier.size(15.dp))
                }
            }
            if (note.content.isNotBlank()) {
                Text(
                    text = note.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

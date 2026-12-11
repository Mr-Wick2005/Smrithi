package com.example.smrithi001.ui.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.smrithi001.ui.components.SmritiEmptyState
import com.example.smrithi001.ui.theme.SmritiRadius
import com.example.smrithi001.ui.theme.SmritiSpacing
import com.example.smrithi001.ui.theme.SmritiTheme

@Composable
fun HomeScreen(
    onOpenTask: (String) -> Unit,
    onQuickCapture: (CaptureKind) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenAssistant: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsState()
    val palette = SmritiTheme.palette

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.background,
                        palette.background,
                        palette.primary.copy(alpha = 0.06f)
                    )
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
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
                        text = "SMRITHI",
                        style = MaterialTheme.typography.labelMedium,
                        letterSpacing = 3.sp,
                        color = palette.primary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(SmritiRadius.pill),
                            color = palette.surface.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, palette.borderSubtle)
                        ) {
                            Text(
                                text = state.dateLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.secondaryText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        IconButton(onClick = onOpenAssistant) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = "Ask your assistant", tint = palette.primary)
                        }
                        IconButton(onClick = onOpenSearch) {
                            Icon(Icons.Filled.Search, contentDescription = "Search memories", tint = palette.secondaryText)
                        }
                    }
                }
            }

            item {
                Row {
                    Text(
                        text = state.greeting,
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.primaryText
                    )
                    Text(
                        text = ".",
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.primary
                    )
                }
            }

            item {
                DailySummaryCard(completed = state.completedTodayCount, total = state.totalTodayCount)
            }

            item {
                QuickCaptureHero(
                    onVoiceCapture = { onQuickCapture(CaptureKind.VOICE) },
                    onTextCapture = { onQuickCapture(CaptureKind.REMINDER) },
                    onNoteCapture = { onQuickCapture(CaptureKind.NOTE) }
                )
            }

            state.upNextTask?.let { upNext ->
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)) {
                        SectionHeader(title = "UP NEXT", accent = palette.mutedText)
                        UpNextCard(
                            task = upNext,
                            onOpen = { onOpenTask(upNext.id) },
                            onComplete = { viewModel.completeTask(upNext) }
                        )
                    }
                }
            }

            if (state.overdueTasks.isNotEmpty()) {
                item {
                    SectionHeader(title = "OVERDUE", accent = palette.danger, actionLabel = "View all", onAction = onOpenTasks)
                }
                items(state.overdueTasks, key = { "overdue_${it.id}" }) { task ->
                    HomeTaskRow(task = task, isOverdue = true, onOpen = { onOpenTask(task.id) }, onComplete = { viewModel.completeTask(task) })
                }
            }

            if (state.todayTasks.isNotEmpty()) {
                item {
                    SectionHeader(title = "TODAY", accent = palette.mutedText, actionLabel = "View all", onAction = onOpenTasks)
                }
                items(state.todayTasks, key = { "today_${it.id}" }) { task ->
                    HomeTaskRow(task = task, isOverdue = false, onOpen = { onOpenTask(task.id) }, onComplete = { viewModel.completeTask(task) })
                }
            }

            if (state.importantReminders.isNotEmpty()) {
                item {
                    SectionHeader(title = "IMPORTANT REMINDERS", accent = palette.warning, actionLabel = "View all", onAction = onOpenTasks)
                }
                items(state.importantReminders, key = { "imp_${it.id}" }) { task ->
                    HomeTaskRow(task = task, isOverdue = false, onOpen = { onOpenTask(task.id) }, onComplete = { viewModel.completeTask(task) })
                }
            }

            if (state.recentNotes.isNotEmpty()) {
                item {
                    SectionHeader(title = "RECENT MEMORIES", accent = palette.mutedText)
                }
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(state.recentNotes, key = { "note_${it.id}" }) { note ->
                            HomeNoteCard(note = note, onClick = onOpenTasks)
                        }
                    }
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
}

@Composable
private fun rememberPressScale(): Float {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, label = "pressScale")
    return scale
}

@Composable
private fun DailySummaryCard(completed: Int, total: Int) {
    val palette = SmritiTheme.palette
    val progress = if (total > 0) completed.toFloat() / total.toFloat() else 0f
    val ringColor = palette.primary

    Surface(
        shape = RoundedCornerShape(SmritiRadius.lg),
        color = palette.surface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, palette.borderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SmritiSpacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.lg)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                androidx.compose.foundation.Canvas(modifier = Modifier.size(64.dp)) {
                    drawArc(
                        color = ringColor.copy(alpha = 0.18f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.primaryText
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Today's progress",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.primaryText
                )
                Text(
                    text = "$completed of $total completed",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryText
                )
            }
        }
    }
}

@Composable
private fun QuickCaptureHero(
    onVoiceCapture: () -> Unit,
    onTextCapture: () -> Unit,
    onNoteCapture: () -> Unit
) {
    val palette = SmritiTheme.palette
    val transition = rememberInfiniteTransition(label = "micPulse")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "micPulseScale"
    )

    Surface(
        shape = RoundedCornerShape(SmritiRadius.lg),
        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onVoiceCapture)
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            palette.primary.copy(alpha = 0.22f),
                            palette.secondary.copy(alpha = 0.14f)
                        )
                    )
                )
                .padding(SmritiSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .graphicsLayer { scaleX = pulse; scaleY = pulse }
                    .clip(CircleShape)
                    .background(palette.voice.copy(alpha = 0.18f))
            ) {
                Icon(Icons.Filled.Mic, contentDescription = "Tap to speak", tint = palette.voice, modifier = Modifier.size(26.dp))
            }
            Text(
                text = "What do you want to remember?",
                style = MaterialTheme.typography.titleMedium,
                color = palette.primaryText
            )
            Row(horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)) {
                HeroPill(label = "Voice", icon = Icons.Filled.Mic, tint = palette.voice, onClick = onVoiceCapture, modifier = Modifier.weight(1f))
                HeroPill(label = "Type", icon = Icons.Filled.Add, tint = palette.primary, onClick = onTextCapture, modifier = Modifier.weight(1f))
                HeroPill(label = "Note", icon = Icons.Outlined.Description, tint = palette.accent, onClick = onNoteCapture, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HeroPill(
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
        color = palette.surface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, palette.borderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = palette.primaryText)
        }
    }
}

@Composable
private fun SectionHeader(title: String, accent: Color, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.4.sp,
            color = accent
        )
        if (actionLabel != null && onAction != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(onClick = onAction)
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelSmall, color = palette().secondaryText)
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = palette().secondaryText, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun UpNextCard(task: Task, onOpen: () -> Unit, onComplete: () -> Unit) {
    val palette = SmritiTheme.palette
    Surface(
        shape = RoundedCornerShape(SmritiRadius.lg),
        color = palette.elevatedSurface,
        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier.padding(SmritiSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(56.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Brush.verticalGradient(listOf(palette.primary, palette.secondary)))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
                ) {
                    Text(
                        text = TimeUtils.formatTime(task.scheduledDateTimeMillis, task.zoneId),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.accent
                    )
                    Text(
                        text = TimeUtils.formatCountdown(task.scheduledDateTimeMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryText
                    )
                }
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.primaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    PriorityBadge(task.priority)
                    if (!task.audioUri.isNullOrBlank()) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = "Voice attached", tint = palette.voice, modifier = Modifier.size(16.dp))
                    }
                }
            }
            IconButton(onClick = onComplete) {
                Icon(Icons.Filled.CheckCircleOutline, contentDescription = "Complete", tint = palette.success, modifier = Modifier.size(28.dp))
            }
        }
    }
}

@Composable
private fun HomeTaskRow(task: Task, isOverdue: Boolean, onOpen: () -> Unit, onComplete: () -> Unit) {
    val palette = SmritiTheme.palette
    val scale = rememberPressScale()
    Surface(
        shape = RoundedCornerShape(SmritiRadius.md),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.borderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = SmritiSpacing.md, vertical = SmritiSpacing.md),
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
                Row(horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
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
private fun HomeNoteCard(note: Note, onClick: () -> Unit) {
    val palette = SmritiTheme.palette
    Surface(
        shape = RoundedCornerShape(SmritiRadius.md),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.borderSubtle),
        modifier = Modifier
            .width(220.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(SmritiSpacing.md),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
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

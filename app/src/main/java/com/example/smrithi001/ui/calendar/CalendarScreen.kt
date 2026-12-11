package com.example.smrithi001.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.smrithi001.SmritiApplication
import com.example.smrithi001.core.TimeUtils
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.domain.model.TaskStatus
import com.example.smrithi001.ui.components.PriorityBadge
import com.example.smrithi001.ui.components.SmritiCard
import com.example.smrithi001.ui.components.SmritiChip
import com.example.smrithi001.ui.components.SmritiEmptyState
import com.example.smrithi001.ui.components.priorityColor
import com.example.smrithi001.ui.theme.SmritiSpacing
import com.example.smrithi001.ui.theme.SmritiTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class TimelineBucket(val label: String) {
    TODAY("Today"),
    TOMORROW("Tomorrow"),
    UPCOMING("Upcoming"),
    PAST("Past")
}

@Composable
fun CalendarScreen(
    onOpenTask: (String) -> Unit
) {
    val context = LocalContext.current
    val container = (context.applicationContext as SmritiApplication).container
    val palette = SmritiTheme.palette

    val allTasks by container.taskRepository.getAllTasks().collectAsState(initial = emptyList())
    var selectedBucket by remember { mutableStateOf(TimelineBucket.TODAY) }

    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val tomorrow = today.plusDays(1)

    val filtered = remember(allTasks, selectedBucket) {
        val visible = allTasks.filter { it.status != TaskStatus.ARCHIVED }
        when (selectedBucket) {
            TimelineBucket.TODAY -> visible.filter {
                TimeUtils.isSameLocalDate(it.scheduledDateTimeMillis, today, zone)
            }.sortedBy { it.scheduledDateTimeMillis }

            TimelineBucket.TOMORROW -> visible.filter {
                TimeUtils.isSameLocalDate(it.scheduledDateTimeMillis, tomorrow, zone)
            }.sortedBy { it.scheduledDateTimeMillis }

            TimelineBucket.UPCOMING -> visible.filter {
                val date = Instant.ofEpochMilli(it.scheduledDateTimeMillis).atZone(zone).toLocalDate()
                date.isAfter(tomorrow)
            }.sortedBy { it.scheduledDateTimeMillis }

            TimelineBucket.PAST -> visible.filter {
                val date = Instant.ofEpochMilli(it.scheduledDateTimeMillis).atZone(zone).toLocalDate()
                date.isBefore(today) || (date == today && it.status == TaskStatus.DONE)
            }.sortedByDescending { it.scheduledDateTimeMillis }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(top = SmritiSpacing.md)
    ) {
        Text(
            text = "Timeline",
            style = MaterialTheme.typography.headlineMedium,
            color = palette.primaryText,
            modifier = Modifier.padding(horizontal = SmritiSpacing.lg)
        )
        Text(
            text = "Your commitments across time",
            style = MaterialTheme.typography.bodySmall,
            color = palette.secondaryText,
            modifier = Modifier.padding(horizontal = SmritiSpacing.lg)
        )

        Spacer(modifier = Modifier.height(SmritiSpacing.md))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = SmritiSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
        ) {
            TimelineBucket.entries.forEach { bucket ->
                SmritiChip(
                    label = bucket.label,
                    selected = selectedBucket == bucket,
                    onClick = { selectedBucket = bucket }
                )
            }
        }

        Spacer(modifier = Modifier.height(SmritiSpacing.md))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = SmritiSpacing.lg, vertical = SmritiSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(SmritiSpacing.md)
        ) {
            if (filtered.isEmpty()) {
                item {
                    SmritiEmptyState(
                        icon = Icons.Filled.CalendarMonth,
                        title = "Nothing in ${selectedBucket.label}",
                        subtitle = "Your ${selectedBucket.label.lowercase()} timeline is open."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { task ->
                    TimelineItemRow(task = task, onOpen = { onOpenTask(task.id) })
                }
            }
        }
    }
}

@Composable
private fun TimelineItemRow(task: Task, onOpen: () -> Unit) {
    val palette = SmritiTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.width(72.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = TimeUtils.formatTime(task.scheduledDateTimeMillis, task.zoneId),
                style = MaterialTheme.typography.labelMedium,
                color = palette.primaryText
            )
            Text(
                text = TimeUtils.formatRelativeDay(task.scheduledDateTimeMillis, task.zoneId),
                style = MaterialTheme.typography.labelSmall,
                color = palette.mutedText
            )
        }

        Spacer(modifier = Modifier.width(SmritiSpacing.md))

        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(priorityColor(task.priority))
        )

        Spacer(modifier = Modifier.width(SmritiSpacing.md))

        SmritiCard(modifier = Modifier.weight(1f), onClick = onOpen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(SmritiSpacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = task.status.name.lowercase().replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryText
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.xs)
                ) {
                    if (!task.audioUri.isNullOrBlank()) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = palette.voice, modifier = Modifier.size(16.dp))
                    }
                    PriorityBadge(task.priority)
                }
            }
        }
    }
}

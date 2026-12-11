package com.example.smrithi001.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.smrithi001.domain.model.Recurrence
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.TaskPriority
import com.example.smrithi001.ui.theme.SmritiRadius
import com.example.smrithi001.ui.theme.SmritiSpacing
import com.example.smrithi001.ui.theme.SmritiTheme
import java.time.Instant
import java.time.ZoneId

@Composable
fun priorityColor(priority: TaskPriority): Color {
    val palette = SmritiTheme.palette
    return when (priority) {
        TaskPriority.LOW -> palette.priorityLow
        TaskPriority.MEDIUM -> palette.priorityMedium
        TaskPriority.HIGH -> palette.priorityHigh
        TaskPriority.URGENT -> palette.priorityUrgent
    }
}

fun ReminderMode.displayLabel(): String = when (this) {
    ReminderMode.ORIGINAL_VOICE -> "Original Voice"
    ReminderMode.TTS -> "Spoken TTS"
    ReminderMode.SILENT_NOTIFICATION -> "Silent"
    ReminderMode.COMBINATION -> "Voice + Alert"
}

fun Recurrence.displayLabel(): String = when (this) {
    Recurrence.NONE -> "Once"
    Recurrence.DAILY -> "Daily"
    Recurrence.WEEKDAYS -> "Weekdays"
    Recurrence.WEEKLY -> "Weekly"
    Recurrence.MONTHLY -> "Monthly"
    Recurrence.CUSTOM -> "Custom"
}

@Composable
fun SmritiCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    elevated: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = SmritiTheme.palette
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(SmritiRadius.md),
        color = if (elevated) palette.elevatedSurface else palette.surface,
        border = BorderStroke(1.dp, palette.borderSubtle)
    ) {
        content()
    }
}

@Composable
fun PriorityBadge(priority: TaskPriority, modifier: Modifier = Modifier) {
    val color = priorityColor(priority)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(SmritiRadius.pill),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = priority.name.lowercase().replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun SmritiChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = SmritiTheme.palette.primary
) {
    val palette = SmritiTheme.palette
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(SmritiRadius.pill),
        color = if (selected) accentColor.copy(alpha = 0.18f) else palette.elevatedSurface,
        border = BorderStroke(
            1.dp,
            if (selected) accentColor else palette.borderSubtle
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) accentColor else palette.secondaryText,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
fun WaveformBars(
    samples: List<Float>,
    barColor: Color = SmritiTheme.palette.voice,
    modifier: Modifier = Modifier
) {
    val display = if (samples.isEmpty()) List(24) { 0.18f } else samples.takeLast(32)
    Row(
        modifier = modifier.height(44.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        display.forEach { amp ->
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((8 + (amp.coerceIn(0.05f, 1f) * 32)).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(barColor)
            )
        }
    }
}

@Composable
fun QuickScheduleRow(
    onSelectMillis: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val now = System.currentTimeMillis()
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(now).atZone(zone)
    val tonight7Pm = today.withHour(19).withMinute(0).withSecond(0).withNano(0)
        .let { if (it.isBefore(today)) it.plusDays(1) else it }
        .toInstant().toEpochMilli()
    val tomorrow9Am = today.plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0)
        .toInstant().toEpochMilli()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
    ) {
        SmritiChip(label = "In 15m", selected = false, onClick = { onSelectMillis(now + 15 * 60_000L) })
        SmritiChip(label = "In 30m", selected = false, onClick = { onSelectMillis(now + 30 * 60_000L) })
        SmritiChip(label = "In 1h", selected = false, onClick = { onSelectMillis(now + 60 * 60_000L) })
        SmritiChip(label = "7:00 PM", selected = false, onClick = { onSelectMillis(tonight7Pm) })
        SmritiChip(label = "Tomorrow 9 AM", selected = false, onClick = { onSelectMillis(tomorrow9Am) })
    }
}

@Composable
fun SmritiEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val palette = SmritiTheme.palette
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = SmritiSpacing.xxl, horizontal = SmritiSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(palette.elevatedSurface),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = palette.mutedText, modifier = Modifier.size(26.dp))
        }
        Spacer(modifier = Modifier.height(SmritiSpacing.md))
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
        Spacer(modifier = Modifier.height(SmritiSpacing.xs))
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = palette.secondaryText)
    }
}

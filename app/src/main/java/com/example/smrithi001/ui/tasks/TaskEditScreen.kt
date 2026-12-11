package com.example.smrithi001.ui.tasks

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smrithi001.core.TimeUtils
import com.example.smrithi001.domain.model.Recurrence
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.TaskPriority
import com.example.smrithi001.ui.AppViewModelProvider
import com.example.smrithi001.ui.components.QuickScheduleRow
import com.example.smrithi001.ui.components.SmritiCard
import com.example.smrithi001.ui.components.SmritiChip
import com.example.smrithi001.ui.components.displayLabel
import com.example.smrithi001.ui.theme.SmritiRadius
import com.example.smrithi001.ui.theme.SmritiSpacing
import com.example.smrithi001.ui.theme.SmritiTheme
import java.time.Instant
import java.time.ZoneId

@Composable
fun TaskEditScreen(
    taskId: String?,
    navigateBack: () -> Unit,
    viewModel: TaskEditViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsState()
    val palette = SmritiTheme.palette
    val context = LocalContext.current

    LaunchedEffect(taskId) {
        viewModel.loadTask(taskId)
    }

    LaunchedEffect(state.saveCompleted) {
        if (state.saveCompleted) navigateBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SmritiSpacing.lg, vertical = SmritiSpacing.md),
        verticalArrangement = Arrangement.spacedBy(SmritiSpacing.md)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = navigateBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.primaryText)
            }
            Text(
                text = if (state.isNew) "New Reminder" else "Edit Reminder",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.primaryText
            )
        }

        OutlinedTextField(
            value = state.title,
            onValueChange = viewModel::updateTitle,
            label = { Text("Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = state.description,
            onValueChange = viewModel::updateDescription,
            label = { Text("Description") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        SmritiCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(SmritiSpacing.md),
                verticalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Scheduled", style = MaterialTheme.typography.labelMedium, color = palette.secondaryText)
                        Text(
                            text = TimeUtils.formatFullDateTime(state.scheduledDateTimeMillis, state.zoneId),
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.primaryText
                        )
                    }
                    TextButton(
                        onClick = {
                            val current = Instant.ofEpochMilli(state.scheduledDateTimeMillis)
                                .atZone(ZoneId.systemDefault())
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    TimePickerDialog(
                                        context,
                                        { _, h, min ->
                                            val updated = current.withYear(y).withMonth(m + 1)
                                                .withDayOfMonth(d).withHour(h).withMinute(min)
                                                .withSecond(0).withNano(0)
                                            viewModel.updateScheduledTime(updated.toInstant().toEpochMilli())
                                        },
                                        current.hour,
                                        current.minute,
                                        false
                                    ).show()
                                },
                                current.year,
                                current.monthValue - 1,
                                current.dayOfMonth
                            ).show()
                        }
                    ) {
                        Text("Change")
                    }
                }
                QuickScheduleRow(onSelectMillis = viewModel::updateScheduledTime)
            }
        }

        Text("Priority", style = MaterialTheme.typography.labelMedium, color = palette.secondaryText)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
        ) {
            TaskPriority.entries.forEach { p ->
                SmritiChip(
                    label = p.name.lowercase().replaceFirstChar { it.uppercase() },
                    selected = state.priority == p,
                    onClick = { viewModel.updatePriority(p) }
                )
            }
        }

        Text("Repeat", style = MaterialTheme.typography.labelMedium, color = palette.secondaryText)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
        ) {
            Recurrence.entries.forEach { r ->
                SmritiChip(
                    label = r.displayLabel(),
                    selected = state.recurrence == r,
                    onClick = { viewModel.updateRecurrence(r) }
                )
            }
        }

        Text("Audio Mode", style = MaterialTheme.typography.labelMedium, color = palette.secondaryText)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
        ) {
            ReminderMode.entries.forEach { mode ->
                SmritiChip(
                    label = mode.displayLabel(),
                    selected = state.reminderMode == mode,
                    onClick = { viewModel.updateReminderMode(mode) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Call my attention", style = MaterialTheme.typography.bodyMedium, color = palette.primaryText)
            Switch(checked = state.callAttention, onCheckedChange = viewModel::updateCallAttention)
        }

        Spacer(modifier = Modifier.height(SmritiSpacing.sm))

        Button(
            onClick = viewModel::saveTask,
            enabled = state.title.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(SmritiRadius.pill),
            colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
        ) {
            Text("Save Changes", style = MaterialTheme.typography.labelLarge)
        }
    }
}

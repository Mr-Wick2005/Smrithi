package com.example.smrithi001.ui.capture

import android.Manifest
import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smrithi001.core.TimeUtils
import com.example.smrithi001.domain.model.Recurrence
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.TaskPriority
import com.example.smrithi001.domain.parser.AmbiguityPrompt
import com.example.smrithi001.ui.AppViewModelProvider
import com.example.smrithi001.ui.components.PriorityBadge
import com.example.smrithi001.ui.components.QuickScheduleRow
import com.example.smrithi001.ui.components.SmritiCard
import com.example.smrithi001.ui.components.SmritiChip
import com.example.smrithi001.ui.components.WaveformBars
import com.example.smrithi001.ui.components.displayLabel
import com.example.smrithi001.ui.theme.SmritiRadius
import com.example.smrithi001.ui.theme.SmritiSpacing
import com.example.smrithi001.ui.theme.SmritiTheme
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

@Composable
fun CaptureScreen(
    initialKind: CaptureKind = CaptureKind.VOICE,
    onSaved: () -> Unit,
    viewModel: CaptureViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsState()
    val isPlaying by viewModel.isPlayingAudio.collectAsState()
    val isDictating by viewModel.isDictating.collectAsState()
    val speechError by viewModel.speechError.collectAsState()
    val palette = SmritiTheme.palette
    val context = LocalContext.current

    LaunchedEffect(initialKind) {
        viewModel.setKind(initialKind)
    }

    LaunchedEffect(state.savedSuccess) {
        if (state.savedSuccess) onSaved()
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceCapture()
        }
    }

    val audioMemoPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startAudioMemoCapture()
        }
    }

    val dictateLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                viewModel.applyDictatedText(spoken)
            }
        }
    }

    val openDateTimePicker = {
        val current = Instant.ofEpochMilli(state.scheduledMillis).atZone(ZoneId.systemDefault())
        DatePickerDialog(
            context,
            { _, y, m, d ->
                TimePickerDialog(
                    context,
                    { _, h, min ->
                        val updated = current.withYear(y).withMonth(m + 1)
                            .withDayOfMonth(d).withHour(h).withMinute(min)
                            .withSecond(0).withNano(0)
                        viewModel.setScheduledMillis(updated.toInstant().toEpochMilli())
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SmritiSpacing.lg, vertical = SmritiSpacing.md),
        verticalArrangement = Arrangement.spacedBy(SmritiSpacing.md)
    ) {
        Text(
            text = "Capture",
            style = MaterialTheme.typography.headlineMedium,
            color = palette.primaryText
        )

        Row(horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)) {
            SmritiChip(
                label = "Voice",
                selected = state.kind == CaptureKind.VOICE,
                onClick = { viewModel.setKind(CaptureKind.VOICE) },
                accentColor = palette.voice
            )
            SmritiChip(
                label = "Text",
                selected = state.kind == CaptureKind.REMINDER,
                onClick = { viewModel.setKind(CaptureKind.REMINDER) },
                accentColor = palette.primary
            )
            SmritiChip(
                label = "Note",
                selected = state.kind == CaptureKind.NOTE,
                onClick = { viewModel.setKind(CaptureKind.NOTE) },
                accentColor = palette.accent
            )
        }

        if (state.kind == CaptureKind.VOICE) {
            SmritiCard(elevated = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SmritiSpacing.lg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(SmritiSpacing.md)
                ) {
                    Text(
                        text = when {
                            state.isRecording || isDictating -> "Listening..."
                            state.audioPath != null -> "Voice memo captured"
                            state.transcript.isNotBlank() -> "Speech recognized"
                            else -> "Tap to speak"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryText
                    )

                    if (state.isRecording || isDictating || state.audioPath != null) {
                        val mins = state.recordingSeconds / 60
                        val secs = state.recordingSeconds % 60
                        Text(
                            text = String.format(Locale.US, "%02d:%02d", mins, secs),
                            style = MaterialTheme.typography.headlineSmall,
                            color = if (state.isRecording || isDictating) palette.voice else palette.secondaryText
                        )
                        WaveformBars(
                            samples = state.waveformSamples,
                            barColor = if (state.isRecording || isDictating) palette.voice else palette.mutedText
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(
                                    if (state.isRecording || isDictating) palette.danger else palette.voice
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            IconButton(
                                onClick = {
                                    if (state.isRecording || isDictating) {
                                        viewModel.stopVoiceCapture()
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            viewModel.startVoiceCapture()
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                modifier = Modifier.size(76.dp)
                            ) {
                                Icon(
                                    imageVector = if (state.isRecording || isDictating) Icons.Filled.Stop else Icons.Filled.Mic,
                                    contentDescription = if (state.isRecording || isDictating) "Stop speaking" else "Tap to speak",
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }

                        if (state.audioPath != null && !state.isRecording) {
                            OutlinedButton(onClick = { viewModel.togglePlayback() }) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isPlaying) "Stop" else "Play")
                            }
                            IconButton(onClick = { viewModel.clearRecording() }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear recording", tint = palette.mutedText)
                            }
                        }
                    }

                    Text(
                        text = "Speak naturally. I'll set the reminder for you.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryText
                    )

                    if ((!viewModel.isSpeechRecognitionAvailable() || speechError != null) && !state.isRecording && !isDictating) {
                        TextButton(
                            onClick = {
                                val languageTag = Locale.getDefault().toLanguageTag().ifBlank { "en-US" }
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(
                                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                    )
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your reminder...")
                                }
                                runCatching { dictateLauncher.launch(intent) }
                            }
                        ) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("System Voice Input")
                        }
                    }

                    if (viewModel.isSpeechRecognitionAvailable() && !state.isRecording && !isDictating) {
                        TextButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    viewModel.startAudioMemoCapture()
                                } else {
                                    audioMemoPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Record Audio Memo Instead")
                        }
                    }

                    speechError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.warning
                        )
                    }
                }
            }
        }

        if (state.kind != CaptureKind.NOTE) {
            OutlinedTextField(
                value = state.naturalInput,
                onValueChange = viewModel::updateNaturalInput,
                label = { Text("Or type your reminder...") },
                placeholder = { Text("e.g. Tomorrow at 9 AM remind me to submit assignment, high priority") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            if (state.isUnderstanding) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Understanding your reminder...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryText
                    )
                }
            }

            if (!state.hasParsedPreview) {
                Button(
                    onClick = { viewModel.processNaturalInput() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(SmritiRadius.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Create Reminder", style = MaterialTheme.typography.labelLarge)
                }
            }
        } else {
            // Note capture mode
            OutlinedTextField(
                value = state.title,
                onValueChange = viewModel::updateTitle,
                label = { Text("Note title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.description,
                onValueChange = viewModel::updateDescription,
                label = { Text("Memory details") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.tagsText,
                onValueChange = viewModel::updateTagsText,
                label = { Text("Tags (comma separated)") },
                placeholder = { Text("work, ideas, family") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Ambiguity Resolution Card
        state.ambiguity?.let { ambiguity ->
            if (state.kind != CaptureKind.NOTE) {
                SmritiCard(elevated = true) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(SmritiSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
                    ) {
                        when (ambiguity) {
                            is AmbiguityPrompt.AmbiguousAmPm -> {
                                Text(
                                    text = "Did you mean ${ambiguity.amLabel} or ${ambiguity.pmLabel}?",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.primaryText
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)) {
                                    SmritiChip(
                                        label = ambiguity.amLabel,
                                        selected = false,
                                        onClick = { viewModel.resolveAmbiguousAmPm(isPm = false) }
                                    )
                                    SmritiChip(
                                        label = ambiguity.pmLabel,
                                        selected = false,
                                        onClick = { viewModel.resolveAmbiguousAmPm(isPm = true) }
                                    )
                                }
                            }
                            is AmbiguityPrompt.MissingTime,
                            is AmbiguityPrompt.MissingSchedule -> {
                                Text(
                                    text = "When should I remind you?",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.primaryText
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
                                ) {
                                    SmritiChip(
                                        label = "Morning (9 AM)",
                                        selected = false,
                                        onClick = { viewModel.resolveMissingTime(9, 0) }
                                    )
                                    SmritiChip(
                                        label = "Afternoon (2 PM)",
                                        selected = false,
                                        onClick = { viewModel.resolveMissingTime(14, 0) }
                                    )
                                    SmritiChip(
                                        label = "Evening (6 PM)",
                                        selected = false,
                                        onClick = { viewModel.resolveMissingTime(18, 0) }
                                    )
                                    SmritiChip(
                                        label = "Pick time",
                                        selected = false,
                                        onClick = openDateTimePicker
                                    )
                                }
                            }
                            is AmbiguityPrompt.InvalidDate -> {
                                Text(
                                    text = "Please pick a valid date and time.",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.warning
                                )
                                OutlinedButton(onClick = openDateTimePicker) {
                                    Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Pick Date & Time")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Confirmation Preview Card ("I'll remind you")
        AnimatedVisibility(visible = state.hasParsedPreview && state.kind != CaptureKind.NOTE) {
            SmritiCard(elevated = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SmritiSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "I'll remind you",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accent
                        )
                        state.parsedHint?.let { hint ->
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondaryText
                            )
                        }
                    }

                    Text(
                        text = state.title.ifBlank { "Untitled reminder" },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.primaryText
                    )

                    val relDay = TimeUtils.formatRelativeDay(state.scheduledMillis)
                    val timeLabel = TimeUtils.formatTime(state.scheduledMillis)
                    Text(
                        text = "$relDay · $timeLabel",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.primaryText
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PriorityBadge(state.priority)
                        Text(
                            text = "Repeat · ${state.recurrence.displayLabel()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.secondaryText
                        )
                    }

                    if (state.audioPath != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.xs)
                        ) {
                            Icon(
                                Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = palette.voice,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Original voice available",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.voice
                            )
                        }
                    }

                    if (state.transcript.isNotBlank()) {
                        Text(
                            text = "\"${state.transcript}\"",
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = palette.secondaryText
                        )
                    }

                    Spacer(modifier = Modifier.height(SmritiSpacing.xs))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.toggleAdvancedEdit() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(SmritiRadius.pill)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (state.showAdvancedEdit) "Hide Edit" else "Edit")
                        }
                        Button(
                            onClick = viewModel::save,
                            modifier = Modifier.weight(1.4f),
                            shape = RoundedCornerShape(SmritiRadius.pill),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                        ) {
                            Text("Save Reminder")
                        }
                    }
                }
            }
        }

        // Optional Advanced Editing Fallback
        AnimatedVisibility(visible = state.showAdvancedEdit && state.kind != CaptureKind.NOTE) {
            SmritiCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SmritiSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
                ) {
                    Text(
                        text = "Edit details",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.primaryText
                    )

                    OutlinedTextField(
                        value = state.title,
                        onValueChange = viewModel::updateTitle,
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Scheduled for", style = MaterialTheme.typography.labelMedium, color = palette.secondaryText)
                            Text(
                                text = TimeUtils.formatFullDateTime(state.scheduledMillis),
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.primaryText
                            )
                        }
                        TextButton(onClick = openDateTimePicker) {
                            Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick")
                        }
                    }

                    QuickScheduleRow(onSelectMillis = viewModel::setScheduledMillis)

                    Text("Priority", style = MaterialTheme.typography.labelMedium, color = palette.secondaryText)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
                    ) {
                        TaskPriority.entries.forEach { p ->
                            SmritiChip(
                                label = p.name.lowercase().replaceFirstChar { it.uppercase() },
                                selected = state.priority == p,
                                onClick = { viewModel.setPriority(p) }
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
                                onClick = { viewModel.setRecurrence(r) }
                            )
                        }
                    }

                    if (state.recurrence == Recurrence.CUSTOM) {
                        Row(horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)) {
                            listOf(2, 3, 5, 10, 14).forEach { days ->
                                SmritiChip(
                                    label = "${days}d",
                                    selected = state.customIntervalDays == days,
                                    onClick = { viewModel.setCustomIntervalDays(days) }
                                )
                            }
                        }
                    }

                    Text("Reminder audio mode", style = MaterialTheme.typography.labelMedium, color = palette.secondaryText)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
                    ) {
                        ReminderMode.entries.forEach { mode ->
                            SmritiChip(
                                label = mode.displayLabel(),
                                selected = state.reminderMode == mode,
                                onClick = { viewModel.setReminderMode(mode) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Call my attention", style = MaterialTheme.typography.bodyMedium, color = palette.primaryText)
                            Text(
                                "Full-screen incoming reminder experience",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondaryText
                            )
                        }
                        Switch(checked = state.callAttention, onCheckedChange = viewModel::setCallAttention)
                    }
                }
            }
        }

        state.errorMessage?.let { err ->
            Text(text = err, style = MaterialTheme.typography.bodySmall, color = palette.danger)
        }

        if (state.kind == CaptureKind.NOTE) {
            Button(
                onClick = viewModel::save,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(SmritiRadius.pill),
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
            ) {
                Text("Save Memory", style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(modifier = Modifier.height(SmritiSpacing.lg))
    }
}

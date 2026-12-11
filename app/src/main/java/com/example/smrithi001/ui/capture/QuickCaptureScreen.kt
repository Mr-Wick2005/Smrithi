package com.example.smrithi001.ui.capture

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.smrithi001.R
import com.example.smrithi001.domain.parser.AmbiguityPrompt
import com.example.smrithi001.ui.components.SmritiChip
import com.example.smrithi001.ui.components.WaveformBars
import com.example.smrithi001.ui.theme.SmritiRadius
import com.example.smrithi001.ui.theme.SmritiSpacing
import com.example.smrithi001.ui.theme.SmritiTheme
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

@Composable
fun QuickCaptureScreen(
    state: QuickCaptureUiState,
    onRetry: () -> Unit,
    onRequestPermission: () -> Unit,
    onStopEarly: () -> Unit,
    onResolveClarification: (Long) -> Unit,
    onResolveAmPm: (java.time.LocalDate, Int, Int) -> Unit,
    onCancel: () -> Unit,
    onAutoFinish: () -> Unit
) {
    val palette = SmritiTheme.palette

    LaunchedEffect(state) {
        if (state is QuickCaptureUiState.Success) {
            delay(1600L)
            onAutoFinish()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.background,
                        palette.surface,
                        palette.background
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = SmritiSpacing.xl, vertical = SmritiSpacing.lg)
    ) {
        // Minimal Smrithi branding header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.smrithi_logo),
                contentDescription = "Smrithi logo",
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Spacer(modifier = Modifier.width(SmritiSpacing.sm))
            Text(
                text = "Smrithi",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.primaryText
            )
            Spacer(modifier = Modifier.width(SmritiSpacing.sm))
            Surface(
                shape = RoundedCornerShape(SmritiRadius.pill),
                color = palette.primary.copy(alpha = 0.16f)
            ) {
                Text(
                    text = "Quick Capture",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Center dynamic state area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(targetState = state, label = "quick_capture_state") { current ->
                when (current) {
                    is QuickCaptureUiState.CheckingPermission -> {
                        CheckingPermissionView()
                    }
                    is QuickCaptureUiState.Listening -> {
                        ListeningView(
                            partialTranscript = current.partialTranscript,
                            waveformSamples = current.waveformSamples,
                            onStopEarly = onStopEarly
                        )
                    }
                    is QuickCaptureUiState.Processing -> {
                        ProcessingView(transcript = current.transcript)
                    }
                    is QuickCaptureUiState.NeedsClarification -> {
                        ClarificationView(
                            state = current,
                            onResolveClarification = onResolveClarification,
                            onResolveAmPm = onResolveAmPm
                        )
                    }
                    is QuickCaptureUiState.Success -> {
                        SuccessView(
                            title = current.title,
                            scheduleLabel = current.scheduleLabel
                        )
                    }
                    is QuickCaptureUiState.Error -> {
                        ErrorView(
                            state = current,
                            onRetry = onRetry,
                            onRequestPermission = onRequestPermission
                        )
                    }
                }
            }
        }

        // Bottom cancel action (hidden on success since it auto-closes)
        if (state !is QuickCaptureUiState.Success) {
            TextButton(
                onClick = onCancel,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = SmritiSpacing.sm)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Cancel quick capture",
                    tint = palette.secondaryText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(SmritiSpacing.xs))
                Text(
                    text = "Cancel",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.secondaryText
                )
            }
        }
    }
}

@Composable
private fun CheckingPermissionView() {
    val palette = SmritiTheme.palette
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SmritiSpacing.md)
    ) {
        CircularProgressIndicator(
            color = palette.primary,
            modifier = Modifier.size(40.dp)
        )
        Text(
            text = "Preparing microphone...",
            style = MaterialTheme.typography.titleMedium,
            color = palette.secondaryText
        )
    }
}

@Composable
private fun ListeningView(
    partialTranscript: String,
    waveformSamples: List<Float>,
    onStopEarly: () -> Unit
) {
    val palette = SmritiTheme.palette
    val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SmritiSpacing.lg)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(palette.primary.copy(alpha = 0.14f))
            )
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(palette.primary.copy(alpha = 0.24f))
            )
            Surface(
                onClick = onStopEarly,
                shape = CircleShape,
                color = palette.primary,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Listening microphone",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }

        Text(
            text = "Smrithi is listening",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = palette.primaryText,
            textAlign = TextAlign.Center
        )

        WaveformBars(
            samples = waveformSamples,
            barColor = palette.accent
        )

        Surface(
            shape = RoundedCornerShape(SmritiRadius.md),
            color = palette.elevatedSurface.copy(alpha = 0.7f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, palette.borderSubtle, RoundedCornerShape(SmritiRadius.md))
        ) {
            Text(
                text = partialTranscript.ifBlank { "Speak your reminder, e.g. \"Remind me tomorrow at 8 AM to submit my assignment\"" },
                style = MaterialTheme.typography.bodyLarge,
                color = if (partialTranscript.isBlank()) palette.mutedText else palette.primaryText,
                textAlign = TextAlign.Center,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(SmritiSpacing.lg)
            )
        }
    }
}

@Composable
private fun ProcessingView(transcript: String) {
    val palette = SmritiTheme.palette
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SmritiSpacing.lg)
    ) {
        CircularProgressIndicator(
            color = palette.accent,
            modifier = Modifier.size(48.dp)
        )
        Text(
            text = "Setting your reminder...",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Medium,
            color = palette.primaryText,
            textAlign = TextAlign.Center
        )
        Text(
            text = "\"$transcript\"",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.secondaryText,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClarificationView(
    state: QuickCaptureUiState.NeedsClarification,
    onResolveClarification: (Long) -> Unit,
    onResolveAmPm: (java.time.LocalDate, Int, Int) -> Unit
) {
    val palette = SmritiTheme.palette
    val zone = ZoneId.systemDefault()
    val now = System.currentTimeMillis()
    val today = Instant.ofEpochMilli(now).atZone(zone)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SmritiSpacing.md)
    ) {
        Text(
            text = state.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = palette.primaryText,
            textAlign = TextAlign.Center
        )

        val promptText = when (state.ambiguity) {
            is AmbiguityPrompt.AmbiguousAmPm -> "Did you mean AM or PM?"
            is AmbiguityPrompt.MissingTime -> "What time should I remind you?"
            is AmbiguityPrompt.MissingSchedule -> "When should I remind you?"
            is AmbiguityPrompt.InvalidDate -> "Pick a valid time"
        }

        Text(
            text = promptText,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.secondaryText,
            textAlign = TextAlign.Center
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.sm, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
        ) {
            when (val amb = state.ambiguity) {
                is AmbiguityPrompt.AmbiguousAmPm -> {
                    val amHour = if (amb.hour12 == 12) 0 else amb.hour12
                    val pmHour = if (amb.hour12 == 12) 12 else amb.hour12 + 12
                    SmritiChip(
                        label = amb.amLabel,
                        selected = false,
                        onClick = { onResolveAmPm(today.toLocalDate(), amHour, amb.minute) }
                    )
                    SmritiChip(
                        label = amb.pmLabel,
                        selected = false,
                        onClick = { onResolveAmPm(today.toLocalDate(), pmHour, amb.minute) }
                    )
                }
                is AmbiguityPrompt.MissingTime -> {
                    listOf(
                        9 to "9:00 AM",
                        14 to "2:00 PM",
                        19 to "7:00 PM"
                    ).forEach { (hour, label) ->
                        val millis = ZonedDateTime.of(amb.date, LocalTime.of(hour, 0), zone)
                            .toInstant()
                            .toEpochMilli()
                        if (millis > now) {
                            SmritiChip(
                                label = label,
                                selected = false,
                                onClick = { onResolveClarification(millis) }
                            )
                        }
                    }
                }
                else -> {
                    val tonight7Pm = today.withHour(19).withMinute(0).withSecond(0).withNano(0)
                        .let { if (it.isBefore(today)) it.plusDays(1) else it }
                        .toInstant().toEpochMilli()
                    val tomorrow8Am = today.plusDays(1).withHour(8).withMinute(0).withSecond(0).withNano(0)
                        .toInstant().toEpochMilli()
                    SmritiChip(
                        label = "In 1 hour",
                        selected = false,
                        onClick = { onResolveClarification(now + 3_600_000L) }
                    )
                    SmritiChip(
                        label = "7:00 PM",
                        selected = false,
                        onClick = { onResolveClarification(tonight7Pm) }
                    )
                    SmritiChip(
                        label = "Tomorrow 8 AM",
                        selected = false,
                        onClick = { onResolveClarification(tomorrow8Am) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SuccessView(
    title: String,
    scheduleLabel: String
) {
    val palette = SmritiTheme.palette
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SmritiSpacing.md)
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(palette.success.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Reminder set",
                tint = palette.success,
                modifier = Modifier.size(38.dp)
            )
        }
        Text(
            text = "Reminder set",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = palette.primaryText,
            textAlign = TextAlign.Center
        )
        Text(
            text = "$title · $scheduleLabel",
            style = MaterialTheme.typography.bodyLarge,
            color = palette.secondaryText,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ErrorView(
    state: QuickCaptureUiState.Error,
    onRetry: () -> Unit,
    onRequestPermission: () -> Unit
) {
    val palette = SmritiTheme.palette
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SmritiSpacing.lg)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(palette.danger.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = "Quick capture error",
                tint = palette.danger,
                modifier = Modifier.size(34.dp)
            )
        }

        Text(
            text = state.message,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.primaryText,
            textAlign = TextAlign.Center
        )

        if (state.isPermissionDenied) {
            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                shape = RoundedCornerShape(SmritiRadius.md)
            ) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(SmritiSpacing.sm))
                Text("Grant Microphone Access")
            }
        } else if (state.canRetry) {
            OutlinedButton(
                onClick = onRetry,
                shape = RoundedCornerShape(SmritiRadius.md)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(SmritiSpacing.sm))
                Text("Try Again")
            }
        }
    }
}

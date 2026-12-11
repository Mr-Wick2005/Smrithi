package com.example.smrithi001.ui.capture

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smrithi001.core.TimeUtils
import com.example.smrithi001.domain.model.TaskPriority
import com.example.smrithi001.domain.parser.AmbiguityPrompt
import com.example.smrithi001.domain.parser.RecurrenceRule
import com.example.smrithi001.domain.parser.ReminderParser
import com.example.smrithi001.domain.service.CreateReminderResult
import com.example.smrithi001.domain.service.ReminderCreator
import com.example.smrithi001.voice.SpeechRecognitionManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

sealed interface QuickCaptureUiState {
    data object CheckingPermission : QuickCaptureUiState

    data class Listening(
        val partialTranscript: String = "",
        val waveformSamples: List<Float> = emptyList()
    ) : QuickCaptureUiState

    data class Processing(
        val transcript: String
    ) : QuickCaptureUiState

    data class NeedsClarification(
        val transcript: String,
        val title: String,
        val ambiguity: AmbiguityPrompt,
        val priority: TaskPriority,
        val recurrence: RecurrenceRule,
        val confidence: Float?
    ) : QuickCaptureUiState

    data class Success(
        val title: String,
        val scheduleLabel: String
    ) : QuickCaptureUiState

    data class Error(
        val message: String,
        val isPermissionDenied: Boolean = false,
        val canRetry: Boolean = true
    ) : QuickCaptureUiState
}

class QuickCaptureViewModel(
    private val speechRecognitionManager: SpeechRecognitionManager,
    private val reminderParser: ReminderParser,
    private val reminderCreator: ReminderCreator
) : ViewModel() {

    private val _uiState = MutableStateFlow<QuickCaptureUiState>(QuickCaptureUiState.CheckingPermission)
    val uiState: StateFlow<QuickCaptureUiState> = _uiState.asStateFlow()

    private var waveformJob: Job? = null
    private var errorObserverJob: Job? = null
    private var hasHandledFinalResult = false

    init {
        errorObserverJob = viewModelScope.launch {
            speechRecognitionManager.lastError.collect { err ->
                if (err != null && _uiState.value is QuickCaptureUiState.Listening && !hasHandledFinalResult) {
                    waveformJob?.cancel()
                    _uiState.value = QuickCaptureUiState.Error(
                        message = err,
                        isPermissionDenied = false,
                        canRetry = true
                    )
                }
            }
        }
    }

    fun onPermissionGranted() {
        startListening()
    }

    fun onPermissionDenied() {
        waveformJob?.cancel()
        speechRecognitionManager.cancel()
        _uiState.value = QuickCaptureUiState.Error(
            message = "Microphone permission is required for Quick Capture.",
            isPermissionDenied = true,
            canRetry = true
        )
    }

    fun startListening() {
        if (!speechRecognitionManager.isAvailable()) {
            _uiState.value = QuickCaptureUiState.Error(
                message = "Speech recognition is not available on this device.",
                isPermissionDenied = false,
                canRetry = false
            )
            return
        }

        hasHandledFinalResult = false
        speechRecognitionManager.clearError()
        _uiState.value = QuickCaptureUiState.Listening()

        waveformJob?.cancel()
        waveformJob = viewModelScope.launch {
            while (true) {
                delay(120L)
                val current = _uiState.value
                if (current !is QuickCaptureUiState.Listening) break
                val amp = speechRecognitionManager.rmsLevel.value
                _uiState.value = current.copy(
                    waveformSamples = (current.waveformSamples + amp).takeLast(28)
                )
            }
        }

        speechRecognitionManager.startListening { result ->
            if (!result.isFinal) {
                val current = _uiState.value
                if (current is QuickCaptureUiState.Listening && result.text.isNotBlank()) {
                    _uiState.value = current.copy(partialTranscript = result.text)
                }
            } else {
                if (hasHandledFinalResult) return@startListening
                hasHandledFinalResult = true
                waveformJob?.cancel()

                val spoken = result.text.trim()
                if (spoken.isBlank()) {
                    _uiState.value = QuickCaptureUiState.Error(
                        message = "No speech was detected. Please try again.",
                        isPermissionDenied = false,
                        canRetry = true
                    )
                } else {
                    processTranscript(spoken)
                }
            }
        }
    }

    fun stopAndProcessEarly() {
        val current = _uiState.value
        if (current is QuickCaptureUiState.Listening) {
            speechRecognitionManager.stopListening()
        }
    }

    private fun processTranscript(transcript: String) {
        _uiState.value = QuickCaptureUiState.Processing(transcript = transcript)
        viewModelScope.launch {
            runCatching {
                val now = System.currentTimeMillis()
                val zone = ZoneId.systemDefault()
                val parseResult = reminderParser.parse(
                    input = transcript,
                    source = "voice",
                    nowMillis = now,
                    zoneId = zone
                )
                val schema = parseResult.schema
                val resolvedTitle = schema.title.trim().ifBlank { transcript.take(80) }

                when (val ambiguity = parseResult.ambiguity) {
                    is AmbiguityPrompt.InvalidDate -> {
                        _uiState.value = QuickCaptureUiState.Error(
                            message = "Couldn't understand the date \"${ambiguity.rawDateText}\". Please try again.",
                            isPermissionDenied = false,
                            canRetry = true
                        )
                    }
                    is AmbiguityPrompt.AmbiguousAmPm,
                    is AmbiguityPrompt.MissingTime,
                    is AmbiguityPrompt.MissingSchedule -> {
                        _uiState.value = QuickCaptureUiState.NeedsClarification(
                            transcript = transcript,
                            title = resolvedTitle,
                            ambiguity = ambiguity,
                            priority = schema.priority,
                            recurrence = schema.recurrence,
                            confidence = schema.confidence.overall
                        )
                    }
                    null -> {
                        val scheduledMillis = schema.scheduledAtMillis
                        if (scheduledMillis == null) {
                            _uiState.value = QuickCaptureUiState.NeedsClarification(
                                transcript = transcript,
                                title = resolvedTitle,
                                ambiguity = AmbiguityPrompt.MissingSchedule,
                                priority = schema.priority,
                                recurrence = schema.recurrence,
                                confidence = schema.confidence.overall
                            )
                        } else {
                            saveReminder(
                                title = resolvedTitle,
                                description = schema.description.ifBlank { resolvedTitle },
                                transcript = transcript,
                                scheduledMillis = scheduledMillis,
                                priority = schema.priority,
                                recurrence = schema.recurrence,
                                confidence = schema.confidence.overall,
                                nowMillis = now
                            )
                        }
                    }
                }
            }.onFailure { err ->
                _uiState.value = QuickCaptureUiState.Error(
                    message = err.localizedMessage ?: "Failed to process your reminder. Please try again.",
                    isPermissionDenied = false,
                    canRetry = true
                )
            }
        }
    }

    fun resolveClarification(scheduledMillis: Long) {
        val current = _uiState.value as? QuickCaptureUiState.NeedsClarification ?: return
        _uiState.value = QuickCaptureUiState.Processing(transcript = current.transcript)
        viewModelScope.launch {
            runCatching {
                saveReminder(
                    title = current.title,
                    description = current.title,
                    transcript = current.transcript,
                    scheduledMillis = scheduledMillis,
                    priority = current.priority,
                    recurrence = current.recurrence,
                    confidence = current.confidence,
                    nowMillis = System.currentTimeMillis()
                )
            }.onFailure { err ->
                _uiState.value = QuickCaptureUiState.Error(
                    message = err.localizedMessage ?: "Failed to save reminder.",
                    isPermissionDenied = false,
                    canRetry = true
                )
            }
        }
    }

    fun resolveAmPm(date: LocalDate, hour24: Int, minute: Int) {
        val zone = ZoneId.systemDefault()
        val millis = ZonedDateTime.of(date, LocalTime.of(hour24, minute), zone)
            .toInstant()
            .toEpochMilli()
        val now = System.currentTimeMillis()
        val adjusted = if (millis < now) {
            Instant.ofEpochMilli(millis).atZone(zone).plusDays(1).toInstant().toEpochMilli()
        } else {
            millis
        }
        resolveClarification(adjusted)
    }

    private suspend fun saveReminder(
        title: String,
        description: String,
        transcript: String,
        scheduledMillis: Long,
        priority: TaskPriority,
        recurrence: RecurrenceRule,
        confidence: Float?,
        nowMillis: Long
    ) {
        when (
            val result = reminderCreator.createReminder(
                title = title,
                description = description,
                transcript = transcript,
                scheduledMillis = scheduledMillis,
                priority = priority,
                recurrence = recurrence,
                sourceType = "voice",
                confidence = confidence,
                nowMillis = nowMillis
            )
        ) {
            is CreateReminderResult.Invalid -> {
                _uiState.value = QuickCaptureUiState.Error(
                    message = result.reason,
                    isPermissionDenied = false,
                    canRetry = true
                )
            }
            is CreateReminderResult.Success -> {
                val task = result.task
                val day = TimeUtils.formatRelativeDay(task.scheduledDateTimeMillis, task.zoneId, nowMillis)
                val time = TimeUtils.formatTime(task.scheduledDateTimeMillis, task.zoneId)
                _uiState.value = QuickCaptureUiState.Success(
                    title = task.title,
                    scheduleLabel = "$day, $time"
                )
            }
        }
    }

    fun cancelCapture() {
        waveformJob?.cancel()
        speechRecognitionManager.cancel()
        speechRecognitionManager.clearError()
    }

    override fun onCleared() {
        cancelCapture()
        errorObserverJob?.cancel()
        super.onCleared()
    }
}

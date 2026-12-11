package com.example.smrithi001.ui.capture

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smrithi001.alarm.ReminderScheduler
import com.example.smrithi001.data.sync.ReminderSyncService
import com.example.smrithi001.domain.model.AppSettings
import com.example.smrithi001.domain.model.Note
import com.example.smrithi001.domain.model.Recurrence
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.domain.model.TaskPriority
import com.example.smrithi001.domain.model.TaskStatus
import com.example.smrithi001.domain.parser.AmbiguityPrompt
import com.example.smrithi001.domain.parser.ParsedReminderSchema
import com.example.smrithi001.domain.parser.ParserConfidence
import com.example.smrithi001.domain.parser.RecurrenceRule
import com.example.smrithi001.domain.parser.ReminderParser
import com.example.smrithi001.domain.parser.ReminderValidator
import com.example.smrithi001.domain.parser.ValidationResult
import com.example.smrithi001.domain.repository.NoteRepository
import com.example.smrithi001.domain.repository.SettingsRepository
import com.example.smrithi001.domain.repository.TaskRepository
import com.example.smrithi001.domain.service.CreateReminderResult
import com.example.smrithi001.domain.service.ReminderCreator
import com.example.smrithi001.voice.AudioPlayerManager
import com.example.smrithi001.voice.SpeechRecognitionManager
import com.example.smrithi001.voice.VoiceRecorder
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

enum class CaptureKind { VOICE, REMINDER, NOTE }

data class CaptureUiState(
    val kind: CaptureKind = CaptureKind.VOICE,
    val naturalInput: String = "",
    val title: String = "",
    val description: String = "",
    val transcript: String = "",
    val tagsText: String = "",
    val attachReminderToVoice: Boolean = true,
    val scheduledMillis: Long = System.currentTimeMillis() + 3_600_000L,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val recurrence: Recurrence = Recurrence.NONE,
    val recurrenceRule: String? = null,
    val customIntervalDays: Int = 2,
    val reminderMode: ReminderMode = ReminderMode.ORIGINAL_VOICE,
    val callAttention: Boolean = false,
    val audioPath: String? = null,
    val isRecording: Boolean = false,
    val isUnderstanding: Boolean = false,
    val hasParsedPreview: Boolean = false,
    val showAdvancedEdit: Boolean = false,
    val ambiguity: AmbiguityPrompt? = null,
    val parserConfidence: Float? = null,
    val recordingSeconds: Int = 0,
    val waveformSamples: List<Float> = emptyList(),
    val parsedHint: String? = null,
    val errorMessage: String? = null,
    val savedSuccess: Boolean = false
)

class CaptureViewModel(
    private val taskRepository: TaskRepository,
    private val noteRepository: NoteRepository,
    private val settingsRepository: SettingsRepository,
    private val reminderScheduler: ReminderScheduler,
    private val audioRecorderManager: VoiceRecorder,
    val audioPlayerManager: AudioPlayerManager,
    private val speechRecognitionManager: SpeechRecognitionManager,
    private val reminderParser: ReminderParser,
    private val reminderSyncService: ReminderSyncService,
    private val reminderCreator: ReminderCreator = ReminderCreator(
        taskRepository = taskRepository,
        settingsRepository = settingsRepository,
        reminderScheduler = reminderScheduler,
        reminderSyncService = reminderSyncService
    )
) : ViewModel() {

    private val _uiState = MutableStateFlow(CaptureUiState())
    val uiState: StateFlow<CaptureUiState> = _uiState.asStateFlow()

    val isPlayingAudio: StateFlow<Boolean> = audioPlayerManager.isPlaying
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isDictating: StateFlow<Boolean> = speechRecognitionManager.isListening
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val speechError: StateFlow<String?> = speechRecognitionManager.lastError
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun isSpeechRecognitionAvailable(): Boolean = speechRecognitionManager.isAvailable()

    private var timerJob: Job? = null
    private var wasDictating = false

    init {
        viewModelScope.launch {
            val settings: AppSettings = settingsRepository.settings.first()
            _uiState.update {
                it.copy(reminderMode = settings.defaultReminderMode)
            }
        }
        viewModelScope.launch {
            speechRecognitionManager.isListening.collect { listening ->
                if (listening) {
                    wasDictating = true
                } else if (wasDictating) {
                    wasDictating = false
                    if (_uiState.value.isRecording && !audioRecorderManager.isRecording.value) {
                        timerJob?.cancel()
                        timerJob = null
                        _uiState.update { it.copy(isRecording = false) }
                    }
                }
            }
        }
    }

    fun setKind(kind: CaptureKind) {
        speechRecognitionManager.clearError()
        _uiState.update { state ->
            val updatedMode = if (kind == CaptureKind.VOICE && state.audioPath != null) {
                ReminderMode.ORIGINAL_VOICE
            } else {
                state.reminderMode
            }
            state.copy(
                kind = kind,
                reminderMode = updatedMode,
                errorMessage = null
            )
        }
    }

    fun updateNaturalInput(value: String) {
        speechRecognitionManager.clearError()
        _uiState.update {
            it.copy(
                naturalInput = value,
                errorMessage = null
            )
        }
    }

    fun updateTitle(value: String) {
        _uiState.update { it.copy(title = value, errorMessage = null) }
    }

    fun updateDescription(value: String) {
        _uiState.update { it.copy(description = value) }
    }

    fun updateTranscript(value: String) {
        _uiState.update { it.copy(transcript = value, naturalInput = value, errorMessage = null) }
    }

    fun updateTagsText(value: String) {
        _uiState.update { it.copy(tagsText = value) }
    }

    fun setAttachReminderToVoice(attach: Boolean) {
        _uiState.update { it.copy(attachReminderToVoice = attach) }
    }

    fun toggleAdvancedEdit() {
        _uiState.update { it.copy(showAdvancedEdit = !it.showAdvancedEdit) }
    }

    fun setScheduledMillis(millis: Long) {
        _uiState.update {
            it.copy(
                scheduledMillis = millis,
                ambiguity = null,
                parsedHint = null,
                errorMessage = null
            )
        }
    }

    fun setPriority(priority: TaskPriority) {
        _uiState.update { it.copy(priority = priority) }
    }

    fun setRecurrence(recurrence: Recurrence) {
        _uiState.update { it.copy(recurrence = recurrence) }
    }

    fun setCustomIntervalDays(days: Int) {
        _uiState.update { it.copy(customIntervalDays = days.coerceIn(1, 365)) }
    }

    fun setReminderMode(mode: ReminderMode) {
        _uiState.update { it.copy(reminderMode = mode) }
    }

    fun setCallAttention(enabled: Boolean) {
        _uiState.update { it.copy(callAttention = enabled) }
    }

    fun resolveAmbiguousAmPm(isPm: Boolean) {
        val prompt = _uiState.value.ambiguity as? AmbiguityPrompt.AmbiguousAmPm ?: return
        val hour24 = when {
            !isPm && prompt.hour12 == 12 -> 0
            isPm && prompt.hour12 in 1..11 -> prompt.hour12 + 12
            else -> prompt.hour12
        }
        val zone = ZoneId.systemDefault()
        val current = Instant.ofEpochMilli(_uiState.value.scheduledMillis).atZone(zone)
        var target = current.withHour(hour24).withMinute(prompt.minute).withSecond(0).withNano(0)
        val now = ZonedDateTime.now(zone)
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        _uiState.update {
            it.copy(
                scheduledMillis = target.toInstant().toEpochMilli(),
                ambiguity = null,
                errorMessage = null,
                hasParsedPreview = true
            )
        }
    }

    fun resolveMissingTime(hour24: Int, minute: Int = 0) {
        val zone = ZoneId.systemDefault()
        val baseDate = when (val amb = _uiState.value.ambiguity) {
            is AmbiguityPrompt.MissingTime -> amb.date
            else -> LocalDate.now(zone)
        }
        var target = ZonedDateTime.of(baseDate, LocalTime.of(hour24, minute), zone)
        val now = ZonedDateTime.now(zone)
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        _uiState.update {
            it.copy(
                scheduledMillis = target.toInstant().toEpochMilli(),
                ambiguity = null,
                errorMessage = null,
                hasParsedPreview = true
            )
        }
    }

    fun processNaturalInput(sourceOverride: String? = null) {
        val state = _uiState.value
        val raw = state.naturalInput.ifBlank { state.transcript }.trim()
        if (raw.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Speak or type what you want Smrithi to remember.")
            }
            return
        }

        val source = sourceOverride ?: if (state.audioPath != null || state.kind == CaptureKind.VOICE) "voice" else "text"

        viewModelScope.launch {
            _uiState.update { it.copy(isUnderstanding = true, errorMessage = null) }
            val result = reminderParser.parse(
                input = raw,
                source = source,
                nowMillis = System.currentTimeMillis(),
                zoneId = ZoneId.systemDefault()
            )
            val schema = result.schema
            val fallbackTitle = schema.title.ifBlank { state.title.trim() }

            _uiState.update { current ->
                current.copy(
                    isUnderstanding = false,
                    hasParsedPreview = true,
                    title = fallbackTitle,
                    description = schema.description.ifBlank { fallbackTitle },
                    transcript = raw,
                    scheduledMillis = schema.scheduledAtMillis ?: current.scheduledMillis,
                    priority = schema.priority,
                    recurrence = schema.recurrence.type,
                    recurrenceRule = schema.recurrence.toRuleString(),
                    customIntervalDays = schema.recurrence.intervalDays,
                    parserConfidence = schema.confidence.overall,
                    ambiguity = result.ambiguity,
                    parsedHint = if (result.ambiguity == null) {
                        "Understood with ${(schema.confidence.overall * 100).toInt()}% confidence"
                    } else null,
                    errorMessage = if (result.ambiguity is AmbiguityPrompt.InvalidDate) {
                        "Couldn't understand the date \"${result.ambiguity.rawDateText}\". Please pick a valid date."
                    } else null
                )
            }
        }
    }

    fun applyDictatedText(spoken: String) {
        if (spoken.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Couldn't understand that. Try again.") }
            return
        }
        _uiState.update {
            it.copy(
                naturalInput = spoken,
                transcript = spoken,
                errorMessage = null
            )
        }
        processNaturalInput(sourceOverride = "voice")
    }

    fun startVoiceCapture() {
        audioPlayerManager.stop()
        speechRecognitionManager.clearError()

        if (speechRecognitionManager.isAvailable()) {
            // Give SpeechRecognizer exclusive mic access (running MediaRecorder concurrently causes mic contention & ERROR_NO_MATCH)
            if (audioRecorderManager.isRecording.value) {
                audioRecorderManager.stopRecording()
            }
            _uiState.update {
                it.copy(
                    isRecording = true,
                    recordingSeconds = 0,
                    waveformSamples = emptyList(),
                    audioPath = null,
                    errorMessage = null
                )
            }
            speechRecognitionManager.startListening { result ->
                if (result.isFinal) {
                    timerJob?.cancel()
                    timerJob = null
                    _uiState.update { it.copy(isRecording = false) }
                    applyDictatedText(result.text)
                } else if (result.text.isNotBlank()) {
                    _uiState.update {
                        it.copy(
                            transcript = result.text,
                            naturalInput = result.text,
                            errorMessage = null
                        )
                    }
                }
            }
            startWaveformTimer(useSpeechRms = true)
            return
        }

        startAudioMemoCapture()
    }

    fun startAudioMemoCapture() {
        audioPlayerManager.stop()
        speechRecognitionManager.cancel()
        speechRecognitionManager.clearError()

        _uiState.update {
            it.copy(
                isRecording = true,
                recordingSeconds = 0,
                waveformSamples = emptyList(),
                audioPath = null,
                errorMessage = null
            )
        }

        val recordedFile = audioRecorderManager.startRecording()
        if (recordedFile == null) {
            _uiState.update {
                it.copy(
                    isRecording = false,
                    errorMessage = audioRecorderManager.lastError.value
                        ?: "Unable to start microphone recording."
                )
            }
            return
        }

        startWaveformTimer(useSpeechRms = false)
    }

    private fun startWaveformTimer(useSpeechRms: Boolean) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var tick = 0
            while (true) {
                delay(200L)
                tick++
                val amp = if (useSpeechRms) {
                    speechRecognitionManager.rmsLevel.value
                } else {
                    audioRecorderManager.getNormalizedAmplitude()
                }
                _uiState.update { state ->
                    state.copy(
                        recordingSeconds = tick / 5,
                        waveformSamples = (state.waveformSamples + amp).takeLast(40)
                    )
                }
            }
        }
    }

    fun stopVoiceCapture() {
        timerJob?.cancel()
        timerJob = null
        val path = if (audioRecorderManager.isRecording.value) {
            audioRecorderManager.stopRecording()
        } else {
            _uiState.value.audioPath
        }
        if (speechRecognitionManager.isListening.value) {
            speechRecognitionManager.stopListening()
        }
        _uiState.update { state ->
            state.copy(
                isRecording = false,
                audioPath = path,
                reminderMode = if (path != null) ReminderMode.ORIGINAL_VOICE else state.reminderMode
            )
        }
        val text = _uiState.value.naturalInput.ifBlank { _uiState.value.transcript }
        if (text.isNotBlank() && !speechRecognitionManager.isListening.value) {
            processNaturalInput(sourceOverride = "voice")
        }
    }

    fun startInlineDictation() {
        if (speechRecognitionManager.isListening.value) {
            speechRecognitionManager.stopListening()
            return
        }
        if (!speechRecognitionManager.isAvailable()) {
            _uiState.update { it.copy(errorMessage = "Speech-to-text is not available on this device.") }
            return
        }
        speechRecognitionManager.clearError()
        speechRecognitionManager.startListening { result ->
            if (result.isFinal) {
                applyDictatedText(result.text)
            } else {
                _uiState.update { it.copy(transcript = result.text, naturalInput = result.text) }
            }
        }
    }

    fun togglePlayback() {
        val path = _uiState.value.audioPath ?: return
        if (isPlayingAudio.value) {
            audioPlayerManager.stop()
        } else {
            audioPlayerManager.play(path, asAlarm = false)
        }
    }

    fun clearRecording() {
        audioPlayerManager.stop()
        speechRecognitionManager.clearError()
        _uiState.update {
            it.copy(
                audioPath = null,
                waveformSamples = emptyList(),
                recordingSeconds = 0,
                errorMessage = null
            )
        }
    }

    fun resetPreview() {
        _uiState.update {
            it.copy(
                hasParsedPreview = false,
                ambiguity = null,
                showAdvancedEdit = false,
                errorMessage = null
            )
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.isRecording) {
            stopVoiceCapture()
        }
        val latest = _uiState.value
        val now = System.currentTimeMillis()

        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            if (latest.kind == CaptureKind.NOTE || (latest.kind == CaptureKind.VOICE && !latest.attachReminderToVoice)) {
                saveNote(latest, now)
                return@launch
            }

            // If user tapped Save directly without previewing first, parse now
            if (!latest.hasParsedPreview && latest.naturalInput.isNotBlank()) {
                val parsed = reminderParser.parse(
                    input = latest.naturalInput,
                    source = if (latest.audioPath != null) "voice" else "text",
                    nowMillis = now,
                    zoneId = ZoneId.systemDefault()
                )
                if (parsed.ambiguity != null) {
                    _uiState.update {
                        it.copy(
                            hasParsedPreview = true,
                            title = parsed.schema.title.ifBlank { it.title },
                            description = parsed.schema.description,
                            transcript = latest.naturalInput,
                            scheduledMillis = parsed.schema.scheduledAtMillis ?: it.scheduledMillis,
                            priority = parsed.schema.priority,
                            recurrence = parsed.schema.recurrence.type,
                            recurrenceRule = parsed.schema.recurrence.toRuleString(),
                            customIntervalDays = parsed.schema.recurrence.intervalDays,
                            parserConfidence = parsed.schema.confidence.overall,
                            ambiguity = parsed.ambiguity
                        )
                    }
                    return@launch
                }
                val s = parsed.schema
                saveValidatedReminder(
                    title = s.title,
                    description = s.description,
                    transcript = s.transcript,
                    scheduledMillis = s.scheduledAtMillis ?: latest.scheduledMillis,
                    priority = s.priority,
                    recurrence = s.recurrence,
                    reminderMode = latest.reminderMode,
                    callAttention = latest.callAttention,
                    audioPath = latest.audioPath,
                    sourceType = s.source,
                    confidence = s.confidence.overall,
                    settings = settings,
                    now = now
                )
                return@launch
            }

            val resolvedTitle = latest.title.trim().ifBlank {
                latest.naturalInput.trim().take(80)
            }
            saveValidatedReminder(
                title = resolvedTitle,
                description = latest.description.trim().ifBlank { resolvedTitle },
                transcript = latest.transcript.trim().ifBlank { latest.naturalInput.trim() },
                scheduledMillis = latest.scheduledMillis,
                priority = latest.priority,
                recurrence = RecurrenceRule(
                    type = latest.recurrence,
                    intervalDays = latest.customIntervalDays
                ),
                reminderMode = latest.reminderMode,
                callAttention = latest.callAttention,
                audioPath = latest.audioPath,
                sourceType = if (latest.audioPath != null || latest.kind == CaptureKind.VOICE) "voice" else "text",
                confidence = latest.parserConfidence,
                settings = settings,
                now = now
            )
        }
    }

    private suspend fun saveValidatedReminder(
        title: String,
        description: String,
        transcript: String,
        scheduledMillis: Long,
        priority: TaskPriority,
        recurrence: RecurrenceRule,
        reminderMode: ReminderMode,
        callAttention: Boolean,
        audioPath: String?,
        sourceType: String,
        confidence: Float?,
        settings: AppSettings,
        now: Long
    ) {
        when (
            val result = reminderCreator.createReminder(
                title = title,
                description = description,
                transcript = transcript,
                scheduledMillis = scheduledMillis,
                priority = priority,
                recurrence = recurrence,
                reminderMode = reminderMode,
                callAttention = callAttention,
                audioPath = audioPath,
                sourceType = sourceType,
                confidence = confidence,
                nowMillis = now
            )
        ) {
            is CreateReminderResult.Invalid -> {
                _uiState.update { it.copy(errorMessage = result.reason) }
            }
            is CreateReminderResult.Success -> {
                _uiState.update { it.copy(savedSuccess = true) }
            }
        }
    }

    private suspend fun saveNote(latest: CaptureUiState, now: Long) {
        val noteTitle = latest.title.trim().ifBlank {
            latest.transcript.trim().take(48).ifBlank { "Voice Note" }
        }
        val noteContent = latest.description.trim().ifBlank { latest.transcript.trim() }
        if (noteContent.isBlank() && latest.audioPath == null) {
            _uiState.update { it.copy(errorMessage = "Add some text or record a voice note.") }
            return
        }
        val tags = latest.tagsText.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { if (latest.audioPath != null) listOf("voice") else emptyList() }
        val note = Note(
            id = UUID.randomUUID().toString(),
            title = noteTitle,
            content = noteContent,
            audioUri = latest.audioPath,
            transcript = latest.transcript.trim().ifBlank { null },
            tags = tags,
            createdAt = now,
            updatedAt = now
        )
        noteRepository.insertNote(note)
        _uiState.update { it.copy(savedSuccess = true) }
    }

    override fun onCleared() {
        timerJob?.cancel()
        if (_uiState.value.isRecording) {
            audioRecorderManager.stopRecording()
        }
        speechRecognitionManager.cancel()
        audioPlayerManager.stop()
        super.onCleared()
    }
}

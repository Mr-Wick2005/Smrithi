package com.example.smrithi001.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smrithi001.data.repository.ExportManager
import com.example.smrithi001.domain.model.AccentOption
import com.example.smrithi001.domain.model.AppSettings
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.TextScaleOption
import com.example.smrithi001.domain.model.ThemeMode
import com.example.smrithi001.domain.repository.NoteRepository
import com.example.smrithi001.domain.repository.SettingsRepository
import com.example.smrithi001.domain.repository.TaskRepository
import com.example.smrithi001.voice.VoiceManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface BackupUiState {
    data object Idle : BackupUiState
    data class Loading(val progress: Float, val stepLabel: String) : BackupUiState
    data class Success(val message: String) : BackupUiState
    data class Error(val title: String, val message: String) : BackupUiState
}

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val taskRepository: TaskRepository,
    private val noteRepository: NoteRepository,
    private val exportManager: ExportManager,
    private val voiceManager: VoiceManager
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    private val _audioStorageBytes = MutableStateFlow(exportManager.calculateAudioStorageBytes())
    val audioStorageBytes: StateFlow<Long> = _audioStorageBytes.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _backupState = MutableStateFlow<BackupUiState>(BackupUiState.Idle)
    val backupState: StateFlow<BackupUiState> = _backupState.asStateFlow()

    fun refreshStorage() {
        _audioStorageBytes.value = exportManager.calculateAudioStorageBytes()
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    fun setAccentOption(option: AccentOption) = viewModelScope.launch { settingsRepository.setAccentOption(option) }
    fun setTextScaleOption(option: TextScaleOption) = viewModelScope.launch { settingsRepository.setTextScaleOption(option) }
    fun setUserName(name: String) = viewModelScope.launch {
        if (name.isNotBlank()) settingsRepository.setUserName(name.trim())
    }
    fun setAppLockEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setAppLockEnabled(enabled) }
    fun setBiometricLockEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setBiometricLockEnabled(enabled) }
    fun setAutoLockMinutes(minutes: Int) = viewModelScope.launch { settingsRepository.setAutoLockMinutes(minutes) }
    fun setPhotosPermissionEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setPhotosPermissionEnabled(enabled) }
    fun setMicPermissionEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setMicPermissionEnabled(enabled) }
    fun setLocationPermissionEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setLocationPermissionEnabled(enabled) }
    fun setDefaultMood(mood: String) = viewModelScope.launch { settingsRepository.setDefaultMood(mood) }
    fun setDefaultTags(tags: String) = viewModelScope.launch { settingsRepository.setDefaultTags(tags) }
    fun setMemoryReminderTime(time: String) = viewModelScope.launch { settingsRepository.setMemoryReminderTime(time) }
    fun setDeviceBackupEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setDeviceBackupEnabled(enabled) }
    fun setIcloudBackupEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setIcloudBackupEnabled(enabled) }

    fun setDefaultReminderMode(mode: ReminderMode) = viewModelScope.launch { settingsRepository.setDefaultReminderMode(mode) }
    fun setDefaultSnoozeMinutes(minutes: Int) = viewModelScope.launch { settingsRepository.setDefaultSnoozeMinutes(minutes) }
    fun setDefaultEscalationDelaySeconds(seconds: Long) = viewModelScope.launch { settingsRepository.setDefaultEscalationDelaySeconds(seconds) }
    fun setVibrationEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setVibrationEnabled(enabled) }
    fun setSoundEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setSoundEnabled(enabled) }
    fun setTtsEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setTtsEnabled(enabled) }
    fun setTtsSpeechRate(rate: Float) = viewModelScope.launch { settingsRepository.setTtsSpeechRate(rate) }
    fun setTtsVoiceName(voiceName: String?) = viewModelScope.launch { settingsRepository.setTtsVoiceName(voiceName) }

    fun runBackupNow(simulateError: Boolean = false) {
        viewModelScope.launch {
            _backupState.value = BackupUiState.Loading(0.25f, "Encrypting memories…")
            delay(450)
            _backupState.value = BackupUiState.Loading(0.68f, "Uploading to iCloud…")
            delay(500)
            if (simulateError) {
                _backupState.value = BackupUiState.Error(
                    title = "Upload failed",
                    message = "Connection interrupted while syncing vault. Your memories remain safe on device."
                )
            } else {
                settingsRepository.setLastBackupLabel("Just now")
                _backupState.value = BackupUiState.Success("All memories & collections are safely synced.")
            }
        }
    }

    fun resetBackupState() {
        _backupState.value = BackupUiState.Idle
    }

    fun exportAllData() {
        viewModelScope.launch {
            val tasks = taskRepository.getAllTasks().first()
            val notes = noteRepository.getAllNotes().first()
            val file = exportManager.exportToJsonFile(tasks, notes)
            _statusMessage.value = "Exported memories to ${file.name}"
        }
    }

    fun eraseAllData() {
        viewModelScope.launch {
            val count = exportManager.deleteAllAudioFiles()
            val tasks = taskRepository.getAllTasks().first()
            tasks.filter { it.audioUri != null }.forEach { taskRepository.clearAudioReference(it.id) }
            val notes = noteRepository.getAllNotes().first()
            notes.filter { it.audioUri != null }.forEach { noteRepository.clearAudioReference(it.id) }
            refreshStorage()
            _statusMessage.value = "Cleared $count stored recording(s)."
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }
}

package com.example.smrithi001.domain.repository

import com.example.smrithi001.domain.model.AccentOption
import com.example.smrithi001.domain.model.AppSettings
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.TextScaleOption
import com.example.smrithi001.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setAccentOption(option: AccentOption)
    suspend fun setTextScaleOption(option: TextScaleOption)
    suspend fun setUserName(name: String)
    suspend fun setAppLockEnabled(enabled: Boolean)
    suspend fun setBiometricLockEnabled(enabled: Boolean)
    suspend fun setAutoLockMinutes(minutes: Int)
    suspend fun setPhotosPermissionEnabled(enabled: Boolean)
    suspend fun setMicPermissionEnabled(enabled: Boolean)
    suspend fun setLocationPermissionEnabled(enabled: Boolean)
    suspend fun setDefaultMood(mood: String)
    suspend fun setDefaultTags(tags: String)
    suspend fun setMemoryReminderTime(time: String)
    suspend fun setDeviceBackupEnabled(enabled: Boolean)
    suspend fun setIcloudBackupEnabled(enabled: Boolean)
    suspend fun setLastBackupLabel(label: String)
    suspend fun setDefaultReminderMode(mode: ReminderMode)
    suspend fun setDefaultSnoozeMinutes(minutes: Int)
    suspend fun setDefaultEscalationDelaySeconds(seconds: Long)
    suspend fun setVibrationEnabled(enabled: Boolean)
    suspend fun setSoundEnabled(enabled: Boolean)
    suspend fun setTtsEnabled(enabled: Boolean)
    suspend fun setTtsSpeechRate(rate: Float)
    suspend fun setTtsVoiceName(name: String?)
    suspend fun setOnboardingCompleted(completed: Boolean)
}

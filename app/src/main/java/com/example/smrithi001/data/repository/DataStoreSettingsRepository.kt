package com.example.smrithi001.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.smrithi001.domain.model.AccentOption
import com.example.smrithi001.domain.model.AppSettings
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.TextScaleOption
import com.example.smrithi001.domain.model.ThemeMode
import com.example.smrithi001.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "smriti_settings")

class DataStoreSettingsRepository(private val context: Context) : SettingsRepository {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_OPTION = stringPreferencesKey("accent_option")
        val TEXT_SCALE_OPTION = stringPreferencesKey("text_scale_option")
        val USER_NAME = stringPreferencesKey("user_name")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val BIOMETRIC_LOCK_ENABLED = booleanPreferencesKey("biometric_lock_enabled")
        val AUTO_LOCK_MINUTES = intPreferencesKey("auto_lock_minutes")
        val PHOTOS_PERMISSION_ENABLED = booleanPreferencesKey("photos_permission_enabled")
        val MIC_PERMISSION_ENABLED = booleanPreferencesKey("mic_permission_enabled")
        val LOCATION_PERMISSION_ENABLED = booleanPreferencesKey("location_permission_enabled")
        val DEFAULT_MOOD = stringPreferencesKey("default_mood")
        val DEFAULT_TAGS = stringPreferencesKey("default_tags")
        val MEMORY_REMINDER_TIME = stringPreferencesKey("memory_reminder_time")
        val DEVICE_BACKUP_ENABLED = booleanPreferencesKey("device_backup_enabled")
        val ICLOUD_BACKUP_ENABLED = booleanPreferencesKey("icloud_backup_enabled")
        val LAST_BACKUP_LABEL = stringPreferencesKey("last_backup_label")
        val DEFAULT_REMINDER_MODE = stringPreferencesKey("default_reminder_mode")
        val DEFAULT_SNOOZE_MINUTES = intPreferencesKey("default_snooze_minutes")
        val DEFAULT_ESCALATION_DELAY_SECONDS = longPreferencesKey("default_escalation_delay_seconds")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
        val TTS_VOICE_NAME = stringPreferencesKey("tts_voice_name")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    override val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.DARK,
            accentOption = prefs[Keys.ACCENT_OPTION]?.let { runCatching { AccentOption.valueOf(it) }.getOrNull() }
                ?: AccentOption.VIOLET,
            textScaleOption = prefs[Keys.TEXT_SCALE_OPTION]?.let { runCatching { TextScaleOption.valueOf(it) }.getOrNull() }
                ?: TextScaleOption.DEFAULT,
            userName = prefs[Keys.USER_NAME] ?: "Vedanth Gali",
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: true,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK_ENABLED] ?: true,
            autoLockMinutes = prefs[Keys.AUTO_LOCK_MINUTES] ?: 1,
            photosPermissionEnabled = prefs[Keys.PHOTOS_PERMISSION_ENABLED] ?: true,
            micPermissionEnabled = prefs[Keys.MIC_PERMISSION_ENABLED] ?: true,
            locationPermissionEnabled = prefs[Keys.LOCATION_PERMISSION_ENABLED] ?: true,
            defaultMood = prefs[Keys.DEFAULT_MOOD] ?: "😊 Excited",
            defaultTags = prefs[Keys.DEFAULT_TAGS] ?: "Travel, Personal",
            memoryReminderTime = prefs[Keys.MEMORY_REMINDER_TIME] ?: "9:00 PM",
            deviceBackupEnabled = prefs[Keys.DEVICE_BACKUP_ENABLED] ?: true,
            icloudBackupEnabled = prefs[Keys.ICLOUD_BACKUP_ENABLED] ?: true,
            lastBackupLabel = prefs[Keys.LAST_BACKUP_LABEL] ?: "Today 9:12 AM",
            defaultReminderMode = prefs[Keys.DEFAULT_REMINDER_MODE]?.let {
                runCatching { ReminderMode.valueOf(it) }.getOrNull()
            } ?: ReminderMode.COMBINATION,
            defaultSnoozeMinutes = prefs[Keys.DEFAULT_SNOOZE_MINUTES] ?: 10,
            defaultEscalationDelaySeconds = prefs[Keys.DEFAULT_ESCALATION_DELAY_SECONDS] ?: 30L,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            ttsEnabled = prefs[Keys.TTS_ENABLED] ?: true,
            ttsSpeechRate = prefs[Keys.TTS_SPEECH_RATE] ?: 1.0f,
            ttsVoiceName = prefs[Keys.TTS_VOICE_NAME],
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setAccentOption(option: AccentOption) {
        context.dataStore.edit { it[Keys.ACCENT_OPTION] = option.name }
    }

    override suspend fun setTextScaleOption(option: TextScaleOption) {
        context.dataStore.edit { it[Keys.TEXT_SCALE_OPTION] = option.name }
    }

    override suspend fun setUserName(name: String) {
        context.dataStore.edit { it[Keys.USER_NAME] = name }
    }

    override suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }

    override suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_LOCK_ENABLED] = enabled }
    }

    override suspend fun setAutoLockMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.AUTO_LOCK_MINUTES] = minutes }
    }

    override suspend fun setPhotosPermissionEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PHOTOS_PERMISSION_ENABLED] = enabled }
    }

    override suspend fun setMicPermissionEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MIC_PERMISSION_ENABLED] = enabled }
    }

    override suspend fun setLocationPermissionEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LOCATION_PERMISSION_ENABLED] = enabled }
    }

    override suspend fun setDefaultMood(mood: String) {
        context.dataStore.edit { it[Keys.DEFAULT_MOOD] = mood }
    }

    override suspend fun setDefaultTags(tags: String) {
        context.dataStore.edit { it[Keys.DEFAULT_TAGS] = tags }
    }

    override suspend fun setMemoryReminderTime(time: String) {
        context.dataStore.edit { it[Keys.MEMORY_REMINDER_TIME] = time }
    }

    override suspend fun setDeviceBackupEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEVICE_BACKUP_ENABLED] = enabled }
    }

    override suspend fun setIcloudBackupEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ICLOUD_BACKUP_ENABLED] = enabled }
    }

    override suspend fun setLastBackupLabel(label: String) {
        context.dataStore.edit { it[Keys.LAST_BACKUP_LABEL] = label }
    }

    override suspend fun setDefaultReminderMode(mode: ReminderMode) {
        context.dataStore.edit { it[Keys.DEFAULT_REMINDER_MODE] = mode.name }
    }

    override suspend fun setDefaultSnoozeMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_SNOOZE_MINUTES] = minutes }
    }

    override suspend fun setDefaultEscalationDelaySeconds(seconds: Long) {
        context.dataStore.edit { it[Keys.DEFAULT_ESCALATION_DELAY_SECONDS] = seconds }
    }

    override suspend fun setVibrationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    override suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    override suspend fun setTtsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TTS_ENABLED] = enabled }
    }

    override suspend fun setTtsSpeechRate(rate: Float) {
        context.dataStore.edit { it[Keys.TTS_SPEECH_RATE] = rate }
    }

    override suspend fun setTtsVoiceName(name: String?) {
        context.dataStore.edit {
            if (name == null) it.remove(Keys.TTS_VOICE_NAME) else it[Keys.TTS_VOICE_NAME] = name
        }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }
}

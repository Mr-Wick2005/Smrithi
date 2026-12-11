package com.example.smrithi001.domain.model

enum class ThemeMode { LIGHT, DARK, SYSTEM }

enum class AccentOption(val label: String, val hex: Long) {
    VIOLET("Violet", 0xFF8B5CF6),
    BLUE("Electric Blue", 0xFF3B82F6),
    CYAN("Cyan", 0xFF22D3EE),
    PINK("Pink", 0xFFEC4899)
}

enum class TextScaleOption(val label: String, val factor: Float) {
    COMPACT("Compact", 0.92f),
    DEFAULT("Default", 1.0f),
    LARGE("Large", 1.12f)
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentOption: AccentOption = AccentOption.VIOLET,
    val textScaleOption: TextScaleOption = TextScaleOption.DEFAULT,
    val userName: String = "Vedanth Gali",
    val appLockEnabled: Boolean = true,
    val biometricLockEnabled: Boolean = true,
    val autoLockMinutes: Int = 1,
    val photosPermissionEnabled: Boolean = true,
    val micPermissionEnabled: Boolean = true,
    val locationPermissionEnabled: Boolean = true,
    val defaultMood: String = "😊 Excited",
    val defaultTags: String = "Travel, Personal",
    val memoryReminderTime: String = "9:00 PM",
    val deviceBackupEnabled: Boolean = true,
    val icloudBackupEnabled: Boolean = true,
    val lastBackupLabel: String = "Today 9:12 AM",
    val defaultReminderMode: ReminderMode = ReminderMode.COMBINATION,
    val defaultSnoozeMinutes: Int = 10,
    val defaultEscalationDelaySeconds: Long = 30L,
    val vibrationEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val ttsEnabled: Boolean = true,
    val ttsSpeechRate: Float = 1.0f,
    val ttsVoiceName: String? = null,
    val onboardingCompleted: Boolean = false
)

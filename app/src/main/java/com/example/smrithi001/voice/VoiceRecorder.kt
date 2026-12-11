package com.example.smrithi001.voice

import kotlinx.coroutines.flow.StateFlow
import java.io.File

data class VoiceRecordingResult(
    val filePath: String,
    val durationMs: Long
)

interface VoiceRecorder {
    val isRecording: StateFlow<Boolean>
    val lastError: StateFlow<String?>

    fun hasMicrophonePermission(): Boolean
    fun startRecording(): File?
    fun stopRecording(): String?
    fun stopRecordingWithResult(): VoiceRecordingResult?
    fun deleteRecording(filePath: String): Boolean
    fun getDurationMs(filePath: String): Long
    fun getNormalizedAmplitude(): Float
}

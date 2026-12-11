package com.example.smrithi001.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.UUID

class AudioRecorderManager(private val context: Context) : VoiceRecorder {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var startedAtMillis: Long = 0L

    private val _isRecording = MutableStateFlow(false)
    override val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    override val lastError: StateFlow<String?> = _lastError.asStateFlow()

    override fun hasMicrophonePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    override fun startRecording(): File? {
        if (!hasMicrophonePermission()) {
            _lastError.value = "Microphone permission is required to record voice notes."
            return null
        }

        stopRecording()
        _lastError.value = null
        val audioDir = File(context.filesDir, "smriti_audio").apply { if (!exists()) mkdirs() }
        val outputFile = File(audioDir, "voice_${UUID.randomUUID()}.m4a")

        val instance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        return try {
            instance.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }
            recorder = instance
            currentFile = outputFile
            startedAtMillis = System.currentTimeMillis()
            _isRecording.value = true
            outputFile
        } catch (e: Exception) {
            runCatching { instance.release() }
            outputFile.delete()
            _isRecording.value = false
            _lastError.value = e.localizedMessage ?: "Failed to start microphone recording."
            null
        }
    }

    override fun getNormalizedAmplitude(): Float {
        val amp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
        return (amp / 32767f).coerceIn(0.05f, 1f)
    }

    override fun stopRecording(): String? = stopRecordingWithResult()?.filePath

    override fun stopRecordingWithResult(): VoiceRecordingResult? {
        val file = currentFile
        val elapsedFallback = (System.currentTimeMillis() - startedAtMillis).coerceAtLeast(0L)
        try {
            recorder?.apply {
                stop()
                release()
            }
        } catch (e: Exception) {
            file?.delete()
            currentFile = null
            recorder = null
            _isRecording.value = false
            if (file != null) {
                _lastError.value = "Recording was too short or interrupted."
            }
            return null
        }
        recorder = null
        currentFile = null
        _isRecording.value = false

        val validFile = file?.takeIf { it.exists() && it.length() > 0 } ?: return null
        val duration = getDurationMs(validFile.absolutePath).takeIf { it > 0L } ?: elapsedFallback
        return VoiceRecordingResult(validFile.absolutePath, duration)
    }

    override fun deleteRecording(filePath: String): Boolean {
        return runCatching {
            val file = File(filePath)
            !file.exists() || file.delete()
        }.getOrDefault(false)
    }

    override fun getDurationMs(filePath: String): Long {
        val file = File(filePath)
        if (!file.exists()) return 0L
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(filePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }
}

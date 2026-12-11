package com.example.smrithi001.voice

import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class AudioPlayerManager {
    private var player: MediaPlayer? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _activePath = MutableStateFlow<String?>(null)
    val activePath: StateFlow<String?> = _activePath.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    fun play(filePath: String, asAlarm: Boolean = false, onComplete: () -> Unit = {}) {
        stop()
        _lastError.value = null
        val file = File(filePath)
        if (!file.exists()) {
            _lastError.value = "Audio file not found on device."
            onComplete()
            return
        }

        val mediaPlayer = MediaPlayer()
        try {
            mediaPlayer.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(if (asAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mediaPlayer.setDataSource(filePath)
            mediaPlayer.setOnCompletionListener {
                _isPlaying.value = false
                _isPaused.value = false
                _activePath.value = null
                _durationMs.value = 0L
                onComplete()
            }
            mediaPlayer.prepare()
            _durationMs.value = mediaPlayer.duration.toLong().coerceAtLeast(0L)
            mediaPlayer.start()
            player = mediaPlayer
            _activePath.value = filePath
            _isPlaying.value = true
            _isPaused.value = false
        } catch (_: Exception) {
            runCatching { mediaPlayer.release() }
            _isPlaying.value = false
            _isPaused.value = false
            _activePath.value = null
            _durationMs.value = 0L
            _lastError.value = "Unable to play audio recording."
            onComplete()
        }
    }

    fun pause() {
        val current = player ?: return
        runCatching {
            if (current.isPlaying) {
                current.pause()
                _isPlaying.value = false
                _isPaused.value = true
            }
        }
    }

    fun resume() {
        val current = player ?: return
        runCatching {
            if (_isPaused.value) {
                current.start()
                _isPlaying.value = true
                _isPaused.value = false
            }
        }
    }

    fun stop() {
        runCatching {
            player?.apply {
                if (isPlaying) stop()
                release()
            }
        }
        player = null
        _isPlaying.value = false
        _isPaused.value = false
        _activePath.value = null
        _durationMs.value = 0L
    }
}

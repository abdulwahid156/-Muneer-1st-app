package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.DownloadItem
import com.example.data.repository.MediaRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PlayerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = MediaRepository(application)

    private val _activeMedia = MutableStateFlow<DownloadItem?>(null)
    val activeMedia: StateFlow<DownloadItem?> = _activeMedia.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(180_000L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _isPipMode = MutableStateFlow(false)
    val isPipMode: StateFlow<Boolean> = _isPipMode.asStateFlow()

    init {
        viewModelScope.launch {
            while (true) {
                delay(1000)
                if (_isPlaying.value) {
                    val next = _currentPositionMs.value + (1000 * _playbackSpeed.value).toLong()
                    if (next >= _durationMs.value) {
                        _currentPositionMs.value = _durationMs.value
                        _isPlaying.value = false
                    } else {
                        _currentPositionMs.value = next
                    }
                }
            }
        }
    }

    fun playMedia(item: DownloadItem) {
        _activeMedia.value = item
        _currentPositionMs.value = 0L
        _durationMs.value = if (item.totalBytes > 0) (item.totalBytes / 200_000L * 1000L).coerceAtLeast(60_000L) else 180_000L
        _isPlaying.value = true
    }

    fun togglePlayPause() {
        _isPlaying.value = !_isPlaying.value
    }

    fun seekTo(positionMs: Long) {
        _currentPositionMs.value = positionMs.coerceIn(0L, _durationMs.value)
    }

    fun setPlaybackSpeed(speed: Float) {
        _playbackSpeed.value = speed
    }

    fun togglePipMode() {
        _isPipMode.value = !_isPipMode.value
    }

    fun closePlayer() {
        _isPlaying.value = false
        _activeMedia.value = null
    }
}

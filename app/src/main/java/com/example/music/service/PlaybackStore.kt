package com.example.music.service

import com.example.music.model.PlaybackState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Process-local reactive store keeping the UI, playback service, notification,
 * and home screen widgets synchronized in real time.
 */
object PlaybackStore {
    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    @Volatile
    var isServiceRunning: Boolean = false

    fun update(transform: (PlaybackState) -> PlaybackState) {
        _state.update(transform)
    }

    fun current(): PlaybackState = _state.value
}

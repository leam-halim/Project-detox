package com.projectdetox.app.service

import com.projectdetox.app.domain.model.VideoDetectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object VideoDetectionStateHolder {

    private val _state = MutableStateFlow(VideoDetectionState())

    val state: StateFlow<VideoDetectionState> = _state.asStateFlow()

    fun update(state: VideoDetectionState) {
        _state.value = state
    }
}

package com.projectdetox.app.domain.model

data class VideoDetectionState(
    val status: VideoDetectionStatus = VideoDetectionStatus.IDLE,
    val sessionCount: Int = 0,
    val reason: String? = null,
)

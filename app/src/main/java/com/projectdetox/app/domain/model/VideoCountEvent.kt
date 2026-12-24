package com.projectdetox.app.domain.model

data class VideoCountEvent(
    val id: String,
    val packageName: String,
    val timestampMs: Long,
)

package com.projectdetox.app.service

import com.projectdetox.app.domain.model.MonitoringStatus

/**
 * Per-app surface detector. Each target app has its own rules so a generic
 * feed scroll is never counted as a short-video surface.
 */
interface VideoSurfaceDetector {
    val targetPackage: String

    fun detect(
        foregroundPackage: String?,
        hasWindowContent: Boolean,
        observedViewIds: Set<String>,
        selectedTabIds: Set<String> = emptySet(),
    ): MonitoringStatus

    fun matchSurfaceIndicators(observedViewIds: Set<String>): List<String>
}

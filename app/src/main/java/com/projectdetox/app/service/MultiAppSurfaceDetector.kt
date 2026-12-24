package com.projectdetox.app.service

import com.projectdetox.app.domain.model.MonitoringStatus

/**
 * Routes foreground packages to their dedicated surface detector.
 * Unknown packages are APP_NOT_ACTIVE and never counted.
 */
class MultiAppSurfaceDetector(
    private val detectors: List<VideoSurfaceDetector> = listOf(
        InstagramReelsDetectorAdapter(),
        YouTubeShortsDetector(),
        FacebookReelsDetector(),
        TikTokDetector(TikTokDetector.TIKTOK_PACKAGE),
        TikTokDetector(TikTokDetector.TIKTOK_GLOBAL_PACKAGE),
    ),
) {
    private val byPackage: Map<String, VideoSurfaceDetector> =
        detectors.associateBy { it.targetPackage }

    val targetPackages: Set<String> = byPackage.keys

    fun isTargetPackage(packageName: String?): Boolean =
        packageName != null && packageName in byPackage

    fun detectorFor(packageName: String?): VideoSurfaceDetector? =
        packageName?.let { byPackage[it] }

    fun detect(
        foregroundPackage: String?,
        hasWindowContent: Boolean,
        observedViewIds: Set<String>,
        selectedTabIds: Set<String> = emptySet(),
    ): MonitoringStatus {
        val detector = detectorFor(foregroundPackage)
            ?: return MonitoringStatus.APP_NOT_ACTIVE
        return detector.detect(
            foregroundPackage = foregroundPackage,
            hasWindowContent = hasWindowContent,
            observedViewIds = observedViewIds,
            selectedTabIds = selectedTabIds,
        )
    }

    fun matchSurfaceIndicators(
        packageName: String?,
        observedViewIds: Set<String>,
    ): List<String> {
        val detector = detectorFor(packageName) ?: return emptyList()
        return detector.matchSurfaceIndicators(observedViewIds)
    }
}

/**
 * Adapter so the proven Instagram detector plugs into the multi-app surface
 * without renaming its public API in this change.
 */
private class InstagramReelsDetectorAdapter(
    private val delegate: InstagramReelsDetector = InstagramReelsDetector(),
) : VideoSurfaceDetector {
    override val targetPackage: String = InstagramReelsDetector.INSTAGRAM_PACKAGE

    override fun detect(
        foregroundPackage: String?,
        hasWindowContent: Boolean,
        observedViewIds: Set<String>,
        selectedTabIds: Set<String>,
    ): MonitoringStatus = delegate.detect(
        foregroundPackage = foregroundPackage,
        hasWindowContent = hasWindowContent,
        observedViewIds = observedViewIds,
        selectedTabIds = selectedTabIds,
    )

    override fun matchSurfaceIndicators(observedViewIds: Set<String>): List<String> =
        delegate.matchReelsIndicators(observedViewIds)
}

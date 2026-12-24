package com.projectdetox.app.service

import com.projectdetox.app.domain.model.MonitoringStatus

class FacebookReelsDetector(
    private val surfaceViewIdPatterns: List<String> = DEFAULT_SURFACE_VIEW_ID_PATTERNS,
    private val excludedViewIdPatterns: List<String> = DEFAULT_EXCLUDED_VIEW_ID_PATTERNS,
    private val surfaceTabViewIds: Set<String> = DEFAULT_SURFACE_TAB_VIEW_IDS,
) : VideoSurfaceDetector {

    override val targetPackage: String = FACEBOOK_PACKAGE

    override fun detect(
        foregroundPackage: String?,
        hasWindowContent: Boolean,
        observedViewIds: Set<String>,
        selectedTabIds: Set<String>,
    ): MonitoringStatus = when {
        foregroundPackage != FACEBOOK_PACKAGE -> MonitoringStatus.APP_NOT_ACTIVE
        !hasWindowContent || observedViewIds.isEmpty() -> MonitoringStatus.PAGE_UNKNOWN
        selectedTabIds.isNotEmpty() ->
            if (selectedTabIds.any { isSelectedReelsTab(it) }) {
                MonitoringStatus.REELS_DETECTED
            } else {
                MonitoringStatus.APP_ACTIVE
            }

        matchSurfaceIndicators(observedViewIds).isNotEmpty() -> MonitoringStatus.REELS_DETECTED
        else -> MonitoringStatus.PAGE_UNKNOWN
    }

    private fun isSelectedReelsTab(tabId: String): Boolean =
        tabId in surfaceTabViewIds ||
            tabId.contains("reels", ignoreCase = true)

    override fun matchSurfaceIndicators(observedViewIds: Set<String>): List<String> =
        observedViewIds
            .filter { id -> surfaceViewIdPatterns.any { id.contains(it) } }
            .filter { id -> excludedViewIdPatterns.none { id.contains(it) } }
            .sorted()

    companion object {
        const val FACEBOOK_PACKAGE = "com.facebook.katana"

        private val DEFAULT_SURFACE_TAB_VIEW_IDS = setOf(
            "$FACEBOOK_PACKAGE:id/reels_tab",
            "$FACEBOOK_PACKAGE:id/video_tab",
        )

        private val DEFAULT_SURFACE_VIEW_ID_PATTERNS = listOf(
            "reels_clips",
            "reels_viewer",
            "reels_media",
            "reels_camera",
            "clips_viewer",
            "reels_container",
            "Lihat reel",
        )

        private val DEFAULT_EXCLUDED_VIEW_ID_PATTERNS = listOf(
            "reels_tab",
            "video_tab",
            "feed_tab",
        )
    }
}

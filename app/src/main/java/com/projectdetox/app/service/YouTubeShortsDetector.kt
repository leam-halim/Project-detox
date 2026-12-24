package com.projectdetox.app.service

import com.projectdetox.app.domain.model.MonitoringStatus

class YouTubeShortsDetector(
    private val surfaceViewIdPatterns: List<String> = DEFAULT_SURFACE_VIEW_ID_PATTERNS,
    private val excludedViewIdPatterns: List<String> = DEFAULT_EXCLUDED_VIEW_ID_PATTERNS,
    private val surfaceTabViewIds: Set<String> = DEFAULT_SURFACE_TAB_VIEW_IDS,
) : VideoSurfaceDetector {

    override val targetPackage: String = YOUTUBE_PACKAGE

    override fun detect(
        foregroundPackage: String?,
        hasWindowContent: Boolean,
        observedViewIds: Set<String>,
        selectedTabIds: Set<String>,
    ): MonitoringStatus = when {
        foregroundPackage != YOUTUBE_PACKAGE -> MonitoringStatus.APP_NOT_ACTIVE
        !hasWindowContent || observedViewIds.isEmpty() -> MonitoringStatus.PAGE_UNKNOWN
        selectedTabIds.isNotEmpty() ->
            if (selectedTabIds.any { it in surfaceTabViewIds }) {
                MonitoringStatus.REELS_DETECTED
            } else {
                MonitoringStatus.APP_ACTIVE
            }

        matchSurfaceIndicators(observedViewIds).isNotEmpty() -> MonitoringStatus.REELS_DETECTED
        else -> MonitoringStatus.PAGE_UNKNOWN
    }

    override fun matchSurfaceIndicators(observedViewIds: Set<String>): List<String> =
        observedViewIds
            .filter { id -> surfaceViewIdPatterns.any { id.contains(it) } }
            .filter { id -> excludedViewIdPatterns.none { id.contains(it) } }
            .sorted()

    companion object {
        const val YOUTUBE_PACKAGE = "com.google.android.youtube"

        private val DEFAULT_SURFACE_TAB_VIEW_IDS = setOf(
            "$YOUTUBE_PACKAGE:id/shorts_tab",
            "$YOUTUBE_PACKAGE:id/reels_tab",
        )

        private val DEFAULT_SURFACE_VIEW_ID_PATTERNS = listOf(
            "shorts_player",
            "shorts_title",
            "reels_player",
            "reel_player",
            "shorts_viewer",
            "reels_viewer",
            "reel_time_bar",
            "reel_recycler",
            "reel_watch_player",
            "reel_watch_fragment",
        )

        private val DEFAULT_EXCLUDED_VIEW_ID_PATTERNS = listOf(
            "shorts_tab",
            "reels_tab",
            "home_tab",
        )
    }
}

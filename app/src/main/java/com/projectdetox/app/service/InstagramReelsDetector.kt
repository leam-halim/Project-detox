package com.projectdetox.app.service

import com.projectdetox.app.domain.model.MonitoringStatus

class InstagramReelsDetector(
    private val reelsViewIdPatterns: List<String> = DEFAULT_REELS_VIEW_ID_PATTERNS,
    private val excludedViewIdPatterns: List<String> = DEFAULT_EXCLUDED_VIEW_ID_PATTERNS,
    private val reelsTabViewIds: Set<String> = DEFAULT_REELS_TAB_VIEW_IDS,
) {

    fun detect(
        foregroundPackage: String?,
        hasWindowContent: Boolean,
        observedViewIds: Set<String>,
        selectedTabIds: Set<String> = emptySet(),
    ): MonitoringStatus = when {
        foregroundPackage != INSTAGRAM_PACKAGE -> MonitoringStatus.APP_NOT_ACTIVE
        !hasWindowContent || observedViewIds.isEmpty() -> MonitoringStatus.PAGE_UNKNOWN
        selectedTabIds.isNotEmpty() ->
            if (selectedTabIds.any { it in reelsTabViewIds }) {
                MonitoringStatus.REELS_DETECTED
            } else {
                MonitoringStatus.APP_ACTIVE
            }

        matchReelsIndicators(observedViewIds).isNotEmpty() -> MonitoringStatus.REELS_DETECTED
        else -> MonitoringStatus.PAGE_UNKNOWN
    }

    fun matchReelsIndicators(observedViewIds: Set<String>): List<String> =
        observedViewIds
            .filter { id -> reelsViewIdPatterns.any { id.contains(it) } }
            .filter { id -> excludedViewIdPatterns.none { id.contains(it) } }
            .sorted()

    companion object {
        const val INSTAGRAM_PACKAGE = "com.instagram.android"

        private val DEFAULT_REELS_TAB_VIEW_IDS = setOf(
            "$INSTAGRAM_PACKAGE:id/clips_tab",
            "$INSTAGRAM_PACKAGE:id/reels_tab",
        )

        private val DEFAULT_REELS_VIEW_ID_PATTERNS = listOf(
            "reels_clips",
            "clips_viewer",
            "reels_viewer",
        )

        private val DEFAULT_EXCLUDED_VIEW_ID_PATTERNS = listOf(
            "reels_tab",
        )
    }
}

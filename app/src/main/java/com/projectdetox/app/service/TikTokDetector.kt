package com.projectdetox.app.service

import com.projectdetox.app.domain.model.MonitoringStatus

/**
 * TikTok surface detector for one package (musically or global trill).
 * TikTok resource IDs are often obfuscated, so this only returns
 * REELS_DETECTED on explicit short-video surface markers.
 * Uncertain windows stay PAGE_UNKNOWN and are never counted.
 */
class TikTokDetector(
    private val tiktokPackage: String = TIKTOK_PACKAGE,
    private val surfaceViewIdPatterns: List<String> = DEFAULT_SURFACE_VIEW_ID_PATTERNS,
    private val excludedViewIdPatterns: List<String> = DEFAULT_EXCLUDED_VIEW_ID_PATTERNS,
) : VideoSurfaceDetector {

    override val targetPackage: String = tiktokPackage

    private val surfaceTabViewIds: Set<String> = setOf(
        "$tiktokPackage:id/tab_foryou",
        "$tiktokPackage:id/foryou_tab",
        "$tiktokPackage:id/for_you_tab",
    )

    private val tabExcludePatterns: List<String> = listOf(
        "tab_foryou",
        "foryou_tab",
        "for_you_tab",
        "profile_tab",
        "inbox_tab",
    )

    override fun detect(
        foregroundPackage: String?,
        hasWindowContent: Boolean,
        observedViewIds: Set<String>,
        selectedTabIds: Set<String>,
    ): MonitoringStatus = when {
        foregroundPackage != tiktokPackage -> MonitoringStatus.APP_NOT_ACTIVE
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
            .filter { id -> tabExcludePatterns.none { id.contains(it) } }
            .sorted()

    companion object {
        const val TIKTOK_PACKAGE = "com.zhiliaoapp.musically"
        const val TIKTOK_GLOBAL_PACKAGE = "com.ss.android.ugc.trill"

        private val DEFAULT_SURFACE_VIEW_ID_PATTERNS = listOf(
            "aweme_player",
            "video_play_view",
            "page_container_foryou",
            "foryou_container",
            "for_you_container",
            "short_video_player",
            "player_view",
            "video_seek_bar",
            "video_container_area",
            "video_visible_area",
        )

        private val DEFAULT_EXCLUDED_VIEW_ID_PATTERNS = listOf(
            "profile_tab",
            "inbox_tab",
        )
    }
}

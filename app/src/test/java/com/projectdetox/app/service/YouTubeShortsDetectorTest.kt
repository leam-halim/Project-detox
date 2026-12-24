package com.projectdetox.app.service

import com.projectdetox.app.domain.model.MonitoringStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeShortsDetectorTest {

    private val detector = YouTubeShortsDetector()

    private val homeTab = "com.google.android.youtube:id/home_tab"
    private val shortsTab = "com.google.android.youtube:id/shorts_tab"

    @Test
    fun `non youtube package returns APP_NOT_ACTIVE`() {
        val status = detector.detect(
            foregroundPackage = "com.instagram.android",
            hasWindowContent = true,
            observedViewIds = setOf("com.instagram.android:id/reels_clips_container"),
        )

        assertEquals(MonitoringStatus.APP_NOT_ACTIVE, status)
    }

    @Test
    fun `null package returns APP_NOT_ACTIVE`() {
        val status = detector.detect(
            foregroundPackage = null,
            hasWindowContent = false,
            observedViewIds = emptySet(),
        )

        assertEquals(MonitoringStatus.APP_NOT_ACTIVE, status)
    }

    @Test
    fun `youtube without window content returns PAGE_UNKNOWN`() {
        val status = detector.detect(
            foregroundPackage = YouTubeShortsDetector.YOUTUBE_PACKAGE,
            hasWindowContent = false,
            observedViewIds = emptySet(),
        )

        assertEquals(MonitoringStatus.PAGE_UNKNOWN, status)
    }

    @Test
    fun `selected shorts tab returns REELS_DETECTED`() {
        val status = detector.detect(
            foregroundPackage = YouTubeShortsDetector.YOUTUBE_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf(homeTab, shortsTab),
            selectedTabIds = setOf(shortsTab),
        )

        assertEquals(MonitoringStatus.REELS_DETECTED, status)
    }

    @Test
    fun `selected home tab returns APP_ACTIVE`() {
        val status = detector.detect(
            foregroundPackage = YouTubeShortsDetector.YOUTUBE_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf(homeTab, shortsTab),
            selectedTabIds = setOf(homeTab),
        )

        assertEquals(MonitoringStatus.APP_ACTIVE, status)
    }

    @Test
    fun `shorts player view id returns REELS_DETECTED`() {
        val status = detector.detect(
            foregroundPackage = YouTubeShortsDetector.YOUTUBE_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf("com.google.android.youtube:id/shorts_player"),
        )

        assertEquals(MonitoringStatus.REELS_DETECTED, status)
    }

    @Test
    fun `reel time bar from a11y tree returns REELS_DETECTED`() {
        val status = detector.detect(
            foregroundPackage = YouTubeShortsDetector.YOUTUBE_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf(
                "com.google.android.youtube:id/reel_time_bar",
                "com.google.android.youtube:id/pivot_bar",
            ),
        )

        assertEquals(MonitoringStatus.REELS_DETECTED, status)
    }

    @Test
    fun `reel recycler from shorts feed returns REELS_DETECTED`() {
        val status = detector.detect(
            foregroundPackage = YouTubeShortsDetector.YOUTUBE_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf(
                "com.google.android.youtube:id/reel_recycler",
                "com.google.android.youtube:id/reel_watch_player",
            ),
        )

        assertEquals(MonitoringStatus.REELS_DETECTED, status)
    }

    @Test
    fun `plain watch page without short video markers returns PAGE_UNKNOWN`() {
        val status = detector.detect(
            foregroundPackage = YouTubeShortsDetector.YOUTUBE_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf(
                "com.google.android.youtube:id/watch_player",
                "com.google.android.youtube:id/video_title",
            ),
        )

        assertEquals(MonitoringStatus.PAGE_UNKNOWN, status)
    }

    @Test
    fun `excluded tab id alone is not a presence match`() {
        val matches = detector.matchSurfaceIndicators(
            setOf(
                "com.google.android.youtube:id/shorts_tab",
                "com.google.android.youtube:id/shorts_player",
            ),
        )

        assertEquals(listOf("com.google.android.youtube:id/shorts_player"), matches)
        assertTrue(matches.none { it.contains("shorts_tab") })
        assertFalse(matches.isEmpty())
    }
}

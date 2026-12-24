package com.projectdetox.app.service

import com.projectdetox.app.domain.model.MonitoringStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InstagramReelsDetectorTest {

    private val detector = InstagramReelsDetector()

    private val feedTab = "com.instagram.android:id/feed_tab"
    private val clipsTab = "com.instagram.android:id/clips_tab"
    private val reelsTab = "com.instagram.android:id/reels_tab"

    @Test
    fun `non instagram package returns APP_NOT_ACTIVE`() {
        val status = detector.detect(
            foregroundPackage = "com.google.android.youtube",
            hasWindowContent = true,
            observedViewIds = setOf("com.google.android.youtube:id/shorts_player"),
            selectedTabIds = setOf("com.google.android.youtube:id/clips_tab"),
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
    fun `instagram without window content returns PAGE_UNKNOWN`() {
        val status = detector.detect(
            foregroundPackage = InstagramReelsDetector.INSTAGRAM_PACKAGE,
            hasWindowContent = false,
            observedViewIds = emptySet(),
        )

        assertEquals(MonitoringStatus.PAGE_UNKNOWN, status)
    }

    @Test
    fun `instagram without any view id returns PAGE_UNKNOWN`() {
        val status = detector.detect(
            foregroundPackage = InstagramReelsDetector.INSTAGRAM_PACKAGE,
            hasWindowContent = true,
            observedViewIds = emptySet(),
        )

        assertEquals(MonitoringStatus.PAGE_UNKNOWN, status)
    }

    @Test
    fun `selected clips tab returns REELS_DETECTED`() {
        val status = detector.detect(
            foregroundPackage = InstagramReelsDetector.INSTAGRAM_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf(feedTab, clipsTab, "com.instagram.android:id/tab_bar"),
            selectedTabIds = setOf(clipsTab),
        )

        assertEquals(MonitoringStatus.REELS_DETECTED, status)
    }

    @Test
    fun `selected reels tab returns REELS_DETECTED`() {
        val status = detector.detect(
            foregroundPackage = InstagramReelsDetector.INSTAGRAM_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf(feedTab, reelsTab),
            selectedTabIds = setOf(reelsTab),
        )

        assertEquals(MonitoringStatus.REELS_DETECTED, status)
    }

    @Test
    fun `selected feed tab returns APP_ACTIVE`() {
        val status = detector.detect(
            foregroundPackage = InstagramReelsDetector.INSTAGRAM_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf(feedTab, clipsTab),
            selectedTabIds = setOf(feedTab),
        )

        assertEquals(MonitoringStatus.APP_ACTIVE, status)
    }

    @Test
    fun `selected profile tab returns APP_ACTIVE`() {
        val status = detector.detect(
            foregroundPackage = InstagramReelsDetector.INSTAGRAM_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf(feedTab, "com.instagram.android:id/profile_tab"),
            selectedTabIds = setOf("com.instagram.android:id/profile_tab"),
        )

        assertEquals(MonitoringStatus.APP_ACTIVE, status)
    }

    @Test
    fun `no tab info with reels view id pattern returns REELS_DETECTED`() {
        val status = detector.detect(
            foregroundPackage = InstagramReelsDetector.INSTAGRAM_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf("com.instagram.android:id/reels_clips_container"),
        )

        assertEquals(MonitoringStatus.REELS_DETECTED, status)
    }

    @Test
    fun `no tab info without reels pattern returns PAGE_UNKNOWN`() {
        val status = detector.detect(
            foregroundPackage = InstagramReelsDetector.INSTAGRAM_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf(
                "com.instagram.android:id/action_bar_search",
                "com.instagram.android:id/feed_root",
            ),
        )

        assertEquals(MonitoringStatus.PAGE_UNKNOWN, status)
    }

    @Test
    fun `excluded reels_tab id alone is not a presence match`() {
        val matches = detector.matchReelsIndicators(
            setOf(
                "com.instagram.android:id/reels_tab",
                "com.instagram.android:id/reels_clips_container",
                "com.instagram.android:id/clips_viewer",
            ),
        )

        assertEquals(
            listOf(
                "com.instagram.android:id/clips_viewer",
                "com.instagram.android:id/reels_clips_container",
            ),
            matches,
        )
        assertTrue(matches.none { it.contains("reels_tab") })
    }
}

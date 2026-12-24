package com.projectdetox.app.service

import com.projectdetox.app.domain.model.MonitoringStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FacebookReelsDetectorTest {

    private val detector = FacebookReelsDetector()

    private val feedTab = "com.facebook.katana:id/feed_tab"
    private val reelsTab = "com.facebook.katana:id/reels_tab"

    @Test
    fun `non facebook package returns APP_NOT_ACTIVE`() {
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
    fun `facebook without window content returns PAGE_UNKNOWN`() {
        val status = detector.detect(
            foregroundPackage = FacebookReelsDetector.FACEBOOK_PACKAGE,
            hasWindowContent = false,
            observedViewIds = emptySet(),
        )

        assertEquals(MonitoringStatus.PAGE_UNKNOWN, status)
    }

    @Test
    fun `selected reels tab returns REELS_DETECTED`() {
        val status = detector.detect(
            foregroundPackage = FacebookReelsDetector.FACEBOOK_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf(feedTab, reelsTab),
            selectedTabIds = setOf(reelsTab),
        )

        assertEquals(MonitoringStatus.REELS_DETECTED, status)
    }

    @Test
    fun `selected feed tab returns APP_ACTIVE`() {
        val status = detector.detect(
            foregroundPackage = FacebookReelsDetector.FACEBOOK_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf(feedTab, reelsTab),
            selectedTabIds = setOf(feedTab),
        )

        assertEquals(MonitoringStatus.APP_ACTIVE, status)
    }

    @Test
    fun `reels media view id returns REELS_DETECTED`() {
        val status = detector.detect(
            foregroundPackage = FacebookReelsDetector.FACEBOOK_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf("com.facebook.katana:id/reels_media_group"),
        )

        assertEquals(MonitoringStatus.REELS_DETECTED, status)
    }

    @Test
    fun `regular feed without reels markers returns PAGE_UNKNOWN`() {
        val status = detector.detect(
            foregroundPackage = FacebookReelsDetector.FACEBOOK_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf(
                "com.facebook.katana:id/feed_root",
                "com.facebook.katana:id/composer",
            ),
        )

        assertEquals(MonitoringStatus.PAGE_UNKNOWN, status)
    }

    @Test
    fun `excluded tab id alone is not a presence match`() {
        val matches = detector.matchSurfaceIndicators(
            setOf(
                "com.facebook.katana:id/reels_tab",
                "com.facebook.katana:id/reels_media_group",
            ),
        )

        assertEquals(listOf("com.facebook.katana:id/reels_media_group"), matches)
        assertTrue(matches.none { it.contains("reels_tab") })
    }

    @Test
    fun `selected content desc reels tab returns REELS_DETECTED`() {
        val status = detector.detect(
            foregroundPackage = FacebookReelsDetector.FACEBOOK_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf("content_desc:Reels, Tab 1 dari 6"),
            selectedTabIds = setOf("Reels, Tab 1 dari 6"),
        )

        assertEquals(MonitoringStatus.REELS_DETECTED, status)
    }

    @Test
    fun `lihat reel content desc returns REELS_DETECTED`() {
        val status = detector.detect(
            foregroundPackage = FacebookReelsDetector.FACEBOOK_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf(
                "android:id/content",
                "content_desc:Lihat reel Cryz & Jai",
            ),
        )

        assertEquals(MonitoringStatus.REELS_DETECTED, status)
    }

    @Test
    fun `selected non reels content desc tab returns APP_ACTIVE`() {
        val status = detector.detect(
            foregroundPackage = FacebookReelsDetector.FACEBOOK_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf("content_desc:Kabar, Tab 2 dari 6"),
            selectedTabIds = setOf("Kabar, Tab 2 dari 6"),
        )

        assertEquals(MonitoringStatus.APP_ACTIVE, status)
    }
}

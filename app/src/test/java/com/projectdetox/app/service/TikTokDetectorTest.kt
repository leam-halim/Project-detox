package com.projectdetox.app.service

import com.projectdetox.app.domain.model.MonitoringStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TikTokDetectorTest {

    private val detector = TikTokDetector()

    @Test
    fun `non tiktok package returns APP_NOT_ACTIVE`() {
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
    fun `tiktok without window content returns PAGE_UNKNOWN`() {
        val status = detector.detect(
            foregroundPackage = TikTokDetector.TIKTOK_PACKAGE,
            hasWindowContent = false,
            observedViewIds = emptySet(),
        )

        assertEquals(MonitoringStatus.PAGE_UNKNOWN, status)
    }

    @Test
    fun `obfuscated ids without short video markers returns PAGE_UNKNOWN`() {
        val status = detector.detect(
            foregroundPackage = TikTokDetector.TIKTOK_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf(
                "com.zhiliaoapp.musically:id/f0",
                "com.zhiliaoapp.musically:id/f1",
                "com.zhiliaoapp.musically:id/ry",
            ),
        )

        assertEquals(MonitoringStatus.PAGE_UNKNOWN, status)
    }

    @Test
    fun `explicit player view id returns REELS_DETECTED`() {
        val status = detector.detect(
            foregroundPackage = TikTokDetector.TIKTOK_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf("com.zhiliaoapp.musically:id/aweme_player"),
        )

        assertEquals(MonitoringStatus.REELS_DETECTED, status)
    }

    @Test
    fun `selected for you tab returns REELS_DETECTED`() {
        val status = detector.detect(
            foregroundPackage = TikTokDetector.TIKTOK_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf(
                "com.zhiliaoapp.musically:id/tab_foryou",
                "com.zhiliaoapp.musically:id/tab_inbox",
            ),
            selectedTabIds = setOf("com.zhiliaoapp.musically:id/tab_foryou"),
        )

        assertEquals(MonitoringStatus.REELS_DETECTED, status)
    }

    @Test
    fun `selected profile tab returns APP_ACTIVE`() {
        val status = detector.detect(
            foregroundPackage = TikTokDetector.TIKTOK_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf(
                "com.zhiliaoapp.musically:id/tab_foryou",
                "com.zhiliaoapp.musically:id/profile_tab",
            ),
            selectedTabIds = setOf("com.zhiliaoapp.musically:id/profile_tab"),
        )

        assertEquals(MonitoringStatus.APP_ACTIVE, status)
    }

    @Test
    fun `excluded tab id alone is not a presence match`() {
        val matches = detector.matchSurfaceIndicators(
            setOf(
                "com.zhiliaoapp.musically:id/tab_foryou",
                "com.zhiliaoapp.musically:id/aweme_player",
            ),
        )

        assertEquals(listOf("com.zhiliaoapp.musically:id/aweme_player"), matches)
        assertTrue(matches.none { it.contains("tab_foryou") })
    }

    @Test
    fun `video seek bar surface returns REELS_DETECTED`() {
        val status = detector.detect(
            foregroundPackage = TikTokDetector.TIKTOK_PACKAGE,
            hasWindowContent = true,
            observedViewIds = setOf("com.zhiliaoapp.musically:id/video_seek_bar"),
        )

        assertEquals(MonitoringStatus.REELS_DETECTED, status)
    }

    @Test
    fun `global trill package routes when configured`() {
        val global = TikTokDetector(TikTokDetector.TIKTOK_GLOBAL_PACKAGE)

        assertEquals(
            MonitoringStatus.REELS_DETECTED,
            global.detect(
                foregroundPackage = TikTokDetector.TIKTOK_GLOBAL_PACKAGE,
                hasWindowContent = true,
                observedViewIds = setOf("com.ss.android.ugc.trill:id/aweme_player"),
            ),
        )
        assertEquals(
            MonitoringStatus.APP_NOT_ACTIVE,
            global.detect(
                foregroundPackage = TikTokDetector.TIKTOK_PACKAGE,
                hasWindowContent = true,
                observedViewIds = setOf("com.zhiliaoapp.musically:id/aweme_player"),
            ),
        )
    }
}

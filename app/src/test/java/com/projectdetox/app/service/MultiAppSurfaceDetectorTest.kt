package com.projectdetox.app.service

import com.projectdetox.app.domain.model.MonitoringStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiAppSurfaceDetectorTest {

    private val detector = MultiAppSurfaceDetector()

    @Test
    fun `covers all target packages including tiktok global`() {
        assertEquals(
            setOf(
                "com.instagram.android",
                "com.google.android.youtube",
                "com.facebook.katana",
                "com.zhiliaoapp.musically",
                "com.ss.android.ugc.trill",
            ),
            detector.targetPackages,
        )
        assertTrue(detector.isTargetPackage("com.instagram.android"))
        assertTrue(detector.isTargetPackage("com.google.android.youtube"))
        assertTrue(detector.isTargetPackage("com.facebook.katana"))
        assertTrue(detector.isTargetPackage("com.zhiliaoapp.musically"))
        assertTrue(detector.isTargetPackage("com.ss.android.ugc.trill"))
        assertFalse(detector.isTargetPackage("com.whatsapp"))
        assertFalse(detector.isTargetPackage(null))
    }

    @Test
    fun `unknown package returns APP_NOT_ACTIVE`() {
        val status = detector.detect(
            foregroundPackage = "com.android.chrome",
            hasWindowContent = true,
            observedViewIds = setOf("com.android.chrome:id/url_bar"),
        )

        assertEquals(MonitoringStatus.APP_NOT_ACTIVE, status)
        assertNull(detector.detectorFor("com.android.chrome"))
    }

    @Test
    fun `routes each package to its detector`() {
        assertEquals(
            "com.instagram.android",
            detector.detectorFor("com.instagram.android")?.targetPackage,
        )
        assertEquals(
            "com.google.android.youtube",
            detector.detectorFor("com.google.android.youtube")?.targetPackage,
        )
        assertEquals(
            "com.facebook.katana",
            detector.detectorFor("com.facebook.katana")?.targetPackage,
        )
        assertEquals(
            "com.zhiliaoapp.musically",
            detector.detectorFor("com.zhiliaoapp.musically")?.targetPackage,
        )
        assertEquals(
            "com.ss.android.ugc.trill",
            detector.detectorFor("com.ss.android.ugc.trill")?.targetPackage,
        )
    }

    @Test
    fun `tiktok global surface detected through registry`() {
        val status = detector.detect(
            foregroundPackage = "com.ss.android.ugc.trill",
            hasWindowContent = true,
            observedViewIds = setOf("com.ss.android.ugc.trill:id/aweme_player"),
        )

        assertEquals(MonitoringStatus.REELS_DETECTED, status)
    }

    @Test
    fun `instagram reels surface detected through registry`() {
        val status = detector.detect(
            foregroundPackage = "com.instagram.android",
            hasWindowContent = true,
            observedViewIds = setOf("com.instagram.android:id/reels_clips_container"),
        )

        assertEquals(MonitoringStatus.REELS_DETECTED, status)
    }

    @Test
    fun `youtube shorts surface detected through registry`() {
        val status = detector.detect(
            foregroundPackage = "com.google.android.youtube",
            hasWindowContent = true,
            observedViewIds = setOf("com.google.android.youtube:id/shorts_player"),
        )

        assertEquals(MonitoringStatus.REELS_DETECTED, status)
    }

    @Test
    fun `regular feed is not counted as surface`() {
        val status = detector.detect(
            foregroundPackage = "com.instagram.android",
            hasWindowContent = true,
            observedViewIds = setOf(
                "com.instagram.android:id/feed_root",
                "com.instagram.android:id/action_bar_search",
            ),
        )

        assertEquals(MonitoringStatus.PAGE_UNKNOWN, status)
    }

    @Test
    fun `match indicators returns empty for unknown package`() {
        assertTrue(
            detector.matchSurfaceIndicators(
                "com.android.chrome",
                setOf("com.android.chrome:id/url_bar"),
            ).isEmpty(),
        )
    }
}

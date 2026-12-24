package com.projectdetox.app.service

import com.projectdetox.app.domain.model.MonitoringState
import com.projectdetox.app.domain.model.MonitoringStatus
import com.projectdetox.app.domain.model.VideoCountEvent
import com.projectdetox.app.domain.model.VideoDetectionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class VideoDetectionEngineTest {

    private lateinit var engine: VideoDetectionEngine
    private val countedEvents = mutableListOf<VideoCountEvent>()
    private var now = 100_000L

    @Before
    fun setUp() {
        engine = VideoDetectionEngine(clock = { now })
        engine.onVideoCounted = { event -> countedEvents.add(event) }
        engine.onMonitoringStateChanged(MonitoringState.ACTIVE, now)
    }

    private fun enterReels() = engine.onPageStatusChanged(MonitoringStatus.REELS_DETECTED, now)

    private fun leaveReels() = engine.onPageStatusChanged(MonitoringStatus.APP_ACTIVE, now)

    private fun scroll(
        fromIndex: Int,
        toIndex: Int = fromIndex,
        itemCount: Int = 34,
        sourceClass: String? = "androidx.viewpager.widget.ViewPager",
    ) = engine.onScrollEvent(
        VideoDetectionEngine.ScrollSignal(
            fromIndex = fromIndex,
            toIndex = toIndex,
            itemCount = itemCount,
            sourceClass = sourceClass,
        ),
    )

    @Test
    fun memasukiHalamanReelsMengaktifkanEngine() {
        assertEquals(VideoDetectionStatus.IDLE, engine.status)
        enterReels()
        assertEquals(VideoDetectionStatus.WATCHING, engine.status)
    }

    @Test
    fun videoPertamaTerdeteksiSaatMasukReels() {
        enterReels()
        assertEquals(1, engine.sessionCount)
        assertEquals(VideoDetectionStatus.WATCHING, engine.status)
    }

    @Test
    fun perpindahanVideoBerikutnyaDihitung() {
        enterReels()
        scroll(fromIndex = 18)
        assertEquals(1, engine.sessionCount)

        val state = scroll(fromIndex = 19)
        assertEquals(2, engine.sessionCount)
        assertEquals(VideoDetectionStatus.VIDEO_CHANGED, state.status)
        assertEquals(2, state.sessionCount)
    }

    @Test
    fun eventDuplikatTidakDihitung() {
        enterReels()
        scroll(fromIndex = 18)
        scroll(fromIndex = 18)
        scroll(fromIndex = 18)
        assertEquals(1, engine.sessionCount)
        assertEquals(VideoDetectionStatus.WATCHING, engine.status)

        scroll(fromIndex = 19)
        scroll(fromIndex = 19)
        assertEquals(2, engine.sessionCount)
    }

    @Test
    fun eventScrollTidakRelevanDiabaikan() {
        enterReels()
        scroll(fromIndex = 18)
        val before = engine.sessionCount

        val state = scroll(fromIndex = 25, sourceClass = "android.widget.ListView")

        assertEquals(before, state.sessionCount)
        assertEquals(VideoDetectionStatus.WATCHING, state.status)
    }

    @Test
    fun frameLayoutIndexlessScrollCountsWhenAdvancing() {
        enterReels()
        now += VideoDetectionEngine.SCROLLY_COUNT_COOLDOWN_MS + 1
        engine.onScrollEvent(
            VideoDetectionEngine.ScrollSignal(
                fromIndex = -1,
                toIndex = -1,
                itemCount = -1,
                sourceClass = "android.widget.FrameLayout",
                scrollY = 100,
            ),
        )
        val before = engine.sessionCount

        val state = engine.onScrollEvent(
            VideoDetectionEngine.ScrollSignal(
                fromIndex = -1,
                toIndex = -1,
                itemCount = -1,
                sourceClass = "android.widget.FrameLayout",
                scrollY = 900,
            ),
        )

        assertEquals(before + 1, state.sessionCount)
        assertEquals(VideoDetectionStatus.VIDEO_CHANGED, state.status)
        assertTrue(state.reason.orEmpty().startsWith("scroll_y_advanced_"))
    }

    @Test
    fun keluarDariReelsMenghentikanDeteksi() {
        enterReels()
        scroll(fromIndex = 18)
        val before = engine.sessionCount

        leaveReels()
        assertEquals(VideoDetectionStatus.IDLE, engine.status)

        val state = scroll(fromIndex = 19)
        assertEquals(VideoDetectionStatus.IDLE, state.status)
        assertEquals(before, state.sessionCount)
    }

    @Test
    fun monitoringPausedMenghentikanDeteksi() {
        enterReels()
        scroll(fromIndex = 18)
        val before = engine.sessionCount

        val state = engine.onMonitoringStateChanged(MonitoringState.PAUSED, now)
        assertEquals(VideoDetectionStatus.IDLE, state.status)
        assertEquals(before, state.sessionCount)

        val afterScroll = scroll(fromIndex = 19)
        assertEquals(VideoDetectionStatus.IDLE, afterScroll.status)
        assertEquals(before, afterScroll.sessionCount)
    }

    @Test
    fun monitoringDisabledMenghentikanDeteksi() {
        enterReels()
        val before = engine.sessionCount

        val state = engine.onMonitoringStateChanged(MonitoringState.DISABLED, now)
        assertEquals(VideoDetectionStatus.IDLE, state.status)

        val afterScroll = scroll(fromIndex = 19)
        assertEquals(VideoDetectionStatus.IDLE, afterScroll.status)
        assertEquals(before, afterScroll.sessionCount)
    }

    @Test
    fun ketidakpastianDeteksiTidakMenambahHitungan() {
        enterReels()
        val before = engine.sessionCount

        val state = scroll(fromIndex = -1, toIndex = -1, itemCount = 0)
        assertEquals(VideoDetectionStatus.DETECTION_UNCERTAIN, state.status)
        assertEquals(before, state.sessionCount)
    }

    @Test
    fun indexTidakValidTidakDihitung() {
        enterReels()
        scroll(fromIndex = 10)
        val before = engine.sessionCount

        val state = scroll(fromIndex = 99, itemCount = 34)
        assertEquals(VideoDetectionStatus.DETECTION_UNCERTAIN, state.status)
        assertEquals(before, state.sessionCount)
    }

    @Test
    fun reentryCepatTidakMenghitungUlang() {
        enterReels()
        assertEquals(1, engine.sessionCount)

        now += 1_000
        leaveReels()
        now += 1_000
        enterReels()

        assertEquals(1, engine.sessionCount)
        assertEquals(VideoDetectionStatus.WATCHING, engine.status)
    }

    @Test
    fun reentrySetelahDebounceMenghitungVideoBaru() {
        enterReels()
        assertEquals(1, engine.sessionCount)

        now += 1_000
        leaveReels()
        now += VideoDetectionEngine.DEFAULT_REENTRY_DEBOUNCE_MS + 1
        enterReels()

        assertEquals(2, engine.sessionCount)
    }

    @Test
    fun statusSamaTidakMemicuHitunganUlang() {
        enterReels()
        scroll(fromIndex = 18)
        scroll(fromIndex = 19)
        val beforeCount = engine.sessionCount
        val beforeStatus = engine.status
        assertEquals(VideoDetectionStatus.VIDEO_CHANGED, beforeStatus)

        // Republishing the same status must not re-run entry counting.
        val state = engine.onPageStatusChanged(MonitoringStatus.REELS_DETECTED, now)

        assertEquals(beforeCount, state.sessionCount)
        assertEquals(beforeStatus, state.status)
        assertEquals("video_changed_18_to_19", state.reason)
    }

    @Test
    fun flappingStatusCeptDidalamDebounceTidakDoubleCount() {
        enterReels()
        assertEquals(1, engine.sessionCount)

        now += 500
        leaveReels()
        now += 500
        engine.onPageStatusChanged(MonitoringStatus.PAGE_UNKNOWN, now)
        now += 500
        enterReels()

        assertEquals(1, engine.sessionCount)
    }

    @Test
    fun resumeMonitoringTidakMenghitungUlang() {
        enterReels()
        scroll(fromIndex = 18)
        assertEquals(1, engine.sessionCount)

        now += 10_000
        engine.onMonitoringStateChanged(MonitoringState.PAUSED, now)
        now += 10_000
        engine.onMonitoringStateChanged(MonitoringState.ACTIVE, now)

        assertEquals(1, engine.sessionCount)
        assertEquals(VideoDetectionStatus.WATCHING, engine.status)
    }

    @Test
    fun rewindKecilTidakDihitungSebagaiVideoBaru() {
        enterReels()
        scroll(fromIndex = 20)
        val before = engine.sessionCount

        val state = scroll(fromIndex = 19)
        assertEquals(before, state.sessionCount)
        assertEquals(VideoDetectionStatus.WATCHING, state.status)

        val forward = scroll(fromIndex = 20)
        assertEquals(before, forward.sessionCount)
    }

    @Test
    fun indexResetBesardiAdopsiTanpaHitungan() {
        enterReels()
        scroll(fromIndex = 25)
        val before = engine.sessionCount

        val reset = scroll(fromIndex = 10, itemCount = 40)
        assertEquals(before, reset.sessionCount)
        assertEquals(VideoDetectionStatus.WATCHING, reset.status)

        val counted = scroll(fromIndex = 11, itemCount = 40)
        assertEquals(before + 1, counted.sessionCount)
    }

    @Test
    fun scrollSebelumMasukReelsDiabaikan() {
        val state = scroll(fromIndex = 5)
        assertEquals(VideoDetectionStatus.IDLE, state.status)
        assertEquals(0, state.sessionCount)
    }

    @Test
    fun setelahVideoChangedEventBerikutnyaKembaliWatching() {
        enterReels()
        scroll(fromIndex = 18)
        scroll(fromIndex = 19)
        assertEquals(VideoDetectionStatus.VIDEO_CHANGED, engine.status)

        val state = scroll(fromIndex = 19)
        assertEquals(VideoDetectionStatus.WATCHING, state.status)
        assertNotNull(state.reason)
    }

    @Test
    fun memasukiReelsMemancarkanEventCounter() {
        enterReels()

        assertEquals(1, countedEvents.size)
        assertEquals("com.instagram.android", countedEvents.first().packageName)
        assertTrue(countedEvents.first().id.isNotEmpty())
    }

    @Test
    fun perpindahanVideoMemancarkanEventCounter() {
        enterReels()
        countedEvents.clear()

        scroll(fromIndex = 18)
        scroll(fromIndex = 19)
        scroll(fromIndex = 20)

        assertEquals(2, countedEvents.size)
        assertEquals(3, engine.sessionCount)
    }

    @Test
    fun deteksiUncertainTidakMemancarkanEventCounter() {
        enterReels()
        countedEvents.clear()

        scroll(fromIndex = -1, toIndex = -1, itemCount = 0)

        assertEquals(0, countedEvents.size)
        assertEquals(VideoDetectionStatus.DETECTION_UNCERTAIN, engine.status)
    }

    @Test
    fun monitoringPausedTidakMemancarkanEventCounter() {
        enterReels()
        engine.onMonitoringStateChanged(MonitoringState.PAUSED, now)
        countedEvents.clear()

        scroll(fromIndex = 19)

        assertEquals(0, countedEvents.size)
    }

    @Test
    fun monitoringDisabledTidakMemancarkanEventCounter() {
        enterReels()
        engine.onMonitoringStateChanged(MonitoringState.DISABLED, now)
        countedEvents.clear()

        scroll(fromIndex = 19)

        assertEquals(0, countedEvents.size)
    }

    @Test
    fun limitBlockedTidakMenghitungVideoBaru() {
        var blocked = true
        engine = VideoDetectionEngine(isLimitBlocked = { blocked }, clock = { now })
        engine.onVideoCounted = { event -> countedEvents.add(event) }
        engine.onMonitoringStateChanged(MonitoringState.ACTIVE, now)

        enterReels()
        countedEvents.clear()
        // first entry already attempted while blocked — no count
        assertEquals(0, engine.sessionCount)
        assertEquals("count_blocked_limit_reached", engine.reason)

        scroll(fromIndex = 18)
        scroll(fromIndex = 19)
        assertEquals(0, engine.sessionCount)
        assertEquals(0, countedEvents.size)
        assertEquals("count_blocked_limit_reached", engine.reason)
    }

    @Test
    fun limitUnblockedKembaliMenghitung() {
        var blocked = true
        engine = VideoDetectionEngine(isLimitBlocked = { blocked }, clock = { now })
        engine.onVideoCounted = { event -> countedEvents.add(event) }
        engine.onMonitoringStateChanged(MonitoringState.ACTIVE, now)

        enterReels()
        assertEquals(0, engine.sessionCount)

        blocked = false
        scroll(fromIndex = 18)
        scroll(fromIndex = 19)
        assertEquals(1, engine.sessionCount)
        assertEquals(1, countedEvents.size)
        assertEquals(VideoDetectionStatus.VIDEO_CHANGED, engine.status)
    }

    @Test
    fun scrollFromOtherPackageIsIgnored() {
        engine = VideoDetectionEngine(
            supportedPackages = setOf(
                InstagramReelsDetector.INSTAGRAM_PACKAGE,
                "com.google.android.youtube",
            ),
            clock = { now },
        )
        engine.onVideoCounted = { event -> countedEvents.add(event) }
        engine.onMonitoringStateChanged(MonitoringState.ACTIVE, now)
        engine.onPageStatusChanged(
            MonitoringStatus.REELS_DETECTED,
            now,
            InstagramReelsDetector.INSTAGRAM_PACKAGE,
        )
        engine.onScrollEvent(
            VideoDetectionEngine.ScrollSignal(18, 18, 34, "androidx.viewpager.widget.ViewPager"),
            InstagramReelsDetector.INSTAGRAM_PACKAGE,
        )
        val before = engine.sessionCount
        countedEvents.clear()

        val state = engine.onScrollEvent(
            VideoDetectionEngine.ScrollSignal(19, 19, 34, "androidx.recyclerview.widget.RecyclerView"),
            "com.google.android.youtube",
        )

        assertEquals(before, state.sessionCount)
        assertTrue(countedEvents.isEmpty())
    }

    @Test
    fun switchingTargetPackageResetsRewindStateAndCountsFirstVideo() {
        engine = VideoDetectionEngine(
            supportedPackages = setOf(
                InstagramReelsDetector.INSTAGRAM_PACKAGE,
                "com.google.android.youtube",
            ),
            clock = { now },
        )
        engine.onVideoCounted = { event -> countedEvents.add(event) }
        engine.onMonitoringStateChanged(MonitoringState.ACTIVE, now)

        engine.onPageStatusChanged(
            MonitoringStatus.REELS_DETECTED,
            now,
            InstagramReelsDetector.INSTAGRAM_PACKAGE,
        )
        engine.onScrollEvent(
            VideoDetectionEngine.ScrollSignal(18, 18, 34, "androidx.viewpager.widget.ViewPager"),
            InstagramReelsDetector.INSTAGRAM_PACKAGE,
        )
        engine.onScrollEvent(
            VideoDetectionEngine.ScrollSignal(19, 19, 34, "androidx.viewpager.widget.ViewPager"),
            InstagramReelsDetector.INSTAGRAM_PACKAGE,
        )
        val afterIg = engine.sessionCount
        countedEvents.clear()

        now += 10_000
        engine.onPageStatusChanged(
            MonitoringStatus.REELS_DETECTED,
            now,
            "com.google.android.youtube",
        )

        assertEquals(afterIg + 1, engine.sessionCount)
        assertEquals(1, countedEvents.size)
        assertEquals("com.google.android.youtube", countedEvents.first().packageName)
        assertEquals(VideoDetectionStatus.WATCHING, engine.status)
    }

    @Test
    fun recyclerScrollCountsOnShortVideoSurface() {
        enterReels()
        engine.onScrollEvent(
            VideoDetectionEngine.ScrollSignal(10, 10, 50, "androidx.recyclerview.widget.RecyclerView"),
            InstagramReelsDetector.INSTAGRAM_PACKAGE,
        )
        val before = engine.sessionCount
        countedEvents.clear()

        val state = engine.onScrollEvent(
            VideoDetectionEngine.ScrollSignal(11, 11, 50, "androidx.recyclerview.widget.RecyclerView"),
            InstagramReelsDetector.INSTAGRAM_PACKAGE,
        )

        assertEquals(before + 1, state.sessionCount)
        assertEquals(VideoDetectionStatus.VIDEO_CHANGED, state.status)
        assertEquals(1, countedEvents.size)
    }

    @Test
    fun indexlessScrollWithoutAdvanceDoesNotCount() {
        enterReels()
        val before = engine.sessionCount

        val adopt = engine.onScrollEvent(
            VideoDetectionEngine.ScrollSignal(
                fromIndex = -1,
                toIndex = -1,
                itemCount = -1,
                sourceClass = "androidx.viewpager.widget.ViewPager",
                scrollY = 100,
            ),
        )
        assertEquals(before, adopt.sessionCount)
        assertEquals(VideoDetectionStatus.WATCHING, adopt.status)

        val small = engine.onScrollEvent(
            VideoDetectionEngine.ScrollSignal(
                fromIndex = -1,
                toIndex = -1,
                itemCount = -1,
                sourceClass = "androidx.viewpager.widget.ViewPager",
                scrollY = 150,
            ),
        )
        assertEquals(before, small.sessionCount)
        assertEquals(VideoDetectionStatus.WATCHING, small.status)
    }

    @Test
    fun indexlessScrollAdvanceCountsAfterCooldown() {
        enterReels()
        now += VideoDetectionEngine.SCROLLY_COUNT_COOLDOWN_MS + 1
        engine.onScrollEvent(
            VideoDetectionEngine.ScrollSignal(
                fromIndex = -1,
                toIndex = -1,
                itemCount = -1,
                sourceClass = "androidx.viewpager.widget.ViewPager",
                scrollY = 100,
            ),
        )
        val before = engine.sessionCount
        countedEvents.clear()

        val state = engine.onScrollEvent(
            VideoDetectionEngine.ScrollSignal(
                fromIndex = -1,
                toIndex = -1,
                itemCount = -1,
                sourceClass = "androidx.viewpager.widget.ViewPager",
                scrollY = 800,
            ),
        )

        assertEquals(before + 1, state.sessionCount)
        assertEquals(VideoDetectionStatus.VIDEO_CHANGED, state.status)
        assertEquals(1, countedEvents.size)
        assertTrue(state.reason.orEmpty().startsWith("scroll_y_advanced_"))
    }

    @Test
    fun indexlessScrollCooldownSuppressesDoubleCount() {
        enterReels()
        now += VideoDetectionEngine.SCROLLY_COUNT_COOLDOWN_MS + 1
        engine.onScrollEvent(
            VideoDetectionEngine.ScrollSignal(
                fromIndex = -1,
                toIndex = -1,
                itemCount = -1,
                sourceClass = "androidx.viewpager.widget.ViewPager",
                scrollY = 100,
            ),
        )
        engine.onScrollEvent(
            VideoDetectionEngine.ScrollSignal(
                fromIndex = -1,
                toIndex = -1,
                itemCount = -1,
                sourceClass = "androidx.viewpager.widget.ViewPager",
                scrollY = 900,
            ),
        )
        val afterFirst = engine.sessionCount
        assertEquals(2, afterFirst)
        countedEvents.clear()

        val state = engine.onScrollEvent(
            VideoDetectionEngine.ScrollSignal(
                fromIndex = -1,
                toIndex = -1,
                itemCount = -1,
                sourceClass = "androidx.viewpager.widget.ViewPager",
                scrollY = 1800,
            ),
        )

        assertEquals(afterFirst, state.sessionCount)
        assertTrue(countedEvents.isEmpty())
        assertEquals("scroll_y_cooldown", state.reason)
    }

    @Test
    fun invalidIndexWithZeroScrollYStillUncertain() {
        enterReels()
        val before = engine.sessionCount

        val state = scroll(fromIndex = -1, toIndex = -1, itemCount = 0)

        assertEquals(VideoDetectionStatus.DETECTION_UNCERTAIN, state.status)
        assertEquals(before, state.sessionCount)
    }
}

package com.projectdetox.app.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockPolicyTest {

    private val day = LocalDate.of(2026, 12, 1)

    @Test
    fun shouldBlockCountOnlyWhenLimitReachedWithoutOverride() {
        assertFalse(BlockPolicy.shouldBlockCount(LimitStatus.OK, null, day))
        assertFalse(BlockPolicy.shouldBlockCount(LimitStatus.NEAR_LIMIT, null, day))
        assertTrue(BlockPolicy.shouldBlockCount(LimitStatus.LIMIT_REACHED, null, day))
    }

    @Test
    fun shouldBlockCountFalseWhenOverrideGrantedToday() {
        assertFalse(BlockPolicy.shouldBlockCount(LimitStatus.LIMIT_REACHED, day, day))
    }

    @Test
    fun shouldBlockCountTrueWhenOverrideIsFromYesterday() {
        assertTrue(
            BlockPolicy.shouldBlockCount(LimitStatus.LIMIT_REACHED, day.minusDays(1), day),
        )
    }

    @Test
    fun shouldBlockCountFalseWhenLimitRaisedAfterOverride() {
        assertFalse(BlockPolicy.shouldBlockCount(LimitStatus.OK, day, day))
    }

    @Test
    fun overlayShowsOnReelsWhenLimitReachedAndFresh() {
        val show = BlockPolicy.shouldShowOverlay(
            limitStatus = LimitStatus.LIMIT_REACHED,
            monitoringActive = true,
            reelsDetected = true,
            overrideDate = null,
            today = day,
            lastTargetActivityAtMs = 1_000L,
            nowMs = 1_500L,
        )
        assertTrue(show)
    }

    @Test
    fun overlayHiddenWhenNotLimitReached() {
        assertFalse(
            BlockPolicy.shouldShowOverlay(
                limitStatus = LimitStatus.NEAR_LIMIT,
                monitoringActive = true,
                reelsDetected = true,
                overrideDate = null,
                today = day,
                lastTargetActivityAtMs = 1_000L,
                nowMs = 1_500L,
            ),
        )
    }

    @Test
    fun overlayHiddenWhenNotOnReels() {
        assertFalse(
            BlockPolicy.shouldShowOverlay(
                limitStatus = LimitStatus.LIMIT_REACHED,
                monitoringActive = true,
                reelsDetected = false,
                overrideDate = null,
                today = day,
                lastTargetActivityAtMs = 1_000L,
                nowMs = 1_500L,
            ),
        )
    }

    @Test
    fun overlayHiddenWhenMonitoringNotActive() {
        assertFalse(
            BlockPolicy.shouldShowOverlay(
                limitStatus = LimitStatus.LIMIT_REACHED,
                monitoringActive = false,
                reelsDetected = true,
                overrideDate = null,
                today = day,
                lastTargetActivityAtMs = 1_000L,
                nowMs = 1_500L,
            ),
        )
    }

    @Test
    fun overlayHiddenWhenOverrideGrantedToday() {
        assertFalse(
            BlockPolicy.shouldShowOverlay(
                limitStatus = LimitStatus.LIMIT_REACHED,
                monitoringActive = true,
                reelsDetected = true,
                overrideDate = day,
                today = day,
                lastTargetActivityAtMs = 1_000L,
                nowMs = 1_500L,
            ),
        )
    }

    @Test
    fun overlayShowsAgainAfterNewDate() {
        assertTrue(
            BlockPolicy.shouldShowOverlay(
                limitStatus = LimitStatus.LIMIT_REACHED,
                monitoringActive = true,
                reelsDetected = true,
                overrideDate = day.minusDays(1),
                today = day,
                lastTargetActivityAtMs = 1_000L,
                nowMs = 1_500L,
            ),
        )
    }

    @Test
    fun overlayHiddenWhenTargetActivityStale() {
        assertFalse(
            BlockPolicy.shouldShowOverlay(
                limitStatus = LimitStatus.LIMIT_REACHED,
                monitoringActive = true,
                reelsDetected = true,
                overrideDate = null,
                today = day,
                lastTargetActivityAtMs = 1_000L,
                nowMs = 1_000L + BlockPolicy.DEFAULT_MAX_STALENESS_MS + 1,
            ),
        )
    }

    @Test
    fun overlayHiddenWhenNoTargetActivityYet() {
        assertFalse(
            BlockPolicy.shouldShowOverlay(
                limitStatus = LimitStatus.LIMIT_REACHED,
                monitoringActive = true,
                reelsDetected = true,
                overrideDate = null,
                today = day,
                lastTargetActivityAtMs = 0L,
                nowMs = 5_000L,
            ),
        )
    }
}

package com.projectdetox.app.overlay

import com.projectdetox.app.domain.model.MonitoringState
import com.projectdetox.app.domain.model.MonitoringStatus
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandPolicyTest {

    @Test
    fun `shows when ACTIVE and REELS_DETECTED`() {
        assertTrue(IslandPolicy.shouldShow(MonitoringState.ACTIVE, MonitoringStatus.REELS_DETECTED))
    }

    @Test
    fun `hides when PAUSED and REELS_DETECTED`() {
        assertFalse(IslandPolicy.shouldShow(MonitoringState.PAUSED, MonitoringStatus.REELS_DETECTED))
    }

    @Test
    fun `hides when DISABLED and REELS_DETECTED`() {
        assertFalse(IslandPolicy.shouldShow(MonitoringState.DISABLED, MonitoringStatus.REELS_DETECTED))
    }

    @Test
    fun `hides when ACTIVE and APP_NOT_ACTIVE`() {
        assertFalse(IslandPolicy.shouldShow(MonitoringState.ACTIVE, MonitoringStatus.APP_NOT_ACTIVE))
    }

    @Test
    fun `hides when ACTIVE and APP_ACTIVE`() {
        assertFalse(IslandPolicy.shouldShow(MonitoringState.ACTIVE, MonitoringStatus.APP_ACTIVE))
    }

    @Test
    fun `hides when ACTIVE and PAGE_UNKNOWN`() {
        assertFalse(IslandPolicy.shouldShow(MonitoringState.ACTIVE, MonitoringStatus.PAGE_UNKNOWN))
    }

    @Test
    fun `fresh instagram activity shows island`() {
        assertTrue(
            IslandPolicy.shouldShow(
                monitoringState = MonitoringState.ACTIVE,
                status = MonitoringStatus.REELS_DETECTED,
                lastInstagramActivityAtMs = 1_000L,
                nowMs = 1_500L,
            ),
        )
    }

    @Test
    fun `stale instagram activity hides island`() {
        assertFalse(
            IslandPolicy.shouldShow(
                monitoringState = MonitoringState.ACTIVE,
                status = MonitoringStatus.REELS_DETECTED,
                lastInstagramActivityAtMs = 1_000L,
                nowMs = 1_000L + IslandPolicy.DEFAULT_MAX_STALENESS_MS + 1L,
            ),
        )
    }

    @Test
    fun `zero last activity hides island even if status is REELS_DETECTED`() {
        assertFalse(
            IslandPolicy.shouldShow(
                monitoringState = MonitoringState.ACTIVE,
                status = MonitoringStatus.REELS_DETECTED,
                lastInstagramActivityAtMs = 0L,
                nowMs = 10_000L,
            ),
        )
    }

    @Test
    fun `activity in the future is rejected`() {
        assertFalse(
            IslandPolicy.shouldShow(
                monitoringState = MonitoringState.ACTIVE,
                status = MonitoringStatus.REELS_DETECTED,
                lastInstagramActivityAtMs = 5_000L,
                nowMs = 1_000L,
            ),
        )
    }

    @Test
    fun `boundary age equals max staleness still shows`() {
        val last = 1_000L
        assertTrue(
            IslandPolicy.shouldShow(
                monitoringState = MonitoringState.ACTIVE,
                status = MonitoringStatus.REELS_DETECTED,
                lastInstagramActivityAtMs = last,
                nowMs = last + IslandPolicy.DEFAULT_MAX_STALENESS_MS,
            ),
        )
    }
}

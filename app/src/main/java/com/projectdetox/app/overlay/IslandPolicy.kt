package com.projectdetox.app.overlay

import com.projectdetox.app.domain.model.MonitoringState
import com.projectdetox.app.domain.model.MonitoringStatus

object IslandPolicy {

    /** Hide island if Instagram produced no activity for this long (elapsedRealtime). */
    const val DEFAULT_MAX_STALENESS_MS = 3_000L

    fun shouldShow(monitoringState: MonitoringState, status: MonitoringStatus): Boolean =
        monitoringState == MonitoringState.ACTIVE && status == MonitoringStatus.REELS_DETECTED

    fun shouldShow(
        monitoringState: MonitoringState,
        status: MonitoringStatus,
        lastInstagramActivityAtMs: Long,
        nowMs: Long,
        maxStalenessMs: Long = DEFAULT_MAX_STALENESS_MS,
    ): Boolean {
        if (!shouldShow(monitoringState, status)) return false
        if (lastInstagramActivityAtMs <= 0L) return false
        val age = nowMs - lastInstagramActivityAtMs
        return age in 0..maxStalenessMs
    }
}

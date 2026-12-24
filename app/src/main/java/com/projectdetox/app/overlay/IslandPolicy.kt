package com.projectdetox.app.overlay

import com.projectdetox.app.domain.model.MonitoringState
import com.projectdetox.app.domain.model.MonitoringStatus

object IslandPolicy {

    /** Hide island if a monitored target produced no activity for this long. */
    const val DEFAULT_MAX_STALENESS_MS = 3_000L

    fun shouldShow(monitoringState: MonitoringState, status: MonitoringStatus): Boolean =
        monitoringState == MonitoringState.ACTIVE && status == MonitoringStatus.REELS_DETECTED

    fun shouldShow(
        monitoringState: MonitoringState,
        status: MonitoringStatus,
        lastTargetActivityAtMs: Long,
        nowMs: Long,
        maxStalenessMs: Long = DEFAULT_MAX_STALENESS_MS,
    ): Boolean {
        if (!shouldShow(monitoringState, status)) return false
        if (lastTargetActivityAtMs <= 0L) return false
        val age = nowMs - lastTargetActivityAtMs
        return age in 0..maxStalenessMs
    }
}

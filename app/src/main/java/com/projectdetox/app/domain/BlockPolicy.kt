package com.projectdetox.app.domain

import java.time.LocalDate

/**
 * Pure rules for Reels blocking when the daily limit is reached.
 */
object BlockPolicy {

    /** Hide block overlay if a monitored target produced no activity for this long. */
    const val DEFAULT_MAX_STALENESS_MS = 3_000L

    /**
     * True when new video counts must be rejected: limit reached and no
     * override was granted for [today]. Raising the limit clears the state
     * on its own because the status is no longer LIMIT_REACHED.
     */
    fun shouldBlockCount(
        limitStatus: LimitStatus,
        overrideDate: LocalDate?,
        today: LocalDate,
    ): Boolean =
        limitStatus == LimitStatus.LIMIT_REACHED && overrideDate != today

    /**
     * Full-screen block overlay shows only on a short-video surface while ACTIVE,
     * limit reached, no override for [today], and target activity is fresh.
     */
    fun shouldShowOverlay(
        limitStatus: LimitStatus,
        monitoringActive: Boolean,
        reelsDetected: Boolean,
        overrideDate: LocalDate?,
        today: LocalDate,
        lastTargetActivityAtMs: Long,
        nowMs: Long,
        maxStalenessMs: Long = DEFAULT_MAX_STALENESS_MS,
    ): Boolean {
        if (!shouldBlockCount(limitStatus, overrideDate, today)) return false
        if (!monitoringActive) return false
        if (!reelsDetected) return false
        if (lastTargetActivityAtMs <= 0L) return false
        val age = nowMs - lastTargetActivityAtMs
        return age in 0..maxStalenessMs
    }
}

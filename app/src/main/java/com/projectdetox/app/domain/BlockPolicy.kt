package com.projectdetox.app.domain

import java.time.LocalDate

/**
 * Pure rules for Reels blocking when the daily limit is reached.
 */
object BlockPolicy {

    /** Hide block overlay if Instagram produced no activity for this long (elapsedRealtime). */
    const val DEFAULT_MAX_STALENESS_MS = 3_000L

    /** True when new video counts must be rejected (limit reached, any dismiss state). */
    fun shouldBlockCount(limitStatus: LimitStatus): Boolean =
        limitStatus == LimitStatus.LIMIT_REACHED

    /**
     * Full-screen block overlay shows only on Instagram Reels while ACTIVE,
     * limit reached, not already dismissed for [today], and IG activity is fresh.
     */
    fun shouldShowOverlay(
        limitStatus: LimitStatus,
        monitoringActive: Boolean,
        reelsDetected: Boolean,
        dismissedDate: LocalDate?,
        today: LocalDate,
        lastInstagramActivityAtMs: Long,
        nowMs: Long,
        maxStalenessMs: Long = DEFAULT_MAX_STALENESS_MS,
    ): Boolean {
        if (!shouldBlockCount(limitStatus)) return false
        if (!monitoringActive) return false
        if (!reelsDetected) return false
        if (dismissedDate == today) return false
        if (lastInstagramActivityAtMs <= 0L) return false
        val age = nowMs - lastInstagramActivityAtMs
        return age in 0..maxStalenessMs
    }

    /**
     * Deterministic math challenge for the exit button (same prompt per date).
     * Returns prompt text and the expected answer.
     */
    fun challengeFor(date: LocalDate): Challenge {
        val day = date.dayOfMonth
        val left = (day % 7) + 3
        val right = ((day * 3) % 5) + 2
        return Challenge(
            prompt = "$left + $right",
            answer = left + right,
        )
    }

    fun isChallengeCorrect(rawInput: String?, expectedAnswer: Int): Boolean {
        val parsed = rawInput?.trim()?.toIntOrNull() ?: return false
        return parsed == expectedAnswer
    }

    data class Challenge(
        val prompt: String,
        val answer: Int,
    )
}

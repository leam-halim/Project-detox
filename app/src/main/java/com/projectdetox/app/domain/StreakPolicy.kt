package com.projectdetox.app.domain

import com.projectdetox.app.domain.model.DailyTotal
import java.time.LocalDate

/**
 * Pure rules for the under-limit day streak.
 * Walks backward from [today] while the daily total stays below [dailyLimit].
 * The streak never extends before the first day that has tracked data.
 */
object StreakPolicy {

    /**
     * Returns the number of consecutive days ending at [today] where the daily
     * video total is strictly below [dailyLimit]. Days before the first day
     * with tracked usage are not counted (avoids infinite streaks from
     * zero-filled history). If [today] is already at/over the limit the
     * streak is 0.
     */
    fun underLimitStreak(
        dailyTotals: List<DailyTotal>,
        dailyLimit: Int,
        today: LocalDate,
    ): Int {
        if (dailyLimit <= 0 || dailyTotals.isEmpty()) return 0

        val countByDate = dailyTotals.associateBy { it.date }
        val firstTrackedDate = dailyTotals
            .filter { it.videoCount > 0 }
            .minOfOrNull { it.date }
            ?: return 0

        var streak = 0
        var cursor = today
        while (!cursor.isBefore(firstTrackedDate)) {
            val count = countByDate[cursor]?.videoCount ?: 0
            if (count >= dailyLimit) break
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }
}

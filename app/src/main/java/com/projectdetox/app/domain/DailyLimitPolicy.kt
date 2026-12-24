package com.projectdetox.app.domain

/**
 * Pure domain rules for the daily video limit.
 * Threshold uses integer math: near when total * 5 >= limit * 4 (80%).
 */
enum class LimitStatus {
    OK,
    NEAR_LIMIT,
    LIMIT_REACHED,
}

object DailyLimitPolicy {

    const val DEFAULT_DAILY_LIMIT = 100
    const val MIN_DAILY_LIMIT = 1
    const val MAX_DAILY_LIMIT = 1000

    /** Returns [LimitStatus] for [totalToday] against [dailyLimit]. Limit &lt;= 0 disables the check. */
    fun evaluate(totalToday: Int, dailyLimit: Int): LimitStatus {
        if (dailyLimit <= 0 || totalToday < 0) return LimitStatus.OK
        if (totalToday >= dailyLimit) return LimitStatus.LIMIT_REACHED
        // total >= 80% of limit  ⇔  total * 5 >= limit * 4
        if (totalToday * 5 >= dailyLimit * 4) return LimitStatus.NEAR_LIMIT
        return LimitStatus.OK
    }

    fun sanitize(rawLimit: Int): Int = rawLimit.coerceIn(MIN_DAILY_LIMIT, MAX_DAILY_LIMIT)
}

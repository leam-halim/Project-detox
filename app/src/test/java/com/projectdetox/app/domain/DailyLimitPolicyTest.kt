package com.projectdetox.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class DailyLimitPolicyTest {

    @Test
    fun defaultLimitIs100() {
        assertEquals(100, DailyLimitPolicy.DEFAULT_DAILY_LIMIT)
    }

    @Test
    fun belowThresholdIsOk() {
        assertEquals(LimitStatus.OK, DailyLimitPolicy.evaluate(totalToday = 0, dailyLimit = 100))
        assertEquals(LimitStatus.OK, DailyLimitPolicy.evaluate(totalToday = 79, dailyLimit = 100))
    }

    @Test
    fun atEightyPercentIsNearLimit() {
        assertEquals(
            LimitStatus.NEAR_LIMIT,
            DailyLimitPolicy.evaluate(totalToday = 80, dailyLimit = 100),
        )
        assertEquals(
            LimitStatus.NEAR_LIMIT,
            DailyLimitPolicy.evaluate(totalToday = 99, dailyLimit = 100),
        )
    }

    @Test
    fun atOrAboveLimitIsReached() {
        assertEquals(
            LimitStatus.LIMIT_REACHED,
            DailyLimitPolicy.evaluate(totalToday = 100, dailyLimit = 100),
        )
        assertEquals(
            LimitStatus.LIMIT_REACHED,
            DailyLimitPolicy.evaluate(totalToday = 150, dailyLimit = 100),
        )
    }

    @Test
    fun customLimitThresholds() {
        assertEquals(LimitStatus.OK, DailyLimitPolicy.evaluate(totalToday = 7, dailyLimit = 10))
        assertEquals(LimitStatus.NEAR_LIMIT, DailyLimitPolicy.evaluate(totalToday = 8, dailyLimit = 10))
        assertEquals(LimitStatus.LIMIT_REACHED, DailyLimitPolicy.evaluate(totalToday = 10, dailyLimit = 10))
    }

    @Test
    fun smallLimitNearThresholdUsesIntegerMath() {
        // limit=5 → near at 4 (4*5=20 >= 5*4=20)
        assertEquals(LimitStatus.OK, DailyLimitPolicy.evaluate(totalToday = 3, dailyLimit = 5))
        assertEquals(LimitStatus.NEAR_LIMIT, DailyLimitPolicy.evaluate(totalToday = 4, dailyLimit = 5))
        assertEquals(LimitStatus.LIMIT_REACHED, DailyLimitPolicy.evaluate(totalToday = 5, dailyLimit = 5))
    }

    @Test
    fun nonPositiveLimitDisablesCheck() {
        assertEquals(LimitStatus.OK, DailyLimitPolicy.evaluate(totalToday = 999, dailyLimit = 0))
        assertEquals(LimitStatus.OK, DailyLimitPolicy.evaluate(totalToday = 999, dailyLimit = -1))
    }

    @Test
    fun negativeTotalIsOk() {
        assertEquals(LimitStatus.OK, DailyLimitPolicy.evaluate(totalToday = -5, dailyLimit = 100))
    }

    @Test
    fun sanitizeClampsToRange() {
        assertEquals(1, DailyLimitPolicy.sanitize(0))
        assertEquals(1, DailyLimitPolicy.sanitize(-10))
        assertEquals(100, DailyLimitPolicy.sanitize(100))
        assertEquals(1000, DailyLimitPolicy.sanitize(5000))
        assertEquals(DailyLimitPolicy.MIN_DAILY_LIMIT, DailyLimitPolicy.sanitize(Int.MIN_VALUE))
        assertEquals(DailyLimitPolicy.MAX_DAILY_LIMIT, DailyLimitPolicy.sanitize(Int.MAX_VALUE))
    }
}

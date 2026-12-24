package com.projectdetox.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementPolicyTest {

    @Test
    fun semuaAchievementDikembalikan() {
        val result = AchievementPolicy.evaluate(underLimitStreak = 0, totalAllTime = 0)
        assertEquals(5, result.size)
        assertEquals(
            listOf(
                AchievementId.STREAK_3,
                AchievementId.STREAK_7,
                AchievementId.STREAK_30,
                AchievementId.TOTAL_100,
                AchievementId.TOTAL_1000,
            ),
            result.map { it.id },
        )
    }

    @Test
    fun achievementTerbukaSaatMencapaiTarget() {
        val result = AchievementPolicy.evaluate(underLimitStreak = 3, totalAllTime = 100)
        val byId = result.associateBy { it.id }

        assertTrue(byId.getValue(AchievementId.STREAK_3).unlocked)
        assertTrue(byId.getValue(AchievementId.TOTAL_100).unlocked)
        assertFalse(byId.getValue(AchievementId.STREAK_7).unlocked)
        assertFalse(byId.getValue(AchievementId.STREAK_30).unlocked)
        assertFalse(byId.getValue(AchievementId.TOTAL_1000).unlocked)
    }

    @Test
    fun progressDibatasiSampaiTarget() {
        val result = AchievementPolicy.evaluate(underLimitStreak = 50, totalAllTime = 2000)
        val byId = result.associateBy { it.id }

        assertEquals(3, byId.getValue(AchievementId.STREAK_3).progress)
        assertEquals(7, byId.getValue(AchievementId.STREAK_7).progress)
        assertEquals(30, byId.getValue(AchievementId.STREAK_30).progress)
        assertEquals(100, byId.getValue(AchievementId.TOTAL_100).progress)
        assertEquals(1000, byId.getValue(AchievementId.TOTAL_1000).progress)
    }

    @Test
    fun progressNegatifDijadikanNol() {
        val result = AchievementPolicy.evaluate(underLimitStreak = -5, totalAllTime = -1)
        assertTrue(result.all { it.progress == 0 })
        assertTrue(result.none { it.unlocked })
    }

    @Test
    fun semuaTerbukaSaatNilaiMaks() {
        val result = AchievementPolicy.evaluate(underLimitStreak = 30, totalAllTime = 1000)
        assertTrue(result.all { it.unlocked })
    }
}

package com.projectdetox.app.domain

import com.projectdetox.app.domain.model.DailyTotal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class StreakPolicyTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 24)
    private val limit = 10

    private fun totals(vararg pairs: Pair<LocalDate, Int>): List<DailyTotal> =
        pairs.map { (date, count) -> DailyTotal(date, count) }

    @Test
    fun tanpaDataStreakNol() {
        val streak = StreakPolicy.underLimitStreak(
            dailyTotals = emptyList(),
            dailyLimit = limit,
            today = today,
        )
        assertEquals(0, streak)
    }

    @Test
    fun limitNolStreakNol() {
        val streak = StreakPolicy.underLimitStreak(
            dailyTotals = totals(today to 0),
            dailyLimit = 0,
            today = today,
        )
        assertEquals(0, streak)
    }

    @Test
    fun hariIniSudahSampaiBatasStreakNol() {
        val streak = StreakPolicy.underLimitStreak(
            dailyTotals = totals(
                today.minusDays(2) to 3,
                today.minusDays(1) to 4,
                today to 10,
            ),
            dailyLimit = limit,
            today = today,
        )
        assertEquals(0, streak)
    }

    @Test
    fun hariIniMelebihiBatasStreakNol() {
        val streak = StreakPolicy.underLimitStreak(
            dailyTotals = totals(
                today.minusDays(1) to 4,
                today to 15,
            ),
            dailyLimit = limit,
            today = today,
        )
        assertEquals(0, streak)
    }

    @Test
    fun hanyaHariIniDiBawahBatasStreakSatu() {
        val streak = StreakPolicy.underLimitStreak(
            dailyTotals = totals(today to 5),
            dailyLimit = limit,
            today = today,
        )
        assertEquals(1, streak)
    }

    @Test
    fun streakBerhitungMundurSampaiHariPertamaData() {
        val streak = StreakPolicy.underLimitStreak(
            dailyTotals = totals(
                today.minusDays(4) to 2,
                today.minusDays(3) to 3,
                today.minusDays(2) to 4,
                today.minusDays(1) to 5,
                today to 6,
            ),
            dailyLimit = limit,
            today = today,
        )
        assertEquals(5, streak)
    }

    @Test
    fun streakPutusSaatHariDiAtasBatas() {
        val streak = StreakPolicy.underLimitStreak(
            dailyTotals = totals(
                today.minusDays(4) to 2,
                today.minusDays(3) to 12,
                today.minusDays(2) to 4,
                today.minusDays(1) to 5,
                today to 6,
            ),
            dailyLimit = limit,
            today = today,
        )
        assertEquals(3, streak)
    }

    @Test
    fun hariTanpaDataDiTengahStreakDianggapDiBawahBatas() {
        // No row for yesterday → zero-filled count 0 < limit, continues.
        val streak = StreakPolicy.underLimitStreak(
            dailyTotals = totals(
                today.minusDays(3) to 2,
                today.minusDays(1) to 4,
                today to 5,
            ),
            dailyLimit = limit,
            today = today,
        )
        assertEquals(4, streak)
    }

    @Test
    fun streakTidakMelewatiHariPertamaData() {
        // Zero-filled days before first tracked day must not extend the streak.
        val streak = StreakPolicy.underLimitStreak(
            dailyTotals = totals(
                today.minusDays(2) to 0,
                today.minusDays(1) to 3,
                today to 4,
            ),
            dailyLimit = limit,
            today = today,
        )
        assertEquals(2, streak)
    }

    @Test
    fun hariPertamaDataDihitungJikaDiBawahBatas() {
        val streak = StreakPolicy.underLimitStreak(
            dailyTotals = totals(
                today.minusDays(1) to 1,
                today to 2,
            ),
            dailyLimit = limit,
            today = today,
        )
        assertEquals(2, streak)
    }

    @Test
    fun hariPertamaDataTidakDihitungJikaDiAtasBatas() {
        val streak = StreakPolicy.underLimitStreak(
            dailyTotals = totals(
                today.minusDays(1) to 20,
                today to 2,
            ),
            dailyLimit = limit,
            today = today,
        )
        assertEquals(1, streak)
    }
}

package com.projectdetox.app.domain

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TodayFlowTest {

    private class MutableClock(
        var instant: Instant,
        private val zone: ZoneId = ZoneId.of("Asia/Jakarta"),
    ) : Clock() {
        override fun getZone(): ZoneId = zone
        override fun withZone(zone: ZoneId): Clock = this
        override fun instant(): Instant = instant
    }

    @Test
    fun emitsTodayImmediately() = runTest {
        val day = LocalDate.of(2026, 12, 1)
        val clock = MutableClock(
            day.atStartOfDay(clockZone()).toInstant(),
        )

        val emissions = mutableListOf<LocalDate>()
        val job = launch {
            todayFlow(clock = clock, checkIntervalMs = 1_000L).collect { emissions.add(it) }
        }
        runCurrent()

        assertEquals(listOf(day), emissions)
        job.cancel()
    }

    @Test
    fun emitsNewDateAfterMidnightRollover() = runTest {
        val dayOne = LocalDate.of(2026, 12, 1)
        val dayTwo = dayOne.plusDays(1)
        val clock = MutableClock(dayOne.atStartOfDay(clockZone()).toInstant())

        val emissions = mutableListOf<LocalDate>()
        val job = launch {
            todayFlow(clock = clock, checkIntervalMs = 1_000L).collect { emissions.add(it) }
        }
        runCurrent()
        assertEquals(listOf(dayOne), emissions)

        // Cross midnight on the fake clock, then let the ticker fire.
        clock.instant = dayTwo.atStartOfDay(clockZone()).toInstant()
        advanceTimeBy(1_000L)
        runCurrent()

        assertTrue(emissions.contains(dayTwo))
        assertEquals(dayTwo, emissions.last())
        job.cancel()
    }

    @Test
    fun sameDayRecheckDoesNotChangeDate() = runTest {
        val day = LocalDate.of(2026, 12, 1)
        val clock = MutableClock(day.atStartOfDay(clockZone()).toInstant())

        val emissions = mutableListOf<LocalDate>()
        val job = launch {
            todayFlow(clock = clock, checkIntervalMs = 1_000L).collect { emissions.add(it) }
        }
        runCurrent()
        advanceTimeBy(1_000L)
        runCurrent()
        advanceTimeBy(1_000L)
        runCurrent()

        assertTrue(emissions.all { it == day })
        assertTrue(emissions.size >= 3)
        job.cancel()
    }

    private fun clockZone(): ZoneId = ZoneId.of("Asia/Jakarta")
}

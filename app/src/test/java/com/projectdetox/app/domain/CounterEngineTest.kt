package com.projectdetox.app.domain

import com.projectdetox.app.domain.model.DailyUsage
import com.projectdetox.app.domain.model.VideoCountEvent
import com.projectdetox.app.domain.repository.DailyUsageRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CounterEngineTest {

    private open class FakeDailyUsageRepository : DailyUsageRepository {
        val increments = mutableListOf<Pair<LocalDate, String>>()

        override fun observeUsageForDate(date: LocalDate): Flow<List<DailyUsage>> = flowOf(emptyList())
        override fun observeUsageForRange(
            startDate: LocalDate,
            endDate: LocalDate,
        ): Flow<List<DailyUsage>> = flowOf(emptyList())
        override fun observeTotalForDate(date: LocalDate): Flow<Int> = flowOf(0)
        override fun observeAllTimeTotal(): Flow<Int> = flowOf(0)
        override suspend fun getUsageForDate(date: LocalDate): List<DailyUsage> = emptyList()

        override suspend fun incrementVideoCount(date: LocalDate, packageName: String) {
            increments.add(date to packageName)
        }
    }

    private val instagram = "com.instagram.android"
    private val fixedDate = LocalDate.of(2026, 11, 30)
    private val fixedTimestamp = fixedDate.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun event(
        id: String = "event-$idCounter",
        packageName: String = instagram,
        timestampMs: Long = fixedTimestamp,
    ): VideoCountEvent {
        idCounter += 1
        return VideoCountEvent(id = id, packageName = packageName, timestampMs = timestampMs)
    }

    private var idCounter = 0

    @Test
    fun videoPertamaMenambahHitungan() = runBlocking {
        val repository = FakeDailyUsageRepository()
        val engine = CounterEngine(repository, isMonitoringActive = { true })

        assertTrue(engine.onVideoCounted(event()))

        assertEquals(1, repository.increments.size)
    }

    @Test
    fun videoBerikutnyaMenambahHitungan() = runBlocking {
        val repository = FakeDailyUsageRepository()
        val engine = CounterEngine(repository, isMonitoringActive = { true })

        engine.onVideoCounted(event())
        assertTrue(engine.onVideoCounted(event()))

        assertEquals(2, repository.increments.size)
    }

    @Test
    fun eventDuplikatTidakMenambahHitungan() = runBlocking {
        val repository = FakeDailyUsageRepository()
        val engine = CounterEngine(repository, isMonitoringActive = { true })
        val duplicate = event(id = "same-event")

        assertTrue(engine.onVideoCounted(duplicate))
        assertFalse(engine.onVideoCounted(duplicate))

        assertEquals(1, repository.increments.size)
    }

    @Test
    fun monitoringPausedTidakMenambahHitungan() = runBlocking {
        val repository = FakeDailyUsageRepository()
        val engine = CounterEngine(repository, isMonitoringActive = { false })

        assertFalse(engine.onVideoCounted(event()))

        assertEquals(0, repository.increments.size)
    }

    @Test
    fun monitoringDisabledTidakMenambahHitungan() = runBlocking {
        val repository = FakeDailyUsageRepository()
        val engine = CounterEngine(repository, isMonitoringActive = { false })

        assertFalse(engine.onVideoCounted(event()))

        assertEquals(0, repository.increments.size)
    }

    @Test
    fun tanggalBerbedaPunyaCatatanTerpisah() = runBlocking {
        val repository = FakeDailyUsageRepository()
        val engine = CounterEngine(repository, isMonitoringActive = { true })
        val dayOne = fixedDate.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        val dayTwo = fixedDate.plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()

        engine.onVideoCounted(event(timestampMs = dayOne))
        engine.onVideoCounted(event(timestampMs = dayTwo))

        assertEquals(
            listOf(fixedDate, fixedDate.plusDays(1)),
            repository.increments.map { it.first },
        )
    }

    @Test
    fun packageBerbedaHitunganTerpisah() = runBlocking {
        val repository = FakeDailyUsageRepository()
        val engine = CounterEngine(repository, isMonitoringActive = { true })

        engine.onVideoCounted(event(packageName = instagram))
        engine.onVideoCounted(event(packageName = "com.example.other"))

        assertEquals(
            listOf(instagram, "com.example.other"),
            repository.increments.map { it.second },
        )
    }

    @Test
    fun duaEventBerurutanTidakKehilanganUpdate() = runBlocking {
        val repository = FakeDailyUsageRepository()
        val engine = CounterEngine(repository, isMonitoringActive = { true })

        engine.onVideoCounted(event(id = "seq-1"))
        engine.onVideoCounted(event(id = "seq-2"))

        assertEquals(2, repository.increments.size)
    }

    @Test
    fun persistFailureRethrowsSoServiceCanCatch() = runBlocking {
        val repository = object : FakeDailyUsageRepository() {
            override suspend fun incrementVideoCount(date: LocalDate, packageName: String) {
                throw RuntimeException("db unavailable")
            }
        }
        val engine = CounterEngine(repository, isMonitoringActive = { true })

        try {
            engine.onVideoCounted(event(id = "fail-1"))
            org.junit.Assert.fail("expected rethrow")
        } catch (error: RuntimeException) {
            assertEquals("db unavailable", error.message)
        }
    }

    @Test
    fun failedEventCanBeRetriedAfterPersistError() = runBlocking {
        var shouldFail = true
        val repository = object : FakeDailyUsageRepository() {
            override suspend fun incrementVideoCount(date: LocalDate, packageName: String) {
                if (shouldFail) throw RuntimeException("db unavailable")
                super.incrementVideoCount(date, packageName)
            }
        }
        val engine = CounterEngine(repository, isMonitoringActive = { true })

        try {
            engine.onVideoCounted(event(id = "retry-1"))
            org.junit.Assert.fail("expected rethrow")
        } catch (expected: RuntimeException) {
            // id removed from dedupe set
        }

        shouldFail = false
        assertTrue(engine.onVideoCounted(event(id = "retry-1")))
        assertEquals(1, repository.increments.size)
    }

    @Test
    fun limitBlockedTidakMenambahHitungan() = runBlocking {
        val repository = FakeDailyUsageRepository()
        val engine = CounterEngine(
            repository,
            isMonitoringActive = { true },
            isLimitBlocked = { true },
        )

        assertFalse(engine.onVideoCounted(event(id = "blocked-1")))
        assertEquals(0, repository.increments.size)
    }

    @Test
    fun limitUnblockedKembaliMenghitung() = runBlocking {
        val repository = FakeDailyUsageRepository()
        var blocked = true
        val engine = CounterEngine(
            repository,
            isMonitoringActive = { true },
            isLimitBlocked = { blocked },
        )

        assertFalse(engine.onVideoCounted(event(id = "gate-1")))
        blocked = false
        assertTrue(engine.onVideoCounted(event(id = "gate-1")))
        assertEquals(1, repository.increments.size)
    }

    @Test
    fun blockedEventTidakMasukDedupeSet() = runBlocking {
        val repository = FakeDailyUsageRepository()
        var blocked = true
        val engine = CounterEngine(
            repository,
            isMonitoringActive = { true },
            isLimitBlocked = { blocked },
        )

        assertFalse(engine.onVideoCounted(event(id = "dedupe-gate")))
        blocked = false
        assertTrue(engine.onVideoCounted(event(id = "dedupe-gate")))
        assertEquals(1, repository.increments.size)
    }

    @Test
    fun dedupeSetDibatasiAgarTidakTumbuhTanpaBatas() = runBlocking {
        val repository = FakeDailyUsageRepository()
        val engine = CounterEngine(
            repository,
            isMonitoringActive = { true },
            maxProcessedIds = 3,
        )

        assertTrue(engine.onVideoCounted(event(id = "cap-1")))
        assertTrue(engine.onVideoCounted(event(id = "cap-2")))
        assertTrue(engine.onVideoCounted(event(id = "cap-3")))
        // Fourth id evicts the oldest (cap-1) from the set.
        assertTrue(engine.onVideoCounted(event(id = "cap-4")))
        // cap-1 is no longer in the set, so it can be counted again (not a duplicate).
        assertTrue(engine.onVideoCounted(event(id = "cap-1")))
        assertEquals(5, repository.increments.size)
    }
}

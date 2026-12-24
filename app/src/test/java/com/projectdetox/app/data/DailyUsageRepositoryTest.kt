package com.projectdetox.app.data

import androidx.room.Room
import com.projectdetox.app.data.local.DetoxDatabase
import com.projectdetox.app.data.repository.DailyUsageRepositoryImpl
import com.projectdetox.app.domain.CounterEngine
import com.projectdetox.app.domain.model.VideoCountEvent
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DailyUsageRepositoryTest {

    private lateinit var database: DetoxDatabase
    private lateinit var repository: DailyUsageRepositoryImpl

    private val instagram = "com.instagram.android"
    private val dayOne = LocalDate.of(2026, 11, 30)
    private val dayTwo = dayOne.plusDays(1)
    private val zone = ZoneId.systemDefault()

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            DetoxDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = DailyUsageRepositoryImpl(database.dailyUsageDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun timestampFor(date: LocalDate): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun dataTersimpanDiDatabase() = runBlocking {
        repository.incrementVideoCount(dayOne, instagram)

        val usage = repository.getUsageForDate(dayOne)

        assertEquals(1, usage.size)
        assertEquals(instagram, usage[0].packageName)
        assertEquals(1, usage[0].videoCount)
        assertEquals(dayOne, usage[0].date)
    }

    @Test
    fun dataTetapTersediaSetelahRepositoryDibuatUlang() = runBlocking {
        repository.incrementVideoCount(dayOne, instagram)
        repository.incrementVideoCount(dayOne, instagram)

        val recreated = DailyUsageRepositoryImpl(database.dailyUsageDao())
        val usage = recreated.getUsageForDate(dayOne)

        assertEquals(1, usage.size)
        assertEquals(2, usage[0].videoCount)
    }

    @Test
    fun tanggalBerbedaPunyaCatatanTerpisah() = runBlocking {
        repository.incrementVideoCount(dayOne, instagram)
        repository.incrementVideoCount(dayTwo, instagram)

        assertEquals(1, repository.getUsageForDate(dayOne)[0].videoCount)
        assertEquals(1, repository.getUsageForDate(dayTwo)[0].videoCount)
    }

    @Test
    fun packageBerbedaHitunganTerpisah() = runBlocking {
        val other = "com.example.other"
        repository.incrementVideoCount(dayOne, instagram)
        repository.incrementVideoCount(dayOne, other)

        val usage = repository.getUsageForDate(dayOne)
        assertEquals(2, usage.size)
        assertEquals(1, usage.first { it.packageName == instagram }.videoCount)
        assertEquals(1, usage.first { it.packageName == other }.videoCount)
    }

    @Test
    fun observeUsageForRangeHanyaMengembalikanTanggalDalamRentang() = runBlocking {
        val dayThree = dayTwo.plusDays(1)
        val dayBefore = dayOne.minusDays(1)
        repository.incrementVideoCount(dayBefore, instagram)
        repository.incrementVideoCount(dayOne, instagram)
        repository.incrementVideoCount(dayTwo, instagram)
        repository.incrementVideoCount(dayThree, instagram)

        val ranged = repository.observeUsageForRange(dayOne, dayTwo).first()

        assertEquals(2, ranged.size)
        assertTrue(ranged.all { it.date == dayOne || it.date == dayTwo })
        assertEquals(1, ranged.first { it.date == dayOne }.videoCount)
        assertEquals(1, ranged.first { it.date == dayTwo }.videoCount)
    }

    @Test
    fun observeUsageForRangeRentangSatuHari() = runBlocking {
        repository.incrementVideoCount(dayOne, instagram)
        repository.incrementVideoCount(dayTwo, instagram)

        val ranged = repository.observeUsageForRange(dayOne, dayOne).first()

        assertEquals(1, ranged.size)
        assertEquals(dayOne, ranged[0].date)
    }

    @Test
    fun observeUsageForRangeKosongJikaTidakAdaData() = runBlocking {
        repository.incrementVideoCount(dayOne, instagram)

        val ranged = repository.observeUsageForRange(dayTwo, dayTwo).first()

        assertTrue(ranged.isEmpty())
    }

    @Test
    fun observeAllTimeTotalMenjumlahSemuaTanggal() = runBlocking {
        repository.incrementVideoCount(dayOne, instagram)
        repository.incrementVideoCount(dayOne, instagram)
        repository.incrementVideoCount(dayTwo, instagram)

        val total = repository.observeAllTimeTotal().first()

        assertEquals(3, total)
    }

    @Test
    fun observeAllTimeTotalNolKetikaKosong() = runBlocking {
        val total = repository.observeAllTimeTotal().first()

        assertEquals(0, total)
    }

    @Test
    fun duaEventBerurutanTidakKehilanganUpdate() = runBlocking {
        val counter = CounterEngine(repository, isMonitoringActive = { true })
        val timestamp = timestampFor(dayOne)

        counter.onVideoCounted(VideoCountEvent("seq-1", instagram, timestamp))
        counter.onVideoCounted(VideoCountEvent("seq-2", instagram, timestamp))

        val usage = repository.getUsageForDate(dayOne)
        assertEquals(1, usage.size)
        assertEquals(2, usage[0].videoCount)
    }

    @Test
    fun dataDashboardDiperbaruiSetelahCounterBertambah() = runBlocking {
        val counter = CounterEngine(repository, isMonitoringActive = { true })
        val timestamp = timestampFor(dayOne)
        val totals = mutableListOf<Int>()

        val collector = launch {
            repository.observeTotalForDate(dayOne).collect { totals.add(it) }
        }
        withTimeout(5_000) { while (totals.isEmpty()) delay(10) }

        counter.onVideoCounted(VideoCountEvent("flow-1", instagram, timestamp))
        withTimeout(5_000) { while (totals.lastOrNull() != 1) delay(10) }

        counter.onVideoCounted(VideoCountEvent("flow-2", instagram, timestamp))
        withTimeout(5_000) { while (totals.lastOrNull() != 2) delay(10) }

        collector.cancel()
        assertTrue(totals.last() == 2)
    }
}

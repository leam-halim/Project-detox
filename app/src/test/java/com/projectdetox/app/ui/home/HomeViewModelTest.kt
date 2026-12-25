package com.projectdetox.app.ui.home

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import com.projectdetox.app.data.DailyLimitStore
import com.projectdetox.app.data.DataStoreDailyLimitStore
import com.projectdetox.app.data.local.DetoxDatabase
import com.projectdetox.app.data.repository.DailyUsageRepositoryImpl
import com.projectdetox.app.data.repository.OverrideRequestRepositoryImpl
import com.projectdetox.app.domain.CounterEngine
import com.projectdetox.app.domain.DailyLimitPolicy
import com.projectdetox.app.domain.LimitStatus
import com.projectdetox.app.domain.model.OverrideUrgency
import com.projectdetox.app.domain.model.VideoCountEvent
import com.projectdetox.app.service.InstagramReelsDetector
import com.projectdetox.app.service.LimitBlockHolder
import com.projectdetox.app.service.MonitoringStateHolder
import com.projectdetox.app.domain.model.MonitoringState
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private lateinit var database: DetoxDatabase
    private lateinit var repository: DailyUsageRepositoryImpl
    private lateinit var overrideRepository: OverrideRequestRepositoryImpl
    private lateinit var limitStore: DailyLimitStore

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        MonitoringStateHolder.resetForTests()
        LimitBlockHolder.resetForTests()
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            DetoxDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = DailyUsageRepositoryImpl(database.dailyUsageDao())
        overrideRepository = OverrideRequestRepositoryImpl(database.overrideRequestDao())
        val file = File(
            RuntimeEnvironment.getApplication().filesDir,
            "vm_limit_${System.nanoTime()}.preferences_pb",
        )
        val dataStore = PreferenceDataStoreFactory.create(produceFile = { file })
        limitStore = DataStoreDailyLimitStore(dataStore)
    }

    @After
    fun tearDown() {
        database.close()
        MonitoringStateHolder.resetForTests()
        LimitBlockHolder.resetForTests()
        Dispatchers.resetMain()
    }

    @Test
    fun dataDashboardDiperbaruiSetelahCounterBertambah() = runBlocking {
        val viewModel = HomeViewModel(
            RuntimeEnvironment.getApplication(),
            repository,
            limitStore,
            overrideRepository,
        )

        withTimeout(5_000) {
            viewModel.uiState.first { !it.usageLoading }
        }
        assertEquals(0, viewModel.uiState.value.totalVideosToday)

        val counter = CounterEngine(repository, isMonitoringActive = { true })
        val timestamp = System.currentTimeMillis()

        counter.onVideoCounted(
            VideoCountEvent("vm-1", InstagramReelsDetector.INSTAGRAM_PACKAGE, timestamp),
        )

        val updated = withTimeout(5_000) {
            viewModel.uiState.first { it.totalVideosToday == 1 }
        }
        assertEquals(1, updated.instagramVideosToday)
        assertEquals(1, updated.dailyUsage.sumOf { it.videoCount })
    }

    @Test
    fun dashboardHistoryDanSummaryDiperbaruiSetelahCounterBertambah() = runBlocking {
        val viewModel = HomeViewModel(
            RuntimeEnvironment.getApplication(),
            repository,
            limitStore,
            overrideRepository,
        )

        withTimeout(5_000) {
            viewModel.uiState.first { !it.usageLoading }
        }
        val initial = viewModel.uiState.value
        assertEquals(7, initial.historyDays.size)
        assertEquals(0, initial.weekSummary.total)
        assertEquals(0, initial.monthSummary.total)
        assertTrue(initial.todayBreakdown.isEmpty())

        val counter = CounterEngine(repository, isMonitoringActive = { true })
        val timestamp = System.currentTimeMillis()
        counter.onVideoCounted(
            VideoCountEvent("stats-1", InstagramReelsDetector.INSTAGRAM_PACKAGE, timestamp),
        )
        counter.onVideoCounted(
            VideoCountEvent("stats-2", InstagramReelsDetector.INSTAGRAM_PACKAGE, timestamp),
        )

        val updated = withTimeout(5_000) {
            viewModel.uiState.first {
                it.weekSummary.total == 2 &&
                    it.monthSummary.total == 2 &&
                    it.todayBreakdown.sumOf { row -> row.videoCount } == 2 &&
                    it.historyDays.last().videoCount == 2
            }
        }

        assertEquals(2, updated.monthSummary.total)
        assertEquals(2, updated.todayBreakdown.sumOf { it.videoCount })
        assertEquals(
            InstagramReelsDetector.INSTAGRAM_PACKAGE,
            updated.todayBreakdown.first().packageName,
        )
        assertEquals(2, updated.historyDays.last().videoCount)
        assertEquals(7, updated.historyDays.size)
        assertTrue(updated.weekSummary.average > 0.0)
        assertTrue(updated.monthSummary.average > 0.0)
    }

    @Test
    fun defaultLimitDanStatusOkDiUiState() = runBlocking {
        val viewModel = HomeViewModel(
            RuntimeEnvironment.getApplication(),
            repository,
            limitStore,
            overrideRepository,
        )

        val state = withTimeout(5_000) {
            viewModel.uiState.first { !it.usageLoading }
        }
        assertEquals(DailyLimitPolicy.DEFAULT_DAILY_LIMIT, state.dailyLimit)
        assertEquals(LimitStatus.OK, state.limitStatus)
    }

    @Test
    fun setDailyLimitMengubahUiStateDanStatus() = runBlocking {
        val viewModel = HomeViewModel(
            RuntimeEnvironment.getApplication(),
            repository,
            limitStore,
            overrideRepository,
        )
        withTimeout(5_000) {
            viewModel.uiState.first { !it.usageLoading }
        }

        // Limit 1 with 0 videos → still OK; after 1 count → REACHED
        viewModel.setDailyLimit(1)
        val withLimit = withTimeout(5_000) {
            viewModel.uiState.first { it.dailyLimit == 1 }
        }
        assertEquals(LimitStatus.OK, withLimit.limitStatus)

        val counter = CounterEngine(repository, isMonitoringActive = { true })
        counter.onVideoCounted(
            VideoCountEvent(
                "limit-1",
                InstagramReelsDetector.INSTAGRAM_PACKAGE,
                System.currentTimeMillis(),
            ),
        )

        val reached = withTimeout(5_000) {
            viewModel.uiState.first {
                it.totalVideosToday == 1 && it.dailyLimit == 1
            }
        }
        assertEquals(LimitStatus.LIMIT_REACHED, reached.limitStatus)
    }

    @Test
    fun setDailyLimitOutOfRangeDipaksaSanitize() = runBlocking {
        val viewModel = HomeViewModel(
            RuntimeEnvironment.getApplication(),
            repository,
            limitStore,
            overrideRepository,
        )
        withTimeout(5_000) {
            viewModel.uiState.first { !it.usageLoading }
        }

        viewModel.setDailyLimit(0)
        val sanitized = withTimeout(5_000) {
            viewModel.uiState.first { it.dailyLimit != DailyLimitPolicy.DEFAULT_DAILY_LIMIT }
        }
        assertEquals(DailyLimitPolicy.MIN_DAILY_LIMIT, sanitized.dailyLimit)
    }

    @Test
    fun pauseMonitoringDariUiMengubahStateHolderKePaused() = runBlocking {
        MonitoringStateHolder.setServiceConnected(connected = true)
        assertEquals(MonitoringState.ACTIVE, MonitoringStateHolder.state.value)

        val viewModel = HomeViewModel(
            RuntimeEnvironment.getApplication(),
            repository,
            limitStore,
            overrideRepository,
        )

        viewModel.pauseMonitoring()

        assertEquals(MonitoringState.PAUSED, viewModel.monitoringState.value)
        assertEquals(MonitoringState.PAUSED, MonitoringStateHolder.state.value)
    }

    @Test
    fun resumeMonitoringDariUiMengubahStateHolderKeActive() = runBlocking {
        MonitoringStateHolder.setServiceConnected(connected = true)
        MonitoringStateHolder.pause()
        assertEquals(MonitoringState.PAUSED, MonitoringStateHolder.state.value)

        val viewModel = HomeViewModel(
            RuntimeEnvironment.getApplication(),
            repository,
            limitStore,
            overrideRepository,
        )

        viewModel.resumeMonitoring()

        assertEquals(MonitoringState.ACTIVE, viewModel.monitoringState.value)
        assertEquals(MonitoringState.ACTIVE, MonitoringStateHolder.state.value)
    }

    @Test
    fun pauseLaluServiceReconnectTetapPaused() = runBlocking {
        MonitoringStateHolder.setServiceConnected(connected = true)
        val viewModel = HomeViewModel(
            RuntimeEnvironment.getApplication(),
            repository,
            limitStore,
            overrideRepository,
        )

        viewModel.pauseMonitoring()
        // Simulasi OEM rebind service
        MonitoringStateHolder.setServiceConnected(connected = false)
        MonitoringStateHolder.setServiceConnected(connected = true)

        assertEquals(MonitoringState.PAUSED, viewModel.monitoringState.value)
    }

    @Test
    fun submitOverrideMembukaHitunganDanTercatatDiRiwayat() = runBlocking {
        LimitBlockHolder.updateLimitStatus(LimitStatus.LIMIT_REACHED)
        val viewModel = HomeViewModel(
            RuntimeEnvironment.getApplication(),
            repository,
            limitStore,
            overrideRepository,
        )
        assertTrue(LimitBlockHolder.shouldBlockCount())

        viewModel.submitOverride(OverrideUrgency.MEDIUM, "  Perlu cek reels kerja  ")

        withTimeout(5_000) {
            viewModel.overrideHistory.first { it.isNotEmpty() }
        }
        val saved = viewModel.overrideHistory.value.first()
        assertEquals("Perlu cek reels kerja", saved.reason)
        assertEquals(OverrideUrgency.MEDIUM, saved.urgency)
        assertEquals(LocalDate.now(), saved.date)

        withTimeout(5_000) {
            LimitBlockHolder.overrideDate.first { it != null }
        }
        assertFalse(LimitBlockHolder.shouldBlockCount())
    }
}

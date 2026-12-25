package com.projectdetox.app.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.projectdetox.app.data.DataContainer
import com.projectdetox.app.data.DailyLimitStore
import com.projectdetox.app.domain.AchievementPolicy
import com.projectdetox.app.domain.DashboardSummary
import com.projectdetox.app.domain.DailyLimitPolicy
import com.projectdetox.app.domain.StreakPolicy
import com.projectdetox.app.domain.model.DailyUsage
import com.projectdetox.app.domain.model.MonitoringState
import com.projectdetox.app.domain.model.MonitoringStatus
import com.projectdetox.app.domain.model.OverrideRequest
import com.projectdetox.app.domain.model.OverrideUrgency
import com.projectdetox.app.domain.model.VideoDetectionState
import com.projectdetox.app.domain.repository.DailyUsageRepository
import com.projectdetox.app.domain.repository.OverrideRequestRepository
import com.projectdetox.app.domain.todayFlow
import com.projectdetox.app.service.InstagramReelsDetector
import com.projectdetox.app.service.LimitBlockHolder
import com.projectdetox.app.service.MonitoringStateHolder
import com.projectdetox.app.service.MonitoringStatusHolder
import com.projectdetox.app.service.VideoDetectionStateHolder
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel internal constructor(
    application: Application,
    private val repository: DailyUsageRepository,
    private val dailyLimitStore: DailyLimitStore,
    private val overrideRequestRepository: OverrideRequestRepository,
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application,
        DataContainer.repository(application),
        DataContainer.dailyLimitStore(application),
        DataContainer.overrideRequestRepository(application),
    )

    private val _uiState = MutableStateFlow(HomeUiState())

    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    val monitoringStatus: StateFlow<MonitoringStatus> = MonitoringStatusHolder.status

    val monitoringState: StateFlow<MonitoringState> = MonitoringStateHolder.state

    val videoDetectionState: StateFlow<VideoDetectionState> = VideoDetectionStateHolder.state

    val overrideHistory: StateFlow<List<OverrideRequest>> =
        overrideRequestRepository.observeHistory()
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            todayFlow()
                .flatMapLatest { today ->
                    val weekStart = today.minusDays(HISTORY_DAYS - 1L)
                    val monthStart = today.withDayOfMonth(1)
                    val streakStart = today.minusDays(STREAK_WINDOW_DAYS - 1L)
                    val historyDates = (HISTORY_DAYS - 1 downTo 0).map {
                        today.minusDays(it.toLong())
                    }
                    val streakDates = (STREAK_WINDOW_DAYS - 1 downTo 0).map {
                        today.minusDays(it.toLong())
                    }

                    combine(
                        combine(
                            repository.observeUsageForDate(today),
                            repository.observeUsageForRange(weekStart, today),
                            repository.observeUsageForRange(monthStart, today),
                            repository.observeUsageForRange(streakStart, today),
                            repository.observeAllTimeTotal(),
                        ) { todayUsage, weekUsage, monthUsage, streakUsage, allTimeTotal ->
                            UsageSnapshot(
                                todayUsage = todayUsage,
                                weekUsage = weekUsage,
                                monthUsage = monthUsage,
                                streakUsage = streakUsage,
                                allTimeTotal = allTimeTotal,
                            )
                        },
                        dailyLimitStore.dailyLimit,
                        LimitBlockHolder.overrideDate,
                    ) { snapshot, dailyLimit, overrideDate ->
                        val todayUsage = snapshot.todayUsage
                        val totalToday = todayUsage.sumOf { it.videoCount }
                        val streakTotals = DashboardSummary.dailyTotals(
                            snapshot.streakUsage,
                            streakDates,
                        )
                        val underLimitStreak = StreakPolicy.underLimitStreak(
                            dailyTotals = streakTotals,
                            dailyLimit = dailyLimit,
                            today = today,
                        )
                        HomeUiState(
                            totalVideosToday = totalToday,
                            instagramVideosToday = todayUsage
                                .filter {
                                    it.packageName == InstagramReelsDetector.INSTAGRAM_PACKAGE
                                }
                                .sumOf { it.videoCount },
                            dailyUsage = todayUsage,
                            usageLoading = false,
                            todayBreakdown = DashboardSummary.appBreakdown(todayUsage),
                            historyDays = DashboardSummary.dailyTotals(
                                snapshot.weekUsage,
                                historyDates,
                            ),
                            weekSummary = DashboardSummary.periodSummary(
                                usage = snapshot.weekUsage,
                                startInclusive = weekStart,
                                endInclusive = today,
                                dayCount = HISTORY_DAYS,
                            ),
                            monthSummary = DashboardSummary.periodSummary(
                                usage = snapshot.monthUsage,
                                startInclusive = monthStart,
                                endInclusive = today,
                                dayCount = today.dayOfMonth,
                            ),
                            dailyLimit = dailyLimit,
                            limitStatus = DailyLimitPolicy.evaluate(totalToday, dailyLimit),
                            overrideActiveToday = overrideDate == today,
                            underLimitStreak = underLimitStreak,
                            totalAllTime = snapshot.allTimeTotal,
                            achievements = AchievementPolicy.evaluate(
                                underLimitStreak = underLimitStreak,
                                totalAllTime = snapshot.allTimeTotal,
                            ),
                        )
                    }
                }.collect { newState ->
                    _uiState.value = newState
                }
        }
    }

    fun pauseMonitoring() {
        MonitoringStateHolder.pause()
    }

    fun resumeMonitoring() {
        MonitoringStateHolder.resume()
    }

    fun setDailyLimit(rawLimit: Int) {
        viewModelScope.launch {
            dailyLimitStore.setDailyLimit(rawLimit)
        }
    }

    /** Persist the reason and unblock counting for the rest of today. */
    fun submitOverride(urgency: OverrideUrgency, reason: String) {
        viewModelScope.launch {
            val today = LocalDate.now()
            overrideRequestRepository.submit(date = today, urgency = urgency, reason = reason)
            LimitBlockHolder.grantOverride(today)
        }
    }

    private companion object {
        const val HISTORY_DAYS = 7
        const val STREAK_WINDOW_DAYS = 90
    }

    private data class UsageSnapshot(
        val todayUsage: List<DailyUsage>,
        val weekUsage: List<DailyUsage>,
        val monthUsage: List<DailyUsage>,
        val streakUsage: List<DailyUsage>,
        val allTimeTotal: Int,
    )
}

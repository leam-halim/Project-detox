package com.projectdetox.app.ui.home

import com.projectdetox.app.domain.Achievement
import com.projectdetox.app.domain.DailyLimitPolicy
import com.projectdetox.app.domain.LimitStatus
import com.projectdetox.app.domain.model.AppUsage
import com.projectdetox.app.domain.model.DailyTotal
import com.projectdetox.app.domain.model.DailyUsage
import com.projectdetox.app.domain.model.PeriodSummary

data class MonitoredApp(
    val name: String,
    val isActive: Boolean,
)

data class HomeUiState(
    val monitoredApps: List<MonitoredApp> = listOf(
        MonitoredApp("Instagram (Reels)", isActive = true),
        MonitoredApp("YouTube (Shorts)", isActive = true),
        MonitoredApp("Facebook (Reels)", isActive = true),
        MonitoredApp("TikTok (video pendek)", isActive = true),
    ),
    val totalVideosToday: Int = 0,
    val instagramVideosToday: Int = 0,
    val dailyUsage: List<DailyUsage> = emptyList(),
    val usageLoading: Boolean = true,
    val todayBreakdown: List<AppUsage> = emptyList(),
    val historyDays: List<DailyTotal> = emptyList(),
    val weekSummary: PeriodSummary = PeriodSummary(total = 0, average = 0.0),
    val monthSummary: PeriodSummary = PeriodSummary(total = 0, average = 0.0),
    val dailyLimit: Int = DailyLimitPolicy.DEFAULT_DAILY_LIMIT,
    val limitStatus: LimitStatus = LimitStatus.OK,
    val overrideActiveToday: Boolean = false,
    val underLimitStreak: Int = 0,
    val totalAllTime: Int = 0,
    val achievements: List<Achievement> = emptyList(),
)

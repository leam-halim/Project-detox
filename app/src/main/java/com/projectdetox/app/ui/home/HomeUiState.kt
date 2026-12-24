package com.projectdetox.app.ui.home

import com.projectdetox.app.domain.DailyLimitPolicy
import com.projectdetox.app.domain.LimitStatus
import com.projectdetox.app.domain.model.AppUsage
import com.projectdetox.app.domain.model.DailyTotal
import com.projectdetox.app.domain.model.DailyUsage
import com.projectdetox.app.domain.model.PeriodSummary

data class HomeUiState(
    val monitoredApps: List<String> = listOf(
        "Instagram (Reels)",
        "YouTube (Shorts)",
        "Facebook (Reels)",
        "TikTok (video pendek)",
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
)

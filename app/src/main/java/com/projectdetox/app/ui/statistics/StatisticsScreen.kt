package com.projectdetox.app.ui.statistics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.projectdetox.app.domain.model.MonitoringStatus
import com.projectdetox.app.domain.model.VideoDetectionState
import com.projectdetox.app.domain.model.VideoDetectionStatus
import com.projectdetox.app.ui.animation.staggeredFadeIn
import com.projectdetox.app.ui.home.HomeUiState
import com.projectdetox.app.ui.home.SummarySection
import com.projectdetox.app.ui.home.TodayBreakdownSection
import com.projectdetox.app.ui.home.VideoDetectionSection
import com.projectdetox.app.ui.home.WeeklyHistorySection
import com.projectdetox.app.ui.theme.Dimens
import com.projectdetox.app.ui.theme.ProjectDetoxTheme

@Composable
fun StatisticsScreen(
    uiState: HomeUiState,
    monitoringStatus: MonitoringStatus,
    videoDetectionState: VideoDetectionState,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = Dimens.ScreenHorizontal,
            vertical = Dimens.ScreenVertical,
        ),
        verticalArrangement = Arrangement.spacedBy(Dimens.CardGap),
    ) {
        item {
            VideoDetectionSection(
                monitoringStatus = monitoringStatus,
                detectionState = videoDetectionState,
                totalVideosToday = uiState.totalVideosToday,
                instagramVideosToday = uiState.instagramVideosToday,
                modifier = Modifier.staggeredFadeIn(0),
            )
        }
        item {
            TodayBreakdownSection(
                todayBreakdown = uiState.todayBreakdown,
                modifier = Modifier.staggeredFadeIn(1),
            )
        }
        item {
            WeeklyHistorySection(
                historyDays = uiState.historyDays,
                modifier = Modifier.staggeredFadeIn(2),
            )
        }
        item {
            SummarySection(
                weekSummary = uiState.weekSummary,
                monthSummary = uiState.monthSummary,
                modifier = Modifier.staggeredFadeIn(3),
            )
        }
        item {
            StreakSection(
                streakDays = uiState.underLimitStreak,
                modifier = Modifier.staggeredFadeIn(4),
            )
        }
        item {
            AchievementSection(
                achievements = uiState.achievements,
                modifier = Modifier.staggeredFadeIn(5),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun StatisticsScreenPreview() {
    ProjectDetoxTheme {
        StatisticsScreen(
            uiState = HomeUiState(totalVideosToday = 36, instagramVideosToday = 36),
            monitoringStatus = MonitoringStatus.APP_NOT_ACTIVE,
            videoDetectionState = VideoDetectionState(status = VideoDetectionStatus.IDLE),
        )
    }
}

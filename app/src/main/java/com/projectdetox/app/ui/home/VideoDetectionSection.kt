package com.projectdetox.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.projectdetox.app.R
import com.projectdetox.app.domain.model.MonitoringStatus
import com.projectdetox.app.domain.model.VideoDetectionState
import com.projectdetox.app.domain.model.VideoDetectionStatus
import com.projectdetox.app.ui.components.AppCard
import com.projectdetox.app.ui.components.CountValueRow
import com.projectdetox.app.ui.components.StatusValueRow
import com.projectdetox.app.ui.theme.ProjectDetoxTheme

@Composable
fun VideoDetectionSection(
    monitoringStatus: MonitoringStatus,
    detectionState: VideoDetectionState,
    totalVideosToday: Int,
    instagramVideosToday: Int,
    modifier: Modifier = Modifier,
) {
    AppCard(modifier = modifier) {
        Text(
            text = stringResource(R.string.video_detection_section_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.video_detection_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        CountValueRow(
            label = stringResource(R.string.video_today_total_label),
            count = totalVideosToday,
        )
        CountValueRow(
            label = stringResource(R.string.video_today_instagram_label),
            count = instagramVideosToday,
        )
        StatusValueRow(
            label = stringResource(R.string.video_detection_reels_label),
            value = statusLabel(monitoringStatus),
            valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        CountValueRow(
            label = stringResource(R.string.video_detection_session_count_label),
            count = detectionState.sessionCount,
        )
        StatusValueRow(
            label = stringResource(R.string.video_detection_engine_label),
            value = engineStatusLabel(detectionState.status),
            valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun engineStatusLabel(status: VideoDetectionStatus): String = stringResource(
    when (status) {
        VideoDetectionStatus.IDLE -> R.string.video_engine_idle
        VideoDetectionStatus.WATCHING -> R.string.video_engine_watching
        VideoDetectionStatus.VIDEO_CHANGED -> R.string.video_engine_video_changed
        VideoDetectionStatus.DETECTION_UNCERTAIN -> R.string.video_engine_uncertain
    },
)

@Preview(showBackground = true)
@Composable
private fun VideoDetectionSectionWatchingPreview() {
    ProjectDetoxTheme {
        VideoDetectionSection(
            monitoringStatus = MonitoringStatus.REELS_DETECTED,
            detectionState = VideoDetectionState(
                status = VideoDetectionStatus.WATCHING,
                sessionCount = 5,
            ),
            totalVideosToday = 12,
            instagramVideosToday = 12,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun VideoDetectionSectionChangedPreview() {
    ProjectDetoxTheme {
        VideoDetectionSection(
            monitoringStatus = MonitoringStatus.REELS_DETECTED,
            detectionState = VideoDetectionState(
                status = VideoDetectionStatus.VIDEO_CHANGED,
                sessionCount = 6,
            ),
            totalVideosToday = 13,
            instagramVideosToday = 13,
        )
    }
}

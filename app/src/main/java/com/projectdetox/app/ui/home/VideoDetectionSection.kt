package com.projectdetox.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.projectdetox.app.R
import com.projectdetox.app.domain.model.MonitoringStatus
import com.projectdetox.app.domain.model.VideoDetectionState
import com.projectdetox.app.domain.model.VideoDetectionStatus
import com.projectdetox.app.ui.animation.AnimatedCountText
import com.projectdetox.app.ui.theme.ProjectDetoxTheme

@Composable
fun VideoDetectionSection(
    monitoringStatus: MonitoringStatus,
    detectionState: VideoDetectionState,
    totalVideosToday: Int,
    instagramVideosToday: Int,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.video_detection_section_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.video_detection_description),
                style = MaterialTheme.typography.bodyMedium,
            )
            AnimatedCountRow(
                label = stringResource(R.string.video_today_total_label),
                count = totalVideosToday,
            )
            AnimatedCountRow(
                label = stringResource(R.string.video_today_instagram_label),
                count = instagramVideosToday,
            )
            StatusRow(
                label = stringResource(R.string.video_detection_reels_label),
                value = statusLabel(monitoringStatus),
                valueColor = MaterialTheme.colorScheme.secondary,
            )
            AnimatedCountRow(
                label = stringResource(R.string.video_detection_session_count_label),
                count = detectionState.sessionCount,
            )
            StatusRow(
                label = stringResource(R.string.video_detection_engine_label),
                value = engineStatusLabel(detectionState.status),
                valueColor = MaterialTheme.colorScheme.tertiary,
            )
        }
    }
}

@Composable
private fun AnimatedCountRow(label: String, count: Int) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
        )
        AnimatedCountText(
            count = count,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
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

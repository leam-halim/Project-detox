package com.projectdetox.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.projectdetox.app.R
import com.projectdetox.app.domain.LimitStatus
import com.projectdetox.app.domain.model.MonitoringState
import com.projectdetox.app.ui.animation.AnimatedCountText
import com.projectdetox.app.ui.animation.staggeredFadeIn
import com.projectdetox.app.ui.theme.ProjectDetoxTheme

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    monitoringState: MonitoringState,
    serviceEnabled: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (!serviceEnabled) {
            item {
                ServiceOffCard(
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    modifier = Modifier.staggeredFadeIn(0),
                )
            }
        }
        item {
            Text(
                text = stringResource(R.string.home_tagline),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.staggeredFadeIn(if (serviceEnabled) 0 else 1),
            )
        }
        item {
            TodaySummaryCard(
                totalVideosToday = uiState.totalVideosToday,
                dailyLimit = uiState.dailyLimit,
                limitStatus = uiState.limitStatus,
                modifier = Modifier.staggeredFadeIn(if (serviceEnabled) 1 else 2),
            )
        }
        item {
            MonitoringQuickCard(
                monitoringState = monitoringState,
                onPause = onPause,
                onResume = onResume,
                modifier = Modifier.staggeredFadeIn(if (serviceEnabled) 2 else 3),
            )
        }
        item {
            Text(
                text = stringResource(R.string.home_monitored_apps_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.staggeredFadeIn(if (serviceEnabled) 3 else 4),
            )
        }
        itemsIndexed(uiState.monitoredApps) { index, app ->
            MonitoredAppCard(
                app = app,
                modifier = Modifier.staggeredFadeIn(if (serviceEnabled) 4 + index else 5 + index),
            )
        }
    }
}

@Composable
private fun TodaySummaryCard(
    totalVideosToday: Int,
    dailyLimit: Int,
    limitStatus: LimitStatus,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.video_today_total_label),
                style = MaterialTheme.typography.titleMedium,
            )
            AnimatedCountText(
                count = totalVideosToday,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            when (limitStatus) {
                LimitStatus.NEAR_LIMIT -> {
                    Text(
                        text = stringResource(R.string.limit_status_near),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    Text(
                        text = stringResource(
                            R.string.block_count_format,
                            totalVideosToday,
                            dailyLimit,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
                LimitStatus.LIMIT_REACHED -> {
                    Text(
                        text = stringResource(R.string.limit_status_reached),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Text(
                        text = stringResource(
                            R.string.block_count_format,
                            totalVideosToday,
                            dailyLimit,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
                LimitStatus.OK -> Unit
            }
        }
    }
}

@Composable
private fun ServiceOffCard(
    onOpenAccessibilitySettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.service_off_prompt_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
                text = stringResource(R.string.service_off_prompt_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Button(
                onClick = onOpenAccessibilitySettings,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.service_off_prompt_open))
            }
        }
    }
}

@Composable
private fun MonitoringQuickCard(
    monitoringState: MonitoringState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.monitoring_state_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = monitoringStateLabel(monitoringState),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            androidx.compose.material3.TextButton(
                onClick = {
                    when (monitoringState) {
                        MonitoringState.ACTIVE -> onPause()
                        MonitoringState.PAUSED -> onResume()
                        MonitoringState.DISABLED -> Unit
                    }
                },
                enabled = monitoringState != MonitoringState.DISABLED,
            ) {
                Text(
                    text = stringResource(
                        if (monitoringState == MonitoringState.ACTIVE) {
                            R.string.monitoring_pause
                        } else {
                            R.string.monitoring_resume
                        },
                    ),
                )
            }
        }
    }
}

@Composable
private fun monitoringStateLabel(state: MonitoringState): String = stringResource(
    when (state) {
        MonitoringState.ACTIVE -> R.string.monitoring_state_active
        MonitoringState.PAUSED -> R.string.monitoring_state_paused
        MonitoringState.DISABLED -> R.string.monitoring_state_disabled
    },
)

@Composable
private fun MonitoredAppCard(app: MonitoredApp, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = app.name,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(
                    if (app.isActive) R.string.monitored_app_active
                    else R.string.monitored_app_coming_soon,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = if (app.isActive) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline
                },
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    ProjectDetoxTheme {
        HomeScreen(
            uiState = HomeUiState(
                totalVideosToday = 12,
                limitStatus = LimitStatus.NEAR_LIMIT,
            ),
            monitoringState = MonitoringState.ACTIVE,
            serviceEnabled = true,
            onPause = {},
            onResume = {},
            onOpenAccessibilitySettings = {},
        )
    }
}

package com.projectdetox.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.projectdetox.app.ui.components.AppCard
import com.projectdetox.app.ui.components.StatusDot
import com.projectdetox.app.ui.theme.Dimens
import com.projectdetox.app.ui.theme.ProjectDetoxTheme

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    monitoringState: MonitoringState,
    serviceEnabled: Boolean,
    overlayGranted: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onRequestOverride: () -> Unit,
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
        if (!serviceEnabled) {
            item {
                ServiceOffCard(
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    modifier = Modifier.staggeredFadeIn(0),
                )
            }
        }
        if (serviceEnabled && !overlayGranted) {
            item {
                OverlayOffCard(
                    onOpenOverlaySettings = onOpenOverlaySettings,
                    modifier = Modifier.staggeredFadeIn(if (serviceEnabled) 0 else 1),
                )
            }
        }
        val summaryIndex = when {
            !serviceEnabled -> 1
            !overlayGranted -> 1
            else -> 0
        }
        item {
            TodaySummaryCard(
                totalVideosToday = uiState.totalVideosToday,
                dailyLimit = uiState.dailyLimit,
                limitStatus = uiState.limitStatus,
                overrideActiveToday = uiState.overrideActiveToday,
                onRequestOverride = onRequestOverride,
                modifier = Modifier.staggeredFadeIn(summaryIndex),
            )
        }
        item {
            MonitoringQuickCard(
                monitoringState = monitoringState,
                onPause = onPause,
                onResume = onResume,
                modifier = Modifier.staggeredFadeIn(summaryIndex + 1),
            )
        }
        item {
            SectionSpacer(
                modifier = Modifier.staggeredFadeIn(summaryIndex + 2),
            ) {
                Text(
                    text = stringResource(R.string.home_monitored_apps_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        itemsIndexed(uiState.monitoredApps) { index, app ->
            MonitoredAppCard(
                app = app,
                modifier = Modifier.staggeredFadeIn(summaryIndex + 3 + index),
            )
        }
    }
}

@Composable
private fun SectionSpacer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(4.dp))
        content()
    }
}

/** The one bright moment on Home: today's count as a quiet ledger figure. */
@Composable
private fun TodaySummaryCard(
    totalVideosToday: Int,
    dailyLimit: Int,
    limitStatus: LimitStatus,
    overrideActiveToday: Boolean,
    onRequestOverride: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.RowGap),
        ) {
            Text(
                text = stringResource(R.string.video_today_total_label),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AnimatedCountText(
                count = totalVideosToday,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            when (limitStatus) {
                LimitStatus.NEAR_LIMIT -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.RowGap),
                    ) {
                        StatusDot(color = MaterialTheme.colorScheme.tertiary)
                        Text(
                            text = stringResource(R.string.limit_status_near),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.block_count_format,
                            totalVideosToday,
                            dailyLimit,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                LimitStatus.LIMIT_REACHED -> {
                    if (overrideActiveToday) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.RowGap),
                        ) {
                            StatusDot(color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = stringResource(R.string.limit_status_override_active),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.RowGap),
                        ) {
                            StatusDot(color = MaterialTheme.colorScheme.error)
                            Text(
                                text = stringResource(R.string.limit_status_reached),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Text(
                            text = stringResource(
                                R.string.block_count_format,
                                totalVideosToday,
                                dailyLimit,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onRequestOverride,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(R.string.override_home_action))
                        }
                    }
                }

                LimitStatus.OK -> {
                    Text(
                        text = stringResource(
                            R.string.block_count_format,
                            totalVideosToday,
                            dailyLimit,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ServiceOffCard(
    onOpenAccessibilitySettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.errorContainer,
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

@Composable
private fun MonitoringQuickCard(
    monitoringState: MonitoringState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(Dimens.RowGap),
            ) {
                Text(
                    text = stringResource(R.string.monitoring_state_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.RowGap),
                ) {
                    StatusDot(
                        color = when (monitoringState) {
                            MonitoringState.ACTIVE -> MaterialTheme.colorScheme.primary
                            MonitoringState.PAUSED -> MaterialTheme.colorScheme.tertiary
                            MonitoringState.DISABLED -> MaterialTheme.colorScheme.error
                        },
                        contentDescription = monitoringStateLabel(monitoringState),
                    )
                    Text(
                        text = monitoringStateLabel(monitoringState),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            TextButton(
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
    AppCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = app.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.RowGap),
            ) {
                if (app.isActive) {
                    StatusDot(color = MaterialTheme.colorScheme.primary)
                }
                Text(
                    text = stringResource(
                        if (app.isActive) R.string.monitored_app_active
                        else R.string.monitored_app_coming_soon,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (app.isActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
private fun OverlayOffCard(
    onOpenOverlaySettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            text = stringResource(R.string.home_overlay_off_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.home_overlay_off_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = onOpenOverlaySettings,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.overlay_permission_action))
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
            overlayGranted = true,
            onPause = {},
            onResume = {},
            onOpenAccessibilitySettings = {},
            onOpenOverlaySettings = {},
            onRequestOverride = {},
        )
    }
}

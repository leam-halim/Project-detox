package com.projectdetox.app.ui.home

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.projectdetox.app.R
import com.projectdetox.app.domain.model.MonitoringState
import com.projectdetox.app.domain.model.MonitoringStatus
import com.projectdetox.app.ui.theme.ProjectDetoxTheme

private enum class SectionDialog { NONE, SETTINGS, RESUME }

@Composable
fun AccessibilitySection(
    monitoringState: MonitoringState,
    monitoringStatus: MonitoringStatus,
    onPause: () -> Unit,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var dialog by remember { mutableStateOf(SectionDialog.NONE) }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.accessibility_section_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.accessibility_description),
                style = MaterialTheme.typography.bodyMedium,
            )
            StatusRow(
                label = stringResource(R.string.monitoring_state_label),
                value = monitoringStateLabel(monitoringState),
                valueColor = MaterialTheme.colorScheme.primary,
            )
            StatusRow(
                label = stringResource(R.string.accessibility_status_label),
                value = statusLabel(monitoringStatus),
                valueColor = MaterialTheme.colorScheme.secondary,
            )
            when (monitoringState) {
                MonitoringState.ACTIVE -> Button(
                    onClick = onPause,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.monitoring_pause))
                }

                MonitoringState.PAUSED -> Button(
                    onClick = { dialog = SectionDialog.RESUME },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.monitoring_resume))
                }

                MonitoringState.DISABLED -> Button(
                    onClick = { dialog = SectionDialog.SETTINGS },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.accessibility_open_settings))
                }
            }
        }
    }

    when (dialog) {
        SectionDialog.SETTINGS -> AlertDialog(
            onDismissRequest = { dialog = SectionDialog.NONE },
            title = { Text(text = stringResource(R.string.accessibility_consent_title)) },
            text = { Text(text = stringResource(R.string.accessibility_consent_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        dialog = SectionDialog.NONE
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    },
                ) {
                    Text(text = stringResource(R.string.accessibility_consent_agree))
                }
            },
            dismissButton = {
                TextButton(onClick = { dialog = SectionDialog.NONE }) {
                    Text(text = stringResource(R.string.accessibility_consent_decline))
                }
            },
        )

        SectionDialog.RESUME -> AlertDialog(
            onDismissRequest = { dialog = SectionDialog.NONE },
            title = { Text(text = stringResource(R.string.monitoring_resume_consent_title)) },
            text = { Text(text = stringResource(R.string.monitoring_resume_consent_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        dialog = SectionDialog.NONE
                        onResume()
                    },
                ) {
                    Text(text = stringResource(R.string.monitoring_resume_agree))
                }
            },
            dismissButton = {
                TextButton(onClick = { dialog = SectionDialog.NONE }) {
                    Text(text = stringResource(R.string.monitoring_resume_decline))
                }
            },
        )

        SectionDialog.NONE -> Unit
    }
}

@Composable
internal fun StatusRow(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor,
        )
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
internal fun statusLabel(status: MonitoringStatus): String = stringResource(
    when (status) {
        MonitoringStatus.APP_NOT_ACTIVE -> R.string.status_app_not_active
        MonitoringStatus.APP_ACTIVE -> R.string.status_app_active
        MonitoringStatus.REELS_DETECTED -> R.string.status_reels_detected
        MonitoringStatus.PAGE_UNKNOWN -> R.string.status_page_unknown
    },
)

@Preview(showBackground = true)
@Composable
private fun AccessibilitySectionActivePreview() {
    ProjectDetoxTheme {
        AccessibilitySection(
            monitoringState = MonitoringState.ACTIVE,
            monitoringStatus = MonitoringStatus.REELS_DETECTED,
            onPause = {},
            onResume = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AccessibilitySectionPausedPreview() {
    ProjectDetoxTheme {
        AccessibilitySection(
            monitoringState = MonitoringState.PAUSED,
            monitoringStatus = MonitoringStatus.REELS_DETECTED,
            onPause = {},
            onResume = {},
        )
    }
}

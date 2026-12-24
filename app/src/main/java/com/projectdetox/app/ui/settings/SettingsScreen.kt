package com.projectdetox.app.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.projectdetox.app.R
import com.projectdetox.app.domain.DailyLimitPolicy
import com.projectdetox.app.domain.LimitStatus
import com.projectdetox.app.domain.model.MonitoringState
import com.projectdetox.app.domain.model.MonitoringStatus
import com.projectdetox.app.service.AccessibilityStatus
import com.projectdetox.app.ui.animation.staggeredFadeIn
import com.projectdetox.app.ui.home.AccessibilitySection
import com.projectdetox.app.ui.home.MonitoredApp
import com.projectdetox.app.ui.theme.ProjectDetoxTheme

@Composable
fun SettingsScreen(
    monitoringState: MonitoringState,
    monitoringStatus: MonitoringStatus,
    monitoredApps: List<MonitoredApp>,
    dailyLimit: Int,
    onSaveDailyLimit: (Int) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var batteryExempt by remember(context) {
        mutableStateOf(AccessibilityStatus.isIgnoringBatteryOptimizations(context))
    }
    var overlayGranted by remember(context) {
        mutableStateOf(Settings.canDrawOverlays(context))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                batteryExempt = AccessibilityStatus.isIgnoringBatteryOptimizations(context)
                overlayGranted = Settings.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            AccessibilitySection(
                monitoringState = monitoringState,
                monitoringStatus = monitoringStatus,
                onPause = onPause,
                onResume = onResume,
                modifier = Modifier.staggeredFadeIn(0),
            )
        }
        item {
            DailyLimitCard(
                dailyLimit = dailyLimit,
                onSave = onSaveDailyLimit,
                modifier = Modifier.staggeredFadeIn(1),
            )
        }
        item {
            BatteryOptimizationCard(
                alreadyExempt = batteryExempt,
                modifier = Modifier.staggeredFadeIn(2),
            )
        }
        item {
            OverlayPermissionCard(
                alreadyGranted = overlayGranted,
                modifier = Modifier.staggeredFadeIn(3),
            )
        }
        item {
            Text(
                text = stringResource(R.string.home_monitored_apps_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.staggeredFadeIn(4),
            )
        }
        itemsIndexed(monitoredApps) { index, app ->
            MonitoredAppRow(
                app = app,
                modifier = Modifier.staggeredFadeIn(5 + index),
            )
        }
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredFadeIn(5 + monitoredApps.size),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            ) {
                Text(
                    text = stringResource(R.string.accessibility_service_description),
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun DailyLimitCard(
    dailyLimit: Int,
    onSave: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var fieldText by remember(dailyLimit) { mutableStateOf(dailyLimit.toString()) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var savedFlash by remember { mutableStateOf(false) }
    val invalidMessage = stringResource(R.string.daily_limit_invalid)
    val savedMessage = stringResource(R.string.daily_limit_saved)

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.daily_limit_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.daily_limit_description),
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedTextField(
                value = fieldText,
                onValueChange = { raw ->
                    fieldText = raw
                    errorText = null
                    savedFlash = false
                },
                label = { Text(text = stringResource(R.string.daily_limit_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = errorText != null,
                supportingText = errorText?.let { message ->
                    { Text(text = message) }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    val parsed = fieldText.trim().toIntOrNull()
                    if (parsed == null ||
                        parsed < DailyLimitPolicy.MIN_DAILY_LIMIT ||
                        parsed > DailyLimitPolicy.MAX_DAILY_LIMIT
                    ) {
                        errorText = invalidMessage
                        savedFlash = false
                    } else {
                        errorText = null
                        onSave(parsed)
                        fieldText = DailyLimitPolicy.sanitize(parsed).toString()
                        savedFlash = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.daily_limit_save))
            }
            if (savedFlash) {
                Text(
                    text = savedMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun BatteryOptimizationCard(
    alreadyExempt: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.battery_optimization_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(
                    if (alreadyExempt) R.string.battery_optimization_ok
                    else R.string.battery_optimization_message,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (!alreadyExempt) {
                Button(
                    onClick = {
                        // Prefer the direct system dialog; fall back to the list screen.
                        val direct = Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            android.net.Uri.parse("package:${context.packageName}"),
                        )
                        runCatching { context.startActivity(direct) }
                            .onFailure {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                                    )
                                }
                            }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.battery_optimization_action))
                }
            }
        }
    }
}

@Composable
private fun OverlayPermissionCard(
    alreadyGranted: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.overlay_permission_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(
                    if (alreadyGranted) R.string.overlay_permission_ok
                    else R.string.overlay_permission_message,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (!alreadyGranted) {
                Button(
                    onClick = {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            android.net.Uri.parse("package:${context.packageName}"),
                        )
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.overlay_permission_action))
                }
            }
        }
    }
}

@Composable
private fun MonitoredAppRow(app: MonitoredApp, modifier: Modifier = Modifier) {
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
private fun SettingsScreenPreview() {
    ProjectDetoxTheme {
        SettingsScreen(
            monitoringState = MonitoringState.ACTIVE,
            monitoringStatus = MonitoringStatus.APP_NOT_ACTIVE,
            monitoredApps = listOf(
                MonitoredApp("Instagram (Reels)", isActive = true),
                MonitoredApp("YouTube (Shorts)", isActive = false),
                MonitoredApp("Facebook (Reels)", isActive = false),
                MonitoredApp("TikTok (video pendek)", isActive = false),
            ),
            dailyLimit = DailyLimitPolicy.DEFAULT_DAILY_LIMIT,
            onSaveDailyLimit = {},
            onPause = {},
            onResume = {},
        )
    }
}

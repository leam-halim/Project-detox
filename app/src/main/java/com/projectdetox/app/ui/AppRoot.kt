package com.projectdetox.app.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.projectdetox.app.R
import com.projectdetox.app.service.AccessibilityStatus
import com.projectdetox.app.ui.animation.AppEasing
import com.projectdetox.app.ui.home.HomeScreen
import com.projectdetox.app.ui.home.HomeViewModel
import com.projectdetox.app.ui.override.OverrideReasonDialog
import com.projectdetox.app.ui.settings.SettingsScreen
import com.projectdetox.app.ui.statistics.StatisticsScreen

private const val SCREEN_TRANSITION_MS = 320

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(
    viewModel: HomeViewModel = viewModel(),
) {
    var currentScreen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    var showServiceOffPrompt by rememberSaveable { mutableStateOf(false) }
    var serviceEnabled by rememberSaveable { mutableStateOf(true) }
    var overlayGranted by rememberSaveable { mutableStateOf(true) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val monitoringStatus by viewModel.monitoringStatus.collectAsStateWithLifecycle()
    val monitoringState by viewModel.monitoringState.collectAsStateWithLifecycle()
    val videoDetectionState by viewModel.videoDetectionState.collectAsStateWithLifecycle()
    val overrideHistory by viewModel.overrideHistory.collectAsStateWithLifecycle()
    val pendingOverrideForm by OverrideFormContract.pending.collectAsStateWithLifecycle()

    fun refreshServiceEnabled() {
        val enabled = AccessibilityStatus.isServiceEnabled(context)
        serviceEnabled = enabled
        overlayGranted = Settings.canDrawOverlays(context)
        if (!enabled) {
            showServiceOffPrompt = true
        }
    }

    // Re-check on every resume: force-stop / OEM kill clears accessibility
    // while the app is dead, so a one-shot check at first composition is not enough.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshServiceEnabled()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            refreshServiceEnabled()
        }
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (pendingOverrideForm) {
        OverrideReasonDialog(
            onSubmit = { urgency, reason ->
                viewModel.submitOverride(urgency, reason)
                OverrideFormContract.consume()
            },
            onDismiss = { OverrideFormContract.consume() },
        )
    }

    if (showServiceOffPrompt) {
        AlertDialog(
            onDismissRequest = { showServiceOffPrompt = false },
            title = { Text(text = stringResource(R.string.service_off_prompt_title)) },
            text = { Text(text = stringResource(R.string.service_off_prompt_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showServiceOffPrompt = false
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    },
                ) {
                    Text(text = stringResource(R.string.service_off_prompt_open))
                }
            },
            dismissButton = {
                TextButton(onClick = { showServiceOffPrompt = false }) {
                    Text(text = stringResource(R.string.service_off_prompt_later))
                }
            },
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    AnimatedContent(
                        targetState = currentScreen,
                        transitionSpec = {
                            fadeIn(tween(SCREEN_TRANSITION_MS, easing = AppEasing))
                                .togetherWith(fadeOut(tween(120, easing = AppEasing)))
                        },
                        label = "topBarTitle",
                    ) { screen ->
                        Text(
                            text = stringResource(screen.titleRes()),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                AppScreen.entries.forEach { screen ->
                    NavigationBarItem(
                        selected = currentScreen == screen,
                        onClick = { currentScreen = screen },
                        icon = {
                            Icon(
                                imageVector = screen.icon,
                                contentDescription = stringResource(screen.labelRes),
                            )
                        },
                        label = { Text(text = stringResource(screen.labelRes)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        AnimatedContent(
            targetState = currentScreen,
            modifier = Modifier.padding(innerPadding),
            transitionSpec = {
                fadeIn(tween(SCREEN_TRANSITION_MS, easing = AppEasing))
                    .togetherWith(fadeOut(tween(140, easing = AppEasing)))
            },
            label = "screenTransition",
        ) { screen ->
            when (screen) {
                AppScreen.HOME -> HomeScreen(
                    uiState = uiState,
                    monitoringState = monitoringState,
                    serviceEnabled = serviceEnabled,
                    overlayGranted = overlayGranted,
                    onPause = viewModel::pauseMonitoring,
                    onResume = viewModel::resumeMonitoring,
                    onOpenAccessibilitySettings = {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    },
                    onOpenOverlaySettings = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                android.net.Uri.parse("package:${context.packageName}"),
                            ),
                        )
                    },
                    onRequestOverride = { OverrideFormContract.request() },
                    modifier = Modifier,
                )

                AppScreen.STATISTICS -> StatisticsScreen(
                    uiState = uiState,
                    monitoringStatus = monitoringStatus,
                    videoDetectionState = videoDetectionState,
                    modifier = Modifier,
                )

                AppScreen.SETTINGS -> SettingsScreen(
                    monitoringState = monitoringState,
                    monitoringStatus = monitoringStatus,
                    monitoredApps = uiState.monitoredApps,
                    dailyLimit = uiState.dailyLimit,
                    overrideHistory = overrideHistory,
                    onSaveDailyLimit = viewModel::setDailyLimit,
                    onPause = viewModel::pauseMonitoring,
                    onResume = viewModel::resumeMonitoring,
                    modifier = Modifier,
                )
            }
        }
    }
}

@Composable
private fun AppScreen.titleRes(): Int = when (this) {
    AppScreen.HOME -> R.string.nav_home
    AppScreen.STATISTICS -> R.string.nav_statistics
    AppScreen.SETTINGS -> R.string.nav_settings
}

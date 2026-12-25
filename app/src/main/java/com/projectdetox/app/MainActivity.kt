package com.projectdetox.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import com.projectdetox.app.domain.model.MonitoringStatus
import com.projectdetox.app.service.MonitoringStateHolder
import com.projectdetox.app.service.MonitoringStatusHolder
import com.projectdetox.app.ui.AppRoot
import com.projectdetox.app.ui.OverrideFormContract
import com.projectdetox.app.ui.theme.ProjectDetoxTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MonitoringStateHolder.initialize(applicationContext)
        consumeOverrideFormIntent(intent)
        requestNotificationPermissionIfNeeded()
        enableEdgeToEdge()
        setContent {
            ProjectDetoxTheme {
                AppRoot()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        consumeOverrideFormIntent(intent)
    }

    private fun consumeOverrideFormIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(OverrideFormContract.EXTRA_OPEN_OVERRIDE_FORM, false) == true) {
            OverrideFormContract.request()
        }
    }

    override fun onResume() {
        super.onResume()
        // packageNames filter means we never see our own window events from the OS.
        // Clear status so the island/status UI does not stay stuck on REELS_DETECTED.
        MonitoringStatusHolder.update(MonitoringStatus.APP_NOT_ACTIVE)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
        }
    }

    private companion object {
        const val REQUEST_NOTIFICATIONS = 41
    }
}

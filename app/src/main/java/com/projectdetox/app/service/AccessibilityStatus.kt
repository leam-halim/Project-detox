package com.projectdetox.app.service

import android.content.ComponentName
import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import com.projectdetox.app.domain.model.MonitoringState

object AccessibilityStatus {

    /**
     * True only when the global accessibility switch is on AND our service is
     * listed. Force-stop / OEM battery killers often clear
     * ENABLED_ACCESSIBILITY_SERVICES and set ACCESSIBILITY_ENABLED=0 together;
     * checking only one of them causes false "enabled" after a kill.
     */
    fun isServiceEnabled(context: Context): Boolean {
        val enabledGlobally = Settings.Secure.getInt(
            context.contentResolver,
            Settings.Secure.ACCESSIBILITY_ENABLED,
            0,
        ) == 1
        if (!enabledGlobally) return false

        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val target = ComponentName(context, DetoxAccessibilityService::class.java).flattenToString()
        return enabled.split(':').any { it == target || it.startsWith("${context.packageName}/") }
    }

    /**
     * True when settings list our service but the process is not currently
     * bound (MonitoringState.DISABLED). Common after aggressive OEM kill or
     * when the user re-enabled the toggle but the system has not rebound yet.
     */
    fun isServiceBound(): Boolean =
        MonitoringStateHolder.state.value != MonitoringState.DISABLED

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return false
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }
}

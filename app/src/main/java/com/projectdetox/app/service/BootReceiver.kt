package com.projectdetox.app.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.projectdetox.app.R

/**
 * Survivability after reboot / app update: if the accessibility toggle was
 * cleared by OEM kill or never granted, post a one-shot notification so the
 * user knows monitoring is off. Does not (cannot) re-enable the service itself.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (!SurvivalPolicy.shouldNotify(action)) return
        val serviceEnabled = AccessibilityStatus.isServiceEnabled(context)
        if (!SurvivalPolicy.shouldNotifyServiceOff(serviceEnabled)) return
        postServiceOffNotification(context, action ?: "unknown")
    }

    private fun postServiceOffNotification(context: Context, action: String) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        ensureChannel(context)
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.Notification.Builder(context, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            android.app.Notification.Builder(context)
        }
        val notification = builder
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(R.string.boot_service_off_title))
            .setContentText(context.getString(R.string.boot_service_off_body))
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(NOTIFICATION_ID, notification)
            AppLog.i(TAG, "posted service-off notification after $action")
        } catch (error: SecurityException) {
            AppLog.w(TAG, "boot notification blocked: ${error.message}")
        }
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.boot_notification_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val TAG = "DetoxBootReceiver"
        internal const val CHANNEL_ID = "monitoring_status"
        internal const val NOTIFICATION_ID = 3001
    }
}

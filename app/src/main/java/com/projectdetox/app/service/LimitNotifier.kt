package com.projectdetox.app.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.projectdetox.app.R
import com.projectdetox.app.data.DailyLimitStore
import com.projectdetox.app.domain.DailyLimitPolicy
import com.projectdetox.app.domain.LimitStatus
import com.projectdetox.app.domain.repository.DailyUsageRepository
import com.projectdetox.app.domain.todayFlow
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

/**
 * Observes today's total against the configured daily limit and posts a
 * one-shot notification the first time each threshold is crossed per date.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LimitNotifier(
    private val context: Context,
    private val repository: DailyUsageRepository,
    private val limitStore: DailyLimitStore,
    private val scope: CoroutineScope,
    private val notificationManager: NotificationManagerCompat =
        NotificationManagerCompat.from(context),
    private val nowDate: () -> LocalDate = { LocalDate.now() },
) {

    private var collectJob: Job? = null
    private var notifiedDate: LocalDate? = null
    private var notifiedStatuses: MutableSet<LimitStatus> = mutableSetOf()

    /** Idempotent start: cancels any previous collector. */
    fun start() {
        collectJob?.cancel()
        collectJob = scope.launch {
            todayFlow()
                .flatMapLatest { today ->
                    combine(
                        repository.observeTotalForDate(today),
                        limitStore.dailyLimit,
                    ) { total, limit ->
                        LimitSnapshot(
                            date = today,
                            total = total,
                            limit = limit,
                            status = DailyLimitPolicy.evaluate(total, limit),
                        )
                    }
                }.collect { snapshot -> onSnapshot(snapshot) }
        }
    }

    fun stop() {
        collectJob?.cancel()
        collectJob = null
    }

    internal fun onSnapshot(snapshot: LimitSnapshot) {
        LimitBlockHolder.updateLimitStatus(snapshot.status)
        if (snapshot.date != notifiedDate) {
            notifiedDate = snapshot.date
            notifiedStatuses = mutableSetOf()
        }
        if (snapshot.status == LimitStatus.OK) return
        if (!notifiedStatuses.add(snapshot.status)) return
        if (!notificationManager.areNotificationsEnabled()) return
        ensureChannel()
        val notification = buildNotification(snapshot) ?: return
        try {
            notificationManager.notify(notificationId(snapshot.status), notification)
            AppLog.i(
                TAG,
                "limit notification status=${snapshot.status} " +
                    "total=${snapshot.total} limit=${snapshot.limit}",
            )
        } catch (error: SecurityException) {
            AppLog.w(TAG, "limit notification blocked: ${error.message}")
        }
    }

    private fun buildNotification(snapshot: LimitSnapshot): android.app.Notification? {
        val (titleRes, bodyRes) = when (snapshot.status) {
            LimitStatus.NEAR_LIMIT ->
                R.string.limit_near_notification_title to R.string.limit_near_notification_body
            LimitStatus.LIMIT_REACHED ->
                R.string.limit_reached_notification_title to R.string.limit_reached_notification_body
            LimitStatus.OK -> return null
        }
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.Notification.Builder(context, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            android.app.Notification.Builder(context)
        }
        return builder
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(titleRes))
            .setContentText(
                context.getString(bodyRes, snapshot.total, snapshot.limit),
            )
            .setAutoCancel(true)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.limit_notification_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        manager.createNotificationChannel(channel)
    }

    private fun notificationId(status: LimitStatus): Int = when (status) {
        LimitStatus.NEAR_LIMIT -> NOTIFICATION_ID_NEAR
        LimitStatus.LIMIT_REACHED -> NOTIFICATION_ID_REACHED
        LimitStatus.OK -> NOTIFICATION_ID_NEAR
    }

    internal data class LimitSnapshot(
        val date: LocalDate,
        val total: Int,
        val limit: Int,
        val status: LimitStatus,
    )

    companion object {
        private const val TAG = "DetoxLimitNotifier"
        internal const val CHANNEL_ID = "daily_limit"
        internal const val NOTIFICATION_ID_NEAR = 2001
        internal const val NOTIFICATION_ID_REACHED = 2002
    }
}

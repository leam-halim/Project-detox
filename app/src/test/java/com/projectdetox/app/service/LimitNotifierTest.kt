package com.projectdetox.app.service

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import com.projectdetox.app.data.DailyLimitStore
import com.projectdetox.app.domain.DailyLimitPolicy
import com.projectdetox.app.domain.LimitStatus
import com.projectdetox.app.domain.model.DailyUsage
import com.projectdetox.app.domain.repository.DailyUsageRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNotificationManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LimitNotifierTest {

    private lateinit var context: Context
    private lateinit var notificationManager: NotificationManagerCompat
    private lateinit var shadowNotificationManager: ShadowNotificationManager

    private class FakeLimitStore(initial: Int) : DailyLimitStore {
        private val flow = kotlinx.coroutines.flow.MutableStateFlow(initial)
        override val dailyLimit: Flow<Int> = flow
        override suspend fun setDailyLimit(limit: Int) {
            flow.value = DailyLimitPolicy.sanitize(limit)
        }
    }

    private class FakeRepository : DailyUsageRepository {
        override fun observeUsageForDate(date: LocalDate): Flow<List<DailyUsage>> = flowOf(emptyList())
        override fun observeUsageForRange(startDate: LocalDate, endDate: LocalDate): Flow<List<DailyUsage>> =
            flowOf(emptyList())
        override fun observeTotalForDate(date: LocalDate): Flow<Int> = flowOf(0)
        override fun observeAllTimeTotal(): Flow<Int> = flowOf(0)
        override fun observeTotalForPackage(date: LocalDate, packageName: String): Flow<Int> = flowOf(0)
        override suspend fun getUsageForDate(date: LocalDate): List<DailyUsage> = emptyList()
        override suspend fun incrementVideoCount(date: LocalDate, packageName: String) = Unit
    }

    private fun notifier(
        store: DailyLimitStore,
        nowDate: LocalDate = LocalDate.of(2026, 12, 1),
    ): LimitNotifier {
        val scope = TestScope(UnconfinedTestDispatcher())
        return LimitNotifier(
            context = context,
            repository = FakeRepository(),
            limitStore = store,
            scope = scope,
            notificationManager = notificationManager,
            nowDate = { nowDate },
        )
    }

    private fun snapshot(
        total: Int,
        limit: Int,
        date: LocalDate = LocalDate.of(2026, 12, 1),
    ): LimitNotifier.LimitSnapshot {
        val status = DailyLimitPolicy.evaluate(total, limit)
        return LimitNotifier.LimitSnapshot(
            date = date,
            total = total,
            limit = limit,
            status = status,
        )
    }

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        notificationManager = NotificationManagerCompat.from(context)
        shadowNotificationManager = shadowOf(
            context.getSystemService(android.app.NotificationManager::class.java),
        )
    }

    @Test
    fun nearLimitNotifiesOncePerDate() {
        val store = FakeLimitStore(100)
        val n = notifier(store)

        n.onSnapshot(snapshot(total = 80, limit = 100))
        assertEquals(1, shadowNotificationManager.size())

        n.onSnapshot(snapshot(total = 85, limit = 100))
        n.onSnapshot(snapshot(total = 90, limit = 100))
        assertEquals(1, shadowNotificationManager.size())
    }

    @Test
    fun reachedNotifiesSeparatelyFromNear() {
        val store = FakeLimitStore(100)
        val n = notifier(store)

        n.onSnapshot(snapshot(total = 80, limit = 100))
        n.onSnapshot(snapshot(total = 100, limit = 100))
        assertEquals(2, shadowNotificationManager.size())
    }

    @Test
    fun okStatusDoesNotNotify() {
        val store = FakeLimitStore(100)
        val n = notifier(store)

        n.onSnapshot(snapshot(total = 10, limit = 100))
        n.onSnapshot(snapshot(total = 79, limit = 100))
        assertEquals(0, shadowNotificationManager.size())
    }

    @Test
    fun newDateResetsNotificationDedup() {
        val store = FakeLimitStore(100)
        val n = notifier(store)
        val day1 = LocalDate.of(2026, 12, 1)
        val day2 = LocalDate.of(2026, 12, 2)

        n.onSnapshot(snapshot(total = 80, limit = 100, date = day1))
        assertEquals(1, shadowNotificationManager.size())

        n.onSnapshot(snapshot(total = 80, limit = 100, date = day2))
        val near = shadowNotificationManager.getNotification(LimitNotifier.NOTIFICATION_ID_NEAR)
        assertTrue(near != null)
    }

    @Test
    fun okAfterNearDoesNotNotifyAgain() {
        val store = FakeLimitStore(100)
        val n = notifier(store)

        n.onSnapshot(snapshot(total = 80, limit = 100))
        n.onSnapshot(snapshot(total = 50, limit = 100)) // OK
        n.onSnapshot(snapshot(total = 81, limit = 100)) // NEAR again same day
        assertEquals(1, shadowNotificationManager.size())
    }

    @Test
    fun evaluateStatusMatchesPolicy() {
        assertEquals(LimitStatus.OK, snapshot(0, 100).status)
        assertEquals(LimitStatus.NEAR_LIMIT, snapshot(80, 100).status)
        assertEquals(LimitStatus.LIMIT_REACHED, snapshot(100, 100).status)
    }
}

package com.projectdetox.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.projectdetox.app.domain.DailyLimitPolicy
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DailyLimitStoreTest {

    private lateinit var store: DataStoreDailyLimitStore

    @Before
    fun setUp() {
        val file = File(
            RuntimeEnvironment.getApplication().filesDir,
            "daily_limit_test_${System.nanoTime()}.preferences_pb",
        )
        val dataStore = PreferenceDataStoreFactory.create(
            produceFile = { file },
        )
        store = DataStoreDailyLimitStore(dataStore)
    }

    @Test
    fun defaultLimitIs100WhenUnset() = runBlocking {
        assertEquals(DailyLimitPolicy.DEFAULT_DAILY_LIMIT, store.dailyLimit.first())
    }

    @Test
    fun setDailyLimitPersistsValue() = runBlocking {
        store.setDailyLimit(50)
        assertEquals(50, store.dailyLimit.first())
    }

    @Test
    fun setDailyLimitSanitizesOutOfRange() = runBlocking {
        store.setDailyLimit(0)
        assertEquals(DailyLimitPolicy.MIN_DAILY_LIMIT, store.dailyLimit.first())

        store.setDailyLimit(99_999)
        assertEquals(DailyLimitPolicy.MAX_DAILY_LIMIT, store.dailyLimit.first())
    }

    @Test
    fun overwriteKeepsSingleKey() = runBlocking {
        store.setDailyLimit(20)
        store.setDailyLimit(30)
        assertEquals(30, store.dailyLimit.first())
    }
}

package com.projectdetox.app.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.projectdetox.app.domain.DailyLimitPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

interface DailyLimitStore {

    val dailyLimit: Flow<Int>

    suspend fun setDailyLimit(limit: Int)
}

/**
 * Persists the user-configured daily video limit in Preferences DataStore.
 * Values are sanitized via [DailyLimitPolicy.sanitize] on write.
 */
class DataStoreDailyLimitStore(
    private val dataStore: DataStore<Preferences>,
) : DailyLimitStore {

    override val dailyLimit: Flow<Int> = dataStore.data.map { preferences ->
        preferences[KEY_DAILY_LIMIT] ?: DailyLimitPolicy.DEFAULT_DAILY_LIMIT
    }

    override suspend fun setDailyLimit(limit: Int) {
        val sanitized = DailyLimitPolicy.sanitize(limit)
        dataStore.edit { preferences ->
            preferences[KEY_DAILY_LIMIT] = sanitized
        }
    }

    companion object {
        internal val KEY_DAILY_LIMIT = intPreferencesKey("daily_video_limit")

        /** Test helper: current value (default when unset). */
        suspend fun DataStoreDailyLimitStore.currentLimit(): Int = dailyLimit.first()
    }
}

package com.projectdetox.app.data

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.projectdetox.app.data.local.DetoxDatabase
import com.projectdetox.app.data.repository.DailyUsageRepositoryImpl
import com.projectdetox.app.data.repository.OverrideRequestRepositoryImpl
import com.projectdetox.app.domain.CounterEngine
import com.projectdetox.app.domain.repository.DailyUsageRepository
import com.projectdetox.app.domain.repository.OverrideRequestRepository
import com.projectdetox.app.service.MonitoringStateHolder

private val Context.limitDataStore by preferencesDataStore(name = "daily_limit_prefs")

object DataContainer {

    @Volatile
    private var repository: DailyUsageRepository? = null

    @Volatile
    private var overrideRequestRepository: OverrideRequestRepository? = null

    @Volatile
    private var counterEngine: CounterEngine? = null

    @Volatile
    private var dailyLimitStore: DailyLimitStore? = null

    fun repository(context: Context): DailyUsageRepository {
        MonitoringStateHolder.initialize(context.applicationContext)
        return repository ?: synchronized(this) {
            repository ?: DailyUsageRepositoryImpl(
                DetoxDatabase.getInstance(context).dailyUsageDao(),
            ).also { repository = it }
        }
    }

    fun overrideRequestRepository(context: Context): OverrideRequestRepository {
        return overrideRequestRepository ?: synchronized(this) {
            overrideRequestRepository ?: OverrideRequestRepositoryImpl(
                DetoxDatabase.getInstance(context).overrideRequestDao(),
            ).also { overrideRequestRepository = it }
        }
    }

    fun counterEngine(context: Context): CounterEngine {
        return counterEngine ?: synchronized(this) {
            counterEngine ?: CounterEngine(
                repository = repository(context),
                isMonitoringActive = MonitoringStateHolder::isProcessingEnabled,
                isLimitBlocked = com.projectdetox.app.service.LimitBlockHolder::shouldBlockCount,
            ).also { counterEngine = it }
        }
    }

    fun dailyLimitStore(context: Context): DailyLimitStore {
        return dailyLimitStore ?: synchronized(this) {
            dailyLimitStore ?: DataStoreDailyLimitStore(
                context.applicationContext.limitDataStore,
            ).also { dailyLimitStore = it }
        }
    }
}

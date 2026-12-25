package com.projectdetox.app.service

import android.content.Context
import com.projectdetox.app.domain.BlockPolicy
import com.projectdetox.app.domain.LimitStatus
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared limit/block state between LimitNotifier, CounterEngine gate,
 * VideoDetectionEngine gate, and ReelsBlockOverlay.
 */
object LimitBlockHolder {

    private const val PREFS_NAME = "detox_limit_block"
    private const val KEY_OVERRIDE_DATE = "override_date"

    private val _limitStatus = MutableStateFlow(LimitStatus.OK)
    val limitStatus: StateFlow<LimitStatus> = _limitStatus.asStateFlow()

    private val _overrideDate = MutableStateFlow<LocalDate?>(null)
    val overrideDate: StateFlow<LocalDate?> = _overrideDate.asStateFlow()

    @Volatile
    private var preferences: android.content.SharedPreferences? = null

    @Volatile
    private var initialized: Boolean = false

    fun initialize(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            preferences = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = preferences?.getString(KEY_OVERRIDE_DATE, null)
            _overrideDate.value = raw?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            initialized = true
        }
    }

    fun updateLimitStatus(status: LimitStatus) {
        _limitStatus.value = status
    }

    /** Reason form submitted: unblock counting for [date] only (midnight reset). */
    fun grantOverride(date: LocalDate) {
        _overrideDate.value = date
        preferences?.edit()?.putString(KEY_OVERRIDE_DATE, date.toString())?.apply()
    }

    /** True when accessibility must reject new video counts. */
    fun shouldBlockCount(): Boolean = BlockPolicy.shouldBlockCount(
        limitStatus = _limitStatus.value,
        overrideDate = _overrideDate.value,
        today = LocalDate.now(),
    )

    internal fun resetForTests() {
        _limitStatus.value = LimitStatus.OK
        _overrideDate.value = null
        preferences = null
        initialized = false
    }
}

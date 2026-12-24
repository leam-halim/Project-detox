package com.projectdetox.app.service

import android.content.Context
import com.projectdetox.app.domain.model.MonitoringState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object MonitoringStateHolder {

    private const val PREFS_NAME = "detox_monitoring"
    private const val KEY_PREFERRED_ACTIVE = "preferred_active"

    private val _state = MutableStateFlow(MonitoringState.DISABLED)

    val state: StateFlow<MonitoringState> = _state.asStateFlow()

    /**
     * User intent while the service is connected: true = ACTIVE, false = PAUSED.
     * Survives service rebind and process restart when [initialize] loaded it from prefs.
     */
    @Volatile
    private var preferredActive: Boolean = true

    @Volatile
    private var preferences: android.content.SharedPreferences? = null

    @Volatile
    private var initialized: Boolean = false

    /** Load persisted preferred state. Safe to call multiple times (idempotent). */
    fun initialize(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            preferences = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            preferredActive = preferences
                ?.getBoolean(KEY_PREFERRED_ACTIVE, true)
                ?: true
            initialized = true
        }
    }

    fun setServiceConnected(connected: Boolean) {
        _state.value = when {
            !connected -> MonitoringState.DISABLED
            preferredActive -> MonitoringState.ACTIVE
            else -> MonitoringState.PAUSED
        }
    }

    fun pause() {
        if (_state.value == MonitoringState.ACTIVE) {
            preferredActive = false
            persistPreferred()
            _state.value = MonitoringState.PAUSED
        }
    }

    fun resume() {
        if (_state.value == MonitoringState.PAUSED) {
            preferredActive = true
            persistPreferred()
            _state.value = MonitoringState.ACTIVE
        }
    }

    fun isProcessingEnabled(): Boolean = _state.value == MonitoringState.ACTIVE

    private fun persistPreferred() {
        preferences?.edit()?.putBoolean(KEY_PREFERRED_ACTIVE, preferredActive)?.apply()
    }

    /** Test-only: clear in-memory preference so unit tests start from a known state. */
    internal fun resetForTests() {
        preferredActive = true
        preferences = null
        initialized = false
        _state.value = MonitoringState.DISABLED
    }
}

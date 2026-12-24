package com.projectdetox.app.service

import com.projectdetox.app.domain.model.MonitoringStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object MonitoringStatusHolder {

    private val _status = MutableStateFlow(MonitoringStatus.APP_NOT_ACTIVE)

    val status: StateFlow<MonitoringStatus> = _status.asStateFlow()

    private val _lastTargetActivityAt = MutableStateFlow(0L)

    val lastTargetActivityAt: StateFlow<Long> = _lastTargetActivityAt.asStateFlow()

    fun update(status: MonitoringStatus) {
        _status.value = status
    }

    /** Record that a monitored target app accessibility event was just observed. */
    fun markTargetActivity(elapsedRealtimeMs: Long) {
        _lastTargetActivityAt.value = elapsedRealtimeMs
    }

    internal fun resetForTests() {
        _status.value = MonitoringStatus.APP_NOT_ACTIVE
        _lastTargetActivityAt.value = 0L
    }
}

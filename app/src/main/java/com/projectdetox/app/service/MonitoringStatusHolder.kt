package com.projectdetox.app.service

import com.projectdetox.app.domain.model.MonitoringStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object MonitoringStatusHolder {

    private val _status = MutableStateFlow(MonitoringStatus.APP_NOT_ACTIVE)

    val status: StateFlow<MonitoringStatus> = _status.asStateFlow()

    private val _lastInstagramActivityAt = MutableStateFlow(0L)

    val lastInstagramActivityAt: StateFlow<Long> = _lastInstagramActivityAt.asStateFlow()

    fun update(status: MonitoringStatus) {
        _status.value = status
    }

    /** Record that an Instagram accessibility event was just observed (elapsedRealtime). */
    fun markInstagramActivity(elapsedRealtimeMs: Long) {
        _lastInstagramActivityAt.value = elapsedRealtimeMs
    }

    internal fun resetForTests() {
        _status.value = MonitoringStatus.APP_NOT_ACTIVE
        _lastInstagramActivityAt.value = 0L
    }
}

package com.projectdetox.app.domain

import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Emits the device-local date immediately, then re-emits when the date may have
 * rolled over (checked every [checkIntervalMs]). Consumers must resubscribe
 * repository queries on each emission so "today" never goes stale past midnight.
 */
fun todayFlow(
    clock: Clock = Clock.systemDefaultZone(),
    checkIntervalMs: Long = DEFAULT_TODAY_CHECK_INTERVAL_MS,
): Flow<LocalDate> = flow {
    while (true) {
        emit(LocalDate.now(clock))
        delay(checkIntervalMs)
    }
}

const val DEFAULT_TODAY_CHECK_INTERVAL_MS = 30_000L

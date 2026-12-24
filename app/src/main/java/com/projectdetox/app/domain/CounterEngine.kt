package com.projectdetox.app.domain

import com.projectdetox.app.domain.model.VideoCountEvent
import com.projectdetox.app.domain.repository.DailyUsageRepository
import java.time.Instant
import java.time.ZoneId
import java.util.Collections

class CounterEngine(
    private val repository: DailyUsageRepository,
    private val isMonitoringActive: () -> Boolean,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val isLimitBlocked: () -> Boolean = { false },
) {

    private val processedEventIds: MutableSet<String> = Collections.synchronizedSet(LinkedHashSet())

    suspend fun onVideoCounted(event: VideoCountEvent): Boolean {
        if (!isMonitoringActive()) return false
        if (isLimitBlocked()) return false
        if (!processedEventIds.add(event.id)) return false

        val date = Instant.ofEpochMilli(event.timestampMs).atZone(zoneId).toLocalDate()
        return try {
            repository.incrementVideoCount(date, event.packageName)
            true
        } catch (error: Exception) {
            processedEventIds.remove(event.id)
            throw error
        }
    }
}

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
    private val maxProcessedIds: Int = MAX_PROCESSED_IDS,
) {

    private val processedEventIds: MutableSet<String> = Collections.synchronizedSet(LinkedHashSet())

    suspend fun onVideoCounted(event: VideoCountEvent): Boolean {
        if (!isMonitoringActive()) return false
        if (isLimitBlocked()) return false
        synchronized(processedEventIds) {
            if (processedEventIds.contains(event.id)) return false
            processedEventIds.add(event.id)
            while (processedEventIds.size > maxProcessedIds) {
                val iterator = processedEventIds.iterator()
                if (iterator.hasNext()) {
                    iterator.next()
                    iterator.remove()
                } else {
                    break
                }
            }
        }

        val date = Instant.ofEpochMilli(event.timestampMs).atZone(zoneId).toLocalDate()
        return try {
            repository.incrementVideoCount(date, event.packageName)
            true
        } catch (error: Exception) {
            processedEventIds.remove(event.id)
            throw error
        }
    }

    companion object {
        private const val MAX_PROCESSED_IDS = 512
    }
}

package com.projectdetox.app.data.repository

import com.projectdetox.app.data.local.OverrideRequestDao
import com.projectdetox.app.data.local.OverrideRequestEntity
import com.projectdetox.app.domain.model.OverrideRequest
import com.projectdetox.app.domain.model.OverrideUrgency
import com.projectdetox.app.domain.repository.OverrideRequestRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class OverrideRequestRepositoryImpl(
    private val overrideRequestDao: OverrideRequestDao,
    private val nowMs: () -> Long = System::currentTimeMillis,
) : OverrideRequestRepository {

    override fun observeHistory(): Flow<List<OverrideRequest>> =
        overrideRequestDao.observeHistory().map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun submit(date: LocalDate, urgency: OverrideUrgency, reason: String) {
        overrideRequestDao.insert(
            OverrideRequestEntity(
                date = date.toString(),
                urgency = urgency.name,
                reason = reason.trim(),
                createdAt = nowMs(),
            ),
        )
    }

    private fun OverrideRequestEntity.toDomain(): OverrideRequest = OverrideRequest(
        date = LocalDate.parse(date),
        urgency = runCatching { OverrideUrgency.valueOf(urgency) }
            .getOrDefault(OverrideUrgency.MEDIUM),
        reason = reason,
        createdAt = createdAt,
    )
}

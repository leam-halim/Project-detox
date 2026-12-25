package com.projectdetox.app.domain.repository

import com.projectdetox.app.domain.model.OverrideRequest
import com.projectdetox.app.domain.model.OverrideUrgency
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface OverrideRequestRepository {

    /** Newest submissions first. */
    fun observeHistory(): Flow<List<OverrideRequest>>

    suspend fun submit(date: LocalDate, urgency: OverrideUrgency, reason: String)
}

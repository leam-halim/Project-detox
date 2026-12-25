package com.projectdetox.app.domain.model

import java.time.LocalDate

enum class OverrideUrgency { LOW, MEDIUM, HIGH }

/** A submitted reason for continuing past the daily video limit. */
data class OverrideRequest(
    val date: LocalDate,
    val urgency: OverrideUrgency,
    val reason: String,
    val createdAt: Long,
)

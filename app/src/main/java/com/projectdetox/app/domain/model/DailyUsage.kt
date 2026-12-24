package com.projectdetox.app.domain.model

import java.time.LocalDate

data class DailyUsage(
    val date: LocalDate,
    val packageName: String,
    val videoCount: Int,
)

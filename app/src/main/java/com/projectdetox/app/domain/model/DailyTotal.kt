package com.projectdetox.app.domain.model

import java.time.LocalDate

data class DailyTotal(
    val date: LocalDate,
    val videoCount: Int,
)

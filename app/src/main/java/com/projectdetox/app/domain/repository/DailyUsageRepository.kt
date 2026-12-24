package com.projectdetox.app.domain.repository

import com.projectdetox.app.domain.model.DailyUsage
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface DailyUsageRepository {

    fun observeUsageForDate(date: LocalDate): Flow<List<DailyUsage>>

    fun observeUsageForRange(startDate: LocalDate, endDate: LocalDate): Flow<List<DailyUsage>>

    fun observeTotalForDate(date: LocalDate): Flow<Int>

    fun observeAllTimeTotal(): Flow<Int>

    fun observeTotalForPackage(date: LocalDate, packageName: String): Flow<Int>

    suspend fun getUsageForDate(date: LocalDate): List<DailyUsage>

    suspend fun incrementVideoCount(date: LocalDate, packageName: String)
}

package com.projectdetox.app.data.repository

import com.projectdetox.app.data.local.DailyUsageDao
import com.projectdetox.app.data.local.DailyUsageEntity
import com.projectdetox.app.domain.model.DailyUsage
import com.projectdetox.app.domain.repository.DailyUsageRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DailyUsageRepositoryImpl(
    private val dailyUsageDao: DailyUsageDao,
) : DailyUsageRepository {

    override fun observeUsageForDate(date: LocalDate): Flow<List<DailyUsage>> =
        dailyUsageDao.observeUsageForDate(date.toString()).map { entities ->
            entities.map { it.toDomain() }
        }

    override fun observeUsageForRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): Flow<List<DailyUsage>> =
        dailyUsageDao
            .observeUsageForRange(startDate.toString(), endDate.toString())
            .map { entities -> entities.map { it.toDomain() } }

    override fun observeTotalForDate(date: LocalDate): Flow<Int> =
        dailyUsageDao.observeTotalForDate(date.toString())

    override fun observeAllTimeTotal(): Flow<Int> =
        dailyUsageDao.observeAllTimeTotal()

    override fun observeTotalForPackage(date: LocalDate, packageName: String): Flow<Int> =
        dailyUsageDao.observeTotalForPackage(date.toString(), packageName)

    override suspend fun getUsageForDate(date: LocalDate): List<DailyUsage> =
        dailyUsageDao.getUsageForDate(date.toString()).map { it.toDomain() }

    override suspend fun incrementVideoCount(date: LocalDate, packageName: String) {
        dailyUsageDao.incrementVideoCount(date = date.toString(), packageName = packageName)
    }

    private fun DailyUsageEntity.toDomain(): DailyUsage = DailyUsage(
        date = LocalDate.parse(date),
        packageName = packageName,
        videoCount = videoCount,
    )
}

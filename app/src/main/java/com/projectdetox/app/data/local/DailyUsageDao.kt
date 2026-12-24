package com.projectdetox.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyUsageDao {

    @Query("SELECT * FROM daily_usage WHERE date = :date ORDER BY package_name")
    fun observeUsageForDate(date: String): Flow<List<DailyUsageEntity>>

    @Query(
        "SELECT * FROM daily_usage " +
            "WHERE date >= :startDate AND date <= :endDate " +
            "ORDER BY date, package_name",
    )
    fun observeUsageForRange(startDate: String, endDate: String): Flow<List<DailyUsageEntity>>

    @Query("SELECT IFNULL(SUM(video_count), 0) FROM daily_usage WHERE date = :date")
    fun observeTotalForDate(date: String): Flow<Int>

    @Query("SELECT IFNULL(SUM(video_count), 0) FROM daily_usage")
    fun observeAllTimeTotal(): Flow<Int>

    @Query(
        "SELECT IFNULL(SUM(video_count), 0) FROM daily_usage " +
            "WHERE date = :date AND package_name = :packageName",
    )
    fun observeTotalForPackage(date: String, packageName: String): Flow<Int>

    @Query("SELECT * FROM daily_usage WHERE date = :date ORDER BY package_name")
    suspend fun getUsageForDate(date: String): List<DailyUsageEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(entity: DailyUsageEntity)

    @Query(
        "UPDATE daily_usage SET video_count = video_count + :delta " +
            "WHERE date = :date AND package_name = :packageName",
    )
    suspend fun incrementCount(date: String, packageName: String, delta: Int): Int

    @Transaction
    suspend fun incrementVideoCount(date: String, packageName: String, delta: Int = 1) {
        insertIfAbsent(
            DailyUsageEntity(date = date, packageName = packageName, videoCount = 0),
        )
        incrementCount(date = date, packageName = packageName, delta = delta)
    }
}

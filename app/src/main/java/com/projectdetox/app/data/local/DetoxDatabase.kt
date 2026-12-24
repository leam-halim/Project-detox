package com.projectdetox.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DailyUsageEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class DetoxDatabase : RoomDatabase() {

    abstract fun dailyUsageDao(): DailyUsageDao

    companion object {
        @Volatile
        private var instance: DetoxDatabase? = null

        fun getInstance(context: Context): DetoxDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DetoxDatabase::class.java,
                    "detox.db",
                ).build().also { instance = it }
            }
        }
    }
}

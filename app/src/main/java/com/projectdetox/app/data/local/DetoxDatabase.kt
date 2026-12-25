package com.projectdetox.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [DailyUsageEntity::class, OverrideRequestEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class DetoxDatabase : RoomDatabase() {

    abstract fun dailyUsageDao(): DailyUsageDao

    abstract fun overrideRequestDao(): OverrideRequestDao

    companion object {
        @Volatile
        private var instance: DetoxDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `override_request` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`date` TEXT NOT NULL, " +
                        "`urgency` TEXT NOT NULL, " +
                        "`reason` TEXT NOT NULL, " +
                        "`created_at` INTEGER NOT NULL)",
                )
            }
        }

        fun getInstance(context: Context): DetoxDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DetoxDatabase::class.java,
                    "detox.db",
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
        }
    }
}

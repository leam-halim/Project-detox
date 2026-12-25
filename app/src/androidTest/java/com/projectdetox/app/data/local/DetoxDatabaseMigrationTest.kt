package com.projectdetox.app.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

/**
 * Scaffolding migration Room. Saat skema naik ke v2:
 * 1. Buat Migration object untuk v1→v2
 * 2. Tambahkan helper.runMigrationsAndValidate(..., 2, true, MIGRATION_1_2)
 * Schema v1 tersimpan di app/schemas/ (exportSchema=true).
 */
@RunWith(AndroidJUnit4::class)
class DetoxDatabaseMigrationTest {

    private val TEST_DB = "migration-test"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        DetoxDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory(),
    )

    @Test
    @Throws(IOException::class)
    fun migrate1ToLatest() {
        // Validasi schema v1 ter-export dan konsisten dengan entity saat ini.
        // Tidak ada migrasi aktual — DB masih v1.
        helper.createDatabase(TEST_DB, 1).apply {
            execSQL(
                "INSERT INTO daily_usage (date, package_name, video_count) " +
                    "VALUES ('2026-01-01', 'com.instagram.android', 5)"
            )
            close()
        }
        helper.runMigrationsAndValidate(TEST_DB, 1, true)
    }
}

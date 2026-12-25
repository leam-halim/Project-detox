package com.projectdetox.app.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

/**
 * Migrasi Room v1 → v2 (tabel override_request).
 * Schema v1 & v2 tersimpan di app/schemas/ (exportSchema=true).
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
    fun migrate1To2KeepsUsageAndCreatesOverrideRequest() {
        helper.createDatabase(TEST_DB, 1).use { db ->
            db.execSQL(
                "INSERT INTO daily_usage (date, package_name, video_count) " +
                    "VALUES ('2026-01-01', 'com.instagram.android', 5)",
            )
        }

        helper.runMigrationsAndValidate(TEST_DB, 2, true, DetoxDatabase.MIGRATION_1_2)
            .use { db ->
                db.query("SELECT video_count FROM daily_usage WHERE date = '2026-01-01'")
                    .use { cursor ->
                        assertTrue(cursor.moveToFirst())
                        assertEquals(5, cursor.getInt(0))
                    }
                db.query("SELECT COUNT(*) FROM override_request").use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals(0, cursor.getInt(0))
                }
            }
    }

    @Test
    @Throws(IOException::class)
    fun migrate1To2AllowsOverrideInsert() {
        helper.createDatabase(TEST_DB, 1).close()

        helper.runMigrationsAndValidate(TEST_DB, 2, true, DetoxDatabase.MIGRATION_1_2)
            .use { db ->
                db.execSQL(
                    "INSERT INTO override_request (date, urgency, reason, created_at) " +
                        "VALUES ('2026-01-01', 'HIGH', 'kerja', 1767225600000)",
                )
                db.query("SELECT reason FROM override_request").use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("kerja", cursor.getString(0))
                }
            }
    }
}

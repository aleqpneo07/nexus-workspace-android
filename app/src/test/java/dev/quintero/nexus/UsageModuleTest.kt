package dev.quintero.nexus

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import dev.quintero.nexus.core.database.NexusDatabase
import dev.quintero.nexus.feature.usage.UsageAppRuleEntity
import dev.quintero.nexus.feature.usage.UsageAppStatItem
import dev.quintero.nexus.feature.usage.UsageDomainHelper
import dev.quintero.nexus.feature.usage.UsageRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UsageModuleTest {

    private lateinit var context: Context
    private lateinit var db: NexusDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, NexusDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun usageDomainHelper_formatsDurationComputesGoalPercentLimitsAndCategories() {
        assertEquals("0m", UsageDomainHelper.formatDuration(-5))
        assertEquals("45m", UsageDomainHelper.formatDuration(45))
        assertEquals("2h", UsageDomainHelper.formatDuration(120))
        assertEquals("1h 35m", UsageDomainHelper.formatDuration(95))

        assertEquals(50, UsageDomainHelper.computeGoalPercent(totalMinutes = 120, dailyGoalMinutes = 240))
        assertEquals(0, UsageDomainHelper.computeGoalPercent(totalMinutes = 120, dailyGoalMinutes = 0))
        assertEquals(999, UsageDomainHelper.computeGoalPercent(totalMinutes = 5000, dailyGoalMinutes = 60))

        assertFalse(UsageDomainHelper.isLimitExceeded(durationMinutes = 30, limitMinutes = 0))
        assertFalse(UsageDomainHelper.isLimitExceeded(durationMinutes = 29, limitMinutes = 30))
        assertTrue(UsageDomainHelper.isLimitExceeded(durationMinutes = 30, limitMinutes = 30))

        assertEquals("Social", UsageDomainHelper.classifyAppCategory("com.instagram.android", "Instagram"))
        assertEquals("Social", UsageDomainHelper.classifyAppCategory("com.whatsapp", "WhatsApp"))
        assertEquals("Multimedia", UsageDomainHelper.classifyAppCategory("com.google.android.youtube", "YouTube"))
        assertEquals("Productividad", UsageDomainHelper.classifyAppCategory("md.obsidian", "Obsidian"))
        assertEquals("Navegación", UsageDomainHelper.classifyAppCategory("com.android.chrome", "Chrome"))
        assertEquals("Juegos", UsageDomainHelper.classifyAppCategory("com.supercell.brawlstars", "Brawl Stars"))
        assertEquals("Otros", UsageDomainHelper.classifyAppCategory("com.example.calculator", "Calculadora"))
    }

    @Test
    fun usageRepository_persistsDailyGoalSnapshotsAndBackupRoundtrip() = runBlocking {
        val repo = UsageRepository(context, db.usageDao())

        assertEquals(240, repo.getDailyGoalMinutes())
        repo.setDailyGoalMinutes(180)
        assertEquals(180, repo.getDailyGoalMinutes())

        repo.setDailyGoalMinutes(10)
        assertEquals(30, repo.getDailyGoalMinutes())
        repo.setDailyGoalMinutes(180)

        val rule = UsageAppRuleEntity(
            packageName = "com.instagram.android",
            appLabel = "Instagram",
            dailyLimitMinutes = 45,
            categoryTag = "Redes",
            isTracked = true,
            updatedAtMillis = 1000L
        )
        repo.saveRule(rule)

        val apps = listOf(
            UsageAppStatItem(
                packageName = "com.instagram.android",
                appLabel = "Instagram",
                durationMinutes = 52,
                categoryTag = "Redes",
                dailyLimitMinutes = 45
            ),
            UsageAppStatItem(
                packageName = "md.obsidian",
                appLabel = "Obsidian",
                durationMinutes = 28,
                categoryTag = "Estudio",
                dailyLimitMinutes = 0
            )
        )
        repo.saveDailySnapshot(dateIso = "2026-11-25", totalMinutes = 80, apps = apps)

        val rulesBefore = repo.getAllRulesOnce()
        val snapshotsBefore = repo.getAllSnapshotsOnce()
        assertEquals(1, rulesBefore.size)
        assertEquals(1, snapshotsBefore.size)

        val decoded = repo.decodeApps(snapshotsBefore.first().topAppsJson)
        assertEquals(2, decoded.size)
        assertEquals("Instagram", decoded.first().appLabel)

        val backupJson = repo.exportBackupJson(
            dailyGoalMinutes = 180,
            rules = rulesBefore,
            snapshots = snapshotsBefore
        )

        repo.deleteRule("com.instagram.android")
        assertTrue(repo.getAllRulesOnce().isEmpty())
        repo.setDailyGoalMinutes(300)

        val importResult = repo.importBackupJson(backupJson)
        assertTrue(importResult.isSuccess)
        assertEquals(2, importResult.getOrNull())
        assertEquals(180, repo.getDailyGoalMinutes())
        assertEquals(1, repo.getAllRulesOnce().size)
        assertEquals(45, repo.getAllRulesOnce().first().dailyLimitMinutes)
    }

    @Test
    fun migration9To10_matchesCompiledRoomSchemaAndPreservesExistingTables() {
        val roomColsRules = readTableColumns(db.openHelper.writableDatabase, "nexus_usage_rules")
        val roomColsSnapshots = readTableColumns(db.openHelper.writableDatabase, "nexus_usage_snapshots")

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(9) {
                    override fun onCreate(sqDb: SupportSQLiteDatabase) {
                        sqDb.execSQL("CREATE TABLE IF NOT EXISTS night_tasks (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL)")
                        sqDb.execSQL("INSERT INTO night_tasks (title) VALUES ('Conservar datos v9')")
                    }

                    override fun onUpgrade(sqDb: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.use {
            val rawDb = it.writableDatabase
            NexusDatabase.MIGRATION_9_10.migrate(rawDb)

            assertEquals(roomColsRules, readTableColumns(rawDb, "nexus_usage_rules"))
            assertEquals(roomColsSnapshots, readTableColumns(rawDb, "nexus_usage_snapshots"))

            rawDb.query("SELECT title FROM night_tasks").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Conservar datos v9", cursor.getString(0))
            }
        }
    }

    private fun readTableColumns(db: SupportSQLiteDatabase, tableName: String): Map<String, String> {
        val cols = linkedMapOf<String, String>()
        db.query("PRAGMA table_info(`$tableName`)").use { cursor ->
            val nameIdx = cursor.getColumnIndexOrThrow("name")
            val typeIdx = cursor.getColumnIndexOrThrow("type")
            val notNullIdx = cursor.getColumnIndexOrThrow("notnull")
            val pkIdx = cursor.getColumnIndexOrThrow("pk")
            while (cursor.moveToNext()) {
                cols[cursor.getString(nameIdx)] =
                    "${cursor.getString(typeIdx)}|nn=${cursor.getInt(notNullIdx)}|pk=${cursor.getInt(pkIdx)}"
            }
        }
        return cols
    }
}

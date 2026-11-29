package dev.quintero.nexus

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import dev.quintero.nexus.core.database.NexusDatabase
import dev.quintero.nexus.feature.cardio.CardioActivityEntity
import dev.quintero.nexus.feature.cardio.CardioDailyStepsEntity
import dev.quintero.nexus.feature.cardio.CardioGoalProfileEntity
import dev.quintero.nexus.feature.cardio.CardioLiveSessionAccumulator
import dev.quintero.nexus.feature.cardio.CardioRepository
import dev.quintero.nexus.feature.cardio.CardioSourceType
import dev.quintero.nexus.feature.cardio.CardioSportType
import dev.quintero.nexus.feature.cardio.CardioTrackEngine
import dev.quintero.nexus.feature.cardio.RawGpsSample
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CardioModuleTest {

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
    fun accumulator_filtersGpsSpikesDriftsAndComputesInterpolatedKmSplit() {
        val acc = CardioLiveSessionAccumulator(
            sportType = CardioSportType.RUNNING,
            autoPauseEnabled = true
        )
        val baseTime = 1_760_000_000_000L
        val baseLat = 37.260000
        val baseLon = -6.940000

        // 1 deg latitude ≈ 111,195 m -> 0.00090 deg ≈ 100.07 m
        val stepDegLat = 0.00090

        // First fix
        assertNull(
            acc.onLocationSample(
                RawGpsSample(lat = baseLat, lon = baseLon, altitudeMeters = 10.0, accuracyMeters = 4f, timestampMillis = baseTime, heartRateBpm = 142)
            )
        )

        // Stationary starburst drift (0.8m) -> rejected
        assertNull(
            acc.onLocationSample(
                RawGpsSample(lat = baseLat + 0.000005, lon = baseLon, altitudeMeters = 10.2, accuracyMeters = 4f, timestampMillis = baseTime + 2_000L)
            )
        )
        assertEquals(0.0, acc.distanceMeters, 0.01)

        // Teleport spike (3000m in 2 seconds = 1500 m/s) -> rejected
        assertNull(
            acc.onLocationSample(
                RawGpsSample(lat = baseLat + 0.03, lon = baseLon, altitudeMeters = 12.0, accuracyMeters = 4f, timestampMillis = baseTime + 4_000L)
            )
        )
        assertEquals(0.0, acc.distanceMeters, 0.01)

        // Run 11 steps of ~100m each at 30s per 100m (~5:00 /km) -> crosses 1,000m on step 10
        var splitTriggeredAtStep: Int? = null
        for (i in 1..11) {
            val split = acc.onLocationSample(
                RawGpsSample(
                    lat = baseLat + stepDegLat * i,
                    lon = baseLon,
                    altitudeMeters = 10.0 + i * 1.5,
                    accuracyMeters = 4f,
                    timestampMillis = baseTime + i * 30_000L,
                    heartRateBpm = 150
                )
            )
            if (split != null && splitTriggeredAtStep == null) {
                splitTriggeredAtStep = i
                assertEquals(1, split.kmIndex)
                // ~300,000 ms (5:00 /km)
                assertTrue(split.durationMs in 290_000L..310_000L)
            }
        }

        assertNotNull(splitTriggeredAtStep)
        assertTrue(acc.distanceMeters > 1050.0)
        assertTrue(acc.elevationGainMeters > 8.0)
        assertEquals(1, acc.snapshotSplits().size)
    }

    @Test
    fun gpx11ExportAndImport_roundtripsRouteElevationHeartRateAndSplits() {
        val baseTime = 1_760_000_000_000L
        val pts = (0..12).map { i ->
            dev.quintero.nexus.feature.cardio.CardioTrackPointDto(
                lat = 37.2600 + i * 0.00095,
                lon = -6.9400 + i * 0.00010,
                ele = 15.0 + i * 2.0,
                epochMillis = baseTime + i * 28_000L,
                speedMps = 3.6f,
                heartRateBpm = 156
            )
        }
        val act = CardioActivityEntity(
            id = "test_gpx_1",
            title = "Carrera Parque Moret",
            sportType = CardioSportType.RUNNING.name,
            sourceType = CardioSourceType.NEXUS_GPS.name,
            dateIso = "2026-11-29",
            startTimeMillis = baseTime,
            endTimeMillis = baseTime + 12 * 28_000L,
            movingDurationMs = 12 * 28_000L,
            elapsedDurationMs = 12 * 28_000L,
            distanceMeters = 1270.0,
            trackPointsJson = CardioTrackEngine.encodePointsJson(pts),
            notes = "Ritmo constante"
        )

        val gpxXml = CardioTrackEngine.exportToGpx11(act, pts)
        assertTrue(gpxXml.contains("<gpx version=\"1.1\""))
        assertTrue(gpxXml.contains("Carrera Parque Moret"))
        assertTrue(gpxXml.contains("<gpxtpx:hr>156</gpxtpx:hr>"))

        val parsed = CardioTrackEngine.parseGpxXml(gpxXml).getOrThrow()
        assertEquals("Carrera Parque Moret", parsed.title)
        assertEquals(CardioSportType.RUNNING, parsed.sportType)
        assertTrue(parsed.distanceMeters > 1200.0)
        assertEquals(156, parsed.avgHeartRateBpm)
        assertTrue(parsed.splits.isNotEmpty())
    }

    @Test
    fun cardioRepository_roundtripsBackupJson() = runBlocking {
        val dao = db.cardioDao()
        val repo = CardioRepository(context, dao)

        repo.saveProfile(CardioGoalProfileEntity(dailyStepsGoal = 12_000, weeklyDistanceGoalKm = 30.0, athleteWeightKg = 74.5))
        dao.upsertDailySteps(
            CardioDailyStepsEntity(
                dateIso = "2026-11-29",
                stepsCount = 9_450,
                distanceMeters = 7_120.0,
                activeKcal = 380,
                avgHeartRateBpm = 72,
                maxHeartRateBpm = 144,
                latestHeartRateBpm = 68,
                sourceLabel = "Xiaomi Watch 2 · Mi Fitness"
            )
        )
        repo.saveActivity(
            CardioActivityEntity(
                id = "act_1",
                externalSyncId = "hc_watch_1",
                title = "Carrera Xiaomi Watch 2",
                sportType = CardioSportType.RUNNING.name,
                sourceType = CardioSourceType.HEALTH_CONNECT.name,
                dateIso = "2026-11-29",
                startTimeMillis = 1_760_000_000_000L,
                endTimeMillis = 1_760_001_500_000L,
                movingDurationMs = 1_500_000L,
                elapsedDurationMs = 1_500_000L,
                distanceMeters = 5_100.0,
                caloriesKcal = 390,
                stepsCount = 5_300,
                avgHeartRateBpm = 158,
                maxHeartRateBpm = 176
            )
        )

        val json = repo.exportBackupJson()
        dao.deleteAllActivities()
        dao.deleteAllDailySteps()
        assertTrue(dao.getAllActivitiesOnce().isEmpty())

        val imported = repo.importBackupJson(json)
        assertTrue(imported.isSuccess)
        assertEquals(1, imported.getOrNull())
        assertEquals(12_000, dao.getProfileOnce()?.dailyStepsGoal)
        assertEquals(9_450, dao.getAllDailyStepsOnce().first().stepsCount)
        assertEquals("Carrera Xiaomi Watch 2", dao.getAllActivitiesOnce().first().title)
    }

    @Test
    fun migration10To11_matchesCompiledRoomSchemaAndPreservesExistingData() {
        val roomColsProfile = readTableColumns(db.openHelper.writableDatabase, "nexus_cardio_profile")
        val roomColsSteps = readTableColumns(db.openHelper.writableDatabase, "nexus_cardio_daily_steps")
        val roomColsActs = readTableColumns(db.openHelper.writableDatabase, "nexus_cardio_activities")

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(10) {
                    override fun onCreate(sqDb: SupportSQLiteDatabase) {
                        sqDb.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `workout_sessions` (
                                `id` TEXT NOT NULL,
                                `dateIso` TEXT NOT NULL,
                                `dayKey` TEXT NOT NULL,
                                `dayLabel` TEXT NOT NULL,
                                `notes` TEXT NOT NULL,
                                `savedAtIso` TEXT NOT NULL,
                                `exercisesJson` TEXT NOT NULL,
                                PRIMARY KEY(`id`)
                            )
                            """.trimIndent()
                        )
                        sqDb.execSQL(
                            """
                            INSERT INTO workout_sessions (id, dateIso, dayKey, dayLabel, notes, savedAtIso, exercisesJson)
                            VALUES ('w_keep', '2026-11-28', 'PULL', 'Tirón', 'Intacto tras v11', '2026-11-28T19:00:00', '[]')
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(sqDb: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        helper.use {
            val rawDb = it.writableDatabase
            NexusDatabase.MIGRATION_10_11.migrate(rawDb)

            assertEquals(roomColsProfile, readTableColumns(rawDb, "nexus_cardio_profile"))
            assertEquals(roomColsSteps, readTableColumns(rawDb, "nexus_cardio_daily_steps"))
            assertEquals(roomColsActs, readTableColumns(rawDb, "nexus_cardio_activities"))

            rawDb.query("SELECT id, notes FROM workout_sessions").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("w_keep", cursor.getString(0))
                assertEquals("Intacto tras v11", cursor.getString(1))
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

package dev.quintero.nexus

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import dev.quintero.nexus.core.database.NexusDatabase
import dev.quintero.nexus.feature.exams.ExamCategory
import dev.quintero.nexus.feature.exams.ExamDateBackupDto
import dev.quintero.nexus.feature.exams.ExamDateEntity
import dev.quintero.nexus.feature.exams.ExamDomainHelper
import dev.quintero.nexus.feature.exams.ExamRepository
import dev.quintero.nexus.feature.exams.ExamUrgencyTier
import dev.quintero.nexus.sync.MisCosasSyncEngine
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExamsModuleTest {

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
    fun domainHelper_computesDaysRemainingFromTodayAndSimulatedDayX() {
        assertEquals(6, ExamDomainHelper.daysRemaining("2026-11-24", "2026-11-30"))
        assertEquals(ExamUrgencyTier.URGENT, ExamDomainHelper.resolveUrgency(6, isDone = false))
        assertEquals("6" to "DÍAS", ExamDomainHelper.formatCountdownMain(6, isDone = false, grade = ""))

        // Simulated Day X = 2026-11-29 (1 day left)
        val fromDayX = ExamDomainHelper.daysRemaining("2026-11-29", "2026-11-30")
        assertEquals(1, fromDayX)
        assertEquals("1" to "DÍA", ExamDomainHelper.formatCountdownMain(fromDayX, isDone = false, grade = ""))

        // Simulated exact exam day
        val onExactDay = ExamDomainHelper.daysRemaining("2026-11-30", "2026-11-30")
        assertEquals(0, onExactDay)
        assertEquals("HOY" to "DÍA CLAVE", ExamDomainHelper.formatCountdownMain(onExactDay, isDone = false, grade = ""))

        // Simulated past target date
        val pastTarget = ExamDomainHelper.daysRemaining("2026-12-02", "2026-11-30")
        assertEquals(-2, pastTarget)
        assertEquals(ExamUrgencyTier.OVERDUE, ExamDomainHelper.resolveUrgency(pastTarget, isDone = false))
        assertEquals("2d" to "PASADO", ExamDomainHelper.formatCountdownMain(pastTarget, isDone = false, grade = ""))

        // Completed exam tiers & formatting
        assertEquals(ExamUrgencyTier.DONE, ExamDomainHelper.resolveUrgency(-2, isDone = true))
        assertEquals("9.2" to "SUPERADO", ExamDomainHelper.formatCountdownMain(-2, isDone = true, grade = "9.2"))
        assertEquals("OK" to "SUPERADO", ExamDomainHelper.formatCountdownMain(-2, isDone = true, grade = "   "))

        // Soon & calm urgency tiers
        assertEquals(ExamUrgencyTier.SOON, ExamDomainHelper.resolveUrgency(10, isDone = false))
        assertEquals(ExamUrgencyTier.CALM, ExamDomainHelper.resolveUrgency(20, isDone = false))

        // Roadmap generator & progress calculation
        val steps = ExamDomainHelper.generateRoadmapFromTopics("Raft, Relojes vectoriales", 1000L)
        assertEquals(5, steps.size)
        assertEquals(2, steps.count { it.phase == 1 })
        assertEquals(2, steps.count { it.phase == 2 })
        assertEquals(1, steps.count { it.phase == 3 })

        val partiallyDone = steps.mapIndexed { idx, step ->
            if (idx < 2) step.copy(done = true) else step
        }
        assertEquals(40, ExamDomainHelper.computePrepPercent(partiallyDone))
    }

    @Test
    fun repository_seedsDemoAssetAndRoundtripsBackupJson() = runBlocking {
        val repo = ExamRepository(context, db.examDao())
        val seededCount = repo.seedFromAssetForTest("demo_exams.json", todayIso = "2026-11-24")
        assertEquals(3, seededCount)

        val seeded = repo.getAllOnce()
        val byId = seeded.associateBy { it.id }
        assertEquals("2026-11-28", byId["demo-exam-dist"]?.dateIso)
        assertEquals("2026-12-05", byId["demo-exam-comp"]?.dateIso)
        assertEquals("2026-12-17", byId["demo-exam-isw"]?.dateIso)
        assertTrue(repo.decodeSteps(byId["demo-exam-dist"]?.stepsJson.orEmpty()).isNotEmpty())

        val custom = ExamDateEntity(
            id = "exam-custom-1",
            title = "Defensa TFG",
            subjectAbbr = "TFG",
            category = ExamCategory.ENTREGA.name,
            examType = "Presentación oral",
            dateIso = "2026-12-20",
            timeHHmm = "10:30",
            location = "Salón de Grados",
            notes = "Ensayar diapositivas finales",
            stepsJson = "[]",
            isDone = false,
            grade = "",
            updatedAtMillis = 5000L
        )
        repo.upsertEntry(custom)
        assertEquals(4, repo.getAllOnce().size)

        val exported = repo.exportBackupJson(repo.getAllOnce())
        db.examDao().deleteAll()
        assertTrue(repo.getAllOnce().isEmpty())

        val importResult = repo.importBackupJson(exported)
        assertTrue(importResult.isSuccess)
        assertEquals(4, importResult.getOrNull())

        val restored = repo.getAllOnce()
        assertEquals(4, restored.size)
        val restoredCustom = restored.firstOrNull { it.id == "exam-custom-1" }
        assertNotNull(restoredCustom)
        assertEquals("Defensa TFG", restoredCustom?.title)
        assertEquals("2026-12-20", restoredCustom?.dateIso)
        assertEquals("10:30", restoredCustom?.timeHHmm)
    }

    @Test
    fun migration5To6_matchesCompiledRoomSchemaAndPreservesExistingTables() {
        val roomColsExams = readTableColumns(db.openHelper.writableDatabase, "exam_dates")

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                    override fun onCreate(sqDb: SupportSQLiteDatabase) {
                        sqDb.execSQL("CREATE TABLE IF NOT EXISTS night_tasks (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL)")
                        sqDb.execSQL("INSERT INTO night_tasks (title) VALUES ('Preparar defensa final')")
                    }

                    override fun onUpgrade(sqDb: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.use {
            val rawDb = it.writableDatabase
            NexusDatabase.MIGRATION_5_6.migrate(rawDb)

            assertEquals(roomColsExams, readTableColumns(rawDb, "exam_dates"))
            rawDb.query("SELECT title FROM night_tasks").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Preparar defensa final", cursor.getString(0))
            }
        }
    }

    @Test
    fun syncEngine_mergesExamsWithLwwTombstonesAndTopicDerivation() {
        val topicA = MisCosasSyncEngine.deriveExamsTopic("student@uni.edu", "dGVzdC1rZXk=")
        val topicB = MisCosasSyncEngine.deriveExamsTopic("  STUDENT@uni.edu ", "dGVzdC1rZXk=")
        assertTrue(topicA.startsWith("nexus_exams_"))
        assertEquals(topicA, topicB)

        val localEntries = listOf(
            ExamDateEntity(
                id = "ex-1",
                title = "Parcial SO (local)",
                subjectAbbr = "SO",
                category = ExamCategory.PARCIAL.name,
                dateIso = "2026-12-10",
                timeHHmm = "09:00",
                updatedAtMillis = 100L
            ),
            ExamDateEntity(
                id = "ex-delete",
                title = "Entrega descartada",
                subjectAbbr = "RED",
                category = ExamCategory.ENTREGA.name,
                dateIso = "2026-12-03",
                timeHHmm = "23:59",
                updatedAtMillis = 150L
            )
        )
        val remoteEntries = listOf(
            ExamDateBackupDto(
                id = "ex-1",
                title = "Parcial SO (actualizado)",
                subjectAbbr = "SO",
                category = ExamCategory.PARCIAL.name,
                dateIso = "2026-12-10",
                timeHHmm = "11:00",
                updatedAtMillis = 400L
            ),
            ExamDateBackupDto(
                id = "ex-2",
                title = "Final Redes",
                subjectAbbr = "RED",
                category = ExamCategory.EXAMEN.name,
                dateIso = "2026-12-04",
                timeHHmm = "09:30",
                updatedAtMillis = 300L
            ),
            ExamDateBackupDto(
                id = "ex-done",
                title = "Control ya hecho",
                subjectAbbr = "BD",
                category = ExamCategory.PARCIAL.name,
                dateIso = "2026-11-20",
                timeHHmm = "08:30",
                isDone = true,
                grade = "8.7",
                updatedAtMillis = 350L
            )
        )

        val merge = MisCosasSyncEngine.mergeExams(
            localEntries = localEntries,
            localTombstones = emptyMap(),
            remoteEntries = remoteEntries,
            remoteTombstones = mapOf("ex-delete" to 500L)
        )

        assertTrue(merge.changedLocal)
        assertFalse(merge.shouldPushBack)
        assertEquals(listOf("ex-2", "ex-1", "ex-done"), merge.mergedEntries.map { it.id })
        assertNull(merge.mergedEntries.find { it.id == "ex-delete" })
        assertEquals("Parcial SO (actualizado)", merge.mergedEntries.first { it.id == "ex-1" }.title)
        assertEquals("11:00", merge.mergedEntries.first { it.id == "ex-1" }.timeHHmm)
        assertTrue(merge.mergedTombstones.containsKey("ex-delete"))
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
